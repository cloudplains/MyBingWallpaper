package com.wdbyte.bing;

import java.io.IOException;
import java.time.LocalDate;
import java.time.format.DateTimeFormatter;
import java.util.List;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;

import com.wdbyte.bing.html.WebSiteGenerator;

/**
 * 抓取必应每日壁纸并更新存档与静态站点。
 *
 * @author niujinpeng
 * @date 2021/02/08
 * @link https://github.com/niumoo
 */
public class Wallpaper {

    /** BING API，%s 为区域。 */
    private static final String BING_API_TEMPLATE = "https://global.bing.com/HPImageArchive.aspx?format=js&idx=0&n=9&pid=hp&FORM=BEHPTB&uhd=1&uhdwidth=3840&uhdheight=2160&setmkt=%s&setlang=en";

    private static final String BING_URL = "https://cn.bing.com";

    /**
     * {"en-US", "zh-CN", "ja-JP", "en-IN", "pt-BR", "fr-FR", "de-DE", "en-CA", "en-GB", "it-IT", "es-ES", "fr-CA"};
     */
    private static final String[] REGIONS = {"en-US", "zh-CN"};

    public static void main(String[] args) throws IOException {
        for (String region : REGIONS) {
            RegionConfig config = RegionConfig.of(region);
            Images latest = fetchLatestImage(region);
            List<Images> images = BingFileUtils.readBing(config);
            images = BingFileUtils.mergeByUrl(images, latest);
            BingFileUtils.writeBing(config, images);
            BingFileUtils.writeReadme(config, images);
            BingFileUtils.writeMonthInfo(config, images);
            new WebSiteGenerator(config).htmlGenerator();
        }
    }

    /**
     * 抓取指定区域的当日壁纸。
     *
     * @param region 区域名
     * @return 当日壁纸记录
     * @throws IOException 请求或解析失败
     */
    private static Images fetchLatestImage(String region) throws IOException {
        String bingApi = String.format(BING_API_TEMPLATE, region);
        String httpContent = HttpUtils.getHttpContent(bingApi);
        JSONObject jsonObject = JSON.parseObject(httpContent);
        JSONArray jsonArray = jsonObject.getJSONArray("images");
        if (jsonArray == null || jsonArray.isEmpty()) {
            throw new IOException("no image returned for region " + region);
        }
        JSONObject image = (JSONObject)jsonArray.get(0);
        // 图片地址
        String url = BING_URL + image.getString("url");
        // 图片时间
        String enddate = image.getString("enddate");
        if (enddate == null) {
            throw new IOException("no enddate returned for region " + region);
        }
        LocalDate localDate = LocalDate.parse(enddate, DateTimeFormatter.BASIC_ISO_DATE);
        String date = localDate.format(DateTimeFormatter.ISO_LOCAL_DATE);
        // 图片版权
        String copyright = image.getString("copyright");
        return new Images(copyright, date, url);
    }
}
