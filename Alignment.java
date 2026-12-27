package dev.jiggs.fold;

import android.content.Context;
import android.content.SharedPreferences;
import android.graphics.Rect;
import android.preference.*;
import android.text.InputType;
import android.view.View;
import app.morphe.extension.shared.Utils;

@SuppressWarnings("deprecation")
public final class Alignment {
    private static final int[] location = new int[2];
    private static SharedPreferences prefs;
    private static final String ENABLE = "fold_auto";
    private static final String OFFSET = "fold_calibration";

    private static SharedPreferences preferences() {
        if (prefs == null) prefs = Utils.getContext().getSharedPreferences("fold_alignment", Context.MODE_PRIVATE);
        return prefs;
    }

    public static void settings(PreferenceGroup root) {
        Preference alignment = root.findPreference("morphe_fullscreen_video_alignment");
        if (alignment == null || root.findPreference(ENABLE) != null) return;
        PreferenceGroup parent = alignment.getParent();
        if (parent == null) return;
        Context c = alignment.getContext();
        SharedPreferences store = preferences();
        SwitchPreference toggle = new SwitchPreference(c);
        toggle.setPersistent(false);
        toggle.setKey(ENABLE);
        toggle.setTitle("Fullscreen camera avoidance");
        toggle.setSummary("Avoid the camera with Default scale and Center alignment.");
        toggle.setChecked(store.getBoolean(ENABLE, true));
        EditTextPreference offset = new EditTextPreference(c);
        offset.setPersistent(false);
        offset.setKey(OFFSET);
        offset.setTitle("Optional 16:9 offset");
        offset.setDialogTitle(offset.getTitle());
        offset.setDialogMessage("Leave at 0 on the Fold8 Ultra. If Android reports no camera, enter the shift in pixels for a 16:9 video. Negative values reverse direction.");
        offset.getEditText().setInputType(InputType.TYPE_CLASS_NUMBER | InputType.TYPE_NUMBER_FLAG_SIGNED);
        int px = store.getInt(OFFSET, 0);
        offset.setText(Integer.toString(px));
        offset.setSummary(summary(px));
        offset.setEnabled(toggle.isChecked());
        toggle.setOnPreferenceChangeListener((p, value) -> {
            store.edit().putBoolean(ENABLE, (Boolean) value).apply();
            offset.setEnabled((Boolean) value);
            return true;
        });
        offset.setOnPreferenceChangeListener((p, value) -> {
            try {
                int n = Integer.parseInt(value.toString());
                store.edit().putInt(OFFSET, n).apply();
                offset.setSummary(summary(n));
                return true;
            } catch (NumberFormatException ignored) {
                return false;
            }
        });
        parent.addPreference(toggle);
        parent.addPreference(offset);
    }

    private static String summary(int n) {
        return n == 0 ? "Automatic. Only change if the camera still covers the picture." : n + " px at 16:9";
    }

    // Allow the official fullscreen transform to run for Center when enabled.
    public static Object center(Object original) {
        return preferences().getBoolean(ENABLE, true) ? null : original;
    }

    static int customOffset() {
        return preferences().getInt(OFFSET, 0);
    }

    public static void scaleMode(int mode) {
        if (mode != 0) stop();
    }

    public static void stop() {
        FullscreenCutouts.stop();
    }

    public static float adjust(View view, Rect bounds, float ar, float space, float original) {
        if (original != 0 || !preferences().getBoolean(ENABLE, true) || !(ar > 0) || !(view.getWidth() > 0)
                || !(view.getParent() instanceof View parent)) {
            stop();
            return original;
        }
        View root = view.getRootView();
        int w = root.getWidth(), h = root.getHeight();
        parent.getLocationInWindow(location);
        float cx = location[0] + view.getLeft() - parent.getScrollX() + view.getWidth() / 2f;
        float cy = location[1] + view.getTop() - parent.getScrollY() + view.getHeight() / 2f;
        float bw = view.getWidth(), bh = view.getHeight();
        if (bounds != null) {
            cx += (bounds.exactCenterX() - bw / 2);
            cy += (bounds.exactCenterY() - bh / 2);
            bw = bounds.width();
            bh = bounds.height();
        }
        // Use the unzoomed picture for camera detection, then respect the player's actual room.
        var video = CutoutAlignment.unzoomed(cx, cy, bw, bh, ar, view.getWidth());
        float target = FullscreenCutouts.getOffset(view, video, w, h);
        return Math.max(-space, Math.min(space, target));
    }
}
