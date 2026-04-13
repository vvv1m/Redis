package com.vvv1m.service.impl;

import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import com.vvv1m.dto.LoginFormDTO;
import com.vvv1m.dto.Result;
import com.vvv1m.dto.UserDTO;
import com.vvv1m.entity.User;
import com.vvv1m.mapper.UserMapper;
import com.vvv1m.service.IUserService;
import com.vvv1m.utils.RedisConstants;
import com.vvv1m.utils.RegexUtils;
import com.vvv1m.utils.SystemConstants;
import com.vvv1m.utils.UserHolder;

import cn.hutool.core.bean.BeanUtil;
import cn.hutool.core.bean.copier.CopyOptions;
import cn.hutool.core.util.RandomUtil;
import jakarta.annotation.Resource;
import jakarta.mail.Message;
import jakarta.mail.internet.InternetAddress;
import jakarta.mail.internet.MimeMessage;
import jakarta.servlet.http.HttpSession;

import java.time.LocalDateTime;
import java.time.format.DateTimeFormatter;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.TimeUnit;

import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.data.redis.connection.BitFieldSubCommands;
import org.springframework.data.redis.core.StringRedisTemplate;
import org.springframework.mail.MailException;
import org.springframework.mail.javamail.JavaMailSender;
import org.springframework.mail.javamail.MimeMessagePreparator;
import org.springframework.stereotype.Service;

/**
 * 继承的ServiceImpl是Mybatis-plus提供的 简单的实现单表的增删改查
 * ServiceImpl是知道我们查的是User表，因为在User类中书写了注解@Tablename
**/
@Service
public class UserServiceImpl extends ServiceImpl<UserMapper, User> implements IUserService{
    @Autowired
    private JavaMailSender mailSender;

    @Resource
    StringRedisTemplate stringRedisTemplate;

    @Override
    public Result sendCodeByPhone(String phone, HttpSession session) {
        // 校验手机号
        if(!RegexUtils.isEmailInvalid(phone)){
            // 失败直接报错
            return Result.fail("invalid phone number");
        }
        // 成功则生成验证码并保存验证码到Session
        String code = RandomUtil.randomNumbers(6);
        log.debug("your code is " + code);
        // session.setAttribute("code", code);


        //保存验证码到Redis
        stringRedisTemplate.opsForValue().set(RedisConstants.LOGIN_CODE_KEY + phone, code, 
                                            RedisConstants.LOGIN_CODE_TTL, TimeUnit.MINUTES);
        //发送验证码
        
        return Result.success();
    }

    @Override
    public Result sendCodeByEmail(String email, HttpSession session) {
        // 校验邮箱
        if(RegexUtils.isEmailInvalid(email)){
            // 失败直接报错
            return Result.fail("invalid email number");
        }
        // 成功则生成验证码并保存验证码到Session
        String code = RandomUtil.randomNumbers(6);
        log.debug("your code is " + code);
        //session.setAttribute("code", code);
        stringRedisTemplate.opsForValue().set(RedisConstants.LOGIN_CODE_KEY + email, code, 
                                            RedisConstants.LOGIN_CODE_TTL, TimeUnit.MINUTES);
        
        //发送验证码
        MimeMessagePreparator preparator = new MimeMessagePreparator() {

            @Override
            public void prepare(MimeMessage mimeMessage) throws Exception {
                mimeMessage.setRecipient(Message.RecipientType.TO, 
                        new InternetAddress(email));
                mimeMessage.setFrom(new InternetAddress("wangyiming0517@qq.com"));
                mimeMessage.setText("Your code is " + code);
            }
            
        };

		try {
			this.mailSender.send(preparator);
		}
		catch (MailException ex) {
			System.err.println(ex.getMessage());
		}
        log.debug("send code successfully");
        return Result.success();
    }

    @Override
    public Result login(LoginFormDTO loginForm, HttpSession session) {
        // 校验手机号和验证码
        String phone = loginForm.getPhone();
        if(RegexUtils.isPhoneInvalid(phone)){
            return Result.fail("invalid phone number");
        }
        //依旧是短信功能未实现做出的替代
        // if(RegexUtils.isEmailInvalid(phone)){
        //     return Result.fail("invalid email");
        // }
        // 校验验证码
        String code = loginForm.getCode();
        log.debug("code is " + code);
        String cacheCode = stringRedisTemplate.opsForValue().get(RedisConstants.LOGIN_CODE_KEY + phone);
        log.debug("cacheCode is " + (String)cacheCode);
        // 不一致则报错
        if(code == null || !code.equals(cacheCode)){
            return Result.fail("wrong code");
        }

        // 一致则根据手机号查询用户 select * from tb_user where phone = ?
        User user = query().eq("phone", phone).one();
        if(user == null){
            //不存在则注册，创建一个新用户
            user = createUserByPhone(phone);
        }
        // 保存用户到session 1 随机生成Token 2 将User对象转为HashMap存储 3 存储 并返回客户端
        String token = UUID.randomUUID().toString();
        UserDTO userDTO = BeanUtil.copyProperties(user, UserDTO.class);
        //session.setAttribute("user", cn.hutool.core.bean.BeanUtil.copyProperties(user, UserDTO.class));
        Map<String, Object> userMap = BeanUtil.beanToMap(userDTO, new HashMap<>()
                                        , CopyOptions.create()
                                            .setIgnoreNullValue(true)   //忽略空值异常
                                            //对field中的值做出修改
                                            .setFieldValueEditor((fieldname, fieldvalue)->fieldvalue.toString())
                                    );


        stringRedisTemplate.opsForHash().putAll(RedisConstants.LOGIN_USER_KEY + token, userMap);
        // 设置token有效期
        // 这样设置的有效期即使用户进行操作，也会在30M后过期，所以要利用拦截器添加更新token的逻辑
        stringRedisTemplate.expire(RedisConstants.LOGIN_USER_KEY + token, RedisConstants.LOGIN_USER_TTL, 
                                TimeUnit.MINUTES);

        return Result.success(token);
    }

    private User createUserByPhone(String phone) {
        User user = new User();
        user.setPhone(phone);
        user.setNickName(SystemConstants.USER_NICK_NAME_PREFIX + RandomUtil.randomString(10));
        save(user);
        return user;
    }

    @Override
    public Result queryById(Long id) {
        User user = query().eq("id", id).one();
        if(user == null) return Result.fail("null user");
        UserDTO userDTO = BeanUtil.copyProperties(user, UserDTO.class);
        return Result.success(userDTO);
    }

    @Override
    public Result sign() {
        //获取用户
        Long userId = UserHolder.getUser().getId();
        //获取日期
        LocalDateTime now = LocalDateTime.now();
        //拼接key
        String keySuffix = now.format(DateTimeFormatter.ofPattern(":yyyyMM"));
        String key = RedisConstants.USER_SIGN_KEY + userId + keySuffix;
        //获取今天是这个月的第几天
        int dayOfMonth = now.getDayOfMonth(); // 返回1-31 offset是0-30 所以-1
        //写入redis
        stringRedisTemplate.opsForValue().setBit(key, dayOfMonth - 1, true);
        //
        return Result.success();
    }

    @Override
    public Result signCount() {
        //获取用户
        Long userId = UserHolder.getUser().getId();
        //获取日期
        LocalDateTime now = LocalDateTime.now();
        //拼接key
        String keySuffix = now.format(DateTimeFormatter.ofPattern(":yyyyMM"));
        String key = RedisConstants.USER_SIGN_KEY + userId + keySuffix;
        //获取今天是这个月的第几天
        int dayOfMonth = now.getDayOfMonth();
        // 获取截止今天本月所有的签到记录
        List<Long> result = stringRedisTemplate.opsForValue().bitField(
                        key, BitFieldSubCommands.create() //子命令创建
                        .get(BitFieldSubCommands.BitFieldType.unsigned(dayOfMonth)) //子命令得到到今天为止的位数的十进制无符号数
                        .valueAt(0) //从0开始查
                );
        if(result == null || result.isEmpty()){
            return Result.success(0);
        }
        Long num = result.get(0);
        if(num == null || num == 0) return Result.success(0);
        //循环遍历
        int count = 0;
        while(true){
            // 和1做与，得到最后一个bit位， 判断该位是否是0
            if((num & 1) == 0){
                break;
            }else{
                count++;
            }
            // 将数字右移一位，抛弃最后一个bit
            num >>>= 1;
        }
        return Result.success(count);
    }

}
