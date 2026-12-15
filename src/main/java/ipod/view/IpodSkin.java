package ipod.view;

import javafx.geometry.VPos;
import javafx.scene.Cursor;
import javafx.scene.Group;
import javafx.scene.Node;
import javafx.scene.paint.Color;
import javafx.scene.paint.CycleMethod;
import javafx.scene.paint.LinearGradient;
import javafx.scene.paint.RadialGradient;
import javafx.scene.paint.Stop;
import javafx.scene.shape.Circle;
import javafx.scene.shape.Polygon;
import javafx.scene.shape.Rectangle;
import javafx.scene.text.Font;
import javafx.scene.text.FontWeight;
import javafx.scene.text.Text;

/** Рисует корпус iPod и колесо фигурами JavaFX (картинка не нужна). */
public final class IpodSkin {

    public static final double WIDTH = 522;
    public static final double HEIGHT = 862;

    // область, где лежит экран (используется и в ipod.fxml)
    public static final double SCREEN_X = 42;
    public static final double SCREEN_Y = 44;
    public static final double SCREEN_W = 438;
    public static final double SCREEN_H = 334;

    private IpodSkin() { }

    /** Корпус + тёмная рамка экрана. Добавлять ПОД экран. */
    public static Node body() {
        Rectangle shell = new Rectangle(0, 0, WIDTH, HEIGHT);
        shell.setArcWidth(56);
        shell.setArcHeight(56);
        shell.setFill(new LinearGradient(0, 0, 1, 0, true, CycleMethod.NO_CYCLE,
                new Stop(0.00, Color.web("#9c9c9e")),
                new Stop(0.06, Color.web("#e9e9eb")),
                new Stop(0.50, Color.web("#dcdcde")),
                new Stop(0.94, Color.web("#e9e9eb")),
                new Stop(1.00, Color.web("#9c9c9e"))));
        shell.setStroke(Color.web("#8a8a8c"));
        shell.setStrokeWidth(1.5);

        Rectangle shade = new Rectangle(0, 0, WIDTH, HEIGHT);
        shade.setArcWidth(56);
        shade.setArcHeight(56);
        shade.setFill(new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0.0, Color.rgb(255, 255, 255, 0.35)),
                new Stop(0.6, Color.rgb(255, 255, 255, 0.0)),
                new Stop(1.0, Color.rgb(0, 0, 0, 0.14))));

        Rectangle bezel = new Rectangle(36, 38, 450, 346);
        bezel.setArcWidth(16);
        bezel.setArcHeight(16);
        bezel.setFill(Color.web("#2d2d2d"));
        bezel.setStroke(Color.web("#1a1a1a"));

        Group g = new Group(shell, shade, bezel);
        g.setMouseTransparent(true);
        return g;
    }

    /** Блик поверх экрана. Добавлять ПОСЛЕ экрана. */
    public static Node glare() {
        Polygon p = new Polygon(
                SCREEN_X, SCREEN_Y,
                305, SCREEN_Y,
                145, SCREEN_Y + SCREEN_H,
                SCREEN_X, SCREEN_Y + SCREEN_H);
        p.setFill(new LinearGradient(0, 0, 1, 0, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.rgb(255, 255, 255, 0.22)),
                new Stop(1, Color.rgb(255, 255, 255, 0.04))));
        p.setMouseTransparent(true);
        return p;
    }

    /** Колесо: кольцо, центральная кнопка и надписи. На группу вешаются обработчики мыши. */
    public static Group wheel() {
        double cx = WheelGesture.CX;
        double cy = WheelGesture.CY;

        Circle ring = new Circle(cx, cy, WheelGesture.OUTER);
        ring.setFill(new RadialGradient(0, 0, 0.5, 0.5, 0.5, true, CycleMethod.NO_CYCLE,
                new Stop(0.35, Color.web("#fdfdfd")),
                new Stop(1.00, Color.web("#e3e3e5"))));
        ring.setStroke(Color.web("#c2c2c4"));
        ring.setStrokeWidth(1.5);

        Circle center = new Circle(cx, cy, WheelGesture.INNER);
        center.setFill(new LinearGradient(0, 0, 0, 1, true, CycleMethod.NO_CYCLE,
                new Stop(0, Color.web("#b8b8ba")),
                new Stop(1, Color.web("#f9f9f9"))));
        center.setStroke(Color.web("#c6c6c8"));

        Group g = new Group(ring, center,
                label("MENU", cx, cy - WheelGesture.OUTER + 32, 24),
                label("|◀◀", cx - 125, cy, 20),
                label("▶▶|", cx + 125, cy, 20),
                label("▶ ❚❚", cx, cy + WheelGesture.OUTER - 32, 20));
        g.setCursor(Cursor.HAND);
        return g;
    }

    private static Text label(String s, double x, double y, double size) {
        Text t = new Text(s);
        t.setFont(Font.font("System", FontWeight.BOLD, size));
        t.setFill(Color.web("#8d8d90"));
        t.setTextOrigin(VPos.CENTER);
        t.setX(x - t.getLayoutBounds().getWidth() / 2);
        t.setY(y);
        return t;
    }
}