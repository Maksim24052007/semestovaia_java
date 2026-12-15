package ipod;

import com.google.gson.Gson;
import ipod.audio.AudioEngine;
import ipod.audio.FxAudioEngine;
import ipod.db.MusicRepository;
import ipod.exceptions.StorageException;
import ipod.model.Track;
import ipod.view.PlayerView;
import ipod.viewmodel.PlayerViewModel;
import javafx.application.Application;
import javafx.fxml.FXMLLoader;
import javafx.scene.Group;
import javafx.scene.Scene;
import javafx.scene.input.KeyEvent;
import javafx.scene.layout.Pane;
import javafx.scene.transform.Scale;
import javafx.stage.Stage;

import java.io.IOException;
import java.io.Reader;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;

public class App extends Application {

    private static final double SCALE = 0.5;

    private MusicRepository repo;
    private AudioEngine engine;

    @Override
    public void start(Stage stage) throws Exception {
        repo = new MusicRepository("jdbc:h2:./data/ipod");
        repo.importTracks(loadTracks(Path.of("tracks.json")));

        engine = new FxAudioEngine();
        PlayerViewModel vm = new PlayerViewModel(repo, engine, Path.of("music"));

        FXMLLoader loader = new FXMLLoader(getClass().getResource("/ipod/ipod.fxml"));
        loader.setControllerFactory(type -> new PlayerView(vm));
        Pane root = loader.load();
        root.getTransforms().add(new Scale(SCALE, SCALE));

        Scene scene = new Scene(new Group(root));
        scene.addEventFilter(KeyEvent.KEY_PRESSED, e -> {
            switch (e.getCode()) {
                case UP -> vm.scroll(-1);
                case DOWN -> vm.scroll(1);
                case ENTER -> vm.select();
                case ESCAPE, BACK_SPACE -> vm.menu();
                case LEFT -> vm.previous();
                case RIGHT -> vm.next();
                case SPACE -> vm.playPause();
                default -> { return; }
            }
            e.consume();
        });

        stage.setTitle("iPod Classic");
        stage.setResizable(false);
        stage.setScene(scene);
        stage.show();
    }

    private List<Track> loadTracks(Path path) {
        try (Reader reader = Files.newBufferedReader(path)) {
            Track[] array = new Gson().fromJson(reader, Track[].class);
            return array == null ? List.of() : Arrays.asList(array);
        } catch (IOException e) {
            throw new StorageException("Не удалось прочитать " + path, e);
        }
    }

    @Override
    public void stop() {
        if (engine != null) engine.stop();
        if (repo != null) repo.close();
    }
}