package org.example.zkf.agent.domain.enums;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.Getter;

/**
 * 用户状态枚举
 */
@Getter
@AllArgsConstructor
public enum UserStatus {

    /**
     * 激活
     */
    ACTIVE("active"),


    /**
     * 注销
     */
    INACTIVE("inactive"),

    /**
     * 冻结
     */
    FROZEN("frozen")

    
    ;

    
    private String status;

}
