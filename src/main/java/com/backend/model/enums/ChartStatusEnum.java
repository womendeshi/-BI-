package com.backend.model.enums;

import lombok.Getter;

/**
 * 图表状态枚举
 */
@Getter
public enum ChartStatusEnum {
    
    /**
     * 等待中
     */
    WAIT("wait", "等待中"),
    
    /**
     * 执行中
     */
    RUNNING("running", "执行中"),
    
    /**
     * 成功
     */
    SUCCEED("succeed", "成功"),
    
    /**
     * 失败
     */
    FAILED("failed", "失败");
    
    private final String value;
    private final String text;
    
    ChartStatusEnum(String value, String text) {
        this.value = value;
        this.text = text;
    }
}
