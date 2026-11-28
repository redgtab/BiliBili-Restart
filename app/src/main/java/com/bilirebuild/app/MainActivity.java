package com.bilirebuild.app;

import android.app.Activity;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

import java.util.ArrayList;
import java.util.List;

public class MainActivity extends Activity {

    private FrameLayout content;
    private Screen[] roots;
    private TextView[] navs;
    private final List<Screen> stack = new ArrayList<>();
    private int current = 0;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        Net.init();
        Session.init(this);
        ImageLoader.init(this);
        Net.restore(Session.cookie());

        LinearLayout root = Ui.vbox(this);
        root.setBackgroundColor(C.BG);

        content = new FrameLayout(this);
        root.addView(content, new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT, 0, 1f));
        root.addView(buildNav(), new LinearLayout.LayoutParams(LinearLayout.LayoutParams.MATCH_PARENT,
                Ui.dp(this, 54)));
        setContentView(root);

        roots = new Screen[]{
                new HomeScreen(this),
                new DynamicScreen(this),
                new LiveScreen(this),
                new MessageScreen(this),
                new MineScreen(this)
        };
        showRoot(0);
    }

    private View buildNav() {
        LinearLayout bar = Ui.hbox(this);
        bar.setBackgroundColor(0xFF17171A);
        bar.setPadding(0, 0, 0, 0);
        String[] names = {"首页", "动态", "直播", "消息", "我的"};
        navs = new TextView[names.length];
        for (int i = 0; i < names.length; i++) {
            final int idx = i;
            TextView t = Ui.text(this, names[i], 13, C.SUB);
            t.setGravity(Gravity.CENTER);
            t.setTypeface(android.graphics.Typeface.DEFAULT_BOLD);
            t.setOnClickListener(new View.OnClickListener() {
                @Override
                public void onClick(View v) {
                    if (stack.isEmpty() && current == idx) return;
                    showRoot(idx);
                }
            });
            navs[i] = t;
            bar.addView(t, new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.MATCH_PARENT, 1f));
        }
        updateNav();
        return bar;
    }

    private void updateNav() {
        if (navs == null) return;
        for (int i = 0; i < navs.length; i++) {
            navs[i].setTextColor(i == current ? C.PINK : C.SUB);
        }
    }

    public void showRoot(int idx) {
        if (stack.size() > 0) {
            stack.get(stack.size() - 1).onHide();
            stack.clear();
        }
        if (roots[current] != null) roots[current].onHide();
        current = idx;
        Screen s = roots[idx];
        content.removeAllViews();
        content.addView(s.getView(), Ui.fMatch());
        s.onShow();
        updateNav();
    }

    public void push(Screen s) {
        stack.add(s);
        content.removeAllViews();
        content.addView(s.getView(), Ui.fMatch());
        s.onShow();
    }

    public void pop() {
        if (stack.isEmpty()) return;
        Screen s = stack.remove(stack.size() - 1);
        s.onHide();
        content.removeAllViews();
        if (stack.isEmpty()) {
            Screen r = roots[current];
            content.addView(r.getView(), Ui.fMatch());
            r.onShow();
        } else {
            Screen top = stack.get(stack.size() - 1);
            content.addView(top.getView(), Ui.fMatch());
            top.onShow();
        }
    }

    @Override
    public void onBackPressed() {
        if (!stack.isEmpty()) {
            pop();
            return;
        }
        if (current != 0) {
            showRoot(0);
            return;
        }
        super.onBackPressed();
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        for (Screen s : roots) {
            if (s != null) s.onDestroy();
        }
    }
}
