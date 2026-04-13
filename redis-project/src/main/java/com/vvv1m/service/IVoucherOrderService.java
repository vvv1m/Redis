package com.vvv1m.service;

import com.vvv1m.dto.Result;
import com.vvv1m.entity.VoucherOrder;
import com.baomidou.mybatisplus.extension.service.IService;


public interface IVoucherOrderService extends IService<VoucherOrder> {

    Result seckillVoucher(Long voucherId);


    void createVoucherOrder(VoucherOrder voucherOrder);

}
