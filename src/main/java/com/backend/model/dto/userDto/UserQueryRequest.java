package com.backend.model.dto.userDto;

import jakarta.validation.constraints.Max;
import jakarta.validation.constraints.Min;
import jakarta.validation.constraints.Pattern;
import lombok.Data;

import java.io.Serializable;

/**
 * 用户查询请求
 *
 * @author <a href="https://github.com/liyupi">程序员鱼皮</a>
 * @from <a href="https://yupi.icu">编程导航知识星球</a>
 */
@Data
public class UserQueryRequest implements Serializable {
    /**
     * id
     */
    private Long id;

    /**
     * 开放平台id
     */
    private String unionId;

    /**
     * 公众号openId
     */
    private String mpOpenId;

    /**
     * 用户昵称
     */
    private String userName;

    /**
     * 简介
     */
    private String userProfile;

    /**
     * 用户角色：user/admin/ban
     */
    private String userRole;

    /**
     * 当前页号
     */
    @Min(value = 1, message = "当前页号不能小于1")
    private int current = 1;

    /**
     * 页面大小
     */
    @Min(value = 1, message = "页面大小不能小于1")
    @Max(value = 100, message = "页面大小不能超过100")
    private int pageSize = 10;

    /**
     * 排序字段
     */
    private String sortField;

    /**
     * 排序顺序（升序/降序）
     */
    @Pattern(regexp = "^(ascend|descend)$", message = "排序顺序只能是 ascend 或 descend")
    private String sortOrder;

    private static final long serialVersionUID = 1L;
}