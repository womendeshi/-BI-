package com.backend.model.dto.userDto;

import jakarta.validation.constraints.NotBlank;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import java.io.Serializable;
import lombok.Data;

/**
 * 用户创建请求
 *
 * @author <a href="https://github.com/liyupi">程序员鱼皮</a>
 * @from <a href="https://yupi.icu">编程导航知识星球</a>
 */
@Data
public class UserAddRequest implements Serializable {

    /**
     * 用户昵称
     */
    @Size(max = 50, message = "昵称长度不能超过50位")
    private String userName;

    /**
     * 账号
     */
    @NotBlank(message = "账号不能为空")
    @Size(min = 4, max = 16, message = "账号长度必须在4-16位之间")
    @Pattern(regexp = "^[a-zA-Z0-9_]+$", message = "账号只能包含字母、数字和下划线")
    private String userAccount;

    /**
     * 用户头像
     */
    @Size(max = 500, message = "头像地址长度不能超过500位")
    private String userAvatar;

    /**
     * 用户角色: user, admin
     */
    @NotBlank(message = "用户角色不能为空")
    @Pattern(regexp = "^(user|admin)$", message = "用户角色只能为user或admin")
    private String userRole;

    private static final long serialVersionUID = 1L;
}