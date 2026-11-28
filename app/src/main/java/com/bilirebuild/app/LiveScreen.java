package com.bilirebuild.app;

import android.content.Intent;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** 直播广场：按热度展示正在直播的房间。 */
public class LiveScreen extends Screen {

    private LinearLayout listBox;
    private ScrollView scroll;
    private boolean loading = false;
    private boolean loaded = false;
    private int token = 0;

    public LiveScreen(MainActivity a) {
        super(a);
    }

    @Override
    protected View build() {
        LinearLayout root = Ui.vbox(act);
        root.setBackgroundColor(C.BG);

        TextView title = Ui.bold(act, "直播", 20, C.TEXT);
        title.setPadding(Ui.dp(act, 16), Ui.dp(act, 14), Ui.dp(act, 16), Ui.dp(act, 8));
        root.addView(title, Ui.lpMatch());

        scroll = new ScrollView(act);
        scroll.setVerticalScrollBarEnabled(false);
        listBox = Ui.vbox(act);
        scroll.addView(listBox, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        root.addView(scroll, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        return root;
    }

    @Override
    public void onShow() {
        if (!loaded) {
            loaded = true;
            load();
        }
    }

    private void load() {
        if (loading) return;
        loading = true;
        listBox.removeAllViews();
        listBox.addView(Cards.tip(act, "正在加载直播列表…"), Ui.lpMatch());
        final int myToken = ++token;
        new Thread(new Runnable() {
            @Override
            public void run() {
                List<Models.LiveRoom> list = null;
                String err = null;
                try {
                    java.util.Map<String, String> headers = new java.util.HashMap<>();
                    headers.put("Referer", "https://live.bilibili.com/");
                    headers.put("Origin", "https://live.bilibili.com");
                    JSONObject o = new JSONObject(Net.get(C.LIVE_API
                            + "/room/v1/room/get_user_recommend?page=1&page_size=20", headers));
                    list = parse(o.optJSONArray("data"));
                } catch (Exception e) {
                    err = e.getMessage();
                }
                final List<Models.LiveRoom> fl = list;
                final String fe = err;
                act.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (myToken != token) return;
                        loading = false;
                        listBox.removeAllViews();
                        if (fe != null) {
                            listBox.addView(Cards.tip(act, "直播列表加载失败：" + fe), Ui.lpMatch());
                            return;
                        }
                        if (fl == null || fl.isEmpty()) {
                            listBox.addView(Cards.tip(act, "当前没有直播"), Ui.lpMatch());
                            return;
                        }
                        addRooms(fl);
                    }
                });
            }
        }).start();
    }

    private List<Models.LiveRoom> parse(JSONArray arr) {
        List<Models.LiveRoom> out = new ArrayList<>();
        if (arr == null) return out;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject o = arr.optJSONObject(i);
            if (o == null) continue;
            Models.LiveRoom r = new Models.LiveRoom();
            r.roomId = o.optLong("roomid", 0);
            r.title = o.optString("title", "");
            r.cover = C.fix(o.optString("system_cover", o.optString("user_cover", "")));
            r.uname = o.optString("uname", "");
            r.area = o.optString("areaName", o.optString("area_v2_name", ""));
            r.online = o.optLong("online", 0);
            if (r.roomId > 0) out.add(r);
        }
        return out;
    }

    private void addRooms(List<Models.LiveRoom> list) {
        int i = 0;
        while (i < list.size()) {
            LinearLayout row = Ui.hbox(act);
            row.setPadding(Ui.dp(act, 12), Ui.dp(act, 6), Ui.dp(act, 12), Ui.dp(act, 6));
            for (int k = 0; k < 2; k++) {
                LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(0,
                        LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
                if (k == 0) lp.rightMargin = Ui.dp(act, 6);
                else lp.leftMargin = Ui.dp(act, 6);
                if (i < list.size()) {
                    row.addView(roomCard(list.get(i)), lp);
                    i++;
                } else {
                    View filler = new View(act);
                    row.addView(filler, lp);
                }
            }
            listBox.addView(row, Ui.lpMatch());
        }
    }

    private View roomCard(final Models.LiveRoom r) {
        LinearLayout card = Ui.vbox(act);

        Ui.AspectFrame box = new Ui.AspectFrame(act);
        box.setRatio(16f / 10f);
        Ui.clipRounded(box, Ui.dp(act, 8));
        ImageView img = new ImageView(act);
        img.setScaleType(ImageView.ScaleType.CENTER_CROP);
        box.addView(img, Ui.fMatch());
        ImageLoader.load(img, r.cover);

        TextView live = Ui.text(act, "● 直播中", 10, 0xFFFFFFFF);
        live.setBackground(Ui.round(C.PINK, Ui.dp(act, 3)));
        live.setPadding(Ui.dp(act, 5), Ui.dp(act, 1), Ui.dp(act, 5), Ui.dp(act, 1));
        FrameLayout.LayoutParams lp1 = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        lp1.gravity = Gravity.TOP | Gravity.START;
        lp1.setMargins(Ui.dp(act, 6), Ui.dp(act, 6), 0, 0);
        box.addView(live, lp1);

        TextView online = Ui.text(act, Ui.fmt(r.online) + " 人气", 10, 0xFFFFFFFF);
        online.setBackground(Ui.round(0x99000000, Ui.dp(act, 3)));
        online.setPadding(Ui.dp(act, 5), Ui.dp(act, 1), Ui.dp(act, 5), Ui.dp(act, 1));
        FrameLayout.LayoutParams lp2 = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        lp2.gravity = Gravity.BOTTOM | Gravity.END;
        lp2.setMargins(0, 0, Ui.dp(act, 6), Ui.dp(act, 6));
        box.addView(online, lp2);
        card.addView(box, Ui.lpMatch());

        TextView t = Ui.text(act, r.title, 12.5f, C.TEXT);
        t.setMaxLines(2);
        t.setEllipsize(android.text.TextUtils.TruncateAt.END);
        t.setPadding(0, Ui.dp(act, 6), 0, 0);
        card.addView(t, Ui.lpMatch());

        TextView sub = Ui.text(act, r.uname + "  ·  " + r.area, 10.5f, C.SUB);
        sub.setPadding(0, Ui.dp(act, 3), 0, 0);
        card.addView(sub, Ui.lpMatch());

        card.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(act, LiveRoomActivity.class);
                i.putExtra("roomId", r.roomId);
                i.putExtra("title", r.title);
                act.startActivity(i);
            }
        });
        return card;
    }
}
