package com.wdbyte.bing;

import org.junit.jupiter.api.Test;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

/**
 * {@link Images} 的格式与派生路径测试。
 */
class ImagesTest {

    private static final String URL =
        "https://cn.bing.com/th?id=OHR.Test_EN-US123_UHD.jpg&rf=LaDigue_UHD.jpg&pid=hp&w=3840&h=2160&rs=1&c=4";

    @Test
    void getSimpleUrl_shouldStripQueryParameters() {
        Images images = new Images("desc", "2026-12-11", URL);
        assertEquals("https://cn.bing.com/th?id=OHR.Test_EN-US123_UHD.jpg", images.getSimpleUrl());
    }

    @Test
    void getSimpleUrl_shouldKeepUrlWithoutQuery() {
        Images images = new Images("desc", "2026-12-11", "https://cn.bing.com/th?id=OHR.Test_UHD.jpg");
        assertEquals("https://cn.bing.com/th?id=OHR.Test_UHD.jpg", images.getSimpleUrl());
    }

    @Test
    void getDetailUrlPath_shouldGroupByMonth() {
        assertEquals("day/202612/11.html", new Images("d", "2026-12-11", URL).getDetailUrlPath());
        assertEquals("day/202302/05.html", new Images("d", "2023-02-05", URL).getDetailUrlPath());
    }

    @Test
    void getDetailUrlPath_shouldTolerateIncompleteDate() {
        assertEquals("", new Images("d", null, URL).getDetailUrlPath());
    }

    @Test
    void formatMarkdown_shouldMatchArchiveLineFormat() {
        Images images = new Images("desc", "2026-12-11", URL);
        assertEquals("2026-12-11 | [desc](" + URL + ") ", images.formatMarkdown());
    }

    @Test
    void toString_shouldContainThumbnailAndDownloadLink() {
        String cell = new Images("desc", "2026-12-11", URL).toString();
        assertTrue(cell.contains("https://cn.bing.com/th?id=OHR.Test_EN-US123_UHD.jpg&pid=hp&w=384&h=216&rs=1&c=4"));
        assertTrue(cell.contains("2026-12-11"));
        assertTrue(cell.contains("download 4k"));
    }

    @Test
    void toLarge_shouldContainLargeImageAndDescription() {
        String large = new Images("desc", "2026-12-11", URL).toLarge();
        assertTrue(large.contains("https://cn.bing.com/th?id=OHR.Test_EN-US123_UHD.jpg&w=1000"));
        assertTrue(large.contains("Today: [desc]"));
    }

    @Test
    void nullUrl_shouldNotThrowWhenDerivingPaths() {
        Images images = new Images("desc", "2026-12-11", null);
        assertEquals("", images.getSimpleUrl());
        assertEquals("day/202612/11.html", images.getDetailUrlPath());
        assertFalse(images.getSimpleUrl().contains("null"));
    }
}
