package com.example.mediaflow;

import android.os.Bundle;
import android.view.View;

import androidx.core.graphics.Insets;
import androidx.core.view.ViewCompat;
import androidx.core.view.WindowCompat;
import androidx.core.view.WindowInsetsCompat;
import androidx.recyclerview.widget.LinearLayoutManager;
import androidx.recyclerview.widget.RecyclerView;

import java.util.ArrayList;
import java.util.List;

public class RecentActivity extends BaseTabActivity {

    private final List<MediaItem> mediaList = new ArrayList<>();
    private MediaAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_recent);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        setupTopNavigation(0);
        //setupMiniPlayer();

        RecyclerView rv = findViewById(R.id.rvRecents);
        rv.setLayoutManager(new LinearLayoutManager(this));

        adapter = new MediaAdapter(mediaList, MediaAdapter.MODE_RECENT, new MediaAdapter.OnMediaInteractionListener() {
            @Override
            public void onMediaClick(MediaItem item) {
                openPlayerForMedia(item);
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
    protected void refreshMediaList() {
        List<MediaItem> loaded = MediaStoreHelper.loadRecents(this);
        if (loaded.isEmpty()) {
            loaded = MockMediaRepository.getRecentItems();
        }
        mediaList.clear();
        mediaList.addAll(loaded);
        adapter.notifyDataSetChanged();
    }
}