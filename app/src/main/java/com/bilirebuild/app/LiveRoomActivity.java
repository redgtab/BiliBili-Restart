package com.bilirebuild.app;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.View;
import android.widget.LinearLayout;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.VideoView;

import org.json.JSONArray;
import org.json.JSONObject;

import java.util.HashMap;
import java.util.Map;

/** 直播间：直接拉取 HLS 播放地址播放，实时弹幕暂未接入 WebSocket。 */
public class LiveRoomActivity extends Activity {

    private long roomId = 0;
    private String title = "";
    private VideoView player;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Net.init();
        Session.init(this);
        Net.restore(Session.cookie());

        roomId = getIntent().getLongExtra("roomId", 0);
        title = getIntent().getStringExtra("title");
        if (title == null) title = "";

        LinearLayout root = Ui.vbox(this);
        root.setBackgroundColor(C.BG);

        Ui.AspectFrame box = new Ui.AspectFrame(this);
        box.setRatio(16f / 9f);
        box.setBackgroundColor(Color.BLACK);
        player = new VideoView(this);
        box.addView(player, Ui.fMatch());

        LinearLayout overlay = Ui.hbox(this);
        overlay.setPadding(Ui.dp(this, 10), Ui.dp(this, 8), Ui.dp(this, 10), Ui.dp(this, 8));
        TextView back = Ui.text(this, "‹", 24, 0xFFFFFFFF);
        back.setShadowLayer(3, 1, 1, 0xFF000000);
        back.setPadding(Ui.dp(this, 8), 0, Ui.dp(this, 8), 0);
        back.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                finish();
            }
        });
        overlay.addView(back);
        TextView t = Ui.text(this, title, 12.5f, 0xFFFFFFFF);
        t.setShadowLayer(3, 1, 1, 0xFF000000);
        t.setMaxLines(1);
        overlay.addView(t, new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f));
        box.addView(overlay, Ui.fWrapTop());
        root.addView(box, Ui.lpMatch());

        TextView info = Ui.text(this, "正在获取直播流…", 12.5f, C.SUB);
        info.setPadding(Ui.dp(this, 14), Ui.dp(this, 12), Ui.dp(this, 14), Ui.dp(this, 6));
        root.addView(info, Ui.lpMatch());

        TextView open = Ui.text(this, "在浏览器中打开直播间", 12.5f, C.PINK);
        open.setPadding(Ui.dp(this, 14), Ui.dp(this, 10), Ui.dp(this, 14), Ui.dp(this, 10));
        open.setOnClickListener(new View.OnClickListener() {
            @Override
            public void onClick(View v) {
                Intent i = new Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://live.bilibili.com/" + roomId));
                startActivity(i);
            }
        });
        root.addView(open, Ui.lpMatch());

        TextView tip = Ui.text(this, "提示：直播实时弹幕需要常驻 WebSocket 连接，当前版本未接入；"
                + "画面为服务端下发的主流清晰度。", 11.5f, C.SUB);
        tip.setPadding(Ui.dp(this, 14), Ui.dp(this, 8), Ui.dp(this, 14), 0);
        tip.setLineSpacing(Ui.dp(this, 3), 1f);
        root.addView(tip, Ui.lpMatch());

        setContentView(root);
        loadStream(info);
    }

    private void loadStream(final TextView info) {
        new Thread(new Runnable() {
            @Override
            public void run() {
                String url = null;
                String err = null;
                try {
                    JSONObject data = Net.apiHost(C.LIVE_API, "/xlive/web-room/v2/index/getRoomPlayInfo",
                            Net.params("room_id", String.valueOf(roomId), "protocol", "0,1",
                                    "format", "0,1,2", "codec", "0,1", "qn", "10000",
                                    "platform", "web", "ptype", "8"),
                            false).optJSONObject("data");
                    url = pickUrl(data);
                } catch (Exception e) {
                    err = e.getMessage();
                }
                final String fu = url;
                final String fe = err;
                runOnUiThread(new Runnable() {
                    @Override
                    public void run() {
                        if (fu == null) {
                            info.setText("拉流失败" + (fe == null ? "" : "：" + fe) + "，可点击下方按钮在浏览器观看");
                            return;
                        }
                        Map<String, String> headers = new HashMap<>();
                        headers.put("Referer", "https://live.bilibili.com/");
                        headers.put("User-Agent", C.UA);
                        player.setVideoURI(Uri.parse(fu), headers);
                        player.setOnPreparedListener(new android.media.MediaPlayer.OnPreparedListener() {
                            @Override
                            public void onPrepared(android.media.MediaPlayer mp) {
                                info.setText("正在播放 · " + title);
                                player.start();
                            }
                        });
                        player.setOnErrorListener(new android.media.MediaPlayer.OnErrorListener() {
                            @Override
                            public boolean onError(android.media.MediaPlayer mp, int what, int extra) {
                                Toast.makeText(LiveRoomActivity.this, "播放失败，可尝试浏览器观看",
                                        Toast.LENGTH_SHORT).show();
                                return true;
                            }
                        });
                    }
                });
            }
        }).start();
    }

    private String pickUrl(JSONObject data) {
        if (data == null) return null;
        JSONObject info = data.optJSONObject("playurl_info");
        if (info == null) return null;
        JSONObject playurl = info.optJSONObject("playurl");
        if (playurl == null) return null;
        JSONArray streams = playurl.optJSONArray("stream");
        if (streams == null) return null;
        for (int i = 0; i < streams.length(); i++) {
            JSONObject st = streams.optJSONObject(i);
            if (st == null) continue;
            JSONArray formats = st.optJSONArray("format");
            if (formats == null) continue;
            for (int j = 0; j < formats.length(); j++) {
                JSONObject fm = formats.optJSONObject(j);
                if (fm == null) continue;
                JSONArray codecs = fm.optJSONArray("codec");
                if (codecs == null) continue;
                for (int k = 0; k < codecs.length(); k++) {
                    JSONObject cd = codecs.optJSONObject(k);
                    if (cd == null) continue;
                    JSONArray urls = cd.optJSONArray("url_info");
                    if (urls == null || urls.length() == 0) continue;
                    JSONObject u = urls.optJSONObject(0);
                    String host = u.optString("host", "");
                    String baseUrl = u.optString("base_url", "");
                    String extra = u.optString("extra", "");
                    if (!host.isEmpty() && !baseUrl.isEmpty()) {
                        return host + baseUrl + extra;
                    }
                }
            }
        }
        return null;
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        try {
            if (player != null) player.stopPlayback();
        } catch (Exception ignore) {
        }
    }
}
