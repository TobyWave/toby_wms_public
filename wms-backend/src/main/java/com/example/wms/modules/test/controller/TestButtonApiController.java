package com.example.wms.modules.test.controller;

import org.springframework.web.bind.annotation.*;

import java.time.LocalDateTime;
import java.util.HashMap;
import java.util.Map;

/**
 * 按钮API调用测试控制器
 * 用于验证5种场景的API调用功能
 */
@RestController
@RequestMapping("/api/test/button")
public class  TestButtonApiController {

    /**
     * 场景1: 无选择数据调用API
     * 测试: 不传递任何数据,使用配置的默认参数
     */
    @PostMapping("/scenario1-no-data")
    public Map<String, Object> scenario1NoData(@RequestBody(required = false) Map<String, Object> params) {
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("scenario", "场景1: 无选择数据调用API");
        result.put("message", "API调用成功,未传递任何数据");
        result.put("receivedParams", params);
        result.put("timestamp", LocalDateTime.now());
        return result;
    }

    /**
     * 场景2: 单行数据调用API
     * 测试: 传递单行数据,并使用参数模板替换
     */
    @PostMapping("/scenario2-single-row")
    public Map<String, Object> scenario2SingleRow(@RequestBody Map<String, Object> data) {
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("scenario", "场景2: 单行数据调用API");
        result.put("message", "成功处理单行数据");
        result.put("receivedData", data);
        result.put("processedId", data.get("id"));
        result.put("processedName", data.get("name"));
        result.put("timestamp", LocalDateTime.now());
        return result;
    }

    /**
     * 场景3: 多行数据调用API
     * 测试: 传递多行数据数组
     */
    @PostMapping("/scenario3-multiple-rows")
    public Map<String, Object> scenario3MultipleRows(@RequestBody Map<String, Object> request) {
        Map<String, Object> result = new HashMap<>();
        Object items = request.get("items");

        result.put("success", true);
        result.put("scenario", "场景3: 多行数据调用API");
        result.put("message", "成功批量处理多行数据");

        if (items != null) {
            result.put("count", items instanceof java.util.List ? ((java.util.List<?>) items).size() : 0);
            result.put("receivedItems", items);
        } else {
            result.put("count", 0);
            result.put("receivedItems", "未接收到items数组");
        }

        result.put("timestamp", LocalDateTime.now());
        return result;
    }

    /**
     * 场景4: 表单提交调用API
     * 测试: 新增/编辑表单提交
     */
    @PostMapping("/scenario4-form-submit")
    public Map<String, Object> scenario4FormSubmit(@RequestBody Map<String, Object> formData) {
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("scenario", "场景4: 表单提交调用API");
        result.put("message", "表单数据保存成功");
        result.put("formData", formData);
        result.put("formFieldCount", formData.size());
        result.put("timestamp", LocalDateTime.now());
        return result;
    }

    /**
     * 场景5: API参数模板变量替换
     * 测试: 使用 #{field} 格式的占位符
     */
    @PostMapping("/scenario5-template-replace")
    public Map<String, Object> scenario5TemplateReplace(@RequestBody Map<String, Object> params) {
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("scenario", "场景5: API参数模板变量替换");
        result.put("message", "模板变量替换成功");

        // 验证接收到的参数
        String action = params.get("action") != null ? params.get("action").toString() : "未定义";
        String targetId = params.get("targetId") != null ? params.get("targetId").toString() : "未定义";
        String status = params.get("status") != null ? params.get("status").toString() : "未定义";

        result.put("receivedParams", params);
        result.put("extractedAction", action);
        result.put("extractedTargetId", targetId);
        result.put("extractedStatus", status);
        result.put("timestamp", LocalDateTime.now());

        return result;
    }

    /**
     * 额外测试: GET请求
     */
    @GetMapping("/scenario-get")
    public Map<String, Object> scenarioGet(@RequestParam(required = false) Map<String, Object> params) {
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("scenario", "GET请求测试");
        result.put("message", "GET请求成功");
        result.put("receivedParams", params);
        result.put("timestamp", LocalDateTime.now());
        return result;
    }

    /**
     * 额外测试: PUT请求
     */
    @PutMapping("/scenario-put")
    public Map<String, Object> scenarioPut(@RequestBody Map<String, Object> data) {
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("scenario", "PUT请求测试");
        result.put("message", "PUT请求成功");
        result.put("receivedData", data);
        result.put("timestamp", LocalDateTime.now());
        return result;
    }

    /**
     * 额外测试: DELETE请求
     */
    @DeleteMapping("/scenario-delete/{id}")
    public Map<String, Object> scenarioDelete(@PathVariable String id, @RequestBody(required = false) Map<String, Object> data) {
        Map<String, Object> result = new HashMap<>();
        result.put("success", true);
        result.put("scenario", "DELETE请求测试");
        result.put("message", "DELETE请求成功");
        result.put("deletedId", id);
        result.put("receivedData", data);
        result.put("timestamp", LocalDateTime.now());
        return result;
    }
}
