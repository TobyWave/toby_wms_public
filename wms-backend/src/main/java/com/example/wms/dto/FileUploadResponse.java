package com.example.wms.dto;

import io.swagger.v3.oas.annotations.media.Schema;
import lombok.Data;

/**
 * 文件上传响应
 */
@Data
@Schema(description = "文件上传响应")
public class FileUploadResponse {

    @Schema(description = "文件访问URL")
    private String url;

    @Schema(description = "文件名")
    private String filename;

    @Schema(description = "文件大小（字节）")
    private Long size;

    public FileUploadResponse() {
    }

    public FileUploadResponse(String url, String filename, Long size) {
        this.url = url;
        this.filename = filename;
        this.size = size;
    }
}
