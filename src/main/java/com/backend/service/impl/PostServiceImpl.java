package com.backend.service.impl;

import cn.hutool.core.collection.CollUtil;
import cn.hutool.json.JSONUtil;
import co.elastic.clients.elasticsearch._types.SortOrder;
import co.elastic.clients.util.QuadConsumer;
import com.backend.common.ErrorCode;
import com.backend.constant.CommonConstant;
import com.backend.exceptions.BusinessException;
import com.backend.exceptions.ThrowUtils;
import com.backend.mapper.PostMapper;
import com.backend.model.dto.postDto.PostEditRequest;
import com.backend.model.dto.postDto.PostEsDTO;
import com.backend.model.dto.postDto.PostQueryRequest;
import com.backend.model.dto.postDto.PostUpdateRequest;
import com.backend.model.pojo.Post;
import com.backend.model.pojo.PostFavour;
import com.backend.model.pojo.PostThumb;
import com.backend.model.pojo.User;
import com.backend.model.vo.PostVO;
import com.backend.model.vo.UserVO;
import com.backend.service.PostFavourService;
import com.backend.service.PostService;
import com.backend.service.PostThumbService;
import com.backend.service.UserService;
import com.backend.utils.SqlUtils;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.commons.lang3.ObjectUtils;
import org.apache.commons.lang3.StringUtils;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.elasticsearch.client.elc.ElasticsearchTemplate;
import org.springframework.data.elasticsearch.client.elc.NativeQuery;
import org.springframework.data.elasticsearch.core.SearchHit;
import org.springframework.data.elasticsearch.core.SearchHits;
import org.springframework.data.elasticsearch.core.query.Query;
import org.springframework.stereotype.Service;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.stream.Collectors;

/**
 * 帖子服务实现类
 */
@Service
public class PostServiceImpl extends ServiceImpl<PostMapper, Post> implements PostService {
    @Autowired
    private UserService userService;
    
    @Autowired
    private PostThumbService postThumbService;
    
    @Autowired
    private PostFavourService postFavourService;
    
    @Autowired
    private ElasticsearchTemplate elasticsearchTemplate;

    @Override
    public Long addPost(Post post, User loginUser) {
        if (post == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        post.setUserId(loginUser.getId());
        post.setFavourNum(0);
        post.setThumbNum(0);
        boolean result = this.save(post);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR, "创建帖子失败");
        return post.getId();
    }

    @Override
    public Boolean deletePost(Long id, User loginUser) {
        if (id == null || id <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        // 查询帖子是否存在
        Post oldPost = this.getById(id);
        ThrowUtils.throwIf(oldPost == null, ErrorCode.NOT_FOUND_ERROR, "帖子不存在");
        
        // 权限校验：仅本人或管理员可删除
        if (!loginUser.getId().equals(oldPost.getUserId()) && !"admin".equals(loginUser.getUserRole())) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "无权限删除该帖子");
        }
        
        return this.removeById(id);
    }

    @Override
    public Boolean updatePost(PostUpdateRequest postUpdateRequest) {
        if (postUpdateRequest == null || postUpdateRequest.getId() == null || postUpdateRequest.getId() <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        
        // 查询帖子是否存在
        Post oldPost = this.getById(postUpdateRequest.getId());
        ThrowUtils.throwIf(oldPost == null, ErrorCode.NOT_FOUND_ERROR, "帖子不存在");
        
        // 更新帖子
        Post post = new Post();
        BeanUtils.copyProperties(postUpdateRequest, post);
        // 处理标签
        List<String> tags = postUpdateRequest.getTags();
        if (tags != null) {
            post.setTags(JSONUtil.toJsonStr(tags));
        }
        return this.updateById(post);
    }

    @Override
    public Boolean editPost(PostEditRequest postEditRequest, User loginUser) {
        if (postEditRequest == null || postEditRequest.getId() == null || postEditRequest.getId() <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        
        // 查询帖子是否存在
        Post oldPost = this.getById(postEditRequest.getId());
        ThrowUtils.throwIf(oldPost == null, ErrorCode.NOT_FOUND_ERROR, "帖子不存在");
        
        // 权限校验：仅本人或管理员可编辑
        if (!oldPost.getUserId().equals(loginUser.getId()) && !"admin".equals(loginUser.getUserRole())) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "无权限编辑该帖子");
        }
        
        // 更新帖子
        Post post = new Post();
        BeanUtils.copyProperties(postEditRequest, post);
        // 处理标签
        List<String> tags = postEditRequest.getTags();
        if (tags != null) {
            post.setTags(JSONUtil.toJsonStr(tags));
        }
        return this.updateById(post);
    }

    @Override
    public Post getPostById(Long id) {
        if (id == null || id <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        Post post = this.getById(id);
        ThrowUtils.throwIf(post == null, ErrorCode.NOT_FOUND_ERROR, "帖子不存在");
        return post;
    }

    @Override
    public QueryWrapper<Post> getQueryWrapper(PostQueryRequest postQueryRequest) {
        QueryWrapper<Post> queryWrapper = new QueryWrapper<>();
        if (postQueryRequest == null) {
            return queryWrapper;
        }
        String searchText = postQueryRequest.getSearchText();
        String sortField = postQueryRequest.getSortField();
        String sortOrder = postQueryRequest.getSortOrder();
        Long id = postQueryRequest.getId();
        String title = postQueryRequest.getTitle();
        String content = postQueryRequest.getContent();
        List<String> tagList = postQueryRequest.getTags();
        Long userId = postQueryRequest.getUserId();
        Long notId = postQueryRequest.getNotId();
        // 拼接查询条件
        if (StringUtils.isNotBlank(searchText)) {
            queryWrapper.and(qw -> qw.like("title", searchText).or().like("content", searchText));
        }
        queryWrapper.like(StringUtils.isNotBlank(title), "title", title);
        queryWrapper.like(StringUtils.isNotBlank(content), "content", content);
        if (CollUtil.isNotEmpty(tagList)) {
            for (String tag : tagList) {
                queryWrapper.like("tags", "\"" + tag + "\"");
            }
        }
        queryWrapper.ne(ObjectUtils.isNotEmpty(notId), "id", notId);
        queryWrapper.eq(ObjectUtils.isNotEmpty(id), "id", id);
        queryWrapper.eq(ObjectUtils.isNotEmpty(userId), "userId", userId);
        queryWrapper.orderBy(SqlUtils.validSortField(sortField), sortOrder.equals(CommonConstant.SORT_ORDER_ASC),
                sortField);
        return queryWrapper;
    }

    @Override
    public Page<PostVO> getPostVOPage(Page<Post> postPage, HttpServletRequest request) {
        List<Post> postList = postPage.getRecords();
        Page<PostVO> postVOPage = new Page<>(postPage.getCurrent(), postPage.getSize(), postPage.getTotal());
        if (CollUtil.isEmpty(postList)) {
            return postVOPage;
        }
        
        // 1. 获取所有用户信息
        Set<Long> userIdSet = postList.stream().map(Post::getUserId).collect(Collectors.toSet());
        Map<Long, List<User>> userIdUserListMap = userService.listByIds(userIdSet).stream()
                .collect(Collectors.groupingBy(User::getId));
        
        // 2. 获取当前登录用户的点赞和收藏信息
        Map<Long, Boolean> postIdHasThumbMap = new HashMap<>();
        Map<Long, Boolean> postIdHasFavourMap = new HashMap<>();
        
        User loginUser;
        try {
            loginUser = userService.getLoginUser(request);
        } catch (Exception e) {
            throw  new BusinessException(ErrorCode.NOT_LOGIN_ERROR);
        }
        
        if (loginUser != null) {
            Set<Long> postIdSet = postList.stream().map(Post::getId).collect(Collectors.toSet());
            
            // 查询当前用户对这些帖子的点赞情况
            QueryWrapper<PostThumb> postThumbQueryWrapper = new QueryWrapper<>();
            postThumbQueryWrapper.in("postId", postIdSet);
            postThumbQueryWrapper.eq("userId", loginUser.getId());
            List<PostThumb> postThumbList = postThumbService.list(postThumbQueryWrapper);
            postThumbList.forEach(postThumb -> postIdHasThumbMap.put(postThumb.getPostId(), true));
            
            // 查询当前用户对这些帖子的收藏情况
            QueryWrapper<PostFavour> postFavourQueryWrapper = new QueryWrapper<>();
            postFavourQueryWrapper.in("postId", postIdSet);
            postFavourQueryWrapper.eq("userId", loginUser.getId());
            List<PostFavour> postFavourList = postFavourService.list(postFavourQueryWrapper);
            postFavourList.forEach(postFavour -> postIdHasFavourMap.put(postFavour.getPostId(), true));
        }
        
        // 3. 填充PostVO信息
        List<PostVO> postVOList = postList.stream().map(post -> {
            PostVO postVO = PostVO.objToVo(post);
            Long userId = post.getUserId();
            
            // 设置用户信息
            User user = null;
            if (userIdUserListMap.containsKey(userId)) {
                user = userIdUserListMap.get(userId).get(0);
            }
            postVO.setUser(getUserVO(user));
            
            // 设置点赞和收藏状态
            postVO.setHasThumb(postIdHasThumbMap.getOrDefault(post.getId(), false));
            postVO.setHasFavour(postIdHasFavourMap.getOrDefault(post.getId(), false));
            
            return postVO;
        }).collect(Collectors.toList());
        
        postVOPage.setRecords(postVOList);
        return postVOPage;
    }
    
    /**
     * 获取用户VO
     */
    private UserVO getUserVO(User user) {
        if (user == null) {
            return null;
        }
        UserVO userVO = new UserVO();
        BeanUtils.copyProperties(user, userVO);
        return userVO;
    }

    @Override
    public Page<PostVO> searchPostByES(PostQueryRequest postQueryRequest, HttpServletRequest request) {
        if (postQueryRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        
        Long id = postQueryRequest.getId();
        Long notId = postQueryRequest.getNotId();
        String searchText = postQueryRequest.getSearchText();
        String title = postQueryRequest.getTitle();
        String content = postQueryRequest.getContent();
        List<String> tagList = postQueryRequest.getTags();
        Long userId = postQueryRequest.getUserId();
        int current = postQueryRequest.getCurrent();
        int pageSize = postQueryRequest.getPageSize();
        String sortField = postQueryRequest.getSortField();
        String sortOrder = postQueryRequest.getSortOrder();
        
        // 限制分页大小
        ThrowUtils.throwIf(pageSize > 20, ErrorCode.PARAMS_ERROR);
        
        // 构建ES查询
        NativeQuery nativeQuery = buildESQuery(id, notId, searchText,
                title, content, tagList, userId, current, pageSize, sortField, sortOrder);
        
        // 执行ES搜索
        SearchHits<PostEsDTO> searchHits = elasticsearchTemplate.search(nativeQuery, PostEsDTO.class);
        
        // 转Post列表
        List<Post> postList = new ArrayList<>();
        if (searchHits.hasSearchHits()) {
            List<SearchHit<PostEsDTO>> hits = searchHits.getSearchHits();
            for (SearchHit<PostEsDTO> hit : hits) {
                PostEsDTO postEsDTO = hit.getContent();
                Post post = PostEsDTO.dtoToObj(postEsDTO);
                postList.add(post);
            }
        }
        
        // 封装分页结果
        Page<Post> postPage = new Page<>(current, pageSize, searchHits.getTotalHits());
        postPage.setRecords(postList);
        
        // 转PostVO分页
        return getPostVOPage(postPage, request);
    }

    /**
     * 构建ES查询
     */
    private NativeQuery buildESQuery(
            Long id, Long notId, String searchText, String title, String content,
            List<String> tagList, Long userId, int current, int pageSize, 
            String sortField, String sortOrder) {
        
        org.springframework.data.elasticsearch.client.elc.NativeQueryBuilder queryBuilder = 
                org.springframework.data.elasticsearch.client.elc.NativeQuery.builder();
        
        // 构建BoolQuery
        co.elastic.clients.elasticsearch._types.query_dsl.BoolQuery.Builder boolQueryBuilder = 
                new co.elastic.clients.elasticsearch._types.query_dsl.BoolQuery.Builder();
        
        // 必须条件
        boolQueryBuilder.filter(f -> f.term(t -> t.field("isDelete").value(0)));
        
        if (id != null) {
            boolQueryBuilder.filter(f -> f.term(t -> t.field("id").value(id)));
        }
        
        if (notId != null) {
            boolQueryBuilder.mustNot(mn -> mn.term(t -> t.field("id").value(notId)));
        }
        
        if (userId != null) {
            boolQueryBuilder.filter(f -> f.term(t -> t.field("userId").value(userId)));
        }
        
        // 搜索条件
        if (StringUtils.isNotBlank(searchText)) {
            boolQueryBuilder.should(s -> s.match(m -> m.field("title").query(searchText)));
            boolQueryBuilder.should(s -> s.match(m -> m.field("content").query(searchText)));
            boolQueryBuilder.minimumShouldMatch("1");
        } else {
            if (StringUtils.isNotBlank(title)) {
                boolQueryBuilder.should(s -> s.match(m -> m.field("title").query(title)));
            }
            if (StringUtils.isNotBlank(content)) {
                boolQueryBuilder.should(s -> s.match(m -> m.field("content").query(content)));
            }
            if (boolQueryBuilder.build().should().size() > 0) {
                boolQueryBuilder.minimumShouldMatch("1");
            }
        }
        
        // 标签查询
        if (CollUtil.isNotEmpty(tagList)) {
            for (String tag : tagList) {
                boolQueryBuilder.filter(f -> f.term(t -> t.field("tags").value(tag)));
            }
        }
        
        queryBuilder.withQuery(q -> q.bool(boolQueryBuilder.build()));
        
        // 分页
        queryBuilder.withPageable(PageRequest.of(current - 1, pageSize));
        
        // 排序
        if (StringUtils.isNotBlank(sortField)) {
            SortOrder esortOrder = CommonConstant.SORT_ORDER_ASC.equals(sortOrder)
                    ? SortOrder.Asc
                    : SortOrder.Desc;
            queryBuilder.withSort(s -> s.field(f -> f.field(sortField).order(esortOrder)));
        } else {
            // 默认按创建时间降序
            queryBuilder.withSort(s -> s.field(f -> f.field("createTime").order(SortOrder.Desc)));
        }
        
        return queryBuilder.build();
    }
}
