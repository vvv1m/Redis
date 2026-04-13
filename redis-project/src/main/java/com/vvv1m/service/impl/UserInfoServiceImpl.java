package com.vvv1m.service.impl;

import com.vvv1m.entity.UserInfo;
import com.vvv1m.mapper.UserInfoMapper;
import com.vvv1m.service.IUserInfoService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;


@Service
public class UserInfoServiceImpl extends ServiceImpl<UserInfoMapper, UserInfo> implements IUserInfoService {

}
