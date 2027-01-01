// Copyright (c) 2027 Jay Parmar. All rights reserved. Made by Jay Parmar.
import com.jay.scrollgate.Limiter;
import com.jay.scrollgate.Rules;
import com.jay.scrollgate.Master;

public class Test {
    static int n;
    static void ok(boolean b, String what) { n++; if (!b) throw new AssertionError(what); }

    public static void main(String[] args) {
        long t = 1_000_000;
        Limiter l = new Limiter();
        for (long s = 0; s < 30_000; s += 500) ok(!l.seen(t + s), "open inside 30s");
        ok(l.seen(t + 30_000), "closes at 30s");
        ok(l.seen(t + 100_000), "locked");
        ok(l.seen(t + 329_999), "locked until 5 min");
        ok(!l.seen(t + 330_000), "opens after 5 min");

        l = new Limiter();
        l.seen(t); l.seen(t + 2_000);
        ok(!l.seen(t + 4_000), "short switch is same visit");
        ok(l.seen(t + 20_000), "leaving early still starts cooldown");
        ok(l.lockedFor(t + 20_000) == 284_000, "cooldown from when you left");

        String f = "com.facebook.katana", s = Rules.SNAP;
        ok(Rules.blocked(f, "Reels, tab 2 of 6", null, true, false), "reels tab");
        ok(Rules.blocked(f, "Reels", null, false, true), "reels tap");
        ok(!Rules.blocked(f, "Reels, tab 2 of 6", null, false, false), "unselected tab is fine");
        ok(!Rules.blocked(f, "Marketplace, tab 3 of 6", null, true, false), "marketplace");
        ok(!Rules.blocked(f, "Reels of copper wire for sale", null, false, true), "listing");
        ok(Rules.blocked(s, "Spotlight", null, true, false), "spotlight");
        ok(!Rules.blocked(s, "Chat", null, true, false), "chat");
        ok(!Rules.blocked("com.android.chrome", "Reels", null, true, true), "other apps");
        String ig = "com.instagram.android", yt = "app.morphe.android.youtube";
        ok(Rules.blocked(ig, null, ig + ":id/clips_viewer_view_pager", false, false), "ig viewer");
        ok(!Rules.blocked(ig, "Home", null, true, false), "ig home");
        ok(Rules.blocked(yt, "Shorts", null, true, false), "shorts tab");
        ok(Rules.blocked(yt, null, yt + ":id/reel_recycler", false, false), "shorts viewer");
        ok(!Rules.blocked(yt, "Shorts", yt + ":id/reel_shelf", false, false), "shelf on home is fine");
        ok(Rules.urlBlocked("https://www.youtube.com/shorts/abc"), "web shorts");
        ok(!Rules.urlBlocked("youtube.com/watch?v=1"), "web video");
        ok(!Rules.urlBlocked("facebook.com/marketplace"), "web marketplace");
        ok(Rules.urlBlocked("m.tiktok.com/@a"), "web tiktok");
        ok(!Rules.urlBlocked("tiktok.com/shop/x"), "web tiktok shop");
        ok(Rules.tiktokAllowed(true, false, true), "shop tab");
        ok(Rules.tiktokAllowed(false, true, false), "product page");
        ok(!Rules.tiktokAllowed(false, true, true), "feed with buy button");
        ok(!Rules.tiktokAllowed(false, false, false), "unknown screen");
        ok("YouTube".equals(Rules.group(yt)), "patched youtube group");
        ok("Websites".equals(Rules.group("com.android.chrome")), "browser group");
        ok(Rules.group("com.android.settings") == null, "no group");
        ok(Master.matches("a-b c", "b5d4045c3f466fa91fe2cc6abe79232a1a57cdf104f7a26e716e0a1e2789df78"), "master ignores spacing and case");
        ok(!Master.matches("abd", "b5d4045c3f466fa91fe2cc6abe79232a1a57cdf104f7a26e716e0a1e2789df78"), "wrong master");
        ok(!Master.matches("", ""), "no master in public build");
        l = new Limiter();
        l.lockUntil = 9_000_000;
        ok(l.lockedFor(5_000) == 300_000, "after restart, one cooldown at most");
        l = new Limiter();
        l.start = 9_000_000; l.lastSeen = 9_000_000;
        ok(l.seen(5_000), "restart mid visit locks");
        System.out.println("PASS " + n + " checks");
    }
}
