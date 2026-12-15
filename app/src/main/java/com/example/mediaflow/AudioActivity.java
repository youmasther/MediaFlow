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
import java.util.Locale;

public class AudioActivity extends BaseTabActivity {

    private final List<MediaItem> allAudio = new ArrayList<>();
    private final List<MediaItem> audioList = new ArrayList<>();

    private String currentQuery = "";
    private int sortMode = 0;
    private MediaAdapter adapter;

    @Override
    protected void onCreate(Bundle savedInstanceState) {
        super.onCreate(savedInstanceState);
        WindowCompat.enableEdgeToEdge(getWindow());
        setContentView(R.layout.activity_audio);
        ViewCompat.setOnApplyWindowInsetsListener(findViewById(R.id.main), (v, insets) -> {
            Insets systemBars = insets.getInsets(WindowInsetsCompat.Type.systemBars());
            v.setPadding(systemBars.left, systemBars.top, systemBars.right, systemBars.bottom);
            return insets;
        });

        setupTopNavigation(2);
        //setupMiniPlayer();

        RecyclerView rv = findViewById(R.id.rvAudios);
        rv.setLayoutManager(new LinearLayoutManager(this));

        adapter = new MediaAdapter(audioList, MediaAdapter.MODE_AUDIO_LIST, new MediaAdapter.OnMediaInteractionListener() {
            @Override
            public void onMediaClick(MediaItem item) {
                int index = audioList.indexOf(item);
                if (index >= 0) {
                    openPlayerWithPlaylist(audioList, index);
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
    protected void onSearchClicked() {
        showSearchDialog("Titre ou artiste...", query -> {
            currentQuery = query;
            applyFilter();
        });
    }

    @Override
    protected void refreshMediaList() {
        List<MediaItem> loaded = MediaStoreHelper.loadAudios(this);
        if (loaded.isEmpty()) {
            loaded = MockMediaRepository.getAudioItems();
        }
        allAudio.clear();
        allAudio.addAll(loaded);
        applyFilter();
    }

    private void applyFilter() {
        String q = currentQuery.toLowerCase(Locale.getDefault());
        List<MediaItem> filtered = new ArrayList<>();

        for (MediaItem item : allAudio) {
            boolean matchesTitle = item.getTitle() != null
                    && item.getTitle().toLowerCase(Locale.getDefault()).contains(q);
            boolean matchesSub = item.getSubtitle() != null
                    && item.getSubtitle().toLowerCase(Locale.getDefault()).contains(q);

            if (q.isEmpty() || matchesTitle || matchesSub) {
                filtered.add(item);
            }
        }

        audioList.clear();
        audioList.addAll(filtered);
        adapter.notifyDataSetChanged();
    }
}