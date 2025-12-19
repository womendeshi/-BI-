package com.backend.service;

/**
 * Token黑名单服务
 * 用于管理已注销的token
 */
public interface TokenBlacklistService {
    
    /**
     * 将token加入黑名单
     * @param token JWT token
     */
    void addToBlacklist(String token);
    
    /**
     * 检查token是否在黑名单中
     * @param token JWT token
     * @return true-在黑名单中（已注销），false-不在黑名单中
     */
    boolean isBlacklisted(String token);
}
