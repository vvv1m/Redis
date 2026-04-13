package com.vvv1m.service;

import com.vvv1m.dto.Result;
import com.vvv1m.entity.ShopType;
import com.baomidou.mybatisplus.extension.service.IService;


public interface IShopTypeService extends IService<ShopType> {

    Result queryByType();

}
