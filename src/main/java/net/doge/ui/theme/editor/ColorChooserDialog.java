package net.doge.ui.theme.editor;

import lombok.Getter;
import net.doge.infra.image.GraphicsUtil;
import net.doge.ui.core.dimension.HDDimension;
import net.doge.ui.core.layout.HDFlowLayout;
import net.doge.ui.shell.MainFrame;
import net.doge.ui.theme.*;
import net.doge.ui.theme.ThemeIcon;
import net.doge.ui.theme.color.ColorContrast;
import net.doge.ui.theme.color.ColorSelection;
import net.doge.ui.typography.Fonts;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.button.DialogButton;
import net.doge.ui.widget.dialog.base.AbstractTitledDialog;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.ui.widget.panel.RoundedCard;
import net.doge.ui.widget.panel.SegmentedControl;
import net.doge.ui.widget.slider.CustomSlider;
import net.doge.ui.widget.slider.ui.ColorSliderUI;
import net.doge.ui.widget.textfield.CustomTextField;
import net.doge.ui.widget.textfield.filter.LimitedDocumentFilter;
import net.doge.util.core.math.MathUtil;

import java.awt.*;
import java.awt.event.*;
import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;

import static net.doge.i18n.I18n.getText;
import static net.doge.infra.image.ScaleUtil.scale;

// 左侧可视取色，右侧精确输入。确认前只编辑局部草稿。
public class ColorChooserDialog extends AbstractTitledDialog<MainFrame> implements ThemeAware {
    private static final int[] PRESETS = {
            0xffffff, 0xff9c9a, 0xffbf81, 0xffdf80, 0xc6e88d, 0x79dfb4,
            0x77dfdc, 0x82cfff, 0x93afff, 0xb2a0ff, 0xe09ff5, 0xff9fc7,
            0x151a24, 0xe34356, 0xf4772d, 0xeab30a, 0x79ab28, 0x169961,
            0x059594, 0x078bd0, 0x315de3, 0x754ce8, 0xb039d2, 0xda3986
    };
    private final Color source;
    private final ColorSelection selection;
    private final SegmentedControl mode = new SegmentedControl("RGB", "HSV", "HSL");
    private final CustomTextField hex = new CustomTextField(0);
    private final CustomTextField[] values = new CustomTextField[3];
    private final CustomLabel[] labels = new CustomLabel[3];
    private final CustomSlider[] sliders = new CustomSlider[3];
    private final CustomSlider hue = new CustomSlider();
    private final CustomLabel error = new CustomLabel();
    private final DialogButton ok = new DialogButton(getText("action.ok"), ThemeManager.target().text).role(DialogButton.Role.PRIMARY);
    private final CustomPanel presets = new CustomPanel(new GridLayout(2, 12, scale(7), scale(7)));
    private final ColorPlane plane = new ColorPlane();
    private final ColorTile current;
    private boolean updating;
    @Getter
    private boolean confirmed;
    @Getter
    private Color result;

    public ColorChooserDialog(MainFrame f, Color color) {
        super(f, getText("theme.chooseColor"));
        source = new Color(color.getRGB());
        selection = new ColorSelection(source);
        current = new ColorTile(source, getText("color.current"));
    }

    public void showDialog() {
        setSize(new HDDimension(724, 560));
        initTitleBar();
        CustomPanel body = new CustomPanel(new BorderLayout(0, scale(14)));
        body.setBorder(new HDEmptyBorder(8, 18, 16, 18));
        CustomPanel editor = new CustomPanel(new GridLayout(1, 2, scale(14), 0));
        editor.add(visualEditor());
        editor.add(channelEditor());
        body.add(editor, BorderLayout.CENTER);
        CustomPanel bottom = new CustomPanel(new BorderLayout(0, scale(14)));
        RoundedCard palette = card();
        palette.add(label(getText("theme.presets")), BorderLayout.NORTH);
        for (int rgb : PRESETS) presets.add(new ColorTile(new Color(rgb), ""));
        presets.setPreferredSize(new HDDimension(1, 59));
        palette.add(presets, BorderLayout.CENTER);
        bottom.add(palette, BorderLayout.CENTER);
        CustomPanel actions = new CustomPanel(new BorderLayout(scale(10), 0));
        DialogButton reset = new DialogButton(getText("action.reset"), ThemeManager.target().text).role(DialogButton.Role.LIGHT);
        reset.setThemedIcon(ThemeIcon.load("action.reset", 15));
        reset.addActionListener(e -> choose(source));
        actions.add(reset, BorderLayout.WEST);
        actions.add(error, BorderLayout.CENTER);
        CustomPanel buttons = new CustomPanel(new HDFlowLayout(FlowLayout.RIGHT, 4, 0));
        DialogButton cancel = new DialogButton(getText("action.cancel"), ThemeManager.target().text);
        cancel.addActionListener(e -> close());
        ok.addActionListener(e -> {
            if (!ok.isEnabled()) return;
            result = selection.color();
            confirmed = true;
            close();
        });
        buttons.add(cancel);
        buttons.add(ok);
        actions.add(buttons, BorderLayout.EAST);
        bottom.add(actions, BorderLayout.SOUTH);
        body.add(bottom, BorderLayout.SOUTH);
        globalPanel.add(body, BorderLayout.CENTER);
        getRootPane().setDefaultButton(ok);
        getRootPane().registerKeyboardAction(e -> close(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        applyTheme(ThemeManager.target());
        changeMode();
        setLocationRelativeTo(f);
        updateBgImg();
        trackVisibility(true);
        setVisible(true);
    }

    private RoundedCard card() {
        RoundedCard card = new RoundedCard(.075f, true, new BorderLayout(0, scale(10)), 22);
        card.setBorder(new HDEmptyBorder(12, 15, 12, 15));
        return card;
    }

    private CustomLabel label(String text) {
        CustomLabel label = new CustomLabel(text);
        label.setForeground(ThemeManager.target().text);
        label.setHorizontalAlignment(SwingConstants.LEADING);
        return label;
    }

    private JComponent visualEditor() {
        RoundedCard card = card();
        card.add(label(getText("color.plane")), BorderLayout.NORTH);
        card.add(plane, BorderLayout.CENTER);
        hue.setMaximum(359);
        hue.setUI(new ColorSliderUI(hue, h -> Color.getHSBColor(h / 360f, 1, 1)));
        hue.setPreferredSize(new HDDimension(1, 32));
        hue.getAccessibleContext().setAccessibleName(getText("color.hue"));
        hue.addChangeListener(e -> {
            if (updating) return;
            selection.setHsv(hue.getValue(), selection.saturation(), selection.value());
            sync(null);
        });
        card.add(hue, BorderLayout.SOUTH);
        return card;
    }

    private JComponent channelEditor() {
        RoundedCard card = card();
        CustomPanel compare = new CustomPanel(new GridLayout(1, 2, scale(6), 0));
        compare.setPreferredSize(new HDDimension(1, 46));
        compare.add(new ColorTile(source, getText("color.original")));
        compare.add(current);
        card.add(compare, BorderLayout.NORTH);
        CustomPanel fields = new CustomPanel(new GridLayout(5, 1, 0, scale(5)));
        mode.addChangeListener(e -> changeMode());
        fields.add(mode);
        for (int i = 0; i < 3; i++) {
            int channel = i;
            CustomPanel row = new CustomPanel(new BorderLayout(scale(8), 0));
            labels[i] = label("");
            labels[i].setPreferredSize(new HDDimension(18, 1));
            row.add(labels[i], BorderLayout.WEST);
            CustomSlider slider = sliders[i] = new CustomSlider();
            slider.setUI(new ColorSliderUI(slider, n -> selection.sample(channel, n)));
            slider.addChangeListener(e -> {
                if (updating) return;
                selection.setChannel(channel, slider.getValue());
                sync(null);
            });
            row.add(slider, BorderLayout.CENTER);
            values[i] = new CustomTextField(0);
            values[i].setPreferredSize(new HDDimension(86, 32));
            listen(values[i], i);
            row.add(values[i], BorderLayout.EAST);
            fields.add(row);
        }
        CustomPanel code = new CustomPanel(new BorderLayout(scale(12), 0));
        code.add(label("HEX"), BorderLayout.WEST);
        hex.getAccessibleContext().setAccessibleName("HEX");
        hex.setDocumentFilter(new LimitedDocumentFilter(7));
        listen(hex, -1);
        code.add(hex, BorderLayout.CENTER);
        fields.add(code);
        card.add(fields, BorderLayout.CENTER);
        return card;
    }

    // 切换输入模式时保留精确颜色及灰阶色相。
    private void changeMode() {
        ColorSelection.Mode selected = ColorSelection.Mode.values()[mode.getSelectedIndex()];
        selection.setMode(selected);
        updating = true;
        try {
            for (int i = 0; i < 3; i++) {
                String name = selected.name().substring(i, i + 1);
                labels[i].setText(name);
                values[i].getAccessibleContext().setAccessibleName(name);
                sliders[i].getAccessibleContext().setAccessibleName(name);
                sliders[i].setMaximum(selection.maximum(i));
                values[i].setDocumentFilter(new LimitedDocumentFilter(0, selection.maximum(i)));
            }
        } finally {
            updating = false;
        }
        sync(null);
    }

    private void choose(Color color) {
        selection.setColor(color);
        sync(null);
    }

    // 输入未完成时保留编辑内容。跳过当前文档，避免在通知期间修改同一文档。
    private void listen(CustomTextField field, int channel) {
        field.updateTheme();
        field.setCaretColor(ThemeManager.target().text);
        field.addActionListener(e -> {
            if (ok.isEnabled()) ok.doClick(0);
        });
        field.addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                edited();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                edited();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
            }

            private void edited() {
                if (updating) return;
                String text = field.getText().trim();
                if (text.isEmpty() || channel < 0 && !text.matches("#?[0-9a-fA-F]{6}")) {
                    error.setText(getText(channel < 0 ? "color.invalidHex" : "color.missingChannel"));
                    ok.setEnabled(false);
                    return;
                }
                if (channel < 0) selection.setColor(Color.decode(text.startsWith("#") ? text : "#" + text));
                else selection.setChannel(channel, Integer.parseInt(text));
                sync(field);
            }
        });
    }

    private void sync(CustomTextField editing) {
        updating = true;
        try {
            for (int i = 0; i < 3; i++) {
                int n = selection.channel(i);
                sliders[i].setValue(n);
                sliders[i].repaint();
                if (editing != values[i]) setText(values[i], Integer.toString(n));
            }
            if (editing != hex) setText(hex, ColorContrast.hex(selection.color()));
            hue.setValue(Math.round(selection.hue()) % 360);
            plane.repaint();
            current.color = selection.color();
            current.repaint();
            presets.repaint();
            error.setText("");
            ok.setEnabled(true);
        } finally {
            updating = false;
        }
    }

    private void setText(CustomTextField field, String text) {
        if (!field.getText().equals(text)) field.setText(text);
    }

    @Override
    public void applyTheme(ThemeColors colors) {
        error.setForeground(colors.error);
    }

    // 横向控制饱和度、纵向控制明度，允许拖到极值并用方向键微调。
    private final class ColorPlane extends CustomPanel {
        ColorPlane() {
            setCursor(Cursor.getPredefinedCursor(Cursor.CROSSHAIR_CURSOR));
            setFocusable(true);
            getAccessibleContext().setAccessibleName(getText("color.plane"));
            MouseAdapter input = new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    if (!SwingUtilities.isLeftMouseButton(e)) return;
                    requestFocusInWindow();
                    mouseDragged(e);
                }

                @Override
                public void mouseDragged(MouseEvent e) {
                    if (!SwingUtilities.isLeftMouseButton(e)) return;
                    moveTo(100f * e.getX() / Math.max(1, getWidth() - 1),
                            100 - 100f * e.getY() / Math.max(1, getHeight() - 1));
                }
            };
            addMouseListener(input);
            addMouseMotionListener(input);
            addKeyListener(new KeyAdapter() {
                @Override
                public void keyPressed(KeyEvent e) {
                    float s = selection.saturation(), v = selection.value();
                    switch (e.getKeyCode()) {
                        case KeyEvent.VK_LEFT:
                            s--;
                            break;
                        case KeyEvent.VK_RIGHT:
                            s++;
                            break;
                        case KeyEvent.VK_UP:
                            v++;
                            break;
                        case KeyEvent.VK_DOWN:
                            v--;
                            break;
                        default:
                            return;
                    }
                    moveTo(s, v);
                }
            });
        }

        private void moveTo(float s, float v) {
            selection.setHsv(selection.hue(), MathUtil.clamp(s, 0, 100), MathUtil.clamp(v, 0, 100));
            sync(null);
        }

        @Override
        public void paintComponent(Graphics graphics) {
            Graphics2D g = (Graphics2D) graphics.create();
            try {
                int w = getWidth(), h = getHeight(), arc = scale(16);
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setPaint(new GradientPaint(0, 0, Color.WHITE, w, 0, Color.getHSBColor(selection.hue() / 360, 1, 1)));
                g.fillRoundRect(0, 0, w, h, arc, arc);
                g.setPaint(new GradientPaint(0, 0, new Color(0, true), 0, h, Color.BLACK));
                g.fillRoundRect(0, 0, w, h, arc, arc);
                int n = scale(16);
                int x = Math.round(selection.saturation() * (w - 1) / 100) - n / 2;
                int y = Math.round((100 - selection.value()) * (h - 1) / 100) - n / 2;
                ImageIcon ring = ThemeIcon.dye(ThemeIcon.load("form.ring", 16), ColorContrast.readable(selection.color()));
                ring.paintIcon(this, g, Math.max(0, Math.min(w - n, x)), Math.max(0, Math.min(h - n, y)));
            } finally {
                g.dispose();
            }
        }
    }

    // 色块采用实际颜色，标签根据底色选择对比度足够的文字。
    private final class ColorTile extends CustomPanel {
        private Color color;
        private final String title;

        ColorTile(Color color, String title) {
            this.color = color;
            this.title = title;
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            setFont(Fonts.NORMAL);
            getAccessibleContext().setAccessibleName(title.isEmpty() ? ColorContrast.hex(color) : title);
            addMouseListener(new MouseAdapter() {
                @Override
                public void mousePressed(MouseEvent e) {
                    if (SwingUtilities.isLeftMouseButton(e)) choose(ColorTile.this.color);
                }
            });
        }

        @Override
        public void paintComponent(Graphics graphics) {
            Graphics2D g = GraphicsUtil.text(graphics.create());
            try {
                int w = getWidth(), h = getHeight(), arc = scale(12);
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                g.setColor(color);
                g.fillRoundRect(0, 0, w, h, arc, arc);
                g.setColor(ColorContrast.readable(color));
                if (title.isEmpty() && color.equals(selection.color())) {
                    g.setStroke(new BasicStroke(scale(2)));
                    int p = scale(3);
                    g.drawRoundRect(p, p, w - 2 * p - 1, h - 2 * p - 1, arc, arc);
                }
                FontMetrics fm = g.getFontMetrics();
                g.drawString(title, (w - fm.stringWidth(title)) / 2, (h - fm.getHeight()) / 2 + fm.getAscent());
            } finally {
                g.dispose();
            }
        }
    }
}
