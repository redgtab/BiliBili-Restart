package com.bilirebuild.app;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** 各类列表卡片的统一构建，保证视觉一致。 */
public final class Cards {

    private Cards() {
    }

    public static View videoCard(final Context c, final Models.Video v, final View.OnClickListener onClick) {
        int pad = Ui.dp(c, 14);
        LinearLayout card = Ui.vbox(c);
        card.setPadding(pad, 0, pad, Ui.dp(c, 16));

        Ui.AspectFrame cover = new Ui.AspectFrame(c);
        cover.setRatio(16f / 9f);
        Ui.clipRounded(cover, Ui.dp(c, 8));
        ImageView img = new ImageView(c);
        img.setScaleType(ImageView.ScaleType.CENTER_CROP);
        cover.addView(img, Ui.fMatch());
        ImageLoader.load(img, v.cover);

        if (v.duration > 0) {
            TextView dur = Ui.text(c, Ui.fmtDur(v.duration), 10.5f, 0xFFFFFFFF);
            dur.setBackground(Ui.round(0x99000000, Ui.dp(c, 3)));
            dur.setPadding(Ui.dp(c, 4), Ui.dp(c, 1), Ui.dp(c, 4), Ui.dp(c, 1));
            FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
            p.gravity = Gravity.BOTTOM | Gravity.END;
            p.setMargins(0, 0, Ui.dp(c, 6), Ui.dp(c, 6));
            cover.addView(dur, p);
        }
        TextView play = Ui.text(c, Ui.fmt(v.play) + " 播放", 10.5f, 0xFFFFFFFF);
        play.setBackground(Ui.round(0x99000000, Ui.dp(c, 3)));
        play.setPadding(Ui.dp(c, 4), Ui.dp(c, 1), Ui.dp(c, 4), Ui.dp(c, 1));
        FrameLayout.LayoutParams pp = new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
        pp.gravity = Gravity.BOTTOM | Gravity.START;
        pp.setMargins(Ui.dp(c, 6), 0, 0, Ui.dp(c, 6));
        cover.addView(play, pp);

        card.addView(cover, Ui.lpMatch());

        TextView title = Ui.text(c, v.title, 14, C.TEXT);
        title.setMaxLines(2);
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        title.setLineSpacing(Ui.dp(c, 2), 1f);
        LinearLayout.LayoutParams tp = Ui.lpMatch();
        tp.topMargin = Ui.dp(c, 9);
        card.addView(title, tp);

        TextView sub = Ui.text(c, v.up + "  ·  " + Ui.fmt(v.danmaku) + " 弹幕", 11.5f, C.SUB);
        LinearLayout.LayoutParams sp = Ui.lpMatch();
        sp.topMargin = Ui.dp(c, 6);
        card.addView(sub, sp);

        card.setOnClickListener(onClick);
        return card;
    }

    /** 横向小卡：封面在左，文字在右。 */
    public static View rowCard(final Context c, final Models.Video v, final View.OnClickListener onClick) {
        LinearLayout row = Ui.hbox(c);
        row.setPadding(Ui.dp(c, 14), Ui.dp(c, 10), Ui.dp(c, 14), Ui.dp(c, 10));

        FrameLayout box = new FrameLayout(c);
        Ui.clipRounded(box, Ui.dp(c, 6));
        ImageView img = new ImageView(c);
        img.setScaleType(ImageView.ScaleType.CENTER_CROP);
        box.addView(img, Ui.fMatch());
        ImageLoader.load(img, v.cover);
        if (v.duration > 0) {
            TextView dur = Ui.text(c, Ui.fmtDur(v.duration), 10, 0xFFFFFFFF);
            dur.setBackground(Ui.round(0x99000000, Ui.dp(c, 3)));
            dur.setPadding(Ui.dp(c, 3), 0, Ui.dp(c, 3), 0);
            FrameLayout.LayoutParams p = new FrameLayout.LayoutParams(
                    FrameLayout.LayoutParams.WRAP_CONTENT, FrameLayout.LayoutParams.WRAP_CONTENT);
            p.gravity = Gravity.BOTTOM | Gravity.END;
            p.setMargins(0, 0, Ui.dp(c, 4), Ui.dp(c, 4));
            box.addView(dur, p);
        }
        row.addView(box, new LinearLayout.LayoutParams(Ui.dp(c, 140), Ui.dp(c, 79)));

        LinearLayout right = Ui.vbox(c);
        LinearLayout.LayoutParams rp = new LinearLayout.LayoutParams(0,
                LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        rp.leftMargin = Ui.dp(c, 10);
        row.addView(right, rp);

        TextView title = Ui.text(c, v.title, 13.5f, C.TEXT);
        title.setMaxLines(2);
        title.setEllipsize(android.text.TextUtils.TruncateAt.END);
        right.addView(title);

        TextView sub = Ui.text(c, v.up, 11, C.SUB);
        LinearLayout.LayoutParams sp = Ui.lpMatch();
        sp.topMargin = Ui.dp(c, 6);
        right.addView(sub, sp);

        TextView stat = Ui.text(c, Ui.fmt(v.play) + " 播放  ·  " + Ui.fmt(v.danmaku) + " 弹幕", 11, C.SUB);
        LinearLayout.LayoutParams stp = Ui.lpMatch();
        stp.topMargin = Ui.dp(c, 4);
        right.addView(stat, stp);

        row.setOnClickListener(onClick);
        return row;
    }

    public static TextView sectionTitle(Context c, String s) {
        TextView t = Ui.bold(c, s, 15, C.TEXT);
        t.setPadding(Ui.dp(c, 14), Ui.dp(c, 16), Ui.dp(c, 14), Ui.dp(c, 8));
        return t;
    }

    public static View tip(Context c, String msg) {
        TextView t = Ui.text(c, msg, 12.5f, C.SUB);
        t.setGravity(Gravity.CENTER);
        t.setPadding(Ui.dp(c, 20), Ui.dp(c, 18), Ui.dp(c, 20), Ui.dp(c, 18));
        return t;
    }
}
