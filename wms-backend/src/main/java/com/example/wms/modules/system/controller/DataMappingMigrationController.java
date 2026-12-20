package com.example.wms.modules.system.controller;

import com.example.wms.common.Result;
import com.example.wms.modules.system.service.DataMappingMigrationService;
import com.example.wms.security.AuthExpressions;
import io.swagger.v3.oas.annotations.Operation;
import io.swagger.v3.oas.annotations.security.SecurityRequirement;
import io.swagger.v3.oas.annotations.tags.Tag;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.security.access.prepost.PreAuthorize;
import org.springframework.web.bind.annotation.PostMapping;
import org.springframework.web.bind.annotation.RequestMapping;
import org.springframework.web.bind.annotation.RestController;

/**
 * 数据迁移控制器
 * 用于执行数据迁移操作
 */
@Tag(name = "数据迁移管理", description = "数据迁移接口")
@RestController
@RequestMapping("/api/system/migration")
@SecurityRequirement(name = "Bearer")
@PreAuthorize(AuthExpressions.ADMIN)
public class DataMappingMigrationController {

    @Autowired
    private DataMappingMigrationService migrationService;

    /**
     * 执行数据迁移
     * 将旧的关联字段配置迁移到 dataMapping 格式
     */
    @Operation(summary = "执行数据迁移", description = "将旧的关联字段配置迁移到 dataMapping 格式")
    @PostMapping("/dataMapping")
    public Result<Integer> migrateDataMapping() {
        int count = migrationService.migrateToDataMapping();
        return Result.success("数据迁移完成，共迁移 " + count + " 个菜单配置", count);
    }

    /**
     * 检查是否需要迁移
     */
    @Operation(summary = "检查是否需要迁移", description = "检查是否存在旧格式的关联字段配置")
    @PostMapping("/needsMigration")
    public Result<Boolean> needsMigration() {
        boolean needs = migrationService.needsMigration();
        return Result.success("检查完成", needs);
    }
}
