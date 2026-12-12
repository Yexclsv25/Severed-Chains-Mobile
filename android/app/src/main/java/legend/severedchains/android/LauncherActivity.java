package legend.severedchains.android;

import android.app.Activity;
import android.app.AlertDialog;
import android.content.Intent;
import android.os.Bundle;
import android.os.StatFs;
import android.text.TextUtils;
import android.view.Gravity;
import android.view.View;
import android.view.ViewGroup;
import android.widget.FrameLayout;
import android.widget.LinearLayout;
import android.widget.ProgressBar;
import android.widget.ScrollView;
import android.widget.SeekBar;
import android.widget.Switch;
import android.widget.TextView;

import java.io.File;
import java.io.IOException;
import java.util.ArrayList;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.function.IntConsumer;

/**
 * Front end for the port: disc import, readiness checks, touch-pad options and
 * the Play entry point. It is deliberately independent of the engine so the
 * game only starts when the four disc images are present.
 */
public final class LauncherActivity extends Activity {
    private static final int REQUEST_IMPORT = 4201;
    private static final String[] DISC_IDS = {"SCUS94491", "SCUS94584", "SCUS94585", "SCUS94586"};

    private GameDataStore store;
    private GamepadSettings padSettings;

    private final List<DiscRow> discRows = new ArrayList<>();
    private TextView discCount;
    private TextView statusLine;
    private TextView storageLine;
    private TextView padSummary;
    private View playCard;
    private TextView playTitle;
    private ProgressBar busy;
    private TextView importButton;
    private TextView[] modeButtons;

    @Override
    protected void onCreate(final Bundle state) {
        super.onCreate(state);
        EngineBootstrap.install(this);
        store = new GameDataStore(this);
        padSettings = new GamepadSettings(this);

        setContentView(buildUi());
        Ui.immersive(this);
        refresh();
    }

    @Override
    protected void onResume() {
        super.onResume();
        Ui.immersive(this);
        refresh();
    }

    // --------------------------------------------------------------- layout

    private View buildUi() {
        final FrameLayout root = new FrameLayout(this);
        root.addView(new Ui.Backdrop(this),
            new FrameLayout.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT,
                ViewGroup.LayoutParams.MATCH_PARENT));

        final LinearLayout columns = Ui.row(this);
        columns.setPadding(dp(26), dp(18), dp(26), dp(14));
        root.addView(columns, new FrameLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT));

        final ScrollView leftScroll = new ScrollView(this);
        leftScroll.setFillViewport(true);
        leftScroll.setVerticalScrollBarEnabled(false);
        leftScroll.addView(buildLeftColumn());
        columns.addView(leftScroll, new LinearLayout.LayoutParams(0,
            ViewGroup.LayoutParams.MATCH_PARENT, 1.04f));

        final LinearLayout right = Ui.column(this);
        right.setPadding(dp(22), 0, 0, 0);
        columns.addView(right, new LinearLayout.LayoutParams(0,
            ViewGroup.LayoutParams.MATCH_PARENT, 0.96f));

        right.addView(buildPlayCard(), new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        padSummary = Ui.text(this, "", 10f, Ui.MUTED, Ui.body(this));
        final LinearLayout.LayoutParams summaryParams = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        summaryParams.topMargin = dp(8);
        right.addView(padSummary, summaryParams);

        final LinearLayout options = Ui.column(this);
        options.setPadding(0, dp(12), 0, dp(10));
        options.addView(buildPadSettingsCard(), new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));
        options.addView(buildLegalCard(), new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT));

        final ScrollView rightScroll = new ScrollView(this);
        rightScroll.setFillViewport(true);
        rightScroll.setVerticalScrollBarEnabled(false);
        rightScroll.addView(options);
        right.addView(rightScroll, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, 0, 1f));

        return root;
    }

    private View buildLeftColumn() {
        final LinearLayout left = Ui.column(this);
        left.setPadding(0, dp(4), 0, 0);

        final LinearLayout brand = Ui.row(this);
        brand.setGravity(Gravity.BOTTOM);

        final TextView severed = Ui.text(this, "SEVERED", 26f, Ui.TEXT, Ui.display(this));
        severed.setLetterSpacing(0.04f);
        final TextView chains = Ui.text(this, "CHAINS", 38f, Ui.BLUE, Ui.display(this));
        chains.setLetterSpacing(0.02f);
        chains.setPadding(dp(8), 0, 0, 0);

        brand.addView(severed);
        brand.addView(chains);
        left.addView(brand);

        final TextView edition = Ui.text(this, "MOBILE  ·  TOUCH EDITION", 10f, Ui.MUTED,
            Ui.medium(this));
        edition.setLetterSpacing(0.26f);
        edition.setPadding(dp(2), dp(6), 0, 0);
        left.addView(edition);

        final LinearLayout accent = Ui.row(this);
        accent.setPadding(0, dp(12), 0, 0);
        final int[] accents = {Ui.BLUE, Ui.GREEN, Ui.RED, Ui.PINK};
        for (final int color : accents) {
            final View piece = new View(this);
            piece.setBackgroundColor(color);
            final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(0, dp(2), 1f);
            params.rightMargin = dp(2);
            accent.addView(piece, params);
        }
        left.addView(accent);

        final TextView tagline = Ui.text(this,
            "The Legend of Dragoon, rebuilt. Import your own four discs, then play with the "
                + "on-screen PlayStation pad or any controller.",
            12f, Ui.MUTED, Ui.body(this));
        tagline.setLineSpacing(dp(2), 1f);
        final LinearLayout.LayoutParams taglineParams = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        taglineParams.topMargin = dp(14);
        left.addView(tagline, taglineParams);

        final LinearLayout.LayoutParams cardParams = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        cardParams.topMargin = dp(16);
        left.addView(buildDiscCard(), cardParams);

        return left;
    }

    private View buildDiscCard() {
        final LinearLayout card = Ui.column(this);
        card.setBackground(Ui.card(this));
        card.setPadding(dp(14), dp(12), dp(14), dp(12));

        final LinearLayout header = Ui.row(this);
        final TextView title = Ui.heading(this, "Disc set");
        discCount = Ui.text(this, "0 / 4", 12f, Ui.MUTED, Ui.mono(this));
        header.addView(title, new LinearLayout.LayoutParams(0,
            ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        header.addView(discCount);
        card.addView(header);

        for (int i = 0; i < 4; i++) {
            final DiscRow row = new DiscRow(i);
            discRows.add(row);
            final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
                ViewGroup.LayoutParams.MATCH_PARENT, dp(48));
            params.topMargin = dp(8);
            card.addView(row.root, params);
        }

        final LinearLayout actions = Ui.row(this);
        final LinearLayout.LayoutParams actionParams = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        actionParams.topMargin = dp(12);

        importButton = Ui.text(this, "IMPORT DISC IMAGES", 11f, 0xFFF3F6FB, Ui.medium(this));
        importButton.setLetterSpacing(0.12f);
        importButton.setGravity(Gravity.CENTER);
        importButton.setBackground(Ui.pressable(
            Ui.gradient(Ui.BLUE, Ui.BLUE_DEEP, 12, this),
            Ui.gradient(Ui.BLUE_DEEP, 0xFF21379A, 12, this)));
        importButton.setOnClickListener(view -> pickDiscs());
        actions.addView(importButton, new LinearLayout.LayoutParams(0, dp(44), 1f));

        final TextView clear = Ui.text(this, "CLEAR", 10f, Ui.MUTED, Ui.medium(this));
        clear.setLetterSpacing(0.14f);
        clear.setGravity(Gravity.CENTER);
        clear.setPadding(dp(14), 0, dp(6), 0);
        clear.setOnClickListener(view -> confirmClear());
        actions.addView(clear, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, dp(44)));

        card.addView(actions, actionParams);

        final LinearLayout progressRow = Ui.row(this);
        busy = new ProgressBar(this, null, android.R.attr.progressBarStyleSmall);
        busy.setIndeterminateTintList(android.content.res.ColorStateList.valueOf(Ui.BLUE));
        busy.setVisibility(View.GONE);
        progressRow.addView(busy, new LinearLayout.LayoutParams(dp(20), dp(20)));
        final View progressGap = new View(this);
        progressRow.addView(progressGap, new LinearLayout.LayoutParams(dp(8), 1));

        statusLine = Ui.text(this, "", 10f, Ui.MUTED, Ui.body(this));
        statusLine.setLineSpacing(dp(1), 1f);
        progressRow.addView(statusLine, new LinearLayout.LayoutParams(0,
            ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        final LinearLayout.LayoutParams statusParams = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        statusParams.topMargin = dp(10);
        card.addView(progressRow, statusParams);

        storageLine = Ui.text(this, "", 9.5f, Ui.FAINT, Ui.mono(this));
        final LinearLayout.LayoutParams storageParams = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        storageParams.topMargin = dp(6);
        card.addView(storageLine, storageParams);

        return card;
    }

    private View buildPlayCard() {
        final LinearLayout card = Ui.column(this);
        card.setBackground(Ui.pressable(
            Ui.gradient(Ui.BLUE, Ui.VIOLET, 20, this),
            Ui.gradient(0xFF3D5FE0, 0xFF6A3BD0, 20, this)));
        card.setPadding(dp(20), dp(16), dp(20), dp(16));
        card.setClickable(true);
        card.setFocusable(true);
        card.setOnClickListener(view -> play());

        playTitle = Ui.text(this, "PLAY", 34f, 0xFFFFFFFF, Ui.display(this));
        playTitle.setLetterSpacing(0.16f);
        card.addView(playTitle);

        final TextView subtitle = Ui.text(this, "START GAME", 9.5f, 0xCCFFFFFF,
            Ui.medium(this));
        subtitle.setLetterSpacing(0.24f);
        final LinearLayout.LayoutParams subtitleParams = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        subtitleParams.topMargin = dp(2);
        card.addView(subtitle, subtitleParams);

        playCard = card;
        return card;
    }

    private View buildPadSettingsCard() {
        final LinearLayout card = Ui.column(this);
        card.setBackground(Ui.card(this));
        card.setPadding(dp(16), dp(14), dp(16), dp(14));

        card.addView(Ui.heading(this, "Touch gamepad"));

        final LinearLayout toggleRow = Ui.row(this);
        toggleRow.setPadding(0, dp(10), 0, 0);
        final LinearLayout toggleText = Ui.column(this);
        toggleText.addView(Ui.text(this, "On-screen pad", 13f, Ui.TEXT, Ui.medium(this)));
        toggleText.addView(Ui.text(this, "Play without a controller", 10f, Ui.MUTED,
            Ui.body(this)));
        toggleRow.addView(toggleText, new LinearLayout.LayoutParams(0,
            ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        final Switch enabled = Ui.toggle(this, padSettings.enabled());
        enabled.setOnCheckedChangeListener((button, value) -> {
            padSettings.setEnabled(value);
            updatePadSummary();
        });
        toggleRow.addView(enabled);
        card.addView(toggleRow);

        card.addView(Ui.divider(this), marginTop(dp(10)));

        final LinearLayout modeRow = Ui.row(this);
        modeRow.setPadding(0, dp(10), 0, 0);
        final LinearLayout modeText = Ui.column(this);
        modeText.addView(Ui.text(this, "Left control", 13f, Ui.TEXT, Ui.medium(this)));
        modeText.addView(Ui.text(this, "D-pad is the PS1 default", 10f, Ui.MUTED,
            Ui.body(this)));
        modeRow.addView(modeText, new LinearLayout.LayoutParams(0,
            ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        final LinearLayout segment = Ui.row(this);
        segment.setBackground(Ui.solid(0xFF0A0D14, 10, this));
        segment.setPadding(dp(3), dp(3), dp(3), dp(3));
        modeButtons = new TextView[2];
        modeButtons[0] = segmentButton("D-PAD");
        modeButtons[1] = segmentButton("ANALOG");
        segment.addView(modeButtons[0], new LinearLayout.LayoutParams(dp(58), dp(28)));
        segment.addView(modeButtons[1], new LinearLayout.LayoutParams(dp(64), dp(28)));
        modeButtons[0].setOnClickListener(view -> {
            padSettings.setMode(GamepadSettings.MODE_DPAD);
            updateModeButtons();
            updatePadSummary();
        });
        modeButtons[1].setOnClickListener(view -> {
            padSettings.setMode(GamepadSettings.MODE_ANALOG);
            updateModeButtons();
            updatePadSummary();
        });
        modeRow.addView(segment);
        card.addView(modeRow);

        sliderRow(card, "Opacity", 70,
            Math.round((padSettings.opacity() - GamepadSettings.MIN_OPACITY) * 100f),
            GamepadSettings.MIN_OPACITY, value -> {
                padSettings.setOpacity(GamepadSettings.MIN_OPACITY + value / 100f);
                updatePadSummary();
            });

        sliderRow(card, "Size", 55,
            Math.round((padSettings.scale() - GamepadSettings.MIN_SCALE) * 100f),
            GamepadSettings.MIN_SCALE, value -> {
                padSettings.setScale(GamepadSettings.MIN_SCALE + value / 100f);
                updatePadSummary();
            });

        sliderRow(card, "Stick deadzone", 35,
            Math.round((padSettings.deadzone() - GamepadSettings.MIN_DEADZONE) * 100f),
            GamepadSettings.MIN_DEADZONE, value ->
                padSettings.setDeadzone(GamepadSettings.MIN_DEADZONE + value / 100f));

        card.addView(Ui.divider(this), marginTop(dp(4)));

        card.addView(switchRow("Haptics", "Vibrate on pad presses",
            padSettings.haptics(), padSettings::setHaptics));
        card.addView(switchRow("Hide with controller",
            "Put the pad away when a gamepad is connected",
            padSettings.hideWithController(), padSettings::setHideWithController));

        updateModeButtons();
        updatePadSummary();
        return card;
    }

    private LinearLayout switchRow(final String title, final String subtitle,
                                   final boolean checked, final java.util.function.Consumer<Boolean> onChange) {
        final LinearLayout row = Ui.row(this);
        row.setPadding(0, dp(12), 0, 0);

        final LinearLayout labels = Ui.column(this);
        labels.addView(Ui.text(this, title, 12.5f, Ui.TEXT, Ui.medium(this)));
        labels.addView(Ui.text(this, subtitle, 9.5f, Ui.MUTED, Ui.body(this)));
        row.addView(labels, new LinearLayout.LayoutParams(0,
            ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

        final Switch toggle = Ui.toggle(this, checked);
        toggle.setOnCheckedChangeListener((button, value) -> onChange.accept(value));
        row.addView(toggle);
        return row;
    }

    private void sliderRow(final LinearLayout parent, final String label, final int max,
                           final int initial, final float min, final IntConsumer onChange) {
        final LinearLayout head = Ui.row(this);
        head.setPadding(0, dp(12), 0, 0);
        head.addView(Ui.text(this, label, 11.5f, Ui.MUTED, Ui.body(this)),
            new LinearLayout.LayoutParams(0, ViewGroup.LayoutParams.WRAP_CONTENT, 1f));
        final TextView value = Ui.text(this, percent(min + initial / 100f), 11f, Ui.TEXT,
            Ui.mono(this));
        head.addView(value);
        parent.addView(head);

        final SeekBar bar = Ui.slider(this, max, initial);
        bar.setOnSeekBarChangeListener(new SimpleSeekListener(progress -> {
            value.setText(percent(min + progress / 100f));
            onChange.accept(progress);
        }));
        parent.addView(bar, new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, dp(30)));
    }

    private View buildLegalCard() {
        final LinearLayout card = Ui.column(this);
        card.setBackground(Ui.solid(0x660B0E15, 14, this));
        card.setPadding(dp(14), dp(12), dp(14), dp(12));

        final TextView legal = Ui.text(this,
            "Unofficial fan port. No game data is bundled — you supply your own four "
                + "Legend of Dragoon discs. Engine: Severed Chains (ISC).",
            9.5f, Ui.FAINT, Ui.body(this));
        legal.setLineSpacing(dp(1), 1f);
        card.addView(legal);

        final TextView version = Ui.text(this,
            "Severed Chains Mobile 1.0 · Android " + android.os.Build.VERSION.RELEASE,
            9f, Ui.FAINT, Ui.mono(this));
        final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.WRAP_CONTENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = dp(6);
        card.addView(version, params);
        return card;
    }

    private TextView segmentButton(final String label) {
        final TextView button = Ui.text(this, label, 9.5f, Ui.MUTED, Ui.medium(this));
        button.setLetterSpacing(0.08f);
        button.setGravity(Gravity.CENTER);
        return button;
    }

    // -------------------------------------------------------------- behaviour

    private void refresh() {
        final List<File> files = store.getImportedFiles();
        final Map<String, File> byId = new LinkedHashMap<>();
        for (final File file : files) {
            final String id = GameDataInspector.identify(file);
            if (id != null && !byId.containsKey(id)) {
                byId.put(id, file);
            }
        }

        int ready = 0;
        for (int i = 0; i < discRows.size(); i++) {
            final File file = byId.get(DISC_IDS[i]);
            discRows.get(i).bind(file);
            if (file != null) {
                ready++;
            }
        }

        discCount.setText(ready + " / 4");
        discCount.setTextColor(ready == 4 ? Ui.GREEN : Ui.MUTED);

        final boolean complete = ready == 4;
        playCard.setEnabled(complete);
        playCard.setAlpha(complete ? 1f : 0.42f);
        playTitle.setText(complete ? "PLAY" : "NO DISCS");

        if (complete) {
            statusLine.setText("All four discs recognised. Ready to unpack and play.");
        } else if (files.isEmpty()) {
            statusLine.setText("Select the four disc images (BIN/CUE or ISO) you own. "
                + "They are copied into app storage and never uploaded.");
        } else {
            statusLine.setText("Recognised " + ready + " of 4 discs. Import the missing "
                + "disc(s) to continue.");
        }

        storageLine.setText(storageSummary(files));
        updatePadSummary();
    }

    private void updatePadSummary() {
        if (padSummary == null) {
            return;
        }
        if (!padSettings.enabled()) {
            padSummary.setText("Touch pad off · use a controller");
            return;
        }
        final String mode = padSettings.mode() == GamepadSettings.MODE_ANALOG
            ? "Analog stick" : "D-pad";
        padSummary.setText(String.format(Locale.ROOT,
            "Touch pad on · %s · %s opacity · %s size",
            mode, percent(padSettings.opacity()), percent(padSettings.scale())));
    }

    private void updateModeButtons() {
        if (modeButtons == null) {
            return;
        }
        final boolean analog = padSettings.mode() == GamepadSettings.MODE_ANALOG;
        styleSegment(modeButtons[0], !analog);
        styleSegment(modeButtons[1], analog);
    }

    private void styleSegment(final TextView button, final boolean selected) {
        button.setTextColor(selected ? 0xFFFFFFFF : Ui.MUTED);
        button.setBackground(selected
            ? Ui.solid(Ui.BLUE, 8, this)
            : Ui.solid(0x00000000, 8, this));
    }

    private void play() {
        if (!store.hasCompleteDiscSet()) {
            statusLine.setText("Import all four discs before starting.");
            return;
        }
        startActivity(new Intent(this, GameActivity.class));
    }

    private void pickDiscs() {
        final Intent intent = new Intent(Intent.ACTION_OPEN_DOCUMENT);
        intent.addCategory(Intent.CATEGORY_OPENABLE);
        intent.setType("*/*");
        intent.putExtra(Intent.EXTRA_ALLOW_MULTIPLE, true);
        try {
            startActivityForResult(intent, REQUEST_IMPORT);
        } catch (final Exception exception) {
            statusLine.setText("No file picker available: " + exception.getMessage());
        }
    }

    @Override
    protected void onActivityResult(final int requestCode, final int resultCode,
                                    final Intent data) {
        super.onActivityResult(requestCode, resultCode, data);
        if (requestCode != REQUEST_IMPORT || resultCode != RESULT_OK || data == null) {
            return;
        }

        busy.setVisibility(View.VISIBLE);
        importButton.setEnabled(false);
        statusLine.setText("Copying disc images into app storage. Keep the app open…");
        new Thread(() -> {
            try {
                final List<File> imported = store.importDocuments(data);
                runOnUiThread(() -> {
                    busy.setVisibility(View.GONE);
                    importButton.setEnabled(true);
                    refresh();
                    if (!store.hasCompleteDiscSet()) {
                        statusLine.setText("Copied " + imported.size()
                            + " file(s). Import the remaining disc(s).");
                    }
                });
            } catch (final IOException | SecurityException exception) {
                runOnUiThread(() -> {
                    busy.setVisibility(View.GONE);
                    importButton.setEnabled(true);
                    statusLine.setText("Import failed: " + exception.getMessage());
                });
            }
        }, "disc-import").start();
    }

    private void confirmClear() {
        new AlertDialog.Builder(this)
            .setTitle("Remove imported data?")
            .setMessage("This deletes the copied discs and the unpacked game data. "
                + "Saves are kept.")
            .setNegativeButton("Cancel", null)
            .setPositiveButton("Remove", (dialog, which) -> clearImported())
            .show();
    }

    private void clearImported() {
        busy.setVisibility(View.VISIBLE);
        statusLine.setText("Removing imported discs and extracted data…");
        new Thread(() -> {
            deleteChildren(store.getDataDirectory());
            deleteChildren(EngineBootstrap.storage().extractedFiles());
            runOnUiThread(() -> {
                busy.setVisibility(View.GONE);
                refresh();
                statusLine.setText("Imported data removed.");
            });
        }, "disc-clear").start();
    }

    private void deleteChildren(final File directory) {
        final File[] children = directory.listFiles();
        if (children == null) {
            return;
        }
        for (final File child : children) {
            deleteRecursive(child);
        }
    }

    private void deleteRecursive(final File file) {
        if (file.isDirectory()) {
            final File[] children = file.listFiles();
            if (children != null) {
                for (final File child : children) {
                    deleteRecursive(child);
                }
            }
        }
        //noinspection ResultOfMethodCallIgnored
        file.delete();
    }

    private String storageSummary(final List<File> files) {
        long used = 0;
        for (final File file : files) {
            used += file.length();
        }
        final long total;
        try {
            final StatFs stat = new StatFs(store.getDataDirectory().getAbsolutePath());
            total = stat.getAvailableBytes();
        } catch (final Exception exception) {
            return formatBytes(used) + " imported";
        }
        return formatBytes(used) + " imported · " + formatBytes(total) + " free";
    }

    private static String formatBytes(final long bytes) {
        if (bytes < 1024L * 1024L) {
            return (bytes / 1024L) + " KiB";
        }
        if (bytes < 1024L * 1024L * 1024L) {
            return String.format(Locale.ROOT, "%.1f MiB", bytes / (1024.0 * 1024.0));
        }
        return String.format(Locale.ROOT, "%.2f GiB", bytes / (1024.0 * 1024.0 * 1024.0));
    }

    private static String percent(final float value) {
        return Math.round(value * 100f) + "%";
    }

    private int dp(final float value) {
        return Ui.dp(this, value);
    }

    private LinearLayout.LayoutParams marginTop(final int pixels) {
        final LinearLayout.LayoutParams params = new LinearLayout.LayoutParams(
            ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.WRAP_CONTENT);
        params.topMargin = pixels;
        return params;
    }

    private static final class SimpleSeekListener implements SeekBar.OnSeekBarChangeListener {
        private final IntConsumer consumer;

        SimpleSeekListener(final IntConsumer consumer) {
            this.consumer = consumer;
        }

        @Override
        public void onProgressChanged(final SeekBar bar, final int progress,
                                      final boolean fromUser) {
            consumer.accept(progress);
        }

        @Override
        public void onStartTrackingTouch(final SeekBar bar) {
        }

        @Override
        public void onStopTrackingTouch(final SeekBar bar) {
        }
    }

    private final class DiscRow {
        private final int index;
        private final LinearLayout root;
        private final View dot;
        private final TextView title;
        private final TextView detail;
        private final TextView state;

        DiscRow(final int index) {
            this.index = index;
            root = Ui.row(LauncherActivity.this);
            root.setBackground(Ui.solid(0xFF0A0D14, 10, LauncherActivity.this));
            root.setPadding(dp(10), dp(6), dp(10), dp(6));

            dot = new View(LauncherActivity.this);
            dot.setBackground(Ui.circle(Ui.FAINT));
            root.addView(dot, new LinearLayout.LayoutParams(dp(8), dp(8)));

            final LinearLayout text = Ui.column(LauncherActivity.this);
            text.setPadding(dp(10), 0, 0, 0);
            title = Ui.text(LauncherActivity.this, "DISC " + (index + 1), 12f, Ui.TEXT,
                Ui.medium(LauncherActivity.this));
            detail = Ui.text(LauncherActivity.this, DISC_IDS[index] + " · not imported",
                9f, Ui.FAINT, Ui.mono(LauncherActivity.this));
            detail.setSingleLine(true);
            detail.setEllipsize(TextUtils.TruncateAt.MIDDLE);
            text.addView(title);
            text.addView(detail);
            root.addView(text, new LinearLayout.LayoutParams(0,
                ViewGroup.LayoutParams.WRAP_CONTENT, 1f));

            state = Ui.text(LauncherActivity.this, "MISSING", 9f, Ui.FAINT,
                Ui.medium(LauncherActivity.this));
            state.setLetterSpacing(0.12f);
            root.addView(state);
        }

        void bind(final File file) {
            if (file != null) {
                dot.setBackground(Ui.circle(Ui.GREEN));
                detail.setText(DISC_IDS[index] + " · " + file.getName());
                detail.setTextColor(Ui.MUTED);
                state.setText("READY");
                state.setTextColor(Ui.GREEN);
            } else {
                dot.setBackground(Ui.circle(Ui.FAINT));
                detail.setText(DISC_IDS[index] + " · not imported");
                detail.setTextColor(Ui.FAINT);
                state.setText("MISSING");
                state.setTextColor(Ui.FAINT);
            }
        }
    }
}
