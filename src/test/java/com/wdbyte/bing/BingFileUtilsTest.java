package com.wdbyte.bing;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * 存档合并与读写测试。
 */
class BingFileUtilsTest {

    private static Images image(String date, String url) {
        return new Images("desc " + date, date, url);
    }

    private static final String URL_A = "https://cn.bing.com/th?id=OHR.A_UHD.jpg&pid=hp";
    private static final String URL_B = "https://cn.bing.com/th?id=OHR.B_UHD.jpg&pid=hp";

    @Test
    void mergeByUrl_shouldReplaceRepeatedImage() {
        List<Images> archive = new ArrayList<>();
        archive.add(image("2026-12-11", URL_A));
        archive.add(image("2026-12-10", URL_B));

        List<Images> merged = BingFileUtils.mergeByUrl(archive, image("2026-12-11", URL_A));

        assertEquals(2, merged.size());
        assertEquals("2026-12-11", merged.get(0).getDate());
    }

    @Test
    void mergeByUrl_shouldKeepTwoDifferentImagesFromSameDate() {
        // 必应偶尔会在同一天更换图片，按日期去重会丢掉其中一张
        List<Images> archive = new ArrayList<>();
        archive.add(image("2026-12-11", URL_A));
        archive.add(image("2026-12-11", URL_B));

        List<Images> merged = BingFileUtils.mergeByUrl(archive, null);

        assertEquals(2, merged.size());
    }

    @Test
    void mergeByUrl_shouldPreferCleanDescriptionOverCorruptedOne() {
        Images corrupted = new Images("乱码\uFFFD描述", "2026-12-11", URL_A);
        Images clean = new Images("正常描述", "2026-12-11", URL_A);

        List<Images> archive = new ArrayList<>();
        archive.add(corrupted);

        List<Images> merged = BingFileUtils.mergeByUrl(archive, clean);

        assertEquals(1, merged.size());
        assertEquals("正常描述", merged.get(0).getDesc());
    }

    @Test
    void isCorrupted_shouldDetectReplacementCharacter() {
        assertTrue(BingFileUtils.isCorrupted("a\uFFFDb"));
        assertFalse(BingFileUtils.isCorrupted("abc"));
        assertFalse(BingFileUtils.isCorrupted(null));
    }

    @Test
    void writeAndReadBing_shouldRoundTrip(@TempDir Path tempDir) throws Exception {
        RegionConfig config = RegionConfig.of("en-US", tempDir);
        List<Images> images = new ArrayList<>();
        images.add(new Images("今日", "2026-12-11", URL_A));
        images.add(new Images("昨日", "2026-12-10", URL_B));

        BingFileUtils.writeBing(config, images);
        List<Images> read = BingFileUtils.readBing(config);

        assertEquals(2, read.size());
        assertEquals("今日", read.get(0).getDesc());
        assertEquals(URL_A, read.get(0).getUrl());
        assertEquals("昨日", read.get(1).getDesc());
    }

    @Test
    void readBing_shouldSkipMalformedLines(@TempDir Path tempDir) throws Exception {
        RegionConfig config = RegionConfig.of("en-US", tempDir);
        Files.write(config.getBingPath(),
            String.join(System.lineSeparator(), "## Bing Wallpaper", "这不是存档行", "",
                "2026-12-11 | [今日](" + URL_A + ") ").getBytes(java.nio.charset.StandardCharsets.UTF_8));

        List<Images> read = BingFileUtils.readBing(config);

        assertEquals(1, read.size());
        assertEquals("今日", read.get(0).getDesc());
    }

    @Test
    void writeReadmeAndMonthInfo_shouldCreateNestedDirectories(@TempDir Path tempDir) throws Exception {
        RegionConfig config = RegionConfig.of("zh-CN", tempDir);
        List<Images> images = new ArrayList<>();
        images.add(new Images("今日", "2026-12-11", URL_A));

        BingFileUtils.writeReadme(config, images);
        BingFileUtils.writeMonthInfo(config, images);

        assertTrue(Files.exists(tempDir.resolve("zh-cn/README.md")));
        assertTrue(Files.exists(tempDir.resolve("zh-cn/picture/2026-12/README.md")));
    }

    @Test
    void writeReadme_shouldWriteUtf8NotPlatformCharset(@TempDir Path tempDir) throws Exception {
        RegionConfig config = RegionConfig.of("en-US", tempDir);
        List<Images> images = new ArrayList<>();
        images.add(new Images("中文描述", "2026-12-11", URL_A));

        BingFileUtils.writeReadme(config, images);

        byte[] bytes = Files.readAllBytes(config.getReadmePath());
        String content = new String(bytes, java.nio.charset.StandardCharsets.UTF_8);
        assertTrue(content.contains("中文描述"));
    }
}
