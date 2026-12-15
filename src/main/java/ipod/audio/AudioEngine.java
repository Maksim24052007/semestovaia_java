package ipod.audio;

import ipod.exceptions.TrackFileNotFoundException;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyDoubleProperty;

import java.nio.file.Path;

public interface AudioEngine {
    void play(Path file) throws TrackFileNotFoundException;
    void pause();
    void resume();
    void stop();
    void setOnEnd(Runnable onEnd);
    void seekBy(double seconds);   // перемотка: + вперёд, - назад
    ReadOnlyDoubleProperty progressProperty();   // 0..1
    ReadOnlyBooleanProperty playingProperty();
}