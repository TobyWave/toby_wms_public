package com.example.wms.modules.system.dto.system;

import java.util.List;
import java.util.Map;

/**
 * 数据字典响应
 */
public class DictionaryResponse {
    private Map<String, List<IdTextPair>> dictionary;

    public Map<String, List<IdTextPair>> getDictionary() {
        return dictionary;
    }

    public void setDictionary(Map<String, List<IdTextPair>> dictionary) {
        this.dictionary = dictionary;
    }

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
