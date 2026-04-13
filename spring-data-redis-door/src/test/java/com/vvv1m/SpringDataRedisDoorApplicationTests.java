package com.vvv1m;

import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.data.redis.core.StringRedisTemplate;

import com.vvv1m.POJO.User;

import tools.jackson.databind.ObjectMapper;

@SpringBootTest
class SpringDataRedisDoorApplicationTests {
	@Autowired
	private StringRedisTemplate stringRedisTemplate;
	public final static ObjectMapper mapper = new ObjectMapper();
	
	@Test
	void contextLoads() {
	}
	@Test
	void testString(){
		User user = new User("huge", 25);

		//手动序列化
		String json = mapper.writeValueAsString(user);

		stringRedisTemplate.opsForValue().set("name", json);
		String jsonUser = stringRedisTemplate.opsForValue().get("name");
		User res = mapper.readValue(jsonUser, User.class);
		System.out.println(res);
	}

}
