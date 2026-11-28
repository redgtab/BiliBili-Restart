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

/** 观看历史。 */
public class HistoryScreen extends Screen {

    private LinearLayout listBox;
    private ScrollView scroll;
    private TextView footer;
    private boolean loading = false;
    private boolean end = false;
    private long max = 0;
    private int business = 0;

    public HistoryScreen(MainActivity a) {
        super(a);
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
        head.addView(Ui.bold(act, "历史记录", 16, C.TEXT));
        root.addView(head, Ui.lpMatch());

        scroll = new ScrollView(act);
        scroll.setVerticalScrollBarEnabled(false);
        listBox = Ui.vbox(act);
        scroll.addView(listBox, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        scroll.setOnScrollChangeListener(new View.OnScrollChangeListener() {
            @Override
            public void onScrollChange(View v, int x, int y, int ox, int oy) {
                View child = scroll.getChildAt(0);
                if (child != null && y > child.getHeight() - scroll.getHeight() - Ui.dp(act, 400)) {
                    load();
                }
            }
        });
        root.addView(scroll, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        footer = Ui.text(act, "加载中…", 12, C.SUB);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, Ui.dp(act, 8), 0, Ui.dp(act, 24));
        listBox.addView(footer, Ui.lpMatch());
        load();
        return root;
    }

    private void load() {
        if (loading || end) return;
        loading = true;
        final long m = max;
        final int b = business;
        new Thread(new Runnable() {
            @Override
            public void run() {
                List<Models.Video> list = new ArrayList<>();
                String err = null;
                long nextMax = m;
                int nextBusiness = b;
                try {
                    JSONObject data = Net.api("/x/web-interface/history/cursor",
                            Net.params("ps", "20", "type", "archive", "max", String.valueOf(m),
                                    "business", String.valueOf(b)), false).optJSONObject("data");
                    if (data != null) {
                        JSONObject cursor = data.optJSONObject("cursor");
                        if (cursor != null) {
                            nextMax = cursor.optLong("max", 0);
                            nextBusiness = cursor.optInt("business", 0);
                        }
                        JSONArray arr = data.optJSONArray("list");
                        if (arr != null) {
                            for (int i = 0; i < arr.length(); i++) {
                                JSONObject o = arr.optJSONObject(i);
                                if (o == null) continue;
                                JSONObject h = o.optJSONObject("history");
                                String bvid = h == null ? "" : h.optString("bvid", "");
                                if (bvid.isEmpty()) continue;
                                Models.Video v = new Models.Video();
                                v.bvid = bvid;
                                v.title = o.optString("title", "");
                                v.cover = C.fix(o.optString("cover", ""));
                                v.up = o.optString("author_name", "");
                                v.duration = o.optInt("duration", 0);
                                list.add(v);
                            }
                        }
                    }
                } catch (Exception e) {
                    err = e.getMessage();
                }
                final List<Models.Video> fl = list;
                final String fe = err;
                final long nm = nextMax;
                final int nb = nextBusiness;
                act.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        loading = false;
                        if (fe != null) {
                            footer.setText("加载失败：" + fe);
                            return;
                        }
                        max = nm;
                        business = nb;
                        if (fl.isEmpty()) {
                            end = true;
                            footer.setText("没有更多了");
                            return;
                        }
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
                        footer.setText("上拉加载更多");
                    }
                });
            }
        }).start();
    }
}
