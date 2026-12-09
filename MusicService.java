package com.glassfy.funk;

import android.app.*;
import android.content.Intent;
import android.content.pm.ServiceInfo;
import android.graphics.Bitmap;
import android.graphics.BitmapFactory;
import android.graphics.drawable.Icon;
import android.media.MediaMetadata;
import android.media.session.MediaSession;
import android.media.session.PlaybackState;
import android.os.Build;
import android.os.IBinder;

public class MusicService extends Service {
    static final String CH = "funk_music";
    MediaSession ms;
    Bitmap art;
    String title = "Funk", artist = "";
    boolean playing;
    long pos, dur;

    @Override public IBinder onBind(Intent i) { return null; }

    @Override public void onCreate() {
        super.onCreate();
        getSystemService(NotificationManager.class)
                .createNotificationChannel(new NotificationChannel(CH, "Pemutar musik", NotificationManager.IMPORTANCE_LOW));
        ms = new MediaSession(this, "Funk");
        ms.setCallback(new MediaSession.Callback() {
            @Override public void onPlay() { MainActivity.cmd("play"); }
            @Override public void onPause() { MainActivity.cmd("pause"); }
            @Override public void onSkipToNext() { MainActivity.cmd("next"); }
            @Override public void onSkipToPrevious() { MainActivity.cmd("prev"); }
            @Override public void onSeekTo(long p) { MainActivity.cmd("seek:" + (p / 1000.0)); }
        });
        ms.setActive(true);
        show();
    }

    @Override public int onStartCommand(Intent i, int f, int id) {
        String a = i == null ? "" : String.valueOf(i.getAction());
        switch (a) {
            case "UPDATE":
                title = i.getStringExtra("t"); artist = i.getStringExtra("a");
                playing = i.getBooleanExtra("p", false);
                pos = i.getLongExtra("pos", 0); dur = i.getLongExtra("d", 0);
                byte[] b = i.getByteArrayExtra("art");
                if (b != null) art = BitmapFactory.decodeByteArray(b, 0, b.length);
                show();
                break;
            case "PREV": MainActivity.cmd("prev"); break;
            case "TOGGLE": MainActivity.cmd(playing ? "pause" : "play"); break;
            case "NEXT": MainActivity.cmd("next"); break;
        }
        return START_NOT_STICKY;
    }

    PendingIntent pi(String action) {
        return PendingIntent.getService(this, action.hashCode(),
                new Intent(this, MusicService.class).setAction(action),
                PendingIntent.FLAG_IMMUTABLE | PendingIntent.FLAG_UPDATE_CURRENT);
    }

    Notification.Action act(int icon, String label, String action) {
        return new Notification.Action.Builder(Icon.createWithResource(this, icon), label, pi(action)).build();
    }

    void show() {
        ms.setPlaybackState(new PlaybackState.Builder()
                .setActions(PlaybackState.ACTION_PLAY | PlaybackState.ACTION_PAUSE | PlaybackState.ACTION_PLAY_PAUSE
                        | PlaybackState.ACTION_SKIP_TO_NEXT | PlaybackState.ACTION_SKIP_TO_PREVIOUS | PlaybackState.ACTION_SEEK_TO)
                .setState(playing ? PlaybackState.STATE_PLAYING : PlaybackState.STATE_PAUSED, pos, playing ? 1f : 0f)
                .build());
        MediaMetadata.Builder mb = new MediaMetadata.Builder()
                .putString(MediaMetadata.METADATA_KEY_TITLE, title)
                .putString(MediaMetadata.METADATA_KEY_ARTIST, artist)
                .putLong(MediaMetadata.METADATA_KEY_DURATION, dur);
        if (art != null) mb.putBitmap(MediaMetadata.METADATA_KEY_ALBUM_ART, art);
        ms.setMetadata(mb.build());

        Notification n = new Notification.Builder(this, CH)
                .setSmallIcon(android.R.drawable.ic_media_play)
                .setContentTitle(title).setContentText(artist).setLargeIcon(art)
                .setShowWhen(false).setOngoing(true).setVisibility(Notification.VISIBILITY_PUBLIC)
                .setContentIntent(PendingIntent.getActivity(this, 0,
                        new Intent(this, MainActivity.class).addFlags(Intent.FLAG_ACTIVITY_SINGLE_TOP),
                        PendingIntent.FLAG_IMMUTABLE))
                .addAction(act(android.R.drawable.ic_media_previous, "Sebelumnya", "PREV"))
                .addAction(act(playing ? android.R.drawable.ic_media_pause : android.R.drawable.ic_media_play,
                        playing ? "Jeda" : "Putar", "TOGGLE"))
                .addAction(act(android.R.drawable.ic_media_next, "Berikutnya", "NEXT"))
                .setStyle(new Notification.MediaStyle().setMediaSession(ms.getSessionToken()).setShowActionsInCompactView(0, 1, 2))
                .build();
        if (Build.VERSION.SDK_INT >= 29)
            startForeground(1, n, ServiceInfo.FOREGROUND_SERVICE_TYPE_MEDIA_PLAYBACK);
        else
            startForeground(1, n);
    }

    @Override public void onDestroy() {
        ms.release();
        super.onDestroy();
    }
}
