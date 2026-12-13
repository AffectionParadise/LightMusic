package net.doge.ui;

import net.doge.i18n.I18n;
import net.doge.infra.image.GraphicsUtil;
import net.doge.ui.playback.FloatingPlaybackBar;
import net.doge.ui.shell.CloseWindowOptions;
import net.doge.ui.typography.Fonts;
import net.doge.ui.typography.SwingText;
import net.doge.ui.widget.combobox.CustomComboBox;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.list.CustomList;
import net.doge.ui.widget.list.ListLayoutMetrics;
import net.doge.ui.widget.list.renderer.base.ListCellView;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.ui.widget.panel.GlobalPanel;

import java.awt.*;
import java.awt.image.BufferedImage;
import javax.swing.*;

import static net.doge.infra.image.ScaleUtil.scale;

// 直接运行即可离屏检查热切换、底栏宽度与封面蒙版，无需媒体会话
public final class AppearanceChecks {
    public static void main(String[] args) throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            checkAppearance();
            checkTextRendering();
            checkBar();
            new CoverProbe().checkEdges();
        });
    }

    private static void require(boolean condition, String message) {
        if (!condition) throw new AssertionError(message);
    }

    // 像素字形之外的字符应保留系统回退能力，透明画布使用灰度抗锯齿。
    private static void checkTextRendering() {
        int font = Fonts.currFont;
        Graphics2D canvas = new BufferedImage(120, 40, BufferedImage.TYPE_INT_ARGB).createGraphics();
        try {
            Fonts.setCurrentFont(3);
            require(Fonts.NORMAL.getFamily().contains("Fusion Pixel"), "Pixel face");
            Font logical = new Font(Font.DIALOG, Font.PLAIN, Fonts.FONT_SIZE);
            "汉字音樂𠮷🎵✓∑".codePoints().filter(logical::canDisplay).forEach(cp -> {
                require(Fonts.NORMAL.canDisplay(cp) && Fonts.NORMAL_TINY.canDisplay(cp), "Fallback U+" + Integer.toHexString(cp));
            });
            GraphicsUtil.setup(canvas);
            require(canvas.getRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING) == RenderingHints.VALUE_TEXT_ANTIALIAS_ON,
                    "Transparent text antialiasing");
        } finally {
            canvas.dispose();
            Fonts.setCurrentFont(font);
        }
    }

    // 相同字面量的用户文字保持原样，已选项的文案切换不触发业务事件
    private static void checkAppearance() {
        int language = I18n.getConfiguredLanguageIndex(), font = Fonts.currFont;
        CustomPanel panel = new CustomPanel();
        CustomLabel action = new CustomLabel(I18n.getText("action.save"));
        String name = new String(action.getText());
        CustomLabel track = new CustomLabel(name);
        CustomLabel pages = CustomLabel.formatted("page.summary", 5, 7);
        String raw = "音乐 🎶 <3 & singer";
        CustomLabel title = new CustomLabel(SwingText.renderFontFallback(raw, true, true));
        CustomComboBox<String> combo = new CustomComboBox<>();
        for (String option : CloseWindowOptions.NAMES) combo.addItem(option);
        combo.setSelectedIndex(1);
        int[] changes = {0};
        combo.addActionListener(event -> changes[0]++);
        panel.add(action);
        panel.add(track);
        panel.add(pages);
        panel.add(title);
        panel.add(combo);
        try {
            for (int index = 1; index <= Fonts.NAMES.length; index++) {
                Font previous = Fonts.NORMAL;
                I18n.setConfiguredLanguageIndex((language + index) % I18n.getLanguageNames().length);
                Fonts.setCurrentFont((font + index) % Fonts.NAMES.length);
                UiAppearance.refresh(previous, panel);
                require(action.getText().equals(I18n.getText("action.save")), "Action language");
                require(action.getFont().equals(Fonts.NORMAL), "Font");
                require(name.equals(track.getText()), "User text");
                require(pages.getText().equals(String.format(I18n.getText("page.summary"), 5, 7)), "Pagination");
                require(title.getText().equals(SwingText.renderFontFallback(raw, true, true)), "Font fallback");
                require(combo.getSelectedIndex() == 1 && changes[0] == 0, "Selection");
                require(CloseWindowOptions.NAMES[1].equals(combo.getSelectedItem()), "Option language");
            }
        } finally {
            Fonts.setCurrentFont(font);
            I18n.setConfiguredLanguageIndex(language);
        }
    }

    // 主界面留等宽边距，Folia 收紧到控件可用的宽度，窗口缩放后继续居中
    private static void checkBar() {
        GlobalPanel content = new GlobalPanel();
        JLayeredPane layer = new JLayeredPane();
        layer.add(content);
        FloatingPlaybackBar bar = new FloatingPlaybackBar(content, height -> {
        });
        for (int width : new int[]{220, 240, 320, 140, 110}) {
            JPanel group = new JPanel();
            group.setPreferredSize(new Dimension(scale(width), scale(28)));
            group.setMinimumSize(new Dimension(scale(Math.min(164, width)), scale(24)));
            bar.add(group);
        }
        bar.install(layer);
        for (int width : new int[]{1440, 480, 1000}) {
            content.setSize(scale(width), scale(760));
            bar.setMode(FloatingPlaybackBar.Mode.FULL, false);
            bar.reposition();
            int full = bar.getWidth();
            require(full == content.getWidth() - 2 * scale(14), "Page margins");
            bar.setMode(FloatingPlaybackBar.Mode.COMPACT, false);
            require(bar.getWidth() <= full && (width < 800 || bar.getWidth() < full), "Folia width");
            require(Math.abs(bar.getX() * 2 + bar.getWidth() - content.getWidth()) <= 1, "Centered bar");
            require(!bar.getComponent(0).getBounds().intersects(bar.getComponent(1).getBounds()), "Group overlap");
        }
    }

    private static final class CoverProbe extends ListCellView {
        @Override
        public ListLayoutMetrics metrics(CustomList<?> list) {
            return ListLayoutMetrics.COMMENT;
        }

        @Override
        protected void paintContent(Graphics2D g) {
        }

        // 圆形及圆角封面都应有半透明边缘，缩放时蒙版保持原位
        void checkEdges() {
            BufferedImage source = new BufferedImage(192, 100, BufferedImage.TYPE_INT_RGB);
            for (boolean circle : new boolean[]{true, false}) {
                int previous = -1;
                for (float zoom : new float[]{1f, 1.035f}) {
                    BufferedImage frame = new BufferedImage(96, 96, BufferedImage.TYPE_INT_ARGB);
                    Graphics2D g = frame.createGraphics();
                    artwork(g, new Rectangle(12, 12, 72, 72), source, null, circle, zoom);
                    g.dispose();
                    int partial = 0;
                    for (int y = 12; y < 84; y++)
                        for (int x = 12; x < 84; x++) {
                            int alpha = frame.getRGB(x, y) >>> 24;
                            if (alpha > 0 && alpha < 255) partial++;
                        }
                    require(partial > 0 && (previous < 0 || previous == partial), "Antialiased mask");
                    require(frame.getRGB(12, 12) == 0 && frame.getRGB(48, 48) >>> 24 == 255, "Cover bounds");
                    previous = partial;
                }
            }
        }
    }
}
