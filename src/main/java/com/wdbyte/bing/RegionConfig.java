package com.wdbyte.bing;

import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Locale;
import java.util.Objects;

/**
 * 一个区域（locale）对应的全部输出位置。
 *
 * <p>原先这些路径是 {@code BingFileUtils} / {@code HtmlFileUtils} 上的静态可变字段，
 * 运行期间会被改写，既不是线程安全的，也让“当前区域”成为隐藏的全局状态。
 * 这里把它收敛成一个不可变对象，由调用方显式传递。
 *
 * @author niujinpeng
 * @date 2021/02/08
 */
public final class RegionConfig {

    /** 美国英语区域，输出到仓库根目录。 */
    public static final RegionConfig EN_US = new RegionConfig("en-US",
        Paths.get("README.md"),
        Paths.get("bing-wallpaper.md"),
        Paths.get("picture"),
        Paths.get("docs"));

    private final String region;
    private final Path readmePath;
    private final Path bingPath;
    private final Path monthPath;
    private final Path htmlRoot;

    private RegionConfig(String region, Path readmePath, Path bingPath, Path monthPath, Path htmlRoot) {
        this.region = region;
        this.readmePath = readmePath;
        this.bingPath = bingPath;
        this.monthPath = monthPath;
        this.htmlRoot = htmlRoot;
    }

    /**
     * 按区域名创建配置，例如 {@code en-US}、{@code zh-CN}。
     *
     * @param region 区域名，大小写不敏感
     * @return 该区域的输出位置配置
     */
    public static RegionConfig of(String region) {
        Objects.requireNonNull(region, "region");
        String key = region.toLowerCase(Locale.ROOT);
        if ("en-us".equals(key)) {
            return EN_US;
        }
        return new RegionConfig(region,
            Paths.get(key, "README.md"),
            Paths.get(key, "bing-wallpaper.md"),
            Paths.get(key, "picture"),
            Paths.get("docs", key));
    }

    /**
     * 按区域名创建配置，并把所有输出位置解析到指定根目录下。
     *
     * @param region 区域名，大小写不敏感
     * @param root   输出根目录，为 null 时使用仓库根目录（相对路径）
     * @return 该区域的输出位置配置
     */
    public static RegionConfig of(String region, Path root) {
        RegionConfig config = of(region);
        if (root == null) {
            return config;
        }
        return new RegionConfig(config.getRegion(),
            root.resolve(config.getReadmePath()),
            root.resolve(config.getBingPath()),
            root.resolve(config.getMonthPath()),
            root.resolve(config.getHtmlRoot()));
    }

    public String getRegion() {
        return region;
    }

    /**
     * @return 小写的区域标识，与历史数据中的 region 字段保持一致
     */
    public String getRegionKey() {
        return region.toLowerCase(Locale.ROOT);
    }

    public Path getReadmePath() {
        return readmePath;
    }

    public Path getBingPath() {
        return bingPath;
    }

    public Path getMonthPath() {
        return monthPath;
    }

    public Path getHtmlRoot() {
        return htmlRoot;
    }
}
