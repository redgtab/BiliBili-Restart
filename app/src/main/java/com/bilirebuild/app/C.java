package com.bilirebuild.app;

/** 全局常量与通用小工具。 */
public final class C {

    public static final String UA = "Mozilla/5.0 (Linux; Android 14; Pixel 8) AppleWebKit/537.36 "
            + "(KHTML, like Gecko) Chrome/126.0.0.0 Mobile Safari/537.36";
    public static final String REFERER = "https://www.bilibili.com/";
    public static final String API = "https://api.bilibili.com";
    public static final String LIVE_API = "https://api.live.bilibili.com";

    public static final int PINK = 0xFFFB7299;
    public static final int BG = 0xFF121212;
    public static final int CARD = 0xFF1B1B1F;
    public static final int CARD2 = 0xFF26262B;
    public static final int TEXT = 0xFFEDEDED;
    public static final int SUB = 0xFF8A8A8E;
    public static final int LINE = 0xFF2C2C30;

    private C() {
    }

    /** 统一把 http 转为 https。 */
    public static String fix(String url) {
        if (url == null) return "";
        if (url.startsWith("//")) return "https:" + url;
        if (url.startsWith("http://")) return "https://" + url.substring(7);
        return url;
    }
}
