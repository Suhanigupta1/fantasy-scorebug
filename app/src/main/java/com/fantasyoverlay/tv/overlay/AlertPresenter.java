package com.fantasyoverlay.tv.overlay;

import android.content.Context;
import android.os.Handler;
import android.text.TextUtils;
import android.util.Log;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.view.animation.DecelerateInterpolator;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.fantasyoverlay.tv.R;
import com.fantasyoverlay.tv.league.LeagueProvider;
import com.fantasyoverlay.tv.model.Alert;
import com.fantasyoverlay.tv.model.PlayerInfo;
import com.fantasyoverlay.tv.settings.AppSettings;

import java.util.ArrayDeque;
import java.util.List;

/**
 * Shows alerts one at a time. Points and big-play cards stack beside the scorebug; touchdowns
 * get a centred banner at the bottom of the screen. Main thread only.
 */
final class AlertPresenter {
    private static final String TAG = "AlertPresenter";
    private static final int MAX_QUEUED = 30;
    private static final int EDGE_MARGIN_DP = 16;
    private static final int BANNER_BOTTOM_MARGIN_DP = 40;
    private static final int CARD_WIDTH_DP = 300;
    private static final int CARD_AVATAR_DP = 40;
    private static final int BANNER_NAME_MAX_DP = 560;
    private static final int CARD_SLIDE_DP = 40;
    private static final int BANNER_RISE_DP = 85;
    private static final float TITLE_LETTER_SPACING = 0.1f;
    private static final float BANNER_LETTER_SPACING = 0.16f;
    private static final long REDUCED_ANIMATION_MS = 150;
    private static final long TOUCHDOWN_ANIMATION_MS = 500;
    private static final long NORMAL_ANIMATION_MS = 320;

    private final Context context;
    private final WindowManager windows;
    private final ImageLoader images;
    private final LeagueProvider provider;
    private final AppSettings settings;
    private final ScoreboardPanel anchor;
    private final Handler ui;
    private final float scale;
    private final ArrayDeque<Alert> queue = new ArrayDeque<>();
    private View showing;
    private boolean stopped;

    AlertPresenter(Context context, WindowManager windows, ImageLoader images, LeagueProvider provider,
                   AppSettings settings, ScoreboardPanel anchor, Handler ui) {
        this.context = context;
        this.windows = windows;
        this.images = images;
        this.provider = provider;
        this.settings = settings;
        this.anchor = anchor;
        this.ui = ui;
        this.scale = settings.widthPercent() / 100f;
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
        boolean banner = alert.kind == Alert.Kind.TOUCHDOWN;
        View view = banner ? buildBanner(alert) : buildCard(alert);
        WindowManager.LayoutParams params = banner ? bannerParams() : cardParams();
        try {
            windows.addView(view, params);
        } catch (RuntimeException e) {
            Log.e(TAG, "Could not show alert", e);
            showNext();
            return;
        }
        showing = view;
        if (banner) {
            animateIn(view, 0, Ui.dp(context, BANNER_RISE_DP), TOUCHDOWN_ANIMATION_MS);
        } else {
            int slide = Ui.dp(context, CARD_SLIDE_DP);
            animateIn(view, anchor.isOnLeft() ? -slide : slide, 0, NORMAL_ANIMATION_MS);
        }
        ui.postDelayed(() -> {
            if (showing == view) {
                removeQuietly(view);
                showing = null;
            }
            showNext();
        }, settings.alertSeconds() * 1000L);
    }

    private WindowManager.LayoutParams cardParams() {
        WindowManager.LayoutParams params = Ui.overlayParams(
                Math.min(px(CARD_WIDTH_DP), ScoreboardPanel.maxWidthPx(context)));
        params.gravity = anchor.cornerGravity();
        params.x = Ui.dp(context, EDGE_MARGIN_DP);
        params.y = anchor.stackOffsetPx();
        return params;
    }

    private WindowManager.LayoutParams bannerParams() {
        WindowManager.LayoutParams params = Ui.overlayParams(WindowManager.LayoutParams.WRAP_CONTENT);
        params.gravity = Gravity.BOTTOM | Gravity.CENTER_HORIZONTAL;
        params.y = Ui.dp(context, BANNER_BOTTOM_MARGIN_DP);
        return params;
    }

    /** Points and big plays: avatar, what happened, who, and the change on the right. */
    private View buildCard(Alert alert) {
        int accent = Ui.color(context, alert.kind == Alert.Kind.POINTS
                ? R.color.alert_points_accent : R.color.alert_big_play_accent);
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(px(14), px(10), px(14), px(10));
        row.setBackground(Ui.box(context, Ui.color(context, R.color.alert_surface), 12));

        Avatar avatar = new Avatar(context, px(CARD_AVATAR_DP), 14 * scale,
                Ui.color(context, R.color.alert_avatar_fill), accent);
        avatar.show(alert.playerName, photoUrl(alert), images, PlayerInfo.isTeamDefenseId(alert.playerId));
        row.addView(avatar.view());

        LinearLayout labels = new LinearLayout(context);
        labels.setOrientation(LinearLayout.VERTICAL);
        TextView title = Ui.text(context, context.getString(titleFor(alert.kind)), 11 * scale, accent, true);
        title.setLetterSpacing(TITLE_LETTER_SPACING);
        labels.addView(title);
        TextView name = Ui.text(context, alert.playerName, 17 * scale, Ui.color(context, R.color.overlay_text), true);
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.END);
        name.setPadding(0, px(2), 0, px(2));
        labels.addView(name);
        labels.addView(Ui.text(context, cardDetail(alert), 12 * scale, Ui.color(context, R.color.overlay_label), false));
        LinearLayout.LayoutParams labelParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        labelParams.leftMargin = px(12);
        row.addView(labels, labelParams);

        String value = cardValue(alert);
        if (!value.isEmpty()) {
            TextView valueView = Ui.text(context, value, 22 * scale, accent, true);
            LinearLayout.LayoutParams valueParams = new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
            valueParams.leftMargin = px(12);
            row.addView(valueView, valueParams);
        }
        return row;
    }

    /** Touchdowns: a centred banner with a gold border. */
    private View buildBanner(Alert alert) {
        int accent = Ui.color(context, R.color.alert_touchdown_accent);
        LinearLayout box = new LinearLayout(context);
        box.setOrientation(LinearLayout.VERTICAL);
        box.setGravity(Gravity.CENTER_HORIZONTAL);
        box.setPadding(px(36), px(18), px(36), px(18));
        box.setBackground(Ui.outlined(context, Ui.color(context, R.color.alert_surface), 16, accent, 2));

        TextView title = Ui.text(context, context.getString(R.string.alert_touchdown), 14 * scale, accent, true);
        title.setLetterSpacing(BANNER_LETTER_SPACING);
        box.addView(title);
        TextView name = Ui.text(context, alert.playerName, 34 * scale, Ui.color(context, R.color.overlay_text), true);
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.END);
        name.setMaxWidth(px(BANNER_NAME_MAX_DP));
        name.setPadding(0, px(6), 0, px(6));
        box.addView(name);
        box.addView(Ui.text(context, playDetail(alert), 15 * scale, Ui.color(context, R.color.overlay_text_muted), false));
        return box;
    }

    private String photoUrl(Alert alert) {
        return alert.playerId.isEmpty() ? "" : provider.playerPhotoUrl(alert.playerId);
    }

    /** The big number on the right of a card: points gained, or yards on a play. */
    private String cardValue(Alert alert) {
        if (alert.preview) {
            return "";
        }
        if (alert.kind == Alert.Kind.POINTS) {
            return context.getString(R.string.alert_points_delta, alert.pointsDelta);
        }
        return alert.yards > 0 ? context.getString(R.string.alert_yards_value, alert.yards) : "";
    }

    private String cardDetail(Alert alert) {
        if (!alert.preview && alert.kind == Alert.Kind.POINTS) {
            return context.getString(R.string.alert_points_total, alert.pointsTotal);
        }
        return playDetail(alert);
    }

    private String playDetail(Alert alert) {
        if (alert.preview) {
            return context.getString(R.string.alert_preview_detail);
        }
        return alert.yards > 0
                ? context.getString(R.string.alert_yards_detail, alert.yards)
                : context.getString(R.string.alert_scoring_play);
    }

    private void animateIn(View view, float fromX, float fromY, long normalMs) {
        AppSettings.Animation animation = settings.animation();
        if (animation == AppSettings.Animation.OFF) {
            return;
        }
        view.setAlpha(0f);
        if (animation == AppSettings.Animation.NORMAL) {
            view.setTranslationX(fromX);
            view.setTranslationY(fromY);
        }
        long duration = animation == AppSettings.Animation.REDUCED ? REDUCED_ANIMATION_MS : normalMs;
        view.animate().translationX(0f).translationY(0f).alpha(1f).setDuration(duration)
                .setInterpolator(new DecelerateInterpolator()).start();
    }

    private int px(float dp) {
        return Ui.dp(context, dp * scale);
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

    private void removeQuietly(View view) {
        try {
            windows.removeView(view);
        } catch (RuntimeException e) {
            Log.w(TAG, "Alert already removed", e);
        }
    }
}
