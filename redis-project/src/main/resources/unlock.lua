-- if(redis.call('get', KEYS[1]) == ARGV[1]) then
--     return redis.call('del', KEYS[1])
-- end
-- return 0

--释放可重入锁
local key = KEYS[1];
local threadId = ARGV[1];
local releaseTime = ARGV[2];
--判断锁是否还是自己的
if(redis.call('hexists', key, threadId) == 0) then
    --不是直接返回
    return nil;
end;
--是自己的 则重入次数减一
local count = redis.call('hincrby', key, threadId, -1);
--判断是否归零
if(count > 0) then
    --大于0，说明不能返回，重置有效期
    redis.call('expire', key, releaseTime);
    return nil;
else 
    --等于0 可以删
    redis.call('DEL', key);
    return nil;
end;
