package net.doge.ui.playback;

import net.doge.i18n.I18n;
import net.doge.infra.image.ColorUtil;
import net.doge.infra.image.GraphicsUtil;
import net.doge.infra.image.ScaleUtil;
import net.doge.playback.PlaybackSpeed;
import net.doge.playback.audio.AudioEffectSettings;
import net.doge.ui.core.PopupPlacement;
import net.doge.ui.core.dimension.HDDimension;
import net.doge.ui.playback.video.VideoDialog;
import net.doge.ui.shell.MainFrame;
import net.doge.ui.theme.ThemeIcon;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.typography.Fonts;
import net.doge.ui.widget.base.OpacityTransition;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.border.InputFocusOutline;
import net.doge.ui.widget.box.CustomBox;
import net.doge.ui.widget.button.CustomButton;
import net.doge.ui.widget.button.DialogButton;
import net.doge.ui.widget.button.base.BaseButton;
import net.doge.ui.widget.dialog.base.AbstractShadowDialog;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.menu.CustomSeparator;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.ui.widget.slider.CustomSlider;
import net.doge.ui.widget.slider.ui.TrackSliderUI;

import javax.swing.*;
import java.awt.*;
import java.awt.event.*;
import java.util.Hashtable;

import static net.doge.playback.PlaybackSpeed.format;
import static net.doge.playback.audio.AudioEffectSettings.Parameter.*;

/**
 * 音乐和 MV 共用的播放速度面板。
 */
public final class SpeedDialog extends AbstractShadowDialog<MainFrame> {
    private static final int[] PRESETS = {PlaybackSpeed.MIN, 75, PlaybackSpeed.NORMAL, 125, 150, PlaybackSpeed.MAX};

    private final VideoDialog video;
    private final Component anchor;
    private final CustomLabel heading = new CustomLabel(I18n.getText("player.speed.title"));
    private final CustomLabel valueLabel = new CustomLabel();
    private final CustomLabel modeLabel = new CustomLabel();
    private final CustomLabel pitchLabel = new CustomLabel();
    private final DialogButton reset = new DialogButton(I18n.getText("action.reset"), null);
    private final CustomButton closeButton = new CustomButton();
    private final SpeedButton slower = new SpeedButton(null, true);
    private final SpeedButton faster = new SpeedButton(null, true);
    private final SpeedButton[] presets = new SpeedButton[PRESETS.length];
    private final CustomSeparator divider = new CustomSeparator();
    private final CustomSlider slider = new CustomSlider();
    private final Hashtable<Integer, JLabel> marks = new Hashtable<>();

    public SpeedDialog(MainFrame frame, VideoDialog video, Component anchor) {
        super(video == null ? frame : video, frame, false);
        this.video = video;
        this.anchor = anchor;
        setTitle(I18n.getText("player.speed.title"));
        initView();
        addWindowFocusListener(new WindowAdapter() {
            @Override
            public void windowLostFocus(WindowEvent e) {
                close();
            }
        });
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosed(WindowEvent e) {
                if (!isShowing()) trackVisibility(false);
            }
        });
        getRootPane().registerKeyboardAction(e -> close(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
    }

    // 弹出时读取当前速度并跟随按钮位置和主题
    public void showDialog() {
        if (!anchor.isShowing() || isShowing()) return;
        updateTheme();
        slider.setValue(PlaybackSpeed.toPercent(currentSpeed()));
        updateSelection();
        pack();
        setLocation(PopupPlacement.forButton(anchor, getSize()));
        updateBgImg();
        trackVisibility(true);
        setVisible(true);
    }

    // 布局包含标题、当前倍率、快捷档位和水平调节区
    private void initView() {
        CustomPanel card = new CustomPanel(new BorderLayout());
        card.setBorder(new HDEmptyBorder(12, 20, 16, 18));
        globalPanel.add(card, BorderLayout.CENTER);

        heading.setFont(Fonts.NORMAL_TITLE);
        reset.setFont(Fonts.NORMAL);
        reset.setFocusable(true);
        reset.addFocusListener(new FocusAdapter() {
            @Override
            public void focusGained(FocusEvent e) {
                reset.transitionHighlightBg(true);
            }

            @Override
            public void focusLost(FocusEvent e) {
                reset.transitionHighlightBg(false);
            }
        });
        reset.setThemedIcon(ThemeIcon.load("action.reset", 15));
        reset.addActionListener(e -> slider.setValue(PlaybackSpeed.NORMAL));
        CustomPanel header = new CustomPanel(new BorderLayout());
        CustomPanel headerActions = new CustomPanel(new BorderLayout(ScaleUtil.scale(6), 0));
        CustomPanel resetSlot = new CustomPanel(new GridBagLayout());
        resetSlot.add(reset);
        headerActions.add(resetSlot, BorderLayout.CENTER);
        headerActions.add(createCloseSlot(closeButton), BorderLayout.LINE_END);
        header.add(heading, BorderLayout.CENTER);
        header.add(headerActions, BorderLayout.LINE_END);
        card.add(header, BorderLayout.NORTH);

        valueLabel.setFont(Fonts.NORMAL_BIG.deriveFont(Font.BOLD, (float) ScaleUtil.scale(41)));
        modeLabel.setFont(Fonts.NORMAL);
        pitchLabel.setFont(Fonts.NORMAL_TINY);
        pitchLabel.setAlignmentX(Component.CENTER_ALIGNMENT);

        CustomBox content = CustomBox.createVerticalBox();
        content.add(Box.createVerticalStrut(ScaleUtil.scale(14)));
        CustomPanel readout = new CustomPanel(new BorderLayout());
        readout.add(valueLabel, BorderLayout.CENTER);
        readout.add(modeLabel, BorderLayout.SOUTH);
        content.add(readout);
        content.add(Box.createVerticalStrut(ScaleUtil.scale(17)));

        CustomPanel grid = new CustomPanel(new GridLayout(2, 3, ScaleUtil.scale(7), ScaleUtil.scale(7)));
        grid.setPreferredSize(new HDDimension(310, 88));
        for (int i = 0; i < PRESETS.length; i++) {
            int percent = PRESETS[i];
            SpeedButton button = new SpeedButton(format(percent), false);
            button.addActionListener(e -> slider.setValue(percent));
            grid.add(presets[i] = button);
        }
        content.add(grid);
        content.add(Box.createVerticalStrut(ScaleUtil.scale(11)));
        content.add(divider);
        content.add(Box.createVerticalStrut(ScaleUtil.scale(9)));
        content.add(createAdjustment());
        content.add(Box.createVerticalStrut(ScaleUtil.scale(11)));
        content.add(pitchLabel);
        card.add(content, BorderLayout.CENTER);
    }

    private CustomPanel createAdjustment() {
        slider.setMinimum(PlaybackSpeed.MIN);
        slider.setMaximum(PlaybackSpeed.MAX);
        slider.setMinorTickSpacing(PlaybackSpeed.STEP);
        slider.setSnapToTicks(true);
        slider.setFocusable(true);
        slider.setPreferredSize(new HDDimension(218, 52));
        slider.getAccessibleContext().setAccessibleName(I18n.getText("player.speed.title"));
        slider.setUI(new TrackSliderUI(slider));
        for (int percent : new int[]{PlaybackSpeed.MIN, PlaybackSpeed.NORMAL, PlaybackSpeed.MAX}) {
            CustomLabel marker = new CustomLabel(format(percent));
            marker.setFont(Fonts.NORMAL_TINY);
            marks.put(percent, marker);
        }
        slider.setLabelTable(marks);
        slider.setPaintLabels(true);
        slider.addChangeListener(e -> {
            updateSelection();
            // 拖动时只预览倍率，松开后再跳播一次以应用速度
            if (!slider.getValueIsAdjusting()) applySpeed(PlaybackSpeed.toMultiplier(slider.getValue()));
        });

        slower.setToolTipText(I18n.getText("player.speed.decrease"));
        faster.setToolTipText(I18n.getText("player.speed.increase"));
        slower.getAccessibleContext().setAccessibleName(slower.getToolTipText());
        faster.getAccessibleContext().setAccessibleName(faster.getToolTipText());
        slower.addActionListener(e -> slider.setValue(slider.getValue() - PlaybackSpeed.STEP));
        faster.addActionListener(e -> slider.setValue(slider.getValue() + PlaybackSpeed.STEP));
        CustomPanel controls = new CustomPanel(new BorderLayout(ScaleUtil.scale(7), 0));
        controls.add(stepButtonSlot(slower), BorderLayout.WEST);
        controls.add(slider, BorderLayout.CENTER);
        controls.add(stepButtonSlot(faster), BorderLayout.EAST);
        return controls;
    }

    // 圆形按钮独立于带刻度标签的滑块高度
    private static CustomPanel stepButtonSlot(SpeedButton button) {
        CustomPanel slot = new CustomPanel(new GridBagLayout());
        button.setPreferredSize(new HDDimension(33, 33));
        slot.add(button);
        return slot;
    }

    private void updateTheme() {
        Color text = ThemeManager.target().text;
        heading.setForeground(text);
        valueLabel.setForeground(text);
        Color secondary = ColorUtil.deriveAlpha(text, 0.78f);
        modeLabel.setForeground(secondary);
        pitchLabel.setForeground(secondary);
        marks.values().forEach(label -> label.setForeground(secondary));
        reset.setForeground(text);
        divider.setForeground(text);
        slower.setIcon(ThemeIcon.dye(ThemeIcon.load("action.minus"), text));
        faster.setIcon(ThemeIcon.dye(ThemeIcon.load("action.add"), text));
        slower.setForeground(text);
        faster.setForeground(text);
    }

    // 根据滑块位置同步倍率说明、选中态和边界按钮
    private void updateSelection() {
        int percent = slider.getValue();
        AudioEffectSettings effects = f.getAudioEffects();
        String pitchMessage = "player.speed.pitchPreserved";
        if (effects.enabled(ENABLED)) {
            if (effects.enabled(TAPE)) pitchMessage = "effects.tape";
            else if (effects.get(PITCH) != 0) pitchMessage = "effects.pitchShifted";
        }
        pitchLabel.setLocalizedHtml("", I18n.getText(pitchMessage));
        valueLabel.setText(format(percent));
        modeLabel.setText(I18n.getText(percent < PlaybackSpeed.NORMAL ? "player.speed.slow"
                : percent == PlaybackSpeed.NORMAL ? "player.speed.normal" : "player.speed.fast"));
        for (int i = 0; i < PRESETS.length; i++) {
            boolean selected = percent == PRESETS[i];
            presets[i].setSelected(selected);
            presets[i].setForeground(ThemeManager.target().text);
        }
        reset.setEnabled(percent != PlaybackSpeed.NORMAL);
        slower.setEnabled(percent > PlaybackSpeed.MIN);
        faster.setEnabled(percent < PlaybackSpeed.MAX);
    }

    private double currentSpeed() {
        return video == null ? f.currSpeed : f.currVideoSpeed;
    }

    private void applySpeed(double speed) {
        if (speed == currentSpeed()) return;
        if (video == null) f.setPlaybackSpeed(speed);
        else video.setSpeed(f.currVideoSpeed = speed);
    }

    /**
     * 为快捷档位和步进按钮绘制主题色圆角表面。
     */
    private static final class SpeedButton extends BaseButton {
        private final boolean circular;
        private final OpacityTransition selection = new OpacityTransition(this);

        private SpeedButton(String text, boolean circular) {
            super(text);
            this.circular = circular;
            setFocusable(true);
            setRolloverEnabled(true);
            addItemListener(e -> selection.transitionTo(isSelected()));
            addFocusListener(new FocusAdapter() {
                @Override
                public void focusGained(FocusEvent e) {
                    repaint();
                }

                @Override
                public void focusLost(FocusEvent e) {
                    repaint();
                }
            });
            setFont((circular ? Fonts.NORMAL_TITLE2 : Fonts.NORMAL_MEDIUM).deriveFont(Font.BOLD));
        }

        @Override
        protected void paintComponent(Graphics g) {
            Graphics2D canvas = GraphicsUtil.setup(g.create());
            int arc = circular ? getHeight() : ScaleUtil.scale(10);
            Color color = getForeground();
            float progress = selection.getProgress();
            float opacity = getModel().isPressed() ? 0.30f : getModel().isRollover() || hasFocus() ? 0.18f : 0.11f;
            opacity = Math.max(opacity, 0.11f + 0.12f * progress);
            canvas.setColor(ColorUtil.deriveAlpha(color, isEnabled() ? opacity : 0.045f));
            canvas.fillRoundRect(0, 0, getWidth(), getHeight(), arc, arc);
            if (circular) {
                canvas.setColor(ColorUtil.deriveAlpha(color, isEnabled() ? 0.28f : 0.10f));
                canvas.drawRoundRect(0, 0, getWidth() - 1, getHeight() - 1, arc, arc);
            }
            canvas.dispose();
            if (!circular) InputFocusOutline.paintOutline(g, getWidth(), getHeight(), progress);
            super.paintComponent(g);
        }
    }
}
