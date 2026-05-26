package org.example.zkf.agent.zhengwuyun.dto;

import lombok.AllArgsConstructor;
import lombok.Data;
import lombok.NoArgsConstructor;

import java.time.LocalDateTime;

/**
 * 文件信息展示 DTO
 */
@Data
@NoArgsConstructor
@AllArgsConstructor
public class FileInfoVO {

    private Long id;

    private String fileName;

    private Long fileSize;

    private LocalDateTime uploadTime;
}
