package net.doge.platform.window;

// 离屏验证合成器收到的矩形只覆盖圆角内侧，不依赖 X 服务器。
public final class X11GlassChecks {
    public static void main(String[] args) {
        check(256, 180, 12, 9);
        check(512, 360, 24, 18);
        check(135, 75, 0, 0);
        check(30, 36, 12, 9);
        if (X11Glass.region(20, 20, 12, 9).length != 0) throw new AssertionError("empty surface");
    }

    private static void check(int width, int height, int pad, int radius) {
        int[] rectangles = X11Glass.region(width, height, pad, radius);
        if (rectangles.length % 4 != 0 || rectangles.length > 4 * (2 * radius + 1))
            throw new AssertionError("rectangle count");
        int r = Math.min(radius, Math.min(width, height) / 2 - pad);
        int next = pad;
        for (int i = 0; i < rectangles.length; i += 4) {
            int left = rectangles[i], top = rectangles[i + 1], w = rectangles[i + 2], h = rectangles[i + 3];
            if (left < pad || w <= 0 || 2 * left + w != width || top != next || h <= 0)
                throw new AssertionError("invalid extent");
            for (int y = top; y < top + h; y++) {
                for (int x = 0; x < width; x++) {
                    double dx = Math.max(0, pad + r - Math.min(x + .5, width - x - .5));
                    double dy = Math.max(0, pad + r - Math.min(y + .5, height - y - .5));
                    if ((x >= left && x < left + w) != (dx * dx + dy * dy <= r * r))
                        throw new AssertionError("blur spills outside rounded surface");
                }
            }
            next += h;
        }
        if (next != height - pad) throw new AssertionError("incomplete blur region");
    }
}
