package com.backend.model.dto.chartDto;

import com.backend.common.PageRequest;
import lombok.Data;
import lombok.EqualsAndHashCode;

import java.io.Serializable;

/**
 * 图表查询请求
 */
@EqualsAndHashCode(callSuper = true)
@Data
public class ChartQueryRequest extends PageRequest implements Serializable {
    
    /**
     * 图表ID（精确查询）
     */
    private Long id;

    /**
     * 图表名称（模糊查询）
     */
    private String name;

    /**
     * 分析目标（模糊查询）
     */
    private String goal;

    /**
     * 图表类型（精确查询）
     */
    private String chartType;

    /**
     * 状态（精确查询）
     */
    private String status;

    /**
     * 创建者用户ID（精确查询，查询某个用户创建的所有图表）
     */
    private Long userId;

    private static final long serialVersionUID = 1L;
}
