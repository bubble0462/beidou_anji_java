package com.reiatsushi.beidou.mapper;

import com.reiatsushi.beidou.entity.SysUser;
import org.apache.ibatis.annotations.Mapper;
import org.apache.ibatis.annotations.Param;

@Mapper
public interface SysUserMapper {
    // 根据用户名查询用户信息
    SysUser selectByUsername(@Param("username") String username);
}