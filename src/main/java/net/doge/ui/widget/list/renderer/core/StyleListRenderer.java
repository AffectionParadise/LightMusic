package net.doge.ui.widget.list.renderer.core;

import lombok.Data;
import net.doge.constant.core.lang.I18n;
import net.doge.constant.core.ui.Fonts;
import net.doge.constant.core.ui.style.UIStyleStorage;
import net.doge.entity.core.ui.UIStyle;
import net.doge.ui.MainFrame;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.list.renderer.base.CoverListCellRenderer;
import net.doge.ui.widget.panel.CustomPanel;

import javax.swing.*;
import java.awt.*;

/**
 * @author Doge
 * @description 默认的主题列表显示渲染器
 * @date 2020/12/7
 */
@Data
public class StyleListRenderer extends CoverListCellRenderer {
    private final Font tinyFont = Fonts.NORMAL_TINY;
    private Color foreColor;
    private Color selectedColor;
    private Color textColor;
    private int hoverIndex = -1;

    private CustomPanel outerPanel = new CustomPanel();
    private CustomLabel iconLabel = new CustomLabel();
    private CustomLabel nameLabel = new CustomLabel();
    private CustomLabel typeLabel = new CustomLabel();
    private CustomLabel inUseLabel = new CustomLabel();

    private final String CUSTOM = I18n.getText("custom");
    private final String PRESET = I18n.getText("preset");
    private final String IN_USE = I18n.getText("inUse");

    private MainFrame f;

    public StyleListRenderer(MainFrame f) {
        super(WIDE_ARTWORK_WIDTH, WIDE_ARTWORK_HEIGHT, WIDE_ARTWORK_HEIGHT);
        this.f = f;
        init();
    }

    private void init() {
        float opacity = 0.5f;
        typeLabel.setOpacity(opacity);

        typeLabel.setFont(tinyFont);
        inUseLabel.setFont(tinyFont);

        layoutCard(outerPanel, iconLabel, nameLabel, typeLabel, inUseLabel);
    }

    @Override
    public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
        UIStyle style = (UIStyle) value;

        setArtwork(style.getImgThumb(), null);

        outerPanel.setForeground(isSelected ? selectedColor : foreColor);
        iconLabel.setForeground(textColor);
        nameLabel.setForeground(textColor);
        typeLabel.setForeground(textColor);
        inUseLabel.setForeground(textColor);

        setCardText(nameLabel, style.getName());
        setCardText(typeLabel, style.isCustom() ? CUSTOM : PRESET);
        setCardText(inUseLabel, UIStyleStorage.currUIStyle == style ? IN_USE : "");

        outerPanel.setDrawBg(isSelected || hoverIndex == index);

        return outerPanel;
    }

    @Override
    public Component getRootComponent() {
        return outerPanel;
    }
}
