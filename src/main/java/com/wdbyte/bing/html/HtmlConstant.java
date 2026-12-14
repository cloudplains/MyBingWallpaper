package com.wdbyte.bing.html;

import com.wdbyte.bing.Images;

/**
 * HTML 模板占位符与片段生成。
 *
 * @author niulang
 * @date 2022/08/18
 */
public final class HtmlConstant {

    private HtmlConstant() {
    }

    /**
     * 侧边栏目录的归档菜单
     */
    public static final class Sidebar {
        public static final String VAR_SIDABAR = "${sidabar}";
        public static final String VAR_SIDABAR_NOW_COLOR = "w3-green";
        public static final String VAR_SIDABAR_COLOR = "w3-hover-green";
        /**
         * <a href="#" onclick="w3_close()" class="w3-bar-item w3-button w3-hover-text-green w3-large">2022-08</a>
         */
        private static final String SIDABAR_MENU = "<a href=\"${sidabar_href_url}\" onclick=\"w3_close()\" class=\"w3-bar-item w3-button w3-hover-green w3-large\">${sidabar_href_title}</a>";

        public static String getSidabarMenuList(String hrefUrl, String hrefTitle) {
            String result = SIDABAR_MENU.replace("${sidabar_href_url}", hrefUrl);
            return result.replace("${sidabar_href_title}", hrefTitle);
        }
    }

    /**
     * 头部图片
     */
    public static final class Head {
        public static final String HEAD_IMG_URL = "${head_img_url}";
        public static final String HEAD_IMG_FULL_URL = "${head_img_full_url}";
        public static final String HEAD_IMG_DESC = "${head_img_desc}";
        public static final String HEAD_TITLE = "${head_title}";
    }

    /**
     * 图片列表
     */
    public static final class ImgCard {
        public static final String VAR_IMG_CARD_LIST = "${img_card_list}";
        private static final String VAR_IMG_DETAIL_URL = "${img_detail_url}";
        private static final String VAR_IMG_CRARD_REGION = "${img_card_region}";
        private static final String VAR_IMG_CARD_DESC = "${img_card_desc}";

        private static final String VAR_IMG_CARD_DOWNLOAD_URL_PREVIEW = "${img_card_download_url_preview}";
        private static final String VAR_IMG_CARD_DOWNLOAD_URL = "${img_card_download_url}";
        private static final String VAR_IMG_CARD_DATE = "${img_card_date}";
        private static final String IMG_CARD = ""
            + "<div class=\"thumb\">\n"
            + "  <img class=\"thumb-img\" src=\"${img_card_download_url_preview}&pid=hp&w=384&h=216&rs=1&c=4\""
            + " data-full=\"${img_card_download_url}\" data-date=\"${img_card_date}\" data-desc=\"${img_card_desc}\""
            + " alt=\"${img_card_date}\" loading=\"lazy\" onclick=\"openLightbox(this)\">\n"
            + "  <p class=\"thumb-meta\"><a href=\"${img_detail_url}\">${img_card_date}</a>"
            + " <a href=\"${img_card_download_url}\" target=\"_blank\">Download 4k</a> "
            + "<button class=\"like-button img-btn\" onclick=\"updateLove('${img_card_region}','${img_card_date}')\">喜欢</button></p>\n"
            + "</div>";

        public static String getImgCard(Images bingImage, String regionKey) {
            // 顺序有讲究：先替换更长的 preview 占位符，否则会把 download_url 截断
            String result = IMG_CARD.replace(VAR_IMG_CARD_DOWNLOAD_URL_PREVIEW, bingImage.getSimpleUrl());
            result = result.replace(VAR_IMG_CARD_DOWNLOAD_URL, bingImage.getUrl());
            result = result.replace(VAR_IMG_DETAIL_URL, bingImage.getDetailUrlPath());
            result = result.replace(VAR_IMG_CARD_DATE, bingImage.getDate());
            result = result.replace(VAR_IMG_CARD_DESC, escapeHtml(bingImage.getDesc()));
            result = result.replace(VAR_IMG_CRARD_REGION, regionKey);
            return result;
        }

        private static String escapeHtml(String value) {
            if (value == null) {
                return "";
            }
            return value.replace("&", "&amp;").replace("<", "&lt;")
                .replace(">", "&gt;").replace("\"", "&quot;");
        }
    }

    /**
     * 底部归档
     */
    public static final class MonthHistory {
        public static final String VAR_MONTH_HISTORY = "${month_history}";
        private static final String VAR_MONTH_HISTORY_HREF_URL = "${month_href_url}";
        private static final String VAR_MONTH_HISTORY_HREF_TITLE = "${month_href_title}";
        /** 与 README 的“历史归档”保持一致：纯文字链接，分隔符和换行由 replaceMonthHistory 控制。 */
        private static final String MONTH_HISTORY_HREF = "<a href=\"${month_href_url}\">${month_href_title}</a>";

        public static String getMonthHistory(String url, String title) {
            String result = MONTH_HISTORY_HREF.replace(VAR_MONTH_HISTORY_HREF_URL, url);
            return result.replace(VAR_MONTH_HISTORY_HREF_TITLE, title);
        }
    }

    /**
     * 详情页
     */
    public static final class ImgDetail {
        public static final String HEAD_TITLE = "${TITLE}";
        public static final String IMG_URL = "${IMG_URL}";
        public static final String IMG_DATE = "${IMG_DATE}";
        public static final String IMG_DESC = "${IMG_DESC}";
    }
}
