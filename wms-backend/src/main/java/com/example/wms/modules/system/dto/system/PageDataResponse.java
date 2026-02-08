package com.example.wms.modules.system.dto.system;

import java.util.List;
import java.util.Map;

/**
 * 页面数据响应
 */
public class PageDataResponse {
    private List<Map<String, Object>> records;
    private Long total;
    private Long current;
    private Long size;
    private Long pages;

    public List<Map<String, Object>> getRecords() {
        return records;
    }

    public void setRecords(List<Map<String, Object>> records) {
        this.records = records;
    }

    public Long getTotal() {
        return total;
    }

    public void setTotal(Long total) {
        this.total = total;
    }

    public Long getCurrent() {
        return current;
    }

    public void setCurrent(Long current) {
        this.current = current;
    }

    public Long getSize() {
        return size;
    }

    public void setSize(Long size) {
        this.size = size;
    }

    public Long getPages() {
        return pages;
    }

    public void setPages(Long pages) {
        this.pages = pages;
    }
}
