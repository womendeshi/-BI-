package com.backend.service.impl;

import com.backend.common.ErrorCode;
import com.backend.exceptions.BusinessException;
import com.backend.exceptions.ThrowUtils;
import com.backend.mapper.PostFavourMapper;
import com.backend.model.dto.postDto.PostQueryRequest;
import com.backend.model.dto.postFavourDto.PostFavourQueryRequest;
import com.backend.model.pojo.Post;
import com.backend.model.pojo.PostFavour;
import com.backend.model.pojo.User;
import com.backend.model.vo.PostVO;
import com.backend.service.PostFavourService;
import com.backend.service.PostService;
import com.backend.service.UserService;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.aop.framework.AopContext;
import org.springframework.beans.factory.annotation.Autowired;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.stereotype.Service;

import java.util.List;
import java.util.stream.Collectors;

@Service
public class PostFavourImpl extends ServiceImpl<PostFavourMapper, PostFavour>
        implements PostFavourService {

    @Autowired
    private PostService postService;
    
    @Autowired
    private UserService userService;
    @Override
    public int doPostFavour(long postId, User loginUser) {
        Post post = postService.getPostById(postId);
        if (post == null){
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR);
        }

        Long userId = loginUser.getId();

        PostFavourService postFavourService = (PostFavourService) AopContext.currentProxy();

        synchronized (String.valueOf(postId).intern()){
            return postFavourService.doPostFavourInner(postId, userId);
        }

    }

    @Override
    public int doPostFavourInner(long postId, Long userId) {
        PostFavour postFavour = new PostFavour();
        postFavour.setPostId(postId);
        postFavour.setUserId(userId);
        QueryWrapper<PostFavour> queryWrapper = new QueryWrapper<>(postFavour);
        PostFavour oldFavour = this.getOne(queryWrapper);
        boolean result;
        if(oldFavour != null){
            result = this.remove(queryWrapper);
            if(result){
                postService.update().eq("id", postId)
                        .gt("favourNum", 0)
                        .setSql("favourNum = favourNum - 1")
                        .update();
                return result ? -1 : 0;
            }else  {
                throw new BusinessException(ErrorCode.SYSTEM_ERROR);
            }
        }else {
            result = this.save(postFavour);
            if(result){
                postService.update().eq("id", postId)
                        .gt("favourNum", 0)
                        .setSql("favourNum = favourNum + 1")
                        .update();
                return result ? 1 : 0;
            }else  {
                throw new BusinessException(ErrorCode.SYSTEM_ERROR);
            }
        }
    }

    @Override
    public Page<Post> listFavourPostByPage(Page<Post> page, QueryWrapper<Post> queryWrapper, Long userId) {
        if (userId == null) {
            return new Page<>();
        }
        // 查询用户收藏的帖子ID列表
        QueryWrapper<PostFavour> favourQueryWrapper = new QueryWrapper<>();
        favourQueryWrapper.eq("userId", userId);
        favourQueryWrapper.select("postId");
        
        // 获取收藏的帖子ID列表
        List<PostFavour> postFavourList = this.list(favourQueryWrapper);
        if (postFavourList == null || postFavourList.isEmpty()) {
            return new Page<>();
        }
        
        // 提取帖子ID
        List<Long> postIds = postFavourList.stream()
                .map(PostFavour::getPostId)
                .collect(Collectors.toList());
        
        // 根据帖子ID查询帖子详情，并应用额外的查询条件
        queryWrapper.in("id", postIds);
        return postService.page(page, queryWrapper);
    }

    @Override
    public Page<PostVO> listMyFavourPostByPage(PostQueryRequest postQueryRequest, HttpServletRequest request) {
        if (postQueryRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        User loginUser = userService.getLoginUser(request);
        long current = postQueryRequest.getCurrent();
        long size = postQueryRequest.getPageSize();
        ThrowUtils.throwIf(size > 20, ErrorCode.PARAMS_ERROR);
        
        Page<Post> postPage = this.listFavourPostByPage(new Page<>(current, size),
                postService.getQueryWrapper(postQueryRequest), loginUser.getId());
        return postService.getPostVOPage(postPage, request);
    }

    @Override
    public Page<PostVO> listUserFavourPostByPage(PostFavourQueryRequest postFavourQueryRequest, HttpServletRequest request) {
        if (postFavourQueryRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        long current = postFavourQueryRequest.getCurrent();
        long size = postFavourQueryRequest.getPageSize();
        Long userId = postFavourQueryRequest.getUserId();
        
        // 限制分页大小
        ThrowUtils.throwIf(size > 20, ErrorCode.PARAMS_ERROR);
        // 如果没有指定userId，则查询当前登录用户的收藏
        if (userId == null) {
            User loginUser = userService.getLoginUser(request);
            userId = loginUser.getId();
        }
        
        // 获取帖子查询条件
        PostQueryRequest postQueryRequest = postFavourQueryRequest.getPostQueryRequest();
        if (postQueryRequest == null) {
            postQueryRequest = new PostQueryRequest();
        }
        
        Page<Post> postPage = this.listFavourPostByPage(new Page<>(current, size),
                postService.getQueryWrapper(postQueryRequest), userId);
        return postService.getPostVOPage(postPage, request);
    }
}
