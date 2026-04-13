package com.vvv1m.service;

import com.baomidou.mybatisplus.extension.service.IService;
import com.vvv1m.dto.LoginFormDTO;
import com.vvv1m.dto.Result;
import com.vvv1m.entity.User;

import jakarta.servlet.http.HttpSession;


public interface IUserService extends IService<User> {

    Result sendCodeByPhone(String phone, HttpSession session);
    Result sendCodeByEmail(String email, HttpSession session);
    Result login(LoginFormDTO loginForm, HttpSession session);
    Result queryById(Long id);
    Result sign();
    Result signCount();
}
