package com.bilirebuild.app;

import android.content.Intent;
import android.graphics.Typeface;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.ArrayList;
import java.util.List;

/** 消息中心：回复我的、收到的赞、@我的。 */
public class MessageScreen extends Screen {

    private static final String[] TABS = {"回复我的", "收到的赞", "@我的"};
    private static final String[] PATHS = {"/x/msgfeed/reply", "/x/msgfeed/like", "/x/msgfeed/at"};

    private final TextView[] tabs = new TextView[3];
    private LinearLayout listBox;
    private ScrollView scroll;
    private int tab = 0;
    private boolean loading = false;
    private int token = 0;

    public MessageScreen(MainActivity a) {
        super(a);
    }

    @Override
    protected View build() {
        LinearLayout root = Ui.vbox(act);
        root.setBackgroundColor(C.BG);

        TextView title = Ui.bold(act, "消息", 20, C.TEXT);
        title.setPadding(Ui.dp(act, 16), Ui.dp(act, 14), Ui.dp(act, 16), Ui.dp(act, 4));
        root.addView(title, Ui.lpMatch());

        LinearLayout bar = Ui.hbox(act);
        bar.setPadding(Ui.dp(act, 14), Ui.dp(act, 4), Ui.dp(act, 14), Ui.dp(act, 6));
        for (int i = 0; i < 3; i++) {
            final int idx = i;
            TextView t = Ui.text(act, TABS[i], 13, C.SUB);
            t.setPadding(Ui.dp(act, 12), Ui.dp(act, 5), Ui.dp(act, 12), Ui.dp(act, 5));
            t.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (tab == idx) return;
                    tab = idx;
                    updateTabs();
                    load(true);
                }
            });
            tabs[i] = t;
            LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            lp.rightMargin = Ui.dp(act, 8);
            bar.addView(t, lp);
        }
        root.addView(bar, Ui.lpMatch());

        scroll = new ScrollView(act);
        scroll.setVerticalScrollBarEnabled(false);
        listBox = Ui.vbox(act);
        scroll.addView(listBox, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        root.addView(scroll, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        updateTabs();
        return root;
    }

    @Override
    public void onShow() {
        load(true);
    }

    private void updateTabs() {
        for (int i = 0; i < 3; i++) {
            boolean on = i == tab;
            tabs[i].setTextColor(on ? 0xFF1A1A1A : C.SUB);
            tabs[i].setTypeface(on ? Typeface.DEFAULT_BOLD : Typeface.DEFAULT);
            tabs[i].setBackground(on ? Ui.round(C.PINK, Ui.dp(act, 12)) : null);
        }
    }

    private void load(final boolean reset) {
        if (loading) return;
        loading = true;
        if (reset) {
            token++;
            listBox.removeAllViews();
        }
        if (!Net.isLoggedIn()) {
            loading = false;
            showLoginTip();
            return;
        }
        final int myToken = token;
        final int myTab = tab;
        new Thread(new Runnable() {
            @Override
            public void run() {
                List<Models.Msg> list = null;
                String err = null;
                try {
                    JSONObject data = Net.api(PATHS[myTab], Net.params("pn", "1", "ps", "20"), false)
                            .optJSONObject("data");
                    list = parse(data);
                } catch (Exception e) {
                    err = e.getMessage();
                }
                final List<Models.Msg> fl = list;
                final String fe = err;
                act.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (myToken != token) return;
                        loading = false;
                        listBox.removeAllViews();
                        if (fe != null) {
                            listBox.addView(Cards.tip(act, "消息加载失败：" + fe), Ui.lpMatch());
                            return;
                        }
                        if (fl == null || fl.isEmpty()) {
                            listBox.addView(Cards.tip(act, "暂时没有新消息"), Ui.lpMatch());
                            return;
                        }
                        for (Models.Msg m : fl) {
                            listBox.addView(msgRow(m), Ui.lpMatch());
                            listBox.addView(Ui.divider(act), Ui.lpMatch());
                        }
                    }
                });
            }
        }).start();
    }

    private List<Models.Msg> parse(JSONObject data) {
        List<Models.Msg> out = new ArrayList<>();
        if (data == null) return out;
        JSONArray items = data.optJSONArray("items");
        if (items == null) return out;
        for (int i = 0; i < items.length(); i++) {
            try {
                JSONObject it = items.optJSONObject(i);
                if (it == null) continue;
                Models.Msg m = new Models.Msg();
                JSONObject user = it.optJSONObject("user");
                if (user != null) {
                    m.uname = user.optString("nickname", user.optString("uname", ""));
                    m.avatar = C.fix(user.optString("avatar", user.optString("face", "")));
                }
                JSONObject item = it.optJSONObject("item");
                if (item != null) {
                    m.title = item.optString("title", "");
                    m.text = item.optString("source_content", item.optString("content", ""));
                }
                String reply = it.optString("reply_content", "");
                String content = it.optString("content", "");
                if (m.text.isEmpty()) m.text = reply.isEmpty() ? content : reply;
                m.time = it.optLong("timestamp", it.optLong("ctime", 0));
                out.add(m);
            } catch (Exception ignore) {
            }
        }
        return out;
    }

    private View msgRow(Models.Msg m) {
        LinearLayout row = Ui.hbox(act);
        row.setPadding(Ui.dp(act, 16), Ui.dp(act, 12), Ui.dp(act, 16), Ui.dp(act, 12));
        row.setGravity(Gravity.TOP);
        ImageView av = new ImageView(act);
        Ui.clipRounded(av, Ui.dp(act, 17));
        av.setScaleType(ImageView.ScaleType.CENTER_CROP);
        ImageLoader.load(av, m.avatar, Ui.dp(act, 17));
        row.addView(av, new LinearLayout.LayoutParams(Ui.dp(act, 34), Ui.dp(act, 34)));

        LinearLayout col = Ui.vbox(act);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        cp.leftMargin = Ui.dp(act, 10);
        row.addView(col, cp);
        col.addView(Ui.text(act, m.uname, 12.5f, C.TEXT));
        if (!m.title.isEmpty()) {
            TextView t = Ui.text(act, m.title, 11.5f, C.PINK);
            t.setPadding(0, Ui.dp(act, 3), 0, 0);
            col.addView(t);
        }
        TextView body = Ui.text(act, m.text, 12.5f, C.SUB);
        body.setPadding(0, Ui.dp(act, 3), 0, 0);
        body.setMaxLines(3);
        body.setEllipsize(android.text.TextUtils.TruncateAt.END);
        col.addView(body);
        col.addView(Ui.text(act, Ui.fmtTime(m.time), 10, C.SUB));
        return row;
    }

    private void showLoginTip() {
        listBox.removeAllViews();
        TextView t = Ui.text(act, "登录后查看消息", 13, C.SUB);
        t.setGravity(Gravity.CENTER);
        t.setPadding(0, Ui.dp(act, 40), 0, Ui.dp(act, 16));
        listBox.addView(t, Ui.lpMatch());
        TextView go = Ui.text(act, "去登录", 14, 0xFFFFFFFF);
        go.setGravity(Gravity.CENTER);
        go.setBackground(Ui.round(C.PINK, Ui.dp(act, 20)));
        go.setPadding(Ui.dp(act, 26), Ui.dp(act, 9), Ui.dp(act, 26), Ui.dp(act, 9));
        go.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                act.startActivity(new Intent(act, LoginActivity.class));
            }
        });
        LinearLayout wrap = Ui.hbox(act);
        wrap.setGravity(Gravity.CENTER);
        wrap.addView(go);
        listBox.addView(wrap, Ui.lpMatch());
    }
}
