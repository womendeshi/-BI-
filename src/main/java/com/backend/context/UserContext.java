package com.backend.context;

/**
 * 用户上下文 - 使用 ThreadLocal 存储当前登录用户信息
 * 线程安全，每个请求独立
 */
public class UserContext {
    
    private static final ThreadLocal<Long> USER_ID = new ThreadLocal<>();
    private static final ThreadLocal<String> USER_ACCOUNT = new ThreadLocal<>();
    private static final ThreadLocal<String> USER_ROLE = new ThreadLocal<>();
    
    /**
     * 设置用户ID
     */
    public static void setUserId(Long userId) {
        USER_ID.set(userId);
    }
    
    /**
     * 获取用户ID
     */
    public static Long getUserId() {
        return USER_ID.get();
    }
    
    /**
     * 设置用户账号
     */
    public static void setUserAccount(String userAccount) {
        USER_ACCOUNT.set(userAccount);
    }
    
    /**
     * 获取用户账号
     */
    public static String getUserAccount() {
        return USER_ACCOUNT.get();
    }
    
    /**
     * 设置用户角色
     */
    public static void setUserRole(String userRole) {
        USER_ROLE.set(userRole);
    }
    
    /**
     * 获取用户角色
     */
    public static String getUserRole() {
        return USER_ROLE.get();
    }
    
    /**
     * 清理当前线程的用户信息
     * 必须在请求结束时调用，防止内存泄漏
     */
    public static void clear() {
        USER_ID.remove();
        USER_ACCOUNT.remove();
        USER_ROLE.remove();
    }
}
