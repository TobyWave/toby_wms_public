package com.example.wms.modules.system.service;

import com.example.wms.exception.BusinessException;
import com.example.wms.modules.system.dto.HelpDocResponse.Faq;
import com.example.wms.modules.system.dto.HelpDocResponse.Image;
import com.fasterxml.jackson.core.JsonProcessingException;
import com.fasterxml.jackson.databind.ObjectMapper;

import javax.imageio.ImageIO;
import javax.imageio.stream.MemoryCacheImageInputStream;
import java.io.ByteArrayInputStream;
import java.io.IOException;
import java.util.Base64;
import java.util.List;
import java.util.Set;

final class HelpContent {
    private static final ObjectMapper JSON = new ObjectMapper();

    static String language(String locale) {
        if (locale == null) return "zh-CN";
        if (!Set.of("zh-CN", "en-US", "th-TH").contains(locale)) throw new BusinessException("不支持的帮助语言");
        return locale;
    }

    static String encode(Object value) {
        try {
            return JSON.writeValueAsString(value);
        } catch (JsonProcessingException ex) {
            throw new BusinessException("操作说明编码失败");
        }
    }

    static <T> T decode(String json, Class<T> type) {
        try {
            return JSON.readValue(json, type);
        } catch (JsonProcessingException ex) {
            throw new BusinessException("操作说明格式错误");
        }
    }

    static void validate(List<Faq> faq, List<Image> images) {
        if (faq.size() > 15 || images.size() > 4) throw new BusinessException("最多添加 15 条问答和 4 张截图");
        for (Faq item : faq) {
            if (item == null || item.question() == null || item.question().isBlank() || item.question().length() > 200
                    || item.answer() == null || item.answer().isBlank() || item.answer().length() > 2000) {
                throw new BusinessException("请完整填写问题及回答，分别不超过 200 和 2000 字");
            }
        }
        for (Image image : images) {
            if (image == null || image.caption() == null || image.caption().length() > 200 || !valid(image.dataUrl())) {
                throw new BusinessException("截图仅支持 1 MiB 以内的 PNG/JPEG，宽高不超过 4096，说明最多 200 字");
            }
        }
    }

    private static boolean valid(String url) {
        if (url == null || url.length() > 1_398_130) return false;
        String format = url.startsWith("data:image/png;base64,") ? "PNG" :
                url.startsWith("data:image/jpeg;base64,") ? "JPEG" : null;
        if (format == null) return false;
        try {
            byte[] bytes = Base64.getDecoder().decode(url.substring(url.indexOf(',') + 1));
            if (bytes.length > 1_048_576) return false;
            try (var stream = new MemoryCacheImageInputStream(new ByteArrayInputStream(bytes))) {
                var reader = ImageIO.getImageReadersByFormatName(format).next();
                try {
                    reader.setInput(stream);
                    return reader.getWidth(0) <= 4096 && reader.getHeight(0) <= 4096 && reader.read(0) != null;
                } finally {
                    reader.dispose();
                }
            }
        } catch (IOException | RuntimeException ex) {
            return false;
        }
    }
}
