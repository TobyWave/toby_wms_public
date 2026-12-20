package com.example.wms.entity;

import com.example.wms.common.WmsTables;
import com.baomidou.mybatisplus.annotation.IdType;
import com.baomidou.mybatisplus.annotation.TableId;
import com.baomidou.mybatisplus.annotation.TableLogic;
import com.baomidou.mybatisplus.annotation.TableName;
import lombok.Data;

import java.time.LocalDateTime;

/**
 * 系统通知实体
 */
@Data
@TableName(WmsTables.NOTIFICATION)
public class SysNotification {

    /**
     * 通知ID
     */
    @TableId(type = IdType.ASSIGN_ID)
    private Long id;

    /**
     * 用户ID
     */
    private Long userId;

    /**
     * 目标类型: USER-单个用户, ROLE-按角色, ALL-全员广播
     */
    private String targetType;

    /**
     * 目标ID（当targetType=ROLE时为角色ID）
     */
    private Long targetId;

    /**
     * 批量ID（用于追踪同一次群发操作）
     */
    private Long batchId;

    /**
     * 通知类型: system-系统通知, task-任务通知, warning-警告通知, error-错误通知, success-成功通知, info-信息通知
     */
    private String type;

    /**
     * 通知标题
     */
    private String title;

    /**
     * 标题参数（用于i18n模板替换）
     */
    private String titleParams;

    /**
     * 通知内容
     */
    private String content;

    /**
     * 内容参数（用于i18n模板替换）
     */
    private String contentParams;

    /**
     * 跳转链接/路由
     */
    private String link;

    /**
     * 链接文本（i18n key）
     */
    private String linkText;

    /**
     * 链接类型: menu-菜单项, custom-自定义链接
     */
    private String linkType;

    /**
     * 打开方式: current-当前标签页, new-新标签页
     */
    private String linkTarget;

    /**
     * 菜单ID（当linkType=menu时使用）
     */
    private Long menuId;

    /**
     * 是否已读: 0-未读, 1-已读
     */
    private Integer isRead;

    /**
     * 优先级: low-低, normal-普通, high-高, urgent-紧急
     */
    private String priority;

    /**
     * 分类: actionable-可操作, informational-信息性
     */
    private String category;

    /**
     * 额外数据（JSON格式）
     */
    private String data;

    /**
     * 阅读时间
     */
    private LocalDateTime readTime;

    /**
     * 删除标识: 0-正常, 1-已删除
     */
    @TableLogic
    private Integer deleted;

    /**
     * 创建人
     */
    private String createdBy;

    /**
     * 创建时间
     */
    private LocalDateTime createdTime;

    /**
     * 更新人
     */
    private String updatedBy;

    /**
     * 更新时间
     */
    private LocalDateTime updatedTime;
}
