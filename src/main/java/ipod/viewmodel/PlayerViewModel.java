package ipod.viewmodel;

import ipod.audio.AudioEngine;
import ipod.db.MusicRepository;
import ipod.exceptions.StorageException;
import ipod.exceptions.TrackFileNotFoundException;
import ipod.model.Track;
import javafx.beans.property.ReadOnlyBooleanProperty;
import javafx.beans.property.ReadOnlyBooleanWrapper;
import javafx.beans.property.ReadOnlyDoubleProperty;
import javafx.beans.property.ReadOnlyIntegerProperty;
import javafx.beans.property.ReadOnlyIntegerWrapper;
import javafx.beans.property.ReadOnlyObjectProperty;
import javafx.beans.property.ReadOnlyObjectWrapper;
import javafx.beans.property.ReadOnlyStringProperty;
import javafx.beans.property.ReadOnlyStringWrapper;
import javafx.collections.FXCollections;
import javafx.collections.ObservableList;

import java.nio.file.Path;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Deque;
import java.util.List;
import java.util.stream.IntStream;

public class PlayerViewModel {

    private record Entry(String label, Runnable action) { }

    private static final class Screen {
        final String title;
        final List<Entry> entries;
        final boolean nowPlaying;
        int selected;

        Screen(String title, List<Entry> entries, boolean nowPlaying) {
            this.title = title;
            this.entries = entries;
            this.nowPlaying = nowPlaying;
        }
    }

    private final MusicRepository repo;
    private final AudioEngine engine;
    private final Path musicDir;

    private final Deque<Screen> stack = new ArrayDeque<>();
    private List<Track> queue = new ArrayList<>();
    private int queueIndex = -1;

    private final ReadOnlyStringWrapper title = new ReadOnlyStringWrapper("iPod");
    private final ObservableList<String> lines = FXCollections.observableArrayList();
    private final ReadOnlyIntegerWrapper selected = new ReadOnlyIntegerWrapper(0);
    private final ReadOnlyBooleanWrapper nowPlayingVisible = new ReadOnlyBooleanWrapper(false);
    private final ReadOnlyObjectWrapper<Track> current = new ReadOnlyObjectWrapper<>();
    private final ReadOnlyStringWrapper message = new ReadOnlyStringWrapper("");

    public PlayerViewModel(MusicRepository repo, AudioEngine engine, Path musicDir) {
        this.repo = repo;
        this.engine = engine;
        this.musicDir = musicDir;
        engine.setOnEnd(this::next);
        push(mainMenu());
    }

    // ---------- свойства для View ----------

    public ReadOnlyStringProperty titleProperty() { return title.getReadOnlyProperty(); }
    public ObservableList<String> getLines() { return lines; }
    public ReadOnlyIntegerProperty selectedProperty() { return selected.getReadOnlyProperty(); }
    public ReadOnlyBooleanProperty nowPlayingVisibleProperty() { return nowPlayingVisible.getReadOnlyProperty(); }
    public ReadOnlyObjectProperty<Track> currentProperty() { return current.getReadOnlyProperty(); }
    public ReadOnlyStringProperty messageProperty() { return message.getReadOnlyProperty(); }
    public ReadOnlyBooleanProperty playingProperty() { return engine.playingProperty(); }
    public ReadOnlyDoubleProperty progressProperty() { return engine.progressProperty(); }

    // ---------- команды (их вызывает View) ----------

    public void scroll(int steps) {
        Screen s = stack.peek();
        if (s == null || s.entries.isEmpty()) {
            return;
        }
        s.selected = Math.clamp(s.selected + steps, 0, s.entries.size() - 1);
        selected.set(s.selected);
    }

    public void select() {
        Screen s = stack.peek();
        if (s == null || s.entries.isEmpty()) {
            return;
        }
        s.entries.get(s.selected).action().run();
    }

    public void menu() {
        if (stack.size() > 1) {
            stack.pop();
            refresh();
        }
    }

    public void playPause() {
        if (current.get() == null) {
            message.set("Выберите трек в меню");
        } else if (engine.playingProperty().get()) {
            engine.pause();
        } else {
            engine.resume();
        }
    }

    public void next() {
        if (queue.isEmpty()) {
            return;
        }
        queueIndex = Math.floorMod(queueIndex + 1, queue.size());
        playCurrent();
    }

    public void previous() {
        if (queue.isEmpty()) {
            return;
        }
        queueIndex = Math.floorMod(queueIndex - 1, queue.size());
        playCurrent();
    }

    /** Перемотка при удержании кнопки: direction = 1 вперёд, -1 назад. */
    public void seek(int direction) {
        if (current.get() != null) {
            engine.seekBy(direction * 3.0);   // секунд за один тик (тик = 150 мс)
        }
    }

    // ---------- экраны ----------

    private Screen mainMenu() {
        return new Screen("iPod", List.of(
                new Entry("Music", () -> push(musicMenu())),
                new Entry("Now Playing", () -> push(new Screen("Now Playing", List.of(), true))),
                new Entry("Shuffle Songs", this::shuffle)), false);
    }

    private Screen musicMenu() {
        return new Screen("Music", List.of(
                new Entry("Artists", this::openArtists),
                new Entry("Songs", this::openAllSongs)), false);
    }

    private void openArtists() {
        try {
            List<Entry> entries = repo.findArtists().stream()
                    .map(name -> new Entry(name, () -> openArtist(name)))
                    .toList();
            push(new Screen("Artists", entries, false));
        } catch (StorageException e) {
            message.set("Ошибка базы данных");
        }
    }

    private void openArtist(String name) {
        try {
            push(songsScreen(name, repo.findTracksByArtist(name)));
        } catch (StorageException e) {
            message.set("Ошибка базы данных");
        }
    }

    private void openAllSongs() {
        try {
            push(songsScreen("Songs", repo.findAllTracks()));
        } catch (StorageException e) {
            message.set("Ошибка базы данных");
        }
    }

    private Screen songsScreen(String screenTitle, List<Track> tracks) {
        List<Entry> entries = IntStream.range(0, tracks.size())
                .mapToObj(i -> new Entry(tracks.get(i).getTitle(), () -> startQueue(tracks, i)))
                .toList();
        return new Screen(screenTitle, entries, false);
    }

    private void push(Screen screen) {
        stack.push(screen);
        refresh();
    }

    private void refresh() {
        Screen s = stack.peek();
        title.set(s.title);
        lines.setAll(s.entries.stream().map(Entry::label).toList());
        selected.set(s.selected);
        nowPlayingVisible.set(s.nowPlaying);
        message.set("");
    }

    // ---------- воспроизведение ----------

    private void shuffle() {
        try {
            List<Track> all = new ArrayList<>(repo.findAllTracks());
            if (all.isEmpty()) {
                message.set("В базе нет треков");
                return;
            }
            Collections.shuffle(all);
            startQueue(all, 0);
        } catch (StorageException e) {
            message.set("Ошибка базы данных");
        }
    }

    private void startQueue(List<Track> tracks, int index) {
        queue = new ArrayList<>(tracks);
        queueIndex = index;
        push(new Screen("Now Playing", List.of(), true));
        playCurrent();
    }

    private void playCurrent() {
        Track t = queue.get(queueIndex);
        current.set(t);
        try {
            engine.play(musicDir.resolve(t.getFile()));
            message.set("");
        } catch (TrackFileNotFoundException e) {
            engine.stop();
            message.set(e.getMessage());
        }
    }
}