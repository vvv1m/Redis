package com.vvv1m.utils;


import java.util.Collections;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;

public class SimpleRedisLock implements ILock {
    private StringRedisTemplate stringRedisTemplate;
    // name for key
    private String name;
    private static final String keyPrefix = "lock:";
    private static final String idPrefix = UUID.randomUUID().toString() + "-";

    private static final DefaultRedisScript<Long> UNLOCK_SCRIPT;
    //初始化脚本
    static{
        UNLOCK_SCRIPT = new DefaultRedisScript<>();
        //指定文件路径
        UNLOCK_SCRIPT.setLocation(new ClassPathResource("unlock.lua"));
        //指定结果类型
        UNLOCK_SCRIPT.setResultType(Long.class);
    }

    public SimpleRedisLock(StringRedisTemplate stringRedisTemplate, String name) {
        this.stringRedisTemplate = stringRedisTemplate;
        this.name = name;
    }

    @Override
    public boolean tryLock(long timeSec) {
        // 获取线程标识作为key
        String id = idPrefix + Thread.currentThread().getId();
        Boolean success = stringRedisTemplate.opsForValue().setIfAbsent(keyPrefix + name, id, timeSec,
                TimeUnit.SECONDS);
        // 避免拆包风险
        return Boolean.TRUE.equals(success);
    }

    @Override
    public void unLock() {
        //调用lua脚本
        //三个参数分别是脚本，KEYS和ARGS
        //由于KEYS需要传入一个list，所以利用Collections中的方法将要传入的key转换为一个单值列表
        stringRedisTemplate.execute(UNLOCK_SCRIPT,
                                    Collections.singletonList(keyPrefix+name), 
                                    idPrefix+Thread.currentThread().getId());
    }

    // @Override
    // public void unLock() {
    //     // 获取当前线程的标识
    //     String threadId = idPrefix + Thread.currentThread().getId();
    //     // 获取锁的标识
    //     String lockId = stringRedisTemplate.opsForValue().get(keyPrefix + name);
    //     if (threadId.equals(lockId)) {
    //         stringRedisTemplate.delete(keyPrefix + name);
    //     }

    // }

}
