package org.example.zkf.agent.zhengwuyun.test.service;

import org.apache.rocketmq.spring.core.RocketMQTemplate;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Service;
import org.springframework.messaging.Message;

import java.util.concurrent.TimeUnit;

/**
 * 缓存和消息队列测试服务
 * 用于测试 Redis 和 RocketMQ 功能
 */
@Service
public class CacheAndMessageService {

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    @Autowired
    private RocketMQTemplate rocketMQTemplate;

    /**
     * 向 Redis 中存储数据
     *
     * @param key   键
     * @param value 值
     * @param ttl   过期时间（秒）
     */
    public void setCache(String key, Object value, long ttl) {
        redisTemplate.opsForValue().set(key, value, ttl, TimeUnit.SECONDS);
    }

    /**
     * 从 Redis 中获取数据
     *
     * @param key 键
     * @return 值
     */
    public Object getCache(String key) {
        return redisTemplate.opsForValue().get(key);
    }

    /**
     * 删除 Redis 中的键
     *
     * @param key 键
     */
    public void deleteCache(String key) {
        redisTemplate.delete(key);
    }

    /**
     * 发送消息到 RocketMQ
     *
     * @param topic   主题
     * @param message 消息内容
     */
    public void sendMessage(String topic, Object message) {
        rocketMQTemplate.convertAndSend(topic, message);
    }

    /**
     * 发送延迟消息到 RocketMQ
     *
     * @param topic       主题
     * @param message     消息内容
     * @param delayLevel  延迟级别 (1-18, 对应不同的延迟时间)
     */
    public void sendDelayedMessage(String topic, Message message, int delayLevel) {
        rocketMQTemplate.syncSend(topic, message, 3000, delayLevel);
    }
}
