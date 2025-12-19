package com.backend.controller;


import cn.hutool.json.JSONUtil;
import com.backend.annotation.AuthCheck;
import com.backend.common.BaseResponse;
import com.backend.common.DeleteRequest;
import com.backend.common.ErrorCode;
import com.backend.common.ResultUtils;
import com.backend.constant.UserConstant;
import com.backend.exceptions.BusinessException;
import com.backend.exceptions.ThrowUtils;
import com.backend.model.dto.postDto.PostAddRequest;
import com.backend.model.dto.postDto.PostEditRequest;
import com.backend.model.dto.postDto.PostQueryRequest;
import com.backend.model.dto.postDto.PostUpdateRequest;
import com.backend.model.pojo.Post;
import com.backend.model.pojo.User;
import com.backend.model.vo.PostVO;
import com.backend.service.PostService;
import com.backend.service.UserService;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.List;

@RestController
@RequestMapping("/api/post")
@Slf4j
public class PostController {

    @Autowired
    private PostService postService;

    @Autowired
    private UserService userService;

    /**
     * 创建帖子
     */
    @PostMapping("/add")
    public BaseResponse<Long> addPost(@Valid @RequestBody PostAddRequest postAddRequest, HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        Post post = new Post();
        BeanUtils.copyProperties(postAddRequest, post);
        List<String> tags = postAddRequest.getTags();
        if (tags != null) {
            post.setTags(JSONUtil.toJsonStr(tags));
        }
        
        Long postId = postService.addPost(post, loginUser);
        return ResultUtils.success(postId);
    }

    /**
     * 删除帖子
     */
    @PostMapping("/delete")
    public BaseResponse<Boolean> deletePost(@RequestBody DeleteRequest deleteRequest, HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        Boolean result = postService.deletePost(deleteRequest.getId(), loginUser);
        return ResultUtils.success(result);
    }

    /**
     * 更新帖子（仅管理员）
     */
    @PostMapping("/update")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Boolean> updatePost(@Valid @RequestBody PostUpdateRequest postUpdateRequest) {
        Boolean result = postService.updatePost(postUpdateRequest);
        return ResultUtils.success(result);
    }

    /**
     * 根据id获取帖子
     */
    @GetMapping("/get")
    public BaseResponse<Post> getPostById(@RequestParam("id") Long id) {
        Post post = postService.getPostById(id);
        return ResultUtils.success(post);
    }

    /**
     * 编辑帖子（用户）
     */
    @PostMapping("/edit")
    public BaseResponse<Boolean> editPost(@Valid @RequestBody PostEditRequest postEditRequest,
                                          HttpServletRequest request) {
        User loginUser = userService.getLoginUser(request);
        Boolean result = postService.editPost(postEditRequest, loginUser);
        return ResultUtils.success(result);
    }



    /**
     * 分页获取帖子列表 -- 管理员
     *
     * */

    @PostMapping("/list/page")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Page<Post>> listPostByPage(@RequestBody PostQueryRequest postQueryRequest) {
        if (postQueryRequest == null){
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        long current = postQueryRequest.getCurrent();
        long size = postQueryRequest.getPageSize();

        ThrowUtils.throwIf(size > 20, ErrorCode.PARAMS_ERROR);
        Page<Post> postPage = postService.page(new Page<>(current, size), postService.getQueryWrapper(postQueryRequest));
        return ResultUtils.success(postPage);

    }

    /**
     * 分页获取列表--用户
     * (用户)
     */
    @PostMapping("/list/page/vo")
    public BaseResponse<Page<PostVO>> listPostByPageVo(@RequestBody PostQueryRequest postQueryRequest,
                                                               HttpServletRequest  request) {
        if(postQueryRequest == null){
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        long current = postQueryRequest.getCurrent();
        int pageSize = postQueryRequest.getPageSize();
        ThrowUtils.throwIf(pageSize > 20, ErrorCode.PARAMS_ERROR);
        Page<Post> postPage = postService.page(new Page<>(current, pageSize), postService.getQueryWrapper(postQueryRequest));
        return ResultUtils.success(postService.getPostVOPage(postPage, request));

    }

    /**
     * 使用ES搜索帖子（用户）
     */
    @PostMapping("/search/page/vo")
    public BaseResponse<Page<PostVO>> searchPostByES(@RequestBody PostQueryRequest postQueryRequest,
                                                      HttpServletRequest request) {
        if (postQueryRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        Page<PostVO> postVOPage = postService.searchPostByES(postQueryRequest, request);
        return ResultUtils.success(postVOPage);
    }



}
