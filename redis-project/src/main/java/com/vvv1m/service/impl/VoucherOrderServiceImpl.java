package com.vvv1m.service.impl;

import com.vvv1m.dto.Result;
import com.vvv1m.entity.VoucherOrder;
import com.vvv1m.mapper.VoucherOrderMapper;
import com.vvv1m.service.IVoucherOrderService;
import com.vvv1m.utils.RedisIdWorker;
// import com.vvv1m.utils.SimpleRedisLock;
import com.vvv1m.utils.UserHolder;

import cn.hutool.core.bean.BeanUtil;
import jakarta.annotation.PostConstruct;
import jakarta.annotation.PreDestroy;
import jakarta.annotation.Resource;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;

import java.time.Duration;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

import org.redisson.api.RLock;
import org.redisson.api.RedissonClient;
import org.springframework.aop.framework.AopContext;
import org.springframework.core.io.ClassPathResource;
import org.springframework.data.redis.connection.stream.Consumer;
import org.springframework.data.redis.connection.stream.MapRecord;
import org.springframework.data.redis.connection.stream.ReadOffset;
import org.springframework.data.redis.connection.stream.StreamReadOptions;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.data.redis.core.script.DefaultRedisScript;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

@Service
public class VoucherOrderServiceImpl extends ServiceImpl<VoucherOrderMapper, VoucherOrder>
        implements IVoucherOrderService {
    private volatile boolean isRunning = true;
    @Resource
    private SeckillVoucherServiceImpl seckillVoucherServiceImpl;
    @Resource
    private RedisIdWorker redisIdWorker;
    @Resource
    private StringRedisTemplate stringRedisTemplate;
    @Resource
    private RedissonClient redissonClient;
    private IVoucherOrderService proxy;
    //阻塞队列
    private static final DefaultRedisScript<Long> SECKILL_SCRIPT;
    //初始化脚本
    static{
        SECKILL_SCRIPT = new DefaultRedisScript<>();
        //指定文件路径
        SECKILL_SCRIPT.setLocation(new ClassPathResource("seckill.lua"));
        //指定结果类型
        SECKILL_SCRIPT.setResultType(Long.class);
    }

    //线程池
    private static final ExecutorService SECKILL_ORDER_EXECUTOR = Executors.newSingleThreadExecutor();

    //开启额外线程从消息队列中获取消息
    private class VoucherOrderHandler implements Runnable{
        String queueName = "stream.orders";

        @SuppressWarnings("unchecked")
        @Override
        public void run() {
            while(isRunning){
                try {
                    // 获取队列中的订单信息 xreadgroup group g1
                    List<MapRecord<String,Object,Object>> list = stringRedisTemplate.opsForStream().read(
                                                Consumer.from("g1", "c1"),
                                                StreamReadOptions.empty().count(1).block(Duration.ofSeconds(2)),             
                                                org.springframework.data.redis.connection.stream.StreamOffset.create(queueName, ReadOffset.lastConsumed())
                                            );
                    // 判断获取是否成功
                    if(list == null || list.isEmpty()){
                        // 失败说明没有消息，继续下一次循环
                        continue;
                    }
                    // 成功则可以下单
                    // 先要解析数据
                    MapRecord<String,Object,Object> mapRecord = list.get(0);
                    Map<Object,Object> value = mapRecord.getValue();
                    VoucherOrder voucherOrder = BeanUtil.fillBeanWithMap(value, new VoucherOrder(), true);
                    // 需要进行ACK确认
                    stringRedisTemplate.opsForStream().acknowledge(queueName, "g1", mapRecord.getId());
                    // 创建订单
                    handleVoucherOrder(voucherOrder);
                } catch (Exception e) {
                    // TODO Auto-generated catch block
                    log.error("处理订单异常", e);   
                    handlePendingList();
                }
            }
        }
        @SuppressWarnings("unchecked")
        private void handlePendingList(){
            while(isRunning){
                try {
                    // 获取队列中的订单信息 xreadgroup group g1
                    List<MapRecord<String,Object,Object>> list = stringRedisTemplate.opsForStream().read(
                                                Consumer.from("g1", "c1"),
                                                StreamReadOptions.empty().count(1),             
                                                org.springframework.data.redis.connection.stream.StreamOffset.create(queueName, ReadOffset.from("0"))
                                            );
                    // 判断获取是否成功
                    if(list == null || list.isEmpty()){
                        // 失败说明没有消息，结束循环
                        break;
                    }
                    // 成功则可以下单
                    // 先要解析数据
                    MapRecord<String,Object,Object> mapRecord = list.get(0);
                    Map<Object,Object> value = mapRecord.getValue();
                    VoucherOrder voucherOrder = BeanUtil.fillBeanWithMap(value, new VoucherOrder(), true);
                    // 需要进行ACK确认
                    stringRedisTemplate.opsForStream().acknowledge(queueName, "g1", mapRecord.getId());
                    // 创建订单
                    handleVoucherOrder(voucherOrder);
                } catch (Exception e) {
                    // TODO Auto-generated catch block
                    log.error("处理pendingList异常", e);
                    try {
                        Thread.sleep(20);
                    } catch (InterruptedException e1) {
                        // TODO Auto-generated catch block
                        e1.printStackTrace();
                    }
                }
            }
        }
    }
    
    //创建订单所需的线程，与阻塞队列相配合
    // private BlockingQueue<VoucherOrder> orderTasks = new ArrayBlockingQueue<>(1024*1024);
    // private class VoucherOrderHandler implements Runnable{
    //     @Override
    //     public void run() {
    //
    //         while(true){
    //             try {
    //                 // 获取队列中的订单信息
    //                 VoucherOrder voucherOrder = orderTasks.take();
    //                 // 创建订单
    //                 handleVoucherOrder(voucherOrder);
    //
    //             } catch (InterruptedException e) {
    //                 // TODO Auto-generated catch block
    //                 log.error("处理订单异常", e);
    //             }
    //         }
    //     }
    //
    // }
    
    @PostConstruct //代表在当前类初始化完毕后再开始执行
    private void init(){
        SECKILL_ORDER_EXECUTOR.submit(new VoucherOrderHandler());
    }
    @PreDestroy
    private void destory(){
        isRunning = false;
        if(SECKILL_ORDER_EXECUTOR != null){
            SECKILL_ORDER_EXECUTOR.shutdownNow();
        }
    }
    public void handleVoucherOrder(VoucherOrder voucherOrder) {
        // 获取用户
        Long userId = voucherOrder.getUserId();
        // 创建锁对象
        // SimpleRedisLock lock = new SimpleRedisLock(stringRedisTemplate, "order:" +
        // userId);
        RLock lock = redissonClient.getLock("order:" + userId);

        // boolean tryLock = lock.tryLock(20);
        // 三个参数 waitTime 默认参数-1，代表不等待，失败立即返回
        // leaseTime 释放时间 默认参数30 unit默认seconds
        boolean tryLock = lock.tryLock();
        if (!tryLock) {
            // 获取失败
            log.error("已经下过单了");
        }
        try {
            // 不能在这个地方获取代理对象了，原因是这里已经在子线程中，该方法只能获取父线程对象，需要提前获取
            // 这里可以放在成员变量的位置
            // proxy = (IVoucherOrderService) AopContext.currentProxy();
            proxy.createVoucherOrder(voucherOrder);
        } finally {
            lock.unlock();
        }

        throw new UnsupportedOperationException("Unimplemented method 'handleVoucherOrder'");
    }
    //利用Redis提供的Stream进行优化
    
    @Override
    public Result seckillVoucher(Long voucherId) {
        // 1 do lua
        Long userId = UserHolder.getUser().getId();
        // 获取订单id
        long orderId = redisIdWorker.nextId("order");
        Long result = stringRedisTemplate.execute(
                        SECKILL_SCRIPT, 
                        Collections.emptyList(), 
                        voucherId.toString(), userId.toString(), String.valueOf(orderId)
                    );
        // 2 判断结果是否为0
        int res = result.intValue();
        // 3 不为零代表没有资格
        if(res != 0){
            return Result.fail(res == 1 ? "no enough voucher":"can not buy again");
        }

        proxy = (IVoucherOrderService) AopContext.currentProxy();
    
        return Result.success(orderId);
    }


    //将消息传入阻塞队列的改进
    // private BlockingQueue<VoucherOrder> orderTasks = new ArrayBlockingQueue<>(1024*1024);
    // @Override
    // public Result seckillVoucher(Long voucherId) {
    //     // 1 do lua
    //     Long userId = UserHolder.getUser().getId();
    //     Long result = stringRedisTemplate.execute(
    //                     SECKILL_SCRIPT, 
    //                     Collections.emptyList(), 
    //                     voucherId.toString(), userId.toString()
    //                 );
    //     // 2 判断结果是否为0
    //     int res = result.intValue();
    //     // 3 不为零代表没有资格
    //     if(res != 0){
    //         return Result.fail(res == 1 ? "no enough voucher":"can not buy again");
    //     }
    //     // 4 TODO 为零有资格，把下单信息保存到阻塞队列
    //    long orderId = redisIdWorker.nextId("order");
    //     // 4.1 封装
    //     VoucherOrder voucherOrder = new VoucherOrder();
    //     // 获取订单id
    //     voucherOrder.setId(orderId);
    //     // 获取用户id
    //     voucherOrder.setUserId(userId);
    //     // 代金券id
    //     voucherOrder.setVoucherId(voucherId); 
    // 
    //     // 4.2 放入阻塞队列
    //     orderTasks.add(voucherOrder);
    //     proxy = (IVoucherOrderService) AopContext.currentProxy();
    //
    //     return Result.success(orderId);
    // }

    //原始版本
    // @Override
    // public Result seckillVoucher(Long voucherId) {
    //
    //     // 查询优惠券
    //     SeckillVoucher seckillVoucher = seckillVoucherServiceImpl.getById(voucherId);
    //     // 判断秒杀是否开始
    //     if (seckillVoucher.getBeginTime().isAfter(LocalDateTime.now())) {
    //         return Result.fail("seckill not begin");
    //     }
    //     // 判断秒杀是否结束
    //     if (seckillVoucher.getEndTime().isBefore(LocalDateTime.now())) {
    //         return Result.fail("seckill ended");
    //     }
    //     // 判断库存是否充足
    //     if (seckillVoucher.getStock() < 1) {
    //         return Result.fail("no enough seckill voucher");
    //     }
    //     // // 扣减库存
    //     // boolean flag = seckillVoucherServiceImpl.update()
    //     //         .setSql("stock = stock - 1")
    //     //         .eq("voucher_id", voucherId).gt("stock", seckillVoucher.getStock()) // where id = ? and stack > 0
    //     //         .update();
    //     // if (!flag)
    //     //     return Result.fail("no enough seckill voucher");
    //
    //     Long userId = UserHolder.getUser().getId();
    //     // 创建锁对象
    //     // SimpleRedisLock lock = new SimpleRedisLock(stringRedisTemplate, "order:" +
    //     // userId);
    //     RLock lock = redissonClient.getLock("order:" + userId);
    //
    //     // boolean tryLock = lock.tryLock(20);
    //     // 三个参数 waitTime 默认参数-1，代表不等待，失败立即返回
    //     // leaseTime 释放时间 默认参数30 unit默认seconds
    //     boolean tryLock = lock.tryLock();
    //     if (!tryLock) {
    //         // 获取失败
    //         return Result.fail("you have ordered");
    //     }
    //     try {
    //         IVoucherOrderService proxy = (IVoucherOrderService) AopContext.currentProxy();
    //         return proxy.createVoucherOrder(voucherId);
    //     } finally {
    //         lock.unlock();
    //     }
    //
    // }

    @Transactional
    @Override
    public void createVoucherOrder(VoucherOrder voucherOrder) {
        // 一人一单
        // 查询
        Long userId = voucherOrder.getUserId();
        // 判断订单是否存在
        long count = query().eq("user_id", userId).eq("voucher_id", voucherOrder.getId()).count();
        if (count > 0) {
            // 用户已经购买过了
            log.error("can not buy again");
        }
        boolean success = seckillVoucherServiceImpl.update()
                .setSql("stock = stock - 1")
                .eq("voucher_id", voucherOrder.getId()).gt("stock", 0) // where id = ? and stack > 0
                .update();
        if(!success){
            log.error("not enough stock");
        }
        // 写入数据库
        save(voucherOrder);
    }

}