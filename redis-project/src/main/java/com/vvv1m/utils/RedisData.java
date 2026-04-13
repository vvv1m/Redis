package com.vvv1m.utils;

import lombok.Data;

import java.time.LocalDateTime;

@Data
public class RedisData {
    //使其成为一个带过期时间的存储数据的对象，可以存储任何数据
    private LocalDateTime expireTime;
    private Object data;
}
