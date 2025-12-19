package com.backend.aop;

import com.backend.annotation.AuthCheck;
import com.backend.common.ErrorCode;
import com.backend.context.UserContext;
import com.backend.exceptions.BusinessException;
import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

/**
 * 权限校验AOP
 * 拦截@AuthCheck注解，进行权限验证
 */
@Aspect
@Component
@Slf4j
public class AuthCheckAspect {

    /**
     * 执行权限校验
     */
    @Around("@annotation(authCheck)")
    public Object doAuthCheck(ProceedingJoinPoint joinPoint, AuthCheck authCheck) throws Throwable {
        // 1. 获取需要的角色
        String mustRole = authCheck.mustRole();
        
        // 2. 从ThreadLocal获取当前用户角色
        String userRole = UserContext.getUserRole();
        
        // 3. 未登录
        if (userRole == null) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "未登录");
        }
        
        // 4. 校验角色
        if (!mustRole.equals(userRole)) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "无权限访问");
        }
        
        // 5. 校验通过，执行方法
        return joinPoint.proceed();
    }
}
