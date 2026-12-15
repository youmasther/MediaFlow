package com.example.mediaflow;

import android.os.Bundle;
import android.view.View;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.GridLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class VideoActivity extends BaseTabActivity {

    private final List<MediaItem> allVideos = new ArrayList<>();
    private final List<MediaItem> videoList = new ArrayList<>();
    private String currentQuery = "";
    private int sortMode = 0;
    private MediaAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_video);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        setupTopNavigation(1);
        //setupMiniPlayer();

        RecyclerView rv = findViewById(R.id.rvVideos);
        rv.setLayoutManager(new GridLayoutManager(this, 2));

        adapter = new MediaAdapter(videoList, MediaAdapter.MODE_VIDEO_GRID, new MediaAdapter.OnMediaInteractionListener() {
            @Override
            public void onMediaClick(MediaItem item) {
                int index = videoList.indexOf(item);
                if (index >= 0) {
                    openPlayerWithPlaylist(videoList, index);
                } else {
                    openPlayerForMedia(item);
                }
            }

            @Override
            public void onMoreClick(View anchor, MediaItem item, int position) {
                showItemContextMenu(anchor, item, () -> adapter.removeAt(position));
            }
        });
        rv.setAdapter(adapter);

        requestMediaPermissionsAndLoad();
    }

    @Override
    protected void onMediaPermissionGranted() {
        List<MediaItem> loaded = MediaStoreHelper.loadVideos(this);
        videoList.clear();
        videoList.addAll(loaded);
        adapter.notifyDataSetChanged();
    }

    @Override
    protected void onSearchClicked() {
        showSearchDialog("Titre ou description...", query -> {
            currentQuery = query;
            applyFilter();
        });
    }

    @Override
    protected void refreshMediaList() {
        List<MediaItem> loaded = MediaStoreHelper.loadVideos(this);
        if (loaded.isEmpty()) {
            loaded = MockMediaRepository.getVideoItems();
        }
        allVideos.clear();
        allVideos.addAll(loaded);
        applyFilter();
    }

    private void applyFilter() {
        String q = currentQuery.toLowerCase(java.util.Locale.getDefault());
        List<MediaItem> filtered = new ArrayList<>();

        for (MediaItem item : allVideos) {
            boolean matchesTitle = item.getTitle() != null
                    && item.getTitle().toLowerCase(java.util.Locale.getDefault()).contains(q);
            boolean matchesSub = item.getSubtitle() != null
                    && item.getSubtitle().toLowerCase(java.util.Locale.getDefault()).contains(q);

            if (q.isEmpty() || matchesTitle || matchesSub) {
                filtered.add(item);
            }
        }

        videoList.clear();
        videoList.addAll(filtered);
        adapter.notifyDataSetChanged();
    }
}