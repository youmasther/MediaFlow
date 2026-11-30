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

public abstract class BaseTabActivity extends AppCompatActivity {

    protected boolean isMiniPlaying = true;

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
                }
            });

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

    protected abstract void onMediaPermissionGranted();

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
            btnSearch.setOnClickListener(v ->
                    Toast.makeText(this, "Recherche rapide", Toast.LENGTH_SHORT).show());
        }

        View btnHeaderMenu = findViewById(R.id.btnHeaderMenu);
        if (btnHeaderMenu != null) {
            btnHeaderMenu.setOnClickListener(v -> {
                PopupMenu popup = new PopupMenu(this, btnHeaderMenu);
                popup.getMenu().add("Actualiser la bibliothèque");
                popup.getMenu().add("Paramètres");
                popup.setOnMenuItemClickListener(item -> {
                    Toast.makeText(this, item.getTitle(), Toast.LENGTH_SHORT).show();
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

        miniContainer.setOnClickListener(v -> {
            Intent intent = new Intent(this, AudioPlayerActivity.class);
            intent.putExtra("title", "Midnight echoes");
            intent.putExtra("subtitle", "Aether");
            intent.putExtra("durationMs", 272000);
            startActivity(intent);
        });

        if (btnPlayPause != null) {
            btnPlayPause.setOnClickListener(v -> {
                isMiniPlaying = !isMiniPlaying;
                btnPlayPause.setImageResource(isMiniPlaying ? R.drawable.ic_pause : R.drawable.ic_play);
            });
        }

        if (btnClose != null) {
            btnClose.setOnClickListener(v -> miniContainer.setVisibility(View.GONE));
        }
    }

    protected void openPlayerForMedia(MediaItem item) {
        if (item == null) return;
        Intent intent = new Intent(
                this,
                item.getType() == MediaItem.TYPE_VIDEO ? VideoPlayerActivity.class : AudioPlayerActivity.class
        );
        intent.putExtra("uri", item.getUri() != null ? item.getUri().toString() : null);
        intent.putExtra("title", item.getTitle());
        intent.putExtra("subtitle", item.getSubtitle());
        intent.putExtra("durationMs", item.getDurationText());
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
}