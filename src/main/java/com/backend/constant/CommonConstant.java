package com.backend.constant;

/**
 * 通用常量
 */
public final class CommonConstant {

    /**
     * 私有构造函数，防止实例化
     */
    private CommonConstant() {
        throw new AssertionError("Cannot instantiate constant class");
    }

    /**
     * 升序
     */
    public static final String SORT_ORDER_ASC = "ascend";

    /**
     * 降序
     */
    public static final String SORT_ORDER_DESC = "descend";
}
