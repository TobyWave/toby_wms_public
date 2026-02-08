package com.example.wms.modules.system.service;

import com.baomidou.mybatisplus.core.conditions.query.LambdaQueryWrapper;
import com.baomidou.mybatisplus.core.metadata.IPage;
import com.baomidou.mybatisplus.extension.plugins.pagination.Page;
import com.example.wms.entity.SysDictItem;
import com.example.wms.entity.SysDictType;
import com.example.wms.exception.BusinessException;
import com.example.wms.modules.system.dto.*;
import com.example.wms.modules.system.mapper.DictItemMapper;
import com.example.wms.modules.system.mapper.DictTypeMapper;
import org.springframework.beans.BeanUtils;
import org.springframework.beans.factory.annotation.Autowired;
import org.springframework.stereotype.Service;
import org.springframework.transaction.annotation.Transactional;
import org.springframework.util.StringUtils;

import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 数据字典Service
 */
@Service
public class DictService {

    @Autowired
    private DictTypeMapper dictTypeMapper;

    @Autowired
    private DictItemMapper dictItemMapper;

    // ==================== 字典类型管理 ====================

    /**
     * 分页查询字典类型
     */
    public IPage<DictTypeResponse> getDictTypePage(Integer pageNum, Integer pageSize, String dictCode, String dictName) {
        Page<SysDictType> page = new Page<>(pageNum, pageSize);
        LambdaQueryWrapper<SysDictType> queryWrapper = new LambdaQueryWrapper<>();

        if (StringUtils.hasText(dictCode)) {
            queryWrapper.like(SysDictType::getDictCode, dictCode);
        }
        if (StringUtils.hasText(dictName)) {
            queryWrapper.like(SysDictType::getDictName, dictName);
        }

        queryWrapper.orderByAsc(SysDictType::getSortNumber)
                .orderByDesc(SysDictType::getCreateTime);

        IPage<SysDictType> typePage = dictTypeMapper.selectPage(page, queryWrapper);

        // 转换为响应DTO并加载字典项
        Page<DictTypeResponse> responsePage = new Page<>(typePage.getCurrent(), typePage.getSize(), typePage.getTotal());
        List<DictTypeResponse> records = typePage.getRecords().stream()
                .map(this::convertToDictTypeResponse)
                .collect(Collectors.toList());
        responsePage.setRecords(records);

        return responsePage;
    }

    /**
     * 获取所有字典类型
     */
    public List<DictTypeResponse> getAllDictTypes() {
        LambdaQueryWrapper<SysDictType> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysDictType::getStatus, 1)
                .orderByAsc(SysDictType::getSortNumber);

        return dictTypeMapper.selectList(queryWrapper).stream()
                .map(this::convertToDictTypeResponse)
                .collect(Collectors.toList());
    }

    /**
     * 根据ID获取字典类型
     */
    public DictTypeResponse getDictTypeById(Long id) {
        SysDictType dictType = dictTypeMapper.selectById(id);
        if (dictType == null) {
            throw new BusinessException("字典类型不存在");
        }
        return convertToDictTypeResponse(dictType);
    }

    /**
     * 根据编码获取字典类型
     */
    public DictTypeResponse getDictTypeByCode(String dictCode) {
        LambdaQueryWrapper<SysDictType> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysDictType::getDictCode, dictCode);

        // 打印调试信息
        System.out.println("=== 查询字典类型 ===");
        System.out.println("查询条件 dictCode: " + dictCode);

        SysDictType dictType = dictTypeMapper.selectOne(queryWrapper);

        if (dictType == null) {
            System.out.println("查询结果: null，未找到匹配的字典类型");

            // 查询所有字典类型，看看数据库中有什么
            LambdaQueryWrapper<SysDictType> allWrapper = new LambdaQueryWrapper<>();
            List<SysDictType> allTypes = dictTypeMapper.selectList(allWrapper);
            System.out.println("=== 数据库中所有字典类型 ===");
            for (SysDictType type : allTypes) {
                System.out.println("ID: " + type.getId() + ", Code: " + type.getDictCode() + ", Name: " + type.getDictName());
            }

            throw new BusinessException("字典类型不存在");
        }

        System.out.println("查询结果: ID=" + dictType.getId() + ", Code=" + dictType.getDictCode());
        return convertToDictTypeResponse(dictType);
    }

    /**
     * 创建字典类型
     */
    @Transactional
    public DictTypeResponse createDictType(DictTypeCreateRequest request) {
        // 检查编码是否已存在
        LambdaQueryWrapper<SysDictType> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysDictType::getDictCode, request.getDictCode())
                .eq(SysDictType::getDeleted, 0);
        if (dictTypeMapper.selectCount(queryWrapper) > 0) {
            throw new BusinessException("字典类型编码已存在");
        }

        SysDictType dictType = new SysDictType();
        BeanUtils.copyProperties(request, dictType);
        dictType.setStatus(request.getStatus() != null ? request.getStatus() : 1);
        dictType.setSortNumber(request.getSortNumber() != null ? request.getSortNumber() : 0);
        dictType.setDeleted(0);

        dictTypeMapper.insert(dictType);
        return convertToDictTypeResponse(dictType);
    }

    /**
     * 更新字典类型
     */
    @Transactional
    public DictTypeResponse updateDictType(DictTypeUpdateRequest request) {
        SysDictType dictType = dictTypeMapper.selectById(request.getId());
        if (dictType == null) {
            throw new BusinessException("字典类型不存在");
        }

        // 检查编码是否被其他记录使用
        if (StringUtils.hasText(request.getDictCode()) && !request.getDictCode().equals(dictType.getDictCode())) {
            LambdaQueryWrapper<SysDictType> queryWrapper = new LambdaQueryWrapper<>();
            queryWrapper.eq(SysDictType::getDictCode, request.getDictCode())
                    .ne(SysDictType::getId, request.getId());
            if (dictTypeMapper.selectCount(queryWrapper) > 0) {
                throw new BusinessException("字典类型编码已存在");
            }
        }

        BeanUtils.copyProperties(request, dictType);
        dictTypeMapper.updateById(dictType);

        return convertToDictTypeResponse(dictType);
    }

    /**
     * 删除字典类型
     */
    @Transactional
    public void deleteDictType(Long id) {
        // 检查是否有字典项
        LambdaQueryWrapper<SysDictItem> itemWrapper = new LambdaQueryWrapper<>();
        itemWrapper.eq(SysDictItem::getDictTypeId, id);
        long itemCount = dictItemMapper.selectCount(itemWrapper);
        if (itemCount > 0) {
            throw new BusinessException("该字典类型下还有字典项，不能删除");
        }

        // 使用 MyBatis-Plus 的 removeById 方法，会自动处理逻辑删除
        boolean success = dictTypeMapper.deleteById(id) > 0;
        if (!success) {
            throw new BusinessException("字典类型不存在或已被删除");
        }
    }

    // ==================== 字典项管理 ====================

    /**
     * 根据字典类型ID获取字典项列表
     */
    public List<DictItemResponse> getDictItemsByTypeId(Long dictTypeId) {
        LambdaQueryWrapper<SysDictItem> queryWrapper = new LambdaQueryWrapper<>();
        queryWrapper.eq(SysDictItem::getDictTypeId, dictTypeId)
                .eq(SysDictItem::getStatus, 1)
                .orderByAsc(SysDictItem::getSortNumber);

        return dictItemMapper.selectList(queryWrapper).stream()
                .map(this::convertToDictItemResponse)
                .collect(Collectors.toList());
    }

    /**
     * 根据字典类型编码获取字典项列表
     */
    public List<DictItemResponse> getDictItemsByTypeCode(String dictCode) {
        DictTypeResponse dictType = getDictTypeByCode(dictCode);
        return getDictItemsByTypeId(dictType.getId());
    }

    /**
     * 获取字典项的键值对映射（用于下拉框）
     */
    public Map<String, String> getDictItemMap(String dictCode) {
        List<DictItemResponse> items = getDictItemsByTypeCode(dictCode);
        return items.stream()
                .collect(Collectors.toMap(
                        DictItemResponse::getItemValue,
                        DictItemResponse::getItemName,
                        (v1, v2) -> v1
                ));
    }

    /**
     * 创建字典项
     */
    @Transactional
    public DictItemResponse createDictItem(DictItemCreateRequest request) {
        // 验证字典类型是否存在
        SysDictType dictType = dictTypeMapper.selectById(request.getDictTypeId());
        if (dictType == null || dictType.getDeleted() == 1) {
            throw new BusinessException("字典类型不存在");
        }

        SysDictItem dictItem = new SysDictItem();
        BeanUtils.copyProperties(request, dictItem);
        dictItem.setStatus(request.getStatus() != null ? request.getStatus() : 1);
        dictItem.setSortNumber(request.getSortNumber() != null ? request.getSortNumber() : 0);
        dictItem.setDeleted(0);

        dictItemMapper.insert(dictItem);

        return convertToDictItemResponse(dictItem);
    }

    /**
     * 更新字典项
     */
    @Transactional
    public DictItemResponse updateDictItem(DictItemUpdateRequest request) {
        SysDictItem dictItem = dictItemMapper.selectById(request.getId());
        if (dictItem == null) {
            throw new BusinessException("字典项不存在");
        }

        BeanUtils.copyProperties(request, dictItem);
        dictItemMapper.updateById(dictItem);

        return convertToDictItemResponse(dictItem);
    }

    /**
     * 删除字典项
     */
    @Transactional
    public void deleteDictItem(Long id) {
        // 使用 MyBatis-Plus 的 removeById 方法，会自动处理逻辑删除
        boolean success = dictItemMapper.deleteById(id) > 0;
        if (!success) {
            throw new BusinessException("字典项不存在或已被删除");
        }
    }

    // ==================== 私有方法 ====================

    private DictTypeResponse convertToDictTypeResponse(SysDictType dictType) {
        DictTypeResponse response = new DictTypeResponse();
        BeanUtils.copyProperties(dictType, response);

        // 加载字典项
        List<DictItemResponse> items = getDictItemsByTypeId(dictType.getId());
        response.setItems(items);

        return response;
    }

    private DictItemResponse convertToDictItemResponse(SysDictItem dictItem) {
        DictItemResponse response = new DictItemResponse();
        BeanUtils.copyProperties(dictItem, response);
        return response;
    }
}
