package com.reiatsushi.beidou.controller;

import com.reiatsushi.beidou.entity.SysUser;
import com.reiatsushi.beidou.mapper.SysUserMapper;
import com.reiatsushi.beidou.config.JwtConfig;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import static org.mockito.ArgumentMatchers.anyString;
import static org.mockito.Mockito.when;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.post;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * LoginController 冒烟测试
 */
@WebMvcTest(LoginController.class)
class LoginControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @MockBean
    private SysUserMapper sysUserMapper;

    @MockBean
    private JwtConfig jwtConfig;

    @Test
    void testLoginSuccess() throws Exception {
        SysUser mockUser = new SysUser();
        mockUser.setUsername("admin");
        mockUser.setPassword("123456");
        mockUser.setNickname("管理员");

        when(sysUserMapper.selectByUsername("admin")).thenReturn(mockUser);

        mockMvc.perform(post("/user/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"123456\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(200))
                .andExpect(jsonPath("$.data.token").exists());
    }

    @Test
    void testLoginWithEmptyBody() throws Exception {
        mockMvc.perform(post("/user/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(400));
    }

    @Test
    void testLoginWithWrongPassword() throws Exception {
        SysUser mockUser = new SysUser();
        mockUser.setUsername("admin");
        mockUser.setPassword("correct_password");

        when(sysUserMapper.selectByUsername("admin")).thenReturn(mockUser);

        mockMvc.perform(post("/user/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"admin\",\"password\":\"wrong_password\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(600));
    }

    @Test
    void testLoginWithNonExistentUser() throws Exception {
        when(sysUserMapper.selectByUsername(anyString())).thenReturn(null);

        mockMvc.perform(post("/user/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content("{\"username\":\"nobody\",\"password\":\"123456\"}"))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.code").value(600));
    }
}
