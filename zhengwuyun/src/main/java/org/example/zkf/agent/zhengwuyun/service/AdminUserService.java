package org.example.zkf.agent.zhengwuyun.service;

import org.example.zkf.agent.zhengwuyun.dto.AdminUserDTO;
import org.example.zkf.agent.zhengwuyun.dto.UpdateUserDTO;
import org.example.zkf.agent.zhengwuyun.dto.UserBriefVO;
import org.example.zkf.agent.zhengwuyun.dto.UserDetailVO;
import org.example.zkf.agent.zhengwuyun.model.AdminUser;

/**
 * 政务用户服务接口
 */
public interface AdminUserService {

    /**
     * 注册用户
     *
     * @param userDTO 用户注册信息（密码为密文）
     * @return 注册成功的用户简要信息
     */
    UserBriefVO register(AdminUserDTO userDTO);

    /**
     * 用户登录（包含验证、更新最后登录时间等）
     *
     * @param username 用户名
     * @param password 明文密码
     * @return 用户详细信息
     */
    UserDetailVO login(String username, String password);

    /**
     * 根据用户名查询用户
     *
     * @param username 用户名
     * @return 用户信息
     */
    AdminUser findByUsername(String username);

    /**
     * 根据邮箱查询用户
     *
     * @param email 邮箱
     * @return 用户信息
     */
    AdminUser findByEmail(String email);

    /**
     * 验证用户登录
     *
     * @param username 用户名
     * @param password 明文密码
     * @return 是否验证通过
     */
    boolean verifyLogin(String username, String password);

    /**
     * 更新最后登录时间
     *
     * @param userId 用户ID
     */
    void updateLastLoginAt(String userId);

    /**
     * 更新用户信息
     *
     * @param updateDTO 更新信息
     * @return 更新后的用户简要信息
     */
    UserBriefVO updateUser(UpdateUserDTO updateDTO);

    /**
     * 注销用户（逻辑删除）
     *
     * @param username 用户名
     */
    void deleteUser(String username);

    /**
     * 加密密码
     *
     * @param password 明文密码
     * @return 加密后的密码
     */
    String encryptPassword(String password);
}
