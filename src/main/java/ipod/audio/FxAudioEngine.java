package ipod.audio;

import ipod.exceptions.TrackFileNotFoundException;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.ReadOnlyDoubleProperty;
import javafx.beans.property.ReadOnlyDoubleWrapper;
import javafx.scene.media.Media;
import javafx.scene.media.MediaException;
import javafx.scene.media.MediaPlayer;
import javafx.util.Duration;

import java.nio.file.Files;
import java.nio.file.Path;

public class FxAudioEngine implements AudioEngine {

    private final ReadOnlyDoubleWrapper progress = new ReadOnlyDoubleWrapper(0);
    private final ReadOnlyBooleanWrapper playing = new ReadOnlyBooleanWrapper(false);
    private MediaPlayer player;
    private Runnable onEnd = () -> { };

    @Override
    public void play(Path file) throws TrackFileNotFoundException {
        if (!Files.exists(file)) {
            throw new TrackFileNotFoundException("Нет файла: " + file);
        }
        stop();
        try {
            MediaPlayer p = new MediaPlayer(new Media(file.toUri().toString()));
            player = p;
            p.currentTimeProperty().addListener((obs, old, time) -> {
                Duration total = p.getTotalDuration();
                if (total != null && !total.isUnknown() && total.toMillis() > 0) {
                    progress.set(time.toMillis() / total.toMillis());
                }
            });
            p.setOnEndOfMedia(() -> {
                playing.set(false);
                progress.set(0);
                onEnd.run();
            });
            p.setOnError(() -> playing.set(false));
            p.play();
            playing.set(true);
        } catch (MediaException e) {
            throw new TrackFileNotFoundException("Формат не поддерживается: " + file.getFileName());
        }
    }

    @Override
    public void pause() {
        if (player != null) {
            player.pause();
            playing.set(false);
        }
    }

    @Override
    public void resume() {
        if (player != null) {
            player.play();
            playing.set(true);
        }
    }

    @Override
    public void seekBy(double seconds) {
        if (player == null) {
            return;
        }
        Duration total = player.getTotalDuration();
        if (total == null || total.isUnknown()) {
            return;
        }
        double max = Math.max(0, total.toSeconds() - 0.5);
        double target = player.getCurrentTime().toSeconds() + seconds;
        player.seek(Duration.seconds(Math.clamp(target, 0, max)));
    }

    @Override
    public void stop() {
        if (player != null) {
            player.stop();
            player.dispose();
            player = null;
        }
        playing.set(false);
        progress.set(0);
    }

    @Override
    public void setOnEnd(Runnable onEnd) {
        this.onEnd = onEnd;
    }

    @Override
    public ReadOnlyDoubleProperty progressProperty() {
        return progress.getReadOnlyProperty();
    }

    @Override
    public ReadOnlyBooleanProperty playingProperty() {
        return playing.getReadOnlyProperty();
    }
}