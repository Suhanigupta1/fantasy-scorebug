package com.fantasyoverlay.tv.overlay;

import android.annotation.SuppressLint;
import android.content.Context;
import android.content.SharedPreferences;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.WindowManager;
import android.widget.LinearLayout;
import android.widget.TextView;

import com.fantasyoverlay.tv.R;
import com.fantasyoverlay.tv.league.LeagueProvider;
import com.fantasyoverlay.tv.model.MatchupSnapshot;
import com.fantasyoverlay.tv.model.PlayerInfo;
import com.fantasyoverlay.tv.model.StarterLine;
import com.fantasyoverlay.tv.settings.AppSettings;

import java.util.List;
import java.util.Locale;

/**
 * The always-on scorebug: a pill with both avatars, the score and the week, plus an optional
 * card listing your starters. The leading score is highlighted; the trailing one is muted.
 */
final class ScoreboardPanel {
    private static final String CACHE_PREFS = "cache";
    private static final String KEY_MINE_SCORE = "chip_mine_score";
    private static final String KEY_OPP_SCORE = "chip_opp_score";
    private static final String KEY_MINE_NAME = "chip_mine_name";
    private static final String KEY_OPP_NAME = "chip_opp_name";
    private static final int EDGE_MARGIN_DP = 16;
    private static final int STACK_GAP_DP = 8;
    private static final int AVATAR_DP = 30;
    private static final int CHIP_GAP_DP = 12;
    private static final int CARD_RADIUS_DP = 12;
    private static final int STARTER_PHOTO_DP = 26;
    private static final int TAG_WIDTH_DP = 30;
    private static final int TEAM_WIDTH_DP = 32;
    private static final int POINTS_WIDTH_DP = 44;
    private static final float SCORE_SP = 24f;
    private static final float LETTER_SPACING = 0.08f;
    private static final int MAX_SCREEN_FRACTION = 3;
    private static final long SCORE_FADE_MS = 400;
    private static final float SCORE_FADE_FROM = 0.55f;

    private final Context context;
    private final ImageLoader images;
    private final LeagueProvider provider;
    private final AppSettings.Corner corner;
    private final float scale;
    private final int accent;
    private final int text;
    private final int muted;
    private final int label;
    private final LinearLayout root;
    private final Avatar avatarMine;
    private final Avatar avatarOpp;
    private final TextView scoreMine;
    private final TextView scoreOpp;
    private final TextView tail;
    private final LinearLayout starters;
    private boolean startersWanted = true;
    private String mineName = "";
    private String oppName = "";

    ScoreboardPanel(Context context, ImageLoader images, LeagueProvider provider, AppSettings settings) {
        this.context = context;
        this.images = images;
        this.provider = provider;
        this.corner = settings.corner();
        this.scale = settings.widthPercent() / 100f;
        accent = Ui.color(context, R.color.overlay_accent);
        text = Ui.color(context, R.color.overlay_text);
        muted = Ui.color(context, R.color.overlay_text_muted);
        label = Ui.color(context, R.color.overlay_label);

        avatarMine = new Avatar(context, px(AVATAR_DP), 12 * scale, accent,
                Ui.color(context, R.color.overlay_on_accent));
        avatarOpp = new Avatar(context, px(AVATAR_DP), 12 * scale,
                Ui.color(context, R.color.overlay_opponent_avatar), text);
        scoreMine = Ui.text(context, "--.--", SCORE_SP * scale, text, true);
        scoreOpp = Ui.text(context, "--.--", SCORE_SP * scale, text, true);
        tail = Ui.text(context, context.getString(R.string.overlay_connecting), 12 * scale, label, false);
        tail.setLetterSpacing(LETTER_SPACING);

        starters = new LinearLayout(context);
        starters.setOrientation(LinearLayout.VERTICAL);
        starters.setBackground(Ui.box(context, Ui.color(context, R.color.overlay_surface), CARD_RADIUS_DP));
        starters.setPadding(px(12), px(8), px(12), px(8));
        starters.setVisibility(View.GONE);

        root = new LinearLayout(context);
        root.setOrientation(LinearLayout.VERTICAL);
        root.setGravity(horizontalSide(corner));
        LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
                Math.min(px(settings.panelWidthDp()), maxWidthPx(context)), LinearLayout.LayoutParams.WRAP_CONTENT);
        // The chip sizes itself (a vertical LinearLayout would otherwise stretch it to the card's width).
        LinearLayout.LayoutParams chipParams = new LinearLayout.LayoutParams(
                LinearLayout.LayoutParams.WRAP_CONTENT, LinearLayout.LayoutParams.WRAP_CONTENT);
        // The chip hugs the screen edge; the starters card sits on the side facing the middle.
        if (isBottom(corner)) {
            cardParams.bottomMargin = px(STACK_GAP_DP);
            root.addView(starters, cardParams);
            root.addView(buildChip(), chipParams);
        } else {
            cardParams.topMargin = px(STACK_GAP_DP);
            root.addView(buildChip(), chipParams);
            root.addView(starters, cardParams);
        }
        restoreLastScore();
    }

    View view() {
        return root;
    }

    WindowManager.LayoutParams layoutParams() {
        WindowManager.LayoutParams params = Ui.overlayParams(WindowManager.LayoutParams.WRAP_CONTENT);
        params.gravity = cornerGravity();
        params.x = Ui.dp(context, EDGE_MARGIN_DP);
        params.y = Ui.dp(context, EDGE_MARGIN_DP);
        return params;
    }

    /** The screen corner the scorebug is pinned to, as window gravity. */
    int cornerGravity() {
        return gravityFor(corner);
    }

    /** Distance from the corner's edges to just past the scorebug, so alert cards stack beside it. */
    int stackOffsetPx() {
        int edge = Ui.dp(context, EDGE_MARGIN_DP);
        if (root.getVisibility() != View.VISIBLE) {
            return edge;
        }
        // Measure now: a render posted in the same frame may have resized the starters card.
        int unbounded = View.MeasureSpec.makeMeasureSpec(0, View.MeasureSpec.UNSPECIFIED);
        root.measure(unbounded, unbounded);
        return edge + root.getMeasuredHeight() + px(STACK_GAP_DP);
    }

    boolean isOnLeft() {
        return corner == AppSettings.Corner.TOP_LEFT || corner == AppSettings.Corner.BOTTOM_LEFT;
    }

    void render(MatchupSnapshot snapshot, boolean animate) {
        boolean bye = snapshot.isBye();
        double mine = snapshot.mine.points;
        double opp = bye ? 0 : snapshot.opponent.points;
        mineName = snapshot.mine.teamName;
        oppName = bye ? "" : snapshot.opponent.teamName;

        setScore(scoreMine, format(mine), bye ? text : leaderColor(mine, opp, accent), animate);
        setScore(scoreOpp, bye ? context.getString(R.string.overlay_bye) : format(opp),
                bye ? muted : leaderColor(opp, mine, text), animate);
        avatarMine.show(mineName, snapshot.mine.avatarUrl, images);
        avatarOpp.view().setVisibility(bye ? View.GONE : View.VISIBLE);
        if (!bye) {
            avatarOpp.show(oppName, snapshot.opponent.avatarUrl, images);
        }
        tail.setText(context.getString(R.string.overlay_week, snapshot.week));
        renderStarters(snapshot.mine.starters);
        saveLastScore();
    }

    void showStatus(int messageRes) {
        tail.setText(messageRes);
    }

    void setHidden(boolean hidden) {
        root.setVisibility(hidden ? View.GONE : View.VISIBLE);
    }

    void setStartersVisible(boolean visible) {
        startersWanted = visible;
        updateStartersVisibility();
    }

    private View buildChip() {
        LinearLayout chip = new LinearLayout(context);
        chip.setGravity(Gravity.CENTER_VERTICAL);
        chip.setBackground(Ui.box(context, Ui.color(context, R.color.overlay_surface), Ui.PILL_RADIUS_DP));
        chip.setPadding(px(8), px(8), px(18), px(8));
        int gap = px(CHIP_GAP_DP);
        TextView dash = Ui.text(context, "–", 14 * scale, Ui.color(context, R.color.overlay_separator), false);
        Ui.addSpaced(chip, avatarMine.view(), gap);
        Ui.addSpaced(chip, scoreMine, gap);
        Ui.addSpaced(chip, dash, gap);
        Ui.addSpaced(chip, scoreOpp, gap);
        Ui.addSpaced(chip, avatarOpp.view(), gap);
        Ui.addSpaced(chip, tail, gap);
        return chip;
    }

    /** Brighter colour for whoever is ahead; both stay bright on a tie. */
    private int leaderColor(double self, double other, int leadingColor) {
        if (self > other) {
            return leadingColor;
        }
        return self < other ? muted : text;
    }

    private void setScore(TextView view, String value, int color, boolean animate) {
        view.setTextColor(color);
        if (animate && !value.contentEquals(view.getText())) {
            view.animate().cancel();
            view.setAlpha(SCORE_FADE_FROM);
            view.animate().alpha(1f).setDuration(SCORE_FADE_MS).start();
        }
        view.setText(value);
    }

    private void renderStarters(List<StarterLine> lines) {
        starters.removeAllViews();
        for (StarterLine line : lines) {
            starters.addView(starterRow(line), new LinearLayout.LayoutParams(
                    LinearLayout.LayoutParams.MATCH_PARENT, LinearLayout.LayoutParams.WRAP_CONTENT));
        }
        updateStartersVisibility();
    }

    private View starterRow(StarterLine line) {
        boolean empty = line.isEmptySlot();
        String position = empty ? "" : line.player.position.toUpperCase(Locale.US);
        LinearLayout row = new LinearLayout(context);
        row.setGravity(Gravity.CENTER_VERTICAL);
        row.setPadding(0, px(2), 0, px(2));

        Avatar photo = new Avatar(context, px(STARTER_PHOTO_DP), 10 * scale,
                Ui.color(context, R.color.overlay_photo_fill), label);
        if (empty) {
            photo.show("", "", images);
        } else {
            photo.show(line.player.fullName, provider.playerPhotoUrl(line.player.id), images,
                    PlayerInfo.isTeamDefenseId(line.player.id));
        }
        row.addView(photo.view());

        int[] tagColors = positionColors(position);
        TextView tag = Ui.text(context, position.isEmpty()
                ? context.getString(R.string.overlay_no_position) : position, 10 * scale, tagColors[1], true);
        tag.setGravity(Gravity.CENTER);
        tag.setPadding(0, px(2), 0, px(2));
        tag.setBackground(Ui.box(context, tagColors[0], 3));
        LinearLayout.LayoutParams tagParams = new LinearLayout.LayoutParams(px(TAG_WIDTH_DP),
                LinearLayout.LayoutParams.WRAP_CONTENT);
        tagParams.leftMargin = px(8);
        row.addView(tag, tagParams);

        TextView name = Ui.text(context, empty ? context.getString(R.string.overlay_empty_slot)
                : line.player.fullName, 14 * scale, empty ? label : text, false);
        name.setSingleLine(true);
        name.setEllipsize(TextUtils.TruncateAt.END);
        LinearLayout.LayoutParams nameParams = new LinearLayout.LayoutParams(0, LinearLayout.LayoutParams.WRAP_CONTENT, 1f);
        nameParams.leftMargin = px(8);
        row.addView(name, nameParams);

        TextView team = Ui.text(context, empty ? "" : line.player.team, 11 * scale, label, false);
        LinearLayout.LayoutParams teamParams = new LinearLayout.LayoutParams(px(TEAM_WIDTH_DP),
                LinearLayout.LayoutParams.WRAP_CONTENT);
        teamParams.leftMargin = px(6);
        row.addView(team, teamParams);

        String points = line.points == null ? "--" : format(line.points);
        TextView pointsView = Ui.text(context, points, 14 * scale, text, true);
        pointsView.setGravity(Gravity.END);
        row.addView(pointsView, new LinearLayout.LayoutParams(px(POINTS_WIDTH_DP), LinearLayout.LayoutParams.WRAP_CONTENT));
        return row;
    }

    /** {fill, text} for a position tag. */
    private int[] positionColors(String position) {
        switch (position) {
            case "QB":
                return colors(R.color.position_qb_fill, R.color.position_qb_text);
            case "RB":
                return colors(R.color.position_rb_fill, R.color.position_rb_text);
            case "WR":
                return colors(R.color.position_wr_fill, R.color.position_wr_text);
            case "TE":
                return colors(R.color.position_te_fill, R.color.position_te_text);
            default:
                return colors(R.color.position_other_fill, R.color.position_other_text);
        }
    }

    private int[] colors(int fillRes, int textRes) {
        return new int[] {Ui.color(context, fillRes), Ui.color(context, textRes)};
    }

    private void updateStartersVisibility() {
        boolean show = startersWanted && starters.getChildCount() > 0;
        starters.setVisibility(show ? View.VISIBLE : View.GONE);
    }

    private int px(float dp) {
        return Ui.dp(context, dp * scale);
    }

    /** Nothing the overlay draws beside the scorebug may be wider than a third of the screen. */
    static int maxWidthPx(Context context) {
        return context.getResources().getDisplayMetrics().widthPixels / MAX_SCREEN_FRACTION;
    }

    private static String format(double points) {
        return String.format(Locale.US, "%.2f", points);
    }

    private static boolean isBottom(AppSettings.Corner corner) {
        return corner == AppSettings.Corner.BOTTOM_LEFT || corner == AppSettings.Corner.BOTTOM_RIGHT;
    }

    /** Corners are physical screen positions, so LEFT/RIGHT are deliberate (not START/END). */
    @SuppressLint("RtlHardcoded")
    private static int horizontalSide(AppSettings.Corner corner) {
        return corner == AppSettings.Corner.TOP_RIGHT || corner == AppSettings.Corner.BOTTOM_RIGHT
                ? Gravity.RIGHT : Gravity.LEFT;
    }

    private static int gravityFor(AppSettings.Corner corner) {
        return (isBottom(corner) ? Gravity.BOTTOM : Gravity.TOP) | horizontalSide(corner);
    }

    /** Shows the last known score immediately, before the first network refresh. */
    private void restoreLastScore() {
        SharedPreferences cache = context.getSharedPreferences(CACHE_PREFS, Context.MODE_PRIVATE);
        if (!cache.contains(KEY_MINE_SCORE)) {
            return;
        }
        mineName = cache.getString(KEY_MINE_NAME, "");
        oppName = cache.getString(KEY_OPP_NAME, "");
        scoreMine.setText(cache.getString(KEY_MINE_SCORE, ""));
        scoreOpp.setText(cache.getString(KEY_OPP_SCORE, ""));
        avatarMine.show(mineName, "", images);
        avatarOpp.view().setVisibility(oppName.isEmpty() ? View.GONE : View.VISIBLE);
        avatarOpp.show(oppName, "", images);
        tail.setText(R.string.overlay_offline);
    }

    private void saveLastScore() {
        context.getSharedPreferences(CACHE_PREFS, Context.MODE_PRIVATE).edit()
                .putString(KEY_MINE_SCORE, scoreMine.getText().toString())
                .putString(KEY_OPP_SCORE, scoreOpp.getText().toString())
                .putString(KEY_MINE_NAME, mineName)
                .putString(KEY_OPP_NAME, oppName)
                .apply();
    }
}
