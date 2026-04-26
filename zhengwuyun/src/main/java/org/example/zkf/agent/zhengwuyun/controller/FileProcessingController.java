package org.example.zkf.agent.zhengwuyun.controller;

import lombok.RequiredArgsConstructor;
import lombok.extern.slf4j.Slf4j;
import org.example.zkf.agent.zhengwuyun.dto.ApiDataResponse;
import org.example.zkf.agent.zhengwuyun.dto.ApiResponse;
import org.example.zkf.agent.zhengwuyun.dto.FileInfoVO;
import org.example.zkf.agent.zhengwuyun.model.FileInfo;
import org.example.zkf.agent.zhengwuyun.repository.FileInfoRepository;
import org.example.zkf.agent.zhengwuyun.service.FileUploadService;
import org.springframework.data.domain.Page;
import org.springframework.data.domain.PageRequest;
import org.springframework.data.domain.Pageable;
import org.springframework.data.domain.Sort;
import org.springframework.http.ResponseEntity;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 文件处理控制器
 */
@Slf4j
@RestController
@RequestMapping("/api/file")
@RequiredArgsConstructor
public class FileProcessingController {

    private final FileUploadService fileUploadService;
    private final FileInfoRepository fileInfoRepository;

    /**
     * 上传文件（异步保存数据库）
     *
     * @param file       文件
     * @param uploaderId 上传者ID（可以从 Token 中获取）
     * @return 文件信息
     */
    @PostMapping("/upload")
    public ResponseEntity<?> uploadFile(@RequestParam("file") MultipartFile file,
                                        @RequestParam(value = "uploaderId", required = false) Long uploaderId) {
        Map<String, Object> logMap = new HashMap<>();
        try {
            // 如果未传 uploaderId，使用默认值 0
            if (uploaderId == null) {
                uploaderId = 0L;
            }

            // 上传到OSS后立即返回，数据库保存由线程池异步处理
            FileUploadService.FileUploadResult uploadResult = fileUploadService.uploadFile(file, uploaderId);

            // 构建响应数据
            Map<String, Object> data = new HashMap<>();
            data.put("ossUrl", uploadResult.ossUrl());
            data.put("fileKey", uploadResult.fileKey());
            data.put("originalName", uploadResult.originalName());
            data.put("fileSize", uploadResult.fileSize());
            data.put("fileType", uploadResult.fileType());
            data.put("asyncSave", true); // 标记为异步保存

            logMap.put("filename", uploadResult.originalName());
            logMap.put("fileSize", uploadResult.fileSize());
            logMap.put("uploaderId", uploaderId);

            return ResponseEntity.ok(ApiDataResponse.of("文件上传成功，正在异步保存数据库", data));
        } catch (Exception e) {
            log.error("文件上传失败: filename={}", file.getOriginalFilename(), e);
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        } finally {
            if (!logMap.isEmpty()) {
                log.info("文件上传完成: {}", logMap);
            }
        }
    }

    /**
     * 删除文件
     *
     * @param fileId 文件ID
     * @return 删除结果
     */
    @PostMapping("/delete/{fileId}")
    public ResponseEntity<?> deleteFile(@PathVariable Long fileId) {
        Map<String, Object> logMap = new HashMap<>();
        try {
            fileUploadService.deleteFile(fileId);
            
            logMap.put("fileId", fileId);

            return ResponseEntity.ok(ApiResponse.success("文件删除成功"));
        } catch (Exception e) {
            log.error("文件删除失败: fileId={}", fileId, e);
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        } finally {
            if (!logMap.isEmpty()) {
                log.info("文件删除完成: {}", logMap);
            }
        }
    }

    /**
     * 查询文件列表
     * 默认查询当前用户上传的文件，all=true 时查询所有文件（分页）
     *
     * @param uploaderId 上传者ID
     * @param all        是否查询全部（true: 所有文件, false/null: 仅当前用户）
     * @param page       页码（从0开始）
     * @param size       每页大小
     * @return 文件列表
     */
    @PostMapping("/list")
    public ResponseEntity<?> listFiles(@RequestParam(value = "uploaderId", required = false) Long uploaderId,
                                       @RequestParam(value = "all", defaultValue = "false") Boolean all,
                                       @RequestParam(value = "page", defaultValue = "0") Integer page,
                                       @RequestParam(value = "size", defaultValue = "10") Integer size) {
        Map<String, Object> logMap = new HashMap<>();
        try {
            // 如果未传 uploaderId，默认使用 0
            if (uploaderId == null) {
                uploaderId = 0L;
            }

            // 按创建时间降序排序
            Pageable pageable = PageRequest.of(page, size, Sort.by(Sort.Direction.DESC, "createTime"));

            Page<FileInfo> fileInfoPage;

            if (all) {
                // 查询所有文件（分页）
                fileInfoPage = fileInfoRepository.findAll(pageable);
            } else {
                // 查询当前用户上传的文件（分页）
                fileInfoPage = fileInfoRepository.findByUploaderId(uploaderId, pageable);
            }

            // 转换为 DTO
            List<FileInfoVO> fileList = fileInfoPage.getContent().stream()
                    .map(fileInfo -> new FileInfoVO(
                            fileInfo.getOssUrl(),
                            fileInfo.getOriginalName(),
                            fileInfo.getFileType()
                    ))
                    .collect(Collectors.toList());

            // 构建分页响应
            Map<String, Object> data = new HashMap<>();
            data.put("list", fileList);
            data.put("total", fileInfoPage.getTotalElements());
            data.put("page", fileInfoPage.getNumber());
            data.put("size", fileInfoPage.getSize());
            data.put("totalPages", fileInfoPage.getTotalPages());
            
            logMap.put("uploaderId", uploaderId);
            logMap.put("all", all);
            logMap.put("page", page);
            logMap.put("size", size);
            logMap.put("total", fileInfoPage.getTotalElements());

            return ResponseEntity.ok(ApiDataResponse.of("查询成功", data));
        } catch (Exception e) {
            log.error("查询文件列表失败: uploaderId={}, all={}", uploaderId, all, e);
            return ResponseEntity.badRequest().body(ApiResponse.error(e.getMessage()));
        } finally {
            if (!logMap.isEmpty()) {
                log.info("查询文件列表完成: {}", logMap);
            }
        }
    }
}
