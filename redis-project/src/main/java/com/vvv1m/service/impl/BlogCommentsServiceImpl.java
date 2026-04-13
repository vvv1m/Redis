package com.vvv1m.service.impl;

import com.vvv1m.entity.BlogComments;
import com.vvv1m.mapper.BlogCommentsMapper;
import com.vvv1m.service.IBlogCommentsService;
import com.baomidou.mybatisplus.extension.service.impl.ServiceImpl;
import org.springframework.stereotype.Service;


@Service
public class BlogCommentsServiceImpl extends ServiceImpl<BlogCommentsMapper, BlogComments> implements IBlogCommentsService {

}
