package com.backend.aop;

import lombok.extern.slf4j.Slf4j;
import org.aspectj.lang.ProceedingJoinPoint;
import org.aspectj.lang.annotation.Around;
import org.aspectj.lang.annotation.Aspect;
import org.springframework.stereotype.Component;

@Aspect
@Component
@Slf4j
public class LogInterceptor {

    /**
     * 只记录：URL + 耗时 + 异常（最实用的信息）
     */
    @Around("execution(* com.backend.controller.*.*(..))")
    public Object simpleLog(ProceedingJoinPoint point) throws Throwable {
        long startTime = System.currentTimeMillis();
        String methodName = point.getSignature().getName();

        try {
            Object result = point.proceed();
            long cost = System.currentTimeMillis() - startTime;

            // 只记录超过100ms的慢请求（调试时关注性能）
            if (cost > 100) {
                log.debug("✅ [{}] cost {}ms", methodName, cost);
            }
            return result;

        } catch (Exception e) {
            long cost = System.currentTimeMillis() - startTime;
            // 记录异常（最重要！排查bug用）
            log.error("❌ [{}] failed in {}ms: {}", methodName, cost, e.getMessage());
            throw e;
        }
    }
}
