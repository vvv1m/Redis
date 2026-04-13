package com.vvv1m.service.impl;

import com.vvv1m.dto.Result;
import com.vvv1m.dto.UserDTO;
import com.vvv1m.entity.Follow;
import com.vvv1m.mapper.FollowMapper;
import com.vvv1m.service.IFollowService;
import com.vvv1m.service.IUserService;
import com.vvv1m.utils.UserHolder;

import cn.hutool.core.bean.BeanUtil;
import jakarta.annotation.Resource;

import com.baomidou.mybatisplus.core.conditions.query.QueryWrapper;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;

import java.util.Collections;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;


@Service
public class FollowServiceImpl extends ServiceImpl<FollowMapper, Follow> implements IFollowService {
    @Resource
    StringRedisTemplate stringRedisTemplate;
    @Resource
    IUserService userService;
    @Override
    public Result follow(Long followUserId, boolean isFollow) {
        Long userId = UserHolder.getUser().getId();
        // 判断是关注还是取关
        //关注新增数据 取关删除数据
        String key = "follows:" + userId;
        if(isFollow){
            Follow follow = new Follow();
            follow.setUserId(userId);
            follow.setFollowUserId(followUserId);
            boolean isSuccess = save(follow);
            if(isSuccess){ 
                stringRedisTemplate.opsForSet().add(key, followUserId.toString());
            }
        }else{
            //MyBatisPlus 中的条件拼接器
            boolean isSuccess = remove(new QueryWrapper<Follow>()
                                .eq("user_id", userId).eq("follow_user_id", followUserId));
            if(isSuccess){
                stringRedisTemplate.opsForSet().remove(key, followUserId);
            }
        }
        return Result.success();
    }

    @Override
    public Result isFollow(Long followUserId) {
        Long userId = UserHolder.getUser().getId();
        Long count = query().eq("user_id", userId).eq("follow_user_id", followUserId).count();
        return Result.success(count > 0);
    }

    @Override
    public Result commonFollow(Long id) {
        //获取当前用户
        Long userId = UserHolder.getUser().getId();
        String key1 = "follows:" + userId;
        String key2 = "follows:" + id;
        //利用交集求共同关注
        Set<String> intersect = stringRedisTemplate.opsForSet().intersect(key1, key2);
        if(intersect == null || intersect.isEmpty()){
            return Result.success(Collections.emptyList());
        }
        //解析id结合
        List<Long> ids = intersect.stream().map(Long::valueOf).collect(Collectors.toList());
        //查询用户
        List<UserDTO> collect = userService.listByIds(ids).stream()
                            .map(user -> BeanUtil.copyProperties(user, UserDTO.class))
                            .collect(Collectors.toList());
        
        return Result.success(collect);
    }
    
    
}
