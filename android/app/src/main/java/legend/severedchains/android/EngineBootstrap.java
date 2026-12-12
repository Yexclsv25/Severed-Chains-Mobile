package legend.severedchains.android;

import android.content.Context;

import java.io.IOException;
import java.util.concurrent.atomic.AtomicBoolean;

import legend.core.GamePaths;
import legend.core.audio.AudioBackends;
import legend.core.audio.AndroidAudioBackend;
import legend.core.audio.opus.AndroidFfmpegOpusDecoder;
import legend.core.audio.opus.AndroidMediaCodecOpusEncoder;
import legend.core.audio.opus.OpusDecoders;
import legend.core.audio.opus.OpusEncoders;
import legend.core.renderer.TextureBuilder;
import legend.game.textures.AndroidPngEncoder;
import legend.game.textures.PngWriter;

/**
 * One-time Android host wiring shared by the launcher and the game activity:
 * storage paths, bundled runtime assets, image codecs and audio backends.
 */
public final class EngineBootstrap {
    private static final AtomicBoolean installed = new AtomicBoolean();
    private static volatile AndroidStoragePaths storage;

    private EngineBootstrap() {
    }

    public static synchronized void install(final Context context) {
        final Context app = context.getApplicationContext();
        if (storage == null) {
            storage = new AndroidStoragePaths(app);
            storage.ensureLayout();
            System.setProperty("severed.chains.root", storage.root().getAbsolutePath());
            GamePaths.configure(storage.root().toPath());
        }

        if (!installed.compareAndSet(false, true)) {
            return;
        }

        try {
            BundledRuntimeAssets.install(app, GamePaths.root());
        } catch (final IOException exception) {
            throw new IllegalStateException(
                "Unable to install bundled Severed Chains runtime assets", exception);
        }

        TextureBuilder.setPngDecoder(new AndroidTexturePngDecoder());
        PngWriter.setEncoder(new AndroidPngEncoder());
        AudioBackends.install(AndroidAudioBackend::new);
        OpusDecoders.install(AndroidFfmpegOpusDecoder::new);
        OpusEncoders.install(AndroidMediaCodecOpusEncoder::new);
    }

    public static AndroidStoragePaths storage() {
        final AndroidStoragePaths current = storage;
        if (current == null) {
            throw new IllegalStateException("EngineBootstrap.install() has not run yet");
        }
        return current;
    }
}
