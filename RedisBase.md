# Redis

###### 通过key value 存储，他的value可以非常丰富，是一种NoSql 的数据库

## 初识Redis

### NoSql 非关系型数据库

与SQL关系型数据库有很多差异

​	结构化 与 非结构化 --- NoSql的数据很灵活，有键值类型（Redis）、文档类型（MongoDB）、列类型 （HBase）、Graph类型（Neo4j）

​	关联 与 无关联 --- 数据与数据之间没有关系，虽然也可以定义第三方文档来维护两组数据之间的关系，但需要程序员自己维护

​	SQL 与 非SQL --- NoSql没有统一的语法风格，不同的软件有不同的语法，但使用相对简单 ，没有复杂的语法需要学习

​	ACID 与 BASE --- NoSql无法全部满足数据库的原子性，一致性，隔离性，持久性，称为基本满足

​	存储方式 --- SQL通常在磁盘存储，NoSql在内存中存储，在内存中存好处就是查询的性能很高

​	扩展性 --- SQL只能垂直扩展，加CPU加内存，无论怎么主从，能存储的数据总量是不变的 NoSql天然支持水平扩展，加机器

​	应用场景 --- SQL适用于数据结构固定，业务对数据安全性、一致性要求高的场景 NoSql适用于数据结构不固定，对一致性、安全性要求不高，对性能要求较高的场景



## Redis命令行客户端

命令格式为redis-cli [options] [commonds]

​	常见option有 

​		-h 127.0.0.1 指定要连接的redis结点的IP地址，默认本机

​		-p 6379 指定端口，默认6379

​		-a yourpassword 指定密码

​	不过直接使用 -a 指定密码不是很安全，推荐使用 redis-cli 回车后，再输入 AUTH password

## Redis常见命令

### Redis常见数据结构

Redis是key-value数据库，key一般String Value多种多样

​	String、Hash、List、Set、SortedSet为基本类型

​	GEO、BitMap、HyperLog 在基本类型基础上做一些处理，来实现特殊功能

### 常用通用命令

###### 所有命令 都可以使用help + 命令名查询作用，要学会使用帮助文档

#### KEYS pattern

 匹配所有符合pattern的键，不建议在生产环境下使用，因为模糊匹配在数据量多的时候，会给服务器带来巨大负担，又因为redis是单线程的，查询的时候无法进行其他工作，会导致服务器阻塞

#### DEL key [key...]

删除一个或多个key，返回的是成功删除的个数，超出存在key的删除对象不会报错

#### EXISTS key [key...]

判断key是否存在，存在则返回1

#### EXPIRE key seconds [NX|XX|GT|LT]

给key设置一个有效期，到期自动删除

#### TTL key

查看一个key的有效期，当一个key，有效期变成-2，证明被删除了，如果有效期为-1，说明永久有效

### String类型

其value是字符串，根据格式不同可分为三类

​	string 普通字符串

​	int 整数类型 可以自增自减

​	float 浮点 可自增减

不管哪种格式，底层都是字节数组形式存储，只是编码方式不同。字符串类型的最大空间不能超过512m

#### 命令

SET 添加或修改已存在的键值

GET 根据key获取String类型的value

MSET 批量添加多个String类型键值对

MGET 根据多个key获取多个String类型value

INCR 让一个整形key自增 返回自增后的结果

INCRBY 自增并制定步长，自减可以指定步长为负数

INCRBYFLOAT 浮点数自增并指定步长

SETNX 添加一个不存在的 key

SETEX 添加一个有有效期的key 

### Redis中并没有MySql中table一样的概念，那该如何区分不同类型的key

#### key的结构

Redis的key允许有多个单词形成层级结构，多个单词用 : 隔开，例如下，这样就会自动形成层级结构	

​	项目名:业务名:类型:id

如果value是一个java对象，可以将对象序列化为JSON字符串后存储

### Hash类型

其value是一个无序字典，类似于java中的HashMap结构

String结构在需要修改的时候很不方便

Hash结构可以将value中的每个字段单独存储，可以对单个字段做CRUD

#### 命令

HSET key field value 添加或者修改hash类型key的field的值

HGET key field 获取

HMSET 批量添加

HMGET 批量获取

HGETALL 获取一个key中所有field和value

HKEYS 获取key中所有的field

HVALS 获取key中所有value

HINCRBY 让key字段自增并指定步长

HSETNX 添加key的不存在的field值

### List类型

与java中的LinkedList类似，可以看做是双向链表

有序 可以重复 插入删除快 查询速度一般

常用来存储一个有序数据

#### 命令

LPUSH key element ... 向列表左侧插入一个或多个元素， 这里的L可以看成左侧，表示队首

LPOP key 移除并返回列表左侧的第一个元素，没有则返回nil

RPUSH 向右侧插

RPOP 从右侧取

LRANGE key start end 返回一段角标范围的所有元素

BLPOP和BRPOP 与POP类似，不过在没有元素时等待指定时间，而不是直接返回nil

#### 如何用List模拟一个栈、队列

栈只需要用同边压取，队列用异边压取

#### 如何用List模拟一个阻塞队列

入口出口不同变，使用BLPOP和BRPOP

### Set类型

类似Java中的HashSet，可以看做一个value为null的HashMap

无序 不可重复 查找快 支持交集，并集，差集 ，能非常方便的实现好友列表 共同列表等功能

#### 命令

SADD key member... 向set中添加一个或多个元素

SREM key member 移除

SCARD key 返回set中元素的个数

SISMEMBER key member 判断一个元素在不在set中

SMEMBERS 返回所有成员

SINTER key1 key2 ... 求交集

SDIFF 求差集

SUNION 求并集

### SortedSet

可排序的set集合，与Java中的TreeSet类似，但底层不同，SortedSet每一个元素都带有一个score属性，基于score属性对元素排序。底层实现是一个跳表（SkipList）加hash表

可排序 不重复 查询快

经常用来实现排行榜

查询help的时候的命令为 help sorted-set

#### 命令

ZADD key score member 添加一个或多个元素到SortedSet 如果已经存在则更新其score值

ZREM key member 删除元素

ZSCORE key member 获取指定元素的score

ZRANK key member 获取排名

ZCARD key 获取元素个数

ZCOUNT key min max 统计score在范围内的元素个数

ZINCRBY key increment member 让指定元素自增 步长为指定的increment值

ZRANGE 按score排序后获取排名范围内元素

ZRANGEBYSCORE 按score排序后，获取指定score范围内的元素

ZDIFF、ZINTER、ZUNION 求差、交、并集

默认都是升序排名，如果想要降序排序在Z的后面加REV即可



## Redis客户端

### Jedis

#### 快速入门

需要先引入依赖

创建对象 建立连接

使用

释放连接

具体方法查文档即可

#### Jedis连接池



### SpringDataRedis

SpringData是Spring中数据操作的模块，包含对各种数据库的集成

提供对不同客户端的整合

提供RedisTemplate统一API来操作Redis

支持Redis的发布订阅模型 Redis哨兵和Redis集群 基于Lettuce的响应式编程 基于JDK、JSON、字符串、Spring对象的数据序列化和反序列化 基于Redis的JDKCollection实现等

提供工具类，封装各种对Redis的操作，并将不同数据类型的操作API封装到不同的类型中



#### 快速入门

添加依赖spring-boot-starter-data-redis

添加连接池依赖 commons-pool2

配置redis地址信息

![](D:\Java\Redis\pictureForMD\image1.png)

可以看到传入的可以不是String对象，java会对传入的对象进行处理，转变为字节形式，使用的就是JDK的序列化器，可以阅读源码发现

但这样是存在问题的，可读性差，内存占用较大

这就需要我们自己配置redis的序列化工具

手动配置其实也存在问题，配置后在存储的时候会多出一个@class的元素在value中，大大占用内存

所以我们可以使用StringRedisTemplate，要求只能存储String类型的key和value，当需要存储java对象的时候，不得不手动序列化了

![image2](D:\Java\Redis\pictureForMD\image2.png)

#### Hash

在spring中，操作hash的部分并不是用redis命令命名的，而是 用哈希表的命令

## Redis实战

### 类大众点评应用

#### 短信登录

##### 导入基础项目

##### 基于Session实现登录

###### 发送短信验证码

开始 -- 提交手机号 -- 校验手机号 -- 生成验证码 -- 保存验证码在session -- 发送验证码 -- 结束

###### 短信验证码登录 注册

开始 -- 提交手机号和验证码 -- 校验验证码 -- 根据手机号查询用户 -- 用户是否存在 -- 不存在就注册成新用户，存在保存用户到session -- 结束

###### 校验登录状态

开始 -- 请求并携带session -- 从session中获取用户 -- 判断用户是否存在 -- 存在则保存用户到ThreadLocal 没有则拦截 -- 放行 -- 结束

在Controller中实现，当需要登录校验的Controller增多时会越来越麻烦，所以使用过滤器统一校验，这时候就要考虑到线程安全问题，可以使用ThreadLocal



##### 集群的Session的共享问题

多台TomCat并不共享session

所以要寻求一种新方案 新方案应该满足 1 数据共享 2 内存存储 3 keyvalue结构 --- Redis

##### 基于Redis实现共享session登录

并不是简单的将数据存入Redis

###### 发送短信验证码

开始 -- 提交手机号 -- 校验手机号 -- 生成验证码 -- 保存验证码在Redis 以手机号作为key，验证码作为value，方便验证时对比手机号-- 发送验证码 -- 结束

###### 短信验证码登录 注册

开始 -- 提交手机号和验证码 -- 校验验证码 -- 根据手机号查询用户 -- 用户是否存在 -- 不存在就注册成新用户，存在保存用户到Redis -- 返回token给客户端 -- 结束

###### 校验登录状态

开始 -- 请求并携带Token-- 从Redis中获取用户 -- 判断用户是否存在 -- 存在则保存用户到ThreadLocal 没有则拦截 -- 放行 -- 结束

###### 登录拦截器的优化

虽然之前对登录拦截器做出修改，使用户在使用需要拦截的操作的时候，会刷新token的有效时间，但是如果用户一直在访问不需要拦截 的操作，就不会刷新，所以需要做出优化

可以在原来拦截器的基础上再加一个拦截器，拦截一切路径，做刷新动作



#### 商户查询缓存

##### 什么是缓存

数据交换的缓冲区，存储数据的临时区域，读写性能高

###### 缓存的作用

降低后端负载  提高读写效率，降低响应时间

###### 缓存成本

一致性成本 代码维护成本 运维成本

##### 添加Redis缓存

开始 --- 提交商铺id --- 从Redis查询商铺缓存 --- 判断缓存是否命中 --- 命中则返回商铺信息，未命中根据id查询数据库 --- 判断商铺是否存在 --- 不存在则返回404 存在则写入Redis并返回商铺信息 --- 结束

##### 缓存更新策略

如果sql中数据更新，但是Redis中并没有更新，就可能会导致数据不一致

###### 内存淘汰

不用自己维护，利用Redis的内存淘汰机制，当内存不足时自动淘汰部分数据，下次查询的时候更新缓存

一致性差 维护成本无

###### 超时剔除

给缓存数据添加TTL

一致性跟设置的TTL有关，一般 维护成本低

###### 主动更新

修改数据库同时修改缓存

一致性好 维护成本高



在低一致性需求，可以采用内存淘汰和超时剔除

对于高一致性要求，就需要采用主动更新，并用超时剔除兜底

###### 主动更新策略

1 Cache Aside Pattern 由缓存的调用者，在更新数据库的同时更新缓存

2 Read/Write Through Pattern 缓存与数据库整合成一个服务，由服务来维护一致性。调用者调用该服务，无需关心缓存一致性问题

3 Write Behind Caching Pattern 调用者只操作缓存，由其他线程异步的将缓存数据持久化到数据库，保证最终一致

方案一由于可控性较高，一般情况下在企业中应用较多

还需要考虑三个问题

​	1 删除缓存还是更新缓存 

​		更新缓存的时候，如果更新多次，但查的很少，存在很多无效写操作

​		删除缓存 ，查询时才会更新缓存，无效写操作少

​	2 如何保证缓存与数据库的操作的同时成功或失败

​		单体系统 可以将缓存和数据库操作放在一个事务

​		分布式系统 利用TCC等分布式事务方案

​	3 先操作缓存还是先操作数据库（线程安全）

​		先删缓存再操作数据库

​		先操作数据库再删缓存

​		两种方案都有可能发生线程安全问题，但方案二出现的概率相对较低

![](D:\Java\Redis\pictureForMD\image3.png)

##### 缓存穿透 

客户端请求的数据在缓存和数据库中都不存在，这样缓存永远不生效，这些请求都会被打到数据库中

常见的解决方案有两种

###### 缓存空对象

对于缓存和数据库都没有的值，将一个空值缓存到Redis，实现简单，但有额外的内存消耗，可能造成短期的不一致。不过可以设置TTL，让这些垃圾数据过一会自动清除

###### 布隆过滤

做法是在Redis和客户端之间又添加一层拦截，如果数据不存在，直接拒绝，存在则放行

布隆过滤器可以简单理解为一个byte数组，里面存二进制位，将数据库中的数据基于哈希算法计算出哈希值，再转化为二进制位保存到布隆过滤器中，判断数据是否存在，其实就是判断对应位置是0还是1，存在与否是概率上的统计，不存在是真的不存在，存在不一定存在

优点是内存占用少，没有多余key，缺点是实现复杂，存在误判



以上方式都是被动解决缓存穿透，等待别人对你做出穿透再回应，也可以主动处理缓存穿透，比如增强id的复杂度，做好数据基础格式的校验，加强用户权限校验，做好热点参数的限流



##### 缓存雪崩

同一时间段大量的缓存key同时失效或者Redis服务器宕机，导致大量请求同时到达数据库

解决方案有很多

针对大量缓存key同时失效，可以为不同的key随机添加TTL值

针对Redis服务器宕机，可以利用Redis集群提高服务可用性，利用Redis的哨兵机制，当主机宕机，哨兵会自动的从从机里面选出一个替代主机，确保Redis一直对外提供服务，主从还可以实现数据同步。

还可以给缓存业务添加降级限流策略

还可以给业务添加多级缓存

##### 缓存击穿

也被称为热点key问题，即一个被高并发访问并且缓存重建业务较复杂的key突然失效了，无数的请求访问会在瞬间给数据库带来巨大的冲击

有两种解决方案 互斥锁和逻辑过期

###### 互斥锁

当有一个线程查询缓存未命中时，要从sql中获取数据写入Redis，在这之前就先获取一个锁，然后再重构数据，等到写入缓存后再释放锁。当其他线程查询缓存未命中，也想获取互斥锁的时候，就会失败，进入休眠，一会再重试查询缓存，直到写入线程释放互斥锁，然后在缓存中查到对应数据

###### 逻辑过期

既然缓存击穿是由于热点keyTTL过期导致的，就设置其TTL为永久，然后在value中添加一个expire字段作为逻辑过期时间，物理层面热点key永不过期，什么时候都可以被查到。当线程1查到热点key的时候发现逻辑时间已经过期了，就会获取一个锁重构数据，但不再是在本线程，而是新建一个新线程，在里面进行 查询数据库 重建缓存数据 写入缓存 重置逻辑过期时间 释放锁 而原来的线程1由于将重构数据的任务交给其他线程去做，自己就只需要返回过期数据即可

在重构线程归还锁之前，如果有其他线程查询缓存，会发现逻辑时间过期，于是想要获取互斥锁，失败，就发现有人在更新了，就返回过期的数据

 ![](D:\Java\Redis\pictureForMD\image4.png)

互斥锁没有额外内存消耗，保证一致性且实现简单，但线程需要等待，性能受影响，可能有死锁风险

逻辑过期线程无需等待，性能好，但不保证一致性，有额外内存消耗，实现复杂



###### 通过互斥锁解决缓存击穿

![](D:\Java\Redis\pictureForMD\image5.png)

###### 通过逻辑过期解决缓存击穿

![](D:\Java\Redis\pictureForMD\image6.png)



##### 缓存工具封装

需要满足

将任意Java对象序列化为json并存储在String类型的key中，并且可以设置TTL过期时间

将任意Java对象序列化为json并存储在String类型的key中，并且可以设置逻辑过期时间，用于处理缓存击穿问题

根据指定的key查询缓存，并反序列化为指定类型，利用缓存空值的方法解决缓存穿透问题

根据指定的key查询缓存，并反序列化为指定类型，需要利用逻辑过期解决缓存击穿问题

#### 探店博客功能

##### 发布探店笔记

图文结合 两个表

​	tb_blog 探店笔记表 包含笔记中的标题、文字、图片

​	tb_blog_comments 对探店笔记的评价

###### 实现查看详情页

查询一下即可

##### 点赞功能

同一个用户只能点一次，点完会高亮

再次点赞会取消点赞

两个需求都会回到判断用户有没有点过赞

这就需要用到Redis中的set结构

实现步骤

​	给blog添加字段islike以标识是否点过赞  

​	修改点赞，利用Redis set判断是否点过赞

​	修改根据id查blog的业务，判断当前用户是否点过赞，赋值islike

​	修改分页查询，同上

##### 点赞排行版

需要排序，所以需要用SortedSet

#### 优惠券秒杀

##### 全局唯一ID

订单如果使用数据库自增ID会出现一些问题

​	id规律性太明显

​	受单表数据量的限制

所以就需要用到全局ID生成器

###### 全局ID生成器

在分布式系统下用来生成全局唯一ID的工具，一般要满足以下特性

​	唯一性 高可用 高性能 递增性 安全性

可以使用Redis来满足所有特性，RedisString中存在increase，为了增加ID的安全性，我们可以不直接使用Redis自增的数据，而是拼接一些其他的信息

ID组成部分 符号位 1bit 永远为0 - 时间截 31bit 秒为单位 可用69年 - 序列号 32bit 秒内的计数器 支持每秒产生2^32个不同ID

##### 实现优惠券秒杀下单

分为平价券和秒杀券，平价券任意购买，特价券需要抢购

表关系如下，

​	tb_voucher 优惠券的基本信息，优惠金额、使用规则等

​	tb_seckill_voucher 优惠券的库存、开始抢购时间、结束抢购时间 



下单时需要判断两点 

​	秒杀是否开始或结束，如果尚未开始或已经结束则无法下单

​	库存是否充足

##### 超卖问题

经典的线程安全问题，解决办法就是加锁

锁可以分为悲观锁和乐观锁

​	悲观锁 --- 认为线程安全问题一定会发生，在操作数据之前获取锁，确保线程串行 例如Synchronized、Lock，性能不好

​	乐观锁 --- 不加锁，只是在更新数据时去判断有没有其他线程对数据做了修改，如果没有认为是安全的，自己才更新，反之重试或异常

乐观锁的常见判断方式有两种

​	版本号法 --- 增加字段 版本号，查库存和版本号，在修改的时候同时进行库存减和版本号加，且条件设为版本号仍与之前查到的相同且id正确。

​	CAS --- 但是既然我的库存也要查询和改动，那直接利用库存作为标识就好了，就出现了CAS方案，Compare And Switch

乐观锁存在成功率低的缺点，可以通过适当放宽条件来改善，例如对于库存问题，就可以将stack>0作为条件

如果不是库存问题，也可以通过分批加锁的方式来提高成功率，或分段锁，即把数据类的资源分成几份，同时去查

乐观锁虽然好用，但毕竟还要访问数据库，对于高并发场景，仅仅使用乐观锁是不够的

##### 一人一单

让用户id和券id唯一，简单来说就是做一个查询

![](D:\Java\Redis\pictureForMD\image7.png)

这里有一个 非常nb的细节

![](D:\Java\Redis\pictureForMD\image8.png)

如果我们仅仅是简单的做一个判断，仍然会产生线程安全问题，比如一个人同时查很多次，这时候数据库的值还没修改，里面并没有数据，会导致一人多单

那么该怎么解决呢，由于这种情况下是插入数据而非修改数据，所以并不能使用乐观锁，采用悲观锁来解决

但是在哪加悲观锁呢

![](D:\Java\Redis\pictureForMD\image9.png)

如果在方法上加，那么所有人在使用这个方法的时候都会经过锁，使这个方法变成串行，大大降低效能

我只需要在同一个人进来的时候加锁，阻拦同一个人的再次访问即可，那么可以给用户id加锁，先对一人一单的逻辑做一个封装

![](D:\Java\Redis\pictureForMD\image10.png)

这里对锁的对象做出解释，我希望锁的对象是单一的，如果直接传入userId，由于Long是包装类，是一个对象，每次都会新建一个对象，那么每次的userId都是不同的，所以我使用toString方法转成字符串，但toString方法底层是new了一个String对象，如果仅仅使用toString传进来的还是不同的对象，所以我调用intern，这个方法会返回字符串的规范表示，如果字符串池中已经包含了一个等于这个string对象的字符串，则返回池中的字符串，这样，对于同一个userId，其锁的对象就是同样的了

不过到这还没结束

如果将锁加在这里，会按如下执行 开启事务--获取锁--释放锁--提交事务，锁释放了意味着其他线程可以进入，此时事务还没提交，其他线程查询依然可能出现安全问题，那么锁的位置又需要改变了

![](D:\Java\Redis\pictureForMD\image11.png)

最后锁的位置在这个函数的外面即可，流程 加锁--开启事务--提交事务--释放锁，而且锁只针对单个用户，不锁其他人

但仍旧存在一个事务问题

这里我是对当前的createVoucherOrder函数加事务注解，并没有给调用该函数的函数加@Transactional

如图在调用函数的时候其实省略了this，这样调用this拿的是当前的VoucherOrderServiceImpl对象，而不是它的代理对象，事务要想生效，其实是spring对VoucherOrderServerImpl做了动态代理，用代理对象来进行事务处理，此时你的this是非代理对象，是没有事务功能的。所以我们需要拿到事务代理的对象

![](D:\Java\Redis\pictureForMD\image12.png)

完成以上操作还需要两个步骤 

​	添加aspectjweaver依赖，

​	在启动类添加一个注解暴露代理对象 @EnableAspectJAutoProxy(exposeProxy = true)

###### 一人一单的并发安全问题

通过加锁可以解决单机情况下的一人一单问题，但在集群模式下就不行了

锁的原理是在JVM内部维护了一个锁的监视器对象，但在集群部署的情况下会同时存在多台JVM，有各自的常量池

##### 分布式锁 

由于synchronized只能作用与单个JVM，所以当集群需要锁时，就要用到分布式锁

所有JVM共用一个锁监视器

需要满足 多进程可见 互斥 高可用 高性能（高并发） 安全性 等等

常见方式有三种 --- MySql Redis Zookeeper

​	MySql --- 利用MySql本身的互斥锁机制 可用性好 性能一般 安全方面断开连接，自动释放锁

​	Redis --- 利用setnx 可用性好 性能好 安全方面利用锁超时时间，到期释放，但需要考虑超时时间为多少

​	Zookeeper --- 利用节点的唯一性和有序性实现互斥 可用性好 性能一般 安全性好 节点一般是临时节点，断开连接自动释放

###### 基于Redis的分布式锁

实现两个基本方法

获取锁 --- setnx 

释放锁 --- del key 需要手动释放

如果释放锁之前服务宕机了，锁无法释放，就会发生死锁，需要加超时释放机制 expire

需要注意，expire与setnx需要保证原子性。原子性可以通过set后携带的参数来实现，所以最终语句为

​	set name nx ex seconds

获取锁的结果分为阻塞式和非阻塞式，阻塞式是等待直到可以获取锁，非阻塞式是直接返回一个结果

这里考虑到对CPU的占用和实现难度，选择非阻塞式，失败返回false  

###### 初级版本

![](D:\Java\Redis\pictureForMD\image13.png)

初级版本在一些情况下也会出现问题

如果业务阻塞太久了导致超过了超时时间，锁会被释放，锁会被其他线程获取，当原线程完成业务，释放锁，释放的是其他线程的锁，这时候锁就可以被其他线程获取

为了避免这个问题，需要在释放锁的时候加一个判断。在获取锁的时候添加线程标识，释放锁的时候判断线程标识是否是自己，如果是再释放

线程标识的添加可以使用UUID 因为不同JVM的线程id可能相同，所以用UUID来区分不同的JVM，用线程id来区分不同的线程

通过UUID解决了不同JVM线程ID相同的问题，但还存在分布式锁的原子性问题

由于锁的判断和释放是两个动作，所以可能在这两个动作之间产生阻塞，比如电脑回收垃圾，如果阻塞超过超时时间，锁释放，其他线程进入，获取锁后原线程阻塞结束，将直接执行释放锁的操作

###### Redis的原子性保证

Redis中有类事务机制，但需要结合乐观锁

推荐使用Redis的Lua脚本，在一个脚本中编写多条Redis命令，确保多条命令执行时的原子性，需要用到Lua编程语言

基本语法参考 https://www.runoob.com/lua/lua-tutorial.html

重点是Redis的调用函数 redis.call('命令名称', 'key', '其他参数', ......)

写好脚本后，需要用Redis命令来调用脚本，常见命令如下

EVAL script numkeys key [key ...] args [args ...]

例如 EVAL "return redis.call('set', 'name', 'jack')" 0

如果脚本中的key value不想写死，可以作为参数传递，key会放入KEYS数组，其他放入ARGS数组中，需要注意，在Lua中数组角标是从1开始的，取用的时候用数组角标取即可，例如

EVAL "return redis.call('set', 'KEYS[1]', 'ARGS[1]')" 1 name Rose

RedisTemplate调用Lua脚本的API如下：

![](D:\Java\Redis\pictureForMD\image14.png)

以上，我们已经基于setnx实现了生产可用的并发锁，但仍存在一些问题

​	不可重入 同一个线程不可多次获取同一把锁

​	不可重试 获取锁只尝试一次，没有重试机制

​	超时释放 如果业务耗时较长导致锁释放，会有安全问题

​	主从一致性 如果Redis是主从集群，主从同步存在延迟，当主机宕机，要从从机中选出一个新的主，从节点由于没有同步，没有锁标识，这时候其他线程可以趁虚而入拿到锁

虽然一般情况下基于setnx的锁已经够用，但如果需要实现以上特性，过于麻烦，可以利用现成的框架来实现

##### Redisson

在Redis基础上实现的Java驻内存数据网格。提供一系列分布式的Java常用对象

###### Redisson快速入门

需要引入依赖

        <dependency>
            <groupId>org.redisson</groupId>
            <artifactId>redisson</artifactId>
            <version>3.50.0</version>
        </dependency>

配置Redis客户端，两种方式

利用Java和配置在yml中通过Springboot整合实现，推荐第一种

![](D:\Java\Redis\pictureForMD\image15.png)

###### Redisson可重入锁原理

可重入锁就是同一线程可以反复拿到该锁，可以利用Redis中的Hash结构实现

利用Hash的key存储锁名 field存储线程名，value存储获取锁的次数，当线程第一次拿到锁后，设置锁键，并将value置为1，此后每一次再次拿锁前，先判断当前锁的线程是不是自己，如果是则将value值加一，释放锁的时候，并不是直接释放，而是每次释放都将value-1，然后判断value是否为0，如果等于零才释放锁

由于Hash没有nx这样的命令，所以需要手动判断锁是否存在，并手动设置有效期

![](D:\Java\Redis\pictureForMD\image16.png)

![](D:\Java\Redis\pictureForMD\image17.png)

###### Redisson的可重试机制

在Redisson的获取锁的脚本中，获取锁成功返回的是nil，获取锁失败返回的是锁的剩余有效期

尝试获取锁的结果返回到一个RFuture对象中，因为获取锁的函数是一个异步函数，函数执行完代表命令发出，结果是否拿到还不清楚

如果ttl为null，代表获取成功，反之需要重试

![](D:\Java\Redis\pictureForMD\image18.png)

重试会先计算获取锁所消耗的时间 如果消耗时间超过了最大等待时间，就返回false 还有剩余就重试

尝试不会立即尝试，而是利用subscribe函数来订阅别人释放锁的信号

那么信号源在哪呢，回顾之前Redisson释放锁的脚本里，在del命令后有一行publish命令，这个命令就是在发布一条消息通知 

接下来进行等待，等到最大剩余时间结束如果还没有收到释放锁的通知，就返回false 进入if

先取消订阅然后返回false

如果等到了获取锁的通知，继续往下走

![](D:\Java\Redis\pictureForMD\image19.png)

仍然先计算等待时间是否有剩余，如果没有返回false

再重新tryAcquire进行重试，成功或失败

失败重试，依旧不能立即重试，等待释放，这次采用的是getLatch，返回值是Semaphore --- 信号量，尝试获取释放锁的人释放的信号，如果经过等待时间没拿到结果返回false，在时间内拿到返回true

那么等多长时间呢，如果ttl小于剩余等待时间，那就等待ttl，大于就等time

无论哪个时间到期，程序都苏醒，然后重新获取剩余等待时间，如果时间到了，返回false，还很充足就通过while循环再试一次

那锁的超时该怎么解决呢，不能因为业务阻塞导致ttl到期从而让别人获取锁

###### Redisson锁的超时

如果传入的释放时间等于-1，也就是默认值，会走一个叫getLockWatchingTimeout()看门狗的函数，将默认时间设置为30s。

获取到Future对象后通过回调函数onComplete获取ttlRemain和异常，如果剩余时间为null说明获取锁成功，就调用scheduleExpirationRenewal到期更新，内部逻辑简单来说就是利用静态map存储每个锁，过了三分之一有效期后，重置有效期。

重置有效期是无限进行的，当传入的entry是旧entry，就不用执行该逻辑，因为以前已经执行过了

释放锁的时候会执行取消更新任务的函数，从静态map中取出entry，先移除线程id，再去除Timeout任务并取消，最后再把entry取消掉

![](D:\Java\Redis\pictureForMD\image20.png)

###### Redisson锁的主从一致问题

主从同步需要时间，给出的方案就是去掉主从，所有节点都可以读写，改变锁的获取方式

必须向每个Redis节点获取锁，想要增强可用性，也可以在节点后加主从，并且不会有主从一致问题，因为其他线程想要获取锁，会因为其他节点中的锁依旧存在而失败

![](D:\Java\Redis\pictureForMD\image21.png)

这种方法称为multilock---连锁

##### Redis秒杀优化

由于在优惠券流程中，购买资格校验与减库存创建订单如果放在一个线程中做，耗时太长，所以可以交给两个线程，并且可以将购买资格的校验交给Redis

![](D:\Java\Redis\pictureForMD\image22.png)

###### 库存判断

利用Redis中String key存库存id，value存剩余数量，不过要记住当下单完成要将剩余数量减一

###### 一人一单

需要记录商品id 一个商品id对应多个用户id，且用户id不能重复，可以利用set来实现

![](D:\Java\Redis\pictureForMD\image23.png)

以上逻辑为了确保原子性，可以用lua脚本实现

后续逻辑

![](D:\Java\Redis\pictureForMD\image24.png)

这种方法仍然存在线程安全问题 包括内存限制问题，数据安全问题。

比如，由于我们的数据存在内存中，如果服务器突然宕机，存在内存中的数据会消失，造成数据安全问题

再比如，任务刚取出要执行，但是机器出问题，任务不会执行，但因为已经从队列中被取出，导致再也不会被执行，出现任务丢失

##### Redis消息队列实现异步秒杀

可以用消息队列解决以上问题

###### 消息队列MessageQueue

最简单的包括三个角色  生产者 --- 消息队列 --- 消费者

消息队列 --- 存储和管理消息，也被称为消息代理

​	判断秒杀和库存时间 校验一人一单 发送券id和用户id到信息队列

生产者 --- 发送消息到消息队列

​	消息有序，保证消息至少被处理一次和保证信息安全

消费者 --- 从消息队列获取消息并处理消息

​	接受消息，完成下单

Redis提供三种不同方式来实现

​	list 基于list模拟消息队列

​	PubSub 基本的点对点消息模型

​	Stream 比较完善的消息队列模型

###### 基于List模拟消息队列

利用RPUSH和LPOP或LPUSH和RPOP 不过非阻塞，没消息会返回null 所以用BRPUSH和BLPOP

优点

​	Redis存储，不受JVM内存上限， 基于Redis数据持久化，保证安全， 满足消息有序

缺点

​	无法避免消息丢失， 只支持单消费者

###### 基于PubSub（发布订阅）的消息队列

PubSub是Redis2.0版本引入的消息传递模型，消费者可以订阅一或多个channel，生产者向channel发送消息后，所有订阅者都可以收到

subscribe channel [channel] 订阅一个或多个频道

publish channel msg 向一个频道发送消息

psubscribe pattern [pattern] 订阅与pattern格式匹配的所有频道

​	? --- 匹配一个字符 h?llo -- hello hallo  hhllo

​	* --- 匹配零个或多个字符 h*llo -- hllo heeeeello

​	[] --- 匹配括号中的具体字符 h[ae]llo -- hello hallo

优点 支持发布订阅模式，支持多生产多消费

缺点 不支持数据持久化，无法避免消息丢失，消息堆积有上限

###### 基于Stream的消息队列

Redis5.0引入的一种新的数据模型

发消息 -- xadd 

![](D:\Java\Redis\pictureForMD\image25.png)

读取消息 -- xread

![](D:\Java\Redis\pictureForMD\image26.png)

起始id选择$时，容易出现漏消息的问题

xread的特点

​	消息可回溯， 一个消息可以被多个消费者读取， 可以阻塞获取， 有消息漏读的风险

###### 消费者组 Consumer Group	

将多个消费者划分到一个组中，监听同一个队列，有以下特点

​	消息分流 -- 队列中消息分流给组内不同消费者，而不是重复消费，从而加快处理速度

​	消息标识 -- 维护一个标识，记录最后一个被处理的消息，确保每个消息都被处理

​	消息确认 -- 消费者获取消息后，消息处于pending状态，并存入一个pending-list 处理完后需要通过XACK来确认消息，标记消息为已处理，才会从pending-list中移除，确保消息拿到一定被消费一次

创建消费者组

​	xgroup create key groupName ID [MKSTREAM]

​	key -- 队列名称 groupName -- 消费者名称 ID -- 起始ID标识，$代表队列中最后一个，0代表队列中第一个

​	MKSTREAM -- 队列不存在时自动创建队列

其他常见	

​	xgroup destory key groupName 删除指定消费者组

​	xgroup createconsumer key groupName consumername 给指定消费者组添加消费者

​	xgroup delconsumer key groupName consumername 删除消费者组中的指定消费者

从消费者组中读取消息

​	xreadgroup group group consumer [COUNT count] [BLOCK milliseconds] [NOACK] STERAMS key [key...] ID [ID...]

​	NOACK -- 不用消费者确认

​	ID 获取消息的起始ID

​		> 从下一个未消费的消息开始

​		其他，例如0 根据指定id从pending-list中获取已消费但未确认的消息，例如0，是从pending-list中的第一个消息开始

​		一般正常都用> 出现异常再用其他

手动确认消息

​	XACK key groupName id

查看pending队列

​	XPENDING key group [[IDLE min-idle-time] start end count [consumer]]

​		min-idle-time -- 空闲时间，指定后空闲超过该时间才会返回

​		start -- 想获取的最小id

​		end -- 想获取的最大id start和end指定为-+代表所有

​		count -- 想获取的数量

​		consumer -- 想获取哪个消费者的pendinglist

xreadgroup命令特点

​	消息可回溯， 可以多消费者争抢， 可以阻塞读取， 没有消息漏读的风险， 有消息确认机制

###### 基于Stream消息队列的异步秒杀

![](D:\Java\Redis\pictureForMD\image27.png)

![](D:\Java\Redis\pictureForMD\image28.png)



#### 好友关注

##### 关注和取关

需要实现两个接口 关注和取关 判断是否关注

关注是User之间的关系，用一张表tb_follow来维护

##### 共同关注

将每个用户关注的人存入Redis，利用set数据结构，当查询共同关注时，取set交集并返回

##### 关注推送

也叫做Feed流，为用户持续提供沉浸体验，通过无限下拉刷新获取新的信息

Feed流有常见两种模式

​	TimeLine 不做内容筛选，简单的按照内容发布时间排序，常用于好友或关注。例如朋友圈 

​		优点是信息全面，不会缺失，且实现相对简单

​		缺点是信息噪音多，用户不一定感兴趣

​	智能排序 利用只能算法屏蔽掉违规的、用户不感兴趣的内容。推送用户感兴趣的信息来吸引用户

​		优点 投喂用户感兴趣的信息，用户粘度较高，容易沉迷

​		缺点 如果算法不精确，可能起到反作用

###### 实现方案1 拉模式 --- 读扩散

笔记的发送者会有一个发件箱，所有的笔记都存在发件箱中，粉丝有一个收件箱，但收件箱只有在下拉刷新的时候才会将发件箱的内容获取，排序，并填充进去，这样做读取的延迟较高，这也是拉模式最主要的缺点

###### 实现方案2 推模式 --- 写扩散

去掉发件箱，保留收件箱，笔记发送者的消息会直接推送到所有粉丝的收件箱中，延迟低，但对于大粉丝数容易炸

###### 实现方案3 推拉结合 --- 读写混合

对于粉丝少的博主，采用推模式

对于大v的粉丝，对粉丝做出区分，普通粉丝和活跃粉丝，对于活跃粉丝利用推模式，对于普通粉丝利用拉模式



根据点评项目实际，选择推模式完成

需要修改新增探店笔记的任务，在保存blog到数据库的同时，推送到粉丝的收件箱，收件箱满足按照时间戳排序，必须用Redis的数据结构实现，查询收件箱数据的时候，可以实现分页查询

对于这些要求，我们发现使用Redis中的list和Sortedset似乎都能实现，那么该使用哪个呢

对于Feed流中的分页，由于Feed流中的数据会不断变化，所以数据的角标也在变化，传统的分页模式不再适用

所以我们选择SortedSet来实现这种数据在不断变化的分页

###### 推模式实现

![](D:\Java\Redis\pictureForMD\image29.png)

###### 实现滚动分页查询

利用SortedSet命令 zrangebyscore实现，如果想要倒序就用zrevrangebyscore实现

总共需要四个参数 max min offset count 分别是分数最大值，最小值，从符合条件的第几个开始，筛选几个

![](D:\Java\Redis\pictureForMD\image30.png)

![](D:\Java\Redis\pictureForMD\image31.png)

#### 附近的商户

##### GEO数据结构

GEO代表地理坐标，帮助我们根据经纬度检索数据

GEOADD 添加一个地理空间信息，包含经度longitude，纬度latitude，值member

GEODIST 计算两个点距离并返回

GEOHASH 将指定member的坐标转为hash字符串形式返回

GEOPOS 返回指定member的坐标

GEORADIUS 指定圆心 半径，找到该圆内包含的所有member，并按照与圆心之间的距离排序后返回，6.2后废弃

GEOSEARCH 在指定范围内搜锁member，并按照与指定点之间的距离排序后返回，范围圆形或矩形，6.2新功能

GEOSEARCHSTORE 与GEOSEARCH功能一致，不过可以把结果存储到一个指定的key，6.2新功能

##### 附近商户搜索

需要先创建商铺分类表

![](D:\Java\Redis\pictureForMD\image32.png)

然后实现查询逻辑

![](D:\Java\Redis\pictureForMD\image33.png)

![](D:\Java\Redis\pictureForMD\image34.png)



#### 用户签到

##### BitMap用法

按月统计用户签到信息，签到记录为1，未签到为0

SETBIT 存0/1

GETBIT 取

BITCOUNT 统计1的数量

BITFIELD 修，增，查BitMap中值，一次可查多个

BITFIELD_RO 获取BIT数组，以十进制返回

BITOP 多个BitMap结果做位运算

BITPOS 查找指定范围内第一个0或1

##### 签到功能

BitMap底层基于String，所以封装到了字符串相关操作中

![](D:\Java\Redis\pictureForMD\image35.png)

##### 签到统计

连续签到天数 --- 最后一次签到向前统计

如何得到本月到今天为止所有的签到数据 --- BIFGIELD key GET u[DayOfMonth] 0 得到一个十进制数

如何从后向前遍历每一个bit位 --- 与1做与运算，就能得到最后一个bit位，随后右移一位，就能得到下一位

#### UV统计

UV uniqueVisitor，独立访客量，一天内单个用户多次访问，只记录一次

PV pageView 页面访问量/点击量，用户每访问网站的一个页面，记录一次pv，用户多次打开页面，则记录多次pv。往往用来衡量网站的流量

由于流量太大，巨大的数据写入Redis显然是不现实的，这就需要用到HyperLogLog

##### HyperLogLog

HLL是从LogLog派生的概率算法，用于确定非常大的集合的基数

Redis中的HLL基于String结构实现，单个HLL内存永远小于16KB，但测量结果有0.81%的误差，不过对于UV统计来说完全可以忽略

PFADD key element [element...] 添加

PFCOUNT key [key...] 计数

PFMERGE destkey sourcekey [sourcekey...] 合并

##### 实现

略

## Redis高级

