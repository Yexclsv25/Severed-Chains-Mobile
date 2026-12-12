package legend.severedchains.android;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Context;
import android.hardware.input.InputManager;
import android.os.Bundle;
import android.view.Gravity;
import android.view.InputDevice;
import android.view.KeyEvent;
import android.view.View;
import android.view.ViewGroup;
import android.view.Window;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

import legend.core.platform.AndroidPlatformManager;
import legend.core.platform.PlatformManagerFactory;
import legend.core.platform.input.InputAxis;
import legend.core.platform.input.InputButton;

/**
 * Hosts the engine surface and the on-screen PlayStation pad. The pad writes
 * into the same input state the engine polls, so it behaves exactly like a
 * physical controller and works with the existing bindings.
 */
public final class GameActivity extends Activity
    implements TouchGamepadView.Listener, InputManager.InputDeviceListener {

    private SeveredChainsSurfaceView surface;
    private TouchGamepadView pad;
    private GamepadSettings settings;
    private InputManager inputManager;
    private TextView menuButton;

    @Override
    protected void onCreate(final Bundle state) {
        super.onCreate(state);
        requestWindowFeature(Window.FEATURE_NO_TITLE);
        EngineBootstrap.install(this);

        final GameDataStore store = new GameDataStore(this);
        if (!store.hasCompleteDiscSet()) {
            finish();
            return;
        }

        settings = new GamepadSettings(this);

        final FrameLayout root = new FrameLayout(this);
        surface = new SeveredChainsSurfaceView(this);
        PlatformManagerFactory.setFactory(() -> {
            final AndroidPlatformManager manager =
                new AndroidPlatformManager(this, surface, surface.inputState());
            surface.attachPlatformManager(manager);
            return manager;
        });
        root.addView(surface, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        pad = new TouchGamepadView(this, settings);
        pad.setListener(this);
        root.addView(pad, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        menuButton = Ui.text(this, "MENU", 9f, 0xAAFFFFFF, Ui.medium(this));
        menuButton.setLetterSpacing(0.14f);
        menuButton.setGravity(Gravity.CENTER);
        menuButton.setBackground(Ui.pressable(
            Ui.solid(0x660B0F17, 16, this), Ui.solid(0xCC4B72E8, 16, this)));
        menuButton.setOnClickListener(view -> showPauseMenu());
        final FrameLayout.LayoutParams menuParams = new FrameLayout.LayoutParams(
            Ui.dp(this, 68), Ui.dp(this, 30));
        menuParams.gravity = Gravity.TOP | Gravity.CENTER_HORIZONTAL;
        menuParams.topMargin = Ui.dp(this, 8);
        root.addView(menuButton, menuParams);

        setContentView(root);
        Ui.immersive(this);

        inputManager = (InputManager)getSystemService(Context.INPUT_SERVICE);
        if (inputManager != null) {
            inputManager.registerInputDeviceListener(this, null);
        }

        updatePadVisibility();
        surface.startEngine();
    }

    @Override
    protected void onResume() {
        super.onResume();
        Ui.immersive(this);
        if (surface != null) {
            surface.onResume();
            surface.requestImmersiveMode();
        }
        updatePadVisibility();
    }

    @Override
    protected void onPause() {
        if (surface != null && isFinishing()) {
            surface.shutdownEngine();
        }
        if (surface != null) {
            surface.onPause();
        }
        super.onPause();
    }

    @Override
    protected void onDestroy() {
        if (inputManager != null) {
            inputManager.unregisterInputDeviceListener(this);
        }
        if (pad != null) {
            pad.releaseAll();
        }
        super.onDestroy();
    }

    @Override
    public void onWindowFocusChanged(final boolean hasFocus) {
        super.onWindowFocusChanged(hasFocus);
        if (hasFocus) {
            Ui.immersive(this);
        }
    }

    // ----------------------------------------------------------------- input

    @Override
    public void onButton(final InputButton button, final boolean down) {
        if (surface != null) {
            surface.setVirtualButton(button, down);
        }
    }

    @Override
    public void onAxis(final InputAxis axis, final float value) {
        if (surface != null) {
            surface.setVirtualAxis(axis, value);
        }
    }

    @Override
    public boolean dispatchKeyEvent(final KeyEvent event) {
        if (surface != null
            && (event.getSource() & InputDevice.SOURCE_GAMEPAD) != 0
            && (event.getSource() & InputDevice.SOURCE_KEYBOARD) == 0) {
            if (event.getAction() == KeyEvent.ACTION_DOWN) {
                return surface.onKeyDown(event.getKeyCode(), event);
            }
            if (event.getAction() == KeyEvent.ACTION_UP) {
                return surface.onKeyUp(event.getKeyCode(), event);
            }
        }
        return super.dispatchKeyEvent(event);
    }

    @Override
    public void onBackPressed() {
        showPauseMenu();
    }

    // ------------------------------------------------------------ pad state

    private void updatePadVisibility() {
        if (pad == null) {
            return;
        }
        final boolean visible = settings.enabled()
            && !(settings.hideWithController() && controllerConnected());
        pad.setVisibility(visible ? View.VISIBLE : View.GONE);
        if (!visible) {
            pad.releaseAll();
        }
    }

    private boolean controllerConnected() {
        for (final int id : InputDevice.getDeviceIds()) {
            final InputDevice device = InputDevice.getDevice(id);
            if (device == null || device.isVirtual()) {
                continue;
            }
            final int sources = device.getSources();
            if ((sources & InputDevice.SOURCE_GAMEPAD) == InputDevice.SOURCE_GAMEPAD
                || (sources & InputDevice.SOURCE_JOYSTICK) == InputDevice.SOURCE_JOYSTICK) {
                return true;
            }
        }
        return false;
    }

    @Override
    public void onInputDeviceAdded(final int deviceId) {
        updatePadVisibility();
    }

    @Override
    public void onInputDeviceRemoved(final int deviceId) {
        updatePadVisibility();
    }

    @Override
    public void onInputDeviceChanged(final int deviceId) {
        updatePadVisibility();
    }

    // ---------------------------------------------------------------- menus

    private void showPauseMenu() {
        final AlertDialog dialog = new AlertDialog.Builder(this)
            .setTitle("Paused")
            .setItems(new CharSequence[]{
                "Resume",
                "Touch pad options",
                "Quit to launcher"
            }, (d, which) -> {
                if (which == 1) {
                    showPadOptions();
                } else if (which == 2) {
                    finish();
                }
            })
            .setOnCancelListener(d -> {
                if (pad != null) {
                    pad.releaseAll();
                }
            })
            .create();
        dialog.show();
    }

    private void showPadOptions() {
        final LinearLayout column = Ui.column(this);
        column.setPadding(Ui.dp(this, 20), Ui.dp(this, 8), Ui.dp(this, 20), Ui.dp(this, 4));

        final Switch enabled = Ui.toggle(this, settings.enabled());
        enabled.setText("On-screen pad");
        enabled.setTextColor(Ui.TEXT);
        enabled.setOnCheckedChangeListener((button, value) -> {
            settings.setEnabled(value);
            updatePadVisibility();
        });
        column.addView(enabled);

        final Switch analog = Ui.toggle(this, settings.mode() == GamepadSettings.MODE_ANALOG);
        analog.setText("Analog stick instead of D-pad");
        analog.setTextColor(Ui.TEXT);
        analog.setOnCheckedChangeListener((button, value) -> {
            settings.setMode(value ? GamepadSettings.MODE_ANALOG : GamepadSettings.MODE_DPAD);
            if (pad != null) {
                pad.refresh();
            }
        });
        column.addView(analog);

        slider(column, "Opacity",
            Math.round((settings.opacity() - GamepadSettings.MIN_OPACITY) * 100f), 70,
            value -> settings.setOpacity(GamepadSettings.MIN_OPACITY + value / 100f));
        slider(column, "Size",
            Math.round((settings.scale() - GamepadSettings.MIN_SCALE) * 100f), 55,
            value -> settings.setScale(GamepadSettings.MIN_SCALE + value / 100f));
        slider(column, "Stick deadzone",
            Math.round((settings.deadzone() - GamepadSettings.MIN_DEADZONE) * 100f), 35,
            value -> settings.setDeadzone(GamepadSettings.MIN_DEADZONE + value / 100f));

        final Switch haptics = Ui.toggle(this, settings.haptics());
        haptics.setText("Haptics");
        haptics.setTextColor(Ui.TEXT);
        haptics.setOnCheckedChangeListener((button, value) -> settings.setHaptics(value));
        column.addView(haptics);

        final ScrollView scroll = new ScrollView(this);
        scroll.addView(column);

        new AlertDialog.Builder(this)
            .setTitle("Touch pad")
            .setView(scroll)
            .setPositiveButton("Done", (dialog, which) -> {
                if (pad != null) {
                    pad.refresh();
                }
                updatePadVisibility();
            })
            .show();
    }

    private void slider(final LinearLayout parent, final String label, final int initial,
                        final int max, final java.util.function.IntConsumer onChange) {
        final TextView value = Ui.text(this, label + "  " + initial + "%", 12f, Ui.MUTED,
            Ui.body(this));
        parent.addView(value);

        final SeekBar bar = Ui.slider(this, max, initial);
        bar.setOnSeekBarChangeListener(new SeekBar.OnSeekBarChangeListener() {
            @Override
            public void onProgressChanged(final SeekBar seekBar, final int progress,
                                          final boolean fromUser) {
                if (!fromUser) {
                    return;
                }
                value.setText(label + "  " + progress + "%");
                onChange.accept(progress);
                if (pad != null) {
                    pad.refresh();
                }
            }

            @Override
            public void onStartTrackingTouch(final SeekBar seekBar) {
            }

            @Override
            public void onStopTrackingTouch(final SeekBar seekBar) {
            }
        });
        parent.addView(bar, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, Ui.dp(this, 34)));
    }
}
