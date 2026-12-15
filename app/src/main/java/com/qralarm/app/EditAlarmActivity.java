package com.qralarm.app;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.DialogInterface;
import android.content.Intent;
import android.database.Cursor;
import android.graphics.Bitmap;
import android.graphics.Color;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.media.RingtoneManager;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.provider.OpenableColumns;
import android.text.InputType;
import android.view.Gravity;
import android.view.MotionEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.WindowManager;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.Switch;
import android.widget.TextView;
import android.widget.Toast;

import java.util.Calendar;
import java.util.Locale;

public class EditAlarmActivity extends Activity {
    private static final int REQ_AUDIO = 701;

    private AlarmModel alarm;
    private boolean isNew;

    private int selectedHour;
    private int selectedMinute;
    private TextView hourDisplay;
    private TextView minuteDisplay;
    private EditText label;
    private final TextView[] dayViews = new TextView[7];

    private String soundUri = "";
    private String soundName = "System alarm";
    private Button soundButton;
    private Switch egg;
    private static final int PICK_VIDEO=641;

    private EditText minutesField;
    private Switch snoozeEnabled;
    private final LinearLayout[] games = new LinearLayout[4], panels = new LinearLayout[4];
    private final TextView[][] choices = new TextView[4][3];
    private LinearLayout memoryButton, lightButton, memorySection, lightSection;
    private final TextView[] memoryButtons = new TextView[3];
    private Spinner reminderMode;
    private Spinner vibrationPattern;
    private VolumeSliderView volumeSeek;
    private TextView volumeValue;
    private Spinner rampSpinner;
    private Switch vibrationSwitch;

    private LinearLayout qrModeButton;
    private LinearLayout mathModeButton;
    private LinearLayout drawModeButton;
    private TextView swipeModeHint, modeHelp;
    private LinearLayout qrSection;
    private LinearLayout mathSection;
    private LinearLayout drawSection;
    private TextView qrGlobalButton;
    private TextView qrIndividualButton;
    private final TextView[] qrSizeButtons = new TextView[3];
    private final int[] qrSizeValuesMm = {
            AppSettings.QR_SIZE_SMALL_MM,
            AppSettings.QR_SIZE_MEDIUM_MM,
            AppSettings.QR_SIZE_LARGE_MM
    };
    private final TextView[] difficultyButtons = new TextView[3];
    private final TextView[] drawLevelButtons = new TextView[3];
    private final int[] drawLevelValues = {1, 3, 5};
    private TextView difficultyDescription;
    private ImageView qrImage;
    private Button qrSaveButton;
    private Button qrPrintButton;
    private Bitmap qrBitmap;
    private String shownQrToken = "";

    private SwipeSheetLayout sheet;
    private Button saveButton;
    private AlertDialog timeDialog;

    private MediaPlayer previewPlayer;
    private final Handler previewHandler = new Handler(Looper.getMainLooper());
    private final Runnable stopPreviewRunnable = this::stopVolumePreview;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        Ui.showStatusBar(this);
        if (Build.VERSION.SDK_INT >= 28) {
            WindowManager.LayoutParams lp = getWindow().getAttributes();
            lp.layoutInDisplayCutoutMode = WindowManager.LayoutParams.LAYOUT_IN_DISPLAY_CUTOUT_MODE_NEVER;
            getWindow().setAttributes(lp);
        }

        long id = getIntent().getLongExtra(AlarmScheduler.EXTRA_ALARM_ID,-1);
        AlarmModel existing = id < 0 ? null : AlarmStore.get(this,id);
        isNew = existing == null;

        if (existing != null) {
            alarm = existing;
        } else {
            alarm = new AlarmModel();
            alarm.id = System.currentTimeMillis();
            Calendar c = Calendar.getInstance();
            c.add(Calendar.MINUTE,5);
            alarm.hour=c.get(Calendar.HOUR_OF_DAY);
            alarm.minute=c.get(Calendar.MINUTE);
            alarm.enabled=true;
            alarm.useGlobalQr=true;
            alarm.wakeModeMask=AlarmModel.MODE_QR;
            alarm.volumePercent=50;
            alarm.vibrationEnabled=false;
        }

        selectedHour = alarm.hour;
        selectedMinute = alarm.minute;

        soundUri = alarm.soundUri == null ? "" : alarm.soundUri;
        soundName = alarm.soundName == null || alarm.soundName.trim().isEmpty()
                ? (soundUri.isEmpty() ? "System alarm" : "Custom sound") : alarm.soundName;
        buildUi();
    }

    private void buildUi() {
        FrameLayout screen = new FrameLayout(this);
        screen.setBackgroundColor(Color.TRANSPARENT);

        View scrim = new View(this);
        scrim.setBackgroundColor(0x99000000);
        screen.addView(scrim,new FrameLayout.LayoutParams(-1,-1));

        sheet = new SwipeSheetLayout(this);
        sheet.setOrientation(LinearLayout.VERTICAL);
        sheet.setBackground(Ui.rounded(Ui.bg(this),26,this));
        sheet.setElevation(Ui.dp(this,18));
        sheet.setPadding(0,Ui.dp(this,8),0,0);

        FrameLayout.LayoutParams sheetParams = new FrameLayout.LayoutParams(-1,-1,Gravity.BOTTOM);
        sheetParams.topMargin = Ui.dp(this,14);
        screen.addView(sheet,sheetParams);

        LinearLayout handleBox = new LinearLayout(this);
        handleBox.setGravity(Gravity.CENTER);
        View handle = new View(this);
        handle.setBackground(Ui.rounded(Ui.isDark(this) ? 0xFF666B78 : 0xFFB8BFCC,3,this));
        handleBox.addView(handle,new LinearLayout.LayoutParams(Ui.dp(this,44),Ui.dp(this,4)));
        sheet.addView(handleBox,new LinearLayout.LayoutParams(-1,Ui.dp(this,28)));

        FrameLayout contentFrame = new FrameLayout(this);
        sheet.addView(contentFrame,new LinearLayout.LayoutParams(-1,0,1f));

        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setClipToPadding(false);
        scroll.setBackgroundColor(Ui.bg(this));
        contentFrame.addView(scroll,new FrameLayout.LayoutParams(-1,-1));
        sheet.setScrollChild(scroll);

        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(Ui.dp(this,20),Ui.dp(this,4),Ui.dp(this,20),Ui.dp(this,32));
        scroll.addView(root,new ScrollView.LayoutParams(-1,-2));

        TextView title = Ui.displayText(this,isNew?getString(R.string.new_alarm):getString(R.string.edit_alarm),25,Ui.text(this));
        root.addView(title,new LinearLayout.LayoutParams(-1,-2));

        buildTimePicker(root);

        section(root,getString(R.string.alarm_name));
        label = new EditText(this);
        label.setText(alarm.label);
        label.setHint(R.string.alarm_name_hint);
        label.setTextSize(17);
        label.setTextColor(Ui.text(this));
        label.setHintTextColor(Ui.disabledText(this));
        label.setSingleLine(true);
        label.setInputType(InputType.TYPE_CLASS_TEXT|InputType.TYPE_TEXT_FLAG_CAP_SENTENCES);
        label.setPadding(Ui.dp(this,16),0,Ui.dp(this,16),0);
        label.setBackground(Ui.rounded(Ui.surface(this),16,this));
        root.addView(label,new LinearLayout.LayoutParams(-1,Ui.dp(this,56)));

        section(root,getString(R.string.repetition));
        LinearLayout days = new LinearLayout(this);
        days.setOrientation(LinearLayout.HORIZONTAL);
        days.setGravity(Gravity.CENTER);
        String[] names=getResources().getStringArray(R.array.repeat_day_initials);
        int startBit = AppSettings.getFirstDayBit(this);
        for (int pos=0;pos<7;pos++) {
            final int bit = (startBit + pos) % 7;
            TextView d=Ui.text(this,names[bit],14,Ui.text(this),true);
            d.setGravity(Gravity.CENTER);
            d.setOnClickListener(v->{ alarm.repeatMask ^= (1<<bit); updateDayStyle(bit); });
            dayViews[bit]=d;
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,Ui.dp(this,44),1f);
            if(pos>0)p.leftMargin=Ui.dp(this,6);
            days.addView(d,p);
            updateDayStyle(bit);
        }
        root.addView(days,new LinearLayout.LayoutParams(-1,-2));

        section(root,getString(R.string.sound));
        soundButton = button("", Ui.text(this), Ui.surface(this));
        soundButton.setGravity(Gravity.START|Gravity.CENTER_VERTICAL);
        soundButton.setOnClickListener(v->chooseSound());
        updateSoundText();
        root.addView(soundButton,new LinearLayout.LayoutParams(-1,Ui.dp(this,56)));
        if(WakeStats.prefs(this).getBoolean("egg_visible",false)) {
            egg=new Switch(this);
            egg.setText("Easter egg");
            egg.setTextColor(Ui.text(this));
            egg.setShowText(false);
            egg.setChecked(alarm.showVideo(this) || alarm.showSurprise(this));
            egg.setOnClickListener(v->{
                if(!egg.isChecked()) { alarm.videoUri=""; return; }
                egg.setChecked(false);
                new android.app.AlertDialog.Builder(this).setTitle("Easter egg")
                        .setItems(new String[]{getString(R.string.web_egg),getString(R.string.local_egg)},(dialog,index)->{
                    if(index==0) {
                        alarm.videoUri=AlarmModel.WEB_SURPRISE;
                        egg.setChecked(true);
                        return;
                    }
                    pickLocalVideo();
                }).show();
            });
            root.addView(egg,-1,Ui.dp(this,54));
        }

        section(root,getString(R.string.volume));
        LinearLayout volumeCard = card();
        LinearLayout volumeTop = new LinearLayout(this);
        volumeTop.setGravity(Gravity.CENTER_VERTICAL);
        volumeTop.addView(Ui.text(this,getString(R.string.alarm_volume),16,Ui.text(this),true),new LinearLayout.LayoutParams(0,-2,1f));
        volumeValue = Ui.text(this,alarm.volumePercent+"%",14,Ui.accent(this),true);
        volumeTop.addView(volumeValue);
        volumeCard.addView(volumeTop,new LinearLayout.LayoutParams(-1,-2));

        volumeSeek = new VolumeSliderView(this);
        volumeSeek.setProgress(alarm.volumePercent);
        volumeSeek.setListener(new VolumeSliderView.Listener() {
            @Override public void onProgressChanged(int progress,boolean fromUser) {
                volumeValue.setText(progress+"%");
                if (fromUser) {
                    startVolumePreview();
                    updatePreviewVolume(progress);
                }
            }
            @Override public void onStartTrackingTouch() {
                startVolumePreview();
                updatePreviewVolume(volumeSeek.getProgress());
            }
            @Override public void onStopTrackingTouch() {
                previewHandler.removeCallbacks(stopPreviewRunnable);
                previewHandler.postDelayed(stopPreviewRunnable,900);
            }
        });
        LinearLayout.LayoutParams vp = new LinearLayout.LayoutParams(-1,-2);
        vp.topMargin=Ui.dp(this,8);
        volumeCard.addView(volumeSeek,vp);
        TextView volumeHint=Ui.text(this,getString(R.string.volume_hint),12,Ui.muted(this),false);
        LinearLayout.LayoutParams vhp=new LinearLayout.LayoutParams(-1,-2); vhp.topMargin=Ui.dp(this,6);
        volumeCard.addView(volumeHint,vhp);
        addCard(root,volumeCard,0);

        section(root,getString(R.string.gradual_volume));
        rampSpinner = spinner(getResources().getStringArray(R.array.ramp_options));
        rampSpinner.setSelection(rampIndex(alarm.volumeRampSeconds));
        root.addView(rampSpinner,new LinearLayout.LayoutParams(-1,Ui.dp(this,56)));

        section(root,getString(R.string.vibration));
        LinearLayout vibrationCard = new LinearLayout(this);
        vibrationCard.setGravity(Gravity.CENTER_VERTICAL);
        vibrationCard.setPadding(Ui.dp(this,16),Ui.dp(this,10),Ui.dp(this,10),Ui.dp(this,10));
        vibrationCard.setBackground(Ui.rounded(Ui.surface(this),16,this));
        vibrationCard.addView(Ui.text(this,getString(R.string.vibrate_during_alarm),16,Ui.text(this),true),new LinearLayout.LayoutParams(0,-2,1f));
        vibrationSwitch = new Switch(this);
        vibrationSwitch.setChecked(alarm.vibrationEnabled);
        vibrationCard.addView(vibrationSwitch,new LinearLayout.LayoutParams(-2,-2));
        root.addView(vibrationCard,new LinearLayout.LayoutParams(-1,Ui.dp(this,62)));
        vibrationPattern = spinner(getResources().getStringArray(R.array.vibration_patterns));
        vibrationPattern.setSelection(alarm.vibrationPattern);
        vibrationPattern.setVisibility(alarm.vibrationEnabled ? View.VISIBLE : View.GONE);
        vibrationSwitch.setOnCheckedChangeListener((button, checked) ->
                vibrationPattern.setVisibility(checked ? View.VISIBLE : View.GONE));
        LinearLayout.LayoutParams patternParams = new LinearLayout.LayoutParams(-1, Ui.dp(this, 52));
        patternParams.topMargin = Ui.dp(this, 8);
        root.addView(vibrationPattern, patternParams);

        section(root,getString(R.string.wake_up_mode));
        modeHelp = Ui.text(this, "", 13, Ui.muted(this), false);
        root.addView(modeHelp,new LinearLayout.LayoutParams(-1,-2));

        LinearLayout modeRow = null;
        qrModeButton = selectableWithIcon(getString(R.string.mode_qr), R.drawable.ic_qr_mode, () -> toggleMode(AlarmModel.MODE_QR));
        mathModeButton = selectableWithIcon(getString(R.string.mode_math), R.drawable.ic_math_mode, () -> toggleMode(AlarmModel.MODE_MATH));
        drawModeButton = selectableWithIcon(getString(R.string.mode_draw), R.drawable.ic_draw_mode, () -> toggleMode(AlarmModel.MODE_DRAW));
        memoryButton = selectableWithIcon(getString(R.string.mode_memory), R.drawable.ic_memory,
                () -> toggleMode(AlarmModel.MODE_MEMORY));
        lightButton = selectableWithIcon(getString(R.string.mode_light), R.drawable.ic_light,
                () -> toggleMode(AlarmModel.MODE_LIGHT));
        int[] icons = {R.drawable.ic_rotate, R.drawable.ic_stroop, R.drawable.ic_mirror, R.drawable.ic_smile};
        for(int k=0;k<4;k++) {
            final int bit=AlarmModel.ROTATION << k;
            games[k]=selectableWithIcon(getString(AlarmModel.TITLES[k]),icons[k],()->toggleMode(bit));
        }
        LinearLayout[] modes={qrModeButton,mathModeButton,drawModeButton,memoryButton,lightButton,
                games[0],games[1],games[2],games[3]};
        for(int k=0;k<modes.length;k++) {
            if(k%3==0) {
                modeRow=new LinearLayout(this);
                modeRow.setBaselineAligned(false);
                modeRow.setPadding(0,Ui.dp(this,8),0,0);
                root.addView(modeRow,-1,-2);
            }
            LinearLayout.LayoutParams cell=new LinearLayout.LayoutParams(0,-1,1);
            if(k%3!=0) cell.setMarginStart(Ui.dp(this,8));
            modeRow.addView(modes[k],cell);
        }
        if (!SmileCamera.AVAILABLE && (alarm.wakeModeMask & AlarmModel.SMILE)==0) games[3].setVisibility(View.INVISIBLE);
        swipeModeHint = Ui.text(this,getString(R.string.wake_mode_swipe_hint),12,Ui.muted(this),false);
        LinearLayout.LayoutParams shP = new LinearLayout.LayoutParams(-1,-2); shP.topMargin=Ui.dp(this,8);
        root.addView(swipeModeHint,shP);

        qrSection = challengeCard(root, R.string.mode_qr, R.drawable.ic_qr_mode);
        buildQrSection(qrSection);
        mathSection = challengeCard(root, R.string.mode_math, R.drawable.ic_math_mode);
        buildMathSection(mathSection);
        drawSection = challengeCard(root, R.string.mode_draw, R.drawable.ic_draw_mode);
        buildDrawSection(drawSection);
        memorySection = challengeCard(root, R.string.mode_memory, R.drawable.ic_memory);
        LinearLayout levels = new LinearLayout(this);
        for (int i = 0; i < 3; i++) {
            final int level = i;
            memoryButtons[i] = selectable(getString(R.string.memory_steps, WakeRules.length(i)), () -> {
                alarm.memoryLevel = level;
                updateMemoryStyles();
            });
            LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, -2, 1);
            if (i > 0) params.leftMargin = Ui.dp(this, 6);
            levels.addView(memoryButtons[i], params);
        }
        memorySection.addView(levels);
        memorySection.addView(description(R.string.memory_help));
        lightSection = challengeCard(root, R.string.mode_light, R.drawable.ic_light);
        lightSection.addView(description(R.string.light_help));
        String[] ranks = getResources().getStringArray(R.array.game_levels);
        for (int k=0;k<4;k++) {
            final int game=k;
            panels[k]=challengeCard(root,AlarmModel.TITLES[k],icons[k]);
            LinearLayout options=new LinearLayout(this);
            panels[k].addView(options);
            for (int l=0;l<3;l++) {
                final int rank=l;
                choices[k][l]=selectable(ranks[k*3+l],()->{ alarm.levels[game]=rank; refreshModeUi(); });
                LinearLayout.LayoutParams spec=new LinearLayout.LayoutParams(0,-2,1);
                if (l>0) spec.setMarginStart(Ui.dp(this,6));
                options.addView(choices[k][l],spec);
            }
            panels[k].addView(description(AlarmModel.HELP[k]));
        }

        section(root,getString(R.string.snooze));
        snoozeEnabled = new Switch(this);
        snoozeEnabled.setText(R.string.enable_reminder);
        snoozeEnabled.setTextColor(Ui.text(this));
        snoozeEnabled.setChecked(alarm.snoozeMinutes > 0);
        root.addView(snoozeEnabled, new LinearLayout.LayoutParams(-1, Ui.dp(this, 48)));
        LinearLayout reminderOptions = new LinearLayout(this);
        reminderOptions.setOrientation(LinearLayout.VERTICAL);
        reminderOptions.addView(durationControl());
        TextView help = Ui.text(this, getString(R.string.reminder_help), 13, Ui.muted(this), false);
        help.setPadding(0, Ui.dp(this, 10), 0, Ui.dp(this, 8));
        reminderOptions.addView(help);
        reminderMode = spinner(getResources().getStringArray(R.array.reminder_modes));
        reminderMode.setSelection(alarm.snoozeSameMode ? 0 : 1);
        reminderOptions.addView(reminderMode, new LinearLayout.LayoutParams(-1, Ui.dp(this, 52)));
        reminderOptions.setVisibility(snoozeEnabled.isChecked() ? View.VISIBLE : View.GONE);
        root.addView(reminderOptions, new LinearLayout.LayoutParams(-1, -2));
        snoozeEnabled.setOnCheckedChangeListener((button, checked) ->
                reminderOptions.setVisibility(checked ? View.VISIBLE : View.GONE));

        Button test = outlinedButton(getString(R.string.test_alarm));
        test.setOnClickListener(v->testAlarm());
        LinearLayout.LayoutParams testP=new LinearLayout.LayoutParams(-1,Ui.dp(this,58));
        testP.topMargin=Ui.dp(this,32);
        root.addView(test,testP);

        TextView security=Ui.text(this,getString(R.string.security_note),13,Ui.muted(this),false);
        security.setLineSpacing(0,1.2f);
        LinearLayout.LayoutParams secp=new LinearLayout.LayoutParams(-1,-2); secp.topMargin=Ui.dp(this,24);
        root.addView(security,secp);

        LinearLayout saveBar = new LinearLayout(this);
        saveBar.setPadding(Ui.dp(this,20),Ui.dp(this,10),Ui.dp(this,20),Ui.dp(this,14));
        saveBar.setBackgroundColor(Ui.bg(this));
        Button save = button(getString(R.string.save),Color.WHITE,Ui.accent(this));
        save.setBackground(Ui.gradient(16,this));
        save.setTextSize(17);
        save.setOnClickListener(v->saveAlarm());
        saveButton = save;
        saveBar.addView(save,new LinearLayout.LayoutParams(-1,Ui.dp(this,60)));
        sheet.addView(saveBar,new LinearLayout.LayoutParams(-1,Ui.dp(this,84)));

        sheet.setCallback(new SwipeSheetLayout.Callback() {
            @Override public void onExpandedChanged(boolean expanded) {
                // Editing is allowed whether the sheet is expanded or not.
            }
            @Override public void onDismissed() {
                closeWithoutSaving();
            }
        });

        scrim.setOnClickListener(v -> sheet.dismissSheet());
        refreshModeUi();
        setContentView(screen);
        Ui.applySystemBarInsets(screen,0,0,0,0);
        screen.post(() -> sheet.setPeekHeightPx(Math.max(1,screen.getHeight()/2)));
    }

    private void buildTimePicker(LinearLayout root) {
        LinearLayout display = new LinearLayout(this);
        display.setGravity(Gravity.CENTER);
        display.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams displayP = new LinearLayout.LayoutParams(-1,-2);
        displayP.topMargin=Ui.dp(this,14);
        displayP.bottomMargin=Ui.dp(this,10);
        root.addView(display,displayP);

        hourDisplay = Ui.displayText(this,two(selectedHour),38,Ui.text(this));
        hourDisplay.setGravity(Gravity.CENTER);
        minuteDisplay = Ui.displayText(this,two(selectedMinute),38,Ui.text(this));
        minuteDisplay.setGravity(Gravity.CENTER);
        TextView colon = Ui.displayText(this,":",38,Ui.muted(this));
        colon.setGravity(Gravity.CENTER);

        hourDisplay.setBackground(Ui.rounded(Ui.surface2(this),16,this));
        minuteDisplay.setBackground(Ui.rounded(Ui.surface2(this),16,this));
        hourDisplay.setOnClickListener(v->showTimePickerDialog(MinimalClockView.MODE_HOUR));
        minuteDisplay.setOnClickListener(v->showTimePickerDialog(MinimalClockView.MODE_MINUTE));

        display.addView(hourDisplay,new LinearLayout.LayoutParams(Ui.dp(this,88),Ui.dp(this,66)));
        display.addView(colon,new LinearLayout.LayoutParams(Ui.dp(this,30),Ui.dp(this,66)));
        display.addView(minuteDisplay,new LinearLayout.LayoutParams(Ui.dp(this,88),Ui.dp(this,66)));
    }

    private void showTimePickerDialog(int initialMode) {
        final MinimalClockView picker = new MinimalClockView(this);
        picker.setTime(selectedHour,selectedMinute);

        LinearLayout content = new LinearLayout(this);
        content.setOrientation(LinearLayout.VERTICAL);
        content.setPadding(Ui.dp(this,20),Ui.dp(this,18),Ui.dp(this,20),Ui.dp(this,6));

        TextView title = Ui.displayText(this,getString(R.string.select_time).toUpperCase(Locale.getDefault()),13,Ui.muted(this));
        content.addView(title,new LinearLayout.LayoutParams(-1,-2));

        LinearLayout display = new LinearLayout(this);
        display.setGravity(Gravity.CENTER);
        display.setOrientation(LinearLayout.HORIZONTAL);
        LinearLayout.LayoutParams dp = new LinearLayout.LayoutParams(-1,-2);
        dp.topMargin=Ui.dp(this,14);
        dp.bottomMargin=Ui.dp(this,12);
        content.addView(display,dp);

        final TextView dialogHour = Ui.displayText(this,two(selectedHour),34,Ui.text(this));
        dialogHour.setGravity(Gravity.CENTER);
        final TextView dialogMinute = Ui.displayText(this,two(selectedMinute),34,Ui.text(this));
        dialogMinute.setGravity(Gravity.CENTER);
        TextView colon = Ui.displayText(this,":",34,Ui.muted(this));
        colon.setGravity(Gravity.CENTER);

        display.addView(dialogHour,new LinearLayout.LayoutParams(Ui.dp(this,82),Ui.dp(this,60)));
        display.addView(colon,new LinearLayout.LayoutParams(Ui.dp(this,28),Ui.dp(this,60)));
        display.addView(dialogMinute,new LinearLayout.LayoutParams(Ui.dp(this,82),Ui.dp(this,60)));

        picker.setListener((hour,minute,mode)-> {
            dialogHour.setText(two(hour));
            dialogMinute.setText(two(minute));
            updateDialogTimeStyle(dialogHour,dialogMinute,mode);
        });
        dialogHour.setOnClickListener(v->picker.setMode(MinimalClockView.MODE_HOUR));
        dialogMinute.setOnClickListener(v->picker.setMode(MinimalClockView.MODE_MINUTE));
        picker.setMode(initialMode);

        LinearLayout.LayoutParams pickerParams = new LinearLayout.LayoutParams(-1,Ui.dp(this,302));
        content.addView(picker,pickerParams);

        final Runnable applyPickedTime = () -> {
            selectedHour=picker.getHour();
            selectedMinute=picker.getMinute();
            hourDisplay.setText(two(selectedHour));
            minuteDisplay.setText(two(selectedMinute));
        };

        // If the user taps outside the dialog without pressing OK, the chosen time is kept.
        // If that tap lands on the "Save" button, the alarm is saved right away.
        final AlertDialog dialog = new AlertDialog(this) {
            @Override public boolean dispatchTouchEvent(MotionEvent ev) {
                if (ev.getActionMasked()==MotionEvent.ACTION_DOWN && isOutside(getWindow()!=null?getWindow().getDecorView():null,ev)) {
                    applyPickedTime.run();
                    boolean onSave=isOver(saveButton,ev);
                    dismiss();
                    if (onSave) saveAlarm();
                    return true;
                }
                return super.dispatchTouchEvent(ev);
            }
        };
        dialog.setView(content);
        dialog.setButton(DialogInterface.BUTTON_NEGATIVE,getString(R.string.cancel),(d,which)->{});
        dialog.setButton(DialogInterface.BUTTON_POSITIVE,getString(R.string.ok),(d,which)->applyPickedTime.run());
        dialog.setOnShowListener(d -> {
            dialog.getButton(AlertDialog.BUTTON_NEGATIVE).setTextColor(Ui.accent(this));
            dialog.getButton(AlertDialog.BUTTON_POSITIVE).setTextColor(Ui.accent(this));
        });
        dialog.setOnDismissListener(d -> { if (timeDialog==dialog) timeDialog=null; });
        timeDialog = dialog;
        dialog.show();
        if (dialog.getWindow()!=null) {
            dialog.getWindow().setBackgroundDrawable(Ui.rounded(Ui.surface(this),24,this));
            int maxWidth=getResources().getDisplayMetrics().widthPixels-Ui.dp(this,32);
            dialog.getWindow().setLayout(Math.min(Ui.dp(this,380),maxWidth),ViewGroup.LayoutParams.WRAP_CONTENT);
            dialog.getWindow().setDimAmount(0.68f);
        }
    }

    private static boolean isOutside(View decor,MotionEvent ev) {
        if (decor==null) return false;
        int[] loc=new int[2];
        decor.getLocationOnScreen(loc);
        float x=ev.getRawX(), y=ev.getRawY();
        return x<loc[0] || y<loc[1] || x>loc[0]+decor.getWidth() || y>loc[1]+decor.getHeight();
    }

    private static boolean isOver(View target,MotionEvent ev) {
        if (target==null || !target.isShown()) return false;
        int[] loc=new int[2];
        target.getLocationOnScreen(loc);
        float x=ev.getRawX(), y=ev.getRawY();
        return x>=loc[0] && y>=loc[1] && x<=loc[0]+target.getWidth() && y<=loc[1]+target.getHeight();
    }

    private void updateDialogTimeStyle(TextView hour,TextView minute,int mode) {
        boolean hourActive=mode==MinimalClockView.MODE_HOUR;
        hour.setBackground(hourActive?Ui.gradient(16,this):Ui.rounded(Ui.surface2(this),16,this));
        minute.setBackground(!hourActive?Ui.gradient(16,this):Ui.rounded(Ui.surface2(this),16,this));
        hour.setTextColor(hourActive?Color.WHITE:Ui.text(this));
        minute.setTextColor(!hourActive?Color.WHITE:Ui.text(this));
    }

    private void buildDrawSection(LinearLayout parent) {
        parent.addView(description(R.string.draw_level_title));
        LinearLayout row=new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        String[] labels={getString(R.string.draw_level_1),getString(R.string.draw_level_3),getString(R.string.draw_level_5)};
        for(int i=0;i<3;i++) {
            final int count=drawLevelValues[i];
            TextView b=selectable(labels[i],()->{ alarm.drawTargetCount=count; updateDrawLevelStyles(); });
            drawLevelButtons[i]=b;
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1f);
            if(i>0)p.leftMargin=Ui.dp(this,7);
            row.addView(b,p);
        }
        parent.addView(row,new LinearLayout.LayoutParams(-1,-2));
        TextView help=Ui.text(this,getString(R.string.draw_level_help),12,Ui.muted(this),false);
        help.setLineSpacing(0,1.15f);
        LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(-1,-2); hp.topMargin=Ui.dp(this,8);
        parent.addView(help,hp);
    }

    private void buildMathSection(LinearLayout parent) {
        parent.addView(description(R.string.math_difficulty));
        LinearLayout row=new LinearLayout(this);
        row.setOrientation(LinearLayout.HORIZONTAL);
        String[] labels={getString(R.string.difficulty_easy),getString(R.string.difficulty_hard),getString(R.string.difficulty_brutal)};
        String[] values={AlarmModel.MATH_EASY,AlarmModel.MATH_HARD,AlarmModel.MATH_BRUTAL};
        for(int i=0;i<3;i++) {
            final String difficulty=values[i];
            TextView b=selectable(labels[i],()->{ alarm.mathDifficulty=difficulty; updateDifficultyStyles(); });
            difficultyButtons[i]=b;
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,-2,1f);
            if(i>0)p.leftMargin=Ui.dp(this,7);
            row.addView(b,p);
        }
        parent.addView(row,new LinearLayout.LayoutParams(-1,-2));
        difficultyDescription=Ui.text(this,"",12,Ui.muted(this),false);
        difficultyDescription.setLineSpacing(0,1.15f);
        LinearLayout.LayoutParams hp=new LinearLayout.LayoutParams(-1,-2); hp.topMargin=Ui.dp(this,8);
        parent.addView(difficultyDescription,hp);
    }

    private void buildQrSection(LinearLayout parent) {
        TextView scopeHint=Ui.text(this,getString(R.string.qr_scope_help),13,Ui.muted(this),false);
        parent.addView(scopeHint,new LinearLayout.LayoutParams(-1,-2));

        LinearLayout scopeRow=new LinearLayout(this);
        scopeRow.setOrientation(LinearLayout.HORIZONTAL);
        qrGlobalButton=selectable(getString(R.string.qr_shared),()->setQrScope(true));
        qrIndividualButton=selectable(getString(R.string.qr_individual),()->setQrScope(false));
        LinearLayout.LayoutParams gp=new LinearLayout.LayoutParams(0,Ui.dp(this,48),1f);
        LinearLayout.LayoutParams ip=new LinearLayout.LayoutParams(0,Ui.dp(this,48),1f); ip.leftMargin=Ui.dp(this,8);
        scopeRow.addView(qrGlobalButton,gp); scopeRow.addView(qrIndividualButton,ip);
        LinearLayout.LayoutParams srp=new LinearLayout.LayoutParams(-1,-2); srp.topMargin=Ui.dp(this,10);
        parent.addView(scopeRow,srp);

        qrImage = new ImageView(this);
        qrImage.setAdjustViewBounds(true);
        qrImage.setBackgroundColor(Color.WHITE);
        qrImage.setPadding(Ui.dp(this,12),Ui.dp(this,12),Ui.dp(this,12),Ui.dp(this,12));
        LinearLayout.LayoutParams qrp=new LinearLayout.LayoutParams(-1,-2); qrp.topMargin=Ui.dp(this,12);
        parent.addView(qrImage,qrp);

        TextView sizeTitle=Ui.text(this,getString(R.string.qr_print_size),13,Ui.muted(this),true);
        LinearLayout.LayoutParams stp=new LinearLayout.LayoutParams(-1,-2); stp.topMargin=Ui.dp(this,12);
        parent.addView(sizeTitle,stp);

        LinearLayout sizeRow=new LinearLayout(this);
        sizeRow.setOrientation(LinearLayout.HORIZONTAL);
        String[] sizeLabels={
                getString(R.string.qr_size_small),
                getString(R.string.qr_size_medium),
                getString(R.string.qr_size_large)
        };
        for(int i=0;i<3;i++) {
            final int sizeMm=qrSizeValuesMm[i];
            TextView b=selectable(sizeLabels[i],()->{
                AppSettings.setQrPrintSizeMm(this,sizeMm);
                updateQrSizeStyles();
            });
            b.setTextSize(13);
            b.setLineSpacing(0,1.1f);
            qrSizeButtons[i]=b;
            LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(0,Ui.dp(this,50),1f);
            if(i>0)p.leftMargin=Ui.dp(this,8);
            sizeRow.addView(b,p);
        }
        LinearLayout.LayoutParams szrp=new LinearLayout.LayoutParams(-1,-2); szrp.topMargin=Ui.dp(this,8);
        parent.addView(sizeRow,szrp);

        LinearLayout actionRow=new LinearLayout(this);
        actionRow.setOrientation(LinearLayout.HORIZONTAL);
        actionRow.setGravity(Gravity.CENTER_VERTICAL);

        qrSaveButton=button(getString(R.string.save_qr_gallery),Ui.accent(this),Ui.surface2(this));
        qrSaveButton.setTextSize(13.5f);
        qrSaveButton.setMaxLines(2);
        qrSaveButton.setPadding(Ui.dp(this,10),0,Ui.dp(this,10),0);
        qrSaveButton.setBackground(Ui.outlined(Ui.surface2(this),Ui.accent(this),16,this));
        qrSaveButton.setOnClickListener(v->downloadQr());
        LinearLayout.LayoutParams dp=new LinearLayout.LayoutParams(0,Ui.dp(this,54),1f);
        actionRow.addView(qrSaveButton,dp);

        qrPrintButton=button(getString(R.string.print_qr_a4),Ui.text(this),Color.TRANSPARENT);
        qrPrintButton.setTextSize(13.5f);
        qrPrintButton.setMaxLines(2);
        qrPrintButton.setPadding(Ui.dp(this,10),0,Ui.dp(this,10),0);
        qrPrintButton.setBackground(Ui.outlined(Color.TRANSPARENT,Ui.accent(this),16,this));
        qrPrintButton.setOnClickListener(v->printQr());
        LinearLayout.LayoutParams printButtonParams=new LinearLayout.LayoutParams(0,Ui.dp(this,54),1f);
        printButtonParams.leftMargin=Ui.dp(this,8);
        actionRow.addView(qrPrintButton,printButtonParams);

        LinearLayout.LayoutParams arp=new LinearLayout.LayoutParams(-1,-2); arp.topMargin=Ui.dp(this,10);
        parent.addView(actionRow,arp);

        TextView print=Ui.text(this,getString(R.string.qr_export_help),12,Ui.muted(this),false);
        LinearLayout.LayoutParams pp=new LinearLayout.LayoutParams(-1,-2); pp.topMargin=Ui.dp(this,8);
        parent.addView(print,pp);
    }

    private LinearLayout card() {
        LinearLayout c=new LinearLayout(this);
        c.setOrientation(LinearLayout.VERTICAL);
        c.setPadding(Ui.dp(this,16),Ui.dp(this,14),Ui.dp(this,16),Ui.dp(this,14));
        c.setBackground(Ui.rounded(Ui.surface(this),18,this));
        return c;
    }

    private void addCard(LinearLayout root,View v,int top) {
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);
        p.topMargin=Ui.dp(this,top);
        root.addView(v,p);
    }

    private void section(LinearLayout root,String s) {
        TextView t=Ui.displayText(this,s,13,Ui.muted(this));
        LinearLayout.LayoutParams p=new LinearLayout.LayoutParams(-1,-2);
        p.topMargin=Ui.dp(this,22); p.bottomMargin=Ui.dp(this,8);
        root.addView(t,p);
    }

    private Button button(String text,int textColor,int background) {
        Button b=new Button(this);
        b.setAllCaps(false);
        b.setText(text);
        b.setTextColor(textColor);
        b.setTextSize(15);
        b.setGravity(Gravity.CENTER);
        b.setPadding(Ui.dp(this,16),0,Ui.dp(this,16),0);
        b.setBackground(Ui.rounded(background,16,this));
        return b;
    }

    private Button outlinedButton(String text) {
        Button b=button(text,Ui.text(this),Color.TRANSPARENT);
        b.setBackground(Ui.outlined(Color.TRANSPARENT,Ui.accent(this),16,this));
        return b;
    }

    private TextView selectable(String text,Runnable click) {
        TextView v=Ui.text(this,text,14,Ui.text(this),true);
        v.setGravity(Gravity.CENTER);
        v.setBackground(Ui.rounded(Ui.surface(this),15,this));
        v.setMinHeight(Ui.dp(this,48));
        v.setOnClickListener(x->click.run());
        return v;
    }

    private LinearLayout selectableWithIcon(String text,int icon,Runnable click) {
        LinearLayout box = new LinearLayout(this);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER);
        box.setMinimumHeight(Ui.dp(this, 76));
        box.setPadding(0, Ui.dp(this, 8), 0, Ui.dp(this, 8));
        box.setBackground(Ui.rounded(Ui.surface(this),15,this));
        box.setClickable(true);
        box.setFocusable(true);

        ImageView image = new ImageView(this);
        image.setImageResource(icon);
        image.setScaleType(ImageView.ScaleType.CENTER_INSIDE);
        box.addView(image,new LinearLayout.LayoutParams(Ui.dp(this,18),Ui.dp(this,18)));

        TextView label = Ui.text(this,text,13,Ui.text(this),true);
        label.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1,-2);
        lp.topMargin=Ui.dp(this,4);
        box.addView(label,lp);
        box.setTag(label);
        box.setOnClickListener(v->{ Ui.pop(v); click.run(); });
        return box;
    }

    private Spinner spinner(String[] values) {
        Spinner s=new Spinner(this);
        ArrayAdapter<String> ad=new ArrayAdapter<String>(this,android.R.layout.simple_spinner_item,values) {
            @Override public View getView(int position,View convertView,ViewGroup parent) {
                View v=super.getView(position,convertView,parent);
                if(v instanceof TextView){ ((TextView)v).setTextColor(Ui.text(EditAlarmActivity.this)); ((TextView)v).setTextSize(15); }
                return v;
            }
            @Override public View getDropDownView(int position,View convertView,ViewGroup parent) {
                View v=super.getDropDownView(position,convertView,parent);
                if(v instanceof TextView){ ((TextView)v).setTextColor(Ui.text(EditAlarmActivity.this)); ((TextView)v).setBackgroundColor(Ui.surface2(EditAlarmActivity.this)); ((TextView)v).setPadding(Ui.dp(EditAlarmActivity.this,14),Ui.dp(EditAlarmActivity.this,14),Ui.dp(EditAlarmActivity.this,14),Ui.dp(EditAlarmActivity.this,14)); }
                return v;
            }
        };
        ad.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        s.setAdapter(ad);
        s.setBackground(Ui.rounded(Ui.surface(this),16,this));
        s.setPadding(Ui.dp(this,12),0,Ui.dp(this,12),0);
        return s;
    }

    private void updateDayStyle(int i) {
        boolean on=(alarm.repeatMask&(1<<i))!=0;
        dayViews[i].setTextColor(on?Color.WHITE:Ui.text(this));
        dayViews[i].setBackground(on?Ui.gradient(22,this):Ui.rounded(Ui.surface(this),22,this));
    }

    private void toggleMode(int bit) {
        if (!WakeRules.canToggle(alarm.wakeModeMask, bit)) {
            Toast.makeText(this, R.string.challenge_limit, Toast.LENGTH_SHORT).show();
            return;
        }
        alarm.wakeModeMask ^= bit;
        if (bit==AlarmModel.SMILE && (alarm.wakeModeMask & bit)!=0 &&
                checkSelfPermission(android.Manifest.permission.CAMERA)!=android.content.pm.PackageManager.PERMISSION_GRANTED)
            requestPermissions(new String[]{android.Manifest.permission.CAMERA}, 307);
        refreshModeUi();
    }

    private void setQrScope(boolean global) {
        if(alarm.useGlobalQr==global) return;
        alarm.useGlobalQr=global;
        if(!global && (alarm.customQrToken==null || alarm.customQrToken.isEmpty())) alarm.customQrToken=QrUtils.newToken();
        qrSaveButton.setText(R.string.save_qr_gallery);
        qrSaveButton.setTextColor(Ui.accent(this));
        qrSaveButton.setBackground(Ui.outlined(Ui.surface2(this),Ui.accent(this),16,this));
        if (qrPrintButton != null) {
            qrPrintButton.setText(R.string.print_qr_a4);
            qrPrintButton.setTextColor(Ui.text(this));
            qrPrintButton.setBackground(Ui.outlined(Color.TRANSPARENT,Ui.accent(this),16,this));
        }
        refreshQr();
        updateQrScopeStyles();
    }

    private void refreshModeUi() {
        int count = Integer.bitCount(alarm.wakeModeMask);
        modeHelp.setText(count >= WakeRules.MAX_CHALLENGES ? getString(R.string.challenge_limit)
                : getString(R.string.wake_mode_help, count, WakeRules.MAX_CHALLENGES));
        modeHelp.setTextColor(count > WakeRules.MAX_CHALLENGES ? Ui.DANGER : Ui.muted(this));
        styleModeButton(memoryButton, alarm.usesMemory());
        styleModeButton(lightButton, alarm.usesLight());
        memorySection.setVisibility(alarm.usesMemory() ? View.VISIBLE : View.GONE);
        lightSection.setVisibility(alarm.usesLight() ? View.VISIBLE : View.GONE);
        updateMemoryStyles();
        styleModeButton(qrModeButton,alarm.usesQr());
        styleModeButton(mathModeButton,alarm.usesMath());
        styleModeButton(drawModeButton,alarm.usesDraw());
        swipeModeHint.setVisibility(alarm.hasAnyChallenge()?View.GONE:View.VISIBLE);
        drawSection.setVisibility(alarm.usesDraw()?View.VISIBLE:View.GONE);
        qrSection.setVisibility(alarm.usesQr()?View.VISIBLE:View.GONE);
        mathSection.setVisibility(alarm.usesMath()?View.VISIBLE:View.GONE);
        for (int i=0;i<4;i++) {
            boolean on=(alarm.wakeModeMask & (AlarmModel.ROTATION << i))!=0;
            styleModeButton(games[i],on);
            panels[i].setVisibility(on?View.VISIBLE:View.GONE);
            for (int l=0;l<3;l++) styleSelectable(choices[i][l],alarm.levels[i]==l);
        }
        int position = 0;
        for (LinearLayout card : new LinearLayout[]{qrSection, mathSection, drawSection, memorySection, lightSection, panels[0], panels[1], panels[2], panels[3]}) {
            if (card.getVisibility() != View.VISIBLE) continue;
            TextView title = (TextView) card.getChildAt(0);
            String name = getString((int) title.getTag());
            title.setText(Integer.bitCount(alarm.wakeModeMask) > 1 ? (++position) + "  ·  " + name : name);
        }
        updateDrawLevelStyles();
        updateDifficultyStyles();
        updateQrScopeStyles();
        updateQrSizeStyles();
        if(alarm.usesQr()) refreshQr();
    }

    private void styleModeButton(LinearLayout v,boolean selected) {
        if (v == null) return;
        v.setAlpha(!selected && Integer.bitCount(alarm.wakeModeMask) >= WakeRules.MAX_CHALLENGES ? .55f : 1f);
        v.setSelected(selected);
        v.setBackground(selected?Ui.gradient(15,this):Ui.rounded(Ui.surface(this),15,this));
        Object tag=v.getTag();
        if(tag instanceof TextView) ((TextView)tag).setTextColor(selected?Color.WHITE:Ui.text(this));
        for(int i=0;i<v.getChildCount();i++) {
            View child = v.getChildAt(i);
            if(child instanceof ImageView) {
                ((ImageView)child).setColorFilter(selected?Color.WHITE:Ui.text(this));
                child.setAlpha(selected?1f:.76f);
            }
        }
    }

    private void styleSelectable(TextView v,boolean selected) {
        boolean dark = Ui.isDark(this);
        v.setSelected(selected);
        int tint = Ui.accent(this);
        v.setTextColor(selected ? Ui.text(this) : Ui.muted(this));
        v.setBackground(selected
                ? Ui.outlined((tint & 0x00FFFFFF) | (dark ? 0x44000000 : 0x1F000000), tint, 12, this)
                : Ui.rounded(Ui.surface2(this), 12, this));
    }

    private void updateDrawLevelStyles() {
        if (drawLevelButtons[0] == null) return;
        int current = AlarmModel.normalizeDrawCount(alarm.drawTargetCount);
        for (int i = 0; i < 3; i++) {
            styleSelectable(drawLevelButtons[i], current == drawLevelValues[i]);
        }
    }

    private void updateQrSizeStyles() {
        if (qrSizeButtons[0] == null) return;
        int current = AppSettings.getQrPrintSizeMm(this);
        for (int i = 0; i < 3; i++) {
            styleSelectable(qrSizeButtons[i], current == qrSizeValuesMm[i]);
        }
    }

    private void updateDifficultyStyles() {
        if(difficultyButtons[0]==null) return;
        styleSelectable(difficultyButtons[0],AlarmModel.MATH_EASY.equals(alarm.mathDifficulty));
        styleSelectable(difficultyButtons[1],AlarmModel.MATH_HARD.equals(alarm.mathDifficulty));
        styleSelectable(difficultyButtons[2],AlarmModel.MATH_BRUTAL.equals(alarm.mathDifficulty));
        if (difficultyDescription != null) {
            if (AlarmModel.MATH_HARD.equals(alarm.mathDifficulty)) {
                difficultyDescription.setText(R.string.math_hard_description);
            } else if (AlarmModel.MATH_BRUTAL.equals(alarm.mathDifficulty)) {
                difficultyDescription.setText(R.string.math_brutal_description);
            } else {
                difficultyDescription.setText(R.string.math_easy_description);
            }
        }
    }

    private void updateQrScopeStyles() {
        if(qrGlobalButton==null) return;
        styleSelectable(qrGlobalButton,alarm.useGlobalQr);
        styleSelectable(qrIndividualButton,!alarm.useGlobalQr);
    }

    private void refreshQr() {
        try {
            shownQrToken=QrUtils.tokenFor(this,alarm);
            qrBitmap=QrUtils.bitmap(shownQrToken,800);
            qrImage.setImageBitmap(qrBitmap);
        } catch(Exception e) {
            Toast.makeText(this,R.string.qr_generation_failed,Toast.LENGTH_LONG).show();
        }
    }

    private void chooseSound() {
        stopVolumePreview();
        int builtInCount = BuiltInSounds.ALL.length;
        String[] choices = new String[builtInCount + 2];
        choices[0] = getString(R.string.default_phone_alarm);
        for (int i = 0; i < builtInCount; i++) {
            choices[i + 1] = getString(BuiltInSounds.ALL[i].nameResId);
        }
        choices[builtInCount + 1] = getString(R.string.choose_sound_files);

        int currentIndex = 0;
        int builtInIdx = BuiltInSounds.indexOfUri(this, soundUri);
        if (builtInIdx >= 0) currentIndex = builtInIdx + 1;
        else if (soundUri != null && !soundUri.isEmpty()) currentIndex = builtInCount + 1;

        final int[] selectedIndex = {currentIndex};
        Ui.dialogBuilder(this)
                .setTitle(R.string.alarm_sound_title)
                .setSingleChoiceItems(choices, currentIndex, (d, which) -> {
                    if (which == builtInCount + 1) {
                        stopVolumePreview();
                        d.dismiss();
                        Intent i = new Intent(Intent.ACTION_OPEN_DOCUMENT);
                        i.addCategory(Intent.CATEGORY_OPENABLE);
                        i.setType("audio/*");
                        i.addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION | Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
                        startActivityForResult(i, REQ_AUDIO);
                        return;
                    }
                    selectedIndex[0] = which;
                    String previewUri = which == 0 ? "" : BuiltInSounds.ALL[which - 1].uriString(this);
                    previewSoundUri(previewUri, volumeSeek.getProgress());
                })
                .setNegativeButton(R.string.cancel, (d, w) -> stopVolumePreview())
                .setPositiveButton(R.string.ok, (d, w) -> {
                    stopVolumePreview();
                    int sel = selectedIndex[0];
                    if (sel == 0) {
                        soundUri = "";
                        soundName = "System alarm";
                    } else if (sel >= 1 && sel <= builtInCount) {
                        BuiltInSounds.Entry entry = BuiltInSounds.ALL[sel - 1];
                        soundUri = entry.uriString(this);
                        soundName = getString(entry.nameResId);
                    }
                    updateSoundText();
                })
                .setOnCancelListener(d -> stopVolumePreview())
                .show();
    }

    @Override protected void onActivityResult(int requestCode,int resultCode,Intent data) {
        super.onActivityResult(requestCode,resultCode,data);
        if(requestCode==PICK_VIDEO) {
            if(egg==null || resultCode!=RESULT_OK || data==null || data.getData()==null) return;
            Uri file=data.getData();
            if(!"content".equals(file.getScheme())) return;
            try {
                getContentResolver().takePersistableUriPermission(file,Intent.FLAG_GRANT_READ_URI_PERMISSION);
                alarm.videoUri=file.toString();
                egg.setChecked(true);
            } catch(SecurityException ex) { Toast.makeText(this,R.string.video_error,Toast.LENGTH_SHORT).show(); }
            return;
        }
        if(requestCode==REQ_AUDIO && resultCode==RESULT_OK && data!=null && data.getData()!=null){
            Uri uri=data.getData();
            try { getContentResolver().takePersistableUriPermission(uri,Intent.FLAG_GRANT_READ_URI_PERMISSION); }
            catch(Exception ignored) {}
            soundUri=uri.toString();
            soundName=displayName(uri);
            updateSoundText();
        }
    }

    private String displayName(Uri uri) {
        try(Cursor c=getContentResolver().query(uri,new String[]{OpenableColumns.DISPLAY_NAME},null,null,null)) {
            if(c!=null&&c.moveToFirst()) return c.getString(0);
        } catch(Exception ignored) {}
        return "Custom sound";
    }

    private void updateSoundText() {
        if(soundUri==null||soundUri.isEmpty()) soundButton.setText(R.string.default_system_alarm_display);
        else {
            String builtIn = BuiltInSounds.displayName(this, soundUri);
            if (builtIn != null) soundButton.setText(builtIn);
            else if(soundName==null||soundName.trim().isEmpty()||"Custom sound".equals(soundName)) soundButton.setText(R.string.custom_sound);
            else soundButton.setText(soundName);
        }
    }

    private void previewSoundUri(String uriString, int volumePercent) {
        stopVolumePreview();
        if (AlarmService.getActiveAlarmId(this) >= 0) return;
        try {
            Uri uri = uriString == null || uriString.isEmpty()
                    ? RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    : BuiltInSounds.resolveUri(this, uriString);
            if (uri == null) uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
            previewPlayer = new MediaPlayer();
            previewPlayer.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build());
            previewPlayer.setDataSource(this, uri);
            previewPlayer.setLooping(true);
            previewPlayer.prepare();
            updatePreviewVolume(volumePercent);
            previewPlayer.start();
            previewHandler.postDelayed(stopPreviewRunnable, 2200);
        } catch (Exception e) {
            stopVolumePreview();
        }
    }

    private void startVolumePreview() {
        previewHandler.removeCallbacks(stopPreviewRunnable);
        if (previewPlayer != null) return;
        if (AlarmService.getActiveAlarmId(this) >= 0) return;
        try {
            Uri uri = soundUri == null || soundUri.isEmpty()
                    ? RingtoneManager.getDefaultUri(RingtoneManager.TYPE_ALARM)
                    : BuiltInSounds.resolveUri(this, soundUri);
            if (uri == null) uri = RingtoneManager.getDefaultUri(RingtoneManager.TYPE_NOTIFICATION);
            previewPlayer = new MediaPlayer();
            previewPlayer.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_ALARM)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build());
            previewPlayer.setDataSource(this,uri);
            previewPlayer.setLooping(true);
            previewPlayer.prepare();
            updatePreviewVolume(volumeSeek.getProgress());
            previewPlayer.start();
        } catch(Exception e) {
            stopVolumePreview();
        }
    }

    private void updatePreviewVolume(int percent) {
        if (previewPlayer == null) return;
        float v=Math.max(0f,Math.min(1f,percent/100f));
        try { previewPlayer.setVolume(v,v); } catch(Exception ignored) {}
    }

    private void stopVolumePreview() {
        previewHandler.removeCallbacks(stopPreviewRunnable);
        if (previewPlayer != null) {
            try { previewPlayer.stop(); } catch(Exception ignored) {}
            try { previewPlayer.release(); } catch(Exception ignored) {}
            previewPlayer=null;
        }
    }

    private void downloadQr() {
        try {
            collectForm(false);
            shownQrToken=QrUtils.tokenFor(this,alarm);
            qrBitmap=QrUtils.bitmap(shownQrToken,1000);
            String file=alarm.useGlobalQr?"NoChoiceAlarm-QR-commun.png":"NoChoiceAlarm-QR-"+alarm.id+".png";
            QrUtils.saveToGallery(this,qrBitmap,file);
            qrSaveButton.setText(R.string.qr_saved);
            qrSaveButton.setTextColor(Color.WHITE);
            qrSaveButton.setBackground(Ui.gradient(16,this));
            Toast.makeText(this,R.string.qr_saved_gallery,Toast.LENGTH_LONG).show();
        } catch(Exception e) {
            Toast.makeText(this,getString(R.string.qr_save_error,e.getMessage()),Toast.LENGTH_LONG).show();
        }
    }

    private void printQr() {
        try {
            collectForm(false);
            shownQrToken=QrUtils.tokenFor(this,alarm);
            qrBitmap=QrUtils.bitmap(shownQrToken,1200);
            QrUtils.printOnA4(this,qrBitmap,getString(R.string.qr_print_job),AppSettings.getQrPrintSizeMm(this));
            if (qrPrintButton != null) {
                qrPrintButton.setText(R.string.print_action_done);
                qrPrintButton.setTextColor(Color.WHITE);
                qrPrintButton.setBackground(Ui.gradient(16,this));
            }
            Toast.makeText(this,R.string.qr_print_opened,Toast.LENGTH_LONG).show();
        } catch(Exception e) {
            Toast.makeText(this,getString(R.string.qr_print_error,e.getMessage()),Toast.LENGTH_LONG).show();
        }
    }

    private int snoozeValue() {
        return snoozeEnabled.isChecked() ? WakeRules.minutes(minutesField.getText().toString()) : 0;
    }

    private LinearLayout durationControl() {
        LinearLayout row = new LinearLayout(this);
        row.setGravity(Gravity.CENTER);
        row.setBackground(Ui.rounded(Ui.surface(this), 16, this));
        minutesField = new EditText(this);
        minutesField.setInputType(android.text.InputType.TYPE_CLASS_NUMBER);
        minutesField.setFilters(new android.text.InputFilter[]{new android.text.InputFilter.LengthFilter(2)});
        minutesField.setSingleLine(true);
        minutesField.setSelectAllOnFocus(true);
        minutesField.setGravity(Gravity.CENTER);
        minutesField.setTextColor(Ui.text(this));
        minutesField.setTextSize(21);
        minutesField.setContentDescription(getString(R.string.minutes_range));
        minutesField.setText(String.valueOf(alarm.snoozeMinutes > 0 ? alarm.snoozeMinutes : 5));
        minutesField.setOnFocusChangeListener((v, focused) -> {
            if (!focused) minutesField.setText(String.valueOf(WakeRules.minutes(minutesField.getText().toString())));
        });
        minutesField.setOnEditorActionListener((v, action, event) -> {
            minutesField.clearFocus();
            return false;
        });
        row.addView(stepButton(-5));
        row.addView(minutesField, new LinearLayout.LayoutParams(0, -2, 1));
        row.addView(Ui.text(this, "min", 14, Ui.muted(this), false));
        row.addView(stepButton(5));
        return row;
    }

    private Button stepButton(int delta) {
        Button button = button(delta < 0 ? "‹" : "›", Ui.text(this), Color.TRANSPARENT);
        button.setTextSize(30);
        button.setContentDescription(getString(delta < 0 ? R.string.less_minutes : R.string.more_minutes));
        button.setOnClickListener(v -> {
            minutesField.setText(String.valueOf(WakeRules.step(minutesField.getText().toString(), delta)));
            minutesField.selectAll();
        });
        return button;
    }

    private TextView description(int text) {
        TextView view = Ui.text(this, getString(text), 13, Ui.muted(this), false);
        view.setPadding(0, Ui.dp(this, 6), 0, Ui.dp(this, 10));
        return view;
    }

    private LinearLayout challengeCard(LinearLayout parent, int title, int icon) {
        LinearLayout card = new LinearLayout(this);
        card.setOrientation(LinearLayout.VERTICAL);
        int pad = Ui.dp(this, 14);
        card.setPadding(pad, pad, pad, pad);
        card.setBackground(Ui.outlined(Ui.surface(this), Ui.stroke(this), 18, this));
        TextView heading = Ui.text(this, getString(title), 17, Ui.text(this), true);
        android.graphics.drawable.Drawable symbol = getDrawable(icon).mutate();
        symbol.setTint(Ui.accent(this));
        heading.setTag(title);
        heading.setCompoundDrawablesWithIntrinsicBounds(symbol, null, null, null);
        heading.setCompoundDrawablePadding(Ui.dp(this, 10));
        heading.setGravity(Gravity.CENTER_VERTICAL);
        heading.setPadding(0, 0, 0, Ui.dp(this, 6));
        card.addView(heading);
        LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, -2);
        p.topMargin = pad;
        parent.addView(card, p);
        return card;
    }

    private void updateMemoryStyles() {
        for (int i = 0; i < memoryButtons.length; i++) styleSelectable(memoryButtons[i], alarm.memoryLevel == i);
    }

    private int rampIndex(int s){ if(s==30)return 1;if(s==60)return 2;if(s==90)return 3;if(s==120)return 4;return 0; }
    private int rampValue(){ int p=rampSpinner.getSelectedItemPosition(); return p==1?30:p==2?60:p==3?90:p==4?120:0; }

    private void collectForm(boolean forceEnabled) {
        alarm.hour=selectedHour;
        alarm.minute=selectedMinute;
        alarm.label=label.getText().toString().trim();
        alarm.soundUri=soundUri==null?"":soundUri;
        alarm.soundName=soundName==null||soundName.trim().isEmpty()?"System alarm":soundName;
        alarm.snoozeMinutes=snoozeValue();
        alarm.snoozeSameMode = reminderMode.getSelectedItemPosition() != 1;
        alarm.vibrationPattern = Math.max(0, vibrationPattern.getSelectedItemPosition());
        alarm.volumePercent=volumeSeek.getProgress();
        alarm.volumeRampSeconds=rampValue();
        alarm.vibrationEnabled=vibrationSwitch.isChecked();
        alarm.drawTargetCount=AlarmModel.normalizeDrawCount(alarm.drawTargetCount);
        if(!alarm.useGlobalQr && (alarm.customQrToken==null||alarm.customQrToken.isEmpty())) alarm.customQrToken=QrUtils.newToken();
        if(forceEnabled) alarm.enabled=true;
    }

    private boolean validChallenges() {
        if (WakeRules.validModes(alarm.wakeModeMask)) return true;
        Toast.makeText(this, R.string.challenge_limit, Toast.LENGTH_LONG).show();
        modeHelp.requestRectangleOnScreen(new android.graphics.Rect(0, 0, modeHelp.getWidth(), modeHelp.getHeight()));
        return false;
    }

    private void testAlarm() {
        if (!validChallenges()) return;
        stopVolumePreview();
        collectForm(false);
        if(AlarmService.getActiveAlarmId(this)>=0) {
            Toast.makeText(this,R.string.test_real_alarm_active,Toast.LENGTH_LONG).show();
            return;
        }
        String json=alarm.toJsonString();
        if(json.isEmpty()) {
            Toast.makeText(this,R.string.test_prepare_failed,Toast.LENGTH_LONG).show();
            return;
        }
        Intent service=new Intent(this,AlarmService.class)
                .setAction(AlarmService.ACTION_START)
                .putExtra(AlarmScheduler.EXTRA_ALARM_ID,alarm.id)
                .putExtra(AlarmService.EXTRA_TEST,true)
                .putExtra(AlarmService.EXTRA_ALARM_JSON,json);
        if(Build.VERSION.SDK_INT>=26) startForegroundService(service); else startService(service);

        Intent ring=new Intent(this,RingActivity.class)
                .putExtra(AlarmScheduler.EXTRA_ALARM_ID,alarm.id)
                .putExtra(AlarmService.EXTRA_TEST,true)
                .putExtra(AlarmService.EXTRA_ALARM_JSON,json);
        startActivity(ring);
    }

    private void saveAlarm() {
        if (!validChallenges()) return;
        stopVolumePreview();
        if (timeDialog!=null) {
            AlertDialog open=timeDialog;
            timeDialog=null;
            try { open.dismiss(); } catch(Exception ignored) {}
        }
        collectForm(true);
        AlarmModel previous = AlarmStore.get(this, alarm.id);
        if (previous != null && previous.snoozeMinutes != alarm.snoozeMinutes)
            AlarmScheduler.cancelSnooze(this, alarm.id);
        AlarmStore.save(this,alarm);
        AlarmScheduler.schedule(this,alarm);
        AlarmStatusNotifier.update(this);
        Toast.makeText(this,AlarmScheduler.timeUntilText(this,alarm),Toast.LENGTH_LONG).show();
        finish();
        overridePendingTransition(0,0);
    }

    private void closeWithoutSaving() {
        stopVolumePreview();
        finish();
        overridePendingTransition(0,0);
    }

    private String two(int value) {
        return String.format(Locale.ROOT,"%02d",value);
    }

    @Override public void onBackPressed() {
        if (sheet != null) sheet.dismissSheet();
        else closeWithoutSaving();
    }

    private void pickLocalVideo() {
        Intent choose=new Intent(Intent.ACTION_OPEN_DOCUMENT).addCategory(Intent.CATEGORY_OPENABLE)
                        .setType("video/*").putExtra(Intent.EXTRA_LOCAL_ONLY,true)
                        .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION|Intent.FLAG_GRANT_PERSISTABLE_URI_PERMISSION);
                try { startActivityForResult(choose,PICK_VIDEO); }
                catch(android.content.ActivityNotFoundException ex) { Toast.makeText(this,R.string.video_error,Toast.LENGTH_SHORT).show(); }
    }

    @Override protected void onPause() {
        stopVolumePreview();
        super.onPause();
    }

    @Override public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) Ui.showStatusBar(this);
    }
}
