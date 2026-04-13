package com.vvv1m.service.impl;

import com.vvv1m.dto.Result;
import com.vvv1m.entity.Shop;
import com.vvv1m.mapper.ShopMapper;
import com.vvv1m.service.IShopService;
import com.vvv1m.utils.CacheClient;
import com.vvv1m.utils.RedisConstants;
import com.vvv1m.utils.RedisData;
import com.vvv1m.utils.SystemConstants;

import cn.hutool.core.util.StrUtil;
import cn.hutool.json.JSONUtil;
import jakarta.annotation.Resource;

import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;

import java.time.LocalDateTime;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.concurrent.TimeUnit;

import org.springframework.data.geo.Distance;
import org.springframework.data.geo.GeoResult;
import org.springframework.data.geo.GeoResults;
import org.springframework.data.redis.connection.RedisGeoCommands;
import org.springframework.data.redis.connection.RedisGeoCommands.GeoLocation;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.domain.geo.GeoReference;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class ShopServiceImpl extends ServiceImpl<ShopMapper, Shop> implements IShopService {

    @Resource
    private StringRedisTemplate stringRedisTemplate;
    @Resource
    private CacheClient cacheClient;

    

    @Override
    public Result queryById(Long id) {
        // 缓存穿透
        Shop shop = cacheClient.queryWithPassThrough(RedisConstants.CACHE_SHOP_KEY, id, Shop.class, 
                             this::getById, RedisConstants.CACHE_SHOP_TTL, TimeUnit.MINUTES);

        // 互斥锁解决缓存击穿
        // Shop shop = queryWithMutex(id);

        // 逻辑过期解决缓存击穿
        // Shop shop = cacheClient.queryWithLogicalExpire(RedisConstants.LOCK_SHOP_KEY, id, Shop.class, this::getById, 
        //                             RedisConstants.LOCK_SHOP_TTL, TimeUnit.SECONDS);

        if (shop == null)
            return Result.fail("the shop is null");
        return Result.success(shop);
    }

    @Override
    @Transactional
    public Result update(Shop shop) {
        Long id = shop.getId();
        if (id == null) {
            return Result.fail("invalid empty id");
        }

        // 更新数据库
        updateById(shop);

        // 删除缓存
        stringRedisTemplate.delete(RedisConstants.CACHE_SHOP_KEY + shop.getId());

        return null;
    }

    // // 通过互斥锁解决缓存击穿
    // public Shop queryWithMutex(Long id) {
    //     // 从Redis中查id
    //     String shopJson = stringRedisTemplate.opsForValue().get(RedisConstants.CACHE_SHOP_KEY + id);
    //     // 判断是否存在
    //     if (shopJson != null && !shopJson.isEmpty()) {
    //         // 存在直接返回
    //         return JSONUtil.toBean(shopJson, Shop.class);
    //     }

    //     if (shopJson != null) {
    //         // 由于前一个if已经判断过shopJson中没有内容，那只有两中情况，为null或为""
    //         // 命中空值返回错误信息
    //         return null;
    //     }

    //     // 实现缓存重建
    //     // 获取互斥锁
    //     boolean isLock = tryLock(RedisConstants.LOCK_SHOP_KEY + id);
    //     // 判断是否获取成功
    //     Shop shop;
    //     try {
    //         if (!isLock) {
    //             // 如果失败，休眠并重试
    //             Thread.sleep(50);
    //             return queryWithMutex(id);
    //         }

    //         // 成功查数据库，在此之前要复查一遍Redis
    //         // 从Redis中查id
    //         String shopJsonAgain = stringRedisTemplate.opsForValue().get(RedisConstants.CACHE_SHOP_KEY + id);
    //         // 判断是否存在
    //         if (shopJsonAgain != null && !shopJsonAgain.isEmpty()) {
    //             // 存在直接返回
    //             return JSONUtil.toBean(shopJsonAgain, Shop.class);
    //         }
    //         if (shopJsonAgain != null) {
    //             return null;
    //         }

    //         shop = getById(id);
    //         // 不存在 报错
    //         if (shop == null) {
    //             // 为了防止穿透，还要将空值写入Redis
    //             stringRedisTemplate.opsForValue().set(RedisConstants.CACHE_SHOP_KEY + id, "",
    //                     RedisConstants.CACHE_NULL_TTL,
    //                     TimeUnit.MINUTES);
    //             return null;
    //         }
    //         // 存在写入Redis 并返回
    //         stringRedisTemplate.opsForValue().set(RedisConstants.CACHE_SHOP_KEY + id, JSONUtil.toJsonStr(shop),
    //                 RedisConstants.CACHE_SHOP_TTL, TimeUnit.MINUTES);
    //     } catch (InterruptedException e) {
    //         throw new RuntimeException(e);
    //     } finally {
    //         // 释放互斥锁
    //         unLock(RedisConstants.LOCK_SHOP_KEY + id);
    //     }
    //     return shop;
    // }


    public void saveShop2Redis(Long id, Long expireSeconds) {
        // 1 查询店铺数据
        Shop shop = getById(id);
        // 2 封装逻辑过期时间
        RedisData redisData = new RedisData();
        redisData.setData(shop);
        redisData.setExpireTime(LocalDateTime.now().plusSeconds(expireSeconds));
        // 3 写入Redis
        stringRedisTemplate.opsForValue().set(RedisConstants.CACHE_SHOP_KEY + id, JSONUtil.toJsonStr(redisData));
    }

    @Override
    public Result queryShopByType(Integer typeId, Integer current, Double x, Double y) {
        // 判断是否需要根据坐标查询
        if(x == null || y == null){
            // 不需要坐标查询
            Page<Shop> page = query()
                    .eq("type_id", typeId)
                    .page(new Page<>(current, SystemConstants.DEFAULT_PAGE_SIZE));
            return Result.success(page.getRecords());
        }
        // 计算分页参数
        int from = (current - 1) * SystemConstants.DEFAULT_PAGE_SIZE;
        int end = current * SystemConstants.DEFAULT_PAGE_SIZE;
        // 查询redis 按照距离排序，分页
        String key = RedisConstants.SHOP_GEO_KEY + typeId;
        GeoResults<GeoLocation<String>> results = stringRedisTemplate.opsForGeo()
                        .search(
                            key, 
                            GeoReference.fromCoordinate(x, y), //根据经纬度查询
                            new Distance(5000), //圆心5km
                            RedisGeoCommands.GeoSearchCommandArgs.newGeoSearchArgs().includeDistance().limit(end) //对结果做修改，使带上距离，限制查询数量
                            // 只会返回0-end的数据，需要自己截取from-end
                        );
        // 解析出id
        if(results == null){
            return Result.success();
        }
        List<GeoResult<GeoLocation<String>>> content = results.getContent();
        if(content.size() <= from){
            return Result.success();
        }
        List<Long> ids = new ArrayList<>(content.size()); // 存放解析出的id
        Map<String, Distance> distanceMap = new HashMap<>(); // 存放解析出的距离
        // 截取，可以利用Stream流
        content.stream().skip(from).forEach(result->{
            //获取店铺id
            String shopIdStr = result.getContent().getName();
            //获取距离
            Distance distance = result.getDistance();
            ids.add(Long.valueOf(shopIdStr));
            distanceMap.put(shopIdStr, distance);
        });
        // 根据id查shop
        String idStr = StrUtil.join(",", ids);
        List<Shop> shops = query().in("id", ids).last("ORDER BY FIELD(id, " + idStr + ")").list();
        for(Shop shop : shops){
            shop.setDistance(distanceMap.get(shop.getId().toString()).getValue());
        }
        return Result.success(shops);
    }
    
}
