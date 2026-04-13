package com.vvv1m.config;

import org.redisson.Redisson;
import org.redisson.api.RedissonClient;
import org.redisson.config.Config;
import org.springframework.context.annotation.Bean;
import org.springframework.context.annotation.Configuration;

import com.vvv1m.utils.RedisConstants;
 
@Configuration
public class RedissonConfig {
    @Bean
    public RedissonClient redissonClient(){
        //配置
        Config config = new Config();
        //单节点模式
        config.useSingleServer().setAddress("redis://127.0.0.1:6379").setPassword(RedisConstants.MY_PASSWORD);
        return Redisson.create(config);
    }
    @Bean
    public RedissonClient redissonClient1(){
        //配置
        Config config = new Config();
        //单节点模式
        config.useSingleServer().setAddress("redis://127.0.0.1:6380").setPassword(RedisConstants.MY_PASSWORD);
        return Redisson.create(config);
    }
    @Bean
    public RedissonClient redissonClient2(){
        //配置
        Config config = new Config();
        //单节点模式
        config.useSingleServer().setAddress("redis://127.0.0.1:6381").setPassword(RedisConstants.MY_PASSWORD);
        return Redisson.create(config);
    }
}
