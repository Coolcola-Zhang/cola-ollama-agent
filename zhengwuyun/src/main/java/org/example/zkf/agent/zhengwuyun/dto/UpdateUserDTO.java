package org.example.zkf.agent.zhengwuyun.dto;

import lombok.Data;

import java.time.LocalDate;

/**
 * 用户更新 DTO
 */
@Data
public class UpdateUserDTO {

    private String username;

    private String nickname;

    private String phone;

    private String avatarUrl;

    private String gender;

    private LocalDate birthDate;

    private String bio;
}
