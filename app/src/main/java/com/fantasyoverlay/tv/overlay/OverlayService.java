package com.fantasyoverlay.tv.overlay;

import android.app.Notification;
import android.app.Service;
import android.content.Context;
import android.content.Intent;
import android.os.Handler;
import android.os.IBinder;
import android.os.Looper;
import android.util.Log;
import android.view.WindowManager;

import com.fantasyoverlay.tv.R;
import com.fantasyoverlay.tv.league.LeagueProvider;
import com.fantasyoverlay.tv.league.LeagueProviders;
import com.fantasyoverlay.tv.model.Alert;
import com.fantasyoverlay.tv.model.MatchupSnapshot;
import com.fantasyoverlay.tv.model.SeasonState;
import com.fantasyoverlay.tv.net.Http;
import com.fantasyoverlay.tv.plays.EspnPlayFeed;
import com.fantasyoverlay.tv.scoring.ScoreTracker;
import com.fantasyoverlay.tv.settings.AppSettings;

import java.text.SimpleDateFormat;
import java.util.Date;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;

/**
 * Keeps the scorebug on screen and refreshes it on a timer.
 *
 * <p>Network work runs on one background thread; every view change is posted back to the
 * main thread. Send it intents built with {@link #intent(Context, String)}.
 */
public class OverlayService extends Service {
    private static final String TAG = "OverlayService";
    private static final String PREFIX = "com.fantasyoverlay.tv.";
    public static final String ACTION_START = PREFIX + "START";
    public static final String ACTION_PREVIEW = PREFIX + "PREVIEW";
    public static final String ACTION_TOGGLE_OVERLAY = PREFIX + "TOGGLE_OVERLAY";
    public static final String ACTION_TOGGLE_STARTERS = PREFIX + "TOGGLE_STARTERS";
    /** For {@link #ACTION_PREVIEW}: an {@link Alert.Kind} name. */
    public static final String EXTRA_PREVIEW_KIND = "kind";
    private static final int NOTIFICATION_ID = 101;

    private final Handler ui = new Handler(Looper.getMainLooper());
    private final ExecutorService io = Executors.newSingleThreadExecutor();
    private final ScoreTracker tracker = new ScoreTracker();
    private AppSettings settings;
    private LeagueProvider provider;
    private EspnPlayFeed playFeed;
    private ImageLoader images;
    private WindowManager windows;
    private ScoreboardPanel panel;
    private AlertPresenter alerts;
    private boolean active;
    /** Demo players are fictional, so ESPN play-by-play is skipped. */
    private boolean demo;
    private boolean hidden;
    private boolean startersVisible;

    private final Runnable refreshLoop = new Runnable() {
        @Override
        public void run() {
            if (active) {
                io.execute(OverlayService.this::refresh);
                ui.postDelayed(this, settings.refreshSeconds() * 1000L);
            }
        }
    };

    public static Intent intent(Context context, String action) {
        return new Intent(context, OverlayService.class).setAction(action);
    }

    @Override
    public IBinder onBind(Intent intent) {
        return null;
    }

    @Override
    public int onStartCommand(Intent intent, int flags, int startId) {
        if (!active && !start()) {
            return START_NOT_STICKY;
        }
        String action = intent == null ? null : intent.getAction();
        if (ACTION_TOGGLE_OVERLAY.equals(action)) {
            hidden = !hidden;
            panel.setHidden(hidden);
        } else if (ACTION_TOGGLE_STARTERS.equals(action)) {
            startersVisible = !startersVisible;
            settings.setShowStarters(startersVisible);
            panel.setStartersVisible(startersVisible);
        } else if (ACTION_PREVIEW.equals(action)) {
            alerts.enqueue(Alert.preview(previewKind(intent), getString(R.string.alert_sample_player)));
        }
        return START_STICKY;
    }

    private boolean start() {
        settings = new AppSettings(this);
        Http http = new Http();
        demo = LeagueProviders.isDemo(settings.sleeperUsername());
        provider = LeagueProviders.forUser(settings.sleeperUsername(), http);
        playFeed = new EspnPlayFeed(http);
        images = new ImageLoader(this, ui);
        windows = (WindowManager) getSystemService(WINDOW_SERVICE);
        startForeground(NOTIFICATION_ID, notification());

        panel = new ScoreboardPanel(this, images, provider);
        startersVisible = settings.showStarters();
        panel.setStartersVisible(startersVisible);
        try {
            windows.addView(panel.view(), panel.layoutParams(settings));
        } catch (RuntimeException e) {
            Log.e(TAG, "Overlay permission missing or window rejected", e);
            stopSelf();
            return false;
        }
        alerts = new AlertPresenter(this, windows, images, provider, settings, ui);
        active = true;
        ui.post(refreshLoop);
        return true;
    }

    /** Runs on the background thread. */
    private void refresh() {
        if (!settings.isConfigured()) {
            ui.post(() -> {
                if (active) {
                    panel.showStatus(R.string.overlay_not_configured);
                }
            });
            return;
        }
        String leagueId = settings.leagueId();
        try {
            SeasonState state = provider.currentSeason();
            MatchupSnapshot snapshot = provider.loadMatchup(settings.sleeperUsername(), leagueId, state.week);
            List<Alert> changes = tracker.update(leagueId, snapshot, settings.pointsThreshold());
            if (!snapshot.leagueName.equals(settings.leagueName())) {
                settings.setLeagueName(snapshot.leagueName);
            }
            String time = new SimpleDateFormat("h:mm a", Locale.US).format(new Date());
            boolean animate = settings.animation() != AppSettings.Animation.OFF;
            ui.post(() -> {
                if (active) {
                    panel.render(snapshot, time, animate);
                    alerts.enqueue(changes);
                }
            });
            if (settings.playAlertsEnabled() && !demo) {
                pollPlays(state, snapshot);
            }
        } catch (Exception e) {
            Log.e(TAG, "Refresh failed", e);
            ui.post(() -> {
                if (active) {
                    panel.showStatus(R.string.overlay_offline);
                }
            });
        }
    }

    private void pollPlays(SeasonState state, MatchupSnapshot snapshot) {
        String season = settings.seasonOverride().isEmpty() ? state.season : settings.seasonOverride();
        try {
            List<Alert> plays = playFeed.poll(season, snapshot.week,
                    snapshot.allStarterPlayers(), settings.bigPlayYards());
            ui.post(() -> {
                if (active) {
                    alerts.enqueue(plays);
                }
            });
        } catch (Exception e) {
            Log.w(TAG, "Play-by-play unavailable; fantasy updates continue", e);
        }
    }

    @SuppressWarnings("deprecation")
    private Notification notification() {
        String league = settings.leagueName();
        return new Notification.Builder(this)
                .setContentTitle(league.isEmpty() ? getString(R.string.app_name) : league)
                .setContentText(getString(R.string.notification_text))
                .setSmallIcon(android.R.drawable.ic_dialog_info)
                .setOngoing(true)
                .build();
    }

    private static Alert.Kind previewKind(Intent intent) {
        String name = intent.getStringExtra(EXTRA_PREVIEW_KIND);
        try {
            return name == null ? Alert.Kind.POINTS : Alert.Kind.valueOf(name);
        } catch (IllegalArgumentException e) {
            return Alert.Kind.POINTS;
        }
    }

    @Override
    public void onDestroy() {
        active = false;
        ui.removeCallbacksAndMessages(null);
        io.shutdownNow();
        if (images != null) {
            images.shutdown();
        }
        if (alerts != null) {
            alerts.stop();
        }
        if (panel != null && windows != null) {
            try {
                windows.removeView(panel.view());
            } catch (RuntimeException e) {
                Log.w(TAG, "Panel already removed", e);
            }
        }
        super.onDestroy();
    }
}
