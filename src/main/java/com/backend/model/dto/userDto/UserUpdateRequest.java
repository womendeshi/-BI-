package com.backend.model.dto.userDto;

import jakarta.validation.constraints.NotNull;
import jakarta.validation.constraints.Pattern;
import jakarta.validation.constraints.Size;
import lombok.Data;

import java.io.Serializable;

/**
 * 用户更新请求
 */
@Data
public class UserUpdateRequest implements Serializable {
    /**
     * id
     */
    @NotNull(message = "用户ID不能为空")
    private Long id;

    /**
     * 用户昵称
     */
    @Size(max = 50, message = "用户昵称不能超过50个字符")
    private String userName;

    /**
     * 用户头像
     */
    @Size(max = 500, message = "用户头像URL不能超过500个字符")
    private String userAvatar;


    /**
     * 用户角色：user/admin/ban
     */
    @Pattern(regexp = "^(user|admin|ban)$", message = "用户角色只能是 user、admin 或 ban")
    private String userRole;

    private static final long serialVersionUID = 1L;
}