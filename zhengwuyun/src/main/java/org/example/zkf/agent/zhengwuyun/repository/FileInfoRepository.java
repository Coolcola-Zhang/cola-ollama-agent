package org.example.zkf.agent.zhengwuyun.repository;

import org.example.zkf.agent.zhengwuyun.model.FileInfo;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.Pageable;
import org.springframework.data.jpa.repository.JpaRepository;
import org.springframework.stereotype.Repository;

import java.util.List;

/**
 * 文件信息数据访问层
 */
@Repository
public interface FileInfoRepository extends JpaRepository<FileInfo, Long> {

    /**
     * 根据上传者ID查询文件列表
     */
    List<FileInfo> findByUploaderId(Long uploaderId);

    /**
     * 根据上传者ID分页查询文件列表（按上传时间降序）
     */
    Page<FileInfo> findByUploaderIdOrderByUploadTimeDesc(Long uploaderId, Pageable pageable);

    /**
     * 分页查询所有文件（按上传时间降序）
     */
    Page<FileInfo> findAllByOrderByUploadTimeDesc(Pageable pageable);
}
