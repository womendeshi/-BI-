package com.backend.service.impl;

import com.backend.config.GlobalConfig;
import com.backend.service.TokenBlacklistService;
import com.backend.utils.JwtTokenUtil;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;

import java.util.concurrent.TimeUnit;

/**
 * Token黑名单服务实现类
 * 使用Redis存储已注销的token
 */
@Service
public class TokenBlacklistServiceImpl implements TokenBlacklistService {

    @Autowired
    private StringRedisTemplate stringRedisTemplate;
    @Override
    public void addToBlacklist(String token) {
        // 获取token剩余有效时间
        long remainingTime = JwtTokenUtil.getRemainingTime(token);
        
        if (remainingTime > 0) {
            String key = GlobalConfig.BLACKLIST_PREFIX + token;
            stringRedisTemplate.opsForValue().set(key, "1", remainingTime, TimeUnit.MILLISECONDS);
        }
    }

    @Override
    public boolean isBlacklisted(String token) {
        String key = GlobalConfig.BLACKLIST_PREFIX + token;
        return Boolean.TRUE.equals(stringRedisTemplate.hasKey(key));
    }
}
