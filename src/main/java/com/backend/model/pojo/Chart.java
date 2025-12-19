package com.backend.model.pojo;

import com.baomidou.mybatisplus.annotation.*;
import lombok.Data;

import java.io.Serializable;
import java.util.Date;

/**
 * 图表信息表
 * @TableName chart
 */
@TableName(value ="chart")
@Data
public class Chart implements Serializable {
    /**
     * id
     */
    @TableId(type = IdType.AUTO)
    @TableField("id")
    private Long id;

    /**
     * 分析目标
     */
    @TableField("goal")
    private String goal;

    /**
     * 图表名称
     */
    @TableField("name")
    private String name;

    /**
     * 图表数据
     */
    @TableField("chartData")
    private String chartData;

    /**
     * 图表类型
     */
    @TableField("chartType")
    private String chartType;

    /**
     * 生成的图表数据
     */
    @TableField("genChart")
    private String genChart;

    /**
     * 生成的分析结论
     */
    @TableField("genResult")
    private String genResult;

    /**
     * wait,running,succeed,failed
     */
    @TableField("status")
    private String status;

    /**
     * 执行信息
     */
    @TableField("execMessage")
    private String execMessage;

    /**
     * 创建用户 id
     */
    @TableField("userId")
    private Long userId;

    /**
     * 创建时间
     */
    @TableField("createTime")
    private Date createTime;

    /**
     * 更新时间
     */
    @TableField("updateTime")
    private Date updateTime;

    /**
     * 是否删除
     */
    @TableLogic
    @TableField("is_delete")
    private Integer isDelete;

    @TableField(exist = false)
    private static final long serialVersionUID = 1L;
}