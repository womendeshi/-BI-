package com.backend.service;

import com.backend.model.pojo.PostThumb;
import com.baomidou.mybatisplus.extension.service.IService;

public interface PostThumbService extends IService<PostThumb> {
    Integer doThumb(Long postId, Long userId);

    int doPostThumbInner(long userId, long postId);
}
