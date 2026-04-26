package org.example.zkf.agent.zhengwuyun.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 文件信息展示 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class FileInfoVO {

    private String ossUrl;

    private String fileName;

    private String fileType;
}
