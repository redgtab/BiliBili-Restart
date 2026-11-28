package com.bilirebuild.app;

import android.app.Activity;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;

import org.json.JSONObject;

/** 扫码登录：官方 passport 二维码接口，回调后把 Cookie 落到本机。 */
public class LoginActivity extends Activity {

    private ImageView qrView;
    private TextView status;
    private String qrKey = "";
    private final Handler ui = new Handler(Looper.getMainLooper());
    private boolean polling = false;
    private boolean finished = false;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Net.init();
        Session.init(this);

        LinearLayout root = Ui.vbox(this);
        root.setBackgroundColor(C.BG);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(Ui.dp(this, 20), Ui.dp(this, 40), Ui.dp(this, 20), Ui.dp(this, 20));

        TextView title = Ui.bold(this, "扫码登录", 20, C.TEXT);
        title.setGravity(Gravity.CENTER);
        root.addView(title, Ui.lpMatch());

        TextView tip = Ui.text(this, "使用哔哩哔哩手机客户端扫码，登录凭证只保存在本机", 11.5f, C.SUB);
        tip.setGravity(Gravity.CENTER);
        tip.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 20));
        root.addView(tip, Ui.lpMatch());

        LinearLayout card = Ui.vbox(this);
        card.setGravity(Gravity.CENTER);
        card.setBackground(Ui.round(0xFFFFFFFF, Ui.dp(this, 12)));
        card.setPadding(Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16));
        qrView = new ImageView(this);
        qrView.setScaleType(ImageView.ScaleType.FIT_CENTER);
        card.addView(qrView, new LinearLayout.LayoutParams(Ui.dp(this, 220), Ui.dp(this, 220)));
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        cp.topMargin = Ui.dp(this, 10);
        root.addView(card, cp);

        status = Ui.text(this, "正在获取二维码…", 12.5f, C.SUB);
        status.setGravity(Gravity.CENTER);
        status.setPadding(0, Ui.dp(this, 18), 0, 0);
        root.addView(status, Ui.lpMatch());

        TextView refresh = Ui.text(this, "刷新二维码", 12.5f, C.PINK);
        refresh.setGravity(Gravity.CENTER);
        refresh.setPadding(0, Ui.dp(this, 14), 0, 0);
        refresh.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                fetchQr();
            }
        });
        root.addView(refresh, Ui.lpMatch());

        TextView close = Ui.text(this, "返回", 13, C.SUB);
        close.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams clp = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        clp.topMargin = Ui.dp(this, 36);
        close.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        root.addView(close, clp);

        setContentView(root);
        fetchQr();
    }

    private void fetchQr() {
        status.setText("正在获取二维码…");
        qrView.setImageDrawable(null);
        polling = false;
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    JSONObject d = new JSONObject(Net.get(
                            "https://passport.bilibili.com/x/passport-login/web/qrcode/generate"))
                            .optJSONObject("data");
                    if (d == null) throw new IllegalStateException("二维码接口无数据");
                    qrKey = d.optString("qrcode_key", "");
                    String url = d.optString("url", "");
                    byte[] png = Net.getBytes(url);
                    final Bitmap bm = BitmapFactory.decodeByteArray(png, 0, png.length);
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            if (bm != null) qrView.setImageBitmap(bm);
                            status.setText("请用哔哩哔哩 App 扫码");
                            polling = true;
                            pollLoop();
                        }
                    });
                } catch (final Exception e) {
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            status.setText("二维码获取失败：" + e.getMessage());
                        }
                    });
                }
            }
        }).start();
    }

    private void pollLoop() {
        if (!polling || finished) return;
        new Thread(new Runnable() {
            @Override
            public void run() {
                try {
                    final JSONObject d = new JSONObject(Net.get(
                            "https://passport.bilibili.com/x/passport-login/web/qrcode/poll?qrcode_key="
                                    + Net.enc(qrKey))).optJSONObject("data");
                    ui.post(new Runnable() {
                        @Override
                        public void run() {
                            handlePoll(d);
                        }
                    });
                } catch (Exception e) {
                    ui.postDelayed(new Runnable() {
                        @Override
                        public void run() {
                            pollLoop();
                        }
                    }, 2500);
                }
            }
        }).start();
    }

    private void handlePoll(JSONObject d) {
        if (!polling || finished) return;
        int code = d == null ? -1 : d.optInt("code", -1);
        if (code == 0) {
            polling = false;
            status.setText("登录成功，正在同步账号信息…");
            finishLogin();
            return;
        }
        if (code == 86101) {
            status.setText("请用哔哩哔哩 App 扫码");
        } else if (code == 86090) {
            status.setText("已扫码，请在手机上确认登录");
        } else if (code == 86038) {
            status.setText("二维码已过期，请点击刷新");
            polling = false;
            return;
        } else {
            status.setText("等待扫码…");
        }
        ui.postDelayed(new Runnable() {
            @Override
            public void run() {
                pollLoop();
            }
        }, 2200);
    }

    private void finishLogin() {
        new Thread(new Runnable() {
            @Override
            public void run() {
                String cookies = Net.dumpCookies();
                Net.clearCookies();
                Net.restore(cookies);
                long mid = 0;
                String uname = "";
                String face = "";
                int level = 0;
                try {
                    JSONObject data = Net.api("/x/web-interface/nav", null, false)
                            .optJSONObject("data");
                    if (data != null) {
                        mid = data.optLong("mid", 0);
                        uname = data.optString("uname", "");
                        face = C.fix(data.optString("face", ""));
                        JSONObject li = data.optJSONObject("level_info");
                        if (li != null) level = li.optInt("current_level", 0);
                    }
                } catch (Exception ignore) {
                }
                Session.saveLogin(Net.dumpCookies(), mid, uname, face, level);
                Session.put("uid", String.valueOf(mid));
                final String fu = uname;
                ui.post(new Runnable() {
                    @Override
                    public void run() {
                        finished = true;
                        Toast.makeText(LoginActivity.this, "登录成功" + (fu.isEmpty() ? "" : "：" + fu),
                                Toast.LENGTH_SHORT).show();
                        finish();
                    }
                });
            }
        }).start();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        polling = false;
        ui.removeCallbacksAndMessages(null);
    }
}
