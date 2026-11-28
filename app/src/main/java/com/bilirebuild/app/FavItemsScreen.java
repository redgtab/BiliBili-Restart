package com.bilirebuild.app;

import android.content.Intent;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** 单个收藏夹内的视频列表。 */
public class FavItemsScreen extends Screen {

    private final String mediaId;
    private final String name;
    private LinearLayout listBox;
    private TextView footer;
    private int page = 1;
    private boolean loading = false;
    private boolean end = false;

    public FavItemsScreen(MainActivity a, String mediaId, String name) {
        super(a);
        this.mediaId = mediaId;
        this.name = name;
    }

    @Override
    protected View build() {
        LinearLayout root = Ui.vbox(act);
        root.setBackgroundColor(C.BG);

        LinearLayout head = Ui.hbox(act);
        head.setPadding(Ui.dp(act, 12), Ui.dp(act, 10), Ui.dp(act, 12), Ui.dp(act, 6));
        TextView back = Ui.text(act, "‹", 26, C.TEXT);
        back.setPadding(Ui.dp(act, 6), 0, Ui.dp(act, 10), 0);
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                act.pop();
            }
        });
        head.addView(back);
        head.addView(Ui.bold(act, name, 16, C.TEXT));
        root.addView(head, Ui.lpMatch());

        ScrollView sc = new ScrollView(act);
        sc.setVerticalScrollBarEnabled(false);
        listBox = Ui.vbox(act);
        sc.addView(listBox, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        sc.setOnScrollChangeListener(new View.OnScrollChangeListener() {
            @Override
            public void onScrollChange(View v, int x, int y, int ox, int oy) {
                View child = sc.getChildAt(0);
                if (child != null && y > child.getHeight() - sc.getHeight() - Ui.dp(act, 400)) {
                    load(false);
                }
            }
        });
        root.addView(sc, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        footer = Ui.text(act, "加载中…", 12, C.SUB);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, Ui.dp(act, 8), 0, Ui.dp(act, 24));
        listBox.addView(footer, Ui.lpMatch());
        load(true);
        return root;
    }

    private void load(final boolean reset) {
        if (loading || (!reset && end)) return;
        loading = true;
        if (reset) page = 1;
        final int p = page;
        new Thread(new Runnable() {
            @Override
            public void run() {
                List<Models.Video> list = new ArrayList<>();
                String err = null;
                try {
                    JSONObject data = Net.api("/x/v3/fav/resource/list",
                            Net.params("media_id", mediaId, "pn", String.valueOf(p), "ps", "20",
                                    "platform", "web", "order", "mtime"), false).optJSONObject("data");
                    JSONArray arr = data == null ? null : data.optJSONArray("medias");
                    if (arr == null) end = true;
                    if (arr != null) {
                        for (int i = 0; i < arr.length(); i++) {
                            JSONObject o = arr.optJSONObject(i);
                            if (o == null) continue;
                            Models.Video v = new Models.Video();
                            v.bvid = o.optString("bvid", "");
                            v.title = o.optString("title", "");
                            v.cover = C.fix(o.optString("cover", ""));
                            JSONObject upper = o.optJSONObject("upper");
                            v.up = upper == null ? "" : upper.optString("name", "");
                            v.duration = o.optInt("duration", 0);
                            if (!v.bvid.isEmpty()) list.add(v);
                        }
                        if (list.isEmpty()) end = true;
                    }
                } catch (Exception e) {
                    err = e.getMessage();
                }
                final List<Models.Video> fl = list;
                final String fe = err;
                act.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        loading = false;
                        if (fe != null) {
                            footer.setText("加载失败：" + fe);
                            return;
                        }
                        if (!fl.isEmpty()) {
                            int at = listBox.getChildCount() - 1;
                            for (final Models.Video v : fl) {
                                View card = Cards.rowCard(act, v, new View.OnClickListener() {
                                    @Override
                                    public void onClick(View view) {
                                        Intent i = new Intent(act, VideoActivity.class);
                                        i.putExtra("bvid", v.bvid);
                                        i.putExtra("title", v.title);
                                        i.putExtra("cover", v.cover);
                                        act.startActivity(i);
                                    }
                                });
                                listBox.addView(card, at++);
                                listBox.addView(Ui.divider(act), at++);
                            }
                            page++;
                        }
                        footer.setText(end ? "没有更多了" : "上拉加载更多");
                    }
                });
            }
        }).start();
    }
}
