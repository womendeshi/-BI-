package com.backend.controller;


import com.backend.common.BaseResponse;
import com.backend.common.ErrorCode;
import com.backend.common.ResultUtils;
import com.backend.exceptions.BusinessException;
import com.backend.model.dto.postthumbDto.PostThumbAddRequest;
import com.backend.service.PostThumbService;
import com.backend.service.UserService;
import jakarta.servlet.http.HttpServletRequest;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

@RestController
@RequestMapping("/post_thumb")
@Slf4j
public class PostThumbController {

    @Autowired
    private PostThumbService postThumbService;


    @Autowired
    private  UserService userService;

    @PostMapping("/")
    public BaseResponse<Integer> doThumb(@RequestBody PostThumbAddRequest postThumbAddRequest, HttpServletRequest request) {
            if (postThumbAddRequest == null || postThumbAddRequest.getPostId() <= 0){
                throw new BusinessException(ErrorCode.PARAMS_ERROR);
            }

            Long userId = userService.getLoginUser(request).getId();
            Integer result = postThumbService.doThumb(postThumbAddRequest.getPostId(), userId);
            return ResultUtils.success(result);

    }
}
