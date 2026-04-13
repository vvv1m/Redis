package com.vvv1m.service.impl;

import com.vvv1m.dto.Result;
import com.vvv1m.entity.ShopType;
import com.vvv1m.mapper.ShopTypeMapper;
import com.vvv1m.service.IShopTypeService;
import com.vvv1m.utils.RedisConstants;

import cn.hutool.json.JSONUtil;
import jakarta.annotation.Resource;


import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;

import java.util.ArrayList;
import java.util.List;

import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.stereotype.Service;


@Service
public class ShopTypeServiceImpl extends ServiceImpl<ShopTypeMapper, ShopType> implements IShopTypeService {
    @Resource
    private StringRedisTemplate stringRedisTemplate;
    @Override
    public Result queryByType() {
        // 检查Redis中是否存在对应的类型列表
        List<String> stringShopTypes = stringRedisTemplate.opsForList().range(RedisConstants.CACHE_SHOP_TYPE_KEY, 
                                                    0, RedisConstants.CACHE_SHOP_TYPE_NUM);
        // 如果存在，返回
        if(stringShopTypes != null && !stringShopTypes.isEmpty()){
            List<ShopType> shopTypes = new ArrayList<>();
            stringShopTypes.forEach(stringShopType -> {
                ShopType bean = JSONUtil.toBean(stringShopType, ShopType.class);
                shopTypes.add(bean);
            });
            return Result.success(shopTypes);
        }
        // 如果不存在，到sql中查找
        List<ShopType> typeList = query().orderByAsc("sort").list();
        //如果没找到 报错
        if(typeList == null){
            return Result.fail("empty shopType");
        }
        // 找到之后先存到缓存中
        List<String> cacheShopTypes = new ArrayList<>();
        typeList.forEach(atype->{
            String shopType = JSONUtil.toJsonStr(atype);
            cacheShopTypes.add(shopType);
        });
        stringRedisTemplate.opsForList().rightPushAll(RedisConstants.CACHE_SHOP_TYPE_KEY, cacheShopTypes);

        //然后返回
        return Result.success(typeList);
    }
    
}
