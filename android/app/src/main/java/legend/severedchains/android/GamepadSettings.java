package legend.severedchains.android;

import android.content.Context;
import android.content.SharedPreferences;

/** Persisted presentation and control options for the touch gamepad. */
public final class GamepadSettings {
    public static final int MODE_DPAD = 0;
    public static final int MODE_ANALOG = 1;

    public static final float MIN_OPACITY = 0.30f;
    public static final float MAX_OPACITY = 1.00f;
    public static final float MIN_SCALE = 0.75f;
    public static final float MAX_SCALE = 1.30f;
    public static final float MIN_DEADZONE = 0.05f;
    public static final float MAX_DEADZONE = 0.40f;

    private static final String FILE = "dragoon-touch";

    private final SharedPreferences preferences;

    public GamepadSettings(final Context context) {
        preferences = context.getApplicationContext()
            .getSharedPreferences(FILE, Context.MODE_PRIVATE);
    }

    public boolean enabled() {
        return preferences.getBoolean("enabled", true);
    }

    public void setEnabled(final boolean enabled) {
        preferences.edit().putBoolean("enabled", enabled).apply();
    }

    public int mode() {
        return preferences.getInt("mode", MODE_DPAD);
    }

    public void setMode(final int mode) {
        preferences.edit().putInt("mode", mode == MODE_ANALOG ? MODE_ANALOG : MODE_DPAD).apply();
    }

    public float opacity() {
        return clamp(preferences.getFloat("opacity", 0.85f), MIN_OPACITY, MAX_OPACITY);
    }

    public void setOpacity(final float opacity) {
        preferences.edit().putFloat("opacity", clamp(opacity, MIN_OPACITY, MAX_OPACITY)).apply();
    }

    public float scale() {
        return clamp(preferences.getFloat("scale", 1.0f), MIN_SCALE, MAX_SCALE);
    }

    public void setScale(final float scale) {
        preferences.edit().putFloat("scale", clamp(scale, MIN_SCALE, MAX_SCALE)).apply();
    }

    public float deadzone() {
        return clamp(preferences.getFloat("deadzone", 0.12f), MIN_DEADZONE, MAX_DEADZONE);
    }

    public void setDeadzone(final float deadzone) {
        preferences.edit().putFloat("deadzone", clamp(deadzone, MIN_DEADZONE, MAX_DEADZONE)).apply();
    }

    public boolean haptics() {
        return preferences.getBoolean("haptics", true);
    }

    public void setHaptics(final boolean haptics) {
        preferences.edit().putBoolean("haptics", haptics).apply();
    }

    public boolean hideWithController() {
        return preferences.getBoolean("hide-with-controller", true);
    }

    public void setHideWithController(final boolean hide) {
        preferences.edit().putBoolean("hide-with-controller", hide).apply();
    }

    private static float clamp(final float value, final float min, final float max) {
        return Math.max(min, Math.min(max, value));
    }
}
