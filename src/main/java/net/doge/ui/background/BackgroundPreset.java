package net.doge.ui.background;

import static net.doge.ui.background.BackgroundSettings.Motion.*;
import static net.doge.ui.background.BackgroundSettings.Param.*;
import static net.doge.ui.background.BackgroundStyle.*;

// 内置配方只改变样式与调整参数，保留用户选择的素材。
public enum BackgroundPreset {
    ORIGINAL, MIST, LIGHT, NIGHT, DAWN, RHYTHM, NEBULA, PURE;

    public BackgroundSettings apply(BackgroundSettings current) {
        BackgroundSettings s = new BackgroundSettings();
        s.source = current.source;
        s.image = current.image;
        s.color = current.color;
        switch (this) {
            case ORIGINAL:
                s.style = BackgroundStyle.ORIGINAL;
                s.motion = OFF;
                s.set(BLUR, 0).set(ZOOM, 100).set(GRAIN, 0).set(VIGNETTE, 0).set(SATURATION, 100);
                break;
            case MIST:
                s.style = SOFT_LIGHT;
                s.motion = DRIFT;
                s.set(BLUR, 66).set(SATURATION, 88).set(CONTRAST, -12);
                break;
            case NIGHT:
                s.style = AURORA;
                s.motion = FLOW;
                s.set(BLUR, 10).set(BRIGHTNESS, -26).set(TEMPERATURE, -25).set(VIGNETTE, 42);
                break;
            case DAWN:
                s.style = MESH;
                s.motion = FLOW;
                s.set(BRIGHTNESS, 14).set(TEMPERATURE, 32).set(SATURATION, 114);
                break;
            case RHYTHM:
                s.style = VINYL;
                s.motion = AUDIO;
                s.set(BLUR, 0).set(VIGNETTE, 32).set(STRENGTH, 80);
                break;
            case NEBULA:
                s.style = FBM;
                s.motion = FLOW;
                s.set(BLUR, 4).set(CONTRAST, 12).set(SATURATION, 135);
                break;
            case PURE:
                s.style = SOLID;
                s.motion = OFF;
                s.set(BLUR, 0).set(GRAIN, 0).set(VIGNETTE, 0).set(SATURATION, 100);
                break;
            case LIGHT:
                break;
        }
        return s;
    }
}
