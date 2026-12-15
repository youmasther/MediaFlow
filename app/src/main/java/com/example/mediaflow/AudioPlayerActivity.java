package com.example.mediaflow;

import android.media.AudioAttributes;
import android.media.AudioFocusRequest;
import android.media.AudioManager;
import android.media.MediaPlayer;
import android.net.Uri;
import android.os.Build;
import android.os.Bundle;
import android.os.Handler;
import android.os.Looper;
import android.view.WindowManager;
import android.widget.ImageButton;
import android.widget.ImageView;
import android.widget.SeekBar;
import android.widget.TextView;
import android.widget.Toast;

import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import java.io.IOException;
import java.util.ArrayList;

public class AudioPlayerActivity extends AppCompatActivity {

    private MediaPlayer mediaPlayer;
    private AudioManager audioManager;
    private AudioFocusRequest audioFocusRequest;
    private final Handler handler = new Handler(Looper.getMainLooper());

    private boolean isRepeatOn = false;
    private boolean isScreenOn = false;
    private boolean isUserSeeking = false;
    private boolean wasPlayingBeforeFocusLoss = false;
    private boolean wasPlayingBeforePause = false;

    private ArrayList<String> uris;
    private ArrayList<String> titles;
    private ArrayList<String> subtitles;
    private int[] durations;
    private int currentIndex = 0;

    private TextView tvTitle, tvArtist, tvPlaybackState, tvCurrentTime, tvRemainingTime;
    private SeekBar seekBar;
    private ImageButton btnPlayPause;

    // Déclaré AVANT focusChangeListener pour éviter toute référence en avant
    private final Runnable progressRunnable = new Runnable() {
        @Override
        public void run() {
            if (mediaPlayer != null && !isUserSeeking) {
                try {
                    if (mediaPlayer.isPlaying()) {
                        int current = mediaPlayer.getCurrentPosition();
                        seekBar.setProgress(current);
                        updateTimeLabels(current, mediaPlayer.getDuration());
                    }
                } catch (IllegalStateException ignored) { }
            }
            handler.postDelayed(this, 500);
        }
    };

    private final AudioManager.OnAudioFocusChangeListener focusChangeListener = focusChange -> {
        if (mediaPlayer == null) return;
        switch (focusChange) {
            case AudioManager.AUDIOFOCUS_LOSS:
            case AudioManager.AUDIOFOCUS_LOSS_TRANSIENT:
                wasPlayingBeforeFocusLoss = mediaPlayer.isPlaying();
                if (mediaPlayer.isPlaying()) {
                    mediaPlayer.pause();
                    btnPlayPause.setImageResource(R.drawable.ic_play);
                    tvPlaybackState.setText("En pause");
                }
                break;
            case AudioManager.AUDIOFOCUS_LOSS_TRANSIENT_CAN_DUCK:
                mediaPlayer.setVolume(0.2f, 0.2f);
                break;
            case AudioManager.AUDIOFOCUS_GAIN:
                mediaPlayer.setVolume(1.0f, 1.0f);
                if (wasPlayingBeforeFocusLoss && !mediaPlayer.isPlaying()) {
                    mediaPlayer.start();
                    btnPlayPause.setImageResource(R.drawable.ic_pause);
                    tvPlaybackState.setText("En cours de lecture");
                    handler.removeCallbacks(progressRunnable);
                    handler.post(progressRunnable);
                }
                wasPlayingBeforeFocusLoss = false;
                break;
        }
    };

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        setContentView(R.layout.activity_audio_player);

        tvTitle = findViewById(R.id.tvPlayerAudioTitle);
        tvArtist = findViewById(R.id.tvPlayerAudioArtist);
        tvPlaybackState = findViewById(R.id.tvAudioPlaybackState);
        tvCurrentTime = findViewById(R.id.tvAudioCurrentTime);
        tvRemainingTime = findViewById(R.id.tvAudioRemainingTime);
        seekBar = findViewById(R.id.seekBarAudio);
        btnPlayPause = findViewById(R.id.btnAudioPlayPause);

        uris = getIntent().getStringArrayListExtra("uris");
        titles = getIntent().getStringArrayListExtra("titles");
        subtitles = getIntent().getStringArrayListExtra("subtitles");
        durations = getIntent().getIntArrayExtra("durations");
        currentIndex = getIntent().getIntExtra("index", 0);

        setupControls();

        if (uris != null && !uris.isEmpty() && currentIndex >= 0 && currentIndex < uris.size()) {
            loadTrackAtIndex(currentIndex);
        } else {
            String uriString = getIntent().getStringExtra("uri");
            String title = getIntent().getStringExtra("title");
            String subtitle = getIntent().getStringExtra("subtitle");
            int fallbackDurationMs = getIntent().getIntExtra("durationMs", 272_000);

            if (title != null) tvTitle.setText(title);
            if (subtitle != null) tvArtist.setText(subtitle);
            seekBar.setMax(Math.max(1, fallbackDurationMs));
            updateTimeLabels(0, fallbackDurationMs);

            if (uriString != null && !uriString.isEmpty()) {
                initMediaPlayer(Uri.parse(uriString));
            } else {
                tvPlaybackState.setText("Mode aperçu (aucun fichier audio)");
            }
        }
    }

    private void loadTrackAtIndex(int index) {
        if (uris == null || index < 0 || index >= uris.size()) return;
        currentIndex = index;

        String title = (titles != null && index < titles.size()) ? titles.get(index) : "Piste audio";
        String subtitle = (subtitles != null && index < subtitles.size()) ? subtitles.get(index) : "Artiste inconnu";
        int durationMs = (durations != null && index < durations.length) ? durations[index] : 272_000;
        String uriStr = uris.get(index);

        tvTitle.setText(title);
        tvArtist.setText(subtitle);
        seekBar.setMax(Math.max(1, durationMs));
        seekBar.setProgress(0);
        updateTimeLabels(0, durationMs);

        if (uriStr != null && !uriStr.isEmpty()) {
            initMediaPlayer(Uri.parse(uriStr));
        } else {
            releaseMediaPlayer();
            tvPlaybackState.setText("Piste fictive");
        }
    }

    private void setupControls() {
        findViewById(R.id.btnAudioBack).setOnClickListener(v -> finish());

        btnPlayPause.setOnClickListener(v -> {
            if (mediaPlayer == null) return;
            if (mediaPlayer.isPlaying()) {
                mediaPlayer.pause();
                btnPlayPause.setImageResource(R.drawable.ic_play);
                tvPlaybackState.setText("En pause");
            } else {
                if (requestAudioFocus()) {
                    mediaPlayer.start();
                    btnPlayPause.setImageResource(R.drawable.ic_pause);
                    tvPlaybackState.setText("En cours de lecture");
                    handler.removeCallbacks(progressRunnable);
                    handler.post(progressRunnable);
                }
            }
        });

        findViewById(R.id.btnAudioStop).setOnClickListener(v -> {
            if (mediaPlayer == null) return;
            mediaPlayer.pause();
            mediaPlayer.seekTo(0);
            seekBar.setProgress(0);
            updateTimeLabels(0, mediaPlayer.getDuration());
            btnPlayPause.setImageResource(R.drawable.ic_play);
            tvPlaybackState.setText("Lecture arrêtée");
        });

        findViewById(R.id.btnAudioRewind).setOnClickListener(v -> seekBy(-10_000));
        findViewById(R.id.btnAudioForward).setOnClickListener(v -> seekBy(10_000));

        seekBar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(SeekBar bar, int progress, boolean fromUser) {
                if (fromUser && mediaPlayer != null) {
                    updateTimeLabels(progress, mediaPlayer.getDuration());
                }
            }

            @Override
            public void onStartTrackingTouch(SeekBar bar) {
                isUserSeeking = true;
            }

            @Override
            public void onStopTrackingTouch(SeekBar bar) {
                isUserSeeking = false;
                if (mediaPlayer != null) {
                    mediaPlayer.seekTo(bar.getProgress());
                }
            }
        });

        ImageView ivRepeat = findViewById(R.id.ivAudioRepeat);
        TextView tvRepeatTitle = findViewById(R.id.tvAudioRepeatTitle);
        TextView tvRepeatState = findViewById(R.id.tvAudioRepeatState);
        findViewById(R.id.cardAudioRepeat).setOnClickListener(v -> {
            isRepeatOn = !isRepeatOn;
            if (mediaPlayer != null) {
                mediaPlayer.setLooping(isRepeatOn);
            }
            int activeColor = ContextCompat.getColor(this, isRepeatOn ? R.color.accent_blue_light : R.color.text_primary);
            ivRepeat.setColorFilter(ContextCompat.getColor(this, isRepeatOn ? R.color.accent_blue_light : R.color.text_secondary));
            tvRepeatTitle.setTextColor(activeColor);
            tvRepeatState.setText(isRepeatOn ? "Activé" : "Désactivé");
        });

        ImageView ivScreen = findViewById(R.id.ivAudioScreenOn);
        TextView tvScreenTitle = findViewById(R.id.tvAudioScreenOnTitle);
        TextView tvScreenState = findViewById(R.id.tvAudioScreenOnState);
        findViewById(R.id.cardAudioScreenOn).setOnClickListener(v -> {
            isScreenOn = !isScreenOn;
            if (isScreenOn) {
                getWindow().addFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            } else {
                getWindow().clearFlags(WindowManager.LayoutParams.FLAG_KEEP_SCREEN_ON);
            }
            int activeColor = ContextCompat.getColor(this, isScreenOn ? R.color.accent_blue_light : R.color.text_primary);
            ivScreen.setColorFilter(ContextCompat.getColor(this, isScreenOn ? R.color.accent_blue_light : R.color.text_secondary));
            tvScreenTitle.setTextColor(activeColor);
            tvScreenState.setText(isScreenOn ? "Activé" : "Désactivé");
        });
    }

    private void initMediaPlayer(Uri uri) {
        releaseMediaPlayer();
        mediaPlayer = new MediaPlayer();
        try {
            mediaPlayer.setAudioAttributes(new AudioAttributes.Builder()
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .build());
            mediaPlayer.setDataSource(this, uri);
            mediaPlayer.setLooping(isRepeatOn);
            mediaPlayer.prepare();

            int duration = Math.max(1, mediaPlayer.getDuration());
            seekBar.setMax(duration);
            updateTimeLabels(0, duration);

            mediaPlayer.setOnCompletionListener(mp -> {
                if (isRepeatOn) {
                    mp.seekTo(0);
                    mp.start();
                    btnPlayPause.setImageResource(R.drawable.ic_pause);
                    tvPlaybackState.setText("En cours de lecture");
                } else if (uris != null && currentIndex + 1 < uris.size()) {
                    loadTrackAtIndex(currentIndex + 1);
                } else {
                    btnPlayPause.setImageResource(R.drawable.ic_play);
                    tvPlaybackState.setText("Terminé");
                    seekBar.setProgress(seekBar.getMax());
                }
            });

            if (requestAudioFocus()) {
                mediaPlayer.start();
                btnPlayPause.setImageResource(R.drawable.ic_pause);
                tvPlaybackState.setText("En cours de lecture");
                handler.removeCallbacks(progressRunnable);
                handler.post(progressRunnable);
            }
        } catch (IOException | IllegalStateException e) {
            Toast.makeText(this, "Impossible de lire ce fichier audio", Toast.LENGTH_SHORT).show();
        }
    }

    private boolean requestAudioFocus() {
        audioManager = (AudioManager) getSystemService(AUDIO_SERVICE);
        if (audioManager == null) return true;

        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            AudioAttributes playbackAttributes = new AudioAttributes.Builder()
                    .setUsage(AudioAttributes.USAGE_MEDIA)
                    .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                    .build();

            audioFocusRequest = new AudioFocusRequest.Builder(AudioManager.AUDIOFOCUS_GAIN)
                    .setAudioAttributes(playbackAttributes)
                    .setAcceptsDelayedFocusGain(true)
                    .setOnAudioFocusChangeListener(focusChangeListener)
                    .build();

            int res = audioManager.requestAudioFocus(audioFocusRequest);
            return res == AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
        } else {
            @SuppressWarnings("deprecation")
            int res = audioManager.requestAudioFocus(
                    focusChangeListener,
                    AudioManager.STREAM_MUSIC,
                    AudioManager.AUDIOFOCUS_GAIN
            );
            return res == AudioManager.AUDIOFOCUS_REQUEST_GRANTED;
        }
    }

    private void abandonAudioFocus() {
        if (audioManager == null) return;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O && audioFocusRequest != null) {
            audioManager.abandonAudioFocusRequest(audioFocusRequest);
        } else {
            @SuppressWarnings("deprecation")
            int ignored = audioManager.abandonAudioFocus(focusChangeListener);
        }
    }

    private void seekBy(int deltaMs) {
        if (mediaPlayer == null) return;
        int target = Math.max(0, Math.min(mediaPlayer.getDuration(), mediaPlayer.getCurrentPosition() + deltaMs));
        mediaPlayer.seekTo(target);
        seekBar.setProgress(target);
        updateTimeLabels(target, mediaPlayer.getDuration());
    }

    private void updateTimeLabels(int currentMs, int durationMs) {
        int remainingMs = Math.max(0, durationMs - currentMs);
        tvCurrentTime.setText(MediaStoreHelper.formatDuration(currentMs));
        tvRemainingTime.setText("-" + MediaStoreHelper.formatDuration(remainingMs));
    }

    private void releaseMediaPlayer() {
        handler.removeCallbacks(progressRunnable);
        if (mediaPlayer != null) {
            mediaPlayer.release();
            mediaPlayer = null;
        }
        abandonAudioFocus();
    }

    @Override
    protected void onPause() {
        super.onPause();
        handler.removeCallbacks(progressRunnable);
        if (mediaPlayer != null) {
            try {
                wasPlayingBeforePause = mediaPlayer.isPlaying();
                if (wasPlayingBeforePause) {
                    mediaPlayer.pause();
                    btnPlayPause.setImageResource(R.drawable.ic_play);
                    tvPlaybackState.setText("En pause");
                }
            } catch (IllegalStateException ignored) { }
        }
    }

    @Override
    protected void onResume() {
        super.onResume();
        if (mediaPlayer != null) {
            try {
                if (wasPlayingBeforePause && !mediaPlayer.isPlaying() && requestAudioFocus()) {
                    mediaPlayer.start();
                    btnPlayPause.setImageResource(R.drawable.ic_pause);
                    tvPlaybackState.setText("En cours de lecture");
                    handler.removeCallbacks(progressRunnable);
                    handler.post(progressRunnable);
                }
            } catch (IllegalStateException ignored) { }
        }
    }

    @Override
    protected void onDestroy() {
        super.onDestroy();
        releaseMediaPlayer();
    }
}