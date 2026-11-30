package com.example.mediaflow;

import android.content.ContentResolver;
import android.content.ContentUris;
import android.content.Context;
import android.database.Cursor;
import android.net.Uri;
import android.provider.MediaStore;

import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.Locale;

public class MediaStoreHelper {

    public static List<MediaItem> loadAudios(Context context) {
        List<MediaItem> list = new ArrayList<>();
        ContentResolver resolver = context.getContentResolver();

        Uri collection = MediaStore.Audio.Media.EXTERNAL_CONTENT_URI;
        String[] projection = {
                MediaStore.Audio.Media._ID,
                MediaStore.Audio.Media.TITLE,
                MediaStore.Audio.Media.ARTIST,
                MediaStore.Audio.Media.DURATION,
                MediaStore.Audio.Media.DATE_ADDED
        };
        String selection = MediaStore.Audio.Media.DURATION + " > 0";
        String sortOrder = MediaStore.Audio.Media.DATE_ADDED + " DESC";

        try (Cursor cursor = resolver.query(collection, projection, selection, null, sortOrder)) {
            if (cursor != null) {
                int idCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media._ID);
                int titleCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.TITLE);
                int artistCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.ARTIST);
                int durCol = cursor.getColumnIndexOrThrow(MediaStore.Audio.Media.DURATION);

                while (cursor.moveToNext()) {
                    long id = cursor.getLong(idCol);
                    String title = cursor.getString(titleCol);
                    String artist = cursor.getString(artistCol);
                    int durationMs = cursor.getInt(durCol);

                    if (title == null || title.trim().isEmpty()) title = "Piste sans titre";
                    if (artist == null || "<unknown>".equals(artist)) artist = "Artiste inconnu";

                    Uri contentUri = ContentUris.withAppendedId(collection, id);
                    list.add(new MediaItem(
                            id,
                            contentUri,
                            title,
                            artist,
                            "Audio · " + formatDuration(durationMs),
                            formatDuration(durationMs),
                            durationMs,
                            MediaItem.TYPE_AUDIO,
                            R.drawable.ic_music_note,
                            false
                    ));
                }
            }
        }
        return list;
    }

    public static List<MediaItem> loadVideos(Context context) {
        List<MediaItem> list = new ArrayList<>();
        ContentResolver resolver = context.getContentResolver();

        Uri collection = MediaStore.Video.Media.EXTERNAL_CONTENT_URI;
        String[] projection = {
                MediaStore.Video.Media._ID,
                MediaStore.Video.Media.DISPLAY_NAME,
                MediaStore.Video.Media.DURATION,
                MediaStore.Video.Media.SIZE,
                MediaStore.Video.Media.DATE_ADDED
        };
        String sortOrder = MediaStore.Video.Media.DATE_ADDED + " DESC";

        try (Cursor cursor = resolver.query(collection, projection, null, null, sortOrder)) {
            if (cursor != null) {
                int idCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media._ID);
                int nameCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DISPLAY_NAME);
                int durCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.DURATION);
                int sizeCol = cursor.getColumnIndexOrThrow(MediaStore.Video.Media.SIZE);

                while (cursor.moveToNext()) {
                    long id = cursor.getLong(idCol);
                    String name = cursor.getString(nameCol);
                    int durationMs = cursor.getInt(durCol);
                    long sizeBytes = cursor.getLong(sizeCol);

                    if (name == null || name.trim().isEmpty()) name = "Vidéo sans titre";
                    String cleanTitle = name.replaceFirst("\\.[^.]+$", "");
                    String sizeText = formatSizeMb(sizeBytes);

                    Uri contentUri = ContentUris.withAppendedId(collection, id);
                    list.add(new MediaItem(
                            id,
                            contentUri,
                            cleanTitle,
                            name,
                            sizeText,
                            formatDuration(durationMs),
                            durationMs,
                            MediaItem.TYPE_VIDEO,
                            R.drawable.ic_launcher_background,
                            false
                    ));
                }
            }
        }
        return list;
    }

    public static List<MediaItem> loadRecents(Context context) {
        List<MediaItem> combined = new ArrayList<>();
        combined.addAll(loadVideos(context));
        combined.addAll(loadAudios(context));
        combined.sort(Comparator.comparingLong(MediaItem::getId).reversed());
        return combined.subList(0, Math.min(10, combined.size()));
    }

    public static String formatDuration(int durationMs) {
        int totalSec = Math.max(0, durationMs / 1000);
        return String.format(Locale.getDefault(), "%02d:%02d", totalSec / 60, totalSec % 60);
    }

    private static String formatSizeMb(long bytes) {
        double mb = bytes / (1024.0 * 1024.0);
        if (mb >= 1024) {
            return String.format(Locale.getDefault(), "%.1f Go", mb / 1024.0);
        }
        return String.format(Locale.getDefault(), "%.0f Mo", mb);
    }
}