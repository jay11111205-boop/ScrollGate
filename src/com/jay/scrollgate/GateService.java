// Copyright (c) 2027 Jay Parmar. All rights reserved. Made by Jay Parmar.
package com.jay.scrollgate;

import android.accessibilityservice.AccessibilityService;
import android.content.SharedPreferences;
import android.os.Handler;
import android.os.Looper;
import android.os.PowerManager;
import android.os.SystemClock;
import android.view.accessibility.AccessibilityEvent;
import android.view.accessibility.AccessibilityNodeInfo;
import android.widget.Toast;
import java.util.Locale;

public class GateService extends AccessibilityService {
    private final Handler handler = new Handler(Looper.getMainLooper());
    private final Limiter limiter = new Limiter();
    private long lastAct, lastScan, tiktokBadSince;

    private boolean paused(String pkg) {
        String group = Rules.group(pkg);
        return group != null && Store.pausedFor(this, group) > 0;
    }

    private final Runnable tick = new Runnable() {
        @Override public void run() {
            try { watch(); } catch (RuntimeException e) { android.util.Log.w("ScrollGate", e); }
            handler.postDelayed(this, 400);
        }
    };

    @Override protected void onServiceConnected() {
        SharedPreferences p = Store.prefs(this);
        limiter.start = p.getLong("start", 0);
        limiter.lastSeen = p.getLong("lastSeen", 0);
        limiter.lockUntil = p.getLong("lockUntil", 0);
        handler.removeCallbacks(tick);
        handler.post(tick);
    }

    private void watch() {
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null || !getSystemService(PowerManager.class).isInteractive()) return;
        String pkg = String.valueOf(root.getPackageName());
        long now = SystemClock.elapsedRealtime();
        if (paused(pkg)) return;
        if (Rules.SNAP.equals(pkg) && snapLimit(now)) return;
        check(root, pkg);
    }

    private boolean snapLimit(long now) {
        boolean close = limiter.seen(now);
        Store.prefs(this).edit().putLong("start", limiter.start).putLong("lastSeen", limiter.lastSeen)
                .putLong("lockUntil", limiter.lockUntil).apply();
        if (close) {
            performGlobalAction(GLOBAL_ACTION_HOME);
            long s = limiter.lockedFor(now) / 1000;
            say("Snapchat locked for " + (s / 60) + ":" + String.format(Locale.US, "%02d", s % 60));
        }
        return close;
    }

    @Override public void onAccessibilityEvent(AccessibilityEvent e) {
        try {
            String pkg = String.valueOf(e.getPackageName());
            if (guard(pkg)) return;
            if (Rules.group(pkg) == null || paused(pkg)) return;
            if (e.getEventType() == AccessibilityEvent.TYPE_VIEW_CLICKED) {
                CharSequence label = e.getContentDescription();
                if (label == null && !e.getText().isEmpty()) label = e.getText().get(0);
                if (Rules.blocked(pkg, label, null, false, true)) { back(); return; }
            }
            long t = SystemClock.uptimeMillis();
            if (t - lastScan < 150) return;
            lastScan = t;
            AccessibilityNodeInfo root = getRootInActiveWindow();
            if (root != null && pkg.contentEquals(root.getPackageName())) check(root, pkg);
        } catch (RuntimeException ex) { android.util.Log.w("ScrollGate", ex); }
    }

    private void check(AccessibilityNodeInfo root, String pkg) {
        String bar = Rules.urlBar(pkg);
        if (bar != null) {
            for (AccessibilityNodeInfo n : root.findAccessibilityNodeInfosByViewId(bar))
                if (!n.isFocused() && Rules.urlBlocked(n.getText())) { back(); return; }
            return;
        }
        if (Rules.tiktok(pkg)) { tiktok(root); return; }
        if (Rules.watched(pkg) && find(root, pkg, 0)) back();
    }

    private static final class Seen { boolean shop, buy, feed; int labels; AccessibilityNodeInfo shopTab; }

    private void tiktok(AccessibilityNodeInfo root) {
        Seen s = new Seen();
        scan(root, s, 0);
        long t = SystemClock.uptimeMillis();
        if (Rules.tiktokAllowed(s.shop, s.buy, s.feed)) { tiktokBadSince = 0; return; }
        if (tiktokBadSince == 0 || t - tiktokBadSince > 10_000) tiktokBadSince = t;
        long bad = t - tiktokBadSince;
        if (s.shopTab != null && bad < 2500) {
            if (t - lastAct > 800) { lastAct = t; s.shopTab.performAction(AccessibilityNodeInfo.ACTION_CLICK); say("Only TikTok Shop"); }
        } else if (bad > 1200) {
            tiktokBadSince = 0;
            performGlobalAction(GLOBAL_ACTION_HOME);
            say("Only TikTok Shop is allowed");
        }
    }

    private void scan(AccessibilityNodeInfo n, Seen s, int depth) {
        if (n == null || depth > 40) return;
        if (n.isVisibleToUser()) {
            CharSequence c = n.getContentDescription() != null ? n.getContentDescription() : n.getText();
            if (c != null) {
                s.labels++;
                if (Rules.named(c, "shop")) {
                    if (n.isSelected()) s.shop = true;
                    AccessibilityNodeInfo click = n;
                    for (int i = 0; i < 3 && click != null && !click.isClickable(); i++) click = click.getParent();
                    if (click != null) s.shopTab = click;
                }
                if (Rules.named(c, "add to cart") || Rules.named(c, "buy now")) s.buy = true;
                if (Rules.named(c, "for you")) s.feed = true;
                if (n.isSelected() && Rules.named(c, "home")) s.feed = true;
            }
        }
        for (int i = 0; i < n.getChildCount(); i++) scan(n.getChild(i), s, depth + 1);
    }

    private boolean find(AccessibilityNodeInfo n, String pkg, int depth) {
        if (n == null || depth > 40) return false;
        if (n.isVisibleToUser()) {
            CharSequence label = n.getContentDescription() != null ? n.getContentDescription() : n.getText();
            if (Rules.blocked(pkg, label, n.getViewIdResourceName(), n.isSelected(), false)) return true;
        }
        for (int i = 0; i < n.getChildCount(); i++) if (find(n.getChild(i), pkg, depth + 1)) return true;
        return false;
    }

    private void back() {
        long t = SystemClock.uptimeMillis();
        if (t - lastAct < 700) return;
        lastAct = t;
        performGlobalAction(GLOBAL_ACTION_BACK);
        say("Blocked");
    }

    /** Keeps the system pages that could switch this app off closed unless the password was just entered. */
    private boolean guard(String pkg) {
        if (!(pkg.equals("com.android.settings") || pkg.equals("com.samsung.accessibility")
                || pkg.endsWith("packageinstaller"))) return false;
        if (!Store.hasPassword(this) || Store.unlocked(this)) return false;
        AccessibilityNodeInfo root = getRootInActiveWindow();
        if (root == null || root.findAccessibilityNodeInfosByText("ScrollGate").isEmpty()) return false;
        performGlobalAction(GLOBAL_ACTION_HOME);
        say("Unlock ScrollGate first");
        return true;
    }

    private void say(String text) { Toast.makeText(this, text, Toast.LENGTH_SHORT).show(); }

    @Override public void onInterrupt() { }

    @Override public void onDestroy() {
        handler.removeCallbacks(tick);
        super.onDestroy();
    }
}
