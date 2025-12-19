package com.backend.service.impl;

import cn.hutool.core.collection.CollUtil;
import com.backend.common.ErrorCode;
import com.backend.constant.CommonConstant;
import com.backend.constant.UserConstant;
import com.backend.exceptions.BusinessException;
import com.backend.mapper.Usermapper;
import com.backend.model.dto.userDto.UserQueryRequest;
import com.backend.model.dto.userDto.UserUpdateRequest;
import com.backend.model.pojo.User;
import com.backend.model.vo.LoginUserVO;
import com.backend.model.vo.UserVO;
import com.backend.service.UserService;
import com.backend.utils.AliyunOSSOperator;
import com.backend.utils.JwtTokenUtil;
import com.backend.utils.SqlUtils;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import jakarta.servlet.http.HttpServletRequest;
import org.apache.commons.lang3.StringUtils;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;
import org.springframework.beans.BeanUtils;
import org.springframework.stereotype.Service;
import org.springframework.util.DigestUtils;
import org.springframework.web.multipart.MultipartFile;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 用户服务实现类
 */
@Service
public class userServiceImpl extends ServiceImpl<Usermapper, User> implements UserService {

    private static final Logger log = LoggerFactory.getLogger(userServiceImpl.class);

    // 注入阿里云OSS操作工具类
    private final AliyunOSSOperator aliyunOSSOperator;

    // 通过构造函数注入
    public userServiceImpl(AliyunOSSOperator aliyunOSSOperator) {
        this.aliyunOSSOperator = aliyunOSSOperator;
    }


    public static final String SALT = "bi";
    /**
     * 用户注册
     * @param userAccount 用户账号
     * @parm userPassword 用户密码
    * */
    @Override
    public long userRegister(String userAccount, String userPassword, String checkPassword) {
        if(!userPassword.equals(checkPassword)){
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "两次输入的密码不一致");
        }
        synchronized (userAccount.intern()){
            QueryWrapper<User> queryWrapper = new QueryWrapper<>();
            queryWrapper.eq("userAccount", userAccount);
            long count = this.count(queryWrapper);
            if(count > 0){
                throw new BusinessException(ErrorCode.PARAMS_ERROR, "账号已存在");
            }
            String encryptPassword = DigestUtils.md5DigestAsHex(userPassword.getBytes());
            User user = new User();
            user.setUserAccount(userAccount);
            user.setUserPassword(encryptPassword);
            user.setUserRole(UserConstant.DEFAULT_ROLE); // 使用常量设置默认角色
            boolean saveResult = this.save(user);
            if (!saveResult){
                throw new BusinessException(ErrorCode.SYSTEM_ERROR, "注册失败");
            }

            return user.getId();

        }
    }

    /**
     * 用户登录
     * @param userAccount 用户账号
     * @param userPassword 用户密码
     * @return 登录用户VO
     */
    @Override
    public LoginUserVO userLogin(String userAccount, String userPassword) {
        // 1. 密码加密（需要和注册时一样加密后再查询）
        String encryptPassword = DigestUtils.md5DigestAsHex(userPassword.getBytes());
        
        // 2. 查询用户
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq("userAccount", userAccount);
        queryWrapper.eq("userPassword", encryptPassword);

        User user = this.getOne(queryWrapper);
        if (user == null){
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "账号不存在或密码错误");
        }

        // 3. 生成Token
        Map<String,Object> claims = new HashMap<>();
        claims.put("id", user.getId());
        claims.put("username", user.getUserAccount());
        claims.put("userRole", user.getUserRole());

        String token = JwtTokenUtil.generateToken(user.getUserAccount(), claims);

        // 4. 转换为VO对象
        LoginUserVO loginUserVO = this.getLoginUserVo(user);
        // 5. 设置token
        loginUserVO.setToken(token);
        
        return loginUserVO;
    }

    /**
     * 获取当前登录用户
     * @param request HTTP请求
     * @return 当前用户
     */
    @Override
    public User getLoginUser(HttpServletRequest request) {
        Long userId = (Long) request.getAttribute("userId");
        
        if (userId == null) {
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR, "未登录");
        }
        
        // 从数据库查询用户
        User user = this.getById(userId);
        if (user == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "用户不存在");
        }
        
        return user;
    }

    /**
     * 将User实体转换为LoginUserVO（脱敏）
     * @param user 用户实体
     * @return 登录用户VO（不含敏感信息）
     */
    @Override
    public LoginUserVO getLoginUserVo(User user) {
        if (user == null) {
            return null;
        }
        LoginUserVO loginUserVO = new LoginUserVO();
        BeanUtils.copyProperties(user, loginUserVO);
        return loginUserVO;
    }

    @Override
    public QueryWrapper<User> getQueryWrapper(UserQueryRequest userQueryRequest) {
        if(userQueryRequest == null){
            throw new BusinessException(ErrorCode.PARAMS_ERROR, "请求参数为空");
        }
        Long id = userQueryRequest.getId();
        String unionId = userQueryRequest.getUnionId();
        String mpOpenId = userQueryRequest.getMpOpenId();
        String userName = userQueryRequest.getUserName();
        String userProfile = userQueryRequest.getUserProfile();
        String userRole = userQueryRequest.getUserRole();
        String sortField = userQueryRequest.getSortField();
        String sortOrder = userQueryRequest.getSortOrder();
        QueryWrapper<User> queryWrapper = new QueryWrapper<>();
        queryWrapper.eq(id != null, "id", id);
        queryWrapper.eq(StringUtils.isNotBlank(unionId), "unionId", unionId);
        queryWrapper.eq(StringUtils.isNotBlank(mpOpenId), "mpOpenId", mpOpenId);
        queryWrapper.eq(StringUtils.isNotBlank(userRole), "userRole", userRole);
        queryWrapper.like(StringUtils.isNotBlank(userProfile), "userProfile", userProfile);
        queryWrapper.like(StringUtils.isNotBlank(userName), "userName", userName);
        queryWrapper.orderBy(SqlUtils.validSortField(sortField), sortOrder.equals(CommonConstant.SORT_ORDER_ASC),
                sortField);
        return queryWrapper;




    }

    @Override
    public UserVO getUserVO(User user) {
        if (user == null){
            return null;
        }
        UserVO userVO = new UserVO();
        BeanUtils.copyProperties(user, userVO);
        return userVO;
    }

    @Override
    public List<UserVO> getUserVO(List<User> userPage) {
        if (CollUtil.isEmpty(userPage)){
            return new ArrayList<>();
        }
        return userPage.stream().map(this::getUserVO).collect(Collectors.toList());
    }
    
    /**
     * 更新用户信息（包含头像上传）
     * @param userUpdateRequest 用户更新请求
     * @param avatarFile 头像文件
     * @return 是否更新成功
     */
    @Override
    public boolean updateUserWithAvatar(UserUpdateRequest userUpdateRequest, MultipartFile avatarFile) {
        // 参数校验
        if (userUpdateRequest == null) {
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        
        // 获取原用户信息
        User originalUser = this.getById(userUpdateRequest.getId());
        if (originalUser == null) {
            throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "用户不存在");
        }
        
        // 处理头像上传
        String avatarUrl = null;
        if (avatarFile != null && !avatarFile.isEmpty()) {
            try {
                // 如果原用户有头像，则先删除旧头像
                if (originalUser.getUserAvatar() != null && !originalUser.getUserAvatar().isEmpty()) {
                    try {
                        aliyunOSSOperator.deleteFile(originalUser.getUserAvatar());
                    } catch (Exception e) {
                        log.warn("删除旧头像失败: {}", e.getMessage());
                    }
                }
                
                // 上传新头像到阿里云OSS
                avatarUrl = aliyunOSSOperator.upload(avatarFile);
            } catch (Exception e) {
                throw new BusinessException(ErrorCode.OPERATION_ERROR, "头像上传失败: " + e.getMessage());
            }
        }
        
        // 构造用户对象
        User user = new User();
        user.setId(userUpdateRequest.getId());
        user.setUserName(userUpdateRequest.getUserName());
        user.setUserRole(userUpdateRequest.getUserRole());
        
        // 如果有新头像URL，则更新头像字段
        if (avatarUrl != null) {
            user.setUserAvatar(avatarUrl);
        } else {
            // 如果没有上传新头像，则保留原头像URL（从请求中获取）
            user.setUserAvatar(userUpdateRequest.getUserAvatar());
        }
        
        // 更新用户信息
        boolean result = this.updateById(user);
        if (!result) {
            throw new BusinessException(ErrorCode.OPERATION_ERROR, "用户信息更新失败");
        }
        
        return result;
    }
}