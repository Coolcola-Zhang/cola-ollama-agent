package org.example.zkf.agent.zhengwuyun.controller;

import com.fasterxml.jackson.databind.ObjectMapper;
import org.example.zkf.agent.domain.PasswordCryptoUtil;
import org.example.zkf.agent.zhengwuyun.dto.AdminUserDTO;
import org.example.zkf.agent.zhengwuyun.dto.UserBriefVO;
import org.example.zkf.agent.zhengwuyun.model.AdminUser;
import org.example.zkf.agent.zhengwuyun.service.AdminUserService;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.web.servlet.WebMvcTest;
import org.springframework.boot.test.mock.mockito.MockBean;
import org.springframework.http.MediaType;
import org.springframework.test.web.servlet.MockMvc;

import java.time.LocalDate;

import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.eq;
import static org.mockito.BDDMockito.given;
import static org.mockito.Mockito.doNothing;
import static org.springframework.test.web.servlet.request.MockMvcRequestBuilders.*;
import static org.springframework.test.web.servlet.result.MockMvcResultMatchers.*;

/**
 * AdminUserController 单元测试
 */
@WebMvcTest(AdminUserController.class)
@DisplayName("用户控制器测试")
class AdminUserControllerTest {

    @Autowired
    private MockMvc mockMvc;

    @Autowired
    private ObjectMapper objectMapper;

    @MockBean
    private AdminUserService adminUserService;

    @MockBean
    private PasswordCryptoUtil passwordCryptoUtil;

    private AdminUserDTO testUserDTO;
    private AdminUser testUser;

    @BeforeEach
    void setUp() {
        // 准备测试 DTO
        testUserDTO = new AdminUserDTO();
        testUserDTO.setUsername("testuser");
        testUserDTO.setEmail("test@example.com");
        testUserDTO.setEncyPassword("encrypted_password");
        testUserDTO.setNickname("测试用户");
        testUserDTO.setPhone("13800138000");
        testUserDTO.setGender("M");
        testUserDTO.setBirthDate(LocalDate.of(1990, 1, 1));
        testUserDTO.setBio("测试简介");

        // 准备测试实体
        testUser = new AdminUser();
        testUser.setId("test-uuid-001");
        testUser.setUsername("testuser");
        testUser.setEmail("test@example.com");
        testUser.setPasswordHash("decrypted_password");
        testUser.setNickname("测试用户");
        testUser.setPhone("13800138000");
        testUser.setGender("M");
        testUser.setBirthDate(LocalDate.of(1990, 1, 1));
        testUser.setBio("测试简介");
        testUser.setStatus("active");
    }

    @Test
    @DisplayName("注册用户 - 成功")
    void testRegister_Success() throws Exception {
        // Given
        UserBriefVO expectedVO = new UserBriefVO(
                testUser.getId(),
                testUser.getUsername(),
                testUser.getEmail()
        );
        given(adminUserService.register(any(AdminUserDTO.class))).willReturn(expectedVO);

        // When & Then
        mockMvc.perform(post("/api/admin/user/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(testUserDTO)))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("success"))
                .andExpect(jsonPath("$.message").value("用户注册成功"))
                .andExpect(jsonPath("$.data.userId").value("test-uuid-001"))
                .andExpect(jsonPath("$.data.username").value("testuser"))
                .andExpect(jsonPath("$.data.email").value("test@example.com"));
    }

    @Test
    @DisplayName("注册用户 - 用户名已存在")
    void testRegister_UsernameExists() throws Exception {
        // Given
        given(adminUserService.register(any(AdminUserDTO.class)))
                .willThrow(new RuntimeException("用户名已存在: testuser"));

        // When & Then
        mockMvc.perform(post("/api/admin/user/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(testUserDTO)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("error"))
                .andExpect(jsonPath("$.message").value("用户名已存在: testuser"));
    }

    @Test
    @DisplayName("用户登录 - 成功")
    void testLogin_Success() throws Exception {
        // Given
        String loginRequest = "{\"username\":\"testuser\",\"password\":\"decrypted_password\"}";
        given(adminUserService.verifyLogin("testuser", "decrypted_password")).willReturn(true);
        given(adminUserService.findByUsername("testuser")).willReturn(testUser);
        doNothing().when(adminUserService).updateLastLoginAt("test-uuid-001");

        // When & Then
        mockMvc.perform(post("/api/admin/user/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginRequest))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("success"))
                .andExpect(jsonPath("$.message").value("登录成功"))
                .andExpect(jsonPath("$.userId").value("test-uuid-001"))
                .andExpect(jsonPath("$.username").value("testuser"))
                .andExpect(jsonPath("$.email").value("test@example.com"))
                .andExpect(jsonPath("$.nickname").value("测试用户"));
    }

    @Test
    @DisplayName("用户登录 - 密码错误")
    void testLogin_WrongPassword() throws Exception {
        // Given
        String loginRequest = "{\"username\":\"testuser\",\"password\":\"wrong_password\"}";
        given(adminUserService.verifyLogin("testuser", "wrong_password")).willReturn(false);

        // When & Then
        mockMvc.perform(post("/api/admin/user/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginRequest))
                .andExpect(status().isUnauthorized())
                .andExpect(jsonPath("$.status").value("error"))
                .andExpect(jsonPath("$.message").value("用户名或密码错误"));
    }

    @Test
    @DisplayName("用户登录 - 用户不存在")
    void testLogin_UserNotFound() throws Exception {
        // Given
        String loginRequest = "{\"username\":\"nonexistent\",\"password\":\"password\"}";
        given(adminUserService.verifyLogin("nonexistent", "password"))
                .willThrow(new RuntimeException("用户不存在: nonexistent"));

        // When & Then
        mockMvc.perform(post("/api/admin/user/login")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(loginRequest))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("error"))
                .andExpect(jsonPath("$.message").value("用户不存在: nonexistent"));
    }

    @Test
    @DisplayName("获取用户信息 - 成功")
    void testGetUser_Success() throws Exception {
        // Given
        given(adminUserService.findByUsername("testuser")).willReturn(testUser);

        // When & Then
        mockMvc.perform(get("/api/admin/user/testuser")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("success"))
                .andExpect(jsonPath("$.message").value("查询成功"))
                .andExpect(jsonPath("$.userId").value("test-uuid-001"))
                .andExpect(jsonPath("$.username").value("testuser"))
                .andExpect(jsonPath("$.email").value("test@example.com"))
                .andExpect(jsonPath("$.nickname").value("测试用户"))
                .andExpect(jsonPath("$.phone").value("13800138000"))
                .andExpect(jsonPath("$.gender").value("M"))
                .andExpect(jsonPath("$.bio").value("测试简介"))
                .andExpect(jsonPath("$.status").value("active"));
    }

    @Test
    @DisplayName("获取用户信息 - 用户不存在")
    void testGetUser_NotFound() throws Exception {
        // Given
        given(adminUserService.findByUsername("nonexistent"))
                .willThrow(new RuntimeException("用户不存在: nonexistent"));

        // When & Then
        mockMvc.perform(get("/api/admin/user/nonexistent")
                        .contentType(MediaType.APPLICATION_JSON))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("error"))
                .andExpect(jsonPath("$.message").value("用户不存在: nonexistent"));
    }

    @Test
    @DisplayName("加密测试 - 成功")
    void testEncryptTest_Success() throws Exception {
        // Given
        String plainText = "\"myPassword123\"";
        given(passwordCryptoUtil.encrypt("myPassword123")).willReturn("encrypted_result");

        // When & Then
        mockMvc.perform(post("/api/admin/user/encrypt-test")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(plainText))
                .andExpect(status().isOk())
                .andExpect(jsonPath("$.status").value("success"))
                .andExpect(jsonPath("$.encryptedPassword").value("encrypted_result"));
    }

    @Test
    @DisplayName("加密测试 - 失败")
    void testEncryptTest_Failed() throws Exception {
        // Given
        String plainText = "\"myPassword123\"";
        given(passwordCryptoUtil.encrypt("myPassword123"))
                .willThrow(new RuntimeException("加密失败"));

        // When & Then
        mockMvc.perform(post("/api/admin/user/encrypt-test")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(plainText))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("error"))
                .andExpect(jsonPath("$.message").value("加密失败"));
    }

    @Test
    @DisplayName("注册用户 - 邮箱已存在")
    void testRegister_EmailExists() throws Exception {
        // Given
        given(adminUserService.register(any(AdminUserDTO.class)))
                .willThrow(new RuntimeException("邮箱已被注册: test@example.com"));

        // When & Then
        mockMvc.perform(post("/api/admin/user/register")
                        .contentType(MediaType.APPLICATION_JSON)
                        .content(objectMapper.writeValueAsString(testUserDTO)))
                .andExpect(status().isBadRequest())
                .andExpect(jsonPath("$.status").value("error"))
                .andExpect(jsonPath("$.message").value("邮箱已被注册: test@example.com"));
    }
}
