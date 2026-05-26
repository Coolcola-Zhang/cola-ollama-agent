package org.example.zkf.agent.zhengwuyun.service.impl;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.zkf.agent.domain.PasswordCryptoUtil;
import org.example.zkf.agent.domain.ThreadPoolUtil;
import org.example.zkf.agent.domain.enums.UserStatus;
import org.example.zkf.agent.zhengwuyun.dto.AdminUserDTO;
import org.example.zkf.agent.zhengwuyun.dto.UpdateUserDTO;
import org.example.zkf.agent.zhengwuyun.dto.UserBriefVO;
import org.example.zkf.agent.zhengwuyun.dto.UserDetailVO;
import org.example.zkf.agent.zhengwuyun.model.AdminUser;
import org.example.zkf.agent.zhengwuyun.repository.AdminUserRepository;
import org.example.zkf.agent.zhengwuyun.service.AdminUserService;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;
import java.util.UUID;

/**
 * 政务用户服务实现类
 */
@Slf4j
@Service
@RequiredArgsConstructor
public class AdminUserServiceImpl implements AdminUserService {

    private final AdminUserRepository adminUserRepository;
    private final PasswordCryptoUtil passwordCryptoUtil;
    private final ThreadPoolUtil threadPoolUtil;

    /**
     * 注册用户
     *
     * @param userDTO 用户注册信息（密码为密文）
     * @return 注册成功的用户简要信息
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserBriefVO register(AdminUserDTO userDTO) {
        Map<String, Object> logMap = new HashMap<>();
        try {
            // 1. 校验用户名是否已存在
            if (adminUserRepository.existsByUsername(userDTO.getUsername())) {
                throw new RuntimeException("用户名已存在: " + userDTO.getUsername());
            }

            // 2. 校验邮箱是否已存在
            if (adminUserRepository.existsByEmail(userDTO.getEmail())) {
                throw new RuntimeException("邮箱已被注册: " + userDTO.getEmail());
            }

            // 3. 解密前端传来的加密密码
            String decryptedPassword;
            try {
                decryptedPassword = passwordCryptoUtil.decrypt(userDTO.getEncyPassword());
            } catch (Exception e) {
                log.error("密码解密失败: username={}", userDTO.getUsername(), e);
                throw new RuntimeException("密码解密失败，请检查加密方式是否正确");
            }

            // 4. 创建用户实体
            AdminUser adminUser = new AdminUser();
            adminUser.setId(UUID.randomUUID().toString()); // 生成UUID
            adminUser.setUsername(userDTO.getUsername());
            adminUser.setEmail(userDTO.getEmail());
            adminUser.setPasswordHash(decryptedPassword); // 存储解密后的密码
            adminUser.setNickname(userDTO.getNickname());
            adminUser.setPhone(userDTO.getPhone());
            adminUser.setAvatarUrl(userDTO.getAvatarUrl());
            adminUser.setGender(userDTO.getGender() != null ? userDTO.getGender() : "U");
            adminUser.setBirthDate(userDTO.getBirthDate());
            adminUser.setBio(userDTO.getBio());
            adminUser.setStatus("active"); // 默认启用状态

            // 5. 保存到数据库
            AdminUser savedUser = adminUserRepository.save(adminUser);
            
            logMap.put("username", userDTO.getUsername());
            logMap.put("userId", savedUser.getId());
            logMap.put("email", userDTO.getEmail());

            // 6. 转换为 VO 返回（在 Service 层完成转换）
            return new UserBriefVO(
                    savedUser.getId(),
                    savedUser.getUsername(),
                    savedUser.getEmail()
            );
        } finally {
            if (!logMap.isEmpty()) {
                log.info("用户注册完成: {}", logMap);
            }
        }
    }

    /**
     * 用户登录（包含验证、更新最后登录时间等）
     *
     * @param username 用户名
     * @param password 明文密码
     * @return 用户详细信息
     */
    @Override
    public UserDetailVO login(String username, String password) {
        Map<String, Object> logMap = new HashMap<>();
        try {
            // 1. 验证用户名和密码
            boolean isValid = verifyLogin(username, password);
            if (!isValid) {
                throw new RuntimeException("用户名或密码错误");
            }

            // 2. 获取用户信息
            AdminUser user = findByUsername(username);

            // 3. 异步更新最后登录时间
            String userId = user.getId();
            threadPoolUtil.execute(() -> {
                try {
                    updateLastLoginAt(userId);
                } catch (Exception e) {
                    log.error("异步更新用户最后登录时间失败: userId={}", userId, e);
                }
            });

            logMap.put("username", username);
            logMap.put("userId", userId);
            logMap.put("result", "success");

            // 4. 返回用户详细信息
            return new UserDetailVO(
                    user.getId(),
                    user.getUsername(),
                    user.getEmail(),
                    user.getNickname()
            );
        } finally {
            if (!logMap.isEmpty()) {
                log.info("用户登录完成: {}", logMap);
            }
        }
    }

    /**
     * 根据用户名查询用户
     *
     * @param username 用户名
     * @return 用户信息
     */
    @Override
    public AdminUser findByUsername(String username) {
        return adminUserRepository.findByUsername(username)
                .orElseThrow(() -> new RuntimeException("用户不存在: " + username));
    }

    /**
     * 根据邮箱查询用户
     *
     * @param email 邮箱
     * @return 用户信息
     */
    @Override
    public AdminUser findByEmail(String email) {
        return adminUserRepository.findByEmail(email)
                .orElseThrow(() -> new RuntimeException("用户不存在: " + email));
    }

    /**
     * 验证用户登录
     *
     * @param username 用户名
     * @param password 明文密码
     * @return 是否验证通过
     */
    @Override
    public boolean verifyLogin(String username, String password) {
        AdminUser user = findByUsername(username);
        return password.equals(user.getPasswordHash());
    }

    /**
     * 更新最后登录时间
     *
     * @param userId 用户ID
     */
    @Override
    @Transactional
    public void updateLastLoginAt(String userId) {
        AdminUser user = adminUserRepository.findById(userId)
                .orElseThrow(() -> new RuntimeException("用户不存在"));
        user.setLastLoginAt(LocalDateTime.now());
        adminUserRepository.save(user);
    }

    /**
     * 更新用户信息
     *
     * @param updateDTO 更新信息
     * @return 更新后的用户简要信息
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public UserBriefVO updateUser(UpdateUserDTO updateDTO) {
        Map<String, Object> logMap = new HashMap<>();
        try {
            // 1. 查询用户
            AdminUser user = adminUserRepository.findByUsername(updateDTO.getUsername())
                    .orElseThrow(() -> new RuntimeException("用户不存在: " + updateDTO.getUsername()));

            // 2. 更新字段（只更新非 null 的字段）
            if (updateDTO.getNickname() != null) {
                user.setNickname(updateDTO.getNickname());
            }
            if (updateDTO.getPhone() != null) {
                user.setPhone(updateDTO.getPhone());
            }
            if (updateDTO.getAvatarUrl() != null) {
                user.setAvatarUrl(updateDTO.getAvatarUrl());
            }
            if (updateDTO.getGender() != null) {
                user.setGender(updateDTO.getGender());
            }
            if (updateDTO.getBirthDate() != null) {
                user.setBirthDate(updateDTO.getBirthDate());
            }
            if (updateDTO.getBio() != null) {
                user.setBio(updateDTO.getBio());
            }

            // 3. 保存更新
            AdminUser updatedUser = adminUserRepository.save(user);
            
            logMap.put("username", updateDTO.getUsername());
            logMap.put("userId", updatedUser.getId());

            // 4. 转换为 VO 返回（在 Service 层完成转换）
            return new UserBriefVO(
                    updatedUser.getId(),
                    updatedUser.getUsername(),
                    updatedUser.getEmail()
            );
        } finally {
            if (!logMap.isEmpty()) {
                log.info("用户信息更新完成: {}", logMap);
            }
        }
    }

    /**
     * 注销用户（逻辑删除）
     *
     * @param username 用户名
     */
    @Override
    @Transactional(rollbackFor = Exception.class)
    public void deleteUser(String username) {
        Map<String, Object> logMap = new HashMap<>();
        try {
            // 1. 查询用户
            AdminUser user = adminUserRepository.findByUsername(username)
                    .orElseThrow(() -> new RuntimeException("用户不存在: " + username));

            // 2. 逻辑删除：修改状态为 inactive
            user.setStatus(UserStatus.INACTIVE.getStatus());
            adminUserRepository.save(user);
            
            logMap.put("username", username);
            logMap.put("userId", user.getId());
        } finally {
            if (!logMap.isEmpty()) {
                log.info("用户注销完成: {}", logMap);
            }
        }
    }

    /**
     * 加密密码
     *
     * @param password 明文密码
     * @return 加密后的密码
     */
    @Override
    public String encryptPassword(String password) {
        return passwordCryptoUtil.encrypt(password);
    }
}
