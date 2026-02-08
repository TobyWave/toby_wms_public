package com.example.wms.modules.system.dto.system;

import java.util.List;
import java.util.Map;

/**
 * 页面配置响应
 * 对应C#版本的PageConfigDO
 */
public class PageConfigResponse {
    private MenuConfigResponse menuConfig;
    private Map<String, List<IdTextPair>> dictionary;

    public MenuConfigResponse getMenuConfig() {
        return menuConfig;
    }

    public void setMenuConfig(MenuConfigResponse menuConfig) {
        this.menuConfig = menuConfig;
    }

    public Map<String, List<IdTextPair>> getDictionary() {
        return dictionary;
    }

    public void setDictionary(Map<String, List<IdTextPair>> dictionary) {
        this.dictionary = dictionary;
    }

    /**
     * 菜单配置响应
     */
    public static class MenuConfigResponse {
        private Long id;
        private String icon;
        private String typeCode;
        private String url;
        private List<ColumnConfigResponse> columnList;
        private List<ButtonConfigResponse> buttonList;

        public Long getId() {
            return id;
        }

        public void setId(Long id) {
            this.id = id;
        }

        public String getIcon() {
            return icon;
        }

        public void setIcon(String icon) {
            this.icon = icon;
        }

        public String getTypeCode() {
            return typeCode;
        }

        public void setTypeCode(String typeCode) {
            this.typeCode = typeCode;
        }

        public String getUrl() {
            return url;
        }

        public void setUrl(String url) {
            this.url = url;
        }

        public List<ColumnConfigResponse> getColumnList() {
            return columnList;
        }

        public void setColumnList(List<ColumnConfigResponse> columnList) {
            this.columnList = columnList;
        }

        public List<ButtonConfigResponse> getButtonList() {
            return buttonList;
        }

        public void setButtonList(List<ButtonConfigResponse> buttonList) {
            this.buttonList = buttonList;
        }
    }

    /**
     * 列配置响应
     */
    public static class ColumnConfigResponse {
        private String field;
        private String width;
        private Boolean isReadonly;
        private Boolean isPrimaryKey;
        private Boolean isHidden;
        private Boolean isSearchable;
        private Boolean isFuzzySearchable;
        private String controlTypeCode;
        private String dataSource;
        private List<ColumnRuleResponse> rules;
        private Boolean showInAdd;
        private Boolean showInEdit;
        private Boolean hiddenInForm;

        public String getField() {
            return field;
        }

        public void setField(String field) {
            this.field = field;
        }

        public String getWidth() {
            return width;
        }

        public void setWidth(String width) {
            this.width = width;
        }

        public Boolean getIsReadonly() {
            return isReadonly;
        }

        public void setIsReadonly(Boolean isReadonly) {
            this.isReadonly = isReadonly;
        }

        public Boolean getIsHidden() {
            return isHidden;
        }

        public void setIsHidden(Boolean isHidden) {
            this.isHidden = isHidden;
        }

        public Boolean getIsSearchable() {
            return isSearchable;
        }

        public void setIsSearchable(Boolean isSearchable) {
            this.isSearchable = isSearchable;
        }

        public Boolean getIsFuzzySearchable() {
            return isFuzzySearchable;
        }

        public void setIsFuzzySearchable(Boolean isFuzzySearchable) {
            this.isFuzzySearchable = isFuzzySearchable;
        }

        public String getControlTypeCode() {
            return controlTypeCode;
        }

        public void setControlTypeCode(String controlTypeCode) {
            this.controlTypeCode = controlTypeCode;
        }

        public String getDataSource() {
            return dataSource;
        }

        public void setDataSource(String dataSource) {
            this.dataSource = dataSource;
        }

        public List<ColumnRuleResponse> getRules() {
            return rules;
        }

        public void setRules(List<ColumnRuleResponse> rules) {
            this.rules = rules;
        }

        public Boolean getIsPrimaryKey() {
            return isPrimaryKey;
        }

        public void setIsPrimaryKey(Boolean isPrimaryKey) {
            this.isPrimaryKey = isPrimaryKey;
        }

        public Boolean getShowInAdd() {
            return showInAdd;
        }

        public void setShowInAdd(Boolean showInAdd) {
            this.showInAdd = showInAdd;
        }

        public Boolean getShowInEdit() {
            return showInEdit;
        }

        public void setShowInEdit(Boolean showInEdit) {
            this.showInEdit = showInEdit;
        }

        public Boolean getHiddenInForm() {
            return hiddenInForm;
        }

        public void setHiddenInForm(Boolean hiddenInForm) {
            this.hiddenInForm = hiddenInForm;
        }
    }

    /**
     * 列规则响应
     */
    public static class ColumnRuleResponse {
        private String type;
        private String value;
        private String message;

        public String getType() {
            return type;
        }

        public void setType(String type) {
            this.type = type;
        }

        public String getValue() {
            return value;
        }

        public void setValue(String value) {
            this.value = value;
        }

        public String getMessage() {
            return message;
        }

        public void setMessage(String message) {
            this.message = message;
        }
    }

    /**
     * 按钮配置响应
     */
    public static class ButtonConfigResponse {
        private Long id;
        private String icon;
        private String typeCode;
        private String menuPositionCode;
        private String url;
        private List<ColumnConfigResponse> columnList;

        public Long getId() {
            return id;
        }

        public void setId(Long id) {
            this.id = id;
        }

        public String getIcon() {
            return icon;
        }

        public void setIcon(String icon) {
            this.icon = icon;
        }

        public String getTypeCode() {
            return typeCode;
        }

        public void setTypeCode(String typeCode) {
            this.typeCode = typeCode;
        }

        public String getMenuPositionCode() {
            return menuPositionCode;
        }

        public void setMenuPositionCode(String menuPositionCode) {
            this.menuPositionCode = menuPositionCode;
        }

        public String getUrl() {
            return url;
        }

        public void setUrl(String url) {
            this.url = url;
        }

        public List<ColumnConfigResponse> getColumnList() {
            return columnList;
        }

        public void setColumnList(List<ColumnConfigResponse> columnList) {
            this.columnList = columnList;
        }
    }

    /**
     * ID-Text对
     */
    public static class IdTextPair {
        private String id;
        private String text;

        public IdTextPair() {
        }

        public IdTextPair(String id, String text) {
            this.id = id;
            this.text = text;
        }

        public String getId() {
            return id;
        }

        public void setId(String id) {
            this.id = id;
        }

        public String getText() {
            return text;
        }

        public void setText(String text) {
            this.text = text;
        }
    }
}
