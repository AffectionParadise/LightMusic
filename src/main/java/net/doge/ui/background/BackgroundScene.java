package net.doge.ui.background;

// 子场景默认继承全局配置，运动幅度按阅读需求衰减。
public enum BackgroundScene {
    GLOBAL(1), MAIN(.55), PLAYBACK(1), FOLIA(.22), DIALOG(0), MINI(0);

    public final double motion;

    BackgroundScene(double motion) {
        this.motion = motion;
    }
}
