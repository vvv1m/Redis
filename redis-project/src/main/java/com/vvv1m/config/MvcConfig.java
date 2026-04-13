package com.vvv1m.config;

import org.springframework.context.annotation.Configuration;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.servlet.config.annotation.InterceptorRegistry;
import org.springframework.web.servlet.config.annotation.WebMvcConfigurer;

import com.vvv1m.utils.FreshTokenInterceptor;
import com.vvv1m.utils.LoginInterceptor;

import jakarta.annotation.Resource;

@Configuration
// 有这个注解说明是spring管理的类，可以使用依赖注入
public class MvcConfig implements WebMvcConfigurer {
    @Resource
    StringRedisTemplate stringRedisTemplate;
    @Override
    public void addInterceptors(InterceptorRegistry registry) {
        // 配置拦截器
        registry.addInterceptor(new FreshTokenInterceptor(stringRedisTemplate)).order(0);
        registry.addInterceptor(new LoginInterceptor())
            .excludePathPatterns(
                "/blog/hot",
                "/user/code",
                "/user/login",
                "/shop/**",
                "/shop-type/**",
                "/upload/**",
                "/voucher/**"
            ).order(1);
        //通过order来调整拦截器执行的先后顺序，数字小的先执行
        
    }
    
}
