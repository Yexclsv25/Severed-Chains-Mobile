package legend.severedchains.android;

import android.app.Activity;
import android.content.Context;
import android.content.res.ColorStateList;
import android.graphics.Canvas;
import android.graphics.LinearGradient;
import android.graphics.Paint;
import android.graphics.Shader;
import android.graphics.Typeface;
import android.graphics.drawable.GradientDrawable;
import android.graphics.drawable.StateListDrawable;
import android.os.Build;
import android.util.TypedValue;
import android.view.View;
import android.view.WindowInsets;
import android.view.WindowInsetsController;
import android.widget.LinearLayout;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

/**
 * Small toolkit for the launcher and in-game overlays. Everything is drawn with
 * framework widgets and GradientDrawables so the APK needs no UI dependency on
 * top of the engine sources.
 */
final class Ui {
    static final int BLUE = 0xFF4B72E8;
    static final int BLUE_DEEP = 0xFF2E4BC4;
    static final int VIOLET = 0xFF7B4BE8;
    static final int GREEN = 0xFF2FAE6D;
    static final int RED = 0xFFE4524F;
    static final int PINK = 0xFFE86BA8;
    static final int TEXT = 0xFFF3F6FB;
    static final int MUTED = 0xFF8D97AB;
    static final int FAINT = 0xFF5A6377;
    static final int CARD = 0xFF11151E;
    static final int CARD_DEEP = 0xFF0B0E15;
    static final int LINE = 0x14FFFFFF;

    private Ui() {
    }

    static int dp(final Context context, final float value) {
        return Math.round(TypedValue.applyDimension(
            TypedValue.COMPLEX_UNIT_DIP, value, context.getResources().getDisplayMetrics()));
    }

    static int px(final Context context, final float dp) {
        return dp(context, dp);
    }

    static Typeface display(final Context context) {
        return Typeface.create("sans-serif-condensed", Typeface.BOLD);
    }

    static Typeface medium(final Context context) {
        return Typeface.create("sans-serif-medium", Typeface.NORMAL);
    }

    static Typeface body(final Context context) {
        return Typeface.create("sans-serif", Typeface.NORMAL);
    }

    static Typeface mono(final Context context) {
        return Typeface.create("monospace", Typeface.NORMAL);
    }

    static GradientDrawable solid(final int color, final float radiusDp, final Context context) {
        final GradientDrawable drawable = new GradientDrawable();
        drawable.setColor(color);
        drawable.setCornerRadius(dp(context, radiusDp));
        return drawable;
    }

    static GradientDrawable gradient(final int start, final int end, final float radiusDp,
                                    final Context context) {
        final GradientDrawable drawable = new GradientDrawable(
            GradientDrawable.Orientation.TL_BR, new int[]{start, end});
        drawable.setCornerRadius(dp(context, radiusDp));
        return drawable;
    }

    static GradientDrawable circle(final int color) {
        final GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.OVAL);
        drawable.setColor(color);
        return drawable;
    }

    static GradientDrawable ring(final int color, final int strokeDp, final Context context) {
        final GradientDrawable drawable = new GradientDrawable();
        drawable.setShape(GradientDrawable.OVAL);
        drawable.setColor(0x00000000);
        drawable.setStroke(dp(context, strokeDp), color);
        return drawable;
    }

    static GradientDrawable card(final Context context) {
        final GradientDrawable drawable = solid(CARD, 18, context);
        drawable.setStroke(dp(context, 1), LINE);
        return drawable;
    }

    static StateListDrawable pressable(final GradientDrawable normal, final GradientDrawable pressed) {
        final StateListDrawable states = new StateListDrawable();
        states.addState(new int[]{android.R.attr.state_pressed}, pressed);
        states.addState(new int[0], normal);
        return states;
    }

    static TextView text(final Context context, final CharSequence value, final float sizeSp,
                         final int color, final Typeface typeface) {
        final TextView view = new TextView(context);
        view.setText(value);
        view.setTextSize(TypedValue.COMPLEX_UNIT_SP, sizeSp);
        view.setTextColor(color);
        view.setTypeface(typeface);
        view.setIncludeFontPadding(false);
        return view;
    }

    static TextView label(final Context context, final String value) {
        final TextView view = text(context, value, 9.5f, MUTED, medium(context));
        view.setLetterSpacing(0.18f);
        view.setAllCaps(true);
        return view;
    }

    static TextView heading(final Context context, final String value) {
        final TextView view = text(context, value, 12f, TEXT, medium(context));
        view.setLetterSpacing(0.12f);
        view.setAllCaps(true);
        return view;
    }

    static LinearLayout column(final Context context) {
        final LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.VERTICAL);
        layout.setBaselineAligned(false);
        return layout;
    }

    static LinearLayout row(final Context context) {
        final LinearLayout layout = new LinearLayout(context);
        layout.setOrientation(LinearLayout.HORIZONTAL);
        layout.setGravity(android.view.Gravity.CENTER_VERTICAL);
        layout.setBaselineAligned(false);
        return layout;
    }

    static View spacer(final Context context, final int heightDp) {
        final View view = new View(context);
        view.setLayoutParams(new LinearLayout.LayoutParams(1, dp(context, heightDp)));
        return view;
    }

    static View divider(final Context context) {
        final View view = new View(context);
        view.setBackgroundColor(LINE);
        view.setLayoutParams(new LinearLayout.LayoutParams(
            LinearLayout.LayoutParams.MATCH_PARENT, Math.max(1, dp(context, 1))));
        return view;
    }

    static Switch toggle(final Context context, final boolean checked) {
        final Switch toggle = new Switch(context);
        toggle.setChecked(checked);
        toggle.setThumbTintList(ColorStateList.valueOf(0xFFF3F6FB));
        toggle.setTrackTintList(ColorStateList.valueOf(checked ? BLUE : 0xFF2A3140));
        toggle.setOnCheckedChangeListener((button, value) -> button.setTrackTintList(
            ColorStateList.valueOf(value ? BLUE : 0xFF2A3140)));
        return toggle;
    }

    static SeekBar slider(final Context context, final int max, final int value) {
        final SeekBar bar = new SeekBar(context);
        bar.setMax(max);
        bar.setProgress(value);
        bar.setProgressTintList(ColorStateList.valueOf(BLUE));
        bar.setProgressBackgroundTintList(ColorStateList.valueOf(0xFF2A3140));
        bar.setThumbTintList(ColorStateList.valueOf(0xFFF3F6FB));
        bar.setPadding(0, 0, 0, 0);
        return bar;
    }

    static void immersive(final Activity activity) {
        final View decor = activity.getWindow().getDecorView();
        if (Build.VERSION.SDK_INT >= 30) {
            final WindowInsetsController controller = activity.getWindow().getInsetsController();
            if (controller != null) {
                controller.hide(WindowInsets.Type.systemBars());
                controller.setSystemBarsBehavior(
                    WindowInsetsController.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE);
            }
        }
        decor.setSystemUiVisibility(
            View.SYSTEM_UI_FLAG_IMMERSIVE_STICKY
                | View.SYSTEM_UI_FLAG_FULLSCREEN
                | View.SYSTEM_UI_FLAG_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_FULLSCREEN
                | View.SYSTEM_UI_FLAG_LAYOUT_HIDE_NAVIGATION
                | View.SYSTEM_UI_FLAG_LAYOUT_STABLE);
    }

    /** Launcher backdrop: gradient, two soft glows and CRT scanlines. */
    static final class Backdrop extends View {
        private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);

        Backdrop(final Context context) {
            super(context);
            setLayerType(View.LAYER_TYPE_SOFTWARE, null);
        }

        @Override
        protected void onDraw(final Canvas canvas) {
            final int width = getWidth();
            final int height = getHeight();
            if (width == 0 || height == 0) {
                return;
            }

            paint.setShader(new LinearGradient(0, 0, width, height,
                new int[]{0xFF06080C, 0xFF0C1018, 0xFF070910},
                new float[]{0f, 0.55f, 1f}, Shader.TileMode.CLAMP));
            canvas.drawRect(0, 0, width, height, paint);
            paint.setShader(null);

            paint.setColor(0x144B72E8);
            canvas.drawCircle(width * 0.93f, height * 0.02f, Math.min(width, height) * 0.62f, paint);
            paint.setColor(0x0EE86BA8);
            canvas.drawCircle(width * 0.02f, height * 1.0f, Math.min(width, height) * 0.5f, paint);

            paint.setColor(0x06FFFFFF);
            final int step = Math.max(3, dp(getContext(), 3));
            for (int y = 0; y < height; y += step) {
                canvas.drawRect(0, y, width, y + 1, paint);
            }
        }
    }
}
