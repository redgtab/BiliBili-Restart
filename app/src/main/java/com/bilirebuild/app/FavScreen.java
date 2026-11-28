package com.bilirebuild.app;

import android.view.Gravity;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** 收藏夹列表。 */
public class FavScreen extends Screen {

    private LinearLayout listBox;

    public FavScreen(MainActivity a) {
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
        head.addView(Ui.bold(act, "我的收藏", 16, C.TEXT));
        root.addView(head, Ui.lpMatch());

        ScrollView sc = new ScrollView(act);
        listBox = Ui.vbox(act);
        sc.addView(listBox, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        root.addView(sc, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        listBox.addView(Cards.tip(act, "正在加载收藏夹…"), Ui.lpMatch());
        load();
        return root;
    }

    private void load() {
        new Thread(new Runnable() {
            @Override
            public void run() {
                List<String[]> folders = new ArrayList<>();
                String err = null;
                try {
                    JSONObject nav = Net.api("/x/web-interface/nav", null, false).optJSONObject("data");
                    long mid = nav == null ? 0 : nav.optLong("mid", 0);
                    JSONObject data = Net.api("/x/v3/fav/folder/created/list-all",
                            Net.params("up_mid", String.valueOf(mid), "web_location", "333.1387"),
                            true).optJSONObject("data");
                    JSONArray arr = data == null ? null : data.optJSONArray("list");
                    if (arr != null) {
                        for (int i = 0; i < arr.length(); i++) {
                            JSONObject o = arr.optJSONObject(i);
                            if (o == null) continue;
                            folders.add(new String[]{o.optString("id", ""), o.optString("title", ""),
                                    String.valueOf(o.optInt("media_count", 0))});
                        }
                    }
                } catch (Exception e) {
                    err = e.getMessage();
                }
                final List<String[]> ff = folders;
                final String fe = err;
                act.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        listBox.removeAllViews();
                        if (fe != null) {
                            listBox.addView(Cards.tip(act, "收藏夹加载失败：" + fe), Ui.lpMatch());
                            return;
                        }
                        if (ff.isEmpty()) {
                            listBox.addView(Cards.tip(act, "还没有收藏夹"), Ui.lpMatch());
                            return;
                        }
                        for (final String[] f : ff) {
                            LinearLayout row = Ui.hbox(act);
                            row.setPadding(Ui.dp(act, 18), Ui.dp(act, 16), Ui.dp(act, 18), Ui.dp(act, 16));
                            LinearLayout col = Ui.vbox(act);
                            row.addView(col, new LinearLayout.LayoutParams(0,
                                    LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
                            col.addView(Ui.text(act, f[1], 14, C.TEXT));
                            col.addView(Ui.text(act, f[2] + " 个内容", 11, C.SUB));
                            row.addView(Ui.text(act, "›", 18, C.SUB));
                            row.setOnClickListener(new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    act.push(new FavItemsScreen(act, f[0], f[1]));
                                }
                            });
                            listBox.addView(row, Ui.lpMatch());
                            listBox.addView(Ui.divider(act), Ui.lpMatch());
                        }
                    }
                });
            }
        }).start();
    }
}
