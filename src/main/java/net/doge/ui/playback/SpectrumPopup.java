package net.doge.ui.playback;

import net.doge.i18n.I18n;
import net.doge.infra.image.GraphicsUtil;
import net.doge.playback.audio.SpectrumConstants;
import net.doge.ui.shell.MainFrame;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.core.PopupPlacement;
import net.doge.ui.widget.base.OpacityTransition;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.button.CustomToggleButton;
import net.doge.ui.widget.button.DialogButton;
import net.doge.ui.widget.checkbox.CustomCheckBox;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.menu.CustomPopupMenu;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.ui.widget.panel.SegmentedControl;
import net.doge.ui.widget.slider.CustomSlider;
import net.doge.ui.widget.slider.ui.TrackSliderUI;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.function.IntConsumer;

import static net.doge.infra.image.ScaleUtil.scale;

// 每次打开按当前主题和语言重建，悬停预览不会进入配置。
public final class SpectrumPopup extends CustomPopupMenu {
    private final MainFrame frame;
    private final SpectrumPanel panel;
    private final Tile[] tiles = new Tile[8];
    private final Timer animator = new Timer(33, e -> animate());
    private final KeyEventDispatcher keys = this::navigate;

    public SpectrumPopup(MainFrame frame, SpectrumPanel panel) {
        super(frame);
        this.frame = frame;
        this.panel = panel;
    }

    @Override
    public void show(Component owner, int x, int y) {
        build();
        super.show(owner, x, y);
    }

    @Override
    public void setVisible(boolean visible) {
        boolean change = isVisible() != visible;
        super.setVisible(visible);
        if (!change || panel == null) return;
        KeyboardFocusManager manager = KeyboardFocusManager.getCurrentKeyboardFocusManager();
        if (visible) manager.addKeyEventDispatcher(keys);
        else {
            manager.removeKeyEventDispatcher(keys);
            preview(-1);
        }
    }

    private void build() {
        removeAll();
        CustomPanel rows = new CustomPanel();
        rows.setLayout(new BoxLayout(rows, BoxLayout.Y_AXIS));
        rows.setBorder(new HDEmptyBorder(5, 10, 6, 10));
        CustomCheckBox active = new CustomCheckBox(I18n.getText("theme.role.spectrum"));
        active.setSelected(frame.showSpectrum);
        active.addActionListener(e -> frame.setSpectrumEnabled(active.isSelected()));
        rows.add(row(active, null));
        CustomPanel grid = new CustomPanel(new GridLayout(4, 2, scale(5), scale(4)));
        for (int i = 0; i < tiles.length; i++) grid.add(tiles[i] = new Tile(i));
        rows.add(grid);
        rows.add(row(choices(ThemeManager.spectrum, value -> ThemeManager.spectrum = value,
                "theme.static", "theme.album", "theme.gradient", "theme.mono"), null));
        rows.add(row(choices(panel.response, value -> panel.response = value,
                "spectrum.soft", "spectrum.balanced", "spectrum.fast"), null));
        CustomCheckBox gradient = new CustomCheckBox(I18n.getText("spectrum.fade"));
        gradient.setSelected(frame.specGradient);
        gradient.addActionListener(e -> {
            frame.specGradient = gradient.isSelected();
            panel.repaint();
        });
        rows.add(row(gradient, null));
        CustomSlider opacity = new CustomSlider();
        opacity.setMinimum(10);
        opacity.setValue(Math.round(frame.specOpacity * 100));
        opacity.setUI(new TrackSliderUI(opacity));
        opacity.setPreferredSize(new Dimension(scale(132), scale(32)));
        CustomLabel value = new CustomLabel(String.format(I18n.getText("spectrum.opacity"), opacity.getValue()));
        opacity.addChangeListener(e -> {
            frame.specOpacity = opacity.getValue() / 100f;
            value.setText(String.format(I18n.getText("spectrum.opacity"), opacity.getValue()));
            panel.repaint();
        });
        rows.add(row(value, opacity));
        DialogButton advanced = new DialogButton(I18n.getText("effects.advanced"), ThemeManager.colors().text).role(DialogButton.Role.LIGHT);
        DialogButton reset = new DialogButton(I18n.getText("action.reset"), ThemeManager.colors().text).role(DialogButton.Role.LIGHT);
        CustomPanel extra = new CustomPanel(new GridLayout(0, 1, 0, scale(2)));
        extra.add(choices(panel.density, n -> panel.density = n, "spectrum.sparse", "spectrum.normal", "spectrum.dense"));
        extra.add(choices(panel.range, n -> panel.range = n, "spectrum.low", "spectrum.mid", "spectrum.high"));
        CustomCheckBox peak = new CustomCheckBox(I18n.getText("spectrum.peak"));
        peak.setSelected(panel.hold);
        peak.addActionListener(e -> panel.hold = peak.isSelected());
        CustomCheckBox saving = new CustomCheckBox(I18n.getText("spectrum.saving"));
        saving.setSelected(panel.saving);
        saving.addActionListener(e -> panel.saving = saving.isSelected());
        extra.add(row(peak, saving));
        extra.add(new CustomLabel(I18n.getText("spectrum.visualOnly")));
        AdvancedSection section = new AdvancedSection(extra);
        rows.add(section);
        advanced.addActionListener(e -> section.toggle());
        reset.addActionListener(e -> {
            frame.specOpacity = .6f;
            frame.specGradient = true;
            ThemeManager.spectrum = frame.currSpecStyle = 0;
            panel.density = panel.response = panel.range = 1;
            panel.saving = panel.hold = false;
            frame.setSpectrumEnabled(true);
            setVisible(false);
        });
        rows.add(row(advanced, reset));
        add(rows);
    }

    private CustomPanel row(JComponent left, JComponent right) {
        CustomPanel row = new CustomPanel(new BorderLayout(scale(10), 0));
        row.setBorder(new HDEmptyBorder(3, 0, 3, 0));
        row.add(left, BorderLayout.CENTER);
        if (right != null) row.add(right, BorderLayout.EAST);
        return row;
    }

    private SegmentedControl choices(int index, IntConsumer setter, String... keys) {
        String[] names = new String[keys.length];
        for (int i = 0; i < keys.length; i++) names[i] = I18n.getText(keys[i]);
        SegmentedControl control = new SegmentedControl(names);
        control.setSelectedIndex(index);
        control.addChangeListener(e -> {
            setter.accept(control.getSelectedIndex());
            panel.repaint();
            repaint();
        });
        return control;
    }

    private boolean navigate(KeyEvent e) {
        if (e.getID() != KeyEvent.KEY_PRESSED || !isVisible() || e.isAltDown() || e.isControlDown()) return false;
        int i = panel.preview >= 0 ? panel.preview : frame.currSpecStyle;
        switch (e.getKeyCode()) {
            case KeyEvent.VK_UP:
                preview((i + 6) % 8);
                break;
            case KeyEvent.VK_DOWN:
                preview((i + 2) % 8);
                break;
            case KeyEvent.VK_RIGHT:
            case KeyEvent.VK_LEFT:
                preview(i ^ 1);
                break;
            case KeyEvent.VK_ESCAPE:
                setVisible(false);
                break;
            case KeyEvent.VK_ENTER:
            case KeyEvent.VK_SPACE:
                commit(i);
                break;
            default:
                return false;
        }
        return true;
    }

    private void commit(int index) {
        frame.currSpecStyle = index;
        setVisible(false);
    }

    private void preview(int index) {
        panel.preview = index;
        if (index >= 0 && !ThemeManager.reduceMotion) animator.start();
        else animator.stop();
        panel.repaint();
        repaint();
    }

    private void animate() {
        if (!isShowing() || panel.preview < 0 || ThemeManager.reduceMotion) animator.stop();
        else tiles[panel.preview].repaint();
    }

    // 保持内部控件的自然高度，仅改变可见区域，避免展开过程中逐行挤压。
    private final class AdvancedSection extends CustomPanel {
        private final CustomPanel content;
        private final OpacityTransition reveal = new OpacityTransition(this, this::resizePopup);
        private boolean expanded;
        private boolean above;
        private int anchorY;
        private Rectangle area;

        // 折叠时保留展开所需宽度，避免菜单横向跳动。
        AdvancedSection(CustomPanel content) {
            super(null);
            this.content = content;
            add(content);
        }

        // 记录首次展开时的停靠边，快速反向点击时从当前高度继续。
        void toggle() {
            expanded = !expanded;
            if (area == null && isShowing()) {
                Point location = SpectrumPopup.this.getLocationOnScreen();
                area = PopupPlacement.screenArea(getInvoker(), location);
                above = location.y < getInvoker().getLocationOnScreen().y;
                anchorY = location.y + (above ? SpectrumPopup.this.getHeight() : 0);
            }
            if (ThemeManager.reduceMotion) reveal.jumpTo(expanded);
            else reveal.transitionTo(expanded);
        }

        // 直接调整现有弹窗，避免反复 pack 导致原生窗口重建和闪烁。
        private void resizePopup() {
            content.setVisible(reveal.getProgress() > 0);
            revalidate();
            if (area == null || !isShowing()) return;
            Window host = SwingUtilities.getWindowAncestor(this);
            if (!(host instanceof JWindow) || host == SwingUtilities.getWindowAncestor(getInvoker())) return;
            SpectrumPopup.this.invalidate();
            Dimension size = SpectrumPopup.this.getPreferredSize();
            int y = anchorY - (above ? size.height : 0);
            y = Math.max(area.y, Math.min(y, area.y + area.height - size.height));
            host.setBounds(host.getX(), y, size.width, size.height);
            host.validate();
            host.repaint();
        }

        // 按动画进度为高级区域分配高度。
        @Override
        public Dimension getPreferredSize() {
            Dimension size = content.getPreferredSize();
            return new Dimension(size.width, Math.round(size.height * reveal.getProgress()));
        }

        @Override
        public Dimension getMaximumSize() {
            return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
        }

        @Override
        public Dimension getMinimumSize() {
            return getPreferredSize();
        }

        @Override
        public void doLayout() {
            content.setBounds(0, 0, getWidth(), content.getPreferredSize().height);
        }
    }

    private final class Tile extends CustomToggleButton {
        private final int index;
        private final SpectrumPainter painter = new SpectrumPainter();
        private final double[] sample = new double[18];

        Tile(int index) {
            super(SpectrumConstants.NAMES[index]);
            this.index = index;
            setSelected(index == frame.currSpecStyle);
            setHorizontalAlignment(LEFT);
            setBorder(new HDEmptyBorder(4, 8, 4, 66));
            addActionListener(e -> commit(index));
            addMouseListener(new MouseAdapter() {
                public void mouseEntered(MouseEvent e) {
                    preview(index);
                }

                public void mouseExited(MouseEvent e) {
                    if (panel.preview == index) preview(-1);
                }
            });
        }

        @Override
        public Dimension getPreferredSize() {
            return new Dimension(Math.max(scale(158), super.getPreferredSize().width), scale(36));
        }

        @Override
        protected void paintComponent(Graphics graphics) {
            boolean hot = panel.preview == index;
            Color color = isSelected() ? ThemeManager.colors().accent : ThemeManager.colors().text;
            Graphics2D g = GraphicsUtil.setup(graphics.create());
            try {
                g.setColor(color);
                GraphicsUtil.srcOver(g, hot ? .2f : isSelected() ? .14f : .05f);
                g.fillRoundRect(0, 0, getWidth(), getHeight(), scale(10), scale(10));
                if (isSelected()) {
                    GraphicsUtil.srcOver(g, .8f);
                    g.drawRoundRect(1, 1, getWidth() - 3, getHeight() - 3, scale(10), scale(10));
                }
                double phase = hot && !ThemeManager.reduceMotion ? System.nanoTime() / 190_000_000d : 0;
                for (int i = 0; i < sample.length; i++)
                    sample[i] = .12 + .72 * Math.abs(Math.sin(i * .56 + phase) * Math.cos(i * .23 - phase * .4));
                g.translate(getWidth() - scale(60), scale(6));
                painter.draw(g, sample, sample.length, scale(52), getHeight() - scale(12), index, color, false, .86f);
            } finally {
                g.dispose();
            }
            super.paintComponent(graphics);
        }
    }
}
