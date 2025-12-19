package com.backend.model.dto.chartDto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 创建请求
 */
@Data
public class ChartAddRequest implements Serializable {

    /**
     * 图表名称
     */
    @NotBlank(message = "图表名称不能为空")
    @Size(max = 100, message = "图表名称不能超过100个字符")
    private String name;

    /**
     * 分析目标
     */
    @NotBlank(message = "分析目标不能为空")
    @Size(max = 500, message = "分析目标不能超过500个字符")
    private String goal;



    /**
     * 图表数据
     */
    @NotBlank(message = "图表数据不能为空")
    private String chartData;

    /**
     * 图表类型
     */
    @NotBlank(message = "图表类型不能为空")
    @Size(max = 50, message = "图表类型不能超过50个字符")
    private String chartType;



    private static final long serialVersionUID = 1L;
}