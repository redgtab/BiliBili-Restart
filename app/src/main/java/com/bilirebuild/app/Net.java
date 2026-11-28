package com.bilirebuild.app;

import org.json.JSONObject;

import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.InputStream;
import java.net.CookieHandler;
import java.net.CookieManager;
import java.net.CookiePolicy;
import java.net.HttpCookie;
import java.net.HttpURLConnection;
import java.net.URI;
import java.net.URL;
import java.net.URLEncoder;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.TreeMap;

/** 极简 HTTP 层：Cookie 会话、统一请求头、JSON 解析、接口错误封装。 */
public final class Net {

    private static CookieManager cm;
    private static boolean buvidChecked = false;

    private Net() {
    }

    public static class ApiException extends Exception {
        public final int code;

        ApiException(int code, String msg) {
            super(msg == null || msg.isEmpty() ? ("接口返回错误 " + code) : msg);
            this.code = code;
        }
    }

    public static void init() {
        if (cm != null) return;
        cm = new CookieManager(null, CookiePolicy.ACCEPT_ALL);
        CookieHandler.setDefault(cm);
    }

    public static void restore(String cookie) {
        init();
        if (cookie == null || cookie.trim().isEmpty()) return;
        for (String part : cookie.split(";")) {
            String[] kv = part.trim().split("=", 2);
            if (kv.length != 2 || kv[0].isEmpty()) continue;
            addCookie(kv[0], kv[1]);
        }
    }

    public static void clearCookies() {
        init();
        cm.getCookieStore().removeAll();
        buvidChecked = false;
    }

    public static String dumpCookies() {
        init();
        StringBuilder sb = new StringBuilder();
        List<HttpCookie> list = cm.getCookieStore().getCookies();
        for (HttpCookie c : list) {
            if (sb.length() > 0) sb.append("; ");
            sb.append(c.getName()).append('=').append(c.getValue());
        }
        return sb.toString();
    }

    public static boolean isLoggedIn() {
        return dumpCookies().contains("SESSDATA=");
    }

    private static void addCookie(String name, String value) {
        if (value == null || value.isEmpty()) return;
        try {
            HttpCookie c = new HttpCookie(name, value);
            c.setDomain(".bilibili.com");
            c.setPath("/");
            cm.getCookieStore().add(new URI("https://www.bilibili.com"), c);
        } catch (Exception ignore) {
        }
    }

    /** 匿名访问需要一个设备指纹 buvid3，否则部分接口会返回风控错误。 */
    private static synchronized void ensureBuvid() {
        if (buvidChecked) return;
        buvidChecked = true;
        try {
            if (dumpCookies().contains("buvid3=")) return;
            String body = get("https://api.bilibili.com/x/frontend/finger/spi", null);
            JSONObject d = new JSONObject(body).optJSONObject("data");
            if (d == null) return;
            addCookie("buvid3", d.optString("b_3", ""));
            addCookie("buvid4", d.optString("b_4", ""));
        } catch (Exception ignore) {
        }
    }

    public static String get(String url) throws IOException {
        return get(url, null);
    }

    public static String get(String url, Map<String, String> headers) throws IOException {
        init();
        HttpURLConnection conn = open(url, headers);
        int code = conn.getResponseCode();
        InputStream in = code >= 400 ? conn.getErrorStream() : conn.getInputStream();
        String body = readAll(in);
        conn.disconnect();
        return body;
    }

    public static byte[] getBytes(String url) throws IOException {
        init();
        HttpURLConnection conn = open(url, null);
        int code = conn.getResponseCode();
        InputStream in = code >= 400 ? conn.getErrorStream() : conn.getInputStream();
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        if (in != null) {
            byte[] buf = new byte[8192];
            int n;
            while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
            in.close();
        }
        conn.disconnect();
        return bos.toByteArray();
    }

    private static HttpURLConnection open(String url, Map<String, String> headers) throws IOException {
        HttpURLConnection conn = (HttpURLConnection) new URL(url).openConnection();
        conn.setRequestMethod("GET");
        conn.setConnectTimeout(12000);
        conn.setReadTimeout(18000);
        conn.setInstanceFollowRedirects(true);
        conn.setRequestProperty("User-Agent", C.UA);
        conn.setRequestProperty("Referer", C.REFERER);
        conn.setRequestProperty("Accept", "application/json, text/plain, */*");
        conn.setRequestProperty("Accept-Language", "zh-CN,zh;q=0.9");
        conn.setRequestProperty("Origin", "https://www.bilibili.com");
        if (headers != null) {
            for (Map.Entry<String, String> e : headers.entrySet()) {
                conn.setRequestProperty(e.getKey(), e.getValue());
            }
        }
        return conn;
    }

    private static String readAll(InputStream in) throws IOException {
        if (in == null) return "";
        ByteArrayOutputStream bos = new ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
        in.close();
        return new String(bos.toByteArray(), "UTF-8");
    }

    public static JSONObject api(String path, Map<String, String> params, boolean wbi) throws Exception {
        return apiHost(C.API, path, params, wbi);
    }

    public static JSONObject apiHost(String host, String path, Map<String, String> params, boolean wbi)
            throws Exception {
        init();
        ensureBuvid();
        String query = wbi ? Wbi.sign(params) : encodeQuery(params);
        String url = host + path + (query.isEmpty() ? "" : "?" + query);
        JSONObject o = new JSONObject(get(url));
        int code = o.optInt("code", 0);
        if (code != 0) {
            throw new ApiException(code, o.optString("message", ""));
        }
        return o;
    }

    public static JSONObject post(String path, Map<String, String> form) throws Exception {
        init();
        ensureBuvid();
        String body = encodeQuery(form);
        HttpURLConnection conn = (HttpURLConnection) new URL(C.API + path).openConnection();
        conn.setRequestMethod("POST");
        conn.setDoOutput(true);
        conn.setConnectTimeout(12000);
        conn.setReadTimeout(18000);
        conn.setRequestProperty("Content-Type", "application/x-www-form-urlencoded");
        conn.setRequestProperty("User-Agent", C.UA);
        conn.setRequestProperty("Referer", C.REFERER);
        conn.setRequestProperty("Origin", "https://www.bilibili.com");
        java.io.OutputStream os = conn.getOutputStream();
        os.write(body.getBytes("UTF-8"));
        os.flush();
        os.close();
        int code = conn.getResponseCode();
        InputStream in = code >= 400 ? conn.getErrorStream() : conn.getInputStream();
        String resp = readAll(in);
        conn.disconnect();
        JSONObject o = new JSONObject(resp);
        int rc = o.optInt("code", 0);
        if (rc != 0) throw new ApiException(rc, o.optString("message", ""));
        return o;
    }

    public static String encodeQuery(Map<String, String> params) {
        if (params == null || params.isEmpty()) return "";
        StringBuilder sb = new StringBuilder();
        for (Map.Entry<String, String> e : new TreeMap<>(params).entrySet()) {
            if (sb.length() > 0) sb.append('&');
            sb.append(enc(e.getKey())).append('=').append(enc(e.getValue()));
        }
        return sb.toString();
    }

    public static String enc(String v) {
        try {
            return URLEncoder.encode(v == null ? "" : v, "UTF-8").replace("+", "%20");
        } catch (Exception e) {
            return "";
        }
    }

    public static Map<String, String> params(Object... kv) {
        Map<String, String> m = new LinkedHashMap<>();
        for (int i = 0; i + 1 < kv.length; i += 2) {
            m.put(String.valueOf(kv[i]), String.valueOf(kv[i + 1]));
        }
        return m;
    }
}
