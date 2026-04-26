package org.example.zkf.agent.zhengwuyun.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.zkf.agent.domain.PasswordCryptoUtil;
import org.example.zkf.agent.domain.ThreadPoolUtil;
import org.example.zkf.agent.zhengwuyun.dto.AdminUserDTO;
import org.example.zkf.agent.zhengwuyun.dto.ApiDataResponse;
import org.example.zkf.agent.zhengwuyun.dto.ApiResponse;
import org.example.zkf.agent.zhengwuyun.dto.LoginRequest;
import org.example.zkf.agent.zhengwuyun.dto.UpdateUserDTO;
import org.example.zkf.agent.zhengwuyun.dto.UserBriefVO;
import org.example.zkf.agent.zhengwuyun.dto.UserDetailVO;
import org.example.zkf.agent.zhengwuyun.dto.UserProfileVO;
import org.example.zkf.agent.zhengwuyun.model.AdminUser;
import org.example.zkf.agent.zhengwuyun.service.AdminUserService;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;

import java.util.HashMap;
import java.util.Map;

import java.util.HashMap;
import java.util.Map;

import java.util.HashMap;
import java.util.Map;

/**
 * 政务用户控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/admin/zhengwu/user")
@RequiredArgsConstructor
public class AdminUserController {

    private final AdminUserService adminUserService;
    private final PasswordCryptoUtil passwordCryptoUtil;
    private final ThreadPoolUtil threadPoolUtil;

    /**
     * 用户注册接口
     *
     * @param userDTO 用户注册信息
     * @return 注册结果
     */
    @PostMapping("/register")
    public ResponseEntity<?> register(@RequestBody AdminUserDTO userDTO) {
        Map<String, Object> logMap = new HashMap<>();
        try {
            // 注册用户
            AdminUser registeredUser = adminUserService.register(userDTO);

            // 返回成功响应
            UserBriefVO userBriefVO = new UserBriefVO(
                    registeredUser.getId(),
                    registeredUser.getUsername(),
                    registeredUser.getEmail()
            );
            
            logMap.put("username", userDTO.getUsername());
            logMap.put("userId", registeredUser.getId());
            
            return ResponseEntity.ok(ApiDataResponse.of("用户注册成功", userBriefVO));

        } catch (Exception e) {
            log.error("用户注册失败: username={}", userDTO.getUsername(), e);
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        } finally {
            if (!logMap.isEmpty()) {
                log.info("用户注册完成: {}", logMap);
            }
        }
    }

    /**
     * 用户登录接口
     *
     * @param loginRequest 登录请求信息
     * @return 登录结果
     */
    @PostMapping("/login")
    public ResponseEntity<?> login(@RequestBody LoginRequest loginRequest) {
        Map<String, Object> logMap = new HashMap<>();
        try {
            // 验证登录
            boolean isValid = adminUserService.verifyLogin(loginRequest.getUsername(), loginRequest.getPassword());

            if (isValid) {
                // 获取用户信息用于返回
                AdminUser user = adminUserService.findByUsername(loginRequest.getUsername());
                
                // 使用线程池异步更新最后登录时间
                String userId = user.getId();
                threadPoolUtil.execute(() -> {
                    try {
                        adminUserService.updateLastLoginAt(userId);
                    } catch (Exception e) {
                        log.error("异步更新用户最后登录时间失败: userId={}", userId, e);
                    }
                });

                logMap.put("username", loginRequest.getUsername());
                logMap.put("userId", user.getId());
                logMap.put("result", "success");
                
                return ResponseEntity.ok(ApiDataResponse.of("登录成功", new UserDetailVO(
                        user.getId(),
                        user.getUsername(),
                        user.getEmail(),
                        user.getNickname()
                )));
            } else {
                logMap.put("username", loginRequest.getUsername());
                logMap.put("result", "failed");
                logMap.put("reason", "用户名或密码错误");
                return ResponseEntity.status(401).body(ApiResponse.error("用户名或密码错误"));
            }
        } catch (Exception e) {
            log.error("用户登录失败: username={}", loginRequest.getUsername(), e);
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        } finally {
            if (!logMap.isEmpty()) {
                log.info("用户登录完成: {}", logMap);
            }
        }
    }

    /**
     * 获取用户信息接口
     *
     * @param username 用户名
     * @return 用户信息
     */
    @GetMapping("/{username}")
    public ResponseEntity<?> getUser(@PathVariable String username) {
        Map<String, Object> logMap = new HashMap<>();
        try {
            AdminUser user = adminUserService.findByUsername(username);

            UserProfileVO userProfileVO = new UserProfileVO(
                    user.getId(),
                    user.getUsername(),
                    user.getEmail(),
                    user.getNickname(),
                    user.getPhone(),
                    user.getAvatarUrl(),
                    user.getGender(),
                    user.getBirthDate(),
                    user.getBio()
            );
            
            logMap.put("username", username);
            logMap.put("userId", user.getId());
            
            return ResponseEntity.ok(ApiDataResponse.of("查询成功", userProfileVO));
        } catch (Exception e) {
            log.error("查询用户信息失败: username={}", username, e);
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        } finally {
            if (!logMap.isEmpty()) {
                log.info("查询用户信息完成: {}", logMap);
            }
        }
    }

    /**
     * 更新用户信息接口
     *
     * @param updateDTO 更新信息
     * @return 更新结果
     */
    @PostMapping("/update")
    public ResponseEntity<?> updateUser(@RequestBody UpdateUserDTO updateDTO) {
        Map<String, Object> logMap = new HashMap<>();
        try {
            AdminUser updatedUser = adminUserService.updateUser(updateDTO);

            UserBriefVO userBriefVO = new UserBriefVO(
                    updatedUser.getId(),
                    updatedUser.getUsername(),
                    updatedUser.getEmail()
            );
            
            logMap.put("username", updateDTO.getUsername());
            logMap.put("userId", updatedUser.getId());
            
            return ResponseEntity.ok(ApiDataResponse.of("用户信息更新成功", userBriefVO));
        } catch (Exception e) {
            log.error("用户信息更新失败: username={}", updateDTO.getUsername(), e);
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        } finally {
            if (!logMap.isEmpty()) {
                log.info("用户信息更新完成: {}", logMap);
            }
        }
    }

    /**
     * 注销用户接口（逻辑删除）
     *
     * @param deleteRequest 注销请求
     * @return 注销结果
     */
    @PostMapping("/delete")
    public ResponseEntity<?> deleteUser(@RequestBody DeleteRequest deleteRequest) {
        Map<String, Object> logMap = new HashMap<>();
        try {
            adminUserService.deleteUser(deleteRequest.getUsername());
            
            logMap.put("username", deleteRequest.getUsername());

            return ResponseEntity.ok(ApiResponse.success("用户注销成功"));
        } catch (Exception e) {
            log.error("用户注销失败: username={}", deleteRequest.getUsername(), e);
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        } finally {
            if (!logMap.isEmpty()) {
                log.info("用户注销完成: {}", logMap);
            }
        }
    }

    /**
     * 测试加密功能的接口
     *
     * @param encryptRequest 加密请求
     * @return 加密后的密码
     */
    @PostMapping("/encrypt-test")
    public ResponseEntity<?> encryptTest(@RequestBody EncryptRequest encryptRequest) {
        try {
            String encrypted = passwordCryptoUtil.encrypt(encryptRequest.getPassword());
            return ResponseEntity.ok(ApiDataResponse.of("加密成功", encrypted));
        } catch (Exception e) {
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        }
    }

    /**
     * 加密请求内部类
     */
    private static class EncryptRequest {
        private String password;

        public String getPassword() {
            return password;
        }

        public void setPassword(String password) {
            this.password = password;
        }
    }

    /**
     * 注销请求内部类
     */
    private static class DeleteRequest {
        private String username;

        public String getUsername() {
            return username;
        }

        public void setUsername(String username) {
            this.username = username;
        }
    }
}
