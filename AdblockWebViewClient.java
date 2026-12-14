package com.levilauncher.ingamebrowser;

import android.net.Uri;
import android.webkit.WebResourceRequest;
import android.webkit.WebResourceResponse;
import android.webkit.WebView;
import android.webkit.WebViewClient;
import java.io.ByteArrayInputStream;

public class AdblockWebViewClient extends WebViewClient {
    private volatile boolean adblockEnabled = true;
    private int blockedCount = 0;

    public void setAdblockEnabled(boolean enabled) { adblockEnabled = enabled; }
    public boolean isAdblockEnabled() { return adblockEnabled; }
    public int getBlockedCount() { return blockedCount; }
    public void resetBlockedCount() { blockedCount = 0; }

    @Override
    public WebResourceResponse shouldInterceptRequest(WebView view, WebResourceRequest request) {
        if (adblockEnabled) {
            Uri uri = request.getUrl();
            if (AdblockFilter.isBlocked(uri.getHost())) {
                blockedCount++;
                return new WebResourceResponse("text/plain", "UTF-8",
                        new ByteArrayInputStream(new byte[0]));
            }
        }
        return super.shouldInterceptRequest(view, request);
    }
}
