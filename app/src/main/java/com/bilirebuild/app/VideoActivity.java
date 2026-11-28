package com.bilirebuild.app;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.VideoView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

/** 视频详情：播放器 + 弹幕 + 简介 + 评论 + 相关推荐。 */
public class VideoActivity extends Activity {

    private String bvid = "";
    private long aid = 0;
    private long cid = 0;
    private String title = "";
    private String coverUrl = "";
    private int qn = 64;

    private VideoView player;
    private DanmakuView danmaku;
    private LinearLayout body;
    private TextView titleBar;
    private TextView timeNow;
    private TextView timeTotal;
    private SeekBar seekBar;
    private boolean seeking = false;
    private boolean danmakuOn = true;
    private final Handler ui = new Handler(Looper.getMainLooper());

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Net.init();
        Session.init(this);
        ImageLoader.init(this);
        Net.restore(Session.cookie());

        bvid = getIntent().getStringExtra("bvid");
        if (bvid == null) bvid = "";
        title = getIntent().getStringExtra("title");
        if (title == null) title = "";
        coverUrl = getIntent().getStringExtra("cover");
        if (coverUrl == null) coverUrl = "";
        qn = Session.getInt("qn", 64);

        LinearLayout root = Ui.vbox(this);
        root.setBackgroundColor(C.BG);

        Ui.AspectFrame box = new Ui.AspectFrame(this);
        box.setRatio(16f / 9f);
        box.setBackgroundColor(Color.BLACK);

        player = new VideoView(this);
        box.addView(player, Ui.fMatch());

        danmaku = new DanmakuView(this);
        danmaku.setClickable(false);
        box.addView(danmaku, Ui.fMatch());

        LinearLayout overlay = Ui.hbox(this);
        overlay.setPadding(Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 8));
        TextView back = Ui.text(this, "‹", 24, 0xFFFFFFFF);
        back.setShadowLayer(3, 1, 1, 0xFF000000);
        back.setPadding(Ui.dp(this, 8), 0, Ui.dp(this, 8), 0);
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        overlay.addView(back);
        titleBar = Ui.text(this, title, 12.5f, 0xFFFFFFFF);
        titleBar.setShadowLayer(3, 1, 1, 0xFF000000);
        titleBar.setMaxLines(1);
        titleBar.setEllipsize(TextUtils.TruncateAt.END);
        overlay.addView(titleBar, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        final TextView dmBtn = Ui.text(this, "弹幕开", 11.5f, 0xFFFFFFFF);
        dmBtn.setBackground(Ui.round(0x66000000, Ui.dp(this, 10)));
        dmBtn.setPadding(Ui.dp(this, 8), Ui.dp(this, 3), Ui.dp(this, 8), Ui.dp(this, 3));
        dmBtn.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                danmakuOn = !danmakuOn;
                danmaku.setVisibility(danmakuOn ? View.VISIBLE : View.GONE);
                dmBtn.setText(danmakuOn ? "弹幕开" : "弹幕关");
            }
        });
        overlay.addView(dmBtn);
        box.addView(overlay, Ui.fWrapTop());
        root.addView(box, Ui.lpMatch());

        LinearLayout bar = Ui.hbox(this);
        bar.setPadding(Ui.dp(this, 12), Ui.dp(this, 4), Ui.dp(this, 12), Ui.dp(this, 4));
        timeNow = Ui.text(this, "00:00", 10.5f, C.SUB);
        bar.addView(timeNow);
        seekBar = new SeekBar(this);
        LinearLayout.LayoutParams sbp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        sbp.leftMargin = Ui.dp(this, 8);
        sbp.rightMargin = Ui.dp(this, 8);
        bar.addView(seekBar, sbp);
        timeTotal = Ui.text(this, "00:00", 10.5f, C.SUB);
        bar.addView(timeTotal);
        root.addView(bar, Ui.lpMatch());

        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar sb, int progress, boolean fromUser) {
                if (fromUser) timeNow.setText(Ui.fmtDur(progress / 1000));
            }

            @Override
            public void onStartTrackingTouch(SeekBar sb) {
                seeking = true;
            }

            @Override
            public void onStopTrackingTouch(SeekBar sb) {
                seeking = false;
                player.seekTo(sb.getProgress());
                danmaku.seekTo(sb.getProgress());
            }
        });

        ScrollView sc = new ScrollView(this);
        sc.setVerticalScrollBarEnabled(false);
        body = Ui.vbox(this);
        sc.addView(body, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        root.addView(sc, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        setContentView(root);
        showLoading();
        loadDetail();
    }

    private void showLoading() {
        body.removeAllViews();
        body.addView(Cards.tip(this, "正在加载视频信息…"), Ui.lpMatch());
    }

    private void loadDetail() {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    JSONObject d = Net.api("/x/web-interface/view",
                            Net.params("bvid", bvid), false).getJSONObject("data");
                    aid = d.optLong("aid", 0);
                    JSONArray pages = d.optJSONArray("pages");
                    if (pages != null && pages.length() > 0) {
                        cid = pages.getJSONObject(0).optLong("cid", 0);
                    }
                    if (cid == 0) cid = d.optLong("cid", 0);
                    final String vTitle = d.optString("title", title);
                    final String desc = d.optString("desc", "");
                    JSONObject owner = d.optJSONObject("owner");
                    final String upName = owner == null ? "" : owner.optString("name", "");
                    final String upFace = owner == null ? "" : C.fix(owner.optString("face", ""));
                    final long play = d.optJSONObject("stat") == null ? 0
                            : d.optJSONObject("stat").optLong("view", 0);
                    final long dms = d.optJSONObject("stat") == null ? 0
                            : d.optJSONObject("stat").optLong("danmaku", 0);
                    final long like = d.optJSONObject("stat") == null ? 0
                            : d.optJSONObject("stat").optLong("like", 0);
                    final long coin = d.optJSONObject("stat") == null ? 0
                            : d.optJSONObject("stat").optLong("coin", 0);
                    final long fav = d.optJSONObject("stat") == null ? 0
                            : d.optJSONObject("stat").optLong("favorite", 0);
                    final long share = d.optJSONObject("stat") == null ? 0
                            : d.optJSONObject("stat").optLong("share", 0);
                    final String t = vTitle;
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            title = t;
                            titleBar.setText(t);
                            renderInfo(t, desc, upName, upFace, play, dms, like, coin, fav, share);
                        }
                    });
                    loadComments();
                    loadRelated();
                    loadPlayUrl();
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            body.removeAllViews();
                            body.addView(Cards.tip(VideoActivity.this,
                                    "视频信息加载失败：" + e.getMessage()), Ui.lpMatch());
                        }
                    });
                }
            }
        }).start();
    }

    private void renderInfo(String t, String desc, String upName, String upFace, long play,
                            long dms, long like, long coin, long fav, long share) {
        body.removeAllViews();

        TextView titleTv = Ui.bold(this, t, 16, C.TEXT);
        titleTv.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 4));
        body.addView(titleTv, Ui.lpMatch());

        TextView meta = Ui.text(this, Ui.fmt(play) + " 播放 · " + Ui.fmt(dms) + " 弹幕", 11.5f, C.SUB);
        meta.setPadding(Ui.dp(this, 14), 0, Ui.dp(this, 14), Ui.dp(this, 10));
        body.addView(meta, Ui.lpMatch());

        // UP 主行
        LinearLayout upRow = Ui.hbox(this);
        upRow.setPadding(Ui.dp(this, 14), Ui.dp(this, 8), Ui.dp(this, 14), Ui.dp(this, 8));
        ImageView face = new ImageView(this);
        Ui.clipRounded(face, Ui.dp(this, 20));
        face.setScaleType(ImageView.ScaleType.CENTER_CROP);
        ImageLoader.load(face, upFace, Ui.dp(this, 20));
        upRow.addView(face, new LinearLayout.LayoutParams(Ui.dp(this, 40), Ui.dp(this, 40)));
        LinearLayout upCol = Ui.vbox(this);
        LinearLayout.LayoutParams up = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        up.leftMargin = Ui.dp(this, 10);
        upRow.addView(upCol, up);
        upCol.addView(Ui.text(this, upName, 13.5f, C.TEXT));
        upCol.addView(Ui.text(this, "UP主", 11, C.SUB));
        TextView follow = Ui.text(this, "关注", 12, C.PINK);
        follow.setBackground(Ui.roundStroke(0x00000000, Ui.dp(this, 13), C.PINK, Ui.dp(this, 1)));
        follow.setPadding(Ui.dp(this, 12), Ui.dp(this, 4), Ui.dp(this, 12), Ui.dp(this, 4));
        follow.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                toast("关注功能需要登录后开放");
            }
        });
        upRow.addView(follow);
        body.addView(upRow, Ui.lpMatch());

        // 互动数据
        LinearLayout acts = Ui.hbox(this);
        acts.setPadding(Ui.dp(this, 6), Ui.dp(this, 6), Ui.dp(this, 6), Ui.dp(this, 10));
        acts.addView(action("点赞", like, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                doLike();
            }
        }), new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        acts.addView(action("投币", coin, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                toast("投币需要 App 签名，当前版本未接入");
            }
        }), new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        acts.addView(action("收藏", fav, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                toast("收藏需要选择收藏夹，当前版本未接入");
            }
        }), new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        acts.addView(action("分享", share, new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                shareVideo();
            }
        }), new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        body.addView(acts, Ui.lpMatch());

        // 简介
        if (!TextUtils.isEmpty(desc)) {
            TextView d = Ui.text(this, desc, 12.5f, C.SUB);
            d.setPadding(Ui.dp(this, 14), Ui.dp(this, 6), Ui.dp(this, 14), Ui.dp(this, 12));
            d.setMaxLines(4);
            d.setEllipsize(TextUtils.TruncateAt.END);
            final TextView dd = d;
            d.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    dd.setMaxLines(dd.getMaxLines() == 4 ? 40 : 4);
                }
            });
            body.addView(d, Ui.lpMatch());
        }

        body.addView(Ui.divider(this), Ui.lpMatch());

        LinearLayout commentBox = Ui.vbox(this);
        body.addView(commentBox, Ui.lpMatch());
        commentBox.setTag("comments");

        body.addView(Cards.sectionTitle(this, "相关推荐"), Ui.lpMatch());
        LinearLayout relatedBox = Ui.vbox(this);
        relatedBox.setTag("related");
        body.addView(relatedBox, Ui.lpMatch());
    }

    private View action(String name, long count, View.OnClickListener l) {
        LinearLayout box = Ui.vbox(this);
        box.setGravity(Gravity.CENTER);
        TextView t = Ui.text(this, name, 12, C.TEXT);
        t.setGravity(Gravity.CENTER);
        box.addView(t);
        TextView c = Ui.text(this, Ui.fmt(count), 10.5f, C.SUB);
        c.setGravity(Gravity.CENTER);
        box.addView(c);
        box.setOnClickListener(l);
        return box;
    }

    private void shareVideo() {
        Intent i = new Intent(Intent.ACTION_SEND);
        i.setType("text/plain");
        i.putExtra(Intent.EXTRA_TEXT, title + "\nhttps://www.bilibili.com/video/" + bvid);
        startActivity(Intent.createChooser(i, "分享视频"));
    }

    private void doLike() {
        if (!Net.isLoggedIn()) {
            toast("请先在“我的”里扫码登录");
            return;
        }
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    String csrf = cookieValue("bili_jct");
                    Map<String, String> form = Net.params("aid", aid, "like", "1", "csrf", csrf);
                    Net.post("/x/web-interface/archive/like", form);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            toast("已点赞");
                        }
                    });
                } catch (final Exception e) {
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            toast("点赞失败：" + e.getMessage());
                        }
                    });
                }
            }
        }).start();
    }

    private String cookieValue(String key) {
        String all = Net.dumpCookies();
        for (String p : all.split(";")) {
            String[] kv = p.trim().split("=", 2);
            if (kv.length == 2 && kv[0].equals(key)) return kv[1];
        }
        return "";
    }

    private void loadPlayUrl() {
        new Thread(new Runnable() {
            @Override
            public void run() {
                String url = null;
                String err = null;
                try {
                    Map<String, String> p = Net.params("bvid", bvid, "cid", cid, "qn", qn,
                            "fnval", "1", "fnver", "0", "fourk", "1");
                    JSONObject d = Net.api("/x/player/wbi/playurl", p, true).optJSONObject("data");
                    url = firstDurl(d);
                    if (url == null) {
                        JSONObject d2 = Net.api("/x/player/playurl", p, false).optJSONObject("data");
                        url = firstDurl(d2);
                    }
                } catch (Exception e) {
                    err = e.getMessage();
                }
                final String fu = url;
                final String fe = err;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (fu == null) {
                            toast("清晰度受限或取流失败" + (fe == null ? "" : "：" + fe));
                            return;
                        }
                        Map<String, String> headers = new HashMap<>();
                        headers.put("Referer", "https://www.bilibili.com/");
                        headers.put("User-Agent", C.UA);
                        player.setVideoURI(Uri.parse(fu), headers);
                        player.setOnPreparedListener(new android.media.MediaPlayer.OnPreparedListener() {
                            @Override
                            public void onPrepared(android.media.MediaPlayer mp) {
                                mp.setLooping(false);
                                int dur = player.getDuration();
                                seekBar.setMax(dur);
                                timeTotal.setText(Ui.fmtDur(dur / 1000));
                                player.start();
                                danmaku.start();
                                startProgressLoop();
                            }
                        });
                        player.setOnErrorListener(new android.media.MediaPlayer.OnErrorListener() {
                            @Override
                            public boolean onError(android.media.MediaPlayer mp, int what, int extra) {
                                toast("播放失败，可能是该清晰度需要登录或版权限制");
                                return true;
                            }
                        });
                        loadDanmaku();
                    }
                });
            }
        }).start();
    }

    private String firstDurl(JSONObject d) {
        if (d == null) return null;
        JSONArray arr = d.optJSONArray("durl");
        if (arr == null || arr.length() == 0) return null;
        return arr.optJSONObject(0).optString("url", null);
    }

    private void startProgressLoop() {
        ui.postDelayed(new Runnable() {
            @Override
            public void run() {
                if (player == null) return;
                try {
                    if (player.isPlaying() && !seeking) {
                        int pos = player.getCurrentPosition();
                        seekBar.setProgress(pos);
                        timeNow.setText(Ui.fmtDur(pos / 1000));
                    }
                } catch (Exception ignore) {
                }
                ui.postDelayed(this, 500);
            }
        }, 500);
    }

    private void loadDanmaku() {
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    byte[] raw = Net.getBytes("https://api.bilibili.com/x/v1/dm/list.so?oid=" + cid);
                    String xml = decode(raw);
                    final List<DanmakuView.Dm> list = parseDanmaku(xml);
                    runOnUiThread(new Runnable() {
                        @Override
                        public void run() {
                            danmaku.setData(list);
                        }
                    });
                } catch (Exception ignore) {
                }
            }
        }).start();
    }

    private String decode(byte[] raw) throws Exception {
        if (raw == null || raw.length == 0) return "";
        if (raw.length > 2 && (raw[0] & 0xff) == 0x1f && (raw[1] & 0xff) == 0x8b) {
            java.util.zip.GZIPInputStream gz = new java.util.zip.GZIPInputStream(
                    new java.io.ByteArrayInputStream(raw));
            return readStream(gz);
        }
        String s = new String(raw, "UTF-8");
        if (s.trim().startsWith("<")) return s;
        try {
            java.util.zip.InflaterInputStream in = new java.util.zip.InflaterInputStream(
                    new java.io.ByteArrayInputStream(raw), new java.util.zip.Inflater(), 8192);
            String out = readStream(in);
            if (out.trim().startsWith("<")) return out;
        } catch (Exception ignore) {
        }
        try {
            java.util.zip.Inflater inf = new java.util.zip.Inflater(true);
            java.util.zip.InflaterInputStream in = new java.util.zip.InflaterInputStream(
                    new java.io.ByteArrayInputStream(raw), inf, 8192);
            return readStream(in);
        } catch (Exception ignore) {
        }
        return s;
    }

    private String readStream(java.io.InputStream in) throws Exception {
        java.io.ByteArrayOutputStream bos = new java.io.ByteArrayOutputStream();
        byte[] buf = new byte[8192];
        int n;
        while ((n = in.read(buf)) > 0) bos.write(buf, 0, n);
        in.close();
        return new String(bos.toByteArray(), "UTF-8");
    }

    private List<DanmakuView.Dm> parseDanmaku(String xml) {
        List<DanmakuView.Dm> out = new ArrayList<>();
        if (xml == null || xml.isEmpty()) return out;
        Pattern p = Pattern.compile("<d p=\"([^\"]*)\"[^>]*>(.*?)</d>", Pattern.DOTALL);
        Matcher m = p.matcher(xml);
        while (m.find() && out.size() < 3000) {
            try {
                String[] parts = m.group(1).split(",");
                if (parts.length < 4) continue;
                float time = Float.parseFloat(parts[0]);
                int mode = Integer.parseInt(parts[1].trim());
                String colorStr = parts[3].trim();
                int color = (int) Long.parseLong(colorStr);
                String txt = unescape(m.group(2));
                if (txt == null || txt.trim().isEmpty()) continue;
                out.add(new DanmakuView.Dm(time, mode, color, txt));
            } catch (Exception ignore) {
            }
        }
        return out;
    }

    private String unescape(String s) {
        return s.replace("&lt;", "<").replace("&gt;", ">")
                .replace("&quot;", "\"").replace("&apos;", "'")
                .replace("&amp;", "&");
    }

    private void loadComments() {
        new Thread(new Runnable() {
            @Override
            public void run() {
                JSONArray replies = null;
                int count = 0;
                try {
                    JSONObject d = Net.api("/x/v2/reply",
                            Net.params("type", "1", "oid", aid, "sort", "2", "ps", "20", "pn", "1"),
                            false).optJSONObject("data");
                    if (d != null) {
                        replies = d.optJSONArray("replies");
                        JSONObject page = d.optJSONObject("page");
                        if (page != null) count = page.optInt("count", 0);
                    }
                } catch (Exception ignore) {
                }
                final JSONArray fr = replies;
                final int fc = count;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        View v = body.findViewWithTag("comments");
                        if (!(v instanceof LinearLayout)) return;
                        LinearLayout box = (LinearLayout) v;
                        box.removeAllViews();
                        box.addView(Cards.sectionTitle(VideoActivity.this,
                                "评论 " + Ui.fmt(fc)), Ui.lpMatch());
                        if (fr == null || fr.length() == 0) {
                            box.addView(Cards.tip(VideoActivity.this, "暂无评论或评论加载失败"), Ui.lpMatch());
                            return;
                        }
                        for (int i = 0; i < fr.length(); i++) {
                            JSONObject r = fr.optJSONObject(i);
                            if (r == null) continue;
                            box.addView(commentRow(r), Ui.lpMatch());
                        }
                    }
                });
            }
        }).start();
    }

    private View commentRow(JSONObject r) {
        Models.Comment cm = new Models.Comment();
        JSONObject member = r.optJSONObject("member");
        if (member != null) {
            cm.uname = member.optString("uname", "");
            cm.avatar = C.fix(member.optString("avatar", ""));
        }
        JSONObject content = r.optJSONObject("content");
        if (content != null) cm.message = content.optString("message", "");
        cm.like = r.optLong("like", 0);
        cm.ctime = r.optLong("ctime", 0);
        JSONArray subs = r.optJSONArray("replies");
        if (subs != null) cm.subCount = subs.length();

        LinearLayout row = Ui.hbox(this);
        row.setPadding(Ui.dp(this, 14), Ui.dp(this, 8), Ui.dp(this, 14), Ui.dp(this, 8));
        row.setGravity(Gravity.TOP);

        ImageView av = new ImageView(this);
        Ui.clipRounded(av, Ui.dp(this, 16));
        av.setScaleType(ImageView.ScaleType.CENTER_CROP);
        ImageLoader.load(av, cm.avatar, Ui.dp(this, 16));
        row.addView(av, new LinearLayout.LayoutParams(Ui.dp(this, 32), Ui.dp(this, 32)));

        LinearLayout col = Ui.vbox(this);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        cp.leftMargin = Ui.dp(this, 10);
        row.addView(col, cp);

        col.addView(Ui.text(this, cm.uname, 11.5f, C.SUB));
        TextView msg = Ui.text(this, cm.message, 13, C.TEXT);
        msg.setPadding(0, Ui.dp(this, 3), 0, Ui.dp(this, 3));
        msg.setLineSpacing(Ui.dp(this, 2), 1f);
        col.addView(msg);
        col.addView(Ui.text(this, Ui.fmtTime(cm.ctime) + "  ·  " + Ui.fmt(cm.like) + " 赞", 10.5f, C.SUB));
        return row;
    }

    private void loadRelated() {
        new Thread(new Runnable() {
            @Override
            public void run() {
                List<Models.Video> list = new ArrayList<>();
                try {
                    JSONArray arr = Net.api("/x/web-interface/archive/related",
                            Net.params("bvid", bvid), false).optJSONArray("data");
                    if (arr != null) {
                        for (int i = 0; i < arr.length() && i < 12; i++) {
                            Models.Video v = Models.Video.from(arr.optJSONObject(i));
                            if (!v.bvid.isEmpty()) list.add(v);
                        }
                    }
                } catch (Exception ignore) {
                }
                final List<Models.Video> fl = list;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        View v = body.findViewWithTag("related");
                        if (!(v instanceof LinearLayout)) return;
                        LinearLayout box = (LinearLayout) v;
                        box.removeAllViews();
                        for (final Models.Video item : fl) {
                            box.addView(Cards.rowCard(VideoActivity.this, item,
                                    new View.OnClickListener() {
                                        @Override
                                        public void onClick(View view) {
                                            Intent i = new Intent(VideoActivity.this, VideoActivity.class);
                                            i.putExtra("bvid", item.bvid);
                                            i.putExtra("title", item.title);
                                            i.putExtra("cover", item.cover);
                                            startActivity(i);
                                            finish();
                                        }
                                    }), Ui.lpMatch());
                            box.addView(Ui.divider(VideoActivity.this), Ui.lpMatch());
                        }
                    }
                });
            }
        }).start();
    }

    private void toast(String s) {
        Toast.makeText(this, s, Toast.LENGTH_SHORT).show();
    }

    @Override
    protected void onPause() {
        super.onPause();
        try {
            if (player != null && player.isPlaying()) player.pause();
        } catch (Exception ignore) {
        }
        if (danmaku != null) danmaku.pause();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        ui.removeCallbacksAndMessages(null);
        if (danmaku != null) danmaku.stop();
        try {
            if (player != null) player.stopPlayback();
        } catch (Exception ignore) {
        }
    }
}
