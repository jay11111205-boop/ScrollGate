// Copyright (c) 2027 Jay Parmar. All rights reserved. Made by Jay Parmar.
package com.jay.scrollgate;

import java.nio.charset.StandardCharsets;
import java.security.MessageDigest;
import java.util.Locale;

/** Owner's backup code. Only its hash is ever in a build, and the public build has none. */
public final class Master {
    static final String HASH = "";

    static String hash(String entry) {
        try {
            String clean = entry.replaceAll("[\\s-]", "").toUpperCase(Locale.ROOT);
            StringBuilder out = new StringBuilder();
            for (byte b : MessageDigest.getInstance("SHA-256").digest(clean.getBytes(StandardCharsets.UTF_8)))
                out.append(String.format("%02x", b & 255));
            return out.toString();
        } catch (java.security.NoSuchAlgorithmException e) { throw new IllegalStateException(e); }
    }

    public static boolean matches(String entry, String expected) { return !expected.isEmpty() && hash(entry).equals(expected); }

    static boolean matches(String entry) { return matches(entry, HASH); }
}
