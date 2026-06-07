package com.reiatsushi.beidou.controller;

import com.reiatsushi.beidou.common.ErrorCode;
import com.reiatsushi.beidou.common.Result;
import com.reiatsushi.beidou.entity.SysUser;
import com.reiatsushi.beidou.mapper.SysUserMapper;
import com.reiatsushi.beidou.utils.JwtUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.crypto.bcrypt.BCryptPasswordEncoder;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

@RestController
@RequestMapping("/user")
public class LoginController {

    @Autowired
    private SysUserMapper sysUserMapper;

    @Autowired
    private BCryptPasswordEncoder passwordEncoder;

    /**
     * 登录接口
     * URL: POST /api/user/login
     */
    @PostMapping("/login")
    public Result<Map<String, String>> login(@RequestBody SysUser loginUser) {
        if (loginUser.getUsername() == null || loginUser.getUsername().isBlank()
                || loginUser.getPassword() == null || loginUser.getPassword().isBlank()) {
            return Result.error(ErrorCode.BAD_REQUEST, "用户名和密码不能为空");
        }

        SysUser dbUser = sysUserMapper.selectByUsername(loginUser.getUsername());

        if (dbUser == null) {
            return Result.error(ErrorCode.LOGIN_FAILED);
        }

        // BCrypt 密码校验（兼容旧明文密码：如果数据库是明文，直接对比；否则用 BCrypt）
        boolean passwordMatch;
        if (dbUser.getPassword().startsWith("$2a$") || dbUser.getPassword().startsWith("$2b$") || dbUser.getPassword().startsWith("$2y$")) {
            passwordMatch = passwordEncoder.matches(loginUser.getPassword(), dbUser.getPassword());
        } else {
            // 旧明文密码兼容（首次登录后应强制修改密码并更新为哈希）
            passwordMatch = dbUser.getPassword().equals(loginUser.getPassword());
        }

        if (!passwordMatch) {
            return Result.error(ErrorCode.LOGIN_FAILED);
        }

        String token = JwtUtils.generateToken(dbUser.getUsername());

        Map<String, String> data = new HashMap<>();
        data.put("token", token);
        data.put("username", dbUser.getUsername());
        data.put("nickname", dbUser.getNickname());

        return Result.success(data);
    }

    /**
     * 密码哈希工具接口（管理员使用）
     * URL: POST /api/user/hash
     * 用于将旧明文密码转换为 BCrypt 哈希
     */
    @PostMapping("/hash")
    public Result<String> hashPassword(@RequestParam String password) {
        return Result.success(passwordEncoder.encode(password));
    }
}
