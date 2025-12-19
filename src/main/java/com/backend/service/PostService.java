package com.backend.service;

import com.backend.model.dto.postDto.PostEditRequest;
import com.backend.model.dto.postDto.PostQueryRequest;
import com.backend.model.dto.postDto.PostUpdateRequest;
import com.backend.model.pojo.Post;
import com.backend.model.pojo.User;
import com.backend.model.vo.PostVO;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import jakarta.servlet.http.HttpServletRequest;

/**
 * 帖子服务
 */
public interface PostService extends IService<Post> {

    /**
     * 创建帖子
     * @param post 帖子信息
     * @param loginUser 登录用户
     * @return 帖子ID
     */
    Long addPost(Post post, User loginUser);

    /**
     * 删除帖子
     * @param id 帖子ID
     * @param loginUser 登录用户
     * @return 是否成功
     */
    Boolean deletePost(Long id, User loginUser);

    /**
     * 更新帖子（管理员）
     * @param postUpdateRequest 更新请求
     * @return 是否成功
     */
    Boolean updatePost(PostUpdateRequest postUpdateRequest);

    /**
     * 编辑帖子（用户）
     * @param postEditRequest 编辑请求
     * @param loginUser 登录用户
     * @return 是否成功
     */
    Boolean editPost(PostEditRequest postEditRequest, User loginUser);

    /**
     * 根据ID获取帖子
     * @param id 帖子ID
     * @return 帖子信息
     */
    Post getPostById(Long id);

    QueryWrapper<Post> getQueryWrapper(PostQueryRequest postQueryRequest);

    Page<PostVO> getPostVOPage(Page<Post> postPage, HttpServletRequest request);

    /**
     * 使用ES搜索帖子
     * @param postQueryRequest 查询请求
     * @param request HTTP请求
     * @return 帖子分页列表
     */
    Page<PostVO> searchPostByES(PostQueryRequest postQueryRequest, HttpServletRequest request);
}
