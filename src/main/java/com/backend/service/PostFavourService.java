package com.backend.service;


import com.backend.model.dto.postDto.PostQueryRequest;
import com.backend.model.dto.postFavourDto.PostFavourQueryRequest;
import com.backend.model.pojo.Post;
import com.backend.model.pojo.PostFavour;
import com.backend.model.pojo.User;
import com.backend.model.vo.PostVO;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.IService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.servlet.http.HttpServletRequest;

public interface PostFavourService extends IService<PostFavour> {
    int doPostFavour(long postId, User loginUser);

    int doPostFavourInner(long postId, Long userId);

    Page<Post> listFavourPostByPage(Page<Post> page, QueryWrapper<Post> queryWrapper, Long userId);

    /**
     * 分页获取当前登录用户收藏的帖子列表
     */
    Page<PostVO> listMyFavourPostByPage(PostQueryRequest postQueryRequest, HttpServletRequest request);

    /**
     * 分页获取用户收藏的帖子列表
     */
    Page<PostVO> listUserFavourPostByPage(PostFavourQueryRequest postFavourQueryRequest, HttpServletRequest request);
}
