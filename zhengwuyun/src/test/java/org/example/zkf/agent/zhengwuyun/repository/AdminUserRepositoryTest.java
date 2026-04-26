package org.example.zkf.agent.zhengwuyun.repository;

import org.example.zkf.agent.zhengwuyun.model.AdminUser;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.autoconfigure.orm.jpa.DataJpaTest;

import java.time.LocalDate;
import java.util.Optional;

import static org.assertj.core.api.Assertions.assertThat;

/**
 * AdminUserRepository 单元测试
 */
@DataJpaTest
@DisplayName("用户数据访问层测试")
class AdminUserRepositoryTest {

    @Autowired
    private AdminUserRepository adminUserRepository;

    private AdminUser testUser;

    @BeforeEach
    void setUp() {
        // 准备测试数据
        testUser = new AdminUser();
        testUser.setId("test-uuid-001");
        testUser.setUsername("testuser");
        testUser.setEmail("test@example.com");
        testUser.setPasswordHash("encrypted_password_123");
        testUser.setNickname("测试用户");
        testUser.setPhone("13800138000");
        testUser.setGender("M");
        testUser.setBirthDate(LocalDate.of(1990, 1, 1));
        testUser.setBio("这是一个测试用户");
        testUser.setStatus("active");
    }

    @Test
    @DisplayName("保存用户 - 成功")
    void testSaveUser_Success() {
        // When
        AdminUser savedUser = adminUserRepository.save(testUser);

        // Then
        assertThat(savedUser).isNotNull();
        assertThat(savedUser.getId()).isEqualTo("test-uuid-001");
        assertThat(savedUser.getUsername()).isEqualTo("testuser");
        assertThat(savedUser.getEmail()).isEqualTo("test@example.com");
        assertThat(savedUser.getCreatedAt()).isNotNull();
        assertThat(savedUser.getUpdatedAt()).isNotNull();
    }

    @Test
    @DisplayName("根据用户名查询用户 - 找到")
    void testFindByUsername_Found() {
        // Given
        adminUserRepository.save(testUser);

        // When
        Optional<AdminUser> found = adminUserRepository.findByUsername("testuser");

        // Then
        assertThat(found).isPresent();
        assertThat(found.get().getUsername()).isEqualTo("testuser");
        assertThat(found.get().getEmail()).isEqualTo("test@example.com");
    }

    @Test
    @DisplayName("根据用户名查询用户 - 未找到")
    void testFindByUsername_NotFound() {
        // When
        Optional<AdminUser> found = adminUserRepository.findByUsername("nonexistent");

        // Then
        assertThat(found).isEmpty();
    }

    @Test
    @DisplayName("根据邮箱查询用户 - 找到")
    void testFindByEmail_Found() {
        // Given
        adminUserRepository.save(testUser);

        // When
        Optional<AdminUser> found = adminUserRepository.findByEmail("test@example.com");

        // Then
        assertThat(found).isPresent();
        assertThat(found.get().getEmail()).isEqualTo("test@example.com");
    }

    @Test
    @DisplayName("判断用户名是否存在 - 存在")
    void testExistsByUsername_Exists() {
        // Given
        adminUserRepository.save(testUser);

        // When
        boolean exists = adminUserRepository.existsByUsername("testuser");

        // Then
        assertThat(exists).isTrue();
    }

    @Test
    @DisplayName("判断用户名是否存在 - 不存在")
    void testExistsByUsername_NotExists() {
        // When
        boolean exists = adminUserRepository.existsByUsername("nonexistent");

        // Then
        assertThat(exists).isFalse();
    }

    @Test
    @DisplayName("判断邮箱是否存在 - 存在")
    void testExistsByEmail_Exists() {
        // Given
        adminUserRepository.save(testUser);

        // When
        boolean exists = adminUserRepository.existsByEmail("test@example.com");

        // Then
        assertThat(exists).isTrue();
    }

    @Test
    @DisplayName("判断邮箱是否存在 - 不存在")
    void testExistsByEmail_NotExists() {
        // When
        boolean exists = adminUserRepository.existsByEmail("nonexistent@example.com");

        // Then
        assertThat(exists).isFalse();
    }

    @Test
    @DisplayName("根据ID查询用户 - 找到")
    void testFindById_Found() {
        // Given
        adminUserRepository.save(testUser);

        // When
        Optional<AdminUser> found = adminUserRepository.findById("test-uuid-001");

        // Then
        assertThat(found).isPresent();
        assertThat(found.get().getId()).isEqualTo("test-uuid-001");
    }

    @Test
    @DisplayName("更新用户信息")
    void testUpdateUser() {
        // Given
        AdminUser savedUser = adminUserRepository.save(testUser);

        // When
        savedUser.setNickname("更新后的昵称");
        savedUser.setPhone("13900139000");
        AdminUser updatedUser = adminUserRepository.save(savedUser);

        // Then
        assertThat(updatedUser.getNickname()).isEqualTo("更新后的昵称");
        assertThat(updatedUser.getPhone()).isEqualTo("13900139000");
        assertThat(updatedUser.getUpdatedAt()).isAfterOrEqualTo(updatedUser.getCreatedAt());
    }

    @Test
    @DisplayName("删除用户")
    void testDeleteUser() {
        // Given
        adminUserRepository.save(testUser);
        assertThat(adminUserRepository.existsByUsername("testuser")).isTrue();

        // When
        adminUserRepository.delete(testUser);

        // Then
        assertThat(adminUserRepository.existsByUsername("testuser")).isFalse();
    }
}
