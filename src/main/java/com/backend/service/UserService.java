package com.backend.service;

import com.backend.model.dto.userDto.UserQueryRequest;
import com.backend.model.pojo.User;
import com.backend.model.vo.LoginUserVO;
import com.backend.model.vo.UserVO;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.IService;
import jakarta.servlet.http.HttpServletRequest;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 用户服务接口
 */
public interface UserService extends IService<User> {
    long userRegister(String userAccount, String userPassword, String checkPassword);

    LoginUserVO userLogin(String userAccount, String userPassword);

    User getLoginUser(HttpServletRequest request);
    
    LoginUserVO getLoginUserVo(User user);

    QueryWrapper<User> getQueryWrapper(UserQueryRequest userQueryRequest);

    UserVO getUserVO(User user);

    List<UserVO> getUserVO(List<User> userPage);
    
    /**
     * 更新用户信息（包含头像上传）
     * @param userUpdateRequest 用户更新请求
     * @param avatarFile 头像文件
     * @return 是否更新成功
     */
    boolean updateUserWithAvatar(com.backend.model.dto.userDto.UserUpdateRequest userUpdateRequest, MultipartFile avatarFile);
}