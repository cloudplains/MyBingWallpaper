package com.wdbyte.bing.html;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;

import com.wdbyte.bing.LogUtils;
import com.wdbyte.bing.RegionConfig;

/**
 * 静态页面与 images.json 的读写工具。
 *
 * <p>模板固定在 {@code docs/} 下，输出根目录由 {@link RegionConfig} 决定。
 * 读取统一使用 UTF-8，否则中文模板在中文 Windows 上会被按 GBK 解码成乱码。
 *
 * @author niulang
 * @date 2022/08/18
 */
public final class HtmlFileUtils {

    private static final Path BING_HTML_INDEX_TEMPLATE = Paths.get("docs/bing-template.html");
    private static final Path BING_HTML_DETAIL_TEMPLATE = Paths.get("docs/bing-detail.html");
    private static final Path BING_HTML_IMAGES_JSON = Paths.get("docs/images.json");

    private final RegionConfig config;

    public HtmlFileUtils(RegionConfig config) {
        this.config = config;
    }

    public String readImagesJson() throws IOException {
        return new String(Files.readAllBytes(BING_HTML_IMAGES_JSON), StandardCharsets.UTF_8);
    }

    public void writeImagesJson(String json) throws IOException {
        write(BING_HTML_IMAGES_JSON, json);
    }

    public String readIndexTemplateFile() throws IOException {
        return new String(Files.readAllBytes(BING_HTML_INDEX_TEMPLATE), StandardCharsets.UTF_8);
    }

    public String readDetailTemplateFile() throws IOException {
        return new String(Files.readAllBytes(BING_HTML_DETAIL_TEMPLATE), StandardCharsets.UTF_8);
    }

    public void writeIndexHtml(String html) throws IOException {
        write(config.getHtmlRoot().resolve("index.html"), html);
    }

    public void writeToday(String html) throws IOException {
        write(config.getHtmlRoot().resolve("today"), html);
    }

    public void writeDetailHtml(String html, String urlPath) throws IOException {
        write(config.getHtmlRoot().resolve(urlPath), html);
    }

    public void writeMonthHtml(String month, String html) throws IOException {
        write(config.getHtmlRoot().resolve(month + ".html"), html);
    }

    private void write(Path path, String html) throws IOException {
        Path parent = path.getParent();
        if (parent != null && !Files.exists(parent)) {
            Files.createDirectories(parent);
        }
        Files.write(path, html.getBytes(StandardCharsets.UTF_8));
        LogUtils.log("html write to %s", path);
    }
}
