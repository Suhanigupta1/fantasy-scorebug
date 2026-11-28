package com.fantasyoverlay.tv.overlay;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.fantasyoverlay.tv.R;
import com.fantasyoverlay.tv.league.LeagueProvider;
import com.fantasyoverlay.tv.model.MatchupSnapshot;
import com.fantasyoverlay.tv.model.StarterLine;
import com.fantasyoverlay.tv.settings.AppSettings;

import java.util.Locale;

/** The always-on scorebug: league and week, both teams, the score, and your starters. */
final class ScoreboardPanel {
    private static final String CACHE_PREFS = "cache";
    private static final int AVATAR_DP = 32;
    private static final int STARTER_PORTRAIT_DP = 27;
    private static final int STARTER_ROW_DP = 31;
    private static final int STARTER_POINTS_DP = 43;
    private static final int EDGE_MARGIN_DP = 16;
    private static final long SCORE_FADE_MS = 400;
    private static final float SCORE_FADE_FROM = 0.55f;
    private static final int MAX_SCREEN_FRACTION = 3;

    private final Context context;
    private final ImageLoader images;
    private final LeagueProvider provider;
    private final LinearLayout root;
    private final TextView title;
    private final TextView left;
    private final TextView right;
    private final TextView score;
    private final TextView status;
    private final ImageView avatarLeft;
    private final ImageView avatarRight;
    private final LinearLayout starters;

    ScoreboardPanel(Context context, ImageLoader images, LeagueProvider provider) {
        this.context = context;
        this.images = images;
        this.provider = provider;
        int padH = Ui.dp(context, 10);
        int padV = Ui.dp(context, 8);
        int text = Ui.color(context, R.color.panel_text);

        root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setPadding(padH, padV, padH, padV);
        root.setBackground(Ui.rounded(context, Ui.color(context, R.color.panel_gradient_start),
                Ui.color(context, R.color.panel_gradient_end), Ui.color(context, R.color.panel_border)));

        title = Ui.text(context, context.getString(R.string.app_name).toUpperCase(Locale.US), 11,
                Ui.color(context, R.color.panel_title), true);
        root.addView(title);

        avatarLeft = portrait(AVATAR_DP);
        avatarRight = portrait(AVATAR_DP);
        left = teamLabel(context.getString(R.string.overlay_connecting), text);
        right = teamLabel(context.getString(R.string.overlay_provider), text);
        LinearLayout teams = new LinearLayout(context);
        teams.setGravity(Gravity.CENTER);
        teams.addView(column(avatarLeft, left), new LinearLayout.LayoutParams(0, -2, 1f));
        teams.addView(column(avatarRight, right), new LinearLayout.LayoutParams(0, -2, 1f));
        root.addView(teams);

        score = Ui.text(context, "--.--  -  --.--", 18, text, true);
        score.setGravity(Gravity.CENTER);
        root.addView(score);

        status = Ui.text(context, context.getString(R.string.overlay_connecting), 9,
                Ui.color(context, R.color.panel_status), false);
        root.addView(status);

        starters = new LinearLayout(context);
        starters.setOrientation(LinearLayout.VERTICAL);
        root.addView(starters);
        restoreLastScore();
    }

    View view() {
        return root;
    }

    WindowManager.LayoutParams layoutParams(AppSettings settings) {
        int wanted = Ui.dp(context, settings.panelWidthDp() * settings.widthPercent() / 100f);
        int maxWidth = context.getResources().getDisplayMetrics().widthPixels / MAX_SCREEN_FRACTION;
        WindowManager.LayoutParams params = Ui.overlayParams(Math.min(wanted, maxWidth));
        params.gravity = gravityFor(settings.corner());
        params.x = Ui.dp(context, EDGE_MARGIN_DP);
        params.y = Ui.dp(context, EDGE_MARGIN_DP);
        return params;
    }

    void render(MatchupSnapshot snapshot, String updatedAt, boolean animate) {
        String scoreText = snapshot.isBye()
                ? String.format(Locale.US, "%.2f   -   --", snapshot.mine.points)
                : String.format(Locale.US, "%.2f   -   %.2f", snapshot.mine.points, snapshot.opponent.points);
        title.setText(context.getString(R.string.overlay_title,
                snapshot.leagueName.toUpperCase(Locale.US), snapshot.week));
        left.setText(snapshot.mine.teamName);
        right.setText(snapshot.isBye() ? context.getString(R.string.overlay_bye) : snapshot.opponent.teamName);
        loadAvatar(avatarLeft, snapshot.mine.avatarUrl);
        loadAvatar(avatarRight, snapshot.isBye() ? "" : snapshot.opponent.avatarUrl);
        if (animate && !scoreText.contentEquals(score.getText())) {
            score.animate().cancel();
            score.setAlpha(SCORE_FADE_FROM);
            score.animate().alpha(1f).setDuration(SCORE_FADE_MS).start();
        }
        score.setText(scoreText);
        status.setText(context.getString(R.string.overlay_updated, updatedAt));
        renderStarters(snapshot);
        saveLastScore();
    }

    void showStatus(int messageRes) {
        status.setText(messageRes);
    }

    void setHidden(boolean hidden) {
        root.setVisibility(hidden ? View.GONE : View.VISIBLE);
    }

    void setStartersVisible(boolean visible) {
        starters.setVisibility(visible ? View.VISIBLE : View.GONE);
    }

    private void renderStarters(MatchupSnapshot snapshot) {
        starters.removeAllViews();
        TextView header = Ui.text(context, context.getString(R.string.overlay_starters), 11,
                Ui.color(context, R.color.panel_starters_header), true);
        header.setPadding(0, Ui.dp(context, 6), 0, Ui.dp(context, 4));
        starters.addView(header);
        int text = Ui.color(context, R.color.panel_text);
        for (StarterLine line : snapshot.mine.starters) {
            LinearLayout row = new LinearLayout(context);
            row.setGravity(Gravity.CENTER_VERTICAL);
            ImageView photo = portrait(STARTER_PORTRAIT_DP);
            row.addView(photo);

            String name = line.isEmptySlot() ? context.getString(R.string.overlay_empty_slot) : line.player.fullName;
            TextView nameView = Ui.text(context, name, 12, text, true);
            nameView.setSingleLine(true);
            nameView.setEllipsize(TextUtils.TruncateAt.END);
            LinearLayout.LayoutParams nameParams = new LinearLayout.LayoutParams(0, -2, 1f);
            nameParams.leftMargin = Ui.dp(context, 5);
            row.addView(nameView, nameParams);

            String points = line.points == null ? "--" : String.format(Locale.US, "%.2f", line.points);
            TextView pointsView = Ui.text(context, points, 12, text, true);
            pointsView.setGravity(Gravity.END);
            row.addView(pointsView, new LinearLayout.LayoutParams(Ui.dp(context, STARTER_POINTS_DP), -2));
            starters.addView(row, new LinearLayout.LayoutParams(-1, Ui.dp(context, STARTER_ROW_DP)));

            if (!line.isEmptySlot()) {
                images.load(photo, provider.playerPhotoUrl(line.player.id));
            }
        }
    }

    /** Placeholder first; a memory-cached image then replaces it in the same frame. */
    private void loadAvatar(ImageView view, String url) {
        view.setImageResource(android.R.drawable.ic_menu_myplaces);
        images.load(view, url);
    }

    private ImageView portrait(int sizeDp) {
        ImageView view = new ImageView(context);
        view.setScaleType(ImageView.ScaleType.CENTER_CROP);
        view.setBackground(Ui.rounded(context, Ui.color(context, R.color.portrait_fill),
                Ui.color(context, R.color.portrait_fill), Ui.color(context, R.color.portrait_border)));
        view.setImageResource(android.R.drawable.ic_menu_myplaces);
        view.setClipToOutline(true);
        view.setLayoutParams(new LinearLayout.LayoutParams(Ui.dp(context, sizeDp), Ui.dp(context, sizeDp)));
        return view;
    }

    private TextView teamLabel(String value, int color) {
        TextView view = Ui.text(context, value, 11, color, true);
        view.setGravity(Gravity.CENTER);
        view.setSingleLine(true);
        view.setEllipsize(TextUtils.TruncateAt.END);
        return view;
    }

    private LinearLayout column(View top, View bottom) {
        LinearLayout column = new LinearLayout(context);
        column.setOrientation(LinearLayout.VERTICAL);
        column.setGravity(Gravity.CENTER);
        column.addView(top);
        column.addView(bottom);
        return column;
    }

    /** Corners are physical screen positions, so LEFT/RIGHT are deliberate (not START/END). */
    @SuppressLint("RtlHardcoded")
    private static int gravityFor(AppSettings.Corner corner) {
        switch (corner) {
            case TOP_RIGHT:
                return Gravity.TOP | Gravity.RIGHT;
            case BOTTOM_LEFT:
                return Gravity.BOTTOM | Gravity.LEFT;
            case BOTTOM_RIGHT:
                return Gravity.BOTTOM | Gravity.RIGHT;
            case TOP_LEFT:
            default:
                return Gravity.TOP | Gravity.LEFT;
        }
    }

    /** Shows the last known score immediately, before the first network refresh. */
    private void restoreLastScore() {
        SharedPreferences cache = context.getSharedPreferences(CACHE_PREFS, Context.MODE_PRIVATE);
        if (cache.contains("score")) {
            title.setText(cache.getString("title", title.getText().toString()));
            left.setText(cache.getString("left", ""));
            right.setText(cache.getString("right", ""));
            score.setText(cache.getString("score", ""));
            status.setText(R.string.overlay_offline);
        }
    }

    private void saveLastScore() {
        context.getSharedPreferences(CACHE_PREFS, Context.MODE_PRIVATE).edit()
                .putString("title", title.getText().toString())
                .putString("left", left.getText().toString())
                .putString("right", right.getText().toString())
                .putString("score", score.getText().toString())
                .apply();
    }
}
