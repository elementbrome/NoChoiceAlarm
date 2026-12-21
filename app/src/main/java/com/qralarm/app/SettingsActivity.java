package com.qralarm.app;

import android.Manifest;
import android.app.Activity;
import android.app.AlarmManager;
import android.app.NotificationManager;
import android.content.pm.PackageManager;
import android.os.Build;
import android.provider.Settings;
import android.content.ActivityNotFoundException;
import android.content.Intent;
import android.graphics.Color;
import android.net.Uri;
import android.os.Bundle;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.ImageButton;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

/** App-wide settings screen: theme, first day of week, and feedback email actions. */
public class SettingsActivity extends Activity {
    private LinearLayout permissions;
    private final TextView[] themeButtons = new TextView[3];
    private final String[] themeValues = {
            AppSettings.THEME_DARK,
            AppSettings.THEME_LIGHT,
            AppSettings.THEME_SYSTEM
    };

    @Override protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        buildUi();
    }

    private void buildUi() {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(Ui.bg(this));

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(Ui.dp(this, 20), Ui.dp(this, 24), Ui.dp(this, 20), Ui.dp(this, 32));
        scroll.addView(root, new ScrollView.LayoutParams(-1, -2));

        LinearLayout header = new LinearLayout(this);
        header.setOrientation(LinearLayout.HORIZONTAL);
        header.setGravity(Gravity.CENTER_VERTICAL);

        ImageButton back = new ImageButton(this);
        back.setImageResource(R.drawable.ic_back);
        back.setColorFilter(Ui.text(this));
        back.setBackground(Ui.rounded(Ui.surface2(this), 14, this));
        back.setPadding(Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8), Ui.dp(this, 8));
        back.setContentDescription(getString(R.string.back_content_description));
        back.setOnClickListener(v -> finish());
        LinearLayout.LayoutParams backP = new LinearLayout.LayoutParams(Ui.dp(this, 42), Ui.dp(this, 42));
        backP.rightMargin = Ui.dp(this, 14);
        header.addView(back, backP);

        TextView title = Ui.displayText(this, getString(R.string.settings_title), 28, Ui.text(this));
        header.addView(title, new LinearLayout.LayoutParams(0, -2, 1f));
        root.addView(header, new LinearLayout.LayoutParams(-1, -2));

        // Appearance / Theme
        section(root, getString(R.string.theme_section));
        LinearLayout themeCard = card();
        themeCard.addView(Ui.text(this, getString(R.string.theme_label), 16, Ui.text(this), true),
                new LinearLayout.LayoutParams(-1, -2));

        LinearLayout themeRow = new LinearLayout(this);
        themeRow.setOrientation(LinearLayout.HORIZONTAL);
        String[] themeLabels = {
                getString(R.string.theme_dark),
                getString(R.string.theme_light),
                getString(R.string.theme_system)
        };
        for (int i = 0; i < 3; i++) {
            final String mode = themeValues[i];
            TextView b = Ui.text(this, themeLabels[i], 14, Ui.text(this), true);
            b.setGravity(Gravity.CENTER);
            b.setOnClickListener(v -> {
                if (!mode.equals(AppSettings.getThemeMode(this))) {
                    AppSettings.setThemeMode(this, mode);
                    recreate();
                }
            });
            themeButtons[i] = b;
            LinearLayout.LayoutParams bp = new LinearLayout.LayoutParams(0, Ui.dp(this, 46), 1f);
            if (i > 0) bp.leftMargin = Ui.dp(this, 8);
            themeRow.addView(b, bp);
        }
        LinearLayout.LayoutParams trp = new LinearLayout.LayoutParams(-1, -2);
        trp.topMargin = Ui.dp(this, 12);
        themeCard.addView(themeRow, trp);
        Options.clockSettings(this,themeCard);
        addCard(root, themeCard);
        updateThemeStyles();

        section(root,getString(R.string.wake_section));
        LinearLayout guards=card();
        Options ui=new Options(this);
        ui.toggle(guards,R.string.wake_global,Checks.enabled(this)).setOnCheckedChangeListener((v,on)->Checks.change(this,on));
        guards.addView(Ui.text(this,getString(R.string.global_help),13,Ui.muted(this),false));
        new GlobalOptions(this,guards).protections();
        addCard(root,guards);
        section(root,getString(R.string.during));
        LinearLayout sound=card();
        TextView hint=Ui.text(this,"",14,Ui.muted(this),false);
        int[] help={R.string.soft_h,R.string.mute_h,R.string.normal_h};
        int mode=Checks.sound(this);
        ui.group(sound,new String[]{getString(R.string.soft),getString(R.string.mute),getString(R.string.normal_sound)},mode,i->{
            Checks.prefs(this).edit().putInt("audio",i).apply();
            hint.setText(help[i]);
        });
        hint.setPadding(0,Ui.dp(this,10),0,0);
        hint.setText(help[mode]);sound.addView(hint);
        addCard(root,sound);
        section(root,getString(R.string.organize));
        LinearLayout groups=card();
        new GlobalOptions(this,groups).categories();
        addCard(root,groups);

        // Calendar / First day of week
        section(root, getString(R.string.calendar_section));
        LinearLayout calCard = card();
        calCard.addView(Ui.text(this, getString(R.string.first_day_of_week), 16, Ui.text(this), true),
                new LinearLayout.LayoutParams(-1, -2));

        String[] dayNames = getResources().getStringArray(R.array.repeat_day_full);
        Spinner firstDaySpinner = new Spinner(this);
        ArrayAdapter<String> ad = new ArrayAdapter<String>(this, android.R.layout.simple_spinner_item, dayNames) {
            @Override public View getView(int position, View convertView, ViewGroup parent) {
                View v = super.getView(position, convertView, parent);
                if (v instanceof TextView) {
                    ((TextView) v).setTextColor(Ui.text(SettingsActivity.this));
                    ((TextView) v).setTextSize(15);
                }
                return v;
            }
            @Override public View getDropDownView(int position, View convertView, ViewGroup parent) {
                View v = super.getDropDownView(position, convertView, parent);
                if (v instanceof TextView) {
                    TextView tv = (TextView) v;
                    tv.setTextColor(Ui.text(SettingsActivity.this));
                    tv.setBackgroundColor(Ui.surface2(SettingsActivity.this));
                    int p = Ui.dp(SettingsActivity.this, 14);
                    tv.setPadding(p, p, p, p);
                }
                return v;
            }
        };
        ad.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        firstDaySpinner.setAdapter(ad);
        firstDaySpinner.setBackground(Ui.rounded(Ui.surface2(this), 14, this));
        firstDaySpinner.setPadding(Ui.dp(this, 12), 0, Ui.dp(this, 12), 0);
        firstDaySpinner.setSelection(AppSettings.getFirstDayBit(this));
        firstDaySpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override public void onItemSelected(AdapterView<?> parent, View view, int pos, long id) {
                AppSettings.setFirstDayBit(SettingsActivity.this, pos);
            }
            @Override public void onNothingSelected(AdapterView<?> parent) {}
        });
        LinearLayout.LayoutParams sp = new LinearLayout.LayoutParams(-1, Ui.dp(this, 52));
        sp.topMargin = Ui.dp(this, 12);
        calCard.addView(firstDaySpinner, sp);
        addCard(root, calCard);

        section(root, getString(R.string.access_title));
        permissions = card();
        addCard(root, permissions);

        // Feedback
        section(root,getString(R.string.diag));
        LinearLayout logPanel=card();
        logPanel.addView(Ui.text(this,getString(R.string.diag_h),13,Ui.muted(this),false));
        logPanel.addView(ui.button(getString(R.string.view_log),()->Journal.view(this)),-1,-2);
        addCard(root,logPanel);
        section(root, getString(R.string.feedback_section));
        Button bugBtn = actionButton(getString(R.string.report_bug));
        bugBtn.setOnClickListener(v -> sendFeedbackEmail("Bug No Choice Alarm"));
        root.addView(bugBtn, new LinearLayout.LayoutParams(-1, Ui.dp(this, 54)));

        Button ideaBtn = actionButton(getString(R.string.suggest_idea));
        ideaBtn.setOnClickListener(v -> sendFeedbackEmail("App Improvement"));
        LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(-1, Ui.dp(this, 54));
        ip.topMargin = Ui.dp(this, 10);
        root.addView(ideaBtn, ip);

        Button coffee = actionButton(getString(R.string.buy_me_a_coffee));
        coffee.setOnClickListener(v -> showCoffeeInfo());
        LinearLayout.LayoutParams cp = new LinearLayout.LayoutParams(-1, Ui.dp(this, 54));
        cp.topMargin = Ui.dp(this, 10);
        root.addView(coffee, cp);

        section(root, getString(R.string.about_title));
        LinearLayout about = card();
        about.addView(Ui.displayText(this, getString(R.string.app_name), 20, Ui.text(this)));
        TextView details = Ui.text(this, getString(R.string.about_details,
                BuildConfig.VERSION_NAME, BuildConfig.VERSION_CODE), 14, Ui.muted(this), false);
        details.setLineSpacing(Ui.dp(this, 4), 1f);
        details.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 14));
        about.addView(details);
        if (BuildConfig.ADMIN_PREVIEW) {
            int[] taps={0};
            long[] last={0};
            if (WakeStats.preview(this)) details.append("  ·  ADMIN");
            details.setOnClickListener(v->{
                long now=android.os.SystemClock.elapsedRealtime();
                if(now-last[0]>1500) taps[0]=0;
                last[0]=now;
                Ui.pop(v);
                if(++taps[0]==7) {
                    taps[0]=0;
                    boolean enable=!WakeStats.preview(this);
                    WakeStats.prefs(this).edit().putBoolean("preview_unlock",enable).apply();
                    android.widget.Toast.makeText(this,enable?R.string.admin_on:R.string.admin_off,
                            android.widget.Toast.LENGTH_LONG).show();
                    recreate();
                }
            });
        }
        Button source = actionButton(getString(R.string.about_source));
        source.setMinHeight(Ui.dp(this, 48));
        source.setOnClickListener(v -> {
            try {
                startActivity(new Intent(Intent.ACTION_VIEW,
                        Uri.parse("https://github.com/elementbrome/NoChoiceAlarm")));
            } catch (ActivityNotFoundException e) {
                Toast.makeText(this, R.string.no_browser, Toast.LENGTH_SHORT).show();
            }
        });
        about.addView(source, new LinearLayout.LayoutParams(-1, -2));
        addCard(root, about);

        setContentView(scroll);
        Ui.applySystemBarInsets(scroll, 0, 0, 0, 0);
        scroll.post(() -> Ui.hideStatusBar(this));
    }

    @Override protected void onResume() {
        super.onResume();
        permissions.removeAllViews();
        String appSettings = Settings.ACTION_APPLICATION_DETAILS_SETTINGS;
        NotificationManager notifications = getSystemService(NotificationManager.class);
        permissionRow(R.string.access_camera, granted(Manifest.permission.CAMERA), appSettings);
        permissionRow(R.string.access_notifications, notifications.areNotificationsEnabled()
                && (Build.VERSION.SDK_INT < 33 || granted(Manifest.permission.POST_NOTIFICATIONS)),
                Settings.ACTION_APP_NOTIFICATION_SETTINGS);
        if (Build.VERSION.SDK_INT >= 31) {
            permissionRow(R.string.access_exact, getSystemService(AlarmManager.class).canScheduleExactAlarms(),
                    Build.VERSION.SDK_INT <= 32 ? Settings.ACTION_REQUEST_SCHEDULE_EXACT_ALARM : appSettings);
        }
        if (Build.VERSION.SDK_INT >= 34) {
            permissionRow(R.string.access_fullscreen, notifications.canUseFullScreenIntent(),
                    Settings.ACTION_MANAGE_APP_USE_FULL_SCREEN_INTENT);
        }
        if (Build.VERSION.SDK_INT <= 28) {
            permissionRow(R.string.access_storage, granted(Manifest.permission.WRITE_EXTERNAL_STORAGE), appSettings);
        }
    }

    private boolean granted(String permission) {
        return checkSelfPermission(permission) == PackageManager.PERMISSION_GRANTED;
    }

    private void permissionRow(int label, boolean enabled, String action) {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setMinimumHeight(Ui.dp(this, 54));
        row.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 6));
        TextView name = Ui.text(this, getString(label), 15, Ui.text(this), true);
        name.setPadding(0, 0, Ui.dp(this, 8), 0);
        row.addView(name, new LinearLayout.LayoutParams(0, -2, 1.5f));
        TextView status = Ui.text(this, getString(enabled ? R.string.access_on : R.string.access_off),
                13, enabled ? Ui.activeRepeatText(this) : Ui.warningText(this), true);
        status.setGravity(Gravity.CENTER);
        status.setBackground(Ui.rounded(enabled ? Ui.surfaceActive(this) : Ui.warningBg(this), 12, this));
        int pad = Ui.dp(this, 6);
        status.setPadding(pad, pad, pad, pad);
        row.addView(status, new LinearLayout.LayoutParams(0, -2, 1));
        row.setFocusable(true);
        row.setOnClickListener(v -> openPermission(action));
        permissions.addView(row, new LinearLayout.LayoutParams(-1, -2));
    }

    private void openPermission(String action) {
        Uri packageUri = Uri.parse("package:" + getPackageName());
        Intent intent = new Intent(action);
        if (Settings.ACTION_APP_NOTIFICATION_SETTINGS.equals(action)) {
            intent.putExtra(Settings.EXTRA_APP_PACKAGE, getPackageName());
        } else {
            intent.setData(packageUri);
        }
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException | SecurityException e) {
            try {
                startActivity(new Intent(Settings.ACTION_APPLICATION_DETAILS_SETTINGS, packageUri));
            } catch (ActivityNotFoundException | SecurityException ignored) {
                Toast.makeText(this, R.string.access_error, Toast.LENGTH_SHORT).show();
            }
        }
    }

    private void showCoffeeInfo() {
        Ui.dialogBuilder(this)
                .setTitle(R.string.buy_me_a_coffee)
                .setMessage(R.string.coffee_message)
                .setNegativeButton(R.string.later,null)
                .setPositiveButton(R.string.open_page,(d,w)-> {
                    try {
                        startActivity(new Intent(Intent.ACTION_VIEW, Uri.parse("https://buymeacoffee.com/elementbrome")));
                    } catch (Exception e) {
                        Toast.makeText(this,R.string.unable_open_link,Toast.LENGTH_SHORT).show();
                    }
                })
                .show();
    }

    private void updateThemeStyles() {
        String current = AppSettings.getThemeMode(this);
        for (int i = 0; i < 3; i++) {
            boolean selected = current.equals(themeValues[i]);
            themeButtons[i].setTextColor(selected ? Color.WHITE : Ui.text(this));
            themeButtons[i].setBackground(selected ? Ui.gradient(14, this) : Ui.rounded(Ui.surface2(this), 14, this));
        }
    }

    private void sendFeedbackEmail(String subject) {
        Uri uri = Uri.parse("mailto:" + AppSettings.FEEDBACK_EMAIL + "?subject=" + Uri.encode(subject));
        Intent intent = new Intent(Intent.ACTION_SENDTO, uri);
        intent.putExtra(Intent.EXTRA_SUBJECT, subject);
        try {
            startActivity(intent);
        } catch (ActivityNotFoundException e) {
            Toast.makeText(this, R.string.no_email_app, Toast.LENGTH_LONG).show();
        }
    }

    private void section(LinearLayout root, String label) {
        TextView t = Ui.displayText(this, label, 13, Ui.muted(this));
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = Ui.dp(this, 24);
        p.bottomMargin = Ui.dp(this, 8);
        root.addView(t, p);
    }

    private LinearLayout card() {
        LinearLayout c = new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16), Ui.dp(this, 16));
        c.setBackground(Ui.rounded(Ui.surface(this), 18, this));
        return c;
    }

    private void addCard(LinearLayout root, View v) {
        root.addView(v, new LinearLayout.LayoutParams(-1, -2));
    }

    private Button actionButton(String text) {
        Button b = new Button(this);
        b.setAllCaps(false);
        b.setText(text);
        b.setTextColor(Ui.text(this));
        b.setTextSize(15);
        b.setGravity(Gravity.CENTER);
        b.setBackground(Ui.outlined(Ui.surface(this), Ui.accent(this), 16, this));
        return b;
    }

    @Override public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) Ui.hideStatusBar(this);
    }
}
