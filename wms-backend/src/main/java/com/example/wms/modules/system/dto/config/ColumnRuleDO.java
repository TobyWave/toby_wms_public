package com.example.wms.modules.system.dto.config;

import com.fasterxml.jackson.annotation.JsonInclude;
import lombok.Data;

/**
 * 列验证规则对象
 */
@Data
@JsonInclude(JsonInclude.Include.NON_NULL)
public class ColumnRuleDO {

    /**
     * 规则类型
     * required=必填
     * email=邮箱格式
     * phone=手机号格式
     * number=数字格式
     * min=最小值
     * max=最大值
     * minLength=最小长度
     * maxLength=最大长度
     * pattern=正则表达式
     */
    private String type;

    /**
     * 规则值(如min/max的值，或正则表达式)
     */
    private String value;

    /**
     * 错误提示消息
     */
    private String message;

}
