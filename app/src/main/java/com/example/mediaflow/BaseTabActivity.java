package com.example.mediaflow;

import android.Manifest;
import android.content.Intent;
import android.content.pm.PackageManager;
import android.os.Build;
import android.view.View;
import android.widget.ImageButton;
import android.widget.PopupMenu;
import android.widget.TextView;
import android.widget.Toast;

import androidx.activity.result.ActivityResultLauncher;
import androidx.activity.result.contract.ActivityResultContracts;
import androidx.appcompat.app.AppCompatActivity;
import androidx.core.content.ContextCompat;

import java.util.ArrayList;
import java.util.List;

public abstract class BaseTabActivity extends AppCompatActivity {

    protected boolean isMiniPlaying = true;
    protected String lastAudioUri = null;
    protected String lastAudioTitle = "Midnight echoes";
    protected String lastAudioSubtitle = "Aether";
    protected int lastAudioDurationMs = 272_000;

    private final ActivityResultLauncher<String[]> mediaPermissionLauncher =
            registerForActivityResult(new ActivityResultContracts.RequestMultiplePermissions(), result -> {
                boolean granted = false;
                for (Boolean value : result.values()) {
                    if (Boolean.TRUE.equals(value)) {
                        granted = true;
                        break;
                    }
                }
                if (granted) {
                    onMediaPermissionGranted();
                } else {
                    Toast.makeText(
                            this,
                            "Permission média refusée : affichage des médias fictifs.",
                            Toast.LENGTH_LONG
                    ).show();
                    refreshMediaList();
                }
            });

    @Override
    protected void onResume() {
        super.onResume();
        refreshMiniPlayerUi();
    }

    protected void requestMediaPermissionsAndLoad() {
        String[] permissions;
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            permissions = new String[]{
                    Manifest.permission.READ_MEDIA_AUDIO,
                    Manifest.permission.READ_MEDIA_VIDEO
            };
        } else {
            permissions = new String[]{
                    Manifest.permission.READ_EXTERNAL_STORAGE
            };
        }

        boolean allGranted = true;
        for (String perm : permissions) {
            if (ContextCompat.checkSelfPermission(this, perm) != PackageManager.PERMISSION_GRANTED) {
                allGranted = false;
                break;
            }
        }

        if (allGranted) {
            onMediaPermissionGranted();
        } else {
            mediaPermissionLauncher.launch(permissions);
        }
    }

    protected abstract void refreshMediaList();

    protected void onMediaPermissionGranted() {
        refreshMediaList();
    }

    protected void setupTopNavigation(int activeTabIndex) {
        TextView tvRecents = findViewById(R.id.tvTabRecents);
        TextView tvVideos = findViewById(R.id.tvTabVideos);
        TextView tvAudios = findViewById(R.id.tvTabAudios);

        View indRecents = findViewById(R.id.indRecents);
        View indVideos = findViewById(R.id.indVideos);
        View indAudios = findViewById(R.id.indAudios);

        int white = ContextCompat.getColor(this, R.color.text_primary);
        int grey = ContextCompat.getColor(this, R.color.text_secondary);

        if (tvRecents != null) tvRecents.setTextColor(activeTabIndex == 0 ? white : grey);
        if (tvVideos != null) tvVideos.setTextColor(activeTabIndex == 1 ? white : grey);
        if (tvAudios != null) tvAudios.setTextColor(activeTabIndex == 2 ? white : grey);

        if (indRecents != null) indRecents.setVisibility(activeTabIndex == 0 ? View.VISIBLE : View.INVISIBLE);
        if (indVideos != null) indVideos.setVisibility(activeTabIndex == 1 ? View.VISIBLE : View.INVISIBLE);
        if (indAudios != null) indAudios.setVisibility(activeTabIndex == 2 ? View.VISIBLE : View.INVISIBLE);

        View tabRecents = findViewById(R.id.tabRecents);
        if (tabRecents != null) {
            tabRecents.setOnClickListener(v -> {
                if (activeTabIndex != 0) switchTab(RecentActivity.class);
            });
        }

        View tabVideos = findViewById(R.id.tabVideos);
        if (tabVideos != null) {
            tabVideos.setOnClickListener(v -> {
                if (activeTabIndex != 1) switchTab(VideoActivity.class);
            });
        }

        View tabAudios = findViewById(R.id.tabAudios);
        if (tabAudios != null) {
            tabAudios.setOnClickListener(v -> {
                if (activeTabIndex != 2) switchTab(AudioActivity.class);
            });
        }

        View btnSearch = findViewById(R.id.btnSearch);
        if (btnSearch != null) {
            btnSearch.setOnClickListener(v -> onSearchClicked());
        }

        View btnHeaderMenu = findViewById(R.id.btnHeaderMenu);
        if (btnHeaderMenu != null) {
            btnHeaderMenu.setOnClickListener(v -> {
                PopupMenu popup = new PopupMenu(this, btnHeaderMenu);
                popup.getMenu().add("Actualiser la bibliothèque");
                popup.getMenu().add("Paramètres");
                popup.setOnMenuItemClickListener(item -> {
                    if ("Actualiser la bibliothèque".equals(item.getTitle().toString())) {
                        requestMediaPermissionsAndLoad();
                        Toast.makeText(this, "Bibliothèque actualisée", Toast.LENGTH_SHORT).show();
                    } else {
                        Toast.makeText(this, item.getTitle(), Toast.LENGTH_SHORT).show();
                    }
                    return true;
                });
                popup.show();
            });
        }
    }

    private void switchTab(Class<?> target) {
        Intent intent = new Intent(this, target);
        intent.addFlags(Intent.FLAG_ACTIVITY_NO_ANIMATION);
        startActivity(intent);
        overridePendingTransition(0, 0);
        finish();
    }

    protected void setupMiniPlayer() {
        View miniContainer = findViewById(R.id.miniPlayerContainer);
        ImageButton btnPlayPause = findViewById(R.id.btnMiniPlayPause);
        ImageButton btnClose = findViewById(R.id.btnMiniClose);

        if (miniContainer == null) {
            return;
        }

        refreshMiniPlayerUi();

        miniContainer.setOnClickListener(v -> {
            Intent intent = new Intent(this, AudioPlayerActivity.class);
            intent.putExtra("uri", lastAudioUri);
            intent.putExtra("title", lastAudioTitle);
            intent.putExtra("subtitle", lastAudioSubtitle);
            intent.putExtra("durationMs", lastAudioDurationMs);
            startActivity(intent);
        });

        if (btnPlayPause != null) {
            btnPlayPause.setOnClickListener(v -> {
                isMiniPlaying = !isMiniPlaying;
                btnPlayPause.setImageResource(isMiniPlaying ? R.drawable.ic_pause : R.drawable.ic_play);
                refreshMiniPlayerUi();
            });
        }

        if (btnClose != null) {
            btnClose.setOnClickListener(v -> miniContainer.setVisibility(View.GONE));
        }
    }

    protected void updateMiniPlayerInfo(String title, String subtitle, String uri, int durationMs) {
        lastAudioTitle = title != null ? title : "Midnight echoes";
        lastAudioSubtitle = subtitle != null ? subtitle : "Aether";
        lastAudioUri = uri;
        lastAudioDurationMs = durationMs > 0 ? durationMs : 272_000;
        refreshMiniPlayerUi();
    }

    protected void refreshMiniPlayerUi() {
        View miniContainer = findViewById(R.id.miniPlayerContainer);
        ImageButton btnPlayPause = findViewById(R.id.btnMiniPlayPause);
        TextView tvTitle = findViewById(R.id.tvMiniTitle);
        TextView tvSubtitle = findViewById(R.id.tvMiniSubtitle);

        if (miniContainer != null && tvTitle != null && tvSubtitle != null) {
            tvTitle.setText(lastAudioTitle);
            tvSubtitle.setText(lastAudioSubtitle + (isMiniPlaying ? " · Lecture en cours" : " · En pause"));
        }
        if (btnPlayPause != null) {
            btnPlayPause.setImageResource(isMiniPlaying ? R.drawable.ic_pause : R.drawable.ic_play);
        }
    }

    protected void openPlayerForMedia(MediaItem item) {
        if (item == null) return;
        if (item.getType() == MediaItem.TYPE_AUDIO) {
            updateMiniPlayerInfo(
                    item.getTitle(),
                    item.getSubtitle(),
                    item.getUri() != null ? item.getUri().toString() : null,
                    item.getDurationMs()
            );
        }
        Intent intent = new Intent(
                this,
                item.getType() == MediaItem.TYPE_VIDEO ? VideoPlayerActivity.class : AudioPlayerActivity.class
        );
        intent.putExtra("uri", item.getUri() != null ? item.getUri().toString() : null);
        intent.putExtra("title", item.getTitle());
        intent.putExtra("subtitle", item.getSubtitle());
        intent.putExtra("durationMs", item.getDurationMs());
        startActivity(intent);
    }

    protected void openPlayerWithPlaylist(List<MediaItem> playlist, int startIndex) {
        if (playlist == null || playlist.isEmpty() || startIndex < 0 || startIndex >= playlist.size()) {
            return;
        }
        MediaItem current = playlist.get(startIndex);

        if (current.getType() == MediaItem.TYPE_AUDIO) {
            updateMiniPlayerInfo(
                    current.getTitle(),
                    current.getSubtitle(),
                    current.getUri() != null ? current.getUri().toString() : null,
                    current.getDurationMs()
            );
        }

        ArrayList<String> uris = new ArrayList<>();
        ArrayList<String> titles = new ArrayList<>();
        ArrayList<String> subtitles = new ArrayList<>();
        int[] durations = new int[playlist.size()];

        for (int i = 0; i < playlist.size(); i++) {
            MediaItem m = playlist.get(i);
            uris.add(m.getUri() != null ? m.getUri().toString() : "");
            titles.add(m.getTitle());
            subtitles.add(m.getSubtitle());
            durations[i] = m.getDurationMs();
        }

        Intent intent = new Intent(
                this,
                current.getType() == MediaItem.TYPE_VIDEO ? VideoPlayerActivity.class : AudioPlayerActivity.class
        );
        intent.putStringArrayListExtra("uris", uris);
        intent.putStringArrayListExtra("titles", titles);
        intent.putStringArrayListExtra("subtitles", subtitles);
        intent.putExtra("durations", durations);
        intent.putExtra("index", startIndex);
        intent.putExtra("uri", current.getUri() != null ? current.getUri().toString() : null);
        intent.putExtra("title", current.getTitle());
        intent.putExtra("subtitle", current.getSubtitle());
        intent.putExtra("durationMs", current.getDurationSeconds());
        startActivity(intent);
    }

    protected void showItemContextMenu(View anchor, MediaItem item, Runnable onRemove) {
        PopupMenu popup = new PopupMenu(this, anchor);
        popup.getMenuInflater().inflate(R.menu.menu_media_item, popup.getMenu());
        popup.setOnMenuItemClickListener(menuItem -> {
            int id = menuItem.getItemId();
            if (id == R.id.action_play) {
                openPlayerForMedia(item);
                return true;
            } else if (id == R.id.action_info) {
                Toast.makeText(this, item.getTitle() + " (" + item.getMetaInfo() + ")", Toast.LENGTH_SHORT).show();
                return true;
            } else if (id == R.id.action_remove) {
                if (onRemove != null) {
                    onRemove.run();
                }
                return true;
            }
            return false;
        });
        popup.show();
    }

    protected void onSearchClicked() {
        Toast.makeText(this, "Recherche rapide", Toast.LENGTH_SHORT).show();
    }

    protected void showSearchDialog(String hint, java.util.function.Consumer<String> onQueryChanged) {
        android.widget.EditText input = new android.widget.EditText(this);
        input.setHint(hint);
        input.setSingleLine(true);
        int pad = (int) (16 * getResources().getDisplayMetrics().density);
        input.setPadding(pad, pad, pad, pad);

        new androidx.appcompat.app.AlertDialog.Builder(this)
                .setTitle("Rechercher")
                .setView(input)
                .setPositiveButton("Filtrer", (dialog, which) -> {
                    if (onQueryChanged != null) {
                        onQueryChanged.accept(input.getText().toString().trim());
                    }
                })
                .setNegativeButton("Réinitialiser", (dialog, which) -> {
                    if (onQueryChanged != null) {
                        onQueryChanged.accept("");
                    }
                })
                .show();
    }
}