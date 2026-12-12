package net.doge.ui.theme;

// 控件在原有模型和 UI 上更新颜色，保留选择、焦点及滚动位置
public interface ThemeAware {
    void applyTheme(ThemeColors colors);
}
