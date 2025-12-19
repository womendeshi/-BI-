package com.backend.Interceptor;

import com.backend.common.ErrorCode;
import com.backend.context.UserContext;
import com.backend.exceptions.BusinessException;
import com.backend.service.TokenBlacklistService;
import com.backend.utils.JwtTokenUtil;
import io.jsonwebtoken.Claims;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Component;
import org.springframework.util.StringUtils;
import org.springframework.web.servlet.HandlerInterceptor;

/**
 * JWT 认证拦截器
 * 拦截需要认证的接口，验证 JWT Token
 */
@Slf4j
@Component
public class JwtAuthInterceptor implements HandlerInterceptor {

    @Autowired
    private TokenBlacklistService tokenBlacklistService;

    /**
     * 请求处理前调用
     * 从请求头中获取 Token 并验证
     */
    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler) {
        // 1. 从请求头获取 Token
        String token = request.getHeader("Authorization");
        
        // 支持 Bearer Token 格式
        if (StringUtils.hasText(token) && token.startsWith("Bearer ")) {
            token = token.substring(7);
        }
        
        // 2. Token 为空，抛出未登录异常
        if (!StringUtils.hasText(token)) {
            log.warn("请求未携带 Token, URI: {}", request.getRequestURI());
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "请先登录");
        }
        
        try {
            // 3. 检查token是否在黑名单中（已注销）
            if (tokenBlacklistService.isBlacklisted(token)) {
                log.warn("Token已被注销, URI: {}", request.getRequestURI());
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "登录已失效，请重新登录");
            }
            
            // 4. 验证 Token 是否有效
            if (!JwtTokenUtil.validateToken(token)) {
                log.warn("Token 验证失败, URI: {}", request.getRequestURI());
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "登录已过期，请重新登录");
            }
            
            // 5. 检查 Token 是否过期
            if (JwtTokenUtil.isTokenExpired(token)) {
                log.warn("Token 已过期, URI: {}", request.getRequestURI());
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "登录已过期，请重新登录");
            }
            
            // 6. 解析 Token，获取用户信息
            Claims claims = JwtTokenUtil.parseToken(token);
            Long userId = claims.get("id", Long.class);
            String userAccount = claims.getSubject();
            String userRole = claims.get("userRole", String.class);
            
            // 7. 将用户信息存储到 request 中，供后续使用
            request.setAttribute("userId", userId);
            request.setAttribute("userAccount", userAccount);
            request.setAttribute("userRole", userRole);
            
            // 8. 存储到 ThreadLocal 中，方便在任何地方获取
            UserContext.setUserId(userId);
            UserContext.setUserAccount(userAccount);
            UserContext.setUserRole(userRole);
            
            log.info("Token 验证成功, userId: {}, userAccount: {}, URI: {}", userId, userAccount, request.getRequestURI());
            
            return true;
            
        } catch (BusinessException e) {
            // 业务异常直接抛出
            throw e;
        } catch (Exception e) {
            // 其他异常统一处理
            log.error("Token 解析失败: {}, URI: {}", e.getMessage(), request.getRequestURI());
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "Token 无效，请重新登录");
        }
    }
    
    /**
     * 请求处理完成后调用
     * 清理 ThreadLocal，防止内存泄漏
     */
    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler, Exception ex) {
        UserContext.clear();
    }
}
