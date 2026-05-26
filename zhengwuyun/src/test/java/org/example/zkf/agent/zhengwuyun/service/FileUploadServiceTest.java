package org.example.zkf.agent.zhengwuyun.service;

import org.example.zkf.agent.zhengwuyun.dto.FileInfoVO;
import org.junit.jupiter.api.Test;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.boot.test.context.SpringBootTest;
import org.springframework.mock.web.MockMultipartFile;
import org.springframework.web.multipart.MultipartFile;

import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

/**
 * 文件上传服务测试类
 */
@SpringBootTest
class FileUploadServiceTest {

    @Autowired
    private FileUploadService fileUploadService;

    /**
     * 测试上传文本文件
     */
    @Test
    void testUploadTextFile() throws Exception {
        // 准备测试数据
        String content = "这是一个测试文档内容，用于验证 Base64 编码存储功能。";
        byte[] fileContent = content.getBytes("UTF-8");
        
        MockMultipartFile mockFile = new MockMultipartFile(
                "file",
                "test.txt",
                "text/plain",
                fileContent
        );

        // 执行上传
        FileUploadService.FileUploadResult result = fileUploadService.uploadFile(mockFile, 1L);

        // 验证结果
        assertNotNull(result);
        assertNotNull(result.fileId());
        assertEquals("test.txt", result.fileName());
        assertEquals((long) fileContent.length, result.fileSize());
        assertEquals("text/plain", result.contentType());

        System.out.println("✅ 文件上传成功:");
        System.out.println("  - 文件ID: " + result.fileId());
        System.out.println("  - 文件名: " + result.fileName());
        System.out.println("  - 文件大小: " + result.fileSize() + " bytes");
    }

    /**
     * 测试下载文件
     */
    @Test
    void testDownloadFile() throws Exception {
        // 先上传一个文件
        String content = "测试下载功能的文档内容。";
        byte[] fileContent = content.getBytes("UTF-8");
        
        MockMultipartFile mockFile = new MockMultipartFile(
                "file",
                "download_test.txt",
                "text/plain",
                fileContent
        );

        FileUploadService.FileUploadResult uploadResult = fileUploadService.uploadFile(mockFile, 1L);
        Long fileId = uploadResult.fileId();

        // 下载文件
        byte[] downloadedContent = fileUploadService.downloadFile(fileId);

        // 验证下载内容与原始内容一致
        assertNotNull(downloadedContent);
        String downloadedText = new String(downloadedContent, "UTF-8");
        assertEquals(content, downloadedText);

        System.out.println("✅ 文件下载成功:");
        System.out.println("  - 原始内容长度: " + content.length());
        System.out.println("  - 下载内容长度: " + downloadedText.length());
        System.out.println("  - 内容一致性: " + content.equals(downloadedText));
    }

    /**
     * 测试查询文件列表
     */
    @Test
    void testListFiles() throws Exception {
        // 先上传几个测试文件
        for (int i = 1; i <= 3; i++) {
            String content = "测试文件 " + i;
            MockMultipartFile mockFile = new MockMultipartFile(
                    "file",
                    "test_" + i + ".txt",
                    "text/plain",
                    content.getBytes("UTF-8")
            );
            fileUploadService.uploadFile(mockFile, 1L);
        }

        // 查询文件列表
        FileUploadService.FilePageResult pageResult = fileUploadService.listFiles(1L, false, 0, 10);

        // 验证结果
        assertNotNull(pageResult);
        assertNotNull(pageResult.list());
        assertTrue(pageResult.total() >= 3);
        assertTrue(pageResult.list().size() >= 3);

        System.out.println("✅ 文件列表查询成功:");
        System.out.println("  - 总文件数: " + pageResult.total());
        System.out.println("  - 当前页文件数: " + pageResult.list().size());
        System.out.println("  - 当前页码: " + pageResult.page());
        System.out.println("  - 每页大小: " + pageResult.size());

        // 打印文件信息
        for (FileInfoVO fileInfo : pageResult.list()) {
            System.out.println("    - ID: " + fileInfo.getId() + 
                             ", 文件名: " + fileInfo.getFileName() + 
                             ", 大小: " + fileInfo.getFileSize() + " bytes");
        }
    }

    /**
     * 测试删除文件
     */
    @Test
    void testDeleteFile() throws Exception {
        // 先上传一个文件
        String content = "这个文件将被删除。";
        MockMultipartFile mockFile = new MockMultipartFile(
                "file",
                "delete_test.txt",
                "text/plain",
                content.getBytes("UTF-8")
        );

        FileUploadService.FileUploadResult uploadResult = fileUploadService.uploadFile(mockFile, 1L);
        Long fileId = uploadResult.fileId();

        // 删除文件
        fileUploadService.deleteFile(fileId);

        // 验证文件已被删除（尝试下载应该抛出异常）
        assertThrows(RuntimeException.class, () -> {
            fileUploadService.downloadFile(fileId);
        });

        System.out.println("✅ 文件删除成功:");
        System.out.println("  - 文件ID: " + fileId);
    }

    /**
     * 测试上传空文件
     */
    @Test
    void testUploadEmptyFile() {
        MockMultipartFile emptyFile = new MockMultipartFile(
                "file",
                "empty.txt",
                "text/plain",
                new byte[0]
        );

        // 应该抛出异常
        assertThrows(RuntimeException.class, () -> {
            fileUploadService.uploadFile(emptyFile, 1L);
        });

        System.out.println("✅ 空文件上传被正确拒绝");
    }

    /**
     * 测试分页查询
     */
    @Test
    void testPagination() throws Exception {
        // 上传 5 个文件
        for (int i = 1; i <= 5; i++) {
            String content = "分页测试文件 " + i;
            MockMultipartFile mockFile = new MockMultipartFile(
                    "file",
                    "page_test_" + i + ".txt",
                    "text/plain",
                    content.getBytes("UTF-8")
            );
            fileUploadService.uploadFile(mockFile, 2L);
        }

        // 查询第 1 页（每页 2 条）
        FileUploadService.FilePageResult page1 = fileUploadService.listFiles(2L, false, 0, 2);
        assertEquals(2, page1.list().size());
        assertTrue(page1.total() >= 5);
        assertEquals(0, page1.page());
        assertEquals(2, page1.size());

        // 查询第 2 页
        FileUploadService.FilePageResult page2 = fileUploadService.listFiles(2L, false, 1, 2);
        assertEquals(2, page2.list().size());

        // 查询第 3 页
        FileUploadService.FilePageResult page3 = fileUploadService.listFiles(2L, false, 2, 2);
        assertTrue(page3.list().size() >= 1);

        System.out.println("✅ 分页查询成功:");
        System.out.println("  - 总记录数: " + page1.total());
        System.out.println("  - 总页数: " + page1.totalPages());
        System.out.println("  - 第1页: " + page1.list().size() + " 条");
        System.out.println("  - 第2页: " + page2.list().size() + " 条");
        System.out.println("  - 第3页: " + page3.list().size() + " 条");
    }

    /**
     * 测试查询所有用户的文件
     */
    @Test
    void testListAllFiles() throws Exception {
        // 上传不同用户的文件
        MockMultipartFile file1 = new MockMultipartFile(
                "file",
                "user1_file.txt",
                "text/plain",
                "用户1的文件".getBytes("UTF-8")
        );
        fileUploadService.uploadFile(file1, 1L);

        MockMultipartFile file2 = new MockMultipartFile(
                "file",
                "user2_file.txt",
                "text/plain",
                "用户2的文件".getBytes("UTF-8")
        );
        fileUploadService.uploadFile(file2, 2L);

        // 查询所有文件
        FileUploadService.FilePageResult allFiles = fileUploadService.listFiles(null, true, 0, 100);

        assertNotNull(allFiles);
        assertTrue(allFiles.total() >= 2);

        System.out.println("✅ 查询所有用户文件成功:");
        System.out.println("  - 总文件数: " + allFiles.total());
        
        for (FileInfoVO fileInfo : allFiles.list()) {
            System.out.println("    - " + fileInfo.getFileName());
        }
    }
}
