package com.backend.service.impl;

import com.backend.common.ErrorCode;
import com.backend.exceptions.BusinessException;
import com.backend.mapper.PostThumbMapper;
import com.backend.model.pojo.Post;
import com.backend.model.pojo.PostThumb;
import com.backend.service.PostService;
import com.backend.service.PostThumbService;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.aop.framework.AopContext;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class PostThumbServiceImpl extends ServiceImpl<PostThumbMapper, PostThumb> implements PostThumbService {

    @Autowired
    private PostService postService;
    @Override
    public Integer doThumb(Long postId, Long userId) {
        Post post = postService.getPostById(postId);
        if (post == null){
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR);
        }

        PostThumbService postThumbService = (PostThumbService) AopContext.currentProxy();
        synchronized (String.valueOf(userId).intern()) {
            return postThumbService.doPostThumbInner(userId, postId);
        }

    }

    @Override
    @Transactional(rollbackFor = Exception.class)
    public int doPostThumbInner(long userId, long postId) {
        PostThumb postThumb = new PostThumb();
        postThumb.setUserId(userId);
        postThumb.setPostId(postId);
        QueryWrapper<PostThumb> postThumbQueryWrapper = new QueryWrapper<>();
        PostThumb oldThumb = this.getOne(postThumbQueryWrapper);
        boolean result;
        if (oldThumb != null) {
            result = this.remove(postThumbQueryWrapper);
            if (result) {
                postService.update().eq("id", postId)
                        .gt("thumbNum", 0)
                        .setSql("thumbNum = thumbNum - 1")
                        .update();
                return result ? -1 : 0;
            }else {
                throw new BusinessException(ErrorCode.OPERATION_ERROR);
            }
        }else {
            result = this.save(postThumb);
            if (result) {
                postService.update().eq("id", postId)
                        .gt("thumbNum", 0)
                        .setSql("thumbNum = thumbNum + 1")
                        .update();
                return result ? 1 : 0;
            }else {
                throw new BusinessException(ErrorCode.OPERATION_ERROR);
            }
        }
    }
}
