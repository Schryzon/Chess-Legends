package chesslegends.ui;

import java.io.BufferedInputStream;
import java.io.ByteArrayInputStream;
import java.io.File;
import java.io.InputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.EnumMap;
import java.util.Map;
import javax.sound.sampled.AudioFormat;
import javax.sound.sampled.AudioInputStream;
import javax.sound.sampled.AudioSystem;
import javax.sound.sampled.Clip;

// Pure JDK javax.sound.sampled audio player with a 2-voice Clip ring per cue for overlap-safe playback.
public final class SoundEffects {

    public enum Cue {
        MOVE("assets/sounds/move-self.wav"),
        CAPTURE("assets/sounds/capture.wav"),
        NOTIFY("assets/sounds/notify.wav"),
        VICTORY("assets/sounds/victory.wav"),
        DEFEAT("assets/sounds/defeat.wav");

        private final String relativePath;

        Cue(String relativePath) {
            this.relativePath = relativePath;
        }

        public String getRelativePath() {
            return relativePath;
        }
    }

    private static final int VOICES_PER_CUE = 2;

    private final Map<Cue, VoiceRing> rings = new EnumMap<>(Cue.class);
    private volatile boolean muted;

    public SoundEffects() {
        for (Cue cue : Cue.values()) {
            VoiceRing ring = loadVoiceRing(cue.getRelativePath());
            if (ring != null) {
                rings.put(cue, ring);
            }
        }
    }

    public boolean isMuted() {
        return muted;
    }

    public void setMuted(boolean muted) {
        this.muted = muted;
    }

    public void play(Cue cue) {
        if (muted || cue == null) {
            return;
        }
        VoiceRing ring = rings.get(cue);
        if (ring != null) {
            ring.playNext();
        }
    }

    public void shutdown() {
        for (VoiceRing ring : rings.values()) {
            ring.closeAll();
        }
        rings.clear();
    }

    private static VoiceRing loadVoiceRing(String relativePath) {
        try (AudioInputStream rawStream = openAudioStream(relativePath)) {
            if (rawStream == null) {
                return null;
            }
            AudioFormat sourceFormat = rawStream.getFormat();
            AudioFormat pcmFormat = new AudioFormat(
                    AudioFormat.Encoding.PCM_SIGNED,
                    sourceFormat.getSampleRate(),
                    16,
                    sourceFormat.getChannels(),
                    sourceFormat.getChannels() * 2,
                    sourceFormat.getSampleRate(),
                    false);
            try (AudioInputStream pcmStream = AudioSystem.getAudioInputStream(pcmFormat, rawStream)) {
                byte[] pcmBytes = pcmStream.readAllBytes();
                Clip[] voices = new Clip[VOICES_PER_CUE];
                for (int i = 0; i < VOICES_PER_CUE; i++) {
                    Clip clip = AudioSystem.getClip();
                    try (AudioInputStream voiceStream = new AudioInputStream(
                            new ByteArrayInputStream(pcmBytes),
                            pcmFormat,
                            pcmBytes.length / pcmFormat.getFrameSize())) {
                        clip.open(voiceStream);
                    }
                    voices[i] = clip;
                }
                return new VoiceRing(voices);
            }
        } catch (Exception | Error ignored) {
            return null;
        }
    }

    private static AudioInputStream openAudioStream(String relativePath) throws Exception {
        File direct = new File(relativePath);
        if (direct.isFile()) {
            return AudioSystem.getAudioInputStream(direct);
        }
        String appPath = System.getProperty("jpackage.app-path");
        if (appPath != null && !appPath.isBlank()) {
            Path appDir = Path.of(appPath).toAbsolutePath().getParent();
            if (appDir != null) {
                Path candidate = appDir.resolve(relativePath);
                if (Files.isRegularFile(candidate)) {
                    return AudioSystem.getAudioInputStream(candidate.toFile());
                }
            }
        }
        InputStream resource = SoundEffects.class.getClassLoader().getResourceAsStream(relativePath);
        if (resource == null) {
            return null;
        }
        return AudioSystem.getAudioInputStream(new BufferedInputStream(resource));
    }

    private static final class VoiceRing {
        private final Clip[] voices;
        private int cursor;

        VoiceRing(Clip[] voices) {
            this.voices = voices;
        }

        synchronized void playNext() {
            if (voices.length == 0) {
                return;
            }
            Clip clip = voices[cursor];
            cursor = (cursor + 1) % voices.length;
            if (clip == null || !clip.isOpen()) {
                return;
            }
            try {
                if (clip.isRunning()) {
                    clip.stop();
                }
                clip.flush();
                clip.setFramePosition(0);
                clip.start();
            } catch (Exception ignored) {
                // Keep UI responsive if an OS audio device disconnects.
            }
        }

        synchronized void closeAll() {
            for (Clip clip : voices) {
                if (clip != null) {
                    try {
                        clip.stop();
                        clip.close();
                    } catch (Exception ignored) {
                        // Ignore close errors during shutdown.
                    }
                }
            }
        }
    }
}
