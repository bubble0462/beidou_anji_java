package com.reiatsushi.beidou.controller;

import com.reiatsushi.beidou.common.Result;
import com.reiatsushi.beidou.entity.SysUser;
import com.reiatsushi.beidou.mapper.SysUserMapper;
import com.reiatsushi.beidou.utils.JwtUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/user")
@CrossOrigin // 允许跨域
public class LoginController {

    @Autowired
    private SysUserMapper sysUserMapper;

    // 登录接口
    // URL: http://localhost:8080/api/user/login
    @PostMapping("/login")
    public Result<Map<String, String>> login(@RequestBody SysUser loginUser) {
        SysUser dbUser = sysUserMapper.selectByUsername(loginUser.getUsername());

        if (dbUser == null || !dbUser.getPassword().equals(loginUser.getPassword())) {
            return Result.error("账号或密码错误");
        }

        // ★★★ 核心修改：生成 Token ★★★
        String token = JwtUtils.generateToken(dbUser.getUsername());

        // 把 Token 返回给前端
        Map<String, String> data = new HashMap<>();
        data.put("token", token);
        data.put("username", dbUser.getUsername());

        return Result.success(data);
    }
}
