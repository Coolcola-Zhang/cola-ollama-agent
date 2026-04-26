package org.example.zkf.agent.zhengwuyun.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.EqualsAndHashCode;
import lombok.NoArgsConstructor;

/**
 * 带数据的 API 响应
 */
@Data
@EqualsAndHashCode(callSuper = true)
@NoArgsConstructor
@AllArgsConstructor
public class ApiDataResponse<T> extends ApiResponse {

    private T data;

    /**
     * 成功响应（带数据）
     */
    public static <T> ApiDataResponse<T> of(String message, T data) {
        ApiDataResponse<T> response = new ApiDataResponse<>();
        response.setStatus("success");
        response.setMessage(message);
        response.setData(data);
        return response;
    }

    /**
     * 失败响应
     */
    public static <T> ApiDataResponse<T> fail(String message) {
        ApiDataResponse<T> response = new ApiDataResponse<>();
        response.setStatus("error");
        response.setMessage(message);
        response.setData(null);
        return response;
    }
}
