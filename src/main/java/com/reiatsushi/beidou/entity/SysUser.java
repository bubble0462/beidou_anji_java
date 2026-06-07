package com.reiatsushi.beidou.entity;

import lombok.Data;

@Data
public class SysUser {
    private Long id;
    private String username;
    private String password;
    private String nickname; // 昵称，比如 "张三"
}
