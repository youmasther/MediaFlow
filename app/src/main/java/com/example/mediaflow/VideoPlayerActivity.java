package com.example.mediaflow;

import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;
import android.widget.VideoView;

import androidx.annotation.NonNull;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;

public class VideoPlayerActivity extends AppCompatActivity {

    private static final String KEY_INDEX = "video_index";
    private static final String KEY_POSITION = "video_position";
    private static final String KEY_WAS_PLAYING = "video_was_playing";
    private static final String KEY_REPEAT = "video_repeat";
    private static final String KEY_SCREEN_ON = "video_screen_on";

    private VideoView videoView;
    private MediaPlayer internalMediaPlayer;
    private ImageView ivVideoBackdrop;

    private ImageButton btnPlayPause;
    private TextView tvVideoFileName, tvVideoMainTitle, tvVideoSubtitle, tvCurrentTime, tvTotalTime, tvStatusBadge;
    private SeekBar seekBar;

    private ImageView ivRepeat, ivScreenOn;
    private TextView tvRepeatTitle, tvRepeatState, tvScreenOnTitle, tvScreenOnState;

    private ArrayList<String> uris;
    private ArrayList<String> titles;
    private ArrayList<String> subtitles;
    private int[] durations;
    private int currentIndex = 0;

    private String singleUriString;
    private String singleTitle;
    private String singleSubtitle;
    private int singleDurationMs = 0;

    private final Handler handler = new Handler(Looper.getMainLooper());
    private boolean isPrepared = false;
    private boolean isUserSeeking = false;
    private boolean isRepeatOn = false;
    private boolean isScreenOn = false;
    private boolean wasPlayingBeforePause = true;
    private int savedPositionMs = 0;

    private final Runnable progressRunnable = new Runnable() {
        @Override
        public void run() {
            if (isPrepared && !isUserSeeking) {
                try {
                    if (videoView.isPlaying()) {
                        int current = videoView.getCurrentPosition();
                        int duration = videoView.getDuration();
                        seekBar.setProgress(current);
                        updateTimeLabels(current, duration);
                    }
                } catch (IllegalStateException ignored) { }
            }
            handler.postDelayed(this, 500);
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_video_player);

        uris = getIntent().getStringArrayListExtra("uris");
        titles = getIntent().getStringArrayListExtra("titles");
        subtitles = getIntent().getStringArrayListExtra("subtitles");
        durations = getIntent().getIntArrayExtra("durations");
        currentIndex = getIntent().getIntExtra("index", 0);

        singleUriString = getIntent().getStringExtra("uri");
        singleTitle = getIntent().getStringExtra("title");
        singleSubtitle = getIntent().getStringExtra("subtitle");
        singleDurationMs = getIntent().getIntExtra("durationMs", 0);

        if (savedInstanceState != null) {
            currentIndex = savedInstanceState.getInt(KEY_INDEX, currentIndex);
            savedPositionMs = savedInstanceState.getInt(KEY_POSITION, 0);
            wasPlayingBeforePause = savedInstanceState.getBoolean(KEY_WAS_PLAYING, true);
            isRepeatOn = savedInstanceState.getBoolean(KEY_REPEAT, false);
            isScreenOn = savedInstanceState.getBoolean(KEY_SCREEN_ON, false);
        }

        bindViews();
        applySavedToggleStates();
        setupControls();

        if (hasPlaylist()) {
            loadVideoAtIndex(currentIndex, savedPositionMs);
        } else {
            loadSingleVideo(singleUriString, singleTitle, singleSubtitle, singleDurationMs, savedPositionMs);
        }
    }

    private boolean hasPlaylist() {
        return uris != null && !uris.isEmpty();
    }

    private void bindViews() {
        videoView = findViewById(R.id.videoViewPlayer);
        ivVideoBackdrop = findViewById(R.id.ivVideoBackdrop);

        tvVideoFileName = findViewById(R.id.tvVideoFileName);
        tvVideoMainTitle = findViewById(R.id.tvVideoMainTitle);
        tvVideoSubtitle = findViewById(R.id.tvVideoSubtitle);
        tvStatusBadge = findViewById(R.id.tvVideoStatusBadge);
        tvCurrentTime = findViewById(R.id.tvVideoCurrentTime);
        tvTotalTime = findViewById(R.id.tvVideoTotalTime);
        seekBar = findViewById(R.id.seekBarVideo);
        btnPlayPause = findViewById(R.id.btnVideoCenterPlayPause);

        ivRepeat = findViewById(R.id.ivVideoRepeat);
        tvRepeatTitle = findViewById(R.id.tvVideoRepeatTitle);
        tvRepeatState = findViewById(R.id.tvVideoRepeatState);

        ivScreenOn = findViewById(R.id.ivVideoScreenOn);
        tvScreenOnTitle = findViewById(R.id.tvVideoScreenOnTitle);
        tvScreenOnState = findViewById(R.id.tvVideoScreenOnState);
    }

    private void loadVideoAtIndex(int index, int startPositionMs) {
        if (!hasPlaylist() || index < 0 || index >= uris.size()) return;
        currentIndex = index;

        String title = (titles != null && index < titles.size()) ? titles.get(index) : "Vidéo";
        String subtitle = (subtitles != null && index < subtitles.size()) ? subtitles.get(index) : "";
        int durationMs = (durations != null && index < durations.length) ? durations[index] : 0;
        String uriStr = uris.get(index);

        loadSingleVideo(uriStr, title, subtitle, durationMs, startPositionMs);
    }

    private void loadSingleVideo(String uriStr, String title, String subtitle, int durationMs, int startPositionMs) {
        isPrepared = false;
        internalMediaPlayer = null;
        handler.removeCallbacks(progressRunnable);

        if (title != null) {
            if (tvVideoMainTitle != null) tvVideoMainTitle.setText(title);
            if (tvVideoFileName != null) tvVideoFileName.setText(title);
        }
        if (tvVideoSubtitle != null) {
            tvVideoSubtitle.setText(subtitle != null ? subtitle : "");
        }

        seekBar.setMax(Math.max(1, durationMs));
        seekBar.setProgress(Math.max(0, startPositionMs));
        updateTimeLabels(startPositionMs, durationMs);

        if (uriStr != null && !uriStr.isEmpty()) {
            if (ivVideoBackdrop != null) ivVideoBackdrop.setVisibility(View.GONE);
            initVideoPlayer(Uri.parse(uriStr), startPositionMs);
        } else {
            if (ivVideoBackdrop != null) ivVideoBackdrop.setVisibility(View.VISIBLE);
            updateStatusBadge("APERÇU");
            btnPlayPause.setImageResource(R.drawable.ic_play);
        }
    }

    private void initVideoPlayer(Uri videoUri, int startPositionMs) {
        videoView.setVideoURI(videoUri);

        videoView.setOnPreparedListener(mp -> {
            isPrepared = true;
            internalMediaPlayer = mp;
            mp.setLooping(isRepeatOn);

            int duration = Math.max(1, videoView.getDuration());
            seekBar.setMax(duration);

            int targetPos = (startPositionMs > 0 && startPositionMs < duration) ? startPositionMs : 0;
            if (targetPos > 0) {
                videoView.seekTo(targetPos);
            }
            seekBar.setProgress(targetPos);
            updateTimeLabels(targetPos, duration);
            savedPositionMs = 0;

            if (wasPlayingBeforePause) {
                videoView.start();
                btnPlayPause.setImageResource(R.drawable.ic_pause);
                updateStatusBadge("EN LECTURE");
            } else {
                btnPlayPause.setImageResource(R.drawable.ic_play);
                updateStatusBadge("EN PAUSE");
            }

            handler.removeCallbacks(progressRunnable);
            handler.post(progressRunnable);
        });

        videoView.setOnCompletionListener(mp -> {
            handler.removeCallbacks(progressRunnable);

            if (isRepeatOn) {
                videoView.seekTo(0);
                seekBar.setProgress(0);
                updateTimeLabels(0, videoView.getDuration());
                videoView.start();
                btnPlayPause.setImageResource(R.drawable.ic_pause);
                updateStatusBadge("EN LECTURE");
                handler.post(progressRunnable);
            } else if (hasPlaylist() && currentIndex + 1 < uris.size()) {
                wasPlayingBeforePause = true;
                loadVideoAtIndex(currentIndex + 1, 0);
            } else {
                int duration = isPrepared ? videoView.getDuration() : seekBar.getMax();
                seekBar.setProgress(duration);
                updateTimeLabels(duration, duration);
                btnPlayPause.setImageResource(R.drawable.ic_play);
                updateStatusBadge("TERMINÉ");
            }
        });

        videoView.setOnErrorListener((mp, what, extra) -> {
            isPrepared = false;
            updateStatusBadge("ERREUR");
            Toast.makeText(this, "Impossible de lire cette vidéo", Toast.LENGTH_SHORT).show();
            return true;
        });
    }

    private void setupControls() {
        View btnBack = findViewById(R.id.btnVideoBack);
        if (btnBack != null) {
            btnBack.setOnClickListener(v -> finish());
        }

        View btnMenu = findViewById(R.id.btnVideoPlayerMenu);
        if (btnMenu != null) {
            btnMenu.setOnClickListener(v ->
                    Toast.makeText(this, "Options de lecture vidéo", Toast.LENGTH_SHORT).show());
        }

        btnPlayPause.setOnClickListener(v -> {
            if (!isPrepared) return;
            if (videoView.isPlaying()) {
                videoView.pause();
                wasPlayingBeforePause = false;
                btnPlayPause.setImageResource(R.drawable.ic_play);
                updateStatusBadge("EN PAUSE");
            } else {
                videoView.start();
                wasPlayingBeforePause = true;
                btnPlayPause.setImageResource(R.drawable.ic_pause);
                updateStatusBadge("EN LECTURE");
                handler.removeCallbacks(progressRunnable);
                handler.post(progressRunnable);
            }
        });

        View btnStop = findViewById(R.id.btnVideoStop);
        if (btnStop != null) {
            btnStop.setOnClickListener(v -> {
                if (!isPrepared) return;
                videoView.pause();
                videoView.seekTo(0);
                savedPositionMs = 0;
                wasPlayingBeforePause = false;
                seekBar.setProgress(0);
                updateTimeLabels(0, videoView.getDuration());
                btnPlayPause.setImageResource(R.drawable.ic_play);
                updateStatusBadge("ARRÊTÉ");
            });
        }

        View btnRewind = findViewById(R.id.btnVideoRewind);
        if (btnRewind != null) {
            btnRewind.setOnClickListener(v -> seekBy(-10_000));
        }

        View btnForward = findViewById(R.id.btnVideoForward);
        if (btnForward != null) {
            btnForward.setOnClickListener(v -> seekBy(10_000));
        }

        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                if (fromUser && isPrepared) {
                    updateTimeLabels(progress, videoView.getDuration());
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar bar) {
                isUserSeeking = true;
            }

            @Override
            public void onStopTrackingTouch(SeekBar bar) {
                isUserSeeking = false;
                if (isPrepared) {
                    int target = bar.getProgress();
                    videoView.seekTo(target);
                    savedPositionMs = target;
                    updateTimeLabels(target, videoView.getDuration());
                }
            }
        });

        View cardRepeat = findViewById(R.id.cardVideoRepeat);
        if (cardRepeat != null) {
            cardRepeat.setOnClickListener(v -> {
                isRepeatOn = !isRepeatOn;
                if (internalMediaPlayer != null) {
                    try {
                        internalMediaPlayer.setLooping(isRepeatOn);
                    } catch (IllegalStateException ignored) { }
                }
                updateRepeatUi();
            });
        }

        View cardScreenOn = findViewById(R.id.cardVideoScreenOn);
        if (cardScreenOn != null) {
            cardScreenOn.setOnClickListener(v -> {
                isScreenOn = !isScreenOn;
                applyScreenOnFlag();
                updateScreenOnUi();
            });
        }
    }

    private void seekBy(int deltaMs) {
        if (!isPrepared) return;
        int duration = videoView.getDuration();
        int target = Math.max(0, Math.min(duration, videoView.getCurrentPosition() + deltaMs));
        videoView.seekTo(target);
        savedPositionMs = target;
        seekBar.setProgress(target);
        updateTimeLabels(target, duration);
    }

    private void updateTimeLabels(int currentMs, int durationMs) {
        int safeDuration = Math.max(0, durationMs);
        int safeCurrent = Math.max(0, Math.min(currentMs, safeDuration));

        if (tvCurrentTime != null) {
            tvCurrentTime.setText(MediaStoreHelper.formatDuration(safeCurrent));
        }
        if (tvTotalTime != null) {
            tvTotalTime.setText(MediaStoreHelper.formatDuration(safeDuration));
        }
    }

    private void updateStatusBadge(String badgeText) {
        if (tvStatusBadge != null) {
            tvStatusBadge.setText(badgeText);
        }
    }

    private void applySavedToggleStates() {
        applyScreenOnFlag();
        updateRepeatUi();
        updateScreenOnUi();
    }

    private void applyScreenOnFlag() {
        if (isScreenOn) {
            getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        } else {
            getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
        }
    }

    private void updateRepeatUi() {
        int activeColor = ContextCompat.getColor(this, isRepeatOn ? R.color.accent_blue_light : R.color.text_primary);
        int iconColor = ContextCompat.getColor(this, isRepeatOn ? R.color.accent_blue_light : R.color.text_secondary);
        if (ivRepeat != null) ivRepeat.setColorFilter(iconColor);
        if (tvRepeatTitle != null) tvRepeatTitle.setTextColor(activeColor);
        if (tvRepeatState != null) tvRepeatState.setText(isRepeatOn ? "Activé" : "Désactivé");
    }

    private void updateScreenOnUi() {
        int activeColor = ContextCompat.getColor(this, isScreenOn ? R.color.accent_blue_light : R.color.text_primary);
        int iconColor = ContextCompat.getColor(this, isScreenOn ? R.color.accent_blue_light : R.color.text_secondary);
        if (ivScreenOn != null) ivScreenOn.setColorFilter(iconColor);
        if (tvScreenOnTitle != null) tvScreenOnTitle.setTextColor(activeColor);
        if (tvScreenOnState != null) tvScreenOnState.setText(isScreenOn ? "Activé" : "Désactivé");
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(progressRunnable);
        if (isPrepared) {
            wasPlayingBeforePause = videoView.isPlaying();
            savedPositionMs = videoView.getCurrentPosition();
            if (videoView.isPlaying()) {
                videoView.pause();
            }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (isPrepared) {
            if (savedPositionMs > 0) {
                videoView.seekTo(savedPositionMs);
            }
            if (wasPlayingBeforePause) {
                videoView.start();
                btnPlayPause.setImageResource(R.drawable.ic_pause);
                updateStatusBadge("EN LECTURE");
                handler.removeCallbacks(progressRunnable);
                handler.post(progressRunnable);
            }
        }
    }

    @Override
    protected void onSaveInstanceState(@NonNull Bundle outState) {
        super.onSaveInstanceState(outState);
        int pos = isPrepared ? videoView.getCurrentPosition() : savedPositionMs;
        outState.putInt(KEY_INDEX, currentIndex);
        outState.putInt(KEY_POSITION, pos);
        outState.putBoolean(KEY_WAS_PLAYING, wasPlayingBeforePause);
        outState.putBoolean(KEY_REPEAT, isRepeatOn);
        outState.putBoolean(KEY_SCREEN_ON, isScreenOn);
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        handler.removeCallbacks(progressRunnable);
        internalMediaPlayer = null;
        if (videoView != null) {
            videoView.stopPlayback();
        }
    }
}