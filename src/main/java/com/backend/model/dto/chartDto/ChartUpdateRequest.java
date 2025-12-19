package com.backend.model.dto.chartDto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 更新请求
 */
@Data
public class ChartUpdateRequest implements Serializable {
    @NotNull(message = "图表ID不能为空")
    private Long id;

    @Size(max = 100, message = "图表名称不能超过100个字符")
    private String name;

    /**
     * 分析目标
     */
    @Size(max = 500, message = "分析目标不能超过500个字符")
    private String goal;

    /**
     * 图表数据
     */
    private String chartData;

    /**
     * 图表类型
     */
    @Size(max = 50, message = "图表类型不能超过50个字符")
    private String chartType;

    private static final long serialVersionUID = 1L;
}