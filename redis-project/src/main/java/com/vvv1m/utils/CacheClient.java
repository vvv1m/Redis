package com.vvv1m.utils;

import java.time.LocalDateTime;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;
import java.util.function.Function;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Component;

import cn.hutool.json.JSONObject;
import cn.hutool.json.JSONUtil;
import lombok.extern.slf4j.Slf4j;

@Slf4j
@Component
public class CacheClient {

    private final StringRedisTemplate stringRedisTemplate;

    private static final ExecutorService CAHCE_REBUILD_EXECUTOR = Executors.newFixedThreadPool(10);

    public CacheClient(StringRedisTemplate stringRedisTemplate) {
        this.stringRedisTemplate = stringRedisTemplate;
    }

    //
    public void set(String key, Object value, Long time, TimeUnit timeUnit) {
        // 将Object对象序列化为JsonString
        stringRedisTemplate.opsForValue().set(key, JSONUtil.toJsonStr(value), time, timeUnit);
    }

    public void setWithLogicalExpire(String key, Object value, Long time, TimeUnit timeUnit) {
        // 设置逻辑过期
        RedisData redisData = new RedisData();
        redisData.setData(value);
        // 获取过期时间，利用方法toSeconds将不同单位转换为second
        redisData.setExpireTime(LocalDateTime.now().plusSeconds(timeUnit.toSeconds(time)));
        // 将Object对象序列化为JsonString
        stringRedisTemplate.opsForValue().set(key, JSONUtil.toJsonStr(redisData), time, timeUnit);
    }

    // 由于要返回一个不确定的类型，所以用泛型来做返回值类型
    /**
     * The function is used to prevent cache pass through when query
     * @param keyPrefix key prefix
     * @param <R>       type you want
     * @param <ID>      type of your id
     * @param dbFind    a function for get by id with SQL
     * @param time      the value of TTL
     * @param timeUnit  the unit of TTL
     **/
    public <R, ID> R queryWithPassThrough(
            String keyPrefix, ID id, Class<R> type, Function<ID, R> dbFind, Long time, TimeUnit timeUnit) {
        String key = keyPrefix + id;
        // 从Redis中查id
        String json = stringRedisTemplate.opsForValue().get(key);
        // 判断是否存在
        if (json != null && !json.isEmpty()) {
            // 存在直接返回
            return JSONUtil.toBean(json, type);
        }
        if (json != null) {
            // 由于前一个if已经判断过shopJson中没有内容，那只有两中情况，为null或为""
            // 命中空值返回错误信息
            return null;
        }

        // 不存在查数据库
        // 需要注意 工具类在书写的时候并不知道查询的逻辑，需要调用者告诉我们
        R r = dbFind.apply(id);
        // 不存在 报错
        if (r == null) {
            // 为了防止穿透，还要将空值写入Redis
            stringRedisTemplate.opsForValue().set(key, "", RedisConstants.CACHE_NULL_TTL,
                    TimeUnit.MINUTES);
            return null;
        }
        // 存在写入Redis 并返回
        this.set(key, r, time, timeUnit);
        return r;
    }
    /**
     * The function is used to prevent cache stampede when query
     * @param keyPrefix key prefix
     * @param <R>       type you want
     * @param <ID>      type of your id
     * @param dbFind    a function for get by id with SQL
     * @param time      the value of TTL
     * @param timeUnit  the unit of TTL
     **/
    // 通过逻辑过期解决缓存击穿
    public <R, ID> R queryWithLogicalExpire(
            String keyPrefix, ID id, Class<R> type, Function<ID, R> dbFind, Long time, TimeUnit unit) {
        String key = keyPrefix + id;
        // 从Redis中查id
        String json = stringRedisTemplate.opsForValue().get(key);
        // 判断是否存在
        if (json == null || json.isEmpty()) {
            // 不存在，直接返回空
            return null;
        }
        // 存在则判断是否过期
        // 需要先把json反序列化为对象
        RedisData redisData = JSONUtil.toBean(json, RedisData.class);
        // 不知道是什么类型，就利用工具转换成JsonObject
        R r = JSONUtil.toBean((JSONObject) redisData.getData(), type);
        LocalDateTime expireTime = redisData.getExpireTime();
        // 判断是否过期
        if (expireTime.isAfter(LocalDateTime.now())) {
            // 未过期直接返回
            return r;
        }
        // 过期则进行缓存重建
        // 获取互斥锁
        String lockKey = RedisConstants.LOCK_SHOP_KEY + id;
        if (tryLock(lockKey)) {
            // double check
            String jsonAgain = stringRedisTemplate.opsForValue().get(key);
            RedisData redisDataAgain = JSONUtil.toBean(jsonAgain, RedisData.class);
            // 不知道是什么类型，就利用工具转换成JsonObject
            R rAgain = JSONUtil.toBean((JSONObject) redisDataAgain.getData(), type);
            LocalDateTime expireTimeAgain = redisDataAgain.getExpireTime();
            // 判断是否过期
            if (expireTimeAgain.isAfter(LocalDateTime.now())) {
                // 未过期直接返回
                return rAgain;
            }
            // 不存在则创建线程池
            CAHCE_REBUILD_EXECUTOR.submit(() -> {
                // 重建缓存 此处设置为20s是为了演示，实际最好设置为30min
                try {
                    //重建缓存分为查数据库和写入Redis
                    R rNew = dbFind.apply(id);
                    this.setWithLogicalExpire(key, rNew, time, unit);
                } catch (Exception e) {
                    throw new RuntimeException(e);
                } finally {
                    // 释放锁
                    unLock(lockKey);
                }

            });
        }
        return r;
    }

    private boolean tryLock(String key) {
        // 利用Redis中setnx的特性，如果key存在则创建失败，来简单的实现互斥锁
        Boolean setIfAbsent = stringRedisTemplate.opsForValue().setIfAbsent(key, "1",
                RedisConstants.LOCK_SHOP_TTL, TimeUnit.SECONDS);
        // 对于Boolean的拆箱有可能出现空指针
        return (setIfAbsent != null) && setIfAbsent;
    }

    private void unLock(String key) {
        stringRedisTemplate.delete(key);
    }
}
