package com.bilirebuild.app;

import android.content.Context;
import android.content.SharedPreferences;

/** 本地配置与登录态持久化。 */
public final class Session {

    private static SharedPreferences sp;

    private Session() {
    }

    public static void init(Context ctx) {
        if (sp == null) {
            sp = ctx.getApplicationContext().getSharedPreferences("bili_rebuild", Context.MODE_PRIVATE);
        }
    }

    public static String get(String key, String def) {
        return sp == null ? def : sp.getString(key, def);
    }

    public static void put(String key, String value) {
        if (sp != null) sp.edit().putString(key, value).apply();
    }

    public static int getInt(String key, int def) {
        return sp == null ? def : sp.getInt(key, def);
    }

    public static void putInt(String key, int value) {
        if (sp != null) sp.edit().putInt(key, value).apply();
    }

    public static boolean getBool(String key, boolean def) {
        return sp == null ? def : sp.getBoolean(key, def);
    }

    public static void putBool(String key, boolean value) {
        if (sp != null) sp.edit().putBoolean(key, value).apply();
    }

    public static void saveLogin(String cookie, long mid, String name, String face, int level) {
        if (sp == null) return;
        sp.edit()
                .putString("cookie", cookie)
                .putString("uname", name)
                .putString("face", face)
                .putLong("mid", mid)
                .putInt("level", level)
                .apply();
    }

    public static void clearLogin() {
        if (sp == null) return;
        sp.edit().remove("cookie").remove("uname").remove("face").remove("mid").remove("level").apply();
    }

    public static String cookie() {
        return get("cookie", "");
    }

    public static String uname() {
        return get("uname", "");
    }

    public static String face() {
        return get("face", "");
    }
}
