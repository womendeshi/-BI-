package com.backend.service.impl;

import cn.hutool.core.io.FileUtil;
import com.backend.common.ErrorCode;
import com.backend.model.enums.ChartStatusEnum;
import com.backend.exceptions.BusinessException;
import com.backend.exceptions.ThrowUtils;
import com.backend.manager.AiManager;
import com.backend.manager.RedisLimiterManager;
import com.backend.mapper.ChartMapper;
import com.backend.model.dto.chartDto.ChartQueryRequest;
import com.backend.model.dto.chartDto.GenChartByAiRequest;
import com.backend.model.pojo.User;
import com.backend.model.vo.BiResponse;
import com.backend.model.vo.ChartVO;
import com.backend.mq.BiMessageProducer;
import com.backend.service.ChartService;
import com.backend.model.pojo.Chart;
import com.backend.utils.ExcelUtils;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;
import org.springframework.web.multipart.MultipartFile;

import java.util.Arrays;
import java.util.List;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.ThreadPoolExecutor;
import java.util.stream.Collectors;

/**
 * 图表服务实现类
 */
@Service
public class ChartServiceImpl extends ServiceImpl<ChartMapper, Chart>
        implements ChartService {

    @Autowired
    private RedisLimiterManager redisLimiterManager;

    @Autowired
    private AiManager aiManager;

    @Autowired
    private ThreadPoolExecutor threadPoolExecutor;

    @Autowired
    private BiMessageProducer biMessageProducer;

    /**
     * 获取查询包装类
     * @param chartQueryRequest 图表查询请求
     * @return 查询包装类
     */
    @Override
    public QueryWrapper<Chart> getQueryWrapper(ChartQueryRequest chartQueryRequest) {
        QueryWrapper<Chart> queryWrapper = new QueryWrapper<>();
        if (chartQueryRequest == null) {
            return queryWrapper;
        }
        Long id = chartQueryRequest.getId();
        String name = chartQueryRequest.getName();
        String goal = chartQueryRequest.getGoal();
        String chartType = chartQueryRequest.getChartType();
        String status = chartQueryRequest.getStatus();
        Long userId = chartQueryRequest.getUserId();
        String sortField = chartQueryRequest.getSortField();
        String sortOrder = chartQueryRequest.getSortOrder();

        queryWrapper.eq(id != null, "id", id);
        queryWrapper.like(StringUtils.hasText(name), "name", name);
        queryWrapper.like(StringUtils.hasText(goal), "goal", goal);
        queryWrapper.eq(StringUtils.hasText(chartType), "chartType", chartType);
        queryWrapper.eq(StringUtils.hasText(status), "status", status);
        queryWrapper.eq(userId != null, "userId", userId);
        queryWrapper.orderBy(StringUtils.hasText(sortField),
                "ascend".equals(sortOrder), sortField);
        return queryWrapper;
    }

    /**
     * 获取图表封装类
     * @param chart 图表实体
     * @return 图表VO
     */
    @Override
    public ChartVO getChartVO(Chart chart) {
        if (chart == null) {
            return null;
        }
        ChartVO chartVO = new ChartVO();
        BeanUtils.copyProperties(chart, chartVO);
        return chartVO;
    }

    /**
     * 获取图表封装类列表
     * @param chartList 图表列表
     * @return 图表VO列表
     */
    @Override
    public List<ChartVO> getChartVOList(List<Chart> chartList) {
        if (chartList == null || chartList.isEmpty()) {
            return List.of();
        }
        return chartList.stream()
                .map(this::getChartVO)
                .collect(Collectors.toList());
    }

    /**
     * 获取图表封装类分页
     * @param chartPage 图表分页
     * @return 图表VO分页
     */
    @Override
    public Page<ChartVO> getChartVOPage(Page<Chart> chartPage) {
        if (chartPage == null) {
            return new Page<>();
        }
        Page<ChartVO> chartVOPage = new Page<>(chartPage.getCurrent(), chartPage.getSize(), chartPage.getTotal());
        List<ChartVO> chartVOList = getChartVOList(chartPage.getRecords());
        chartVOPage.setRecords(chartVOList);
        return chartVOPage;
    }

    /**
     * 同步方式使用AI生成图表
     * @param multipartFile Excel文件
     * @param genChartByAiRequest AI生成图表请求
     * @param loginUser 登录用户
     * @return AI生成结果
     */
    @Override
    public BiResponse genChartByAi(MultipartFile multipartFile, GenChartByAiRequest genChartByAiRequest, User loginUser) {

        long fileSize = multipartFile.getSize();
        String originalFilename = multipartFile.getOriginalFilename();

        final long ONE_MB = 1024 * 1024L;
        ThrowUtils.throwIf(fileSize > ONE_MB, ErrorCode.PARAMS_ERROR, "文件超过 1M");

        String suffix = FileUtil.getSuffix(originalFilename);
        final List<String> validFileSuffixList = Arrays.asList("xlsx","xls");
        ThrowUtils.throwIf(!validFileSuffixList.contains(suffix), ErrorCode.PARAMS_ERROR, "文件后缀非法");

        redisLimiterManager.doRateLimit("genChartByAi_" + loginUser.getId());

        StringBuilder userInput = new StringBuilder();
        userInput.append("分析需求：").append("\n");


        String name = genChartByAiRequest.getName();
        String goal = genChartByAiRequest.getGoal();
        String chartType = genChartByAiRequest.getChartType();

        String userGoal = goal;
        if (org.apache.commons.lang3.StringUtils.isNotBlank(chartType)) {
            userGoal += "，请使用" + chartType;
        }
        userInput.append(userGoal).append("\n");
        userInput.append("原始数据：").append("\n");

        // 压缩后的数据
        String csvData = ExcelUtils.excelToCsv(multipartFile);
        userInput.append(csvData).append("\n");

        // 调用 AI
        String result = aiManager.sendMsgToXingHuo(true, userInput.toString());
        String[] splits = result.split("'【【【【'");
        if (splits.length < 3) {
            throw new BusinessException(ErrorCode.SYSTEM_ERROR, "AI 生成错误");
        }
        String genChart = splits[1].trim();
        String genResult = splits[2].trim();

        // 插入到数据库
        Chart chart = new Chart();
        chart.setName(name);
        chart.setGoal(goal);
        chart.setChartData(csvData);
        chart.setChartType(chartType);
        chart.setGenChart(genChart);
        chart.setGenResult(genResult);
        chart.setUserId(loginUser.getId());
        chart.setStatus(ChartStatusEnum.SUCCEED.getValue());
        boolean saveResult = this.save(chart);
        ThrowUtils.throwIf(!saveResult, ErrorCode.SYSTEM_ERROR, "图表保存失败");

        // 返回结果
        BiResponse biResponse = new BiResponse();
        biResponse.setGenChart(genChart);
        biResponse.setGenResult(genResult);
        biResponse.setChartId(chart.getId());
        return biResponse;
    }

    /**
     * 异步方式使用AI生成图表（线程池）
     * @param multipartFile Excel文件
     * @param genChartByAiRequest AI生成图表请求
     * @param loginUser 登录用户
     * @return 图表ID（立即返回，后台异步生成）
     */
    @Override
    public BiResponse genChartByAiAsync(MultipartFile multipartFile, GenChartByAiRequest genChartByAiRequest, User loginUser) {
        long fileSize = multipartFile.getSize();
        String originalFilename = multipartFile.getOriginalFilename();

        final long ONE_MB = 1024 * 1024L;
        ThrowUtils.throwIf(fileSize > ONE_MB, ErrorCode.PARAMS_ERROR, "文件超过 1M");

        String suffix = FileUtil.getSuffix(originalFilename);
        final List<String> validFileSuffixList = Arrays.asList("xlsx","xls");
        ThrowUtils.throwIf(!validFileSuffixList.contains(suffix), ErrorCode.PARAMS_ERROR, "文件后缀非法");

        redisLimiterManager.doRateLimit("genChartByAi_" + loginUser.getId());

        StringBuilder userInput = new StringBuilder();
        userInput.append("分析需求：").append("\n");

        String name = genChartByAiRequest.getName();
        String goal = genChartByAiRequest.getGoal();
        String chartType = genChartByAiRequest.getChartType();

        String userGoal = goal;
        if (org.apache.commons.lang3.StringUtils.isNotBlank(chartType)) {
            userGoal += "，请使用" + chartType;
        }
        userInput.append(userGoal).append("\n");
        userInput.append("原始数据：").append("\n");

        // 压缩后的数据
        String csvData = ExcelUtils.excelToCsv(multipartFile);
        userInput.append(csvData).append("\n");

        Chart chart = new Chart();
        chart.setName(name);
        chart.setGoal(goal);
        chart.setChartData(csvData);
        chart.setChartType(chartType);
        chart.setStatus(ChartStatusEnum.WAIT.getValue());
        chart.setUserId(loginUser.getId());
        boolean saveResult = this.save(chart);
        ThrowUtils.throwIf(!saveResult, ErrorCode.SYSTEM_ERROR, "图表保存失败");

        CompletableFuture.runAsync(() -> {
            Chart chartUpdate = new Chart();
            chartUpdate.setId(chart.getId());
            chartUpdate.setStatus(ChartStatusEnum.RUNNING.getValue());
            chartUpdate.setExecMessage(ChartStatusEnum.RUNNING.getText());
            boolean updateResult = this.updateById(chartUpdate);
            if(!updateResult){
                handleChartUpdateError(chart.getId(), "更新图表执行状态失败");
                return ;
            }
            String result = aiManager.sendMsgToXingHuo(true, userInput.toString());
            String[] splits = result.split("'【【【【'");
            if (splits.length < 3) {
                throw new BusinessException(ErrorCode.SYSTEM_ERROR, "AI 生成错误");
            }
            String genChart = splits[1].trim();
            String genResult = splits[2].trim();
            // 复用 chartUpdate 对象，避免重复设置 ID
            chartUpdate.setGenChart(genChart);
            chartUpdate.setGenResult(genResult);
            chartUpdate.setStatus(ChartStatusEnum.SUCCEED.getValue());
            chartUpdate.setExecMessage(ChartStatusEnum.SUCCEED.getText());
            boolean updateResultFinal = this.updateById(chartUpdate);
            if(!updateResultFinal){
                handleChartUpdateError(chart.getId(), "更新图表失败");
            }

        }, threadPoolExecutor);

        BiResponse biResponse = new BiResponse();
        biResponse.setChartId(chart.getId());
        return biResponse;
    }

    /**
     * 处理图表更新错误
     * @param chartId 图表ID
     * @param execMessage 错误信息
     */
    @Override
    public void handleChartUpdateError(long chartId, String execMessage) {
        Chart updateChartResult = new Chart();
        updateChartResult.setId(chartId);
        updateChartResult.setStatus(ChartStatusEnum.FAILED.getValue());
        updateChartResult.setExecMessage(execMessage);
        boolean updateResult = this.updateById(updateChartResult);
        if (!updateResult) {
            log.error("更新图表失败状态失败" + chartId + "," + execMessage);
        }
    }

    /**
     * 获取异步生成的图表结果
     * @param chartId 图表ID
     * @param loginUser 登录用户
     * @return 图表生成结果（包含状态信息）
     */
    @Override
    public BiResponse getChartGenResult(Long chartId, User loginUser) {
        // 1. 校验参数
        ThrowUtils.throwIf(chartId == null || chartId <= 0, ErrorCode.PARAMS_ERROR);
        
        // 2. 查询图表
        Chart chart = this.getById(chartId);
        ThrowUtils.throwIf(chart == null, ErrorCode.NOT_FOUND_ERROR);
        
        // 3. 权限校验：仅本人或管理员可查看
        if (!chart.getUserId().equals(loginUser.getId()) && !"admin".equals(loginUser.getUserRole())) {
            throw new BusinessException(ErrorCode.NO_AUTH_ERROR, "无权限访问该图表");
        }
        
        // 4. 构造返回结果
        BiResponse biResponse = new BiResponse();
        biResponse.setChartId(chart.getId());
        
        String status = chart.getStatus();
        if (ChartStatusEnum.SUCCEED.getValue().equals(status)) {
            // 成功：返回完整结果
            biResponse.setGenChart(chart.getGenChart());
            biResponse.setGenResult(chart.getGenResult());
            biResponse.setStatus("生成" + ChartStatusEnum.SUCCEED.getText());
        } else if (ChartStatusEnum.FAILED.getValue().equals(status)) {
            // 失败：返回错误信息
            biResponse.setGenChart(null);
            biResponse.setGenResult(chart.getExecMessage());
            biResponse.setStatus("生成" + ChartStatusEnum.FAILED.getText());
        } else if (ChartStatusEnum.RUNNING.getValue().equals(status)) {
            // 执行中：返回进度信息
            biResponse.setGenChart(null);
            biResponse.setGenResult("AI正在生成图表中，请稍后...");
            biResponse.setStatus("生成" + ChartStatusEnum.RUNNING.getText());
        } else {
            // wait：排队中
            biResponse.setGenChart(null);
            biResponse.setGenResult("任务排队中，请稍后...");
            biResponse.setStatus(ChartStatusEnum.WAIT.getText());
        }
        
        return biResponse;
    }

    /**
     * 异步方式使用AI生成图表（消息队列）
     * @param multipartFile Excel文件
     * @param genChartByAiRequest AI生成图表请求
     * @param loginUser 登录用户
     * @return 图表ID（立即返回，通过MQ异步生成）
     */
    @Override
    public BiResponse genChartByAiAsyncMessage(MultipartFile multipartFile, GenChartByAiRequest genChartByAiRequest, User loginUser) {
        long fileSize = multipartFile.getSize();
        String originalFilename = multipartFile.getOriginalFilename();

        final long ONE_MB = 1024 * 1024L;
        ThrowUtils.throwIf(fileSize > ONE_MB, ErrorCode.PARAMS_ERROR, "文件超过 1M");

        String suffix = FileUtil.getSuffix(originalFilename);
        final List<String> validFileSuffixList = Arrays.asList("xlsx","xls");
        ThrowUtils.throwIf(!validFileSuffixList.contains(suffix), ErrorCode.PARAMS_ERROR, "文件后缀非法");

        redisLimiterManager.doRateLimit("genChartByAi_" + loginUser.getId());

        String name = genChartByAiRequest.getName();
        String goal = genChartByAiRequest.getGoal();
        String chartType = genChartByAiRequest.getChartType();

        // 压缩后的数据
        String csvData = ExcelUtils.excelToCsv(multipartFile);

        Chart chart = new Chart();
        chart.setName(name);
        chart.setGoal(goal);
        chart.setChartData(csvData);
        chart.setChartType(chartType);
        chart.setStatus(ChartStatusEnum.WAIT.getValue());
        chart.setUserId(loginUser.getId());
        boolean saveResult = this.save(chart);
        ThrowUtils.throwIf(!saveResult, ErrorCode.SYSTEM_ERROR, "图表保存失败");

        Long chartId = chart.getId();
        biMessageProducer.sendMessage(String.valueOf(chartId));

        BiResponse biResponse = new BiResponse();
        biResponse.setChartId(chartId);
        return biResponse;
    }
}