package ipod.view;

public class WheelGesture {

    public enum Zone { MENU, NEXT, PLAY_PAUSE, PREVIOUS, CENTER, NONE }

    // Координаты колеса, нарисованного в IpodSkin (корпус 522x862).
    public static final double CX = 252;
    public static final double CY = 632;
    public static final double INNER = 58;    // радиус центральной кнопки
    public static final double OUTER = 158;   // внешний радиус колеса

    private static final double STEP = 25;        // градусов на один пункт меню
    private static final double CLICK_LIMIT = 10; // меньше этого пути = клик, а не прокрутка

    private Zone pressZone = Zone.NONE;
    private double lastAngle;
    private double travelled;
    private double accumulated;

    public Zone zoneAt(double x, double y) {
        double r = Math.hypot(x - CX, y - CY);
        if (r > OUTER) {
            return Zone.NONE;
        }
        if (r <= INNER) {
            return Zone.CENTER;
        }
        double deg = angleAt(x, y);
        if (deg >= -135 && deg < -45) return Zone.MENU;
        if (deg >= -45 && deg < 45) return Zone.NEXT;
        if (deg >= 45 && deg < 135) return Zone.PLAY_PAUSE;
        return Zone.PREVIOUS;
    }

    private double angleAt(double x, double y) {
        return Math.toDegrees(Math.atan2(y - CY, x - CX));
    }

    public void press(double x, double y) {
        pressZone = zoneAt(x, y);
        lastAngle = angleAt(x, y);
        travelled = 0;
        accumulated = 0;
    }

    /** Возвращает число шагов прокрутки: >0 по часовой, <0 против. */
    public int drag(double x, double y) {
        if (pressZone == Zone.NONE || pressZone == Zone.CENTER) {
            return 0;
        }
        double a = angleAt(x, y);
        double delta = a - lastAngle;
        if (delta > 180) delta -= 360;
        if (delta < -180) delta += 360;
        lastAngle = a;

        travelled += Math.abs(delta);
        accumulated += delta;
        int steps = (int) (accumulated / STEP);
        accumulated -= steps * STEP;
        return steps;
    }

    /** Если это был клик, возвращает зону нажатия, иначе NONE. */
    public Zone release() {
        Zone result = travelled < CLICK_LIMIT ? pressZone : Zone.NONE;
        pressZone = Zone.NONE;
        return result;
    }

    /** true, если палец уже сдвинулся достаточно, чтобы считать это прокруткой, а не кликом. */
    public boolean isDragging() {
        return travelled >= CLICK_LIMIT;
    }
}