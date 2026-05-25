package org.example.zkf.agent.zhengwuyun.test.controller;

import lombok.extern.slf4j.Slf4j;
import org.example.zkf.agent.zhengwuyun.dto.ApiResponse;
import org.example.zkf.agent.zhengwuyun.test.service.CacheAndMessageService;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

/**
 * 缓存和消息队列测试控制器
 * 用于测试 Redis 和 RocketMQ 功能
 */
@Slf4j
@RestController
@RequestMapping("/api/test")
public class CacheAndMQTestController {

    @Autowired
    private CacheAndMessageService cacheAndMessageService;

    /**
     * 测试 Redis 缓存设置
     */
    @PostMapping("/cache/set")
    public ApiResponse setCache(@RequestParam String key, @RequestParam String value) {
        try {
            Map<String, Object> logMap = new HashMap<>();
            logMap.put("operation", "set_cache");
            logMap.put("key", key);
            logMap.put("value", value);
            
            cacheAndMessageService.setCache(key, value, 300); // 5分钟过期
            
            log.info("Redis 缓存设置成功: {}", logMap);
            return ApiResponse.success("缓存设置成功");
        } catch (Exception e) {
            log.error("Redis 缓存设置失败: {}", e.getMessage(), e);
            return ApiResponse.error("缓存设置失败: " + e.getMessage());
        }
    }

    /**
     * 测试 Redis 缓存获取
     */
    @GetMapping("/cache/get")
    public ApiResponse getCache(@RequestParam String key) {
        try {
            Map<String, Object> logMap = new HashMap<>();
            logMap.put("operation", "get_cache");
            logMap.put("key", key);
            
            Object value = cacheAndMessageService.getCache(key);
            log.info("Redis 缓存获取成功: {}", logMap);
            
            return ApiResponse.success(String.valueOf(value));
        } catch (Exception e) {
            log.error("Redis 缓存获取失败: {}", e.getMessage(), e);
            return ApiResponse.error("缓存获取失败: " + e.getMessage());
        }
    }

    /**
     * 测试 Redis 缓存删除
     */
    @DeleteMapping("/cache/delete")
    public ApiResponse deleteCache(@RequestParam String key) {
        try {
            Map<String, Object> logMap = new HashMap<>();
            logMap.put("operation", "delete_cache");
            logMap.put("key", key);
            
            cacheAndMessageService.deleteCache(key);
            log.info("Redis 缓存删除成功: {}", logMap);
            
            return ApiResponse.success("缓存删除成功");
        } catch (Exception e) {
            log.error("Redis 缓存删除失败: {}", e.getMessage(), e);
            return ApiResponse.error("缓存删除失败: " + e.getMessage());
        }
    }

    /**
     * 测试 RocketMQ 消息发送
     */
    @PostMapping("/mq/send")
    public ApiResponse sendMessage(@RequestParam String topic, @RequestParam String message) {
        try {
            Map<String, Object> logMap = new HashMap<>();
            logMap.put("operation", "send_message");
            logMap.put("topic", topic);
            logMap.put("message", message);
            
            cacheAndMessageService.sendMessage(topic, message);
            log.info("RocketMQ 消息发送成功: {}", logMap);
            
            return ApiResponse.success("消息发送成功");
        } catch (Exception e) {
            log.error("RocketMQ 消息发送失败: {}", e.getMessage(), e);
            return ApiResponse.error("消息发送失败: " + e.getMessage());
        }
    }
}
