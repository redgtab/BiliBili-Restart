package com.bilirebuild.app;

import android.view.View;

/** 屏幕基类：懒构建视图，配合 MainActivity 的栈式导航。 */
public abstract class Screen {

    protected final MainActivity act;
    private View view;

    protected Screen(MainActivity a) {
        this.act = a;
    }

    public View getView() {
        if (view == null) view = build();
        return view;
    }

    protected abstract View build();

    public void onShow() {
    }

    public void onHide() {
    }

    public void onDestroy() {
    }
}
