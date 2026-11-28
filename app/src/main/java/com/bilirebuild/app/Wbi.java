package com.bilirebuild.app;

import org.json.JSONObject;

import java.net.URLEncoder;
import java.security.MessageDigest;
import java.util.Map;
import java.util.TreeMap;

/**
 * 公开 Web 接口的 WBI 签名。
 * 客户端先取 nav 接口下发的 img_key / sub_key，按固定置换表重排后取前 32 位作为 mixin key，
 * 再对排序后的参数做 md5(query + mixinKey) 得到 w_rid。
 */
public final class Wbi {

    private static final int[] TAB = {
            46, 47, 18, 2, 53, 8, 23, 32, 15, 50, 10, 31, 58, 3, 45, 35,
            27, 43, 5, 49, 33, 9, 42, 19, 29, 28, 14, 39, 12, 38, 41, 13,
            37, 48, 7, 16, 24, 55, 40, 61, 26, 17, 0, 1, 60, 51, 30, 4,
            22, 25, 54, 21, 56, 59, 6, 63, 57, 62, 11, 36, 20, 34, 44, 52
    };

    private static String mixinKey = null;
    private static long fetchedAt = 0L;

    private Wbi() {
    }

    public static synchronized String sign(Map<String, String> params) throws Exception {
        if (mixinKey == null || System.currentTimeMillis() - fetchedAt > 6 * 3600 * 1000L) {
            refresh();
        }
        TreeMap<String, String> sorted = new TreeMap<>();
        if (params != null) sorted.putAll(params);
        sorted.put("wts", String.valueOf(System.currentTimeMillis() / 1000L));

        StringBuilder query = new StringBuilder();
        for (Map.Entry<String, String> e : sorted.entrySet()) {
            String v = e.getValue() == null ? "" : e.getValue();
            v = v.replaceAll("[!'()*]", "");
            if (query.length() > 0) query.append('&');
            query.append(e.getKey()).append('=').append(URLEncoder.encode(v, "UTF-8").replace("+", "%20"));
        }
        String rid = md5(query + mixinKey);
        return query + "&w_rid=" + rid;
    }

    private static synchronized void refresh() throws Exception {
        JSONObject o = new JSONObject(Net.get("https://api.bilibili.com/x/web-interface/nav"));
        JSONObject data = o.optJSONObject("data");
        if (data == null) throw new IllegalStateException("无法获取签名密钥");
        JSONObject wbi = data.optJSONObject("wbi_img");
        if (wbi == null) throw new IllegalStateException("无法获取签名密钥");
        String img = keyOf(wbi.optString("img_url", ""));
        String sub = keyOf(wbi.optString("sub_url", ""));
        String raw = img + sub;
        if (raw.length() < 64) throw new IllegalStateException("签名密钥异常");
        StringBuilder sb = new StringBuilder();
        for (int idx : TAB) sb.append(raw.charAt(idx));
        mixinKey = sb.substring(0, 32);
        fetchedAt = System.currentTimeMillis();
    }

    private static String keyOf(String url) {
        int slash = url.lastIndexOf('/');
        String name = slash >= 0 ? url.substring(slash + 1) : url;
        int dot = name.indexOf('.');
        return dot > 0 ? name.substring(0, dot) : name;
    }

    public static String md5(String s) throws Exception {
        MessageDigest md = MessageDigest.getInstance("MD5");
        byte[] bytes = md.digest(s.getBytes("UTF-8"));
        StringBuilder sb = new StringBuilder();
        for (byte b : bytes) {
            String h = Integer.toHexString(b & 0xff);
            if (h.length() == 1) sb.append('0');
            sb.append(h);
        }
        return sb.toString();
    }
}