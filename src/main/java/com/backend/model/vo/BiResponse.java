package com.backend.model.vo;

import lombok.Data;

/**
 * Bi 的返回结果
 */
@Data
public class BiResponse {

    private String genChart;

    private String genResult;

    private Long chartId;

    /**
     * 生成状态（用于异步轮训）
     */
    private String status;
}
