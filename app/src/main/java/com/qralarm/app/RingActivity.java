package com.qralarm.app;

import android.app.Activity;
import android.content.Intent;
import android.graphics.Color;
import android.os.Build;
import android.os.Bundle;
import android.text.InputType;
import android.view.Gravity;
import android.view.WindowManager;
import android.widget.Button;
import android.widget.EditText;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.Space;
import android.widget.TextView;
import android.widget.Toast;

public class RingActivity extends Activity {
    private static final int REQ_SCAN = 88;
    private static final String STATE_QR_DONE = "qr_done";
    private static final String STATE_MATH_DONE = "math_done";
    private static final String STATE_DRAW_DONE = "draw_done";
    private static final String STATE_DRAW_COUNT = "draw_count";
    private static final String STATE_DRAW_SHAPE = "draw_shape";
    private static final String STATE_MATH_EXPR = "math_expr";
    private static final String STATE_MATH_ANSWER = "math_answer";

    private long alarmId;
    private AlarmModel alarm;
    private boolean testMode;
    private boolean qrDone;
    private boolean mathDone;
    private boolean reminder;
    private boolean memoryDone, lightDone, fallback, resumed;
    private MemoryBoard board;
    private Button memoryStart;
    private ScrollView memoryContent;
    private int memoryErrors;
    private boolean abandoned;
    private LightChallenge light;
    private MorningGame game;
    private int finishedGames, errors;
    private int solved;
    private int nextBit() {
        int done=finishedGames | (qrDone?1:0) | (mathDone?2:0) | (drawDone?4:0)
                | (memoryDone?8:0) | (lightDone?16:0);
        for(int bit:alarm.sequence()) if((done&bit)==0) return bit;
        return 0;
    }
    private int pendingGame() {
        return nextBit() & AlarmModel.EXTRA;
    }
    private boolean drawDone;
    private int drawCompletedCount;
    private int drawShapeIndex = -1;
    private String mathExpression;
    private int mathAnswer = Integer.MIN_VALUE;
    private TextView infoView;

    @Override protected void onCreate(Bundle b) {
        super.onCreate(b);
        enableLockScreenAlarmUi();
        Ui.enableImmersive(this);
        loadAlarmAndShow(b);
    }

    @Override protected void onNewIntent(Intent intent) {
        super.onNewIntent(intent);
        if(!testMode && alarm!=null && alarmId==intent.getLongExtra(AlarmScheduler.EXTRA_ALARM_ID,-1)
                && !intent.getBooleanExtra(AlarmService.EXTRA_TEST,false)
                && getIntent().getLongExtra(AlarmService.RING_TIME,-1)==intent.getLongExtra(AlarmService.RING_TIME,-2)) return;
        setIntent(intent);
        loadAlarmAndShow(null);
    }

    private void loadAlarmAndShow(Bundle b) {
        alarmId = getIntent().getLongExtra(AlarmScheduler.EXTRA_ALARM_ID, -1);
        testMode = getIntent().getBooleanExtra(AlarmService.EXTRA_TEST, false);
        String json = getIntent().getStringExtra(AlarmService.EXTRA_ALARM_JSON);
        alarm = null;
        if (testMode && json != null && !json.isEmpty()) alarm = AlarmModel.fromJsonString(json);
        if (alarm == null) alarm = AlarmStore.get(this, alarmId);
        if (alarm == null) { finish(); return; }

        reminder = !testMode && getIntent().getBooleanExtra(AlarmScheduler.EXTRA_SNOOZE,
                AlarmService.isReminder(this, alarmId));
        if (reminder) alarm.applyReminderMode();

        solved=b==null?0:b.getInt("solved");
        if(alarm.shuffle) {
            if(b!=null) alarm.order=b.getString("order",alarm.order);
            else {
                java.util.List<Integer> order=alarm.sequence();
                long seed=testMode?System.nanoTime():getSharedPreferences(AlarmService.ACTIVE_PREF,MODE_PRIVATE)
                        .getLong(AlarmService.RING_TIME,System.currentTimeMillis());
                java.util.Collections.shuffle(order,new java.util.Random(seed));
                alarm.setSequence(order);
            }
        }
        finishedGames = b == null ? 0 : b.getInt("games");
        errors = b == null ? 0 : b.getInt("errors");
        memoryErrors = b == null ? 0 : b.getInt("memory_errors");
        abandoned = b != null && b.getBoolean("abandoned");
        memoryDone = b != null && b.getBoolean("memory_done");
        lightDone = b != null && b.getBoolean("light_done");
        fallback = b != null && b.getBoolean("light_fallback");
        if (b != null) {
            qrDone = b.getBoolean(STATE_QR_DONE, false);
            mathDone = b.getBoolean(STATE_MATH_DONE, false);
            drawDone = b.getBoolean(STATE_DRAW_DONE, false);
            drawCompletedCount = b.getInt(STATE_DRAW_COUNT, 0);
            drawShapeIndex = b.getInt(STATE_DRAW_SHAPE, -1);
            mathExpression = b.getString(STATE_MATH_EXPR, null);
            mathAnswer = b.getInt(STATE_MATH_ANSWER, Integer.MIN_VALUE);
        } else {
            qrDone = false;
            mathDone = false;
            drawDone = false;
            drawCompletedCount = 0;
            drawShapeIndex = -1;
            mathExpression = null;
            mathAnswer = Integer.MIN_VALUE;
        }
        stage=b==null?0:b.getInt("stage");
        scanning=false;
        if(stage==0 && alarm.hasAnyChallenge() && nextBit()!=AlarmModel.MODE_MEMORY
                && nextBit()!=AlarmModel.MODE_QR && nextBit()!=AlarmModel.SMILE){
            LinearLayout root=baseLayout(getString(AlarmModel.titleFor(nextBit())));
            Button start=primaryButton(getString(R.string.begin_game));
            start.setOnClickListener(v->showCurrentStage());
            root.addView(start,-1,Ui.dp(this,64));
            addSecondaryActions(root);
            setContentView(wrapScroll(root));
        }else showCurrentStage();
    }

    private int stage;
    private boolean scanning;
    void beginFocus(){AlarmService.focus(alarmId,stage,testMode);}

    private void pauseChallenges() {
        if (board != null) board.pause();
        if (game != null) game.stop();
        if (light != null) light.stop();
    }

    @Override protected void onPause() {
        if(!scanning&&!isChangingConfigurations()&&!isFinishing())AlarmService.leave(alarmId);
        resumed = false;
        pauseChallenges();
        super.onPause();
    }

    @Override protected void onResume() {
        super.onResume();
        resumed = true;
        if (memoryStart != null) {
            memoryContent.setVisibility(android.view.View.INVISIBLE);
            memoryStart.setVisibility(android.view.View.VISIBLE);
        }
        if (game != null) game.start();
        if (light != null) light.start();
    }

    private void showCurrentStage() {
        pauseChallenges();
        int bitNow=nextBit();
        if(stage!=bitNow){
            if(stage!=0)Journal.event(this,"stage ended "+stage,alarmId);
            stage=bitNow;
            if(stage!=0 && stage!=AlarmModel.MODE_MEMORY && stage!=AlarmModel.MODE_QR && stage!=AlarmModel.SMILE)
                beginFocus();
        }
        game = null;
        board = null;
        memoryStart = null;
        memoryContent = null;
        light = null;
        if (!alarm.hasAnyChallenge()) {
            buildSwipeStage();
        } else if (nextBit()==AlarmModel.MODE_QR) {
            buildQrStage();
        } else if (nextBit()==AlarmModel.MODE_MATH) {
            buildMathStage();
        } else if (nextBit()==AlarmModel.MODE_DRAW) {
            buildDrawStage();
        } else if (nextBit()==AlarmModel.MODE_MEMORY) {
            buildMemory(false);
        } else if (nextBit()==AlarmModel.MODE_LIGHT) {
            if (fallback) buildMemory(true);
            else buildLight();
        } else if (pendingGame()!=0) {
            int bit = pendingGame();
            int index = Integer.numberOfTrailingZeros(bit / AlarmModel.ROTATION);
            LinearLayout root = baseLayout(getString(bit==AlarmModel.SMILE ? R.string.selfie_short : AlarmModel.HELP[index]));
            root.setPadding(Ui.dp(this,18),Ui.dp(this,22),Ui.dp(this,18),Ui.dp(this,20));
            game = new MorningGame(this, bit, alarm.levels[index], () -> errors++, skipped -> {
                if (game == null || pendingGame()!=bit || isFinishing()) return;
                abandoned |= skipped;
                finishedGames |= bit;
                showCurrentStage();
            });
            root.addView(game,new LinearLayout.LayoutParams(-1,-2));
            addSecondaryActions(root);
            setContentView(wrapScroll(root));
            if (resumed) game.start();
        } else {
            completeAlarm();
        }
    }

    private void buildMemory(boolean forLight) {
        LinearLayout root = baseLayout(getString(R.string.memory_help));
        root.setPadding(Ui.dp(this, 20), Ui.dp(this, 22), Ui.dp(this, 20), Ui.dp(this, 16));
        int level = forLight ? 0 : alarm.memoryLevel;
        Runnable advance = () -> {
            memoryErrors = 0;
            if (forLight) lightDone = true;
            else memoryDone = true;
            showCurrentStage();
        };
        board = new MemoryBoard(this, level, memoryErrors, () -> { memoryErrors++; errors++; }, advance, () -> {
            abandoned = true;
            advance.run();
        });
        root.addView(board, new LinearLayout.LayoutParams(-1, -2));
        addSecondaryActions(root);
        android.widget.FrameLayout screen = new android.widget.FrameLayout(this);
        memoryContent = wrapScroll(root);
        memoryContent.setVisibility(android.view.View.INVISIBLE);
        screen.addView(memoryContent);
        memoryStart = new Button(this);
        memoryStart.setAllCaps(false);
        memoryStart.setTextSize(24);
        memoryStart.setTextColor(Ui.text(this));
        memoryStart.setBackground(Ui.rounded(Ui.bg(this), 0, this));
        memoryStart.setText(getString(R.string.memory_start, WakeRules.length(level)));
        android.graphics.drawable.Drawable icon = getDrawable(R.drawable.ic_memory).mutate();
        icon.setBounds(0, 0, Ui.dp(this, 66), Ui.dp(this, 66));
        icon.setTint(Ui.accent(this));
        memoryStart.setCompoundDrawables(null, icon, null, null);
        memoryStart.setCompoundDrawablePadding(Ui.dp(this, 22));
        memoryStart.setGravity(Gravity.CENTER);
        memoryStart.setOnClickListener(v -> {
            if (v != memoryStart || !resumed) return;
            v.setVisibility(android.view.View.GONE);
            memoryContent.setVisibility(android.view.View.VISIBLE);
            beginFocus();
            board.play();
        });
        screen.addView(memoryStart, new android.widget.FrameLayout.LayoutParams(-1, -1));
        setContentView(screen);
    }

    private void buildLight() {
        LinearLayout root = baseLayout(getString(R.string.light_help));
        light = new LightChallenge(this, () -> {
            lightDone = true;
            showCurrentStage();
        }, () -> {
            abandoned = true;
            fallback = true;
            showCurrentStage();
        });
        root.addView(light, new LinearLayout.LayoutParams(-1, -2));
        addSecondaryActions(root);
        setContentView(wrapScroll(root));
        if (resumed) light.start();
    }

    private void enableLockScreenAlarmUi() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O_MR1) {
            setShowWhenLocked(true);
            setTurnScreenOn(true);
        } else {
            getWindow().addFlags(
                    WindowManager.LayoutParams.FLAG_SHOW_WHEN_LOCKED
                            | WindowManager.LayoutParams.FLAG_TURN_SCREEN_ON
            );
        }
        getWindow().addFlags(
                WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON
                        | WindowManager.LayoutParams.FLAG_ALLOW_LOCK_WHILE_SCREEN_ON
        );
    }

    @Override protected void onSaveInstanceState(Bundle out) {
        super.onSaveInstanceState(out);
        out.putInt("stage",stage);
        out.putString("order",alarm.order);
        out.putInt("solved",solved);
        out.putBoolean(STATE_QR_DONE, qrDone);
        out.putBoolean(STATE_MATH_DONE, mathDone);
        out.putInt("games",finishedGames);
        out.putInt("errors",errors);
        out.putInt("memory_errors", memoryErrors);
        out.putBoolean("abandoned", abandoned);
        out.putBoolean("memory_done", memoryDone);
        out.putBoolean("light_done", lightDone);
        out.putBoolean("light_fallback", fallback);
        out.putBoolean(STATE_DRAW_DONE, drawDone);
        out.putInt(STATE_DRAW_COUNT, drawCompletedCount);
        out.putInt(STATE_DRAW_SHAPE, drawShapeIndex);
        if (mathExpression != null) out.putString(STATE_MATH_EXPR, mathExpression);
        if (mathAnswer != Integer.MIN_VALUE) out.putInt(STATE_MATH_ANSWER, mathAnswer);
    }

    private ScrollView wrapScroll(LinearLayout root) {
        ScrollView scroll = new ScrollView(this);
        scroll.setFillViewport(true);
        scroll.setBackgroundColor(Ui.bg(this));
        scroll.addView(root, new ScrollView.LayoutParams(-1, -2));
        return scroll;
    }

    private LinearLayout baseLayout(String instruction) {
        LinearLayout root = new LinearLayout(this);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(Gravity.CENTER_HORIZONTAL);
        root.setPadding(Ui.dp(this, 28), Ui.dp(this, 48), Ui.dp(this, 28), Ui.dp(this, 30));
        root.setBackgroundColor(Ui.bg(this));

        TextView kicker = Ui.text(this, getString(testMode ? R.string.alarm_test_kicker : reminder ? R.string.snooze : R.string.alarm_kicker), 13, Ui.accent(this), true);
        if (alarm.hasAnyChallenge()) {
            int total = Integer.bitCount(alarm.wakeModeMask);
            int step = 1 + (qrDone ? 1 : 0) + (mathDone ? 1 : 0) + (drawDone ? 1 : 0) + (memoryDone ? 1 : 0) + (lightDone ? 1 : 0) + Integer.bitCount(finishedGames);
            int title = fallback && nextBit()==16 ? R.string.mode_memory : AlarmModel.titleFor(nextBit());
            kicker.append("  ·  " + getString(title) + (total > 1 ? "  " + step + "/" + total : ""));
        }
        if(BatteryGuard.prefs(this).getBoolean("volume",false)) kicker.append("  🔒");
        kicker.setGravity(Gravity.CENTER);
        kicker.setLetterSpacing(.08f);
        if(stage!=0)ChallengeStrip.add(this,root,alarm,stage);
        root.addView(kicker);

        long started = getSharedPreferences(AlarmService.ACTIVE_PREF, MODE_PRIVATE)
                .getLong(AlarmService.RING_TIME, System.currentTimeMillis());
        String displayTime = reminder ? ClockFormat.at(this,started) : alarm.timeText(this);
        TextView time = Ui.displayText(this, displayTime, ClockFormat.twelve(this)?36:pendingGame()!=0 ? 42 : 62, Ui.text(this));
        WakeStats.clock(time.getContext(),time);
        LinearLayout.LayoutParams tp = new LinearLayout.LayoutParams(-2, -2);
        tp.topMargin = Ui.dp(this, 10);
        root.addView(time, tp);

        String lbl = alarm.label == null || alarm.label.trim().isEmpty() ? getString(R.string.time_to_wake) : alarm.label.trim();
        TextView label = Ui.displayText(this, lbl, 22, Ui.text(this));
        label.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams lp = new LinearLayout.LayoutParams(-1, -2);
        lp.topMargin = Ui.dp(this, 6);
        root.addView(label, lp);

        infoView = Ui.text(this, instruction, 15, Ui.muted(this), false);
        infoView.setGravity(Gravity.CENTER);
        infoView.setLineSpacing(0, 1.15f);
        LinearLayout.LayoutParams ip = new LinearLayout.LayoutParams(-1, -2);
        ip.topMargin = Ui.dp(this, 16);
        root.addView(infoView, ip);
        if (!testMode && alarm.snoozeMinutes > 0 && (!reminder || alarm.hasAnyChallenge())) {
            String hint = reminder ? getString(R.string.reminder_stop_hint)
                    : alarm.checkSeconds>0 ? getString(R.string.check_hint,alarm.snoozeMinutes,alarm.checkSeconds)
                    : getString(R.string.reminder_auto_hint, alarm.snoozeMinutes);
            TextView note = Ui.text(this, hint, 13, Ui.text(this), true);
            note.setGravity(Gravity.CENTER);
            note.setPadding(0, Ui.dp(this, 8), 0, 0);
            root.addView(note, new LinearLayout.LayoutParams(-1, -2));
        }
        return root;
    }

    private void buildSwipeStage() {
        LinearLayout root = baseLayout(getString(reminder ? R.string.reminder_swipe_hint : R.string.swipe_stage_info));
        root.addView(new Space(this), new LinearLayout.LayoutParams(1, 0, 1f));

        SwipeToDismissView swipe = new SwipeToDismissView(this);
        swipe.setListener(this::completeAlarm);
        root.addView(swipe, new LinearLayout.LayoutParams(-1, Ui.dp(this, 64)));

        addSecondaryActions(root);
        setContentView(wrapScroll(root));
    }

    private void buildQrStage() {
        String instruction = getString(R.string.qr_stage_only);
        LinearLayout root = baseLayout(instruction);
        root.addView(new Space(this), new LinearLayout.LayoutParams(1, 0, 1f));

        Button scan = primaryButton(getString(R.string.scan_qr_code));
        scan.setOnClickListener(v -> startScanner());
        root.addView(scan, new LinearLayout.LayoutParams(-1, Ui.dp(this, 58)));
        addSecondaryActions(root);
        setContentView(wrapScroll(root));
    }

    private void buildMathStage() {
        if (mathExpression == null || mathAnswer == Integer.MIN_VALUE) {
            MathChallenge challenge = "custom".equals(alarm.mathDifficulty)?alarm.math.sample():MathChallenge.generate(alarm.mathDifficulty);
            if(challenge==null) challenge=MathChallenge.generate("easy");
            mathExpression = challenge.expression;
            mathAnswer = challenge.answer;
        }

        LinearLayout root = baseLayout(getString(R.string.math_stage_only));

        TextView difficulty = Ui.text(this, alarm.mathDifficultyLabel(this).toUpperCase(AppLocale.uiLocale(this)), 12, Ui.accent(this), true);
        int target="custom".equals(alarm.mathDifficulty)?alarm.math.count:1;
        if(target>1) difficulty.append("   "+(solved+1)+"/"+target);
        difficulty.setLetterSpacing(.12f);
        LinearLayout.LayoutParams dp = new LinearLayout.LayoutParams(-2, -2);
        dp.topMargin = Ui.dp(this, 24);
        root.addView(difficulty, dp);

        TextView expression = Ui.displayText(this, mathExpression, 32, Ui.text(this));
        expression.setGravity(Gravity.CENTER);
        expression.setPadding(Ui.dp(this, 16), Ui.dp(this, 18), Ui.dp(this, 16), Ui.dp(this, 18));
        expression.setBackground(Ui.rounded(Ui.surface(this), 18, this));
        LinearLayout.LayoutParams ep = new LinearLayout.LayoutParams(-1, -2);
        ep.topMargin = Ui.dp(this, 10);
        root.addView(expression, ep);

        EditText answer = new EditText(this);
        answer.setTextColor(Ui.text(this));
        answer.setHintTextColor(Ui.disabledText(this));
        answer.setHint(R.string.your_answer);
        answer.setTextSize(22);
        answer.setGravity(Gravity.CENTER);
        answer.setSingleLine(true);
        answer.setInputType(InputType.TYPE_CLASS_NUMBER | (alarm.math.signed?InputType.TYPE_NUMBER_FLAG_SIGNED:0));
        answer.setBackground(Ui.rounded(Ui.surface2(this), 16, this));
        LinearLayout.LayoutParams ap = new LinearLayout.LayoutParams(-1, Ui.dp(this, 58));
        ap.topMargin = Ui.dp(this, 14);
        root.addView(answer, ap);

        Button validate = primaryButton(getString(R.string.validate));
        validate.setOnClickListener(v -> {
            String raw = answer.getText().toString().trim();
            if (raw.isEmpty()) return;
            try {
                if (Integer.parseInt(raw) == mathAnswer) {
                    if(!validate.isAttachedToWindow()) return;
                    mathDone = ++solved>=target;
                    mathExpression=null;
                    mathAnswer=Integer.MIN_VALUE;
                    showCurrentStage();
                } else {
                    answer.setText("");
                    errors++;
                    Toast.makeText(this, R.string.wrong_answer, Toast.LENGTH_SHORT).show();
                }
            } catch (Exception e) {
                answer.setText("");
            }
        });
        LinearLayout.LayoutParams vp = new LinearLayout.LayoutParams(-1, Ui.dp(this, 56));
        vp.topMargin = Ui.dp(this, 12);
        root.addView(validate, vp);

        root.addView(new Space(this), new LinearLayout.LayoutParams(1, 0, 1f));
        addSecondaryActions(root);
        setContentView(wrapScroll(root));
        answer.requestFocus();
    }

    private void buildDrawStage() {
        final int target = AlarmModel.normalizeDrawCount(alarm.drawTargetCount);
        LinearLayout root = baseLayout(getString(R.string.draw_stage_info, drawCompletedCount, target));

        final TextView statusText = Ui.text(this, getString(R.string.draw_start), 14, Ui.text(this), true);
        statusText.setGravity(Gravity.CENTER);
        LinearLayout.LayoutParams stp = new LinearLayout.LayoutParams(-1, -2);
        stp.topMargin = Ui.dp(this, 10);
        root.addView(statusText, stp);

        final OneLineDrawView drawView = new OneLineDrawView(this);
        if (drawShapeIndex >= 0) drawView.setShapeIndex(drawShapeIndex);
        else drawShapeIndex = drawView.getShapeIndex();

        drawView.setListener(new OneLineDrawView.Listener() {
            @Override public void onProgress(int done, int total) {
                statusText.setTextColor(Ui.text(RingActivity.this));
                statusText.setText(getString(R.string.draw_progress, done, total));
            }

            @Override public void onShapeCompleted() {
                drawCompletedCount++;
                if (drawCompletedCount >= target) {
                    drawDone = true;
                    drawView.postDelayed(() -> {
                        if (drawView.isAttachedToWindow() && !isFinishing()) showCurrentStage();
                    }, 200);
                } else {
                    statusText.setTextColor(Ui.SUCCESS);
                    statusText.setText(getString(R.string.draw_shape_done, drawCompletedCount, target));
                    drawView.postDelayed(() -> {
                        if (!drawView.isAttachedToWindow() || isFinishing()) return;
                        statusText.setTextColor(Ui.text(RingActivity.this));
                        statusText.setText(R.string.draw_start);
                        drawView.loadRandomShape();
                        drawShapeIndex = drawView.getShapeIndex();
                        if (infoView != null) {
                            infoView.setText(getString(R.string.draw_stage_info, drawCompletedCount, target));
                        }
                    }, 260);
                }
            }

            @Override public void onFingerLiftedReset() {
                errors++;
                drawShapeIndex = drawView.getShapeIndex();
                statusText.setTextColor(Ui.DANGER);
                statusText.setText(R.string.draw_finger_lifted);
            }
        });

        LinearLayout.LayoutParams dvp = new LinearLayout.LayoutParams(-1, Ui.dp(this, 290));
        dvp.topMargin = Ui.dp(this, 8);
        root.addView(drawView, dvp);

        root.addView(new Space(this), new LinearLayout.LayoutParams(1, 0, 1f));
        addSecondaryActions(root);
        setContentView(wrapScroll(root));
    }

    private Button primaryButton(String text) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(Color.WHITE);
        b.setTextSize(17);
        b.setAllCaps(false);
        b.setBackground(Ui.gradient(16, this));
        return b;
    }

    private Button secondaryButton(String text, int color) {
        Button b = new Button(this);
        b.setText(text);
        b.setTextColor(color);
        b.setTextSize(15);
        b.setAllCaps(false);
        b.setBackground(Ui.outlined(Ui.surface(this), Ui.stroke(this), this));
        return b;
    }

    private void addSecondaryActions(LinearLayout root) {
        if (reminder && alarm.snoozeMinutes > 0) {
            Button snooze = secondaryButton(getString(R.string.snooze_button, alarm.snoozeMinutes), Ui.text(this));
            snooze.setOnClickListener(v -> snooze());
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, Ui.dp(this, 54));
            p.topMargin = Ui.dp(this, 12);
            root.addView(snooze, p);
        }

        if (testMode) {
            Button stop = secondaryButton(getString(R.string.stop_test), Ui.DANGER);
            stop.setOnClickListener(v -> stopTest());
            LinearLayout.LayoutParams p = new LinearLayout.LayoutParams(-1, Ui.dp(this, 54));
            p.topMargin = Ui.dp(this, 12);
            root.addView(stop, p);
        }
    }

    private void startScanner() {
        scanning=true;
        beginFocus();
        String token = QrUtils.tokenFor(this, alarm);
        Intent i = new Intent(this, QrScannerActivity.class)
                .putExtra(AlarmScheduler.EXTRA_ALARM_ID, alarmId)
                .putExtra(QrScannerActivity.EXTRA_QR_TOKEN, token);
        startActivityForResult(i, REQ_SCAN);
    }

    private void snooze() {
        if (isFinishing()) return;
        AlarmScheduler.scheduleSnooze(this, alarm);
        if(!reminder&&!abandoned&&!testMode)
            Checks.prefs(this).edit().putLong("credit"+alarm.id,AlarmScheduler.due(this,alarm.id)).apply();
        WakeStats.record(this, alarm, testMode, reminder, true, abandoned, errors, finishedGames);
        Toast.makeText(this, getString(R.string.snooze_scheduled, alarm.snoozeMinutes), Toast.LENGTH_SHORT).show();
        stopAlarmService();
        finish();
    }

    private void stopTest() {
        stopAlarmService();
        finish();
    }

    private void completeAlarm() {
        if (isFinishing()) return;
        Journal.event(this,"alarm completed",alarmId);
        if(testMode && alarm.snoozeMinutes>0 && alarm.checkSeconds>0){
            stopAlarmService();
            startActivity(new Intent(this,WakeCheckActivity.class)
                    .putExtra(AlarmService.EXTRA_TEST,true)
                    .putExtra(AlarmService.EXTRA_ALARM_JSON,alarm.toJsonString())
                    .putExtra(AlarmScheduler.DUE,System.currentTimeMillis()+alarm.checkSeconds*1000L));
            finish();
            return;
        }
        if (!testMode && !reminder && alarm.snoozeMinutes > 0) {
            snooze();
            return;
        }
        WakeStats.record(this, alarm, testMode, reminder, false, abandoned, errors, finishedGames);
        if (reminder) AlarmScheduler.cancelSnooze(this, alarmId);
        if(!abandoned) Toast.makeText(this,Checks.greeting(alarm.hour),Toast.LENGTH_SHORT).show();
        stopAlarmService();
        finish();
    }

    private void stopAlarmService() {
        // MainActivity may resume before the service processes ACTION_STOP.
        if (!testMode && AlarmService.getActiveAlarmId(this) == alarmId) {
            getSharedPreferences(AlarmService.ACTIVE_PREF, MODE_PRIVATE).edit()
                    .remove("id").remove("reminder").apply();
        }
        Intent stop = new Intent(this, AlarmService.class).setAction(AlarmService.ACTION_STOP)
                .putExtra(AlarmScheduler.EXTRA_ALARM_ID,alarmId).putExtra(AlarmService.EXTRA_TEST,testMode);
        startService(stop);
    }

    @Override protected void onActivityResult(int req, int result, Intent data) {
        super.onActivityResult(req, result, data);
        if(req==REQ_SCAN)scanning=false;
        if (req == REQ_SCAN && result == RESULT_OK) {
            qrDone = true;
            showCurrentStage();
        }
    }

    @Override public void onBackPressed() {
        // Intentionnel : retour ne contourne ni un vrai réveil ni le test. Le test possède son propre bouton d’arrêt.
    }

    @Override public void onWindowFocusChanged(boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) Ui.enableImmersive(this);
    }
}
