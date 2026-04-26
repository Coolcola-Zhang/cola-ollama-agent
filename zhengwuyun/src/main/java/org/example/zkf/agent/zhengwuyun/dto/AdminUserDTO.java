package org.example.zkf.agent.zhengwuyun.dto;

import lombok.Data;

import java.time.LocalDate;

@Data
public class AdminUserDTO {

    private String username;

    private String email;

    /**
     * 加密后的密码（前端传来）
     */
    private String encyPassword;

    private String nickname;

    private String phone;

    private String avatarUrl;

    /**
     * 性别：M男，F女，U未知
     */
    private String gender;

    private LocalDate birthDate;

    private String bio;


}
