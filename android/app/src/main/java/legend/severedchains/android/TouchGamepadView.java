package legend.severedchains.android;

import android.content.Context;
import android.graphics.Canvas;
import android.graphics.Paint;
import android.graphics.Path;
import android.graphics.RectF;
import android.util.SparseArray;
import android.util.SparseIntArray;
import android.view.HapticFeedbackConstants;
import android.view.MotionEvent;
import android.view.View;

import legend.core.platform.input.InputAxis;
import legend.core.platform.input.InputButton;

/**
 * PlayStation-style on-screen pad.
 *
 * <p>Layout is a PS1 controller in landscape: a D-pad or analogue stick on the
 * left, the triangle/circle/cross/square diamond on the right, L1/L2 and
 * R1/R2 shoulders, and Select/Start pills underneath. It is multi-touch, so a
 * direction and a face button can be held at once, and it slides between
 * directions without lifting.</p>
 *
 * <p>All state is written into {@link AndroidInputState}; the engine already
 * polls that state every tick, so no synthetic key events are involved.</p>
 */
public final class TouchGamepadView extends View {
    public interface Listener {
        void onButton(InputButton button, boolean down);

        void onAxis(InputAxis axis, float value);
    }

    private static final int ZONE_NONE = 0;
    private static final int ZONE_LEFT = 1;

    private static final InputButton[] FACE_BUTTONS = {
        InputButton.Y, InputButton.B, InputButton.A, InputButton.X
    };

    private static final int GLYPH_TRIANGLE = 0;
    private static final int GLYPH_CIRCLE = 1;
    private static final int GLYPH_CROSS = 2;
    private static final int GLYPH_SQUARE = 3;

    private final GamepadSettings settings;
    private Listener listener;

    private final Paint paint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint stroke = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Paint textPaint = new Paint(Paint.ANTI_ALIAS_FLAG);
    private final Path dpadPath = new Path();
    private final Path glyphPath = new Path();
    private final RectF scratch = new RectF();

    private final boolean[] held = new boolean[InputButton.values().length];
    private final boolean[] triggerHeld = new boolean[InputAxis.values().length];

    private final SparseIntArray pointerZone = new SparseIntArray();
    private final SparseArray<InputButton> pointerButton = new SparseArray<>();
    private final SparseArray<InputAxis> pointerAxis = new SparseArray<>();

    private int stickPointer = -1;
    private float stickX;
    private float stickY;
    private float knobX;
    private float knobY;

    private float faceRadius;
    private float faceSpread;
    private float leftCx;
    private float leftCy;
    private float rightCx;
    private float rightCy;
    private float leftRadius;
    private final float[] faceCx = new float[4];
    private final float[] faceCy = new float[4];
    private RectF l1Rect;
    private RectF l2Rect;
    private RectF r1Rect;
    private RectF r2Rect;
    private RectF selectRect;
    private RectF startRect;

    public TouchGamepadView(final Context context, final GamepadSettings settings) {
        super(context);
        this.settings = settings;
        stroke.setStyle(Paint.Style.STROKE);
        stroke.setStrokeCap(Paint.Cap.ROUND);
        stroke.setStrokeJoin(Paint.Join.ROUND);
        textPaint.setTextAlign(Paint.Align.CENTER);
        setFocusable(false);
        setClickable(false);
    }

    public void setListener(final Listener listener) {
        this.listener = listener;
    }

    /** Re-reads settings after the options sheet changed them. */
    public void refresh() {
        releaseAll();
        computeGeometry(getWidth(), getHeight());
        invalidate();
    }

    @Override
    protected void onSizeChanged(final int width, final int height, final int oldWidth,
                                 final int oldHeight) {
        super.onSizeChanged(width, height, oldWidth, oldHeight);
        computeGeometry(width, height);
    }

    private void computeGeometry(final int width, final int height) {
        if (width <= 0 || height <= 0) {
            return;
        }

        final float shortSide = Math.min(width, height);
        final float scale = settings.scale();

        faceRadius = shortSide * 0.080f * scale;
        faceSpread = faceRadius * 1.58f;
        leftRadius = shortSide * 0.152f * scale;

        leftCx = width * 0.145f;
        leftCy = height * 0.60f;
        rightCx = width * 0.855f;
        rightCy = height * 0.58f;

        faceCx[GLYPH_TRIANGLE] = rightCx;
        faceCy[GLYPH_TRIANGLE] = rightCy - faceSpread;
        faceCx[GLYPH_CIRCLE] = rightCx + faceSpread;
        faceCy[GLYPH_CIRCLE] = rightCy;
        faceCx[GLYPH_CROSS] = rightCx;
        faceCy[GLYPH_CROSS] = rightCy + faceSpread;
        faceCx[GLYPH_SQUARE] = rightCx - faceSpread;
        faceCy[GLYPH_SQUARE] = rightCy;

        final float shoulderW = width * 0.165f;
        final float shoulderH = shortSide * 0.070f * scale;
        final float margin = shortSide * 0.045f;
        final float gap = shortSide * 0.012f;

        l1Rect = new RectF(margin, margin, margin + shoulderW, margin + shoulderH);
        l2Rect = new RectF(margin, l1Rect.bottom + gap, margin + shoulderW,
            l1Rect.bottom + gap + shoulderH);
        r1Rect = new RectF(width - margin - shoulderW, margin, width - margin,
            margin + shoulderH);
        r2Rect = new RectF(width - margin - shoulderW, r1Rect.bottom + gap, width - margin,
            r1Rect.bottom + gap + shoulderH);

        final float pillW = shortSide * 0.105f * scale;
        final float pillH = shortSide * 0.046f * scale;
        final float pillY = height * 0.955f - pillH;
        final float pillGap = shortSide * 0.014f;
        selectRect = new RectF(width * 0.5f - pillW - pillGap * 0.5f, pillY,
            width * 0.5f - pillGap * 0.5f, pillY + pillH);
        startRect = new RectF(width * 0.5f + pillGap * 0.5f, pillY,
            width * 0.5f + pillW + pillGap * 0.5f, pillY + pillH);

        buildDpadPath();
    }

    private void buildDpadPath() {
        final float arm = leftRadius * 0.34f;
        dpadPath.reset();
        scratch.set(leftCx - leftRadius, leftCy - arm, leftCx + leftRadius, leftCy + arm);
        dpadPath.addRoundRect(scratch, arm, arm, Path.Direction.CW);
        scratch.set(leftCx - arm, leftCy - leftRadius, leftCx + arm, leftCy + leftRadius);
        dpadPath.addRoundRect(scratch, arm, arm, Path.Direction.CW);
    }

    // ---------------------------------------------------------------- drawing

    @Override
    protected void onDraw(final Canvas canvas) {
        if (settings == null || getWidth() == 0) {
            return;
        }

        final float alpha = settings.opacity();
        final int base = withAlpha(0xFF0B0F17, alpha * 0.90f);
        final int edge = withAlpha(0x35FFFFFF, alpha);
        final int glyphIdle = withAlpha(0x59FFFFFF, alpha);

        paint.setStyle(Paint.Style.FILL);

        // D-pad or stick.
        if (settings.mode() == GamepadSettings.MODE_ANALOG) {
            paint.setColor(withAlpha(0xFF0B0F17, alpha * 0.72f));
            canvas.drawCircle(leftCx, leftCy, leftRadius, paint);

            stroke.setStrokeWidth(Math.max(1.5f, leftRadius * 0.018f));
            stroke.setColor(edge);
            canvas.drawCircle(leftCx, leftCy, leftRadius, stroke);
            canvas.drawCircle(leftCx, leftCy, leftRadius * 0.70f, stroke);

            paint.setColor(withAlpha(0xFF1A2130, alpha));
            canvas.drawCircle(leftCx + knobX, leftCy + knobY, leftRadius * 0.40f, paint);

            stroke.setStrokeWidth(Math.max(2f, leftRadius * 0.03f));
            stroke.setColor(withAlpha(0x88FFFFFF, alpha));
            canvas.drawCircle(leftCx + knobX, leftCy + knobY, leftRadius * 0.40f, stroke);
        } else {
            paint.setColor(base);
            canvas.drawPath(dpadPath, paint);

            stroke.setStrokeWidth(Math.max(1.5f, leftRadius * 0.018f));
            stroke.setColor(edge);
            canvas.drawPath(dpadPath, stroke);

            drawDirectionChevrons(canvas, alpha);
        }

        // Face buttons.
        final int[] colors = {Ui.GREEN, Ui.RED, Ui.BLUE, Ui.PINK};
        for (int i = 0; i < 4; i++) {
            final boolean down = held[FACE_BUTTONS[i].ordinal()];
            paint.setStyle(Paint.Style.FILL);
            paint.setColor(withAlpha(0xFF0D1119, alpha));
            canvas.drawCircle(faceCx[i], faceCy[i], faceRadius, paint);

            stroke.setStrokeWidth(Math.max(1.5f, faceRadius * 0.06f));
            stroke.setColor(down ? withAlpha(colors[i], alpha) : edge);
            canvas.drawCircle(faceCx[i], faceCy[i], faceRadius, stroke);

            if (down) {
                paint.setColor(withAlpha(colors[i], alpha * 0.16f));
                canvas.drawCircle(faceCx[i], faceCy[i], faceRadius - stroke.getStrokeWidth(),
                    paint);
            }

            final int glyphColor = down
                ? withAlpha(colors[i], alpha)
                : withAlpha(colors[i], alpha * 0.92f);
            drawGlyph(canvas, i, faceCx[i], faceCy[i], faceRadius * 0.52f, glyphColor);
        }

        // Shoulders.
        drawPill(canvas, l1Rect, "L1", held[InputButton.LEFT_BUMPER.ordinal()], alpha, base, edge);
        drawPill(canvas, r1Rect, "R1", held[InputButton.RIGHT_BUMPER.ordinal()], alpha, base, edge);
        drawPill(canvas, l2Rect, "L2", triggerHeld[InputAxis.LEFT_TRIGGER.ordinal()],
            alpha, base, edge);
        drawPill(canvas, r2Rect, "R2", triggerHeld[InputAxis.RIGHT_TRIGGER.ordinal()],
            alpha, base, edge);

        // Start / Select.
        drawLabelPill(canvas, selectRect, "SELECT",
            held[InputButton.SELECT.ordinal()], alpha, base, edge, glyphIdle);
        drawLabelPill(canvas, startRect, "START",
            held[InputButton.START.ordinal()], alpha, base, edge, glyphIdle);
    }

    private void drawPill(final Canvas canvas, final RectF rect, final String label,
                          final boolean down, final float alpha, final int base, final int edge) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(down ? withAlpha(Ui.BLUE, alpha * 0.55f) : base);
        canvas.drawRoundRect(rect, rect.height() * 0.42f, rect.height() * 0.42f, paint);

        stroke.setStrokeWidth(Math.max(1.5f, rect.height() * 0.045f));
        stroke.setColor(down ? withAlpha(Ui.BLUE, alpha) : edge);
        canvas.drawRoundRect(rect, rect.height() * 0.42f, rect.height() * 0.42f, stroke);

        textPaint.setTextSize(rect.height() * 0.42f);
        textPaint.setTypeface(Ui.medium(getContext()));
        textPaint.setColor(withAlpha(0xFFFFFFFF, alpha * 0.85f));
        final float baseline = rect.centerY() - (textPaint.descent() + textPaint.ascent()) * 0.5f;
        canvas.drawText(label, rect.centerX(), baseline, textPaint);
    }

    private void drawLabelPill(final Canvas canvas, final RectF rect, final String label,
                               final boolean down, final float alpha, final int base,
                               final int edge, final int idle) {
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(down ? withAlpha(Ui.BLUE, alpha * 0.45f) : base);
        canvas.drawRoundRect(rect, rect.height() * 0.5f, rect.height() * 0.5f, paint);

        stroke.setStrokeWidth(Math.max(1.2f, rect.height() * 0.05f));
        stroke.setColor(down ? withAlpha(Ui.BLUE, alpha) : edge);
        canvas.drawRoundRect(rect, rect.height() * 0.5f, rect.height() * 0.5f, stroke);

        textPaint.setTextSize(rect.height() * 0.36f);
        textPaint.setTypeface(Ui.medium(getContext()));
        textPaint.setColor(down ? withAlpha(0xFFFFFFFF, alpha) : idle);
        final float baseline = rect.centerY() - (textPaint.descent() + textPaint.ascent()) * 0.5f;
        canvas.drawText(label, rect.centerX(), baseline, textPaint);
    }

    private void drawDirectionChevrons(final Canvas canvas, final float alpha) {
        final float arm = leftRadius * 0.34f;
        final float size = leftRadius * 0.17f;
        final float offset = leftRadius * 0.72f;

        drawChevron(canvas, leftCx, leftCy - offset, 0, size,
            held[InputButton.DPAD_UP.ordinal()], alpha);
        drawChevron(canvas, leftCx, leftCy + offset, 2, size,
            held[InputButton.DPAD_DOWN.ordinal()], alpha);
        drawChevron(canvas, leftCx - offset, leftCy, 3, size,
            held[InputButton.DPAD_LEFT.ordinal()], alpha);
        drawChevron(canvas, leftCx + offset, leftCy, 1, size,
            held[InputButton.DPAD_RIGHT.ordinal()], alpha);

        // Centre dot, purely decorative.
        paint.setStyle(Paint.Style.FILL);
        paint.setColor(withAlpha(0x22FFFFFF, alpha));
        canvas.drawCircle(leftCx, leftCy, arm * 0.22f, paint);
    }

    private void drawChevron(final Canvas canvas, final float cx, final float cy,
                             final int direction, final float size, final boolean active,
                             final float alpha) {
        glyphPath.reset();
        switch (direction) {
            case 0:
                glyphPath.moveTo(cx, cy - size);
                glyphPath.lineTo(cx - size, cy + size * 0.45f);
                glyphPath.lineTo(cx + size, cy + size * 0.45f);
                break;
            case 1:
                glyphPath.moveTo(cx + size, cy);
                glyphPath.lineTo(cx - size * 0.45f, cy - size);
                glyphPath.lineTo(cx - size * 0.45f, cy + size);
                break;
            case 2:
                glyphPath.moveTo(cx, cy + size);
                glyphPath.lineTo(cx - size, cy - size * 0.45f);
                glyphPath.lineTo(cx + size, cy - size * 0.45f);
                break;
            default:
                glyphPath.moveTo(cx - size, cy);
                glyphPath.lineTo(cx + size * 0.45f, cy - size);
                glyphPath.lineTo(cx + size * 0.45f, cy + size);
                break;
        }
        glyphPath.close();

        paint.setStyle(Paint.Style.FILL);
        paint.setColor(active ? withAlpha(Ui.BLUE, alpha) : withAlpha(0x66FFFFFF, alpha));
        canvas.drawPath(glyphPath, paint);
    }

    private void drawGlyph(final Canvas canvas, final int glyph, final float cx, final float cy,
                           final float radius, final int color) {
        stroke.setStrokeWidth(Math.max(2.0f, radius * 0.24f));
        stroke.setColor(color);
        stroke.setStyle(Paint.Style.STROKE);

        switch (glyph) {
            case GLYPH_TRIANGLE:
                glyphPath.reset();
                glyphPath.moveTo(cx, cy - radius);
                glyphPath.lineTo(cx + radius * 0.90f, cy + radius * 0.75f);
                glyphPath.lineTo(cx - radius * 0.90f, cy + radius * 0.75f);
                glyphPath.close();
                canvas.drawPath(glyphPath, stroke);
                break;

            case GLYPH_CIRCLE:
                canvas.drawCircle(cx, cy, radius * 0.86f, stroke);
                break;

            case GLYPH_CROSS: {
                final float arm = radius * 0.70f;
                canvas.drawLine(cx - arm, cy - arm, cx + arm, cy + arm, stroke);
                canvas.drawLine(cx + arm, cy - arm, cx - arm, cy + arm, stroke);
                break;
            }

            default:
                scratch.set(cx - radius * 0.80f, cy - radius * 0.80f,
                    cx + radius * 0.80f, cy + radius * 0.80f);
                canvas.drawRoundRect(scratch, radius * 0.22f, radius * 0.22f, stroke);
                break;
        }
    }

    private static int withAlpha(final int color, final float alpha) {
        final int a = Math.max(0, Math.min(255, Math.round(255 * alpha)));
        return (color & 0x00FFFFFF) | (a << 24);
    }

    // ----------------------------------------------------------------- touch

    @Override
    public boolean onTouchEvent(final MotionEvent event) {
        final int action = event.getActionMasked();
        switch (action) {
            case MotionEvent.ACTION_DOWN:
            case MotionEvent.ACTION_POINTER_DOWN: {
                final int index = event.getActionIndex();
                return handleDown(event.getPointerId(index),
                    event.getX(index), event.getY(index));
            }

            case MotionEvent.ACTION_MOVE: {
                for (int i = 0; i < event.getPointerCount(); i++) {
                    handleMove(event.getPointerId(i), event.getX(i), event.getY(i));
                }
                return true;
            }

            case MotionEvent.ACTION_UP:
            case MotionEvent.ACTION_POINTER_UP: {
                releasePointer(event.getPointerId(event.getActionIndex()));
                return true;
            }

            case MotionEvent.ACTION_CANCEL: {
                releaseAll();
                return true;
            }

            default:
                return true;
        }
    }

    private boolean handleDown(final int pointerId, final float x, final float y) {
        if (l2Rect.contains(x, y)) {
            assignTrigger(pointerId, InputAxis.LEFT_TRIGGER);
            return true;
        }
        if (r2Rect.contains(x, y)) {
            assignTrigger(pointerId, InputAxis.RIGHT_TRIGGER);
            return true;
        }
        if (l1Rect.contains(x, y)) {
            assignButton(pointerId, InputButton.LEFT_BUMPER);
            return true;
        }
        if (r1Rect.contains(x, y)) {
            assignButton(pointerId, InputButton.RIGHT_BUMPER);
            return true;
        }
        if (selectRect.contains(x, y)) {
            assignButton(pointerId, InputButton.SELECT);
            return true;
        }
        if (startRect.contains(x, y)) {
            assignButton(pointerId, InputButton.START);
            return true;
        }

        for (int i = 0; i < 4; i++) {
            if (distance(x, y, faceCx[i], faceCy[i]) <= faceRadius * 1.22f) {
                assignButton(pointerId, FACE_BUTTONS[i]);
                return true;
            }
        }

        if (distance(x, y, leftCx, leftCy) <= leftRadius * 1.18f) {
            if (hasZonePointer()) {
                return false;
            }
            pointerZone.put(pointerId, ZONE_LEFT);
            if (settings.mode() == GamepadSettings.MODE_ANALOG) {
                stickPointer = pointerId;
                updateStick(x, y);
            } else {
                updateDpad(x, y);
            }
            return true;
        }

        return false;
    }

    private void handleMove(final int pointerId, final float x, final float y) {
        if (pointerZone.get(pointerId, ZONE_NONE) == ZONE_LEFT) {
            if (settings.mode() == GamepadSettings.MODE_ANALOG) {
                updateStick(x, y);
            } else if (distance(x, y, leftCx, leftCy) <= leftRadius * 1.35f) {
                updateDpad(x, y);
            } else {
                releasePointer(pointerId);
            }
            return;
        }

        final InputButton button = pointerButton.get(pointerId);
        if (button != null) {
            if (!stillOnButton(button, x, y)) {
                releasePointer(pointerId);
            }
            return;
        }

        final InputAxis axis = pointerAxis.get(pointerId);
        if (axis != null && !stillOnTrigger(axis, x, y)) {
            releasePointer(pointerId);
        }
    }

    private boolean stillOnButton(final InputButton button, final float x, final float y) {
        final float slop = faceRadius * 0.35f;
        switch (button) {
            case LEFT_BUMPER:
                return expanded(l1Rect, slop).contains(x, y);
            case RIGHT_BUMPER:
                return expanded(r1Rect, slop).contains(x, y);
            case SELECT:
                return expanded(selectRect, slop).contains(x, y);
            case START:
                return expanded(startRect, slop).contains(x, y);
            default:
                break;
        }

        for (int i = 0; i < 4; i++) {
            if (FACE_BUTTONS[i] == button) {
                return distance(x, y, faceCx[i], faceCy[i]) <= faceRadius * 1.5f;
            }
        }
        return false;
    }

    private boolean stillOnTrigger(final InputAxis axis, final float x, final float y) {
        final RectF rect = axis == InputAxis.LEFT_TRIGGER ? l2Rect : r2Rect;
        return expanded(rect, faceRadius * 0.35f).contains(x, y);
    }

    private RectF expanded(final RectF rect, final float by) {
        scratch.set(rect.left - by, rect.top - by, rect.right + by, rect.bottom + by);
        return scratch;
    }

    private void updateDpad(final float x, final float y) {
        final float dx = x - leftCx;
        final float dy = y - leftCy;
        final float dead = leftRadius * 0.26f;
        setButton(InputButton.DPAD_LEFT, dx < -dead);
        setButton(InputButton.DPAD_RIGHT, dx > dead);
        setButton(InputButton.DPAD_UP, dy < -dead);
        setButton(InputButton.DPAD_DOWN, dy > dead);
    }

    private void updateStick(final float x, final float y) {
        float dx = x - leftCx;
        float dy = y - leftCy;
        final float max = leftRadius * 0.78f;
        final float length = (float)Math.hypot(dx, dy);
        if (length > max && length > 0) {
            dx = dx / length * max;
            dy = dy / length * max;
        }
        knobX = dx;
        knobY = dy;

        float nx = max <= 0 ? 0 : dx / max;
        float ny = max <= 0 ? 0 : dy / max;
        final float deadzone = settings.deadzone();
        final float magnitude = (float)Math.hypot(nx, ny);
        if (magnitude < deadzone) {
            nx = 0;
            ny = 0;
        } else {
            final float scaled = (magnitude - deadzone) / (1 - deadzone);
            nx = nx / magnitude * scaled;
            ny = ny / magnitude * scaled;
        }

        if (Math.abs(nx - stickX) > 0.004f || Math.abs(ny - stickY) > 0.004f) {
            stickX = nx;
            stickY = ny;
            if (listener != null) {
                listener.onAxis(InputAxis.LEFT_X, nx);
                listener.onAxis(InputAxis.LEFT_Y, ny);
            }
            invalidate();
        }
    }

    private void assignButton(final int pointerId, final InputButton button) {
        pointerButton.put(pointerId, button);
        setButton(button, true);
    }

    private void assignTrigger(final int pointerId, final InputAxis axis) {
        pointerAxis.put(pointerId, axis);
        setTrigger(axis, true);
    }

    private void setButton(final InputButton button, final boolean down) {
        final int index = button.ordinal();
        if (held[index] == down) {
            return;
        }
        held[index] = down;
        if (down && settings.haptics()) {
            performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
        }
        if (listener != null) {
            listener.onButton(button, down);
        }
        invalidate();
    }

    private void setTrigger(final InputAxis axis, final boolean down) {
        final int index = axis.ordinal();
        if (triggerHeld[index] == down) {
            return;
        }
        triggerHeld[index] = down;
        if (down && settings.haptics()) {
            performHapticFeedback(HapticFeedbackConstants.VIRTUAL_KEY);
        }
        if (listener != null) {
            listener.onAxis(axis, down ? 1.0f : 0.0f);
        }
        invalidate();
    }

    private void releasePointer(final int pointerId) {
        final InputButton button = pointerButton.get(pointerId);
        final InputAxis axis = pointerAxis.get(pointerId);
        final boolean leftZone = pointerZone.get(pointerId, ZONE_NONE) == ZONE_LEFT;

        pointerZone.delete(pointerId);
        pointerButton.remove(pointerId);
        pointerAxis.remove(pointerId);

        if (leftZone) {
            if (pointerId == stickPointer) {
                stickPointer = -1;
                knobX = 0;
                knobY = 0;
                stickX = 0;
                stickY = 0;
                if (listener != null) {
                    listener.onAxis(InputAxis.LEFT_X, 0);
                    listener.onAxis(InputAxis.LEFT_Y, 0);
                }
            }
            if (!hasZonePointer()) {
                setButton(InputButton.DPAD_LEFT, false);
                setButton(InputButton.DPAD_RIGHT, false);
                setButton(InputButton.DPAD_UP, false);
                setButton(InputButton.DPAD_DOWN, false);
            }
        }

        if (button != null) {
            setButton(button, false);
        }
        if (axis != null) {
            setTrigger(axis, false);
        }
        invalidate();
    }

    private boolean hasZonePointer() {
        for (int i = 0; i < pointerZone.size(); i++) {
            if (pointerZone.valueAt(i) == ZONE_LEFT) {
                return true;
            }
        }
        return false;
    }

    public void releaseAll() {
        pointerZone.clear();
        pointerButton.clear();
        pointerAxis.clear();
        stickPointer = -1;
        knobX = 0;
        knobY = 0;
        stickX = 0;
        stickY = 0;

        for (int i = 0; i < held.length; i++) {
            if (held[i]) {
                held[i] = false;
                if (listener != null) {
                    listener.onButton(InputButton.values()[i], false);
                }
            }
        }
        for (int i = 0; i < triggerHeld.length; i++) {
            if (triggerHeld[i]) {
                triggerHeld[i] = false;
                if (listener != null) {
                    listener.onAxis(InputAxis.values()[i], 0);
                }
            }
        }
        if (listener != null) {
            listener.onAxis(InputAxis.LEFT_X, 0);
            listener.onAxis(InputAxis.LEFT_Y, 0);
        }
        invalidate();
    }

    private static float distance(final float x1, final float y1, final float x2,
                                  final float y2) {
        return (float)Math.hypot(x1 - x2, y1 - y2);
    }
}
