package net.doge.ui.settings;

import net.doge.ui.typography.Fonts;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.box.CustomBox;
import net.doge.ui.widget.button.NavigationButton;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.ui.widget.panel.RoundedCard;
import net.doge.infra.image.ScaleUtil;

import javax.swing.*;
import javax.swing.border.Border;
import java.awt.*;

// 设置卡片和对应的锚点使用同一标题，内容高度由实际设置行决定。
final class SettingsCard extends CustomPanel {
    final String title;
    final NavigationButton anchor;
    final CustomBox rows = CustomBox.createVerticalBox();
    final RoundedCard surface = new RoundedCard(0.1f, true, new BorderLayout(0, ScaleUtil.scale(6)));

    SettingsCard(String title, Border cardPadding, Color textColor) {
        super(new BorderLayout());
        this.title = title;
        anchor = new NavigationButton(title, null, true);
        setAlignmentX(Component.LEFT_ALIGNMENT);
        setBorder(new HDEmptyBorder(0, 0, 12, 0));
        surface.setBorder(cardPadding);
        CustomLabel heading = new CustomLabel(title);
        heading.setHorizontalAlignment(SwingConstants.LEADING);
        heading.setForeground(textColor);
        heading.setFont(Fonts.NORMAL_TITLE2);
        surface.add(heading, BorderLayout.NORTH);
        surface.add(rows, BorderLayout.CENTER);
        add(surface, BorderLayout.CENTER);
    }

    @Override
    public Dimension getMaximumSize() {
        return new Dimension(Integer.MAX_VALUE, getPreferredSize().height);
    }
}
