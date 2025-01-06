package com.zx.user.controller;


import com.zx.domain.entity.user.UserAddress;
import com.zx.domain.vo.common.Result;
import com.zx.domain.vo.common.ResultCodeEnum;
import com.zx.user.service.UserAddressService;
import jakarta.annotation.Resource;
import org.springframework.web.bind.annotation.*;

import java.util.List;

/**
 * 用户地址表(UserAddress)表控制层
 */
@RestController
@RequestMapping("/user/userAddress")
public class UserAddressController {

    @Resource
    private UserAddressService userAddressService;

    @GetMapping("/auth/findUserAddressList")
    public Result<List<UserAddress>> findUserAddressList() {
        List<UserAddress> list = userAddressService.findListByCurrentUserId();
        return Result.build(list, ResultCodeEnum.SUCCESS);
    }

    @PostMapping("/auth/save")
    public Result<String> saveAddress(@RequestBody UserAddress userAddress) {
        String res = userAddressService.saveAddress(userAddress);
        return Result.build(res, ResultCodeEnum.SUCCESS);
    }
}