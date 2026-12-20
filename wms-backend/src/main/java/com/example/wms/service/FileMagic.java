package com.example.wms.service;

import java.nio.charset.StandardCharsets;
import java.util.Locale;
import java.util.Set;

/**
 * 按文件头识别允许的上传类型。不信任客户端声明的 Content-Type。
 */
public final class FileMagic {

    public static final Set<String> BLOCKED_EXTENSIONS = Set.of(
            "html", "htm", "svg", "js", "jsp", "jspx", "xml", "xhtml");

    public enum Kind {
        JPEG, PNG, GIF, WEBP, ICO, PDF, ZIP, OLE, UNKNOWN
    }

    private FileMagic() {
    }

    public static Kind detect(byte[] data) {
        if (data == null || data.length < 3) {
            return Kind.UNKNOWN;
        }
        if (startsWith(data, new byte[]{(byte) 0xFF, (byte) 0xD8, (byte) 0xFF})) {
            return Kind.JPEG;
        }
        if (data.length >= 8 && startsWith(data, new byte[]{
                (byte) 0x89, 0x50, 0x4E, 0x47, 0x0D, 0x0A, 0x1A, 0x0A})) {
            return Kind.PNG;
        }
        if (data.length >= 4 && startsWith(data, new byte[]{0x00, 0x00, 0x01, 0x00})) {
            return Kind.ICO;
        }
        if (data.length >= 6) {
            String gif = new String(data, 0, 6, StandardCharsets.US_ASCII);
            if ("GIF87a".equals(gif) || "GIF89a".equals(gif)) {
                return Kind.GIF;
            }
        }
        if (data.length >= 12
                && startsWith(data, new byte[]{0x52, 0x49, 0x46, 0x46})
                && data[8] == 0x57 && data[9] == 0x45 && data[10] == 0x42 && data[11] == 0x50) {
            return Kind.WEBP;
        }
        if (startsWith(data, new byte[]{0x25, 0x50, 0x44, 0x46})) {
            return Kind.PDF;
        }
        if (startsWith(data, new byte[]{0x50, 0x4B, 0x03, 0x04})
                || startsWith(data, new byte[]{0x50, 0x4B, 0x05, 0x06})
                || startsWith(data, new byte[]{0x50, 0x4B, 0x07, 0x08})) {
            return Kind.ZIP;
        }
        if (data.length >= 8 && startsWith(data, new byte[]{
                (byte) 0xD0, (byte) 0xCF, 0x11, (byte) 0xE0, (byte) 0xA1, (byte) 0xB1, 0x1A, (byte) 0xE1})) {
            return Kind.OLE;
        }
        return Kind.UNKNOWN;
    }

    public static boolean isSafeImage(Kind kind) {
        return kind == Kind.JPEG || kind == Kind.PNG || kind == Kind.GIF || kind == Kind.WEBP || kind == Kind.ICO;
    }

    public static String mediaType(Kind kind) {
        return switch (kind) {
            case JPEG -> "image/jpeg";
            case PNG -> "image/png";
            case ICO -> "image/x-icon";
            case GIF -> "image/gif";
            case WEBP -> "image/webp";
            case PDF -> "application/pdf";
            case ZIP -> "application/zip";
            case OLE, UNKNOWN -> "application/octet-stream";
        };
    }

    /**
     * txt/csv 文本检查：拒绝 HTML、SVG、JS 以及二进制空字节。
     */
    public static boolean isSafeText(byte[] data) {
        if (data == null || data.length == 0) {
            return false;
        }
        for (byte value : data) {
            if (value == 0) {
                return false;
            }
        }
        int offset = 0;
        if (data.length >= 3 && (data[0] & 0xFF) == 0xEF && (data[1] & 0xFF) == 0xBB && (data[2] & 0xFF) == 0xBF) {
            offset = 3;
        }
        String text = new String(data, offset, data.length - offset, StandardCharsets.UTF_8)
                .trim()
                .toLowerCase(Locale.ROOT);
        return !(text.startsWith("<!doctype")
                || text.startsWith("<html")
                || text.startsWith("<svg")
                || text.startsWith("<script")
                || text.startsWith("<?xml")
                || text.startsWith("<xhtml")
                || text.startsWith("javascript:")
                || text.contains("<script")
                || text.contains("javascript:"));
    }

    private static boolean startsWith(byte[] data, byte[] prefix) {
        if (data.length < prefix.length) {
            return false;
        }
        for (int i = 0; i < prefix.length; i++) {
            if (data[i] != prefix[i]) {
                return false;
            }
        }
        return true;
    }
}
