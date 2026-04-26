package org.example.zkf.agent.zhengwuyun.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDate;

/**
 * 用户完整信息（用于查询用户详情）
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserProfileVO {

    private String userId;

    private String username;

    private String email;

    private String nickname;

    private String phone;

    private String avatarUrl;

    private String gender;

    private LocalDate birthDate;

    private String bio;
}
