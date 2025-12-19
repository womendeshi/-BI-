package com.backend.controller;

import com.backend.annotation.AuthCheck;
import com.backend.common.BaseResponse;
import com.backend.common.DeleteRequest;
import com.backend.common.ErrorCode;
import com.backend.common.ResultUtils;
import com.backend.constant.UserConstant;
import com.backend.exceptions.BusinessException;
import com.backend.exceptions.ThrowUtils;
import com.backend.model.dto.chartDto.ChartAddRequest;
import com.backend.model.dto.chartDto.ChartQueryRequest;
import com.backend.model.dto.chartDto.ChartUpdateRequest;
import com.backend.model.dto.chartDto.GenChartByAiRequest;
import com.backend.model.pojo.Chart;
import com.backend.model.pojo.User;
import com.backend.model.vo.BiResponse;
import com.backend.model.vo.ChartVO;
import com.backend.service.ChartService;
import com.backend.service.UserService;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.validation.Valid;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

@RestController
@RequestMapping("/api/chart")
@Slf4j
public class ChartController {

    @Autowired
    private UserService userService;

    @Autowired
    private ChartService chartService;


    /**
     * 创建图表
     */
    @PostMapping("/add")
    public BaseResponse<Long> addChart(@Valid @RequestBody ChartAddRequest chartAddRequest, HttpServletRequest request){
        User loginUser = userService.getLoginUser(request);
        if (loginUser == null){
           throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR, "未登录");
        }
        Chart chart = new Chart();
        BeanUtils.copyProperties(chartAddRequest, chart);
        chart.setUserId(loginUser.getId());
        boolean result = chartService.save(chart);
        ThrowUtils.throwIf(!result, ErrorCode.OPERATION_ERROR);
        return ResultUtils.success(chart.getId());
    }


    /**
     * 删除图表
     */
    @PostMapping("/delete")
    public BaseResponse<Boolean> deleteChart(@RequestBody DeleteRequest deleteRequest, HttpServletRequest request){
        if (deleteRequest.getId() == null || deleteRequest.getId() <= 0){
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        User loginUser = userService.getLoginUser(request);
        if (loginUser == null){
            throw new BusinessException(ErrorCode.NOT_LOGIN_ERROR, "未登录");
        }
        Chart oldChart = chartService.getById(deleteRequest.getId());
        ThrowUtils.throwIf(oldChart == null, ErrorCode.NOT_FOUND_ERROR, "图表不存在或已被删除");
        // 判断是否是本人或管理员
        if(!loginUser.getId().equals(oldChart.getUserId()) && !"admin".equals(loginUser.getUserRole())){
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
        }
        boolean result = chartService.removeById(deleteRequest.getId());
        return ResultUtils.success(result);
    }

    /**
     * 更新图表（仅管理员）
     */
    @PostMapping("/update")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Boolean> updateChart(@Valid @RequestBody ChartUpdateRequest chartUpdateRequest){
        if (chartUpdateRequest == null || chartUpdateRequest.getId() == null || chartUpdateRequest.getId() <= 0){
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        Chart chart = new Chart();
        BeanUtils.copyProperties(chartUpdateRequest, chart);
        Long oldChartId = chartUpdateRequest.getId();
        Chart oldChart = chartService.getById(oldChartId);
        ThrowUtils.throwIf(oldChart == null, ErrorCode.NOT_FOUND_ERROR);
        boolean result = chartService.updateById(chart);
        return ResultUtils.success(result);
    }

    /**
     * 根据id获取图表
     */
    @GetMapping("/get")
    public BaseResponse<Chart> getChartById(@RequestParam("id") Long id){
        if (id == null || id <= 0){
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        Chart chart = chartService.getById(id);
        ThrowUtils.throwIf(chart == null, ErrorCode.NOT_FOUND_ERROR);
        return ResultUtils.success(chart);
    }

    /**
     * 分页获取图表列表（仅管理员）
     */
    @PostMapping("/list/page")
    @AuthCheck(mustRole = UserConstant.ADMIN_ROLE)
    public BaseResponse<Page<ChartVO>> listChartByPage(@RequestBody ChartQueryRequest chartQueryRequest){
        long current = chartQueryRequest.getCurrent();
        long size = chartQueryRequest.getPageSize();
        Page<Chart> chartPage = chartService.page(new Page<>(current, size),
                chartService.getQueryWrapper(chartQueryRequest));
        return ResultUtils.success(chartService.getChartVOPage(chartPage));
    }

    /**
     * 分页获取当前用户创建的图表列表
     */
    @PostMapping("/my/list/page")
    public BaseResponse<Page<ChartVO>> listMyChartByPage(@RequestBody ChartQueryRequest chartQueryRequest,
                                                         HttpServletRequest request){
        if (chartQueryRequest == null){
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        User loginUser = userService.getLoginUser(request);
        chartQueryRequest.setUserId(loginUser.getId());
        long current = chartQueryRequest.getCurrent();
        long size = chartQueryRequest.getPageSize();
        Page<Chart> chartPage = chartService.page(new Page<>(current, size),
                chartService.getQueryWrapper(chartQueryRequest));
        return ResultUtils.success(chartService.getChartVOPage(chartPage));
    }

    /**
     * 编辑图表（用户）
     */
    @PostMapping("/edit")
    public BaseResponse<Boolean> editChart(@Valid @RequestBody ChartUpdateRequest chartUpdateRequest,
                                             HttpServletRequest request){
        if (chartUpdateRequest == null || chartUpdateRequest.getId() == null || chartUpdateRequest.getId() <= 0){
            throw new BusinessException(ErrorCode.PARAMS_ERROR);
        }
        User loginUser = userService.getLoginUser(request);
        Chart oldChart = chartService.getById(chartUpdateRequest.getId());
        ThrowUtils.throwIf(oldChart == null, ErrorCode.NOT_FOUND_ERROR);
        // 仅本人或管理员可编辑
        if (!oldChart.getUserId().equals(loginUser.getId()) && !"admin".equals(loginUser.getUserRole())){
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR);
        }
        Chart chart = new Chart();
        BeanUtils.copyProperties(chartUpdateRequest, chart);
        boolean result = chartService.updateById(chart);
        return ResultUtils.success(result);
    }


    @PostMapping("/gen")
    public BaseResponse<BiResponse> genChartByAi(@RequestPart("file") MultipartFile multipartFile,
                                                 GenChartByAiRequest genChartByAiRequest,
                                                 HttpServletRequest request){
        User loginUser = userService.getLoginUser(request);
        BiResponse biResponse = chartService.genChartByAi(multipartFile, genChartByAiRequest, loginUser);
        return ResultUtils.success(biResponse);
    }

    @PostMapping("/gen/async")
    public BaseResponse<BiResponse> genChartByAiAsync(@RequestPart("file") MultipartFile multipartFile,
                                                      GenChartByAiRequest genChartByAiRequest,
                                                      HttpServletRequest  request){
        User loginUser = userService.getLoginUser(request);
        BiResponse biResponse = chartService.genChartByAiAsync(multipartFile, genChartByAiRequest, loginUser);
        return ResultUtils.success(biResponse);
    }

    /**
     * 获取异步生成的图表结果
     */
    @GetMapping("/gen/async/result")
    public BaseResponse<BiResponse> getChartGenResult(@RequestParam("id") Long id, HttpServletRequest request){
        User loginUser = userService.getLoginUser(request);
        BiResponse biResponse = chartService.getChartGenResult(id, loginUser);
        return ResultUtils.success(biResponse);
    }

    @PostMapping("/gen/asyncMessage")
    public BaseResponse<BiResponse> genChartByAiAsyncMessage(@RequestPart("file") MultipartFile multipartFile,
                                                             GenChartByAiRequest genChartByAiRequest,
                                                             HttpServletRequest request){
        User loginUser = userService.getLoginUser(request);
        BiResponse biResponse = chartService.genChartByAiAsyncMessage(multipartFile, genChartByAiRequest, loginUser);
        return ResultUtils.success(biResponse);
    }
}
