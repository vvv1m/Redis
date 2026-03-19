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
