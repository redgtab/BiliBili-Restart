package com.bilirebuild.app;

import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

import org.json.JSONObject;

/** 我的：账号信息、历史、收藏、设置。 */
public class MineScreen extends Screen {

    private ImageView avatar;
    private TextView nameView;
    private TextView subView;
    private TextView actionView;
    private boolean built = false;

    public MineScreen(MainActivity a) {
        super(a);
    }

    @Override
    protected View build() {
        LinearLayout root = Ui.vbox(act);
        root.setBackgroundColor(C.BG);

        ScrollView sc = new ScrollView(act);
        sc.setVerticalScrollBarEnabled(false);
        LinearLayout page = Ui.vbox(act);
        sc.addView(page, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                LinearLayout.LayoutParams.WRAP_CONTENT));
        root.addView(sc, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));

        LinearLayout header = Ui.hbox(act);
        header.setPadding(Ui.dp(act, 18), Ui.dp(act, 24), Ui.dp(act, 18), Ui.dp(act, 18));
        avatar = new ImageView(act);
        Ui.clipRounded(avatar, Ui.dp(act, 30));
        avatar.setScaleType(ImageView.ScaleType.CENTER_CROP);
        avatar.setBackground(Ui.round(C.CARD2, Ui.dp(act, 30)));
        header.addView(avatar, new LinearLayout.LayoutParams(Ui.dp(act, 60), Ui.dp(act, 60)));

        LinearLayout col = Ui.vbox(act);
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        cp.leftMargin = Ui.dp(act, 12);
        header.addView(col, cp);
        nameView = Ui.bold(act, "未登录", 17, C.TEXT);
        col.addView(nameView);
        subView = Ui.text(act, "登录后可同步动态、收藏与历史", 11.5f, C.SUB);
        subView.setPadding(0, Ui.dp(act, 4), 0, 0);
        col.addView(subView);

        actionView = Ui.text(act, "登录", 12.5f, 0xFFFFFFFF);
        actionView.setBackground(Ui.round(C.PINK, Ui.dp(act, 15)));
        actionView.setPadding(Ui.dp(act, 16), Ui.dp(act, 6), Ui.dp(act, 16), Ui.dp(act, 6));
        actionView.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (Net.isLoggedIn()) {
                    confirmLogout();
                } else {
                    act.startActivity(new Intent(act, LoginActivity.class));
                }
            }
        });
        header.addView(actionView);
        page.addView(header, Ui.lpMatch());

        page.addView(entry("历史记录", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!Net.isLoggedIn()) {
                    toLogin();
                    return;
                }
                act.push(new HistoryScreen(act));
            }
        }));
        page.addView(entry("我的收藏", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                if (!Net.isLoggedIn()) {
                    toLogin();
                    return;
                }
                act.push(new FavScreen(act));
            }
        }));
        page.addView(entry("开放平台授权（可选）", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showOauth();
            }
        }));
        page.addView(entry("播放设置", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showSettings();
            }
        }));
        page.addView(entry("关于本应用", new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                showAbout();
            }
        }));

        TextView foot = Ui.text(act, "哔哩重构 v1.0.0\n第三方客户端重构示例，登录使用B站扫码授权，"
                + "内容接口来自公开 Web 接口，请遵守平台协议与版权规定。", 11, C.SUB);
        foot.setGravity(Gravity.CENTER);
        foot.setPadding(Ui.dp(act, 24), Ui.dp(act, 30), Ui.dp(act, 24), Ui.dp(act, 30));
        foot.setLineSpacing(Ui.dp(act, 3), 1f);
        page.addView(foot, Ui.lpMatch());
        built = true;
        refresh();
        return root;
    }

    private View entry(String text, View.OnClickListener l) {
        LinearLayout row = Ui.hbox(act);
        row.setPadding(Ui.dp(act, 18), Ui.dp(act, 16), Ui.dp(act, 18), Ui.dp(act, 16));
        row.addView(Ui.text(act, text, 14.5f, C.TEXT),
                new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        row.addView(Ui.text(act, "›", 18, C.SUB));
        row.setOnClickListener(l);
        LinearLayout wrap = Ui.vbox(act);
        wrap.addView(row, Ui.lpMatch());
        wrap.addView(Ui.divider(act), Ui.lpMatch());
        return wrap;
    }

    @Override
    public void onShow() {
        if (built) refresh();
    }

    private void refresh() {
        if (Net.isLoggedIn()) {
            nameView.setText(Session.uname().isEmpty() ? "已登录" : Session.uname());
            subView.setText("UID " + Session.get("uid", "-"));
            actionView.setText("退出登录");
            actionView.setBackground(Ui.roundStroke(0x00000000, Ui.dp(act, 15), C.LINE, Ui.dp(act, 1)));
            actionView.setTextColor(C.SUB);
            ImageLoader.load(avatar, Session.face(), Ui.dp(act, 30));
            new Thread(new Runnable() {
                @Override
                public void run() {
                    try {
                        JSONObject data = Net.api("/x/web-interface/nav", null, false)
                                .optJSONObject("data");
                        if (data != null && data.optBoolean("isLogin", false)) {
                            final String uname = data.optString("uname", "");
                            final String face = C.fix(data.optString("face", ""));
                            final String mid = data.optString("mid", "");
                            Session.saveLogin(Net.dumpCookies(), data.optLong("mid", 0),
                                    uname, face, data.optJSONObject("level_info") == null ? 0
                                            : data.optJSONObject("level_info").optInt("current_level", 0));
                            Session.put("uid", mid);
                            act.runOnUiThread(new Runnable() {
                                @Override
                                public void run() {
                                    nameView.setText(uname);
                                    subView.setText("UID " + mid);
                                    ImageLoader.load(avatar, face, Ui.dp(act, 30));
                                }
                            });
                        }
                    } catch (Exception ignore) {
                    }
                }
            }).start();
        } else {
            nameView.setText("未登录");
            subView.setText("登录后可同步动态、收藏与历史");
            actionView.setText("登录");
            actionView.setTextColor(0xFFFFFFFF);
            actionView.setBackground(Ui.round(C.PINK, Ui.dp(act, 15)));
            avatar.setImageDrawable(null);
        }
    }

    private void toLogin() {
        act.startActivity(new Intent(act, LoginActivity.class));
    }

    private void confirmLogout() {
        new AlertDialog.Builder(act)
                .setTitle("退出登录")
                .setMessage("退出后需要重新扫码登录，确定退出吗？")
                .setNegativeButton("取消", null)
                .setPositiveButton("退出", new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        Net.clearCookies();
                        Session.clearLogin();
                        Session.put("uid", "");
                        refresh();
                    }
                })
                .show();
    }

    private void showOauth() {
        new AlertDialog.Builder(act)
                .setTitle("关于官方开放平台授权")
                .setMessage("官方开放平台采用 OAuth 2.0，需要你自己在开放平台创建应用拿到 client_id，"
                        + "并用服务端完成 code 换 token（App Secret 不能写进客户端）。\n\n"
                        + "该通道只能访问官方开放的内容接口，无法获取关注动态、私信、收藏等个人数据，"
                        + "因此本版本默认使用扫码登录覆盖账号能力，此处仅保留授权入口说明。")
                .setPositiveButton("知道了", null)
                .show();
    }

    private void showSettings() {
        final String[] items = {"画质：流畅 360P", "画质：清晰 480P", "画质：高清 720P", "清空图片缓存"};
        int current = 0;
        int qn = Session.getInt("qn", 64);
        if (qn == 16) current = 0;
        else if (qn == 32) current = 1;
        else current = 2;
        new AlertDialog.Builder(act)
                .setTitle("播放设置")
                .setSingleChoiceItems(items, current, new DialogInterface.OnClickListener() {
                    @Override
                    public void onClick(DialogInterface d, int which) {
                        if (which == 0) Session.putInt("qn", 16);
                        else if (which == 1) Session.putInt("qn", 32);
                        else if (which == 2) Session.putInt("qn", 64);
                        else {
                            ImageLoader.clearDisk(act);
                            android.widget.Toast.makeText(act, "图片缓存已清空",
                                    android.widget.Toast.LENGTH_SHORT).show();
                        }
                        d.dismiss();
                    }
                })
                .show();
    }

    private void showAbout() {
        new AlertDialog.Builder(act)
                .setTitle("关于哔哩重构")
                .setMessage("版本 1.0.0（Android 8.1+）\n\n"
                        + "· 内容来自 B 站公开 Web 接口，只读浏览\n"
                        + "· 登录采用扫码授权，凭证仅保存在本机\n"
                        + "· 播放使用系统 MediaPlayer，画质受接口与版权限制\n"
                        + "· 本项目用于客户端二次重构练习，与哔哩哔哩官方无关")
                .setPositiveButton("知道了", null)
                .show();
    }
}
