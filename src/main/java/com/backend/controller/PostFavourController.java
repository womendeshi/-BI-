package com.backend.controller;


import com.backend.common.BaseResponse;
import com.backend.common.ErrorCode;
import com.backend.common.ResultUtils;
import com.backend.exceptions.BusinessException;
import com.backend.exceptions.ThrowUtils;
import com.backend.model.dto.postDto.PostQueryRequest;
import com.backend.model.dto.postFavourDto.PostFavourAddRequest;
import com.backend.model.dto.postFavourDto.PostFavourQueryRequest;
import com.backend.model.pojo.Post;
import com.backend.model.pojo.User;
import com.backend.model.vo.PostVO;
import com.backend.service.PostFavourService;
import com.backend.service.PostService;
import com.backend.service.UserService;
import io.swagger.v3.oas.models.security.SecurityScheme;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import org.springframework.web.bind.annotation.*;

@RequestMapping("/postFavour")
@RestController
@Slf4j
public class PostFavourController {
    @Autowired
    private PostFavourService postFavourService;

    @Autowired
    private UserService userService;

    /**
     * 收藏/取消收藏帖子
     */
    @PostMapping("/")
    public BaseResponse<Integer> doPostFavour(@RequestBody PostFavourAddRequest postFavourRequest,
                                              HttpServletRequest  request){
        if (postFavourRequest == null || postFavourRequest.getPostId() <= 0) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        User loginUser = userService.getLoginUser(request);
        long postId = postFavourRequest.getPostId();
        int result = postFavourService.doPostFavour(postId, loginUser);
        return ResultUtils.success(result);
    }

    /**
     * 获取我的收藏列表
     */
    @PostMapping("/list/page")
    public BaseResponse<Page<PostVO>> listFavourPostByPage(@RequestBody PostQueryRequest postQueryRequest,
                                                           HttpServletRequest  request){
        Page<PostVO> postVOPage = postFavourService.listMyFavourPostByPage(postQueryRequest, request);
        return ResultUtils.success(postVOPage);
    }

    /**
     * 获取用户收藏的帖子列表
     */
    @PostMapping("/list/page/user")
    public BaseResponse<Page<PostVO>> listUserFavourPostByPage(@RequestBody PostFavourQueryRequest postFavourQueryRequest,
                                                                HttpServletRequest request) {
        Page<PostVO> postVOPage = postFavourService.listUserFavourPostByPage(postFavourQueryRequest, request);
        return ResultUtils.success(postVOPage);
    }

}
