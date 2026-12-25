package com.example.wms.modules.system.controller;

import com.example.wms.annotation.Log;
import com.example.wms.annotation.Log.BusinessType;
import com.example.wms.common.Result;
import com.example.wms.modules.system.dto.DataImportResponse;
import com.example.wms.modules.system.service.MenuDataImportService;
import com.fasterxml.jackson.core.type.TypeReference;
import com.fasterxml.jackson.databind.ObjectMapper;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.servlet.http.HttpServletRequest;
import lombok.RequiredArgsConstructor;
import org.springframework.http.ContentDisposition;
import org.springframework.http.HttpHeaders;
import org.springframework.http.MediaType;
import org.springframework.http.ResponseEntity;
import org.springframework.security.core.Authentication;
import org.springframework.security.core.context.SecurityContextHolder;
import org.springframework.util.StringUtils;
import org.springframework.web.bind.annotation.*;
import org.springframework.web.multipart.MultipartFile;

import java.nio.charset.StandardCharsets;
import java.util.Map;

/**
 * 低代码动态页面通用 Excel 批量导入接口。
 */
@Tag(name = "通用数据导入", description = "低代码页面 Excel 模板下载、预校验与批量导入接口")
@RestController
@RequestMapping("/api/sys/menu/data-import")
@SecurityRequirement(name = "Bearer")
@RequiredArgsConstructor
public class MenuDataImportController {

    private final MenuDataImportService importService;
    private final ObjectMapper objectMapper;

    @Operation(summary = "下载通用导入模板")
    @PostMapping("/template")
    @Log(module = "业务菜单", businessType = BusinessType.EXPORT, description = "下载通用导入模板", isSaveResponseData = false)
    public ResponseEntity<byte[]> downloadTemplate(@RequestBody Map<String, Object> body) {
        Long menuId = parseLong(body.get("menuId"));
        String buttonCode = asText(body.get("buttonCode"));
        String parentButtonCode = asText(body.get("parentButtonCode"));
        Integer detailTableIndex = parseInteger(body.get("detailTableIndex"));
        Map<String, Object> parentData = parseMap(body.get("parentData"));

        MenuDataImportService.TemplateDownload template = importService.buildTemplate(
                menuId, buttonCode, parentButtonCode, detailTableIndex, parentData);

        HttpHeaders headers = new HttpHeaders();
        headers.setContentType(MediaType.parseMediaType(
                "application/vnd.openxmlformats-officedocument.spreadsheetml.sheet"));
        headers.setContentDisposition(ContentDisposition.attachment()
                .filename(template.fileName(), StandardCharsets.UTF_8)
                .build());
        return ResponseEntity.ok().headers(headers).body(template.content());
    }

    @Operation(summary = "预校验上传的 Excel 数据")
    @PostMapping(value = "/preview", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Log(module = "业务菜单", businessType = BusinessType.IMPORT, description = "预校验导入数据", isSaveResponseData = false)
    public Result<DataImportResponse> preview(
            @RequestParam("menuId") Long menuId,
            @RequestParam("buttonCode") String buttonCode,
            @RequestParam(value = "parentButtonCode", required = false) String parentButtonCode,
            @RequestParam(value = "detailTableIndex", required = false) Integer detailTableIndex,
            @RequestParam(value = "parentData", required = false) String parentDataJson,
            @RequestPart("file") MultipartFile file) {
        DataImportResponse response = importService.preview(
                menuId, buttonCode, normalizeOptional(parentButtonCode), detailTableIndex,
                parseJsonMap(parentDataJson), file);
        return Result.success(response);
    }

    @Operation(summary = "执行通用 Excel 批量导入")
    @PostMapping(value = "/execute", consumes = MediaType.MULTIPART_FORM_DATA_VALUE)
    @Log(module = "业务菜单", businessType = BusinessType.IMPORT, description = "执行通用Excel批量导入")
    public Result<DataImportResponse> execute(
            @RequestParam("menuId") Long menuId,
            @RequestParam("buttonCode") String buttonCode,
            @RequestParam(value = "parentButtonCode", required = false) String parentButtonCode,
            @RequestParam(value = "detailTableIndex", required = false) Integer detailTableIndex,
            @RequestParam(value = "parentData", required = false) String parentDataJson,
            @RequestParam(value = "skipInvalid", defaultValue = "false") boolean skipInvalid,
            @RequestPart("file") MultipartFile file,
            HttpServletRequest servletRequest) {
        Authentication auth = SecurityContextHolder.getContext().getAuthentication();
        String username = auth != null ? auth.getName() : "anonymous";
        String ip = servletRequest != null ? servletRequest.getRemoteAddr() : null;
        DataImportResponse response = importService.execute(
                menuId, buttonCode, normalizeOptional(parentButtonCode), detailTableIndex,
                parseJsonMap(parentDataJson), skipInvalid, file, username, ip);
        return Result.success(response);
    }

    private Map<String, Object> parseJsonMap(String json) {
        if (!StringUtils.hasText(json)) return null;
        try {
            return objectMapper.readValue(json, new TypeReference<Map<String, Object>>() {});
        } catch (Exception ignored) {
            return null;
        }
    }

    @SuppressWarnings("unchecked")
    private Map<String, Object> parseMap(Object raw) {
        if (raw instanceof Map<?, ?> map) {
            return (Map<String, Object>) map;
        }
        return null;
    }

    private static Long parseLong(Object raw) {
        if (raw == null) return null;
        String text = String.valueOf(raw).trim();
        return text.isEmpty() ? null : Long.parseLong(text);
    }

    private static Integer parseInteger(Object raw) {
        if (raw == null) return null;
        String text = String.valueOf(raw).trim();
        return text.isEmpty() ? null : Integer.parseInt(text);
    }

    private static String asText(Object raw) {
        if (raw == null) return null;
        String text = String.valueOf(raw).trim();
        return text.isEmpty() ? null : text;
    }

    private static String normalizeOptional(String raw) {
        return StringUtils.hasText(raw) ? raw.trim() : null;
    }
}
