package com.backend.mapper;

import com.backend.model.pojo.User;
import com.baomidou.mybatisplus.core.mapper.BaseMapper;
import org.apache.ibatis.annotations.Mapper;

/**
 * 用户Mapper
 */
@Mapper
public interface Usermapper extends BaseMapper<User> {
}
