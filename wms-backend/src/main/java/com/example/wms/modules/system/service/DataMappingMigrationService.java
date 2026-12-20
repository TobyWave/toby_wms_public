package com.example.wms.modules.system.service;

import com.example.wms.entity.SysMenu;
import com.example.wms.modules.system.dto.config.DetailTableConfigDO;
import com.example.wms.modules.system.dto.config.MenuConfigDO;
import com.example.wms.modules.system.mapper.MenuMapper;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;
import lombok.extern.slf4j.Slf4j;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.util.StringUtils;

import java.util.List;

/**
 * 数据迁移服务
 * 用于将旧的关联字段配置（masterKey/foreignKey, linkField）迁移到新的 dataMapping 格式
 */
@Slf4j
@Service
public class DataMappingMigrationService {

    @Autowired
    private MenuMapper menuMapper;

    @Autowired
    private ObjectMapper objectMapper;

    @Autowired
    private LowCodeAccessService lowCodeAccessService;

    /**
     * 迁移所有菜单配置的关联字段到 dataMapping
     * 将 masterKey/foreignKey 和 linkField 配置转换为 dataMapping 数组
     *
     * @return 迁移的菜单数量
     */
    public int migrateToDataMapping() {
        lowCodeAccessService.requireMenuDesigner();
        List<SysMenu> menus = menuMapper.selectList(null);
        int migratedCount = 0;

        for (SysMenu menu : menus) {
            if (menu.getConfigJson() == null) {
                continue;
            }

            try {
                MenuConfigDO config = objectMapper.readValue(
                    menu.getConfigJson(),
                    MenuConfigDO.class
                );

                boolean changed = false;

                if (config.getDetailTables() != null) {
                    for (DetailTableConfigDO detailTable : config.getDetailTables()) {
                        // 迁移主从表配置：masterKey + foreignKey → dataMapping
                        if (StringUtils.hasText(detailTable.getMasterKey())
                                && StringUtils.hasText(detailTable.getForeignKey())) {

                            DetailTableConfigDO.DataMappingDO mapping = new DetailTableConfigDO.DataMappingDO();
                            mapping.setSourceField(detailTable.getMasterKey());
                            mapping.setTargetField(detailTable.getForeignKey());
                            mapping.setDescription("主表关联（自动迁移）");

                            detailTable.setDataMapping(List.of(mapping));
                            detailTable.setMasterKey(null);
                            detailTable.setForeignKey(null);
                            changed = true;

                            log.info("迁移菜单 {} 的从表配置: {} → {}",
                                menu.getId(), detailTable.getMasterKey(), detailTable.getForeignKey());
                        }
                        // 迁移树表关联配置：linkField → dataMapping
                        else if (StringUtils.hasText(detailTable.getLinkField())) {

                            DetailTableConfigDO.DataMappingDO mapping = new DetailTableConfigDO.DataMappingDO();
                            mapping.setSourceField("id");
                            mapping.setTargetField(detailTable.getLinkField());
                            mapping.setDescription("树节点关联（自动迁移）");

                            detailTable.setDataMapping(List.of(mapping));
                            detailTable.setLinkField(null);
                            changed = true;

                            log.info("迁移菜单 {} 的树表关联配置: linkField={}",
                                menu.getId(), detailTable.getLinkField());
                        }
                    }
                }

                if (changed) {
                    menu.setConfigJson(objectMapper.writeValueAsString(config));
                    menuMapper.updateById(menu);
                    migratedCount++;

                    log.info("成功迁移菜单配置: menuId={}, pageName={}",
                        menu.getId(), menu.getPageName());
                }

            } catch (JsonProcessingException e) {
                log.error("迁移菜单配置失败: menuId={}, error={}",
                    menu.getId(), e.getMessage(), e);
            }
        }

        log.info("数据迁移完成: 共迁移 {} 个菜单配置", migratedCount);
        return migratedCount;
    }

    /**
     * 检查菜单配置是否需要迁移
     * @return 是否存在需要迁移的菜单配置
     */
    public boolean needsMigration() {
        List<SysMenu> menus = menuMapper.selectList(null);

        for (SysMenu menu : menus) {
            if (menu.getConfigJson() == null) {
                continue;
            }

            try {
                MenuConfigDO config = objectMapper.readValue(
                    menu.getConfigJson(),
                    MenuConfigDO.class
                );

                if (config.getDetailTables() != null) {
                    for (DetailTableConfigDO detailTable : config.getDetailTables()) {
                        // 检查是否有旧的配置字段
                        if (StringUtils.hasText(detailTable.getMasterKey())
                                || StringUtils.hasText(detailTable.getForeignKey())
                                || StringUtils.hasText(detailTable.getLinkField())) {
                            return true;
                        }
                    }
                }
            } catch (JsonProcessingException e) {
                log.warn("检查菜单配置失败: menuId={}", menu.getId(), e);
            }
        }

        return false;
    }
}
