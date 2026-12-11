package com.wdbyte.bing;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import java.util.stream.Collectors;

/**
 * 存档文件（bing-wallpaper.md / README.md / 月度 README）读写工具。
 *
 * <p>统一使用 UTF-8：这些文件里包含中文描述，使用平台默认字符集
 * 在中文 Windows（GBK）上会把文件写成非法 UTF-8，下次读取直接抛异常。
 *
 * @author niujinpeng
 * @date 2021/02/08
 * @link https://github.com/niumoo
 */
public final class BingFileUtils {

    private static final String TITLE = "## Bing Wallpaper";
    private static final String ARCHIVE_TITLE = "### 历史归档：";
    /** 解码失败时产生的替换字符，用于识别历史乱码数据。 */
    private static final char REPLACEMENT_CHAR = '\uFFFD';
    private static final Pattern MD_LINE = Pattern.compile("^(\\d{4}-\\d{2}-\\d{2}) \\| \\[(.*?)\\]\\((\\S+)\\)$");

    private BingFileUtils() {
    }

    /**
     * 读取 bing-wallpaper.md，按日期倒序返回（最新在前）。
     *
     * @param config 区域配置
     * @return 存档记录，文件不存在时返回空列表
     * @throws IOException 读取失败
     */
    public static List<Images> readBing(RegionConfig config) throws IOException {
        Path path = config.getBingPath();
        List<Images> images = new ArrayList<>();
        if (!Files.exists(path)) {
            createParentDirectories(path);
            Files.write(path, new byte[0]);
            return images;
        }
        for (String line : Files.readAllLines(path, StandardCharsets.UTF_8)) {
            String trimmed = line.trim();
            if (trimmed.isEmpty() || trimmed.startsWith("##")) {
                continue;
            }
            Matcher matcher = MD_LINE.matcher(trimmed);
            if (matcher.matches()) {
                images.add(new Images(matcher.group(2), matcher.group(1), matcher.group(3)));
            } else {
                LogUtils.log("skip malformed line in %s: %s", path, trimmed);
            }
        }
        LogUtils.log("read bing wallpaper,path:%s,size:%d", path, images.size());
        return images;
    }

    /**
     * 写入 bing-wallpaper.md。
     *
     * @param config 区域配置
     * @param images 存档记录
     * @throws IOException 写入失败
     */
    public static void writeBing(RegionConfig config, List<Images> images) throws IOException {
        Path path = config.getBingPath();
        createParentDirectories(path);
        StringBuilder sb = new StringBuilder();
        sb.append(TITLE).append(System.lineSeparator());
        for (Images image : images) {
            sb.append(image.formatMarkdown())
                .append(System.lineSeparator())
                .append(System.lineSeparator());
        }
        Files.write(path, sb.toString().getBytes(StandardCharsets.UTF_8));
        LogUtils.log("write bing wallpaper,path:%s,size:%d", path, images.size());
    }

    /**
     * 把最新的一条记录合并进存档：同一张图片只保留一条，并保持原有先后顺序。
     *
     * <p>去重依据是图片地址而不是日期——必应偶尔会在同一天更换图片，
     * 按日期去重会丢掉其中一张。描述带乱码（U+FFFD）的旧记录会被同名干净记录覆盖。
     *
     * @param images 已有存档
     * @param newest 本次抓取到的新记录
     * @return 合并后的存档
     */
    public static List<Images> mergeByUrl(List<Images> images, Images newest) {
        LinkedHashMap<String, Images> byUrl = new LinkedHashMap<>();
        if (newest != null && newest.getSimpleUrl() != null && !newest.getSimpleUrl().isEmpty()) {
            byUrl.put(newest.getSimpleUrl(), newest);
        }
        for (Images image : images) {
            String key = image.getSimpleUrl();
            if (key == null || key.isEmpty()) {
                continue;
            }
            Images exists = byUrl.get(key);
            if (exists == null || isCorrupted(exists.getDesc()) && !isCorrupted(image.getDesc())) {
                byUrl.put(key, image);
            }
        }
        return new ArrayList<>(byUrl.values());
    }

    /**
     * 判断文本是否含有解码失败留下的替换字符（U+FFFD）。
     *
     * @param text 待检查文本
     * @return 含替换字符时返回 true
     */
    public static boolean isCorrupted(String text) {
        return text != null && text.indexOf(REPLACEMENT_CHAR) >= 0;
    }

    /**
     * 写入 README.md：前 30 条 + 月度归档链接。
     *
     * @param config 区域配置
     * @param images 存档记录
     * @throws IOException 写入失败
     */
    public static void writeReadme(RegionConfig config, List<Images> images) throws IOException {
        Path path = config.getReadmePath();
        createParentDirectories(path);
        List<Images> recent = images.size() > 30 ? images.subList(0, 30) : images;

        StringBuilder sb = new StringBuilder();
        appendImageTable(sb, recent, null);
        sb.append(System.lineSeparator());
        sb.append(ARCHIVE_TITLE).append(System.lineSeparator());
        List<String> months = images.stream()
            .map(Images::getDate)
            .map(date -> date.substring(0, 7))
            .distinct()
            .collect(Collectors.toList());
        int index = 0;
        for (String month : months) {
            sb.append(String.format("[%s](/%s/%s/) | ", month, config.getMonthPath(), month));
            index++;
            if (index % 8 == 0) {
                sb.append(System.lineSeparator());
            }
        }
        Files.write(path, sb.toString().getBytes(StandardCharsets.UTF_8));
    }

    /**
     * 按月份写入 picture/&lt;月份&gt;/README.md。
     *
     * @param config 区域配置
     * @param images 存档记录
     * @throws IOException 写入失败
     */
    public static void writeMonthInfo(RegionConfig config, List<Images> images) throws IOException {
        for (Map.Entry<String, List<Images>> entry : convertImgListToMonthMap(images).entrySet()) {
            Path path = config.getMonthPath().resolve(entry.getKey()).resolve("README.md");
            createParentDirectories(path);
            StringBuilder sb = new StringBuilder();
            appendImageTable(sb, entry.getValue(), entry.getKey());
            Files.write(path, sb.toString().getBytes(StandardCharsets.UTF_8));
        }
    }

    /**
     * 转换图片列表为月度 Map，保持出现顺序。
     *
     * @param images 存档记录
     * @return 月份 -&gt; 该月记录
     */
    public static Map<String, List<Images>> convertImgListToMonthMap(List<Images> images) {
        Map<String, List<Images>> monthMap = new LinkedHashMap<>();
        for (Images image : images) {
            if (image.getUrl() == null || image.getDate() == null) {
                continue;
            }
            monthMap.computeIfAbsent(image.getDate().substring(0, 7), key -> new ArrayList<>()).add(image);
        }
        return monthMap;
    }

    /**
     * 生成三列图片表格，与历史输出格式保持一致。
     */
    private static void appendImageTable(StringBuilder sb, List<Images> imagesList, String name) {
        String title = name == null ? TITLE : TITLE + " (" + name + ")";
        sb.append(title).append(System.lineSeparator());
        if (imagesList.isEmpty()) {
            return;
        }
        sb.append(imagesList.get(0).toLarge()).append(System.lineSeparator());
        sb.append("|      |      |      |").append(System.lineSeparator());
        sb.append("| :----: | :----: | :----: |").append(System.lineSeparator());
        int index = 1;
        for (Images images : imagesList) {
            sb.append("|").append(images.toString());
            if (index % 3 == 0) {
                sb.append("|").append(System.lineSeparator());
            }
            index++;
        }
        if (index % 3 != 1) {
            sb.append("|");
        }
    }

    private static void createParentDirectories(Path path) throws IOException {
        Path parent = path.getParent();
        if (parent != null && !Files.exists(parent)) {
            Files.createDirectories(parent);
        }
    }
}
