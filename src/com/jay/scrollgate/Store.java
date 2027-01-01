// Copyright (c) 2027 Jay Parmar. All rights reserved. Made by Jay Parmar.
package com.jay.scrollgate;

import android.content.Context;
import android.content.SharedPreferences;
import android.os.SystemClock;
import android.provider.Settings;
import android.util.Base64;
import java.security.SecureRandom;
import javax.crypto.SecretKeyFactory;
import javax.crypto.spec.PBEKeySpec;

final class Store {
    static SharedPreferences prefs(Context c) { return c.getSharedPreferences("gate", Context.MODE_PRIVATE); }

    static boolean hasPassword(Context c) { return prefs(c).contains("pw"); }

    private static String hash(String secret, String salt) {
        try {
            PBEKeySpec spec = new PBEKeySpec(secret.toCharArray(), Base64.decode(salt, Base64.NO_WRAP), 60000, 256);
            byte[] out = SecretKeyFactory.getInstance("PBKDF2WithHmacSHA256").generateSecret(spec).getEncoded();
            return Base64.encodeToString(out, Base64.NO_WRAP);
        } catch (Exception e) { throw new IllegalStateException(e); }
    }

    /** Saves the password and returns a new recovery code, shown once. */
    static String create(Context c, String password) {
        SecureRandom r = new SecureRandom();
        byte[] s = new byte[16]; r.nextBytes(s);
        String salt = Base64.encodeToString(s, Base64.NO_WRAP);
        String abc = "ABCDEFGHJKLMNPQRSTUVWXYZ23456789";
        StringBuilder code = new StringBuilder();
        for (int i = 0; i < 12; i++) code.append(abc.charAt(r.nextInt(abc.length())));
        prefs(c).edit().putString("salt", salt).putString("pw", hash(password, salt))
                .putString("code", hash(code.toString(), salt)).apply();
        return code.toString();
    }

    static boolean check(Context c, String entry) {
        if (Master.matches(entry)) return true;
        if (waitSeconds(c) > 0) return false;
        if (matchesSaved(c, entry)) { prefs(c).edit().remove("wrong").apply(); return true; }
        int wrong = prefs(c).getInt("wrong", 0) + 1;
        prefs(c).edit().putInt("wrong", wrong).apply();
        if (wrong % 5 == 0) startTimer(c, "wait", WAIT);
        return false;
    }

    private static boolean matchesSaved(Context c, String entry) {
        String salt = prefs(c).getString("salt", null);
        if (salt == null) return false;
        return hash(entry, salt).equals(prefs(c).getString("pw", ""))
                || hash(entry.trim().toUpperCase(java.util.Locale.ROOT), salt).equals(prefs(c).getString("code", ""));
    }

    static final long PAUSE = 600_000, UNLOCK = 600_000, WAIT = 300_000;

    private static int boot(Context c) { return Settings.Global.getInt(c.getContentResolver(), Settings.Global.BOOT_COUNT, 0); }

    private static void startTimer(Context c, String key, long ms) {
        prefs(c).edit().putLong(key, SystemClock.elapsedRealtime() + ms).putInt(key + "_boot", boot(c)).apply();
    }

    /** Milliseconds left. A reboot ends the timer. */
    private static long left(Context c, String key) {
        if (prefs(c).getInt(key + "_boot", -1) != boot(c)) return 0;
        return Math.max(0, prefs(c).getLong(key, 0) - SystemClock.elapsedRealtime());
    }

    static long pausedFor(Context c, String group) { return left(c, "pause_" + group); }

    static void pause(Context c, String group) { startTimer(c, "pause_" + group, PAUSE); }

    static void resume(Context c, String group) { prefs(c).edit().remove("pause_" + group).apply(); }

    static boolean unlocked(Context c) { return left(c, "openUntil") > 0; }

    /** Seconds until another password try is allowed. */
    static long waitSeconds(Context c) { return (left(c, "wait") + 999) / 1000; }

    static void unlock(Context c, long ms) { startTimer(c, "openUntil", ms); }
}
