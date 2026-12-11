package com.wdbyte.bing;

import java.util.Objects;

/**
 * 一条必应壁纸记录。
 *
 * @author niujinpeng
 * @date 2021/02/08
 * @link https://github.com/niumoo
 */
public final class Images {

    private static final String THUMB_SUFFIX = "&pid=hp&w=384&h=216&rs=1&c=4";
    private static final String LARGE_SUFFIX = "&w=1000";

    private final String desc;
    private final String date;
    private final String url;

    public Images(String desc, String date, String url) {
        this.desc = desc;
        this.date = date;
        this.url = url;
    }

    /**
     * 列表单元格：缩略图 + 日期 + 4K 下载链接。
     */
    @Override
    public String toString() {
        return String.format("![](%s)%s [download 4k](%s)", getThumbnailUrl(), date, url);
    }

    /**
     * bing-wallpaper.md 中的存档行。
     */
    public String formatMarkdown() {
        return String.format("%s | [%s](%s) ", date, desc, url);
    }

    /**
     * 页面顶部的大图与“今日”描述。
     */
    public String toLarge() {
        return String.format("![](%s)Today: [%s](%s)", getLargeUrl(), desc, url);
    }

    public String getDesc() {
        return desc;
    }

    public String getDate() {
        return date;
    }

    public String getUrl() {
        return url;
    }

    /**
     * 去掉查询参数的干净图片地址。
     */
    public String getSimpleUrl() {
        return url == null ? "" : cutAtQuery(url);
    }

    /**
     * 详情页路径，例如 {@code day/202612/11.html}。
     */
    public String getDetailUrlPath() {
        if (date == null || date.length() < 10) {
            return "";
        }
        String yyyymm = date.replace("-", "").substring(0, 6);
        String dd = date.substring(8, 10);
        return "day/" + yyyymm + "/" + dd + ".html";
    }

    private String getThumbnailUrl() {
        return getSimpleUrl() + THUMB_SUFFIX;
    }

    private String getLargeUrl() {
        return getSimpleUrl() + LARGE_SUFFIX;
    }

    private static String cutAtQuery(String value) {
        int index = value.indexOf('&');
        return index < 0 ? value : value.substring(0, index);
    }

    @Override
    public boolean equals(Object o) {
        if (this == o) {
            return true;
        }
        if (o == null || getClass() != o.getClass()) {
            return false;
        }
        Images images = (Images)o;
        return Objects.equals(desc, images.desc)
            && Objects.equals(date, images.date)
            && Objects.equals(url, images.url);
    }

    @Override
    public int hashCode() {
        return Objects.hash(desc, date, url);
    }
}
