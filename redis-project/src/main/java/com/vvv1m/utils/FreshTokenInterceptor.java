package com.vvv1m.utils;

import java.util.Map;
import java.util.concurrent.TimeUnit;

import org.jspecify.annotations.Nullable;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.web.servlet.HandlerInterceptor;

import com.vvv1m.dto.UserDTO;

import cn.hutool.core.bean.BeanUtil;
import jakarta.servlet.http.HttpServletRequest;
import jakarta.servlet.http.HttpServletResponse;

public class FreshTokenInterceptor implements HandlerInterceptor{
    
    // 由于这个类是由我们自己创建的，所以不能用Autowired注入
    private StringRedisTemplate stringRedisTemplate;
    
    public FreshTokenInterceptor(StringRedisTemplate stringRedisTemplate) {
        this.stringRedisTemplate = stringRedisTemplate;
    }

    @Override
    public boolean preHandle(HttpServletRequest request, HttpServletResponse response, Object handler)
            throws Exception {
        // //获取session
        // HttpSession session = request.getSession();
        // //获取session中的用户
        // Object user = session.getAttribute("user");
        // // 判断用户是否存在
        // if(user == null) {
        //     response.setStatus(401);
        //     return false;
        // }
        // // 保存用户，放在ThreadLocal中
        // UserHolder.saveUser((UserDTO)user);

        // return true;
        //获取请求头中的Token,头的名称通过前端代码获得
        String token = request.getHeader("authorization");
        if(token == null || token.isEmpty()){
            return true;
        }
        //基于Token获取Redis中的用户
        Map<Object, Object> userMap = stringRedisTemplate.opsForHash().entries(RedisConstants.LOGIN_USER_KEY + token);
        // 判断用户是否存在
        if(userMap.isEmpty()) {
            return true;
        }
        //将查询到的Hash数据转为UserDTO对象
        UserDTO user = BeanUtil.fillBeanWithMap(userMap, new UserDTO(), false);
        // 保存用户信息到ThreadLocal
        UserHolder.saveUser(user);
        // 刷新Token的有效期
        stringRedisTemplate.expire(RedisConstants.LOGIN_USER_KEY + token, RedisConstants.LOGIN_USER_TTL, TimeUnit.MINUTES);
        // 放行
        return true;
    }

    @Override
    public void afterCompletion(HttpServletRequest request, HttpServletResponse response, Object handler,
            @Nullable Exception ex) throws Exception {
        HandlerInterceptor.super.afterCompletion(request, response, handler, ex);
    }
    
    
}
