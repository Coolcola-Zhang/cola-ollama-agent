package org.example.zkf.agent.zhengwuyun.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 用户详细信息（用于登录响应、个人中心等）
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserDetailVO {

    private String userId;

    private String username;

    private String email;

    private String nickname;
}
