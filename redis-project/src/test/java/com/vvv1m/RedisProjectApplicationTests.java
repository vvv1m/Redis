package com.vvv1m;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Map.Entry;
import java.util.stream.Collectors;

import org.junit.jupiter.api.Test;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.geo.Point;
import org.springframework.data.redis.connection.RedisGeoCommands.GeoLocation;
import org.springframework.data.redis.core.StringRedisTemplate;

import com.vvv1m.entity.Shop;
import com.vvv1m.service.IShopService;
import com.vvv1m.utils.RedisConstants;

import jakarta.annotation.Resource;

@SpringBootTest
class RedisProjectApplicationTests {
	@Resource
	IShopService shopService;
	@Resource
	StringRedisTemplate stringRedisTemplate;
	@Test
	void contextLoads() {
	}
	//将商铺分类导入GEO
	@Test
	void loadShopData(){
		// 查询商铺信息
		List<Shop> list = shopService.list();
		// 将商铺分组，同一种类型放一组
		Map<Long,List<Shop>> map = list.stream().collect(Collectors.groupingBy(Shop::getTypeId));
		// 分批写入redis
		for (Entry<Long,List<Shop>> entrySet : map.entrySet()) {
			Long typeId = entrySet.getKey();
			String key = RedisConstants.SHOP_GEO_KEY + typeId;
			// 获取同类型店铺的集合
			List<Shop> value = entrySet.getValue();
			// 为了一次存入多批商铺数据，减少redisIO，将数据存入泛型为GeoLocation的List中
			List< GeoLocation<String>> locations = new ArrayList<>(value.size());
			for (Shop shop : value) {
				locations.add(
						new GeoLocation<String>(
							shop.getId().toString(), 
							new Point(shop.getX(), shop.getY())));
			}
			stringRedisTemplate.opsForGeo().add(key, locations);
		}
	}
}
