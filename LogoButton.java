package com.levilauncher.ingamebrowser;

import android.content.Context;
import android.graphics.Outline;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewConfiguration;
import android.view.ViewGroup;
import android.view.ViewOutlineProvider;
import android.widget.FrameLayout;
import android.widget.ImageView;

final class LogoButton extends ImageView {
    interface Listener {
        void onTap();
        void onMoved(int xDp, int yDp);
    }

    private final Listener listener;
    private final int slop;
    private float downX, downY, lastX, lastY;
    private boolean dragging;

    LogoButton(Context context, Listener listener) {
        super(context);
        this.listener = listener;
        this.slop = ViewConfiguration.get(context).getScaledTouchSlop();
        setImageBitmap(BrowserLogo.bitmap());
        setScaleType(ScaleType.FIT_XY);
        setClipToOutline(true);
        setOutlineProvider(new ViewOutlineProvider() {
            @Override public void getOutline(View view, Outline outline) {
                outline.setOval(0, 0, view.getWidth(), view.getHeight());
            }
        });
        setElevation(6f * context.getResources().getDisplayMetrics().density);
    }

    @Override
    public boolean onTouchEvent(MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                downX = lastX = e.getRawX();
                downY = lastY = e.getRawY();
                dragging = false;
                return true;
            case MotionEvent.ACTION_MOVE: {
                float rx = e.getRawX(), ry = e.getRawY();
                if (!dragging && Math.hypot(rx - downX, ry - downY) > slop) {
                    dragging = true;
                    lastX = rx;
                    lastY = ry;
                } else if (dragging) {
                    moveBy(rx - lastX, ry - lastY);
                    lastX = rx;
                    lastY = ry;
                }
                return true;
            }
            case MotionEvent.ACTION_UP:
                if (dragging) reportMoved(); else listener.onTap();
                dragging = false;
                return true;
            case MotionEvent.ACTION_CANCEL:
                dragging = false;
                return true;
        }
        return super.onTouchEvent(e);
    }

    private void moveBy(float dx, float dy) {
        ViewGroup.LayoutParams raw = getLayoutParams();
        if (!(raw instanceof FrameLayout.LayoutParams) || !(getParent() instanceof View)) return;
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) raw;
        View p = (View) getParent();
        int maxX = Math.max(0, p.getWidth() - getWidth());
        int maxY = Math.max(0, p.getHeight() - getHeight());
        lp.leftMargin = Math.max(0, Math.min(lp.leftMargin + Math.round(dx), maxX));
        lp.topMargin = Math.max(0, Math.min(lp.topMargin + Math.round(dy), maxY));
        setLayoutParams(lp);
    }

    private void reportMoved() {
        ViewGroup.LayoutParams raw = getLayoutParams();
        if (!(raw instanceof FrameLayout.LayoutParams)) return;
        FrameLayout.LayoutParams lp = (FrameLayout.LayoutParams) raw;
        float d = getResources().getDisplayMetrics().density;
        listener.onMoved(Math.round(lp.leftMargin / d), Math.round(lp.topMargin / d));
    }
}
