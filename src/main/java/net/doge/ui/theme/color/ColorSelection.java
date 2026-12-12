package net.doge.ui.theme.color;

import net.doge.infra.image.HSL;
import net.doge.infra.image.HSV;
import net.doge.infra.image.ColorUtil;

import java.awt.*;

// 当前颜色保留完整 RGB 精度。切换输入模式只换算显示值，不经整数通道回写。
public final class ColorSelection {
    public enum Mode {RGB, HSV, HSL}

    private Mode mode = Mode.RGB;
    private Color color;
    private float hue, saturation, value, hslSaturation, lightness;

    public ColorSelection(Color source) {
        setColor(source);
    }

    public Color color() {
        return color;
    }

    public float hue() {
        return hue;
    }

    public float saturation() {
        return saturation;
    }

    public float value() {
        return value;
    }

    public void setMode(Mode mode) {
        this.mode = mode;
    }

    // 黑色、白色和灰色没有唯一色相，沿用用户最后选择的色相。
    public void setColor(Color next) {
        color = new Color(next.getRGB());
        float[] hsv = Color.RGBtoHSB(next.getRed(), next.getGreen(), next.getBlue(), null);
        if (hsv[1] > 0) hue = hsv[0] * 360;
        saturation = hsv[1] * 100;
        value = hsv[2] * 100;
        updateHsl();
    }

    private void updateHsl() {
        HSL hsl = ColorUtil.colorToHsl(color);
        hslSaturation = hsl.s;
        lightness = hsl.l;
    }

    // 平面和色相条始终按 HSV 操作，在纯黑处也保留饱和度。
    public void setHsv(float h, float s, float v) {
        hue = h;
        saturation = s;
        value = v;
        color = Color.getHSBColor(h / 360, s / 100, v / 100);
        updateHsl();
    }

    public int maximum(int index) {
        return mode == Mode.RGB ? 255 : index == 0 ? 359 : 100;
    }

    public int channel(int index) {
        if (mode == Mode.RGB) return index == 0 ? color.getRed() : index == 1 ? color.getGreen() : color.getBlue();
        if (index == 0) return Math.round(hue) % 360;
        if (mode == Mode.HSV) return Math.round(index == 1 ? saturation : value);
        return Math.round(index == 1 ? hslSaturation : lightness);
    }

    // 只改变当前通道，滑块和输入框共享相同的转换逻辑。
    public void setChannel(int index, int n) {
        if (n < 0 || n > maximum(index)) throw new IllegalArgumentException("Channel value " + n);
        if (mode == Mode.RGB) setColor(sample(index, n));
        else if (mode == Mode.HSV) {
            setHsv(index == 0 ? n : hue, index == 1 ? n : saturation, index == 2 ? n : value);
        } else {
            if (index == 0) hue = n;
            else if (index == 1) hslSaturation = n;
            else lightness = n;
            color = ColorUtil.hslToColor(hue, hslSaturation, lightness);
            float[] hsv = Color.RGBtoHSB(color.getRed(), color.getGreen(), color.getBlue(), null);
            saturation = hsv[1] * 100;
            value = hsv[2] * 100;
        }
    }

    // 轨道颜色按同一组参数采样，不改变选色状态。
    public Color sample(int index, int n) {
        if (mode == Mode.RGB) return new Color(index == 0 ? n : color.getRed(), index == 1 ? n : color.getGreen(),
                index == 2 ? n : color.getBlue());
        float h = index == 0 ? n : hue;
        if (mode == Mode.HSV) return Color.getHSBColor(h / 360, (index == 1 ? n : saturation) / 100,
                (index == 2 ? n : value) / 100);
        return ColorUtil.hslToColor(h, index == 1 ? n : hslSaturation, index == 2 ? n : lightness);
    }
}
