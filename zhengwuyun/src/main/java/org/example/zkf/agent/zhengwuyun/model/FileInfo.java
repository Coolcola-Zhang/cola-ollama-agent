package org.example.zkf.agent.zhengwuyun.model;

import jakarta.persistence.*;
import lombok.Data;
import org.hibernate.annotations.CreationTimestamp;

import java.time.LocalDateTime;

/**
 * 文件信息实体类 - 基于 Base64 编码存储
 */
@Data
@Entity
@Table(name = "zhengwu_files")
public class FileInfo {

    @Id
    @GeneratedValue(strategy = GenerationType.IDENTITY)
    @Column(name = "id")
    private Long id;

    @Column(name = "file_name", nullable = false, length = 255)
    private String fileName;

    @Column(name = "file_size", nullable = false)
    private Long fileSize;

    @Column(name = "encoding_type", nullable = false, length = 32)
    private String encodingType = "base64";

    @Lob
    @Column(name = "encoded_data", nullable = false, columnDefinition = "LONGBLOB")
    private byte[] encodedData;

    @Column(name = "uploader_id", nullable = false)
    private Long uploaderId;

    @CreationTimestamp
    @Column(name = "upload_time", updatable = false)
    private LocalDateTime uploadTime;

    @Column(name = "remark", length = 500)
    private String remark;
}
