// Copyright (c) 2027 Jay Parmar. All rights reserved. Made by Jay Parmar.
package com.jay.scrollgate;

import android.app.Activity;
import android.app.AlertDialog;
import android.app.admin.DevicePolicyManager;
import android.content.ComponentName;
import android.content.Intent;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.net.Uri;
import android.os.Bundle;
import android.os.PowerManager;
import android.provider.Settings;
import android.text.InputType;
import android.view.View;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.TextView;

public class MainActivity extends Activity {
    private static final int BG = 0xFF1F1E1D, CARD = 0xFF2B2A28, TEXT = 0xFFF5F4EF, DIM = 0xFFB4B2A9,
            ACCENT = 0xFFD97757, GOOD = 0xFF8FBF7F;
    private LinearLayout page, card;

    @Override protected void onResume() {
        super.onResume();
        draw();
    }

    @Override protected void onCreate(Bundle state) {
        super.onCreate(state);
        getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
    }

    private void draw() {
        ScrollView scroll = new ScrollView(this);
        scroll.setBackgroundColor(BG);
        scroll.setFillViewport(true);
        page = new LinearLayout(this);
        page.setOrientation(LinearLayout.VERTICAL);
        page.setFilterTouchesWhenObscured(true);
        page.setPadding(dp(20), dp(48), dp(20), dp(32));
        scroll.addView(page);
        setContentView(scroll);

        String on = Settings.Secure.getString(getContentResolver(), Settings.Secure.ENABLED_ACCESSIBILITY_SERVICES);
        boolean service = on != null && on.contains(getPackageName() + "/");
        ComponentName admin = new ComponentName(this, Admin.class);
        boolean isAdmin = getSystemService(DevicePolicyManager.class).isAdminActive(admin);
        boolean battery = getSystemService(PowerManager.class).isIgnoringBatteryOptimizations(getPackageName());
        boolean pw = Store.hasPassword(this);

        text(page, "ScrollGate", 30, TEXT, true);
        text(page, service ? "Blocking is on" : "Blocking is off. Finish setup below.", 17, service ? GOOD : ACCENT, false);

        if (!pw) {
            card("1. Set a password", false);
            EditText a = field("New password"), b = field("Type it again");
            button("Save password", v -> {
                String p = a.getText().toString();
                if (p.length() < 6 || !p.equals(b.getText().toString())) { a.setError("6 or more characters, both matching"); return; }
                String code = Store.create(this, p);
                Store.unlock(this, 600_000);
                AlertDialog shown = new AlertDialog.Builder(this).setTitle("Recovery code")
                        .setMessage(code + "\n\nGive this to your friend now. It will not be shown again.")
                        .setCancelable(false).setPositiveButton("They have it", (d, w) -> draw()).create();
                shown.getWindow().addFlags(WindowManager.LayoutParams.FLAG_SECURE);
                shown.show();
            });
            return;
        }

        boolean open = Store.unlocked(this);
        if (!open) {
            card("Settings are locked", false);
            EditText e = field("Password or recovery code");
            button("Unlock", v -> {
                if (Store.check(this, e.getText().toString())) { Store.unlock(this, 600_000); draw(); }
                else e.setError(Store.waitSeconds(this) > 0 ? "Too many tries. Wait " + Store.waitSeconds(this) + " seconds" : "Wrong");
            });
        }

        step("2. Turn on blocking", service, open,
                "Samsung: Accessibility, Installed apps, ScrollGate, then switch it on. If it is greyed out, use App info, the three dots, Allow restricted settings.",
                "Open accessibility", () -> startActivity(new Intent(Settings.ACTION_ACCESSIBILITY_SETTINGS)));
        if (open && !service) button("App info (if greyed out)", v -> startActivity(
                new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, Uri.parse("package:" + getPackageName()))));
        step("3. Block uninstall", isAdmin, open, "Android then refuses to remove the app until you turn this off.",
                "Turn on", () -> startActivity(new Intent(DevicePolicyManager.ACTION_ADD_DEVICE_ADMIN)
                        .putExtra(DevicePolicyManager.EXTRA_DEVICE_ADMIN, admin)));
        step("4. Keep it running", battery, open, "Stops the phone from putting ScrollGate to sleep.",
                "Allow", () -> startActivity(new Intent(Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                        Uri.parse("package:" + getPackageName()))));

        card("What is blocked", false);
        text(card, "Reels on Instagram and Facebook\nYouTube Shorts, including patched YouTube\nSnapchat Spotlight, with 30 seconds then 5 minutes off\nTikTok, except Shop", 15, DIM, false);

        card("Pause a block", false);
        text(card, open ? "Watch a 30 second video to pause one for 10 minutes." : "Unlock first.", 14, DIM, false);
        for (String g : new String[]{"Instagram", "Facebook", "YouTube", "Snapchat", "TikTok", "Websites"}) {
            long left = Store.pausedFor(this, g) / 1000;
            if (left > 0) button(g + " paused, " + (left / 60 + 1) + " min left. Block again", v -> { Store.resume(this, g); draw(); });
            else if (open) button("Pause " + g, v -> startActivity(new Intent(this, AdActivity.class).putExtra("group", g)));
        }
        text(page, Rules.AUTHOR, 13, DIM, false);
        if (open) button("Lock settings now", v -> { Store.unlock(this, 0); draw(); });
    }

    private void step(String title, boolean done, boolean open, String help, String label, Runnable go) {
        card(title, done);
        if (done) return;
        text(card, help, 14, DIM, false);
        if (open) button(label, v -> go.run());
    }

    private int dp(int v) { return (int) (v * getResources().getDisplayMetrics().density); }

    private void card(String title, boolean done) {
        card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        card.setPadding(dp(18), dp(16), dp(18), dp(16));
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(CARD);
        bg.setCornerRadius(dp(18));
        card.setBackground(bg);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(14);
        page.addView(card, lp);
        text(card, done ? title + "  ✓" : title, 18, done ? GOOD : TEXT, true);
    }

    private void text(LinearLayout to, String s, int size, int color, boolean bold) {
        TextView t = new TextView(this);
        t.setText(s);
        t.setTextSize(size);
        t.setTextColor(color);
        if (bold) t.setTypeface(Typeface.DEFAULT_BOLD);
        t.setPadding(0, dp(3), 0, dp(3));
        to.addView(t);
    }

    private EditText field(String hint) {
        EditText e = new EditText(this);
        e.setHint(hint);
        e.setTextColor(TEXT);
        e.setHintTextColor(DIM);
        e.setInputType(InputType.TYPE_CLASS_TEXT | InputType.TYPE_TEXT_VARIATION_PASSWORD);
        card.addView(e);
        return e;
    }

    private void button(String label, View.OnClickListener action) {
        Button b = new Button(this);
        b.setText(label);
        b.setAllCaps(false);
        b.setTextColor(BG);
        GradientDrawable bg = new GradientDrawable();
        bg.setColor(ACCENT);
        bg.setCornerRadius(dp(14));
        b.setBackground(bg);
        b.setOnClickListener(action);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = dp(10);
        card.addView(b, lp);
    }
}
