// Copyright (c) 2027 Jay Parmar. All rights reserved. Made by Jay Parmar.
package com.jay.scrollgate;

/** Snapchat timing: 30s per visit, then 5 minutes locked. Leaving for under 3s counts as the same visit. */
public final class Limiter {
    public static final long VISIT = 30_000, COOLDOWN = 300_000, GRACE = 3_000;
    public long start, lastSeen, lockUntil; // 0 = none

    private void settle(long now) {
        // Times count from boot. Anything from before a restart is cut back to one normal cooldown.
        if (start > now || lastSeen > now) { start = 0; lastSeen = 0; lockUntil = now + COOLDOWN; }
        if (lockUntil > now + COOLDOWN) lockUntil = now + COOLDOWN;
        if (start != 0 && now - lastSeen > GRACE) { lockUntil = lastSeen + COOLDOWN; start = 0; }
    }

    /** Call while Snapchat is on screen. Returns true if it must be closed. */
    public boolean seen(long now) {
        settle(now);
        if (now < lockUntil) return true;
        if (start == 0) start = now;
        lastSeen = now;
        if (now - start >= VISIT) { lockUntil = now + COOLDOWN; start = 0; return true; }
        return false;
    }

    public long lockedFor(long now) { settle(now); return Math.max(0, lockUntil - now); }
}
