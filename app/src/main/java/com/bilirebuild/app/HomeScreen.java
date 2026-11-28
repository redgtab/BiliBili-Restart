package com.bilirebuild.app;

import android.content.Intent;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** 首页：推荐 / 热门 / 排行 三个信息流。 */
public class HomeScreen extends Screen {

    private final String[] names = {"推荐", "热门", "排行"};
    private final TextView[] tabs = new TextView[3];
    private LinearLayout listBox;
    private ScrollView scroll;
    private TextView footer;
    private int tab = 0;
    private int page = 1;
    private boolean loading = false;
    private boolean end = false;
    private boolean loaded = false;
    private int token = 0;

    public HomeScreen(MainActivity a) {
        super(a);
    }

    @Override
    protected View build() {
        LinearLayout root = Ui.vbox(act);
        root.setBackgroundColor(C.BG);

        LinearLayout head = Ui.hbox(act);
        head.setPadding(Ui.dp(act, 14), Ui.dp(act, 12), Ui.dp(act, 12), Ui.dp(act, 6));

        LinearLayout tabBox = Ui.hbox(act);
        head.addView(tabBox, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        for (int i = 0; i < names.length; i++) {
            final int idx = i;
            TextView t = Ui.text(act, names[i], 16.5f, C.SUB);
            t.setTypeface(Typeface.DEFAULT_BOLD);
            t.setPadding(0, 0, Ui.dp(act, 18), 0);
            t.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (tab == idx) {
                        load(true);
                    } else {
                        tab = idx;
                        updateTabs();
                        load(true);
                    }
                }
            });
            tabs[i] = t;
            tabBox.addView(t, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.WRAP_CONTENT,
                    LinearLayout.LayoutParams.WRAP_CONTENT));
        }

        TextView search = Ui.text(act, "搜索", 12.5f, C.TEXT);
        search.setGravity(Gravity.CENTER);
        search.setBackground(Ui.round(C.CARD2, Ui.dp(act, 14)));
        search.setPadding(Ui.dp(act, 14), Ui.dp(act, 6), Ui.dp(act, 14), Ui.dp(act, 6));
        search.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                act.push(new SearchScreen(act));
            }
        });
        head.addView(search);
        root.addView(head, Ui.lpMatch());

        scroll = new ScrollView(act);
        scroll.setFillViewport(true);
        scroll.setVerticalScrollBarEnabled(false);
        listBox = Ui.vbox(act);
        scroll.addView(listBox, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        scroll.setOnScrollChangeListener(new View.OnScrollChangeListener() {
            @Override
            public void onScrollChange(View v, int x, int y, int ox, int oy) {
                View child = scroll.getChildAt(0);
                if (child == null) return;
                if (y > child.getHeight() - scroll.getHeight() - Ui.dp(act, 500)) {
                    load(false);
                }
            }
        });
        root.addView(scroll, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        updateTabs();
        resetList();
        load(true);
        loaded = true;
        return root;
    }

    private void updateTabs() {
        for (int i = 0; i < tabs.length; i++) {
            tabs[i].setTextColor(i == tab ? C.TEXT : C.SUB);
            tabs[i].setTextSize(i == tab ? 19f : 16.5f);
        }
    }

    private void resetList() {
        listBox.removeAllViews();
        footer = Ui.text(act, "加载中…", 12, C.SUB);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, Ui.dp(act, 8), 0, Ui.dp(act, 28));
        listBox.addView(footer, Ui.lpMatch());
    }

    private void load(final boolean reset) {
        if (loading) return;
        if (!reset && end) return;
        loading = true;
        if (reset) {
            token++;
            page = 1;
            end = false;
            resetList();
        }
        final int myToken = token;
        final int p = page;
        final int myTab = tab;
        new Thread(new Runnable() {
            @Override
            public void run() {
                List<Models.Video> list = null;
                String err = null;
                try {
                    list = fetch(myTab, p);
                } catch (Exception e) {
                    err = e.getMessage() == null ? "网络异常" : e.getMessage();
                }
                final List<Models.Video> fl = list;
                final String fe = err;
                act.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (myToken != token) return;
                        loading = false;
                        if (fe != null) {
                            if (footer != null) footer.setText("加载失败：" + fe + "（点此重试）");
                            if (footer != null) footer.setOnClickListener(new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    load(false);
                                }
                            });
                            return;
                        }
                        if (fl == null || fl.isEmpty()) {
                            end = true;
                        } else {
                            page++;
                            addCards(fl);
                        }
                        if (myTab == 2) end = true;
                        if (footer != null) {
                            footer.setOnClickListener(null);
                            footer.setText(end ? "没有更多了" : "上拉加载更多");
                        }
                    }
                });
            }
        }).start();
    }

    private void addCards(List<Models.Video> list) {
        int insertAt = listBox.getChildCount();
        if (footer != null && footer.getParent() == listBox) insertAt--;
        for (final Models.Video v : list) {
            View card = Cards.videoCard(act, v, new View.OnClickListener() {
                @Override
                public void onClick(View view) {
                    openVideo(v);
                }
            });
            listBox.addView(card, insertAt++);
        }
    }

    private void openVideo(Models.Video v) {
        Intent i = new Intent(act, VideoActivity.class);
        i.putExtra("bvid", v.bvid);
        i.putExtra("title", v.title);
        i.putExtra("cover", v.cover);
        act.startActivity(i);
    }

    private List<Models.Video> fetch(int myTab, int p) throws Exception {
        List<Models.Video> out = new ArrayList<>();
        JSONObject data;
        if (myTab == 0) {
            Map<String, String> params = Net.params(
                    "web_location", "1430654", "y_num", "5", "fresh_type", "3",
                    "feed_version", "V8", "fresh_idx", String.valueOf(p),
                    "fresh_idx_1h", String.valueOf(p), "brush", "0",
                    "homepage_ver", "1", "ps", "12");
            data = Net.api("/x/web-interface/wbi/index/top/feed/rcmd", params, true).optJSONObject("data");
            JSONArray arr = data == null ? null : data.optJSONArray("item");
            if (arr != null) {
                for (int i = 0; i < arr.length(); i++) {
                    JSONObject it = arr.optJSONObject(i);
                    if (it == null) continue;
                    if (!"video".equals(it.optString("type", "video"))) continue;
                    Models.Video v = Models.Video.from(it);
                    if (!v.bvid.isEmpty()) out.add(v);
                }
            }
        } else if (myTab == 1) {
            data = Net.api("/x/web-interface/popular",
                    Net.params("ps", "20", "pn", String.valueOf(p)), false).optJSONObject("data");
            JSONArray arr = data == null ? null : data.optJSONArray("list");
            if (arr != null) {
                for (int i = 0; i < arr.length(); i++) {
                    Models.Video v = Models.Video.from(arr.optJSONObject(i));
                    if (!v.bvid.isEmpty()) out.add(v);
                }
            }
        } else {
            data = Net.api("/x/web-interface/ranking/v2",
                    Net.params("rid", "0", "type", "all"), false).optJSONObject("data");
            JSONArray arr = data == null ? null : data.optJSONArray("list");
            if (arr != null) {
                for (int i = 0; i < arr.length(); i++) {
                    Models.Video v = Models.Video.from(arr.optJSONObject(i));
                    if (!v.bvid.isEmpty()) out.add(v);
                }
            }
        }
        return out;
    }

    @Override
    public void onShow() {
        if (!loaded) {
            loaded = true;
        }
    }

    @Override
    public void onDestroy() {
    }
}
