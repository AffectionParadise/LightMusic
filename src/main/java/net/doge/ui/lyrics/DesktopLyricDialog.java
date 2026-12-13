package net.doge.ui.lyrics;

import lombok.Getter;
import net.doge.i18n.I18n;
import net.doge.infra.image.GraphicsUtil;
import net.doge.infra.image.ScaleUtil;
import net.doge.lyrics.Statement;
import net.doge.ui.core.IconSizes;
import net.doge.ui.core.SwingUtil;
import net.doge.ui.core.layout.HDFlowLayout;
import net.doge.ui.shell.MainFrame;
import net.doge.ui.theme.Colors;
import net.doge.ui.theme.Theme;
import net.doge.ui.theme.ThemeIcon;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.typography.Fonts;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.button.CustomButton;
import net.doge.ui.widget.dialog.base.BaseDialog;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.panel.CustomPanel;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;

/**
 * @author Doge
 * @description 桌面歌词对话框
 * @date 2021/1/5
 */
public class DesktopLyricDialog extends BaseDialog {
    private int width;
    private Font font = Fonts.NORMAL_HUGE;
    public static final int MIN_FONT_SIZE = Fonts.DEFAULT_DESKTOP_LYRIC_SIZE - 20;
    public static final int MAX_FONT_SIZE = Fonts.DEFAULT_DESKTOP_LYRIC_SIZE + 20;
    private Color bgColor;
    @Getter
    private Statement statement;
    @Getter
    private double ratio;
    @Getter
    private HighlightLyric highlightLyric;
    private boolean rendered;

    private final MainFrame f;
    private Color foreColor;
    private final CustomPanel lyricPanel = new CustomPanel();
    private final LyricLabel lyricLabel = new LyricLabel();
    private final CustomLabel tempLabel = new CustomLabel();
    private final MainPanel mainPanel = new MainPanel();
    private final CustomPanel buttonPanel = new CustomPanel();

    private ImageIcon lockIcon = ThemeIcon.load("window.lock");
    private ImageIcon restoreIcon = ThemeIcon.load("window.recenter");
    private ImageIcon descendTransIcon = ThemeIcon.load("view.opacityDown");
    private ImageIcon ascendTransIcon = ThemeIcon.load("view.opacityUp");
    private ImageIcon decreaseFontIcon = ThemeIcon.load("view.fontSmaller");
    private ImageIcon increaseFontIcon = ThemeIcon.load("view.fontLarger");
    private ImageIcon onTopIcon = ThemeIcon.load("window.pin");
    private ImageIcon cancelOnTopIcon = ThemeIcon.load("window.unpin");
    private ImageIcon closeIcon = ThemeIcon.load("window.close", IconSizes.TOOLBAR);

    private final CustomButton lock = new CustomButton();
    private final CustomButton restore = new CustomButton();
    private final CustomButton descendTrans = new CustomButton();
    private final CustomButton ascendTrans = new CustomButton();
    private final CustomButton decreaseFont = new CustomButton();
    private final CustomButton increaseFont = new CustomButton();
    private final CustomButton onTop = new CustomButton();
    private final CustomButton close = new CustomButton();

    private int dx;
    private int dy;

    /**
     * 设置背景色
     *
     * @param bgColor
     */
    public void setBgColor(Color bgColor) {
        this.bgColor = bgColor;
        updateLyric(statement, ratio);
    }

    /**
     * 设置前景色
     *
     * @param foreColor
     */
    public void setForeColor(Color foreColor) {
        this.foreColor = foreColor;
        updateLyric(statement, ratio);
    }

    public void updateLyric(Statement stmt, double ratio) {
        this.statement = stmt;
        this.ratio = ratio;
        boolean visible = isShowing();
        boolean changed = highlightLyric == null || rendered != visible
                || highlightLyric.getTime() != stmt.getTime()
                || !highlightLyric.getLyric().equals(stmt.getLyric())
                || !highlightLyric.getLabelFont().equals(tempLabel.getFont());
        // 隐藏时只维护时间轴，重新显示时按最新进度生成当前行。
        if (!visible) {
            if (changed) highlightLyric = new HighlightLyric(stmt, tempLabel.getFont());
            if (rendered) lyricLabel.setIcon(null);
            rendered = false;
            return;
        }
        if (changed || !highlightLyric.getC1().equals(foreColor) || !highlightLyric.getC2().equals(bgColor))
            highlightLyric = new HighlightLyric(tempLabel, stmt, foreColor, bgColor, ratio, true, width, true);
        else highlightLyric.setRatio(ratio);
        rendered = true;
        if (lyricLabel.getIcon() != highlightLyric.getImgIcon()) lyricLabel.setIcon(highlightLyric.getImgIcon());
        else lyricLabel.repaint();
    }

    // 更新大小
    private void updateSize() {
        FontMetrics metrics = tempLabel.getFontMetrics(font);
        Dimension screenSize = Toolkit.getDefaultToolkit().getScreenSize();
        setSize(new Dimension(width = (int) (screenSize.width * 0.5), metrics.getHeight() + ScaleUtil.scale(100)));
    }

    // 更新位置
    private void updateLocation() {
        Insets insets = Toolkit.getDefaultToolkit().getScreenInsets(getGraphicsConfiguration());
        Dimension screenSize = Toolkit.getDefaultToolkit().getScreenSize();
        setLocation(dx = (screenSize.width - getWidth()) / 2, dy = screenSize.height - getHeight() - insets.bottom - ScaleUtil.scale(15));
    }

    public DesktopLyricDialog(MainFrame f) {
        this.f = f;

        Theme theme = ThemeManager.displayed();
        foreColor = theme.getHighlightColor();

        setTitle(I18n.getText("lyrics.desktop.title"));
        // 将桌面歌词窗口设置为固定大小与固定位置
        updateSize();
        updateLocation();

        // 设置主题色
        bgColor = theme.getLyricColor();
        tempLabel.setForeground(bgColor);
        tempLabel.setFont(font);
        updateLyric(new Statement(" "), 0);
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent e) {
                updateLyric(statement, ratio);
            }

            @Override
            public void componentHidden(ComponentEvent e) {
                updateLyric(statement, ratio);
            }
        });
        lyricLabel.setBorder(new HDEmptyBorder(20, 0, 0, 0));

        HDFlowLayout fl = new HDFlowLayout();
        fl.setHgap(ScaleUtil.scale(10));
        buttonPanel.setLayout(fl);
        buttonPanel.setBorder(new HDEmptyBorder(10, 0, 0, 0));
        buttonPanel.add(lock);
        buttonPanel.add(restore);
        buttonPanel.add(descendTrans);
        buttonPanel.add(ascendTrans);
        buttonPanel.add(decreaseFont);
        buttonPanel.add(increaseFont);
        buttonPanel.add(onTop);
        buttonPanel.add(close);

        updateTheme();
        // 在按钮可见时记录首选尺寸，隐藏后仍为按钮栏保留空间
        buttonPanel.setPreferredSize(buttonPanel.getPreferredSize());
        setPaneViewVisible(false);

        lyricPanel.setLayout(new BorderLayout());
        lyricPanel.add(lyricLabel);

        mainPanel.setLayout(new BorderLayout());
        mainPanel.add(buttonPanel, BorderLayout.NORTH);
        mainPanel.add(lyricPanel, BorderLayout.CENTER);

        setContentPane(mainPanel);

        initResponse();
    }

    // 更新锁定
    public void updateLock() {
        boolean locked = f.desktopLyricLocked;
        if (locked) setPaneViewVisible(false);
        // 锁定后启用穿透
        if (isDisplayable()) SwingUtil.setWindowClickThrough(this, locked);
    }

    // 更新置顶
    public void updateOnTop() {
        boolean desktopLyricOnTop = f.desktopLyricOnTop;
        onTop.setIcon(desktopLyricOnTop ? cancelOnTopIcon : onTopIcon);
        onTop.setToolTipText(desktopLyricOnTop ? I18n.getText("lyrics.desktop.cancelOnTop") : I18n.getText("lyrics.desktop.onTop"));
        setAlwaysOnTop(desktopLyricOnTop);
    }

    // 更新样式
    public void updateTheme() {
        Theme st = ThemeManager.displayed();
        Color iconColor = st.getIconColor();

        lockIcon = ThemeIcon.dye(lockIcon, iconColor);
        restoreIcon = ThemeIcon.dye(restoreIcon, iconColor);
        descendTransIcon = ThemeIcon.dye(descendTransIcon, iconColor);
        ascendTransIcon = ThemeIcon.dye(ascendTransIcon, iconColor);
        decreaseFontIcon = ThemeIcon.dye(decreaseFontIcon, iconColor);
        increaseFontIcon = ThemeIcon.dye(increaseFontIcon, iconColor);
        onTopIcon = ThemeIcon.dye(onTopIcon, iconColor);
        cancelOnTopIcon = ThemeIcon.dye(cancelOnTopIcon, iconColor);
        closeIcon = ThemeIcon.dye(closeIcon, iconColor);

        lock.setIcon(lockIcon);
        restore.setIcon(restoreIcon);
        descendTrans.setIcon(descendTransIcon);
        ascendTrans.setIcon(ascendTransIcon);
        decreaseFont.setIcon(decreaseFontIcon);
        increaseFont.setIcon(increaseFontIcon);
        onTop.setIcon(f.desktopLyricOnTop ? cancelOnTopIcon : onTopIcon);
        close.setIcon(closeIcon);
    }

    private void setPaneViewVisible(boolean visible) {
        for (Component component : buttonPanel.getComponents())
            component.setVisible(visible);
        mainPanel.setDrawBg(visible);
    }

    // 初始化响应事件
    private void initResponse() {
        // 解决 setUndecorated(true) 后窗口不能拖动的问题
        Point origin = new Point();
        mainPanel.addMouseListener(new MouseAdapter() {
            @Override
            public void mousePressed(MouseEvent e) {
                if (f.desktopLyricLocked) return;
                if (!SwingUtilities.isLeftMouseButton(e)) return;
                origin.x = e.getX();
                origin.y = e.getY();
            }
        });
        mainPanel.addMouseMotionListener(new MouseMotionAdapter() {
            @Override
            public void mouseDragged(MouseEvent e) {
                if (f.desktopLyricLocked) return;
                // mouseDragged 不能正确返回 button 值，需要借助此方法
                if (!SwingUtilities.isLeftMouseButton(e)) return;
                Point p = getLocation();
                int nx = p.x + e.getX() - origin.x, ny = p.y + e.getY() - origin.y;
                Dimension ss = Toolkit.getDefaultToolkit().getScreenSize();
                int w = getWidth(), h = getHeight();
                // 不准将桌面歌词拖出窗口之外
                if (nx < 0) nx = 0;
                else if (nx + w > ss.width) nx = ss.width - w;
                if (ny < 0) ny = 0;
                else if (ny + h > ss.height) ny = ss.height - h;
                setLocation(f.desktopLyricX = nx, f.desktopLyricY = ny);
            }
        });
        mainPanel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                // 屏蔽按下锁定按钮后多余的鼠标进入响应
                if (f.desktopLyricLocked) return;
                setPaneViewVisible(true);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                if (mainPanel.contains(e.getPoint())) return;
                setPaneViewVisible(false);
            }
        });
        addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                setPaneViewVisible(false);
            }
        });
        // 从任务视图关闭桌面歌词窗口时，触发关闭事件
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                if (!isShowing()) return;
                close.doClick();
            }
        });

        lock.setToolTipText(I18n.getText("lyrics.desktop.lock"));
        lock.addActionListener(e -> {
            f.desktopLyricLocked = !f.desktopLyricLocked;
            updateLock();
        });
        restore.setToolTipText(I18n.getText("lyrics.desktop.restore"));
        restore.addActionListener(e -> {
            f.desktopLyricX = f.desktopLyricY = -1;
            setLocation(dx, dy);
            setPaneViewVisible(false);
        });
        descendTrans.setToolTipText(I18n.getText("lyrics.desktop.decreaseOpacity"));
        descendTrans.addActionListener(e -> lyricLabel.decreaseAlpha());
        ascendTrans.setToolTipText(I18n.getText("lyrics.desktop.increaseOpacity"));
        ascendTrans.addActionListener(e -> lyricLabel.increaseAlpha());
        decreaseFont.setToolTipText(I18n.getText("lyrics.desktop.decreaseFont"));
        decreaseFont.addActionListener(e -> decreaseFont());
        increaseFont.setToolTipText(I18n.getText("lyrics.desktop.increaseFont"));
        increaseFont.addActionListener(e -> increaseFont());
        onTop.addActionListener(e -> {
            setAlwaysOnTop(f.desktopLyricOnTop = !f.desktopLyricOnTop);
            updateOnTop();
        });
        close.setToolTipText(I18n.getText("lyrics.desktop.close"));
        close.addActionListener(e -> {
            f.desktopLyricButton.doClick();
        });
    }

    private void decreaseFont() {
        if (f.desktopLyricFontSize > MIN_FONT_SIZE) updateFontSize(--f.desktopLyricFontSize);
    }

    private void increaseFont() {
        if (f.desktopLyricFontSize < MAX_FONT_SIZE) updateFontSize(++f.desktopLyricFontSize);
    }

    public void updateFontSize(int fontSize) {
        font = Fonts.NORMAL.deriveFont((float) ScaleUtil.scale(fontSize));
        tempLabel.setFont(font);
        updateSize();
    }

    public void setAlpha(float alpha) {
        lyricLabel.transitionOpacity(alpha);
    }

    private class LyricLabel extends CustomLabel {
        private final float min = 0.2f;
        private final float max = 1f;
        private final float step = 0.1f;

        public void decreaseAlpha() {
            transitionOpacity(opacity - step);
        }

        public void increaseAlpha() {
            transitionOpacity(opacity + step);
        }

        public void transitionOpacity(float opacity) {
            if (opacity < min) opacity = min;
            else if (opacity > max) opacity = max;
            super.transitionOpacity(opacity);
            f.desktopLyricOpacity = opacity;
        }
    }

    private class MainPanel extends CustomPanel {
        private boolean drawBg;

        public void setDrawBg(boolean drawBg) {
            this.drawBg = drawBg;
            repaint();
        }

        @Override
        public void paintComponent(Graphics g) {
            if (drawBg) {
                Graphics2D g2d = GraphicsUtil.setup(g.create());
                g2d.setColor(Colors.BLACK);
                GraphicsUtil.srcOver(g2d, 0.2f);
                int arc = ScaleUtil.scale(8);
                g2d.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
                g2d.dispose();
            }
            super.paintComponent(g);
        }
    }
}
