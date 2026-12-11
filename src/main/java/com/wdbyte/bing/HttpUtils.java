package com.wdbyte.bing;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.io.Reader;
import java.net.HttpURLConnection;
import java.net.URL;
import java.nio.charset.StandardCharsets;

/**
 * 网络请求操作工具类。
 *
 * <p>所有响应都按 UTF-8 解码：Bing 接口返回的是 UTF-8 JSON，
 * 使用平台默认字符集在中文 Windows（GBK）上会静默产生乱码。
 *
 * @author niujinpeng
 * @date 2021/02/07 21:25
 */
public final class HttpUtils {

    private static final int CONNECT_TIMEOUT_MS = 10_000;
    private static final int READ_TIMEOUT_MS = 30_000;
    /** 响应体上限，避免异常页面/劫持页面导致内存被撑爆。 */
    private static final int MAX_BODY_CHARS = 1 << 20;
    private static final String USER_AGENT =
        "Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 (KHTML, like Gecko) Chrome/120.0.0.0 Safari/537.36";

    private HttpUtils() {
    }

    /**
     * 打开一个 HTTP 连接，已设置超时与请求头。
     *
     * @param url 请求地址
     * @return 已配置好的连接
     * @throws IOException 连接建立失败
     */
    public static HttpURLConnection open(String url) throws IOException {
        HttpURLConnection connection = (HttpURLConnection)new URL(url).openConnection();
        connection.setConnectTimeout(CONNECT_TIMEOUT_MS);
        connection.setReadTimeout(READ_TIMEOUT_MS);
        connection.setInstanceFollowRedirects(true);
        connection.setRequestProperty("User-Agent", USER_AGENT);
        connection.setRequestProperty("Accept", "application/json,text/html;q=0.9,*/*;q=0.8");
        return connection;
    }

    /**
     * 请求指定 URL 并以 UTF-8 返回响应内容。
     *
     * @param url 请求地址
     * @return 响应正文
     * @throws IOException 请求失败或响应体过大
     */
    public static String getHttpContent(String url) throws IOException {
        HttpURLConnection connection = open(url);
        try {
            int status = connection.getResponseCode();
            if (status < 200 || status >= 300) {
                String errorBody = readUtf8(connection.getErrorStream());
                throw new IOException("HTTP " + status + " for " + url
                    + (errorBody.isEmpty() ? "" : ", body=" + abbreviate(errorBody)));
            }
            return readUtf8(connection.getInputStream());
        } finally {
            connection.disconnect();
        }
    }

    private static String readUtf8(InputStream input) throws IOException {
        if (input == null) {
            return "";
        }
        StringBuilder sb = new StringBuilder();
        char[] buffer = new char[8192];
        try (Reader reader = new InputStreamReader(input, StandardCharsets.UTF_8)) {
            int len;
            while ((len = reader.read(buffer)) != -1) {
                sb.append(buffer, 0, len);
                if (sb.length() > MAX_BODY_CHARS) {
                    throw new IOException("response body exceeds " + MAX_BODY_CHARS + " chars");
                }
            }
        }
        return sb.toString();
    }

    private static String abbreviate(String text) {
        return text.length() <= 200 ? text : text.substring(0, 200) + "...";
    }
}
