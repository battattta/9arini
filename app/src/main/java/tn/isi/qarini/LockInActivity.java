package tn.isi.qarini;

import android.Manifest;
import android.animation.ObjectAnimator;
import android.animation.ValueAnimator;
import android.app.Activity;
import android.app.AlertDialog;
import android.app.Notification;
import android.app.NotificationChannel;
import android.app.NotificationManager;
import android.app.PendingIntent;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.graphics.Color;
import android.media.AudioAttributes;
import android.media.MediaPlayer;
import android.os.Build;
import android.os.Bundle;
import android.os.CountDownTimer;
import android.os.Handler;
import android.os.Looper;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.view.animation.LinearInterpolator;
import android.widget.AdapterView;
import android.widget.ArrayAdapter;
import android.widget.Button;
import android.widget.EditText;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.Spinner;
import android.widget.TextView;
import android.widget.Toast;

import java.io.IOException;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Random;

public class LockInActivity extends Activity {

    private static final String CHANNEL_ID = "lock_in_reminder";
    private static final int NOTIF_ID = 1001;
    private static final int REQUEST_POST_NOTIFICATIONS = 2001;

    private static final int EQ_COLUMNS = 14;
    private static final int EQ_SEGMENTS = 10;

    private static final int[] VIBE_DRAWABLES = new int[]{
            R.drawable.bg_lockin,
            R.drawable.clear_sky,
            R.drawable.rainy_glass,
            R.drawable.forest_breeze,
            R.drawable.sunset_aero
    };

    private static final String[] SURAH_NAMES = new String[]{
            "Surah Al-Fatihah (001)",
            "Surah Al-Kahf (018)",
            "Surah Ya-Sin (036)",
            "Surah Ar-Rahman (055)",
            "Surah Al-Mulk (067)"
    };

    private static final String[] SURAH_SHORT_NAMES = new String[]{
            "Al-Fatihah",
            "Al-Kahf",
            "Ya-Sin",
            "Ar-Rahman",
            "Al-Mulk"
    };

    private static final String[] SURAH_CODES = new String[]{
            "001", "018", "036", "055", "067"
    };

    private static final String QURAN_CDN_BASE = "https://server8.mp3quran.net/afs/";

    private ImageView bgImage;
    private TextView tabSetup, tabFocus, tabVibe;
    private ScrollView setupContainer, vibeContainer;
    private LinearLayout focusContainer, nowPlayingCard, eqContainer, surahSelectorContainer;
    private Spinner surahSpinner;
    private TextView statusBadge, timerDisplay, miniTimerDisplay, audioModeLabel;
    private EditText customMinutesInput;
    private Button btnEndSession;
    private ImageView albumDisc;
    private ProgressBar sessionProgress;

    private Button btn15, btn25, btn45, btn60;
    private Button vibeDefault, vibeSky, vibeRain, vibeForest, vibeSunset;
    private Button audioMusic, audioQuran, audioSilent;
    private ImageButton btnTransportPlay, btnTransportMute;

    private int selectedMinutes = 25;
    private int currentVibeIndex = 0;
    private int selectedSurahIndex = 0;
    private String selectedAudio = "music";
    private boolean isLockedIn = false;
    private boolean isAudioPlaying = false;
    private boolean isAudioPreparing = false;
    private boolean isMuted = false;
    private boolean isCompactView = false;
    private long totalSessionMillis = 25L * 60L * 1000L;
    private long remainingMillis = 25L * 60L * 1000L;

    private CountDownTimer countDownTimer;
    private MediaPlayer mediaPlayer;

    private final Handler reminderHandler = new Handler(Looper.getMainLooper());
    private Runnable reminderRunnable;

    private final Handler eqHandler = new Handler(Looper.getMainLooper());
    private Runnable eqRunnable;
    private final List<View[]> eqColumns = new ArrayList<>();
    private final Random eqRandom = new Random();
    private final int[] eqHeights = new int[EQ_COLUMNS];

    private ObjectAnimator discAnimator;
    private final List<ObjectAnimator> bubbleAnimators = new ArrayList<>();

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_lock_in);

        createNotificationChannel();
        requestNotificationPermissionIfNeeded();

        bindViews();
        setupWindowButtons();
        setupTabs();
        setupTimeButtons();
        setupVibeButtons();
        setupAudioButtons();
        setupTransportControls();
        buildEqualizerBars();
        setupFloatingBubbles();
        setupDiscAnimator();
        updateTimerDisplays(selectedMinutes * 60L * 1000L);
        updateAudioLabel();
        selectTab(0);
    }

    private void bindViews() {
        bgImage = findViewById(R.id.lock_in_bg);
        tabSetup = findViewById(R.id.tab_setup);
        tabFocus = findViewById(R.id.tab_focus);
        tabVibe = findViewById(R.id.tab_vibe);

        setupContainer = findViewById(R.id.setup_container);
        focusContainer = findViewById(R.id.focus_container);
        vibeContainer = findViewById(R.id.vibe_container);
        nowPlayingCard = findViewById(R.id.now_playing_card);
        eqContainer = findViewById(R.id.eq_container);

        statusBadge = findViewById(R.id.status_badge);
        timerDisplay = findViewById(R.id.timer_display);
        miniTimerDisplay = findViewById(R.id.mini_timer_display);
        audioModeLabel = findViewById(R.id.audio_mode_label);
        customMinutesInput = findViewById(R.id.input_custom_minutes);
        btnEndSession = findViewById(R.id.btn_end_session);
        albumDisc = findViewById(R.id.album_disc);
        sessionProgress = findViewById(R.id.session_progress);

        btn15 = findViewById(R.id.btn_15m);
        btn25 = findViewById(R.id.btn_25m);
        btn45 = findViewById(R.id.btn_45m);
        btn60 = findViewById(R.id.btn_60m);

        vibeDefault = findViewById(R.id.vibe_default);
        vibeSky = findViewById(R.id.vibe_sky);
        vibeRain = findViewById(R.id.vibe_rain);
        vibeForest = findViewById(R.id.vibe_forest);
        vibeSunset = findViewById(R.id.vibe_sunset);

        audioMusic = findViewById(R.id.audio_music);
        audioQuran = findViewById(R.id.audio_quran);
        audioSilent = findViewById(R.id.audio_silent);
        surahSelectorContainer = findViewById(R.id.surah_selector_container);
        surahSpinner = findViewById(R.id.surah_spinner);

        btnTransportPlay = findViewById(R.id.btn_transport_play);
        btnTransportMute = findViewById(R.id.btn_transport_mute);

        setupSurahSpinner();
        findViewById(R.id.btn_start_lock_in).setOnClickListener(v -> startLockInSession());
        btnEndSession.setOnClickListener(v -> confirmEndIfLockedIn());
    }

    private void setupSurahSpinner() {
        ArrayAdapter<String> adapter = new ArrayAdapter<String>(
                this, android.R.layout.simple_spinner_item, SURAH_NAMES) {
            @Override
            public View getView(int position, View convertView, ViewGroup parent) {
                View view = super.getView(position, convertView, parent);
                if (view instanceof TextView) {
                    TextView tv = (TextView) view;
                    tv.setTextColor(Color.WHITE);
                    tv.setTextSize(14f);
                }
                return view;
            }

            @Override
            public View getDropDownView(int position, View convertView, ViewGroup parent) {
                View view = super.getDropDownView(position, convertView, parent);
                if (view instanceof TextView) {
                    TextView tv = (TextView) view;
                    tv.setTextColor(Color.WHITE);
                    tv.setPadding(dp(14), dp(12), dp(14), dp(12));
                }
                return view;
            }
        };
        adapter.setDropDownViewResource(android.R.layout.simple_spinner_dropdown_item);
        surahSpinner.setAdapter(adapter);
        surahSpinner.setSelection(selectedSurahIndex);
        surahSpinner.setOnItemSelectedListener(new AdapterView.OnItemSelectedListener() {
            @Override
            public void onItemSelected(AdapterView<?> parent, View view, int position, long id) {
                boolean changed = position != selectedSurahIndex;
                selectedSurahIndex = position;
                updateAudioLabel();
                if (changed && "quran".equals(selectedAudio) && (isAudioPlaying || isAudioPreparing)) {
                    stopAudio();
                    startAudioPlayback();
                }
            }

            @Override
            public void onNothingSelected(AdapterView<?> parent) {
            }
        });
    }

    private void setupWindowButtons() {
        findViewById(R.id.btn_win_min).setOnClickListener(v -> {
            selectTab(1);
            Toast.makeText(this, "Focus player view", Toast.LENGTH_SHORT).show();
        });

        findViewById(R.id.btn_win_max).setOnClickListener(v -> {
            isCompactView = !isCompactView;
            nowPlayingCard.setAlpha(isCompactView ? 0.78f : 1.0f);
            selectTab(1);
        });

        findViewById(R.id.btn_win_close).setOnClickListener(v -> confirmEndIfLockedIn());
    }

    private void confirmEndIfLockedIn() {
        if (!isLockedIn) {
            finish();
            return;
        }
        new AlertDialog.Builder(this)
                .setTitle("End Lock In Early?")
                .setMessage("Your study session is still running. Are you sure you want to stop?")
                .setNegativeButton("Stay Focused", null)
                .setPositiveButton("End Session", (dialog, which) -> endLockInSession())
                .show();
    }

    private void setupTabs() {
        tabSetup.setOnClickListener(v -> selectTab(0));
        tabFocus.setOnClickListener(v -> selectTab(1));
        tabVibe.setOnClickListener(v -> selectTab(2));
    }

    private void selectTab(int index) {
        setupContainer.setVisibility(index == 0 ? View.VISIBLE : View.GONE);
        focusContainer.setVisibility(index == 1 ? View.VISIBLE : View.GONE);
        vibeContainer.setVisibility(index == 2 ? View.VISIBLE : View.GONE);

        styleTab(tabSetup, index == 0);
        styleTab(tabFocus, index == 1);
        styleTab(tabVibe, index == 2);
    }

    private void styleTab(TextView tab, boolean active) {
        tab.setBackgroundResource(active ? R.drawable.wmp_tab_active : R.drawable.wmp_tab_inactive);
        tab.setTextColor(active ? 0xFFFFFFFF : 0xFFD0ECF7);
    }

    private void setupTimeButtons() {
        View.OnClickListener listener = v -> {
            resetPillGroup(btn15, btn25, btn45, btn60);
            v.setBackgroundResource(R.drawable.aero_glass_pill_selected);
            customMinutesInput.setText("");
            if (v.getId() == R.id.btn_15m) selectedMinutes = 15;
            else if (v.getId() == R.id.btn_25m) selectedMinutes = 25;
            else if (v.getId() == R.id.btn_45m) selectedMinutes = 45;
            else if (v.getId() == R.id.btn_60m) selectedMinutes = 60;
            if (!isLockedIn) {
                totalSessionMillis = selectedMinutes * 60L * 1000L;
                updateTimerDisplays(totalSessionMillis);
                sessionProgress.setProgress(0);
            }
        };
        btn15.setOnClickListener(listener);
        btn25.setOnClickListener(listener);
        btn45.setOnClickListener(listener);
        btn60.setOnClickListener(listener);
    }

    private void setupVibeButtons() {
        View.OnClickListener listener = v -> {
            if (v.getId() == R.id.vibe_default) applyVibe(0);
            else if (v.getId() == R.id.vibe_sky) applyVibe(1);
            else if (v.getId() == R.id.vibe_rain) applyVibe(2);
            else if (v.getId() == R.id.vibe_forest) applyVibe(3);
            else if (v.getId() == R.id.vibe_sunset) applyVibe(4);
        };
        vibeDefault.setOnClickListener(listener);
        vibeSky.setOnClickListener(listener);
        vibeRain.setOnClickListener(listener);
        vibeForest.setOnClickListener(listener);
        vibeSunset.setOnClickListener(listener);
    }

    private void applyVibe(int index) {
        currentVibeIndex = index % VIBE_DRAWABLES.length;
        bgImage.setImageResource(VIBE_DRAWABLES[currentVibeIndex]);
        resetPillGroup(vibeDefault, vibeSky, vibeRain, vibeForest, vibeSunset);
        Button[] vibeButtons = new Button[]{vibeDefault, vibeSky, vibeRain, vibeForest, vibeSunset};
        vibeButtons[currentVibeIndex].setBackgroundResource(R.drawable.aero_glass_pill_selected);
    }

    private void setupAudioButtons() {
        View.OnClickListener listener = v -> {
            resetPillGroup(audioMusic, audioQuran, audioSilent);
            v.setBackgroundResource(R.drawable.aero_glass_pill_selected);
            String previousAudio = selectedAudio;
            if (v.getId() == R.id.audio_music) selectedAudio = "music";
            else if (v.getId() == R.id.audio_quran) selectedAudio = "quran";
            else selectedAudio = "silent";

            surahSelectorContainer.setVisibility("quran".equals(selectedAudio) ? View.VISIBLE : View.GONE);

            if ((isAudioPlaying || isAudioPreparing) && !selectedAudio.equals(previousAudio)) {
                stopAudio();
                if (!"silent".equals(selectedAudio)) {
                    startAudioPlayback();
                }
            }
            updateAudioLabel();
        };
        audioMusic.setOnClickListener(listener);
        audioQuran.setOnClickListener(listener);
        audioSilent.setOnClickListener(listener);
    }

    private void updateAudioLabel() {
        if ("quran".equals(selectedAudio)) {
            String name = SURAH_SHORT_NAMES[selectedSurahIndex];
            audioModeLabel.setText(isAudioPreparing ? "Quran · " + name + " (Loading...)" : "Quran · " + name);
        } else if ("silent".equals(selectedAudio)) {
            audioModeLabel.setText("Silent");
        } else {
            audioModeLabel.setText("Music · Lease");
        }
    }

    private void setupTransportControls() {
        btnTransportPlay.setOnClickListener(v -> {
            if (!isLockedIn) {
                startLockInSession();
            } else if ("silent".equals(selectedAudio)) {
                Toast.makeText(this, "Silent focus session running", Toast.LENGTH_SHORT).show();
            } else {
                toggleAudio();
            }
        });

        findViewById(R.id.btn_transport_stop).setOnClickListener(v -> {
            if (isLockedIn) {
                confirmEndIfLockedIn();
            } else {
                stopAudio();
            }
        });

        findViewById(R.id.btn_transport_prev).setOnClickListener(v -> {
            if (isLockedIn) {
                restartCountdown();
                Toast.makeText(this, "Timer reset to " + selectedMinutes + "m", Toast.LENGTH_SHORT).show();
            } else {
                totalSessionMillis = selectedMinutes * 60L * 1000L;
                updateTimerDisplays(totalSessionMillis);
                sessionProgress.setProgress(0);
            }
        });

        findViewById(R.id.btn_transport_next).setOnClickListener(v -> applyVibe(currentVibeIndex + 1));

        btnTransportMute.setOnClickListener(v -> {
            isMuted = !isMuted;
            btnTransportMute.setImageResource(isMuted
                    ? R.drawable.ic_wmp_volume_off
                    : R.drawable.ic_wmp_volume_on);
            if (mediaPlayer != null) {
                float vol = isMuted ? 0f : 1f;
                mediaPlayer.setVolume(vol, vol);
            }
        });
    }

    private void resetPillGroup(Button... buttons) {
        for (Button b : buttons) {
            b.setBackgroundResource(R.drawable.aero_glass_pill);
        }
    }

    private void startLockInSession() {
        String custom = customMinutesInput.getText().toString().trim();
        if (!custom.isEmpty()) {
            try {
                int parsed = Integer.parseInt(custom);
                if (parsed > 0) selectedMinutes = parsed;
            } catch (NumberFormatException ignored) {
            }
        }

        isLockedIn = true;
        btnEndSession.setVisibility(View.VISIBLE);
        statusBadge.setText("LOCKED IN");
        selectTab(1);

        // Pin screen to discourage leaving the app
        try {
            startLockTask();
        } catch (Exception ignored) {
        }

        restartCountdown();

        if (!"silent".equals(selectedAudio) && !isAudioPlaying && !isAudioPreparing) {
            startAudioPlayback();
        }
    }

    private void restartCountdown() {
        if (countDownTimer != null) countDownTimer.cancel();
        totalSessionMillis = selectedMinutes * 60L * 1000L;
        remainingMillis = totalSessionMillis;
        updateTimerDisplays(remainingMillis);
        sessionProgress.setProgress(0);

        countDownTimer = new CountDownTimer(remainingMillis, 1000) {
            @Override
            public void onTick(long millisUntilFinished) {
                remainingMillis = millisUntilFinished;
                updateTimerDisplays(millisUntilFinished);
                if (totalSessionMillis > 0) {
                    int progress = (int) (((totalSessionMillis - millisUntilFinished) * 1000L)
                            / totalSessionMillis);
                    sessionProgress.setProgress(Math.max(0, Math.min(1000, progress)));
                }
            }

            @Override
            public void onFinish() {
                sessionProgress.setProgress(1000);
                updateTimerDisplays(0);
                Toast.makeText(LockInActivity.this,
                        "Session complete! Great work.", Toast.LENGTH_LONG).show();
                endLockInSession();
            }
        }.start();
    }

    private void updateTimerDisplays(long millis) {
        long totalSeconds = Math.max(0, millis / 1000);
        long mins = totalSeconds / 60;
        long secs = totalSeconds % 60;
        String formatted = String.format(Locale.getDefault(), "%02d:%02d", mins, secs);
        timerDisplay.setText(formatted);
        miniTimerDisplay.setText(formatted);
    }

    private void endLockInSession() {
        isLockedIn = false;
        stopReminders();
        stopAudio();
        if (countDownTimer != null) {
            countDownTimer.cancel();
            countDownTimer = null;
        }
        try {
            stopLockTask();
        } catch (Exception ignored) {
        }
        statusBadge.setText("READY");
        btnEndSession.setVisibility(View.GONE);
        sessionProgress.setProgress(0);
        updateTimerDisplays(selectedMinutes * 60L * 1000L);
        selectTab(0);
    }

    private void toggleAudio() {
        if (isAudioPlaying || isAudioPreparing) {
            stopAudio();
        } else {
            startAudioPlayback();
        }
    }

    private void startAudioPlayback() {
        stopAudio();

        if ("music".equals(selectedAudio)) {
            mediaPlayer = MediaPlayer.create(this, R.raw.lease);
            if (mediaPlayer != null) {
                mediaPlayer.setLooping(true);
                float vol = isMuted ? 0f : 1f;
                mediaPlayer.setVolume(vol, vol);
                mediaPlayer.start();
                onAudioStarted();
            } else {
                Toast.makeText(this, "Unable to play lease.mp3", Toast.LENGTH_SHORT).show();
            }
        } else if ("quran".equals(selectedAudio)) {
            String quranUrl = QURAN_CDN_BASE + SURAH_CODES[selectedSurahIndex] + ".mp3";
            MediaPlayer streamPlayer = new MediaPlayer();
            mediaPlayer = streamPlayer;
            isAudioPreparing = true;
            statusBadge.setText("LOADING...");
            btnTransportPlay.setAlpha(0.75f);
            updateAudioLabel();

            streamPlayer.setAudioAttributes(new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build());
            streamPlayer.setLooping(true);
            streamPlayer.setOnPreparedListener(mp -> {
                if (mp != mediaPlayer) {
                    mp.release();
                    return;
                }
                isAudioPreparing = false;
                float vol = isMuted ? 0f : 1f;
                mp.setVolume(vol, vol);
                mp.start();
                onAudioStarted();
            });
            streamPlayer.setOnErrorListener((mp, what, extra) -> {
                if (mp != mediaPlayer) {
                    mp.release();
                    return true;
                }
                stopAudio();
                Toast.makeText(this,
                        "Stream failed. Check your internet connection.", Toast.LENGTH_LONG).show();
                return true;
            });

            try {
                streamPlayer.setDataSource(quranUrl);
                streamPlayer.prepareAsync();
            } catch (IOException | IllegalStateException e) {
                stopAudio();
                Toast.makeText(this,
                        "Stream failed. Check your internet connection.", Toast.LENGTH_LONG).show();
            }
        }
    }

    private void onAudioStarted() {
        isAudioPlaying = true;
        isAudioPreparing = false;
        btnTransportPlay.setAlpha(1f);
        btnTransportPlay.setImageResource(R.drawable.ic_wmp_pause);
        statusBadge.setText(isLockedIn ? "LOCKED IN" : "PLAYING");
        updateAudioLabel();
        if (discAnimator != null) {
            if (discAnimator.isPaused()) discAnimator.resume();
            else if (!discAnimator.isStarted()) discAnimator.start();
        }
        startEqualizerAnimation();
    }

    private void stopAudio() {
        boolean wasActive = isAudioPlaying || isAudioPreparing;
        if (mediaPlayer != null) {
            try {
                if (isAudioPlaying) {
                    mediaPlayer.stop();
                }
            } catch (IllegalStateException ignored) {
            }
            mediaPlayer.release();
            mediaPlayer = null;
        }
        isAudioPlaying = false;
        isAudioPreparing = false;
        btnTransportPlay.setAlpha(1f);
        btnTransportPlay.setImageResource(R.drawable.ic_wmp_play);
        if (wasActive) {
            statusBadge.setText(isLockedIn ? "LOCKED IN" : "READY");
        }
        updateAudioLabel();
        if (discAnimator != null && discAnimator.isRunning()) {
            discAnimator.pause();
        }
        stopEqualizerAnimation();
    }

    private void buildEqualizerBars() {
        eqContainer.removeAllViews();
        eqColumns.clear();
        int colGap = dp(4);
        int segGap = dp(3);
        int segHeight = dp(11);

        for (int c = 0; c < EQ_COLUMNS; c++) {
            LinearLayout col = new LinearLayout(this);
            col.setOrientation(LinearLayout.VERTICAL);
            col.setGravity(Gravity.BOTTOM);
            LinearLayout.LayoutParams colParams = new LinearLayout.LayoutParams(
                    0, LinearLayout.LayoutParams.MATCH_PARENT, 1f);
            colParams.setMargins(colGap / 2, 0, colGap / 2, 0);
            col.setLayoutParams(colParams);

            View[] segments = new View[EQ_SEGMENTS];
            // Index 0 = bottom segment, EQ_SEGMENTS-1 = top segment
            for (int rowFromTop = 0; rowFromTop < EQ_SEGMENTS; rowFromTop++) {
                int segIndex = EQ_SEGMENTS - 1 - rowFromTop;
                View seg = new View(this);
                seg.setBackgroundResource(R.drawable.wmp_eq_segment);
                LinearLayout.LayoutParams segParams = new LinearLayout.LayoutParams(
                        LinearLayout.LayoutParams.MATCH_PARENT, segHeight);
                segParams.setMargins(0, segGap, 0, 0);
                seg.setLayoutParams(segParams);
                // Fade opacity gently toward top for retro WMP11 look
                float maxAlpha = 0.95f - (segIndex * 0.065f);
                seg.setTag(maxAlpha);
                seg.setAlpha(segIndex == 0 ? 0.45f : 0.08f);
                segments[segIndex] = seg;
                col.addView(seg);
            }
            eqColumns.add(segments);
            eqContainer.addView(col);
            eqHeights[c] = 1;
        }
    }

    private void startEqualizerAnimation() {
        stopEqualizerAnimation();
        eqRunnable = new Runnable() {
            @Override
            public void run() {
                if (!isAudioPlaying) return;
                for (int c = 0; c < eqColumns.size(); c++) {
                    int target = 2 + eqRandom.nextInt(EQ_SEGMENTS - 1);
                    int current = eqHeights[c];
                    if (target > current) current = Math.min(EQ_SEGMENTS, current + 2);
                    else if (target < current) current = Math.max(1, current - 1);
                    eqHeights[c] = current;

                    View[] segs = eqColumns.get(c);
                    for (int i = 0; i < EQ_SEGMENTS; i++) {
                        float baseAlpha = (Float) segs[i].getTag();
                        segs[i].setAlpha(i < current ? baseAlpha : 0.06f);
                    }
                }
                eqHandler.postDelayed(this, 130);
            }
        };
        eqHandler.post(eqRunnable);
    }

    private void stopEqualizerAnimation() {
        if (eqRunnable != null) {
            eqHandler.removeCallbacks(eqRunnable);
            eqRunnable = null;
        }
        for (View[] segs : eqColumns) {
            for (int i = 0; i < EQ_SEGMENTS; i++) {
                segs[i].setAlpha(i == 0 ? 0.45f : 0.06f);
            }
        }
    }

    private void setupDiscAnimator() {
        discAnimator = ObjectAnimator.ofFloat(albumDisc, "rotation", 0f, 360f);
        discAnimator.setDuration(9000);
        discAnimator.setInterpolator(new LinearInterpolator());
        discAnimator.setRepeatCount(ValueAnimator.INFINITE);
    }

    private void setupFloatingBubbles() {
        int[] bubbleIds = new int[]{
                R.id.bubble_1, R.id.bubble_2, R.id.bubble_3, R.id.bubble_4, R.id.bubble_5
        };
        float[] distances = new float[]{-18f, 14f, -22f, 16f, -14f};
        long[] durations = new long[]{4200L, 5100L, 6000L, 4700L, 5500L};

        for (int i = 0; i < bubbleIds.length; i++) {
            View bubble = findViewById(bubbleIds[i]);
            if (bubble == null) continue;
            ObjectAnimator anim = ObjectAnimator.ofFloat(
                    bubble, "translationY", 0f, dp(distances[i]));
            anim.setDuration(durations[i]);
            anim.setRepeatMode(ValueAnimator.REVERSE);
            anim.setRepeatCount(ValueAnimator.INFINITE);
            anim.start();
            bubbleAnimators.add(anim);
        }
    }

    private int dp(float value) {
        return Math.round(value * getResources().getDisplayMetrics().density);
    }

    @Override
    protected void onUserLeaveHint() {
        super.onUserLeaveHint();
        if (isLockedIn) startReminders();
    }

    @Override
    protected void onResume() {
        super.onResume();
        stopReminders();
        for (ObjectAnimator anim : bubbleAnimators) {
            if (anim.isPaused()) anim.resume();
        }
        if (isAudioPlaying) {
            if (discAnimator != null && discAnimator.isPaused()) discAnimator.resume();
            startEqualizerAnimation();
        }
    }

    @Override
    protected void onPause() {
        super.onPause();
        for (ObjectAnimator anim : bubbleAnimators) {
            if (anim.isRunning()) anim.pause();
        }
        if (discAnimator != null && discAnimator.isRunning()) discAnimator.pause();
        if (eqRunnable != null) eqHandler.removeCallbacks(eqRunnable);
    }

    @Override
    public void onBackPressed() {
        if (isLockedIn) {
            long minsLeft = Math.max(1, remainingMillis / 60000);
            Toast.makeText(this,
                    "Stay locked in! ~" + minsLeft + " min remaining.", Toast.LENGTH_SHORT).show();
        } else {
            super.onBackPressed();
        }
    }

    private void startReminders() {
        stopReminders();
        reminderRunnable = new Runnable() {
            @Override
            public void run() {
                if (isLockedIn) {
                    sendFocusNotification();
                    reminderHandler.postDelayed(this, 8000);
                }
            }
        };
        reminderHandler.postDelayed(reminderRunnable, 2000);
    }

    private void stopReminders() {
        if (reminderRunnable != null) {
            reminderHandler.removeCallbacks(reminderRunnable);
        }
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (nm != null) nm.cancel(NOTIF_ID);
    }

    private void requestNotificationPermissionIfNeeded() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            requestPermissions(new String[]{Manifest.permission.POST_NOTIFICATIONS},
                    REQUEST_POST_NOTIFICATIONS);
        }
    }

    private void sendFocusNotification() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU
                && checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS)
                != PackageManager.PERMISSION_GRANTED) {
            return;
        }
        NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
        if (nm == null) return;

        Intent intent = new Intent(this, LockInActivity.class);
        intent.setFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP);
        PendingIntent pi = PendingIntent.getActivity(this, 0, intent, PendingIntent.FLAG_IMMUTABLE);

        Notification.Builder builder = Build.VERSION.SDK_INT >= Build.VERSION_CODES.O
                ? new Notification.Builder(this, CHANNEL_ID)
                : new Notification.Builder(this);

        Notification notification = builder
                .setSmallIcon(R.drawable.logo_9arini)
                .setContentTitle("Get back to studying!")
                .setContentText("Your Lock In timer is still running. Return to 9arini.")
                .setContentIntent(pi)
                .setAutoCancel(true)
                .build();

        nm.notify(NOTIF_ID, notification);
    }

    private void createNotificationChannel() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            NotificationChannel channel = new NotificationChannel(
                    CHANNEL_ID, "Lock In Reminders", NotificationManager.IMPORTANCE_HIGH);
            NotificationManager nm = (NotificationManager) getSystemService(NOTIFICATION_SERVICE);
            if (nm != null) nm.createNotificationChannel(channel);
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        stopReminders();
        stopAudio();
        if (discAnimator != null) discAnimator.cancel();
        for (ObjectAnimator anim : bubbleAnimators) anim.cancel();
        if (countDownTimer != null) countDownTimer.cancel();
    }
}
