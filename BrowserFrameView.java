package com.levilauncher.ingamebrowser;

import android.content.Context;
import android.graphics.Color;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.ViewParent;
import android.webkit.WebSettings;
import android.webkit.WebView;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.TextView;

public class BrowserFrameView extends LinearLayout {

    public static final int MIN_WIDTH_DP = 180;
    public static final int MIN_HEIGHT_DP = 200;
    public static final int MAX_WIDTH_DP = 2000;
    public static final int MAX_HEIGHT_DP = 2000;
    private static final int TITLE_BAR_HEIGHT_DP = 32;
    private static final int HANDLE_SIZE_DP = 22;

    public interface OnBoundsCommittedListener {
        void onBoundsCommitted(int xDp, int yDp, int widthDp, int heightDp);
    }

    private final WebView webView;
    private final AdblockWebViewClient client = new AdblockWebViewClient();
    private OnBoundsCommittedListener boundsListener;

    private float dragLastX, dragLastY;
    private int xDp, yDp, widthDp = 340, heightDp = 460;

    public BrowserFrameView(Context context) {
        super(context);
        setOrientation(VERTICAL);
        setBackgroundColor(Color.parseColor("#111827"));

        LinearLayout titleBar = new LinearLayout(context);
        titleBar.setOrientation(HORIZONTAL);
        titleBar.setGravity(Gravity.CENTER_VERTICAL);
        titleBar.setBackgroundColor(Color.parseColor("#000000"));
        titleBar.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, dp(TITLE_BAR_HEIGHT_DP)));
        titleBar.setPadding(dp(8), 0, dp(8), 0);

        TextView titleLabel = new TextView(context);
        titleLabel.setText("wanna search something?");
        titleLabel.setTextColor(Color.WHITE);
        titleLabel.setTextSize(11f);
        titleLabel.setLayoutParams(new LinearLayout.LayoutParams(0, LayoutParams.WRAP_CONTENT, 1f));
        titleBar.addView(titleLabel);

        TextView closeBtn = new TextView(context);
        closeBtn.setText("\u2715");
        closeBtn.setTextColor(Color.parseColor("#9ca3af"));
        closeBtn.setPadding(dp(10), dp(4), dp(10), dp(4));
        closeBtn.setOnClickListener(v -> BrowserOverlayManager.hide());
        titleBar.addView(closeBtn);

        addView(titleBar);

        FrameLayout body = new FrameLayout(context);
        body.setLayoutParams(new LayoutParams(LayoutParams.MATCH_PARENT, 0, 1f));

        webView = new WebView(context);
        webView.setWebViewClient(client);
        WebSettings s = webView.getSettings();
        s.setJavaScriptEnabled(true);
        s.setDomStorageEnabled(true);
        s.setLoadWithOverviewMode(true);
        s.setUseWideViewPort(true);
        body.addView(webView, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        View resizeHandle = new View(context);
        resizeHandle.setBackgroundColor(Color.WHITE);
        FrameLayout.LayoutParams handleLp = new FrameLayout.LayoutParams(dp(HANDLE_SIZE_DP), dp(HANDLE_SIZE_DP));
        handleLp.gravity = Gravity.BOTTOM | Gravity.END;
        body.addView(resizeHandle, handleLp);

        addView(body);

        titleBar.setOnTouchListener(this::onTitleBarTouch);
        resizeHandle.setOnTouchListener(this::onResizeHandleTouch);
    }

    public void loadUrl(String url) { webView.loadUrl(url); }
    public void setAdblockEnabled(boolean enabled) { client.setAdblockEnabled(enabled); }
    public void setOnBoundsCommittedListener(OnBoundsCommittedListener listener) { boundsListener = listener; }

    public void setShown(boolean shown) {
        setVisibility(shown ? VISIBLE : GONE);
        if (shown) webView.onResume(); else webView.onPause();
    }

    public void destroyWebView() {
        webView.stopLoading();
        webView.destroy();
    }

    public void detachFromParent() {
        ViewParent parent = getParent();
        if (parent instanceof ViewGroup) ((ViewGroup) parent).removeView(this);
    }

    public void setBoundsDp(int newXDp, int newYDp, int newWidthDp, int newHeightDp) {
        widthDp = clamp(newWidthDp, MIN_WIDTH_DP, MAX_WIDTH_DP);
        heightDp = clamp(newHeightDp, MIN_HEIGHT_DP, MAX_HEIGHT_DP);

        int maxXDp = Integer.MAX_VALUE;
        int maxYDp = Integer.MAX_VALUE;
        ViewParent parentView = getParent();
        if (parentView instanceof View) {
            View parent = (View) parentView;
            if (parent.getWidth() > 0) maxXDp = Math.max(0, pxToDp(parent.getWidth()) - widthDp);
            if (parent.getHeight() > 0) maxYDp = Math.max(0, pxToDp(parent.getHeight()) - heightDp);
        }
        xDp = clamp(newXDp, 0, maxXDp);
        yDp = clamp(newYDp, 0, maxYDp);

        ViewGroup.LayoutParams current = getLayoutParams();
        FrameLayout.LayoutParams lp = current instanceof FrameLayout.LayoutParams
                ? (FrameLayout.LayoutParams) current : new FrameLayout.LayoutParams(0, 0);
        lp.width = dp(widthDp);
        lp.height = dp(heightDp);
        lp.leftMargin = dp(xDp);
        lp.topMargin = dp(yDp);
        lp.gravity = Gravity.TOP | Gravity.START;
        setLayoutParams(lp);
    }

    private void commitBounds() {
        if (boundsListener != null) boundsListener.onBoundsCommitted(xDp, yDp, widthDp, heightDp);
    }

    private boolean onTitleBarTouch(View v, MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                dragLastX = e.getRawX();
                dragLastY = e.getRawY();
                return true;
            case MotionEvent.ACTION_MOVE:
                setBoundsDp(xDp + pxToDp(e.getRawX() - dragLastX), yDp + pxToDp(e.getRawY() - dragLastY), widthDp, heightDp);
                dragLastX = e.getRawX();
                dragLastY = e.getRawY();
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                commitBounds();
                return true;
        }
        return false;
    }

    private boolean onResizeHandleTouch(View v, MotionEvent e) {
        switch (e.getActionMasked()) {
            case MotionEvent.ACTION_DOWN:
                dragLastX = e.getRawX();
                dragLastY = e.getRawY();
                return true;
            case MotionEvent.ACTION_MOVE:
                setBoundsDp(xDp, yDp, widthDp + pxToDp(e.getRawX() - dragLastX), heightDp + pxToDp(e.getRawY() - dragLastY));
                dragLastX = e.getRawX();
                dragLastY = e.getRawY();
                return true;
            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_CANCEL:
                commitBounds();
                return true;
        }
        return false;
    }

    private int clamp(int v, int min, int max) { return Math.max(min, Math.min(v, max)); }
    private int dp(int value) { return Math.round(value * getResources().getDisplayMetrics().density); }
    private int pxToDp(float px) { return Math.round(px / getResources().getDisplayMetrics().density); }
}
