package com.levilauncher.ingamebrowser;

import java.util.HashSet;
import java.util.Set;

public final class AdblockFilter {
    private static final Set<String> BLOCKED_HOSTS = new HashSet<>();
    static {
        String[] hosts = {
            "doubleclick.net", "googlesyndication.com", "googleadservices.com",
            "adservice.google.com", "google-analytics.com", "googletagmanager.com",
            "googletagservices.com", "adnxs.com", "adsrvr.org", "taboola.com",
            "outbrain.com", "pubmatic.com", "rubiconproject.com", "criteo.com",
            "criteo.net", "scorecardresearch.com", "quantserve.com", "moatads.com",
            "adform.net", "casalemedia.com", "openx.net", "bidswitch.net",
            "amazon-adsystem.com", "connect.facebook.net", "mathtag.com",
            "yieldmo.com", "smartadserver.com", "media.net", "serving-sys.com",
            "zedo.com", "adtech.de", "advertising.com", "revcontent.com",
            "mgid.com", "propellerads.com", "popads.net", "exoclick.com",
            "trafficjunky.net", "adcolony.com", "unityads.unity3d.com",
            "applovin.com"
        };
        for (String h : hosts) BLOCKED_HOSTS.add(h);
    }

    private AdblockFilter() {}

    public static boolean isBlocked(String host) {
        if (host == null) return false;
        host = host.toLowerCase();
        if (BLOCKED_HOSTS.contains(host)) return true;
        for (String blocked : BLOCKED_HOSTS) {
            if (host.endsWith("." + blocked)) return true;
        }
        return false;
    }

    public static void addCustomHost(String host) {
        if (host != null && !host.isEmpty()) BLOCKED_HOSTS.add(host.toLowerCase());
    }
}
