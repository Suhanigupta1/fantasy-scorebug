package com.fantasyoverlay.tv.overlay;

import android.content.Context;
import android.view.Gravity;
import android.view.View;
import android.widget.FrameLayout;
import android.widget.ImageView;
import android.widget.LinearLayout;
import android.widget.TextView;

/** A round portrait that shows the name's initials until, or unless, a photo loads over them. */
final class Avatar {
    /** A logo keeps one eighth of the circle's width clear on each side, so it isn't clipped. */
    private static final int LOGO_INSET_FRACTION = 8;

    private final FrameLayout root;
    private final TextView initials;
    private final ImageView photo;

    Avatar(Context context, int sizePx, float textSp, int fill, int textColor) {
        root = new FrameLayout(context);
        root.setBackground(Ui.oval(fill));
        root.setClipToOutline(true);
        root.setLayoutParams(new LinearLayout.LayoutParams(sizePx, sizePx));

        initials = Ui.text(context, "", textSp, textColor, true);
        initials.setGravity(Gravity.CENTER);
        root.addView(initials, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));

        photo = new ImageView(context);
        photo.setScaleType(ImageView.ScaleType.CENTER_CROP);
        root.addView(photo, new FrameLayout.LayoutParams(
                FrameLayout.LayoutParams.MATCH_PARENT, FrameLayout.LayoutParams.MATCH_PARENT));
    }

    View view() {
        return root;
    }

    /** Clears the old photo first; a memory-cached photo then replaces the initials in the same frame. */
    void show(String name, String photoUrl, ImageLoader images) {
        show(name, photoUrl, images, false);
    }

    /**
     * @param logo true for a team logo, which is fitted inside the circle with a margin rather
     *             than cropped to fill it like a headshot
     */
    void show(String name, String photoUrl, ImageLoader images, boolean logo) {
        initials.setText(Initials.of(name));
        photo.setScaleType(logo ? ImageView.ScaleType.FIT_CENTER : ImageView.ScaleType.CENTER_CROP);
        int inset = logo ? root.getLayoutParams().width / LOGO_INSET_FRACTION : 0;
        photo.setPadding(inset, inset, inset, inset);
        photo.setImageDrawable(null);
        images.load(photo, photoUrl);
    }
}
