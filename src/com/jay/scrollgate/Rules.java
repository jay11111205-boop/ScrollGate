// Copyright (c) 2027 Jay Parmar. All rights reserved. Made by Jay Parmar.
package com.jay.scrollgate;

import java.util.Locale;

/** What counts as a short video feed. Tune here after testing on the phone. */
public final class Rules {
    public static final String AUTHOR = "Made by Jay Parmar";
    public static final String SNAP = "com.snapchat.android";

    public static boolean facebook(String p) { return "com.facebook.katana".equals(p) || "com.facebook.lite".equals(p); }
    public static boolean instagram(String p) { return "com.instagram.android".equals(p) || "com.instagram.lite".equals(p); }
    public static boolean youtube(String p) {
        return "com.google.android.youtube".equals(p) || "app.morphe.android.youtube".equals(p)
                || "app.revanced.android.youtube".equals(p) || "app.rvx.android.youtube".equals(p);
    }
    public static boolean tiktok(String p) {
        return "com.zhiliaoapp.musically".equals(p) || "com.ss.android.ugc.trill".equals(p)
                || "com.zhiliaoapp.musically.go".equals(p);
    }
    public static boolean watched(String p) {
        return facebook(p) || instagram(p) || youtube(p) || tiktok(p) || SNAP.equals(p);
    }

    /** Which pause button covers this app, or null if it is not one we block. */
    public static String group(String p) {
        if (instagram(p)) return "Instagram";
        if (facebook(p)) return "Facebook";
        if (youtube(p)) return "YouTube";
        if (SNAP.equals(p)) return "Snapchat";
        if (tiktok(p)) return "TikTok";
        return urlBar(p) != null ? "Websites" : null;
    }

    /** The id of the address bar in the browsers we check, or null. */
    public static String urlBar(String p) {
        if ("com.android.chrome".equals(p) || "com.brave.browser".equals(p) || "com.microsoft.emmx".equals(p))
            return p + ":id/url_bar";
        if ("com.sec.android.app.sbrowser".equals(p)) return p + ":id/location_bar_edit_text";
        if ("org.mozilla.firefox".equals(p)) return p + ":id/mozac_browser_toolbar_url_view";
        return null;
    }

    public static boolean urlBlocked(CharSequence url) {
        String u = low(url).replaceFirst("^https?://", "").replaceFirst("^(www|m)\\.", "");
        if (u.startsWith("tiktok.com")) return !u.startsWith("tiktok.com/shop");
        return u.startsWith("youtube.com/shorts") || u.startsWith("instagram.com/reel")
                || u.startsWith("facebook.com/reel") || u.startsWith("snapchat.com/spotlight");
    }

    private static String low(CharSequence s) { return s == null ? "" : s.toString().trim().toLowerCase(Locale.ROOT); }

    /** A tab or button: "Reels", "Reels, tab 2 of 6". Not a post that merely mentions the word. */
    static boolean named(CharSequence label, String name) {
        String l = low(label);
        return l.equals(name) || l.startsWith(name + ",") || l.startsWith(name + " tab");
    }

    public static boolean blocked(String pkg, CharSequence label, String id, boolean selected, boolean clicked) {
        String i = low(id);
        boolean hit = selected || clicked;
        if (facebook(pkg))
            return i.contains("reels_viewer") || i.contains("reel_viewer") || hit && (named(label, "reels") || named(label, "reel"));
        if (instagram(pkg))
            return i.contains("clips_viewer") || hit && named(label, "reels");
        if (youtube(pkg))
            return i.contains("reel_recycler") || i.contains("reel_player_page") || i.contains("reel_watch")
                    || hit && named(label, "shorts");
        if (SNAP.equals(pkg))
            return i.contains("spotlight_container") || i.contains("spotlight_view") || hit && named(label, "spotlight");
        return false;
    }

    /** TikTok is only usable inside Shop. */
    public static boolean tiktokAllowed(boolean shopTabSelected, boolean buyButton, boolean videoFeed) {
        return shopTabSelected || buyButton && !videoFeed;
    }
}
