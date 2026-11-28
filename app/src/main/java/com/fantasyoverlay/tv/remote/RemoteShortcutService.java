package com.fantasyoverlay.tv.remote;

import android.accessibilityservice.AccessibilityService;
import android.view.KeyEvent;
import android.view.accessibility.AccessibilityEvent;
import android.widget.Toast;

import com.fantasyoverlay.tv.R;
import com.fantasyoverlay.tv.overlay.OverlayService;
import com.fantasyoverlay.tv.settings.AppSettings;
import com.fantasyoverlay.tv.settings.AppSettings.Shortcut;

/**
 * Optional accessibility service that turns one or two remote buttons into scorebug
 * shortcuts. It only reacts to the buttons the user assigned; every other key passes
 * straight through, and nothing is logged or stored except the assigned key codes.
 */
public class RemoteShortcutService extends AccessibilityService {

    @Override
    public void onAccessibilityEvent(AccessibilityEvent event) {
        // Key events only; window events are not used.
    }

    @Override
    public void onInterrupt() {
        // Nothing to interrupt.
    }

    @Override
    protected boolean onKeyEvent(KeyEvent event) {
        AppSettings settings = new AppSettings(this);
        int keyCode = event.getKeyCode();
        if (event.getAction() != KeyEvent.ACTION_DOWN || event.getRepeatCount() != 0) {
            // Swallow the matching key-up so the assigned button doesn't also do its normal job.
            return settings.shortcutFor(keyCode) != null;
        }
        Shortcut learning = settings.learningShortcut(System.currentTimeMillis());
        if (learning != null) {
            return learn(settings, learning, keyCode);
        }
        Shortcut shortcut = settings.shortcutFor(keyCode);
        if (shortcut == null) {
            return false;
        }
        String action = shortcut == Shortcut.TOGGLE_OVERLAY
                ? OverlayService.ACTION_TOGGLE_OVERLAY
                : OverlayService.ACTION_TOGGLE_STARTERS;
        startService(OverlayService.intent(this, action));
        return true;
    }

    private boolean learn(AppSettings settings, Shortcut learning, int keyCode) {
        if (isReservedForNavigation(keyCode)) {
            toast(getString(R.string.toast_choose_other_button));
            return false;
        }
        Shortcut existing = settings.shortcutFor(keyCode);
        if (existing != null && existing != learning) {
            settings.stopLearning();
            toast(getString(R.string.toast_already_assigned));
            return true;
        }
        settings.setShortcutKey(learning, keyCode);
        toast(getString(R.string.toast_shortcut_saved, KeyEvent.keyCodeToString(keyCode)));
        return true;
    }

    /** Never capture keys needed to navigate the TV. */
    static boolean isReservedForNavigation(int keyCode) {
        switch (keyCode) {
            case KeyEvent.KEYCODE_BACK:
            case KeyEvent.KEYCODE_HOME:
            case KeyEvent.KEYCODE_DPAD_CENTER:
            case KeyEvent.KEYCODE_DPAD_UP:
            case KeyEvent.KEYCODE_DPAD_DOWN:
            case KeyEvent.KEYCODE_DPAD_LEFT:
            case KeyEvent.KEYCODE_DPAD_RIGHT:
            case KeyEvent.KEYCODE_ENTER:
            case KeyEvent.KEYCODE_MENU:
                return true;
            default:
                return false;
        }
    }

    private void toast(String message) {
        Toast.makeText(this, message, Toast.LENGTH_LONG).show();
    }
}
