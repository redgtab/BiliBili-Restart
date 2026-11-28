package com.bilirebuild.app;

import android.content.Intent;
import android.graphics.Typeface;
import android.text.InputType;
import android.view.Gravity;
import android.view.View;
import android.view.inputmethod.EditorInfo;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

/** 搜索页：关键词检索视频，支持翻页。 */
public class SearchScreen extends Screen {

    private EditText input;
    private LinearLayout listBox;
    private ScrollView scroll;
    private TextView footer;
    private String keyword = "";
    private int page = 1;
    private boolean loading = false;
    private boolean end = false;
    private int token = 0;
    private boolean searched = false;

    public SearchScreen(MainActivity a) {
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

        input = new EditText(act);
        input.setSingleLine(true);
        input.setTextSize(14);
        input.setTextColor(C.TEXT);
        input.setHintTextColor(C.SUB);
        input.setHint("搜索视频 / UP主 / 番剧");
        input.setBackground(Ui.round(C.CARD2, Ui.dp(act, 16)));
        input.setPadding(Ui.dp(act, 14), Ui.dp(act, 7), Ui.dp(act, 14), Ui.dp(act, 7));
        input.setInputType(InputType.TYPE_CLASS_TEXT);
        input.setImeOptions(EditorInfo.IME_ACTION_SEARCH);
        head.addView(input, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));

        final TextView go = Ui.text(act, "搜索", 13.5f, C.PINK);
        go.setTypeface(Typeface.DEFAULT_BOLD);
        go.setPadding(Ui.dp(act, 12), Ui.dp(act, 6), Ui.dp(act, 4), Ui.dp(act, 6));
        go.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                doSearch();
            }
        });
        head.addView(go);
        root.addView(head, Ui.lpMatch());

        input.setOnEditorActionListener(new TextView.OnEditorActionListener() {
            @Override
            public boolean onEditorAction(TextView v, int actionId, android.view.KeyEvent event) {
                if (actionId == EditorInfo.IME_ACTION_SEARCH) {
                    doSearch();
                    return true;
                }
                return false;
            }
        });

        scroll = new ScrollView(act);
        scroll.setVerticalScrollBarEnabled(false);
        listBox = Ui.vbox(act);
        scroll.addView(listBox, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        scroll.setOnScrollChangeListener(new View.OnScrollChangeListener() {
            @Override
            public void onScrollChange(View v, int x, int y, int ox, int oy) {
                View child = scroll.getChildAt(0);
                if (child != null && y > child.getHeight() - scroll.getHeight() - Ui.dp(act, 500)) {
                    load(false);
                }
            }
        });
        root.addView(scroll, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        resetList("输入关键词后开始搜索");
        return root;
    }

    private void doSearch() {
        String k = input.getText().toString().trim();
        if (k.isEmpty()) return;
        keyword = k;
        end = false;
        searched = true;
        load(true);
        input.clearFocus();
        android.view.inputmethod.InputMethodManager imm =
                (android.view.inputmethod.InputMethodManager) act.getSystemService(android.content.Context.INPUT_METHOD_SERVICE);
        if (imm != null) imm.hideSoftInputFromWindow(input.getWindowToken(), 0);
    }

    private void resetList(String msg) {
        listBox.removeAllViews();
        footer = Ui.text(act, msg, 12, C.SUB);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, Ui.dp(act, 30), 0, Ui.dp(act, 30));
        listBox.addView(footer, Ui.lpMatch());
    }

    private void load(final boolean reset) {
        if (!searched || keyword.isEmpty() || loading) return;
        if (!reset && end) return;
        loading = true;
        if (reset) {
            token++;
            page = 1;
            end = false;
            resetList("搜索中…");
        }
        final int myToken = token;
        final int p = page;
        final String kw = keyword;
        new Thread(new Runnable() {
            @Override
            public void run() {
                List<Models.Video> list = null;
                String err = null;
                try {
                    list = fetch(kw, p);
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
                            if (footer != null) footer.setText("搜索失败：" + fe);
                            return;
                        }
                        if (fl == null || fl.isEmpty()) {
                            end = true;
                            if (footer != null && page == 1) footer.setText("没有找到相关视频");
                        } else {
                            page++;
                            addCards(fl);
                            if (footer != null) footer.setText(end ? "没有更多了" : "上拉加载更多");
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
                    Intent i = new Intent(act, VideoActivity.class);
                    i.putExtra("bvid", v.bvid);
                    i.putExtra("title", v.title);
                    i.putExtra("cover", v.cover);
                    act.startActivity(i);
                }
            });
            listBox.addView(card, insertAt++);
        }
    }

    private List<Models.Video> fetch(String kw, int p) throws Exception {
        List<Models.Video> out = new ArrayList<>();
        Map<String, String> params = Net.params(
                "search_type", "video", "keyword", kw, "page", String.valueOf(p),
                "page_size", "20", "order", "totalrank", "platform", "pc");
        JSONObject data = Net.api("/x/web-interface/search/type", params, false).optJSONObject("data");
        JSONArray arr = data == null ? null : data.optJSONArray("result");
        if (arr == null) return out;
        for (int i = 0; i < arr.length(); i++) {
            JSONObject it = arr.optJSONObject(i);
            if (it == null) continue;
            if (!"video".equals(it.optString("type", "video"))) continue;
            Models.Video v = new Models.Video();
            v.bvid = it.optString("bvid", "");
            v.title = it.optString("title", "").replaceAll("<[^>]+>", "");
            v.cover = C.fix(it.optString("pic", ""));
            v.up = it.optString("author", "");
            v.play = it.optLong("play", 0);
            v.danmaku = it.optLong("video_review", it.optLong("danmaku", 0));
            v.duration = Models.Video.dur(it.opt("duration"));
            if (!v.bvid.isEmpty()) out.add(v);
        }
        return out;
    }
}
