package com.backend.service;

import com.backend.model.dto.chartDto.ChartQueryRequest;
import com.backend.model.dto.chartDto.GenChartByAiRequest;
import com.backend.model.pojo.Chart;
import com.backend.model.pojo.User;
import com.backend.model.vo.BiResponse;
import com.backend.model.vo.ChartVO;
import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.IService;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

/**
 * 图表服务接口
 */
public interface ChartService extends IService<Chart> {

    /**
     * 获取查询条件
     */
    QueryWrapper<Chart> getQueryWrapper(ChartQueryRequest chartQueryRequest);

    /**
     * 获取图表VO
     */
    ChartVO getChartVO(Chart chart);

    /**
     * 获取图表VO列表
     */
    List<ChartVO> getChartVOList(List<Chart> chartList);

    /**
     * 分页获取图表VO
     */
    Page<ChartVO> getChartVOPage(Page<Chart> chartPage);

    BiResponse genChartByAi(MultipartFile multipartFile, GenChartByAiRequest genChartByAiRequest, User loginUser);

    BiResponse genChartByAiAsync(MultipartFile multipartFile, GenChartByAiRequest genChartByAiRequest, User loginUser);

    void handleChartUpdateError(long chartId, String execMessage);

    /**
     * 获取图表生成结果（根据状态返回不同信息）
     */
    BiResponse getChartGenResult(Long chartId, User loginUser);

    BiResponse genChartByAiAsyncMessage(MultipartFile multipartFile, GenChartByAiRequest genChartByAiRequest, User loginUser);
}
