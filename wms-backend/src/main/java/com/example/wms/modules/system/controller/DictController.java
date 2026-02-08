package com.example.wms.modules.system.controller;

import com.baomidou.mybatisplus.core.metadata.IPage;
import com.example.wms.annotation.Log;
import com.example.wms.annotation.Log.BusinessType;
import com.example.wms.common.Result;
import com.example.wms.modules.system.dto.*;
import com.example.wms.modules.system.dto.DictIdRequest;
import com.example.wms.modules.system.service.DictService;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.Parameter;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import jakarta.validation.Valid;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.web.bind.annotation.*;

import java.net.URLDecoder;
import java.nio.charset.StandardCharsets;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 数据字典Controller
 */
@Tag(name = "数据字典管理", description = "数据字典管理接口")
@RestController
@RequestMapping("/api/sys/dict")
@SecurityRequirement(name = "Bearer")
public class DictController {

    @Autowired
    private DictService dictService;

    // ==================== 字典类型管理 ====================

    @Operation(summary = "分页查询字典类型")
    @GetMapping("/type/page")
    public Result<IPage<DictTypeResponse>> getDictTypePage(
            @Parameter(description = "页码") @RequestParam(defaultValue = "1") Integer pageNum,
            @Parameter(description = "页大小") @RequestParam(defaultValue = "20") Integer pageSize,
            @Parameter(description = "字典类型编码") @RequestParam(required = false) String dictCode,
            @Parameter(description = "字典类型名称") @RequestParam(required = false) String dictName) {
        IPage<DictTypeResponse> page = dictService.getDictTypePage(pageNum, pageSize, dictCode, dictName);
        return Result.success(page);
    }

    @Operation(summary = "获取所有字典类型")
    @GetMapping("/type/all")
    public Result<List<DictTypeResponse>> getAllDictTypes() {
        List<DictTypeResponse> list = dictService.getAllDictTypes();
        return Result.success(list);
    }

    @Operation(summary = "根据ID获取字典类型")
    @PostMapping("/type/get-by-id")
    public Result<DictTypeResponse> getDictTypeById(@Valid @RequestBody DictIdRequest request) {
        DictTypeResponse response = dictService.getDictTypeById(request.getDictId());
        return Result.success(response);
    }

    @Operation(summary = "根据编码获取字典类型")
    @GetMapping("/type/code/{dictCode}")
    public Result<DictTypeResponse> getDictTypeByCode(
            @Parameter(description = "字典类型编码") @PathVariable String dictCode) {
        DictTypeResponse response = dictService.getDictTypeByCode(dictCode);
        return Result.success(response);
    }

    @Operation(summary = "创建字典类型")
    @PostMapping("/type")
    @Log(module = "数据字典管理", businessType = BusinessType.INSERT, description = "创建字典类型")
    public Result<DictTypeResponse> createDictType(@Valid @RequestBody DictTypeCreateRequest request) {
        DictTypeResponse response = dictService.createDictType(request);
        return Result.success(response);
    }

    @Operation(summary = "更新字典类型")
    @PutMapping("/type")
    @Log(module = "数据字典管理", businessType = BusinessType.UPDATE, description = "更新字典类型")
    public Result<DictTypeResponse> updateDictType(@Valid @RequestBody DictTypeUpdateRequest request) {
        DictTypeResponse response = dictService.updateDictType(request);
        return Result.success(response);
    }

    @Operation(summary = "删除字典类型")
    @PostMapping("/type/delete")
    @Log(module = "数据字典管理", businessType = BusinessType.DELETE, description = "删除字典类型")
    public Result<Void> deleteDictType(@Valid @RequestBody DictIdRequest request) {
        dictService.deleteDictType(request.getDictId());
        return Result.success();
    }

    // ==================== 字典项管理 ====================

    @Operation(summary = "根据字典类型ID获取字典项列表")
    @PostMapping("/item/type")
    public Result<List<DictItemResponse>> getDictItemsByTypeId(@Valid @RequestBody DictIdRequest request) {
        List<DictItemResponse> list = dictService.getDictItemsByTypeId(request.getDictId());
        return Result.success(list);
    }

    @Operation(summary = "根据字典类型编码获取字典项列表")
    @GetMapping("/item/code/{dictCode}")
    public Result<List<DictItemResponse>> getDictItemsByTypeCode(
            @Parameter(description = "字典类型编码") @PathVariable String dictCode) {
        try {
            // URL解码，处理特殊字符（如冒号）
            String decodedDictCode = URLDecoder.decode(dictCode, StandardCharsets.UTF_8);

            // 打印调试信息
            System.out.println("=== 字典查询 ===");
            System.out.println("原始编码: " + dictCode);
            System.out.println("解码后编码: " + decodedDictCode);

            List<DictItemResponse> list;

            // 检查是否是 DIC:ID 格式（冒号后跟ID）
            if (decodedDictCode.startsWith("DIC:") && decodedDictCode.length() > 4) {
                // 提取ID部分
                String idStr = decodedDictCode.substring(4); // 去掉 "DIC:" 前缀
                System.out.println("识别为DIC:ID格式，提取ID: " + idStr);

                try {
                    Long dictTypeId = Long.parseLong(idStr);
                    // 使用ID查询
                    list = dictService.getDictItemsByTypeId(dictTypeId);
                } catch (NumberFormatException e) {
                    return Result.error("字典类型ID格式错误: " + idStr);
                }
            } else {
                // 使用编码查询
                list = dictService.getDictItemsByTypeCode(decodedDictCode);
            }

            return Result.success(list);
        } catch (Exception e) {
            e.printStackTrace();
            return Result.error("字典查询失败: " + e.getMessage());
        }
    }

    @Operation(summary = "获取字典项的键值对映射")
    @GetMapping("/item/map/{dictCode}")
    public Result<Map<String, String>> getDictItemMap(
            @Parameter(description = "字典类型编码") @PathVariable String dictCode) {
        try {
            // URL解码，处理特殊字符（如冒号）
            String decodedDictCode = URLDecoder.decode(dictCode, StandardCharsets.UTF_8);

            Map<String, String> map;

            // 检查是否是 DIC:ID 格式（冒号后跟ID）
            if (decodedDictCode.startsWith("DIC:") && decodedDictCode.length() > 4) {
                // 提取ID部分
                String idStr = decodedDictCode.substring(4);
                Long dictTypeId = Long.parseLong(idStr);
                // 使用ID查询
                List<DictItemResponse> items = dictService.getDictItemsByTypeId(dictTypeId);
                // 转换为Map
                map = items.stream().collect(Collectors.toMap(
                    DictItemResponse::getItemValue,
                    DictItemResponse::getItemName,
                    (v1, v2) -> v1
                ));
            } else {
                // 使用编码查询
                map = dictService.getDictItemMap(decodedDictCode);
            }

            return Result.success(map);
        } catch (Exception e) {
            return Result.error("字典查询失败: " + e.getMessage());
        }
    }

    @Operation(summary = "创建字典项")
    @PostMapping("/item")
    @Log(module = "数据字典管理", businessType = BusinessType.INSERT, description = "创建字典项")
    public Result<DictItemResponse> createDictItem(@Valid @RequestBody DictItemCreateRequest request) {
        DictItemResponse response = dictService.createDictItem(request);
        return Result.success(response);
    }

    @Operation(summary = "更新字典项")
    @PutMapping("/item")
    @Log(module = "数据字典管理", businessType = BusinessType.UPDATE, description = "更新字典项")
    public Result<DictItemResponse> updateDictItem(@Valid @RequestBody DictItemUpdateRequest request) {
        DictItemResponse response = dictService.updateDictItem(request);
        return Result.success(response);
    }

    @Operation(summary = "删除字典项")
    @PostMapping("/item/delete")
    @Log(module = "数据字典管理", businessType = BusinessType.DELETE, description = "删除字典项")
    public Result<Void> deleteDictItem(@Valid @RequestBody DictIdRequest request) {
        dictService.deleteDictItem(request.getDictId());
        return Result.success();
    }
}
