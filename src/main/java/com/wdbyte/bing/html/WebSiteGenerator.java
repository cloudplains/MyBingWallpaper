package com.wdbyte.bing.html;

import java.io.IOException;
import java.util.HashMap;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.stream.Collectors;

import com.alibaba.fastjson.JSON;
import com.alibaba.fastjson.JSONArray;
import com.alibaba.fastjson.JSONObject;
import com.alibaba.fastjson2.JSONWriter.Feature;

import com.wdbyte.bing.BingFileUtils;
import com.wdbyte.bing.Images;
import com.wdbyte.bing.RegionConfig;
import com.wdbyte.bing.html.HtmlConstant.Head;
import com.wdbyte.bing.html.HtmlConstant.ImgCard;
import com.wdbyte.bing.html.HtmlConstant.ImgDetail;
import com.wdbyte.bing.html.HtmlConstant.MonthHistory;
import com.wdbyte.bing.html.HtmlConstant.Sidebar;

/**
 * 根据存档生成静态站点（首页 / 今日 / 月度 / 详情 / images.json）。
 *
 * @author niulang
 * @date 2022/07/31
 */
public class WebSiteGenerator {

    private final RegionConfig config;
    private final HtmlFileUtils htmlFileUtils;

    public WebSiteGenerator(RegionConfig config) {
        this.config = config;
        this.htmlFileUtils = new HtmlFileUtils(config);
    }

    public static void main(String[] args) throws IOException {
        new WebSiteGenerator(RegionConfig.EN_US).htmlGenerator();
    }

    public void htmlGenerator() throws IOException {
        List<Images> bingImages = BingFileUtils.readBing(config);
        bingImages = bingImages.stream().filter(img -> img.getUrl() != null).collect(Collectors.toList());
        if (bingImages.isEmpty()) {
            return;
        }
        Map<String, List<Images>> monthMap = BingFileUtils.convertImgListToMonthMap(bingImages);
        htmlGeneratorIndex(bingImages, monthMap);
        htmlGeneratorToday(bingImages);
        htmlGeneratorMonth(monthMap);
        htmlGeneratorImgDetail(bingImages);
        htmlGeneratorImgJson(bingImages);
    }

    private void htmlGeneratorToday(List<Images> bingImages) throws IOException {
        Images latest = bingImages.get(0);
        String fileName = String.format("%s_%s.jpg", config.getRegionKey(), latest.getDate());
        com.alibaba.fastjson2.JSONObject jsonObject = new com.alibaba.fastjson2.JSONObject();
        jsonObject.put("file_name", fileName);
        jsonObject.put("url", latest.getUrl());
        jsonObject.put("date", latest.getDate());
        jsonObject.put("region", config.getRegionKey());
        jsonObject.put("desc", latest.getDesc());
        htmlFileUtils.writeToday(jsonObject.toString(Feature.PrettyFormat));
    }

    public void htmlGeneratorIndex(List<Images> bingImages, Map<String, List<Images>> monthMap) throws IOException {
        String templateFile = htmlFileUtils.readIndexTemplateFile();
        // 替换头部图片和描述
        String indexHtml = replaceHead(templateFile, bingImages.get(0), null);
        // 替换侧边目录
        indexHtml = replaceSidebar(indexHtml, monthMap, null);
        // 替换图片列表
        indexHtml = replaceImgList(indexHtml, bingImages.size() > 30 ? bingImages.subList(0, 30) : bingImages);
        // 替换底部月度历史
        indexHtml = replaceMonthHistory(indexHtml, monthMap);
        // 写到文件
        htmlFileUtils.writeIndexHtml(indexHtml);
    }

    public void htmlGeneratorImgDetail(List<Images> bingImages) throws IOException {
        String templateFile = htmlFileUtils.readDetailTemplateFile();
        for (Images bingImage : bingImages) {
            String detailHtml = templateFile.replace(ImgDetail.HEAD_TITLE, bingImage.getDesc());
            detailHtml = detailHtml.replace(ImgDetail.IMG_URL, bingImage.getSimpleUrl());
            detailHtml = detailHtml.replace(ImgDetail.IMG_DATE, bingImage.getDate());
            detailHtml = detailHtml.replace(ImgDetail.IMG_DESC, bingImage.getDesc());
            // 写到文件
            htmlFileUtils.writeDetailHtml(detailHtml, bingImage.getDetailUrlPath());
        }
    }

    /**
     * 把本次存档合并进 docs/images.json。
     *
     * <p>以 date + region + url 为键去重，并优先保留没有被乱码（U+FFFD）污染的描述，
     * 避免历史上因字符集问题产生的重复条目继续累积。
     *
     * @param imagesList 本次存档
     * @throws IOException 读写失败
     */
    public void htmlGeneratorImgJson(List<Images> imagesList) throws IOException {
        JSONArray imagesJsonArray = JSON.parseArray(htmlFileUtils.readImagesJson());
        if (imagesJsonArray == null) {
            imagesJsonArray = new JSONArray();
        }
        Map<String, JSONObject> merged = new LinkedHashMap<>();
        for (Object item : imagesJsonArray) {
            JSONObject jsonObject = (JSONObject)item;
            String key = imageKey(jsonObject);
            JSONObject exists = merged.get(key);
            if (exists == null || isCorrupted(exists) && !isCorrupted(jsonObject)) {
                merged.put(key, jsonObject);
            }
        }
        for (Images images : imagesList) {
            JSONObject jsonObject = toJsonObject(images);
            String key = imageKey(jsonObject);
            JSONObject exists = merged.get(key);
            if (exists == null || isCorrupted(exists) && !isCorrupted(jsonObject)) {
                merged.put(key, jsonObject);
            }
        }
        JSONArray result = new JSONArray();
        result.addAll(merged.values());
        htmlFileUtils.writeImagesJson(JSON.toJSONString(result));
    }

    public void htmlGeneratorMonth(Map<String, List<Images>> monthMap) throws IOException {
        for (Map.Entry<String, List<Images>> entry : monthMap.entrySet()) {
            String month = entry.getKey();
            List<Images> bingImages = entry.getValue();
            String templateFile = htmlFileUtils.readIndexTemplateFile();
            // 替换头部图片和描述
            String html = replaceHead(templateFile, bingImages.get(0), month);
            // 替换侧边目录
            html = replaceSidebar(html, monthMap, month);
            // 替换图片列表
            html = replaceImgList(html, bingImages);
            // 替换底部月度历史
            html = replaceMonthHistory(html, monthMap);
            // 写到文件
            htmlFileUtils.writeMonthHtml(month, html);
        }
    }

    public String replaceSidebar(String html, Map<String, List<Images>> monthMap, String nowMonth) {
        StringBuilder sidebar = new StringBuilder();
        for (String month : monthMap.keySet()) {
            String sidabarMenu = Sidebar.getSidabarMenuList(month + ".html", month);
            if (month.equals(nowMonth)) {
                sidabarMenu = sidabarMenu.replace(Sidebar.VAR_SIDABAR_COLOR, Sidebar.VAR_SIDABAR_NOW_COLOR);
            }
            sidebar.append(sidabarMenu);
        }
        return html.replace(Sidebar.VAR_SIDABAR, sidebar.toString());
    }

    /**
     * 更新头部大图和描述
     *
     * @param html    模板
     * @param images  头图记录
     * @param month   月份页标题，null 表示首页
     * @return 替换后的页面
     */
    public String replaceHead(String html, Images images, String month) {
        html = html.replace(Head.HEAD_IMG_URL, images.getSimpleUrl());
        html = html.replace(Head.HEAD_IMG_FULL_URL, images.getUrl());
        html = html.replace(Head.HEAD_IMG_DESC, images.getDesc());
        if (month != null) {
            html = html.replace(Head.HEAD_TITLE, "Bing Wallpaper(" + month + ")");
        } else {
            html = html.replace(Head.HEAD_TITLE, "Bing Wallpaper");
        }
        return html;
    }

    public String replaceImgList(String html, List<Images> bingImages) {
        StringBuilder imgList = new StringBuilder();
        for (Images bingImage : bingImages) {
            imgList.append(ImgCard.getImgCard(bingImage, config.getRegionKey()));
        }
        return html.replace(ImgCard.VAR_IMG_CARD_LIST, imgList.toString());
    }

    /**
     * 替换底部的月度历史链接
     *
     * @param html     模板
     * @param monthMap 月度归档
     * @return 替换后的页面
     */
    public String replaceMonthHistory(String html, Map<String, List<Images>> monthMap) {
        StringBuilder monthHistory = new StringBuilder();
        int index = 0;
        for (String month : monthMap.keySet()) {
            if (index > 0 && index % 8 != 0) {
                monthHistory.append(" | ");
            }
            monthHistory.append(MonthHistory.getMonthHistory(month + ".html", month));
            index++;
            // 与 README 一致：每行 8 个月份
            if (index % 8 == 0) {
                monthHistory.append("<br>");
            }
        }
        return html.replace(MonthHistory.VAR_MONTH_HISTORY, monthHistory.toString());
    }

    private JSONObject toJsonObject(Images images) {
        Map<String, Object> fields = new HashMap<>(8);
        fields.put("date", images.getDate());
        fields.put("desc", images.getDesc());
        fields.put("url", images.getSimpleUrl());
        fields.put("region", config.getRegionKey());
        return new JSONObject(fields);
    }

    private static String imageKey(JSONObject jsonObject) {
        return jsonObject.getString("date") + "|" + jsonObject.getString("region") + "|" + jsonObject.getString("url");
    }

    private static boolean isCorrupted(JSONObject jsonObject) {
        return BingFileUtils.isCorrupted(jsonObject.getString("desc"));
    }
}
