package com.fantasyoverlay.tv.overlay;

import android.content.Context;
import android.os.Handler;
import android.text.TextUtils;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.fantasyoverlay.tv.R;
import com.fantasyoverlay.tv.league.LeagueProvider;
import com.fantasyoverlay.tv.model.Alert;
import com.fantasyoverlay.tv.settings.AppSettings;

import java.util.ArrayDeque;
import java.util.List;

/** Shows alert cards one at a time at the bottom of the screen. Main thread only. */
final class AlertPresenter {
    private static final String TAG = "AlertPresenter";
    private static final int MAX_QUEUED = 30;
    private static final int BOTTOM_MARGIN_DP = 28;
    private static final long REDUCED_ANIMATION_MS = 150;
    private static final long TOUCHDOWN_ANIMATION_MS = 500;
    private static final long NORMAL_ANIMATION_MS = 320;

    private final Context context;
    private final WindowManager windows;
    private final ImageLoader images;
    private final LeagueProvider provider;
    private final AppSettings settings;
    private final Handler ui;
    private final ArrayDeque<Alert> queue = new ArrayDeque<>();
    private View showing;
    private boolean stopped;

    AlertPresenter(Context context, WindowManager windows, ImageLoader images,
                   LeagueProvider provider, AppSettings settings, Handler ui) {
        this.context = context;
        this.windows = windows;
        this.images = images;
        this.provider = provider;
        this.settings = settings;
        this.ui = ui;
    }

    void enqueue(List<Alert> alerts) {
        for (Alert alert : alerts) {
            enqueue(alert);
        }
    }

    void enqueue(Alert alert) {
        if (stopped || queue.size() >= MAX_QUEUED) {
            return;
        }
        queue.add(alert);
        showNext();
    }

    void stop() {
        stopped = true;
        queue.clear();
        if (showing != null) {
            removeQuietly(showing);
            showing = null;
        }
    }

    private void showNext() {
        if (stopped || showing != null || queue.isEmpty()) {
            return;
        }
        Alert alert = queue.remove();
        View card = buildCard(alert);
        WindowManager.LayoutParams params = Ui.overlayParams(Ui.dp(context, widthDp(alert.kind)));
        params.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        params.y = Ui.dp(context, BOTTOM_MARGIN_DP);
        try {
            windows.addView(card, params);
        } catch (RuntimeException e) {
            Log.e(TAG, "Could not show alert", e);
            showNext();
            return;
        }
        showing = card;
        animateIn(card, alert.kind);
        ui.postDelayed(() -> {
            if (showing == card) {
                removeQuietly(card);
                showing = null;
            }
            showNext();
        }, settings.alertSeconds() * 1000L);
    }

    private View buildCard(Alert alert) {
        boolean touchdown = alert.kind == Alert.Kind.TOUCHDOWN;
        boolean big = alert.kind.isBig();
        int accent = Ui.color(context, touchdown ? R.color.alert_touchdown_accent
                : big ? R.color.alert_big_play_accent : R.color.alert_points_accent);

        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        int padV = Ui.dp(context, big ? 12 : 8);
        row.setPadding(Ui.dp(context, 12), padV, Ui.dp(context, 16), padV);
        row.setBackground(Ui.rounded(context,
                Ui.color(context, touchdown ? R.color.alert_touchdown_gradient_start : R.color.alert_gradient_start),
                Ui.color(context, touchdown ? R.color.alert_touchdown_gradient_end : R.color.alert_gradient_end),
                accent));

        ImageView photo = new ImageView(context);
        photo.setScaleType(ImageView.ScaleType.CENTER_CROP);
        photo.setBackground(Ui.rounded(context, Ui.color(context, R.color.alert_photo_fill),
                Ui.color(context, R.color.alert_photo_fill), Ui.color(context, R.color.alert_photo_border)));
        int photoSize = Ui.dp(context, big ? 64 : 48);
        row.addView(photo, new LinearLayout.LayoutParams(photoSize, photoSize));
        if (!alert.playerId.isEmpty()) {
            images.load(photo, provider.playerPhotoUrl(alert.playerId));
        }

        LinearLayout labels = new LinearLayout(context);
        labels.setOrientation(LinearLayout.VERTICAL);
        labels.setPadding(Ui.dp(context, 12), 0, 0, 0);
        labels.addView(Ui.text(context, context.getString(titleFor(alert.kind)), big ? 14 : 11, accent, true));
        TextView name = Ui.text(context, alert.playerName, big ? 21 : 16, Ui.color(context, R.color.panel_text), true);
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.END);
        labels.addView(name);
        labels.addView(Ui.text(context, detailFor(alert), 12, Ui.color(context, R.color.alert_detail), true));
        row.addView(labels, new LinearLayout.LayoutParams(0, -2, 1f));
        return row;
    }

    private void animateIn(View card, Alert.Kind kind) {
        AppSettings.Animation animation = settings.animation();
        if (animation == AppSettings.Animation.OFF) {
            return;
        }
        card.setAlpha(0f);
        if (animation == AppSettings.Animation.NORMAL) {
            card.setTranslationY(Ui.dp(context, kind.isBig() ? 85 : 50));
        }
        long duration = animation == AppSettings.Animation.REDUCED ? REDUCED_ANIMATION_MS
                : kind == Alert.Kind.TOUCHDOWN ? TOUCHDOWN_ANIMATION_MS : NORMAL_ANIMATION_MS;
        card.animate().translationY(0f).alpha(1f).setDuration(duration)
                .setInterpolator(new DecelerateInterpolator()).start();
    }

    private String detailFor(Alert alert) {
        if (alert.preview) {
            return context.getString(R.string.alert_preview_detail);
        }
        if (alert.kind == Alert.Kind.POINTS) {
            return context.getString(R.string.alert_points_detail, alert.pointsDelta, alert.pointsTotal);
        }
        return alert.yards > 0
                ? context.getString(R.string.alert_yards_detail, alert.yards)
                : context.getString(R.string.alert_scoring_play);
    }

    private static int titleFor(Alert.Kind kind) {
        switch (kind) {
            case TOUCHDOWN:
                return R.string.alert_touchdown;
            case BIG_RECEPTION:
                return R.string.alert_big_reception;
            case BIG_RUN:
                return R.string.alert_big_run;
            case POINTS:
            default:
                return R.string.alert_points;
        }
    }

    private static int widthDp(Alert.Kind kind) {
        return kind == Alert.Kind.TOUCHDOWN ? 460 : kind.isBig() ? 420 : 360;
    }

    private void removeQuietly(View view) {
        try {
            windows.removeView(view);
        } catch (RuntimeException e) {
            Log.w(TAG, "Alert already removed", e);
        }
    }
}
