package com.vvv1m.controller;

import com.vvv1m.dto.LoginFormDTO;
import com.vvv1m.dto.Result;
import com.vvv1m.dto.UserDTO;
import com.vvv1m.entity.UserInfo;
import com.vvv1m.service.IUserInfoService;
import com.vvv1m.service.IUserService;
import com.vvv1m.utils.UserHolder;

import lombok.extern.slf4j.Slf4j;
import org.springframework.web.bind.annotation.*;

import jakarta.annotation.Resource;
import jakarta.servlet.http.HttpSession;
import org.springframework.web.bind.annotation.GetMapping;
import org.springframework.web.bind.annotation.RequestParam;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestBody;




@Slf4j
@RestController
@RequestMapping("/user")
public class UserController {

    @Resource
    private IUserService userService;

    @Resource
    private IUserInfoService userInfoService;

    /**
     * 发送手机验证码
     */
    @PostMapping("code")
    public Result sendCodeByPhone(@RequestParam("phone") String phone, HttpSession session) {
        // 发送短信验证码并保存验证码
        // 由于通过短信验证需要第三方云服务费用，先采用发送邮件方式进行
        return userService.sendCodeByPhone(phone, session);
    }
    // @PostMapping("code")
    // public Result sendCodeByEmail(@RequestParam("email") String email, HttpSession session) {
    //     // 发送短信验证码并保存验证码
    //     return userService.sendCodeByEmail(email, session);
    // }

    /**
     * 登录功能
     * @param loginForm 登录参数，包含手机号、验证码；或者手机号、密码
     */
    @PostMapping("/login")
    public Result login(@RequestBody LoginFormDTO loginForm, HttpSession session){
        return userService.login(loginForm, session);
        // 实现登录功能

    }

    /**
     * 登出功能
     * @return 无
     */
    @PostMapping("/logout")
    public Result logout(){
        // 实现登出功能
        return Result.fail("功能未完成");
    }

    @GetMapping("/me")
    public Result me(){
        UserDTO user = UserHolder.getUser();
        return Result.success(user);
    }

    @GetMapping("/info/{id}")
    public Result info(@PathVariable("id") Long userId){
        // 查询详情
        UserInfo info = userInfoService.getById(userId);
        if (info == null) {
            // 没有详情，应该是第一次查看详情
            return Result.success();
        }
        info.setCreateTime(null);
        info.setUpdateTime(null);
        // 返回
        return Result.success(info);
    }
    @GetMapping("/{id}")
    public Result queryById(@PathVariable("id") Long id) {
        return userService.queryById(id);
    }
    @PostMapping("/sign")
    public Result sign() {
        return userService.sign();
    }
    @GetMapping("/sign/count")
    public Result signCount() {
        return userService.signCount();
    }
    
    
}
