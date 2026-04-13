-- 可重入锁
local key = KEYS[1];
local threadId = ARGV[1];
local releaseTime = ARGV[2];
if(redis.call('exist', key) == 0)then
    --不存在 获取锁
    redis.call('hset', key, threadId, '1');
    redis.call('expire', key, releaseTime);
    return 1;
end;
--锁存在，判断主人是不是自己
if(redis.call('hexists', key, threadId) == 1)then
    --是自己，获取错，重入次数加一
    redis.call('hincrby', key, threadId, 1);
    redis.call('expire', key, releaseTime);
    return 1;
end;
--走到这里说明锁不是自己的
return 0;