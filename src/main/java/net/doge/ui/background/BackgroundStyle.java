package net.doge.ui.background;

// 可随时间连续变化的样式才需要重绘纹理。
public enum BackgroundStyle {
    ORIGINAL, SOLID, LINEAR, RADIAL, SOFT_LIGHT, FLUID, CLOUD, FBM, AURORA, MESH, VINYL;

    public boolean animated() {
        return this == FLUID || this == CLOUD || this == FBM || this == AURORA || this == MESH;
    }
}
