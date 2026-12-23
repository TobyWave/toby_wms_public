package com.example.wms.modules.system.dto;

import lombok.Data;
import lombok.NoArgsConstructor;

/**
 * 菜单帮助文档内容。
 */
@Data
@NoArgsConstructor
public class HelpDocResponse {
    private int version;
    public record Revision(int version, String author, String createdAt, String action) {}
    public record Catalog(String menuId, String menuCode, String name, String locale, int version, boolean exists) {}
    public record Update(String menuId, String locale, int version) {}
    public record Faq(String question, String answer, boolean exception) {}
    public record Image(String caption, String dataUrl) {}
    public record Entry(String menuId, Faq faq) {}

    private String locale = "zh-CN";
    private java.util.List<Faq> faq = java.util.List.of();
    private java.util.List<Image> images = java.util.List.of();

    public HelpDocResponse(String intro, String steps, String cautions, Boolean auto) {
        this.intro = intro;
        this.steps = steps;
        this.cautions = cautions;
        this.auto = auto;
    }

    private String intro;
    private String steps;
    private String cautions;
    private Boolean auto;
}
