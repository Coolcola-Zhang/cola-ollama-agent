package org.example.zkf.agent.zhengwuyun.test;

import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.spring.annotation.RocketMQMessageListener;
import org.apache.rocketmq.spring.core.RocketMQListener;
import org.springframework.stereotype.Component;

/**
 * RocketMQ 消息消费者测试类
 * 用于测试 RocketMQ 消息接收功能
 */
@Slf4j
@Component
@RocketMQMessageListener(
    topic = "zhengwu-topic",
    consumerGroup = "zhengwu-consumer-group"
)
public class ZhengwuMessageConsumer implements RocketMQListener<String> {

    @Override
    public void onMessage(String message) {
        log.info("收到 RocketMQ 消息: {}", message);
        // 在这里处理接收到的消息
        try {
            // 处理业务逻辑
            processMessage(message);
        } catch (Exception e) {
            log.error("处理消息失败: {}", e.getMessage(), e);
        }
    }

    private void processMessage(String message) {
        // 实现具体的消息处理逻辑
        log.info("处理消息内容: {}", message);
    }
}
