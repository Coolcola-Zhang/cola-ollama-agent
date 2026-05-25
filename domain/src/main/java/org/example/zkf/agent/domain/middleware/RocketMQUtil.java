package org.example.zkf.agent.domain.middleware;

import lombok.extern.slf4j.Slf4j;
import org.apache.rocketmq.client.producer.SendResult;
import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.messaging.Message;
import org.springframework.messaging.support.MessageBuilder;
import org.springframework.stereotype.Component;

/**
 * RocketMQ 工具类
 * 提供常用的 RocketMQ 操作封装
 */
@Slf4j
@Component
public class RocketMQUtil {

    @Autowired
    private RocketMQTemplate rocketMQTemplate;

    /**
     * 发送同步消息
     *
     * @param topic   主题
     * @param message 消息内容
     * @return 发送结果
     */
    public <T> SendResult sendSync(String topic, T message) {
        log.info("RocketMQ 发送同步消息: topic={}, message={}", topic, message);
        try {
            SendResult result = rocketMQTemplate.syncSend(topic, message);
            log.info("RocketMQ 同步消息发送成功: topic={}, msgId={}, status={}", 
                    topic, result.getMsgId(), result.getSendStatus());
            return result;
        } catch (Exception e) {
            log.error("RocketMQ 同步消息发送失败: topic={}, error={}", topic, e.getMessage(), e);
            throw new RuntimeException("RocketMQ 同步消息发送失败", e);
        }
    }

    /**
     * 发送异步消息
     *
     * @param topic   主题
     * @param message 消息内容
     * @param callback 回调函数
     */
    public <T> void sendAsync(String topic, T message, org.apache.rocketmq.client.producer.SendCallback callback) {
        log.info("RocketMQ 发送异步消息: topic={}, message={}", topic, message);
        try {
            rocketMQTemplate.asyncSend(topic, message, callback);
            log.debug("RocketMQ 异步消息已发送: topic={}", topic);
        } catch (Exception e) {
            log.error("RocketMQ 异步消息发送失败: topic={}, error={}", topic, e.getMessage(), e);
            throw new RuntimeException("RocketMQ 异步消息发送失败", e);
        }
    }

    /**
     * 发送单向消息（不关心结果）
     *
     * @param topic   主题
     * @param message 消息内容
     */
    public <T> void sendOneWay(String topic, T message) {
        log.info("RocketMQ 发送单向消息: topic={}, message={}", topic, message);
        try {
            rocketMQTemplate.sendOneWay(topic, message);
            log.debug("RocketMQ 单向消息已发送: topic={}", topic);
        } catch (Exception e) {
            log.error("RocketMQ 单向消息发送失败: topic={}, error={}", topic, e.getMessage(), e);
            throw new RuntimeException("RocketMQ 单向消息发送失败", e);
        }
    }

    /**
     * 发送延迟消息
     *
     * @param topic      主题
     * @param message    消息内容
     * @param delayLevel 延迟级别 (1-18)
     *                   1s 5s 10s 30s 1m 2m 3m 4m 5m 6m 7m 8m 9m 10m 20m 30m 1h 2h
     * @return 发送结果
     */
    public <T> SendResult sendDelayed(String topic, T message, int delayLevel) {
        log.info("RocketMQ 发送延迟消息: topic={}, message={}, delayLevel={}", topic, message, delayLevel);
        try {
            // 使用 syncSend 的重载方法，第三个参数是 timeout，第四个参数是 delayLevel
            SendResult result =
                    rocketMQTemplate.syncSend(topic, MessageBuilder.withPayload(message).build(), 3000, delayLevel);
            log.info("RocketMQ 延迟消息发送成功: topic={}, msgId={}, status={}", 
                    topic, result.getMsgId(), result.getSendStatus());
            return result;
        } catch (Exception e) {
            log.error("RocketMQ 延迟消息发送失败: topic={}, error={}", topic, e.getMessage(), e);
            throw new RuntimeException("RocketMQ 延迟消息发送失败", e);
        }
    }

    /**
     * 发送带标签的消息
     *
     * @param topic   主题
     * @param tag     标签
     * @param message 消息内容
     * @return 发送结果
     */
    public <T> SendResult sendWithTag(String topic, String tag, T message) {
        String destination = topic + ":" + tag;
        log.info("RocketMQ 发送带标签消息: destination={}, message={}", destination, message);
        try {
            SendResult result = rocketMQTemplate.syncSend(destination, message);
            log.info("RocketMQ 带标签消息发送成功: destination={}, msgId={}, status={}", 
                    destination, result.getMsgId(), result.getSendStatus());
            return result;
        } catch (Exception e) {
            log.error("RocketMQ 带标签消息发送失败: destination={}, error={}", destination, e.getMessage(), e);
            throw new RuntimeException("RocketMQ 带标签消息发送失败", e);
        }
    }

    /**
     * 发送事务消息
     *
     * @param topic           主题
     * @param message         消息内容
     * @param transactionArg  事务参数
     * @return 发送结果
     */
    public <T> org.apache.rocketmq.client.producer.TransactionSendResult sendTransaction(
            String topic, T message, Object transactionArg) {
        log.info("RocketMQ 发送事务消息: topic={}, message={}", topic, message);
        try {
            org.apache.rocketmq.client.producer.TransactionSendResult result = 
                    rocketMQTemplate.sendMessageInTransaction(topic, MessageBuilder.withPayload(message).build(), transactionArg);
            log.info("RocketMQ 事务消息发送成功: topic={}, msgId={}, status={}", 
                    topic, result.getMsgId(), result.getLocalTransactionState());
            return result;
        } catch (Exception e) {
            log.error("RocketMQ 事务消息发送失败: topic={}, error={}", topic, e.getMessage(), e);
            throw new RuntimeException("RocketMQ 事务消息发送失败", e);
        }
    }

    /**
     * 构建消息对象
     *
     * @param payload 消息内容
     * @param headers 消息头
     * @return 消息对象
     */
    public <T> Message<T> buildMessage(T payload, java.util.Map<String, Object> headers) {
        MessageBuilder<T> builder = MessageBuilder.withPayload(payload);
        if (headers != null && !headers.isEmpty()) {
            headers.forEach(builder::setHeader);
        }
        return builder.build();
    }
}
