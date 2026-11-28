package com.bilirebuild.app;

import org.json.JSONObject;

/** 轻量数据模型。 */
public final class Models {

    private Models() {
    }

    public static class Video {
        public String bvid = "";
        public String title = "";
        public String cover = "";
        public String up = "";
        public long play = 0;
        public long danmaku = 0;
        public int duration = 0;
        public String desc = "";

        public static Video from(JSONObject o) {
            Video v = new Video();
            if (o == null) return v;
            v.bvid = o.optString("bvid", "");
            v.title = o.optString("title", "");
            v.cover = C.fix(o.optString("pic", o.optString("cover", "")));
            JSONObject owner = o.optJSONObject("owner");
            if (owner == null) owner = o.optJSONObject("author");
            v.up = owner == null ? "" : owner.optString("name", "");
            JSONObject stat = o.optJSONObject("stat");
            if (stat != null) {
                v.play = stat.optLong("view", stat.optLong("play", 0));
                v.danmaku = stat.optLong("danmaku", 0);
            }
            v.duration = dur(o.opt("duration"));
            v.desc = o.optString("desc", "");
            return v;
        }

        public static int dur(Object o) {
            if (o == null) return 0;
            if (o instanceof Number) return ((Number) o).intValue();
            String s = String.valueOf(o);
            if (s.contains(":")) {
                String[] p = s.split(":");
                int total = 0;
                for (String x : p) {
                    try {
                        total = total * 60 + Integer.parseInt(x.trim());
                    } catch (Exception ignore) {
                    }
                }
                return total;
            }
            try {
                return Integer.parseInt(s);
            } catch (Exception e) {
                return 0;
            }
        }
    }

    public static class Comment {
        public String uname = "";
        public String avatar = "";
        public String message = "";
        public long like = 0;
        public long ctime = 0;
        public int subCount = 0;
    }

    public static class LiveRoom {
        public long roomId = 0;
        public String title = "";
        public String cover = "";
        public String uname = "";
        public String area = "";
        public long online = 0;
    }

    public static class Dynamic {
        public String uname = "";
        public String avatar = "";
        public long pubTime = 0;
        public String text = "";
        public String image = "";
        public String title = "";
        public long like = 0;
        public long comment = 0;
        public long forward = 0;
    }

    public static class Msg {
        public String uname = "";
        public String avatar = "";
        public String text = "";
        public String title = "";
        public long time = 0;
    }
}
