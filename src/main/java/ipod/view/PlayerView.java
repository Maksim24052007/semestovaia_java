package ipod.view;

import ipod.model.Track;
import ipod.viewmodel.PlayerViewModel;
import javafx.beans.binding.Bindings;
import javafx.collections.ListChangeListener;
import javafx.fxml.FXML;
import javafx.scene.control.Label;
import javafx.scene.control.ListView;
import javafx.scene.control.ProgressBar;
import javafx.scene.input.MouseButton;
import javafx.scene.input.MouseEvent;
import javafx.scene.input.ScrollEvent;
import javafx.scene.layout.VBox;
import javafx.scene.Node;
import javafx.scene.layout.Pane;
import javafx.animation.Animation;
import javafx.animation.KeyFrame;
import javafx.animation.PauseTransition;
import javafx.animation.Timeline;
import javafx.util.Duration;

public class PlayerView {

    @FXML private Label titleLabel;
    @FXML private Label playIcon;
    @FXML private Label trackTitle;
    @FXML private Label trackArtist;
    @FXML private Label trackAlbum;
    @FXML private Label messageLabel;
    @FXML private ListView<String> menuList;
    @FXML private VBox nowPlayingBox;
    @FXML private ProgressBar progressBar;
    @FXML private Pane root;

    private final PlayerViewModel vm;
    private final WheelGesture wheel = new WheelGesture();
    private static final Duration HOLD_DELAY = Duration.millis(400);  // сколько держать до начала перемотки
    private static final Duration SEEK_TICK = Duration.millis(150);   // как часто перематывать

    private final PauseTransition holdTimer = new PauseTransition(HOLD_DELAY);
    private Timeline seekTimer;
    private int seekDirection;
    private boolean seeking;

    public PlayerView(PlayerViewModel vm) {
        this.vm = vm;
    }

    @FXML
    private void initialize() {
        holdTimer.setOnFinished(e -> {
            seeking = true;
            seekTimer.play();
        });
        seekTimer = new Timeline(new KeyFrame(SEEK_TICK, e -> vm.seek(seekDirection)));
        seekTimer.setCycleCount(Animation.INDEFINITE);
        titleLabel.textProperty().bind(vm.titleProperty());
        messageLabel.textProperty().bind(vm.messageProperty());
        progressBar.progressProperty().bind(vm.progressProperty());

        menuList.setItems(vm.getLines());
        menuList.visibleProperty().bind(vm.nowPlayingVisibleProperty().not());
        nowPlayingBox.visibleProperty().bind(vm.nowPlayingVisibleProperty());

        vm.selectedProperty().addListener((obs, old, now) -> highlight(now.intValue()));
        vm.getLines().addListener((ListChangeListener<String>) c -> highlight(vm.selectedProperty().get()));

        playIcon.textProperty().bind(Bindings.createStringBinding(() -> {
            if (vm.currentProperty().get() == null) {
                return "";
            }
            return vm.playingProperty().get() ? "▶" : "❚❚";
        }, vm.currentProperty(), vm.playingProperty()));

        trackTitle.textProperty().bind(Bindings.createStringBinding(
                () -> field(vm.currentProperty().get(), 0), vm.currentProperty()));
        trackArtist.textProperty().bind(Bindings.createStringBinding(
                () -> field(vm.currentProperty().get(), 1), vm.currentProperty()));
        trackAlbum.textProperty().bind(Bindings.createStringBinding(
                () -> field(vm.currentProperty().get(), 2), vm.currentProperty()));

        highlight(0);
        // корпус рисуем под экраном, блик и колесо поверх
        root.getChildren().add(0, IpodSkin.body());

        Node wheelNode = IpodSkin.wheel();
        wheelNode.setOnMousePressed(this::onWheelPressed);
        wheelNode.setOnMouseDragged(this::onWheelDragged);
        wheelNode.setOnMouseReleased(this::onWheelReleased);
        wheelNode.setOnScroll(this::onWheelScroll);
        root.getChildren().addAll(IpodSkin.glare(), wheelNode);
    }

    private static String field(Track t, int which) {
        if (t == null) {
            return which == 0 ? "Ничего не играет" : "";
        }
        return switch (which) {
            case 0 -> t.getTitle();
            case 1 -> t.getArtist();
            default -> t.getAlbum() == null ? "" : t.getAlbum();
        };
    }

    private void highlight(int index) {
        if (index >= 0 && index < menuList.getItems().size()) {
            menuList.getSelectionModel().select(index);
            menuList.scrollTo(Math.max(0, index - 3));
        } else {
            menuList.getSelectionModel().clearSelection();
        }
    }

    // ---------- обработчики колеса ----------

    @FXML
    private void onWheelPressed(MouseEvent e) {
        if (e.getButton() != MouseButton.PRIMARY) {
            return;
        }
        wheel.press(e.getX(), e.getY());

        WheelGesture.Zone zone = wheel.zoneAt(e.getX(), e.getY());
        if (zone == WheelGesture.Zone.NEXT || zone == WheelGesture.Zone.PREVIOUS) {
            seekDirection = zone == WheelGesture.Zone.NEXT ? 1 : -1;
            seeking = false;
            holdTimer.playFromStart();
        }
    }

    @FXML
    private void onWheelDragged(MouseEvent e) {
        if (e.getButton() != MouseButton.PRIMARY) {
            return;
        }
        int steps = wheel.drag(e.getX(), e.getY());
        if (wheel.isDragging()) {
            stopHold();          // это прокрутка меню, а не удержание кнопки
        }
        if (steps != 0) {
            vm.scroll(steps);
        }
    }

    @FXML
    private void onWheelReleased(MouseEvent e) {
        if (e.getButton() != MouseButton.PRIMARY) {
            return;
        }
        boolean wasSeeking = seeking;
        stopHold();
        WheelGesture.Zone zone = wheel.release();
        if (wasSeeking) {
            return;              // отпустили после перемотки, больше ничего не делаем
        }
        switch (zone) {
            case MENU -> vm.menu();
            case PLAY_PAUSE -> vm.playPause();
            case CENTER -> vm.select();
            case NEXT -> {
                if (e.getClickCount() == 2) vm.next();
            }
            case PREVIOUS -> {
                if (e.getClickCount() == 2) vm.previous();
            }
            default -> { }
        }
    }

    private void stopHold() {
        holdTimer.stop();
        seekTimer.stop();
        seeking = false;
    }

    @FXML
    private void onWheelScroll(ScrollEvent e) {
        vm.scroll(e.getDeltaY() > 0 ? -1 : 1);
    }
}