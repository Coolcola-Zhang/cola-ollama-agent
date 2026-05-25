package org.example.zkf.agent.domain.middleware;

import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.core.RedisTemplate;
import org.springframework.stereotype.Component;

import java.util.concurrent.TimeUnit;

/**
 * Redis 工具类
 * 提供常用的 Redis 操作封装
 */
@Slf4j
@Component
public class RedisUtil {

    @Autowired
    private RedisTemplate<String, Object> redisTemplate;

    /**
     * 设置缓存
     *
     * @param key   键
     * @param value 值
     */
    public void set(String key, Object value) {
        redisTemplate.opsForValue().set(key, value);
        log.debug("Redis SET: key={}, value={}", key, value);
    }

    /**
     * 设置缓存并指定过期时间
     *
     * @param key   键
     * @param value 值
     * @param ttl   过期时间（秒）
     */
    public void set(String key, Object value, long ttl) {
        redisTemplate.opsForValue().set(key, value, ttl, TimeUnit.SECONDS);
        log.debug("Redis SET with TTL: key={}, value={}, ttl={}s", key, value, ttl);
    }

    /**
     * 获取缓存
     *
     * @param key 键
     * @return 值
     */
    public Object get(String key) {
        Object value = redisTemplate.opsForValue().get(key);
        log.debug("Redis GET: key={}, value={}", key, value);
        return value;
    }

    /**
     * 删除缓存
     *
     * @param key 键
     * @return 是否删除成功
     */
    public Boolean delete(String key) {
        Boolean result = redisTemplate.delete(key);
        log.debug("Redis DELETE: key={}, result={}", key, result);
        return result;
    }

    /**
     * 判断键是否存在
     *
     * @param key 键
     * @return 是否存在
     */
    public Boolean hasKey(String key) {
        Boolean result = redisTemplate.hasKey(key);
        log.debug("Redis HAS_KEY: key={}, result={}", key, result);
        return result;
    }

    /**
     * 设置过期时间
     *
     * @param key 键
     * @param ttl 过期时间（秒）
     * @return 是否设置成功
     */
    public Boolean expire(String key, long ttl) {
        Boolean result = redisTemplate.expire(key, ttl, TimeUnit.SECONDS);
        log.debug("Redis EXPIRE: key={}, ttl={}s, result={}", key, ttl, result);
        return result;
    }

    /**
     * 获取过期时间
     *
     * @param key 键
     * @return 过期时间（秒），-1表示永久，-2表示不存在
     */
    public Long getExpire(String key) {
        Long expire = redisTemplate.getExpire(key, TimeUnit.SECONDS);
        log.debug("Redis GET_EXPIRE: key={}, expire={}s", key, expire);
        return expire;
    }

    /**
     * 递增
     *
     * @param key   键
     * @param delta 增量
     * @return 递增后的值
     */
    public Long increment(String key, long delta) {
        Long result = redisTemplate.opsForValue().increment(key, delta);
        log.debug("Redis INCREMENT: key={}, delta={}, result={}", key, delta, result);
        return result;
    }

    /**
     * 递减
     *
     * @param key   键
     * @param delta 减量
     * @return 递减后的值
     */
    public Long decrement(String key, long delta) {
        Long result = redisTemplate.opsForValue().decrement(key, delta);
        log.debug("Redis DECREMENT: key={}, delta={}, result={}", key, delta, result);
        return result;
    }

    /**
     * Hash 设置
     *
     * @param key     键
     * @param hashKey Hash键
     * @param value   值
     */
    public void hashSet(String key, String hashKey, Object value) {
        redisTemplate.opsForHash().put(key, hashKey, value);
        log.debug("Redis HSET: key={}, hashKey={}, value={}", key, hashKey, value);
    }

    /**
     * Hash 获取
     *
     * @param key     键
     * @param hashKey Hash键
     * @return 值
     */
    public Object hashGet(String key, String hashKey) {
        Object value = redisTemplate.opsForHash().get(key, hashKey);
        log.debug("Redis HGET: key={}, hashKey={}, value={}", key, hashKey, value);
        return value;
    }

    /**
     * Hash 删除
     *
     * @param key      键
     * @param hashKeys Hash键数组
     * @return 删除的数量
     */
    public Long hashDelete(String key, Object... hashKeys) {
        Long result = redisTemplate.opsForHash().delete(key, hashKeys);
        log.debug("Redis HDELETE: key={}, hashKeys={}, result={}", key, hashKeys, result);
        return result;
    }
}
