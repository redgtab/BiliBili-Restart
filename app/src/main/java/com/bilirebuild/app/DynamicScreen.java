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

/** 动态流：关注的人发布的动态、视频投稿。 */
public class DynamicScreen extends Screen {

    private LinearLayout listBox;
    private ScrollView scroll;
    private TextView footer;
    private int page = 1;
    private String offset = "";
    private boolean loading = false;
    private boolean end = false;
    private int token = 0;

    public DynamicScreen(MainActivity a) {
        super(a);
    }

    @Override
    protected View build() {
        LinearLayout root = Ui.vbox(act);
        root.setBackgroundColor(C.BG);

        TextView title = Ui.bold(act, "动态", 20, C.TEXT);
        title.setPadding(Ui.dp(act, 16), Ui.dp(act, 14), Ui.dp(act, 16), Ui.dp(act, 8));
        root.addView(title, Ui.lpMatch());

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
        reset();
        return root;
    }

    @Override
    public void onShow() {
        if (listBox != null && listBox.getChildCount() <= 1) load(true);
    }

    private void reset() {
        listBox.removeAllViews();
        footer = Ui.text(act, "加载中…", 12, C.SUB);
        footer.setGravity(Gravity.CENTER);
        footer.setPadding(0, Ui.dp(act, 20), 0, Ui.dp(act, 30));
        listBox.addView(footer, Ui.lpMatch());
    }

    private void load(final boolean resetList) {
        if (loading) return;
        if (!resetList && end) return;
        if (!Net.isLoggedIn()) {
            showLoginTip();
            return;
        }
        loading = true;
        if (resetList) {
            token++;
            page = 1;
            offset = "";
            end = false;
            reset();
        }
        final int myToken = token;
        final int p = page;
        final String off = offset;
        new Thread(new Runnable() {
            @Override
            public void run() {
                List<Models.Dynamic> list = null;
                String err = null;
                String nextOffset = off;
                try {
                    JSONObject data = Net.api("/x/polymer/web-dynamic/v1/feed/all",
                            Net.params("type", "all", "page", String.valueOf(p), "offset", off),
                            false).optJSONObject("data");
                    if (data != null) {
                        nextOffset = data.optString("offset", off);
                        list = parse(data.optJSONArray("items"));
                        if (data.optBoolean("has_more", false) == false) end = true;
                    }
                } catch (Exception e) {
                    err = e.getMessage();
                }
                final List<Models.Dynamic> fl = list;
                final String fe = err;
                final String fo = nextOffset;
                act.runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (myToken != token) return;
                        loading = false;
                        if (fe != null) {
                            if (footer != null) footer.setText("动态加载失败：" + fe);
                            if (footer != null) footer.setOnClickListener(new View.OnClickListener() {
                                @Override
                                public void onClick(View v) {
                                    load(true);
                                }
                            });
                            return;
                        }
                        offset = fo;
                        page++;
                        if (fl == null || fl.isEmpty()) {
                            end = true;
                        } else {
                            addCards(fl);
                        }
                        if (footer != null) footer.setText(end ? "没有更多了" : "上拉加载更多");
                    }
                });
            }
        }).start();
    }

    private void showLoginTip() {
        listBox.removeAllViews();
        TextView t = Ui.text(act, "登录后查看关注动态", 13, C.SUB);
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

    private List<Models.Dynamic> parse(JSONArray items) {
        List<Models.Dynamic> out = new ArrayList<>();
        if (items == null) return out;
        for (int i = 0; i < items.length(); i++) {
            try {
                JSONObject it = items.optJSONObject(i);
                if (it == null) continue;
                JSONObject modules = it.optJSONObject("modules");
                if (modules == null) continue;
                Models.Dynamic d = new Models.Dynamic();
                JSONObject author = modules.optJSONObject("module_author");
                if (author != null) {
                    d.uname = author.optString("name", "");
                    d.avatar = C.fix(author.optString("face", ""));
                    d.pubTime = author.optLong("pub_ts", 0);
                }
                JSONObject dyn = modules.optJSONObject("module_dynamic");
                if (dyn != null) {
                    JSONObject desc = dyn.optJSONObject("desc");
                    if (desc != null) d.text = desc.optString("text", "");
                    JSONObject major = dyn.optJSONObject("major");
                    if (major != null) {
                        JSONObject archive = major.optJSONObject("archive");
                        if (archive != null) {
                            d.title = archive.optString("title", "");
                            d.image = C.fix(archive.optString("cover", ""));
                        }
                        if (d.image.isEmpty()) {
                            JSONObject draw = major.optJSONObject("draw");
                            if (draw != null) {
                                JSONArray pics = draw.optJSONArray("items");
                                if (pics != null && pics.length() > 0) {
                                    d.image = C.fix(pics.optJSONObject(0).optString("src", ""));
                                }
                            }
                        }
                    }
                }
                JSONObject stat = modules.optJSONObject("module_stat");
                if (stat != null) {
                    d.like = count(stat.optJSONObject("like"));
                    d.comment = count(stat.optJSONObject("comment"));
                    d.forward = count(stat.optJSONObject("forward"));
                }
                if (!d.uname.isEmpty()) out.add(d);
            } catch (Exception ignore) {
            }
        }
        return out;
    }

    private long count(JSONObject o) {
        return o == null ? 0 : o.optLong("count", 0);
    }

    private void addCards(List<Models.Dynamic> list) {
        int insertAt = listBox.getChildCount();
        if (footer != null && footer.getParent() == listBox) insertAt--;
        for (Models.Dynamic d : list) {
            listBox.addView(dynamicCard(d), insertAt++);
            listBox.addView(Ui.divider(act), insertAt++);
        }
    }

    private View dynamicCard(Models.Dynamic d) {
        LinearLayout card = Ui.vbox(act);
        card.setPadding(Ui.dp(act, 16), Ui.dp(act, 12), Ui.dp(act, 16), Ui.dp(act, 12));

        LinearLayout head = Ui.hbox(act);
        ImageView av = new ImageView(act);
        Ui.clipRounded(av, Ui.dp(act, 18));
        av.setScaleType(ImageView.ScaleType.CENTER_CROP);
        ImageLoader.load(av, d.avatar, Ui.dp(act, 18));
        head.addView(av, new LinearLayout.LayoutParams(Ui.dp(act, 36), Ui.dp(act, 36)));
        LinearLayout col = Ui.vbox(act);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        cp.leftMargin = Ui.dp(act, 10);
        head.addView(col, cp);
        col.addView(Ui.text(act, d.uname, 13, C.TEXT));
        col.addView(Ui.text(act, Ui.fmtTime(d.pubTime), 10.5f, C.SUB));
        card.addView(head, Ui.lpMatch());

        if (!d.text.isEmpty()) {
            TextView t = Ui.text(act, d.text, 13.5f, C.TEXT);
            t.setPadding(0, Ui.dp(act, 8), 0, Ui.dp(act, 4));
            t.setLineSpacing(Ui.dp(act, 3), 1f);
            card.addView(t, Ui.lpMatch());
        }

        if (!d.image.isEmpty()) {
            Ui.AspectFrame box = new Ui.AspectFrame(act);
            box.setRatio(16f / 9f);
            Ui.clipRounded(box, Ui.dp(act, 8));
            ImageView img = new ImageView(act);
            img.setScaleType(ImageView.ScaleType.CENTER_CROP);
            box.addView(img, Ui.fMatch());
            ImageLoader.load(img, d.image);
            if (!d.title.isEmpty()) {
                TextView tag = Ui.text(act, d.title, 11, 0xFFFFFFFF);
                tag.setBackground(Ui.round(0x99000000, Ui.dp(act, 3)));
                tag.setPadding(Ui.dp(act, 6), Ui.dp(act, 3), Ui.dp(act, 6), Ui.dp(act, 3));
                tag.setMaxLines(1);
                tag.setEllipsize(android.text.TextUtils.TruncateAt.END);
                android.widget.FrameLayout.LayoutParams lp = new android.widget.FrameLayout.LayoutParams(
                        android.widget.FrameLayout.LayoutParams.MATCH_PARENT,
                        android.widget.FrameLayout.LayoutParams.WRAP_CONTENT);
                lp.gravity = Gravity.BOTTOM;
                lp.setMargins(Ui.dp(act, 6), 0, Ui.dp(act, 6), Ui.dp(act, 6));
                box.addView(tag, lp);
            }
            LinearLayout.LayoutParams bp = Ui.lpMatch();
            bp.topMargin = Ui.dp(act, 6);
            card.addView(box, bp);
        }

        TextView stat = Ui.text(act, "转发 " + Ui.fmt(d.forward) + "   ·   评论 " + Ui.fmt(d.comment)
                + "   ·   点赞 " + Ui.fmt(d.like), 10.5f, C.SUB);
        stat.setPadding(0, Ui.dp(act, 10), 0, 0);
        card.addView(stat, Ui.lpMatch());
        return card;
    }
}
