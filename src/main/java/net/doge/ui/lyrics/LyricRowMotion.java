package net.doge.ui.lyrics;

// 独立的歌词行弹簧计算，不读取 Swing 组件或分配逐行对象。
final class LyricRowMotion {
    // 动画物理计算允许的最大单步时间(秒)
    private static final double MAX_STEP = 1.0 / 120.0;
    // 位置接近目标的容差(像素)
    private static final double EPS_Y = 0.15;
    // 速度接近静止的容差(像素/秒)
    private static final double EPS_V = 0.6;

    private static final double STIFFNESS = 135;
    private static final double DAMPING = 17.5;

    // 分步积分，避免掉帧后使用过大步长。
    static int steps(double dt) {
        return Math.max(1, (int) Math.ceil(dt / MAX_STEP));
    }

    // 行目标始终为公共起点加行高前缀和。按帧只计算一次起点。
    static boolean advance(double[] y, double[] v, double[] delay, double[] prefix, double origin,
                           int steps, double sub) {
        for (int s = 0; s < steps; s++) {
            for (int i = 0; i < y.length; i++) {
                if (delay[i] > 0) {
                    delay[i] = Math.max(0, delay[i] - sub);
                } else {
                    double target = origin + prefix[i];
                    double a = STIFFNESS * (target - y[i]) - DAMPING * v[i];
                    v[i] += a * sub;
                    y[i] += v[i] * sub;
                    if (Math.abs(target - y[i]) < EPS_Y && Math.abs(v[i]) < EPS_V) {
                        y[i] = target;
                        v[i] = 0;
                    }
                }
            }
        }
        for (int i = 0; i < y.length; i++) {
            if (delay[i] > 0 || v[i] != 0 || Math.abs((origin + prefix[i]) - y[i]) > EPS_Y) {
                return true;
            }
        }
        return false;
    }
}
