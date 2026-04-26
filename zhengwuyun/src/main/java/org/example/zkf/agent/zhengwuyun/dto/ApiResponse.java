package org.example.zkf.agent.zhengwuyun.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 通用 API 响应基类
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class ApiResponse {

    private String status;

    private String message;

    /**
     * 成功响应
     */
    public static ApiResponse success(String message) {
        return new ApiResponse("success", message);
    }

    /**
     * 失败响应
     */
    public static ApiResponse error(String message) {
        return new ApiResponse("error", message);
    }
}
