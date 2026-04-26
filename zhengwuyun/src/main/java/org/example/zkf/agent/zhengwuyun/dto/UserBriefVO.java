package org.example.zkf.agent.zhengwuyun.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 用户简要信息（用于列表、注册响应等）
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class UserBriefVO {

    private String userId;

    private String username;

    private String email;
}
