package com.backend.mq;


import com.alibaba.excel.util.StringUtils;
import com.backend.common.ErrorCode;
import com.backend.model.enums.ChartStatusEnum;
import com.backend.exceptions.BusinessException;
import com.backend.manager.AiManager;
import com.backend.model.pojo.Chart;
import com.backend.service.ChartService;
import com.rabbitmq.client.Channel;
import lombok.SneakyThrows;
import lombok.extern.slf4j.Slf4j;
import org.springframework.amqp.rabbit.annotation.RabbitListener;
import org.springframework.amqp.support.AmqpHeaders;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.handler.annotation.Header;
import org.springframework.stereotype.Component;

@Component
@Slf4j
public class BiMessageConsumer {

    @Autowired
    private ChartService chartService;

    @Autowired
    private AiManager aiManager;

    @SneakyThrows
    @RabbitListener(queues = {BiMqConstant.BI_QUEUE_NAME}, ackMode = "MANUAL")
    public void receiveMessage(String message, Channel channel, @Header(AmqpHeaders.DELIVERY_TAG) long deliveryTag) {
        log.info("receiveMessage: {}", message);
        
        try {
            // 1. 校验消息
            if (StringUtils.isBlank(message)) {
                channel.basicNack(deliveryTag, false, false);
                throw new BusinessException(ErrorCode.SYSTEM_ERROR, "消息为空");
            }
            
            // 2. 查询图表
            long chartId = Long.parseLong(message);
            Chart chart = chartService.getById(chartId);
            if (chart == null) {
                channel.basicNack(deliveryTag, false, false);
                throw new BusinessException(ErrorCode.NOT_FOUND_ERROR, "图表为空");
            }

            // 3. 更新为执行中状态
            Chart updateChart = new Chart();
            updateChart.setId(chart.getId());
            updateChart.setStatus(ChartStatusEnum.RUNNING.getValue());
            updateChart.setExecMessage(ChartStatusEnum.RUNNING.getText());
            boolean updateRunning = chartService.updateById(updateChart);
            if (!updateRunning) {
                channel.basicNack(deliveryTag, false, false);
                handleChartUpdateError(chart.getId(), "更新图表执行中状态失败");
                return;
            }

            // 4. 调用 AI 生成
            String result = aiManager.sendMsgToXingHuo(true, buildUserInput(chart));
            String[] splits = result.split("'【【【【'");
            if (splits.length < 3) {
                channel.basicNack(deliveryTag, false, false);
                handleChartUpdateError(chart.getId(), "AI 生成错误");
                return;
            }
            
            // 5. 更新为成功状态（复用 updateChart 对象，避免重复设置 ID）
            String genChart = splits[1].trim();
            String genResult = splits[2].trim();
            updateChart.setGenChart(genChart);
            updateChart.setGenResult(genResult);
            updateChart.setStatus(ChartStatusEnum.SUCCEED.getValue());
            updateChart.setExecMessage(ChartStatusEnum.SUCCEED.getText());

            boolean updateResult = chartService.updateById(updateChart);
            if (!updateResult) {
                channel.basicNack(deliveryTag, false, false);
                handleChartUpdateError(chart.getId(), "更新图表成功状态失败");
                return;
            }
            
            // 6. 消息确认
            channel.basicAck(deliveryTag, false);
            log.info("图表 {} 生成成功", chartId);
            
        } catch (Exception e) {
            log.error("处理消息失败: {}", message, e);
            // 更新图表为失败状态
            try {
                long chartId = Long.parseLong(message);
                handleChartUpdateError(chartId, "系统异常: " + e.getMessage());
                channel.basicNack(deliveryTag, false, false);
            } catch (Exception ex) {
                log.error("处理失败消息异常", ex);
            }
        }
    }

    public void handleChartUpdateError(long chartId,String execMessage){
        Chart updateChartResult = new Chart();
        updateChartResult.setId(chartId);
        updateChartResult.setStatus(ChartStatusEnum.FAILED.getValue());
        updateChartResult.setExecMessage(execMessage);
        boolean updateResult = chartService.updateById(updateChartResult);
        if (!updateResult){
            log.error("更新图表失败状态失败" + chartId + "," + execMessage);
        }
    }


    private String buildUserInput(Chart chart) {
        String goal = chart.getGoal();
        String chartType = chart.getChartType();
        String csvData = chart.getChartData();

        // 构造用户输入
        StringBuilder userInput = new StringBuilder();
        userInput.append("分析需求：").append("\n");

        // 拼接分析目标
        String userGoal = goal;
        if (org.apache.commons.lang3.StringUtils.isNotBlank(chartType)) {
            userGoal += "，请使用" + chartType;
        }
        userInput.append(userGoal).append("\n");
        userInput.append("原始数据：").append("\n");
        userInput.append(csvData).append("\n");
        return userInput.toString();
    }
}
