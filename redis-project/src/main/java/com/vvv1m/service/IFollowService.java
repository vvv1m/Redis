package com.vvv1m.service;

import com.vvv1m.dto.Result;
import com.vvv1m.entity.Follow;
import com.baomidou.mybatisplus.extension.service.IService;


public interface IFollowService extends IService<Follow> {

    Result follow(Long id, boolean isFollow);

    Result isFollow(Long id);

    Result commonFollow(Long id);

}
