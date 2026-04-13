package com.vvv1m.controller;

import org.springframework.web.bind.annotation.RequestMapping;

import org.springframework.web.bind.annotation.RestController;

import com.vvv1m.dto.Result;
import com.vvv1m.service.IFollowService;

import jakarta.annotation.Resource;


import org.springframework.web.bind.annotation.PutMapping;
import org.springframework.web.bind.annotation.PathVariable;
import org.springframework.web.bind.annotation.GetMapping;







@RestController
@RequestMapping("/follow")
public class FollowController {
    @Resource
    IFollowService followService;
    @PutMapping("/{id}/{isFollow}")
    public Result follow(@PathVariable("id") Long id, @PathVariable("isFollow") boolean isFollow) {
        return followService.follow(id, isFollow);
    }
    @GetMapping("/or/not/{followUserid}")
    public Result isFollow(@PathVariable("followUserid") Long followUserid) {
        return followService.isFollow(followUserid);
    }
    @GetMapping("/common/{id}")
    public Result commonFollow(@PathVariable("id") Long id) {
        return followService.commonFollow(id);
    }
    
}

