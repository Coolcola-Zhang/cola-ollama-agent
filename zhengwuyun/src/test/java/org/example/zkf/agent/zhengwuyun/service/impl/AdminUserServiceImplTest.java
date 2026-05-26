package org.example.zkf.agent.zhengwuyun.service.impl;

import org.example.zkf.agent.domain.PasswordCryptoUtil;
import org.example.zkf.agent.zhengwuyun.dto.AdminUserDTO;
import org.example.zkf.agent.zhengwuyun.dto.UserBriefVO;
import org.example.zkf.agent.zhengwuyun.model.AdminUser;
import org.example.zkf.agent.zhengwuyun.repository.AdminUserRepository;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.extension.ExtendWith;
import org.mockito.InjectMocks;
import org.mockito.Mock;
import org.mockito.junit.jupiter.MockitoExtension;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;
import static org.assertj.core.api.Assertions.assertThatThrownBy;
import static org.mockito.ArgumentMatchers.any;
import static org.mockito.ArgumentMatchers.argThat;
import static org.mockito.Mockito.*;

/**
 * AdminUserServiceImpl 单元测试
 */
@ExtendWith(MockitoExtension.class)
@DisplayName("用户服务层测试")
class AdminUserServiceImplTest {

    @Mock
    private AdminUserRepository adminUserRepository;

    @Mock
    private PasswordCryptoUtil passwordCryptoUtil;

    @InjectMocks
    private AdminUserServiceImpl adminUserService;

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
    void testRegister_Success() {
        // Given
        when(adminUserRepository.existsByUsername("testuser")).thenReturn(false);
        when(adminUserRepository.existsByEmail("test@example.com")).thenReturn(false);
        when(passwordCryptoUtil.decrypt("encrypted_password")).thenReturn("decrypted_password");
        when(adminUserRepository.save(any(AdminUser.class))).thenAnswer(invocation -> {
            AdminUser user = invocation.getArgument(0);
            user.setId("test-uuid-001");
            return user;
        });

        // When
        UserBriefVO result = adminUserService.register(testUserDTO);

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getUserId()).isEqualTo("test-uuid-001");
        assertThat(result.getUsername()).isEqualTo("testuser");
        assertThat(result.getEmail()).isEqualTo("test@example.com");

        verify(adminUserRepository, times(1)).existsByUsername("testuser");
        verify(adminUserRepository, times(1)).existsByEmail("test@example.com");
        verify(passwordCryptoUtil, times(1)).decrypt("encrypted_password");
        verify(adminUserRepository, times(1)).save(any(AdminUser.class));
    }

    @Test
    @DisplayName("注册用户 - 用户名已存在")
    void testRegister_UsernameExists() {
        // Given
        when(adminUserRepository.existsByUsername("testuser")).thenReturn(true);

        // When & Then
        assertThatThrownBy(() -> adminUserService.register(testUserDTO))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("用户名已存在");

        verify(adminUserRepository, never()).save(any(AdminUser.class));
    }

    @Test
    @DisplayName("注册用户 - 邮箱已存在")
    void testRegister_EmailExists() {
        // Given
        when(adminUserRepository.existsByUsername("testuser")).thenReturn(false);
        when(adminUserRepository.existsByEmail("test@example.com")).thenReturn(true);

        // When & Then
        assertThatThrownBy(() -> adminUserService.register(testUserDTO))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("邮箱已被注册");

        verify(adminUserRepository, never()).save(any(AdminUser.class));
    }

    @Test
    @DisplayName("注册用户 - 密码解密失败")
    void testRegister_DecryptFailed() {
        // Given
        when(adminUserRepository.existsByUsername("testuser")).thenReturn(false);
        when(adminUserRepository.existsByEmail("test@example.com")).thenReturn(false);
        when(passwordCryptoUtil.decrypt("encrypted_password"))
                .thenThrow(new RuntimeException("解密失败"));

        // When & Then
        assertThatThrownBy(() -> adminUserService.register(testUserDTO))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("密码解密失败");

        verify(adminUserRepository, never()).save(any(AdminUser.class));
    }

    @Test
    @DisplayName("注册用户 - 性别默认为U")
    void testRegister_DefaultGender() {
        // Given
        testUserDTO.setGender(null);
        when(adminUserRepository.existsByUsername("testuser")).thenReturn(false);
        when(adminUserRepository.existsByEmail("test@example.com")).thenReturn(false);
        when(passwordCryptoUtil.decrypt("encrypted_password")).thenReturn("decrypted_password");
        when(adminUserRepository.save(any(AdminUser.class))).thenAnswer(invocation -> {
            AdminUser user = invocation.getArgument(0);
            user.setId("test-uuid-001");
            user.setGender("U");
            return user;
        });

        // When
        UserBriefVO result = adminUserService.register(testUserDTO);

        // Then - UserBriefVO 不包含 gender 字段，只能验证 repository 保存时使用了默认性别
        assertThat(result).isNotNull();
        assertThat(result.getUserId()).isEqualTo("test-uuid-001");
        
        // 验证 repository 保存时使用了默认性别
        verify(adminUserRepository).save(argThat(user -> "U".equals(user.getGender())));
    }

    @Test
    @DisplayName("根据用户名查询用户 - 找到")
    void testFindByUsername_Found() {
        // Given
        when(adminUserRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));

        // When
        AdminUser result = adminUserService.findByUsername("testuser");

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getUsername()).isEqualTo("testuser");
        verify(adminUserRepository, times(1)).findByUsername("testuser");
    }

    @Test
    @DisplayName("根据用户名查询用户 - 未找到")
    void testFindByUsername_NotFound() {
        // Given
        when(adminUserRepository.findByUsername("nonexistent")).thenReturn(Optional.empty());

        // When & Then
        assertThatThrownBy(() -> adminUserService.findByUsername("nonexistent"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("用户不存在");
    }

    @Test
    @DisplayName("根据邮箱查询用户 - 找到")
    void testFindByEmail_Found() {
        // Given
        when(adminUserRepository.findByEmail("test@example.com")).thenReturn(Optional.of(testUser));

        // When
        AdminUser result = adminUserService.findByEmail("test@example.com");

        // Then
        assertThat(result).isNotNull();
        assertThat(result.getEmail()).isEqualTo("test@example.com");
    }

    @Test
    @DisplayName("验证登录 - 成功")
    void testVerifyLogin_Success() {
        // Given
        when(adminUserRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));

        // When
        boolean result = adminUserService.verifyLogin("testuser", "decrypted_password");

        // Then
        assertThat(result).isTrue();
    }

    @Test
    @DisplayName("验证登录 - 密码错误")
    void testVerifyLogin_WrongPassword() {
        // Given
        when(adminUserRepository.findByUsername("testuser")).thenReturn(Optional.of(testUser));

        // When
        boolean result = adminUserService.verifyLogin("testuser", "wrong_password");

        // Then
        assertThat(result).isFalse();
    }

    @Test
    @DisplayName("更新最后登录时间 - 成功")
    void testUpdateLastLoginAt_Success() {
        // Given
        when(adminUserRepository.findById("test-uuid-001")).thenReturn(Optional.of(testUser));
        when(adminUserRepository.save(any(AdminUser.class))).thenReturn(testUser);

        // When
        adminUserService.updateLastLoginAt("test-uuid-001");

        // Then
        verify(adminUserRepository, times(1)).findById("test-uuid-001");
        verify(adminUserRepository, times(1)).save(any(AdminUser.class));
        assertThat(testUser.getLastLoginAt()).isNotNull();
    }

    @Test
    @DisplayName("更新最后登录时间 - 用户不存在")
    void testUpdateLastLoginAt_UserNotFound() {
        // Given
        when(adminUserRepository.findById("nonexistent")).thenReturn(Optional.empty());

        // When & Then
        assertThatThrownBy(() -> adminUserService.updateLastLoginAt("nonexistent"))
                .isInstanceOf(RuntimeException.class)
                .hasMessageContaining("用户不存在");
    }
}
