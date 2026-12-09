package net.doge.ui.widget.list.renderer.service;

import lombok.Data;
import net.doge.constant.core.ui.Fonts;
import net.doge.constant.core.ui.image.ImageConstants;
import net.doge.constant.core.ui.list.RendererConstants;
import net.doge.entity.service.NetRankInfo;
import net.doge.ui.widget.box.CustomBox;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.list.renderer.base.CustomListCellRenderer;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.util.core.StringUtil;
import net.doge.util.core.img.ImageUtil;
import net.doge.util.core.text.HtmlUtil;
import net.doge.util.core.text.LangUtil;
import net.doge.util.lmdata.manager.LMIconManager;
import net.doge.util.ui.ScaleUtil;

import javax.swing.*;
import java.awt.*;

/**
 * @author Doge
 * @description
 * @date 2020/12/7
 */
@Data
public class NetRankListRenderer extends CustomListCellRenderer {
    private final Font tinyFont = Fonts.NORMAL_TINY;
    private Color foreColor;
    private Color selectedColor;
    private Color textColor;
    private Color iconColor;
    private int hoverIndex = -1;

    private CustomPanel outerPanel = new CustomPanel();
    private CustomLabel iconLabel = new CustomLabel();
    private CustomLabel nameLabel = new CustomLabel();
    private CustomLabel playCountLabel = new CustomLabel();
    private CustomLabel updateFreLabel = new CustomLabel();
    private CustomLabel updateTimeLabel = new CustomLabel();

    private ImageIcon coverIcon = new ImageIcon();
    private ImageIcon rankIcon = new ImageIcon(ImageUtil.width(LMIconManager.getImage("list.rankItem"), ImageConstants.MEDIUM_WIDTH));

    public NetRankListRenderer() {
        init();
    }

    public void setIconColor(Color iconColor) {
        this.iconColor = iconColor;
        rankIcon = ImageUtil.dye(rankIcon, iconColor);
    }

    private void init() {
        iconLabel.setIconTextGap(ScaleUtil.scale(0));

        playCountLabel.setFont(tinyFont);
        updateFreLabel.setFont(tinyFont);
        updateTimeLabel.setFont(tinyFont);

        float opacity = 0.5f;
        playCountLabel.setOpacity(opacity);
        updateFreLabel.setOpacity(opacity);
        updateTimeLabel.setOpacity(opacity);

        outerPanel.setLayout(new BoxLayout(outerPanel, BoxLayout.Y_AXIS));

        int sh = ScaleUtil.scale(10);
        outerPanel.add(CustomBox.createVerticalStrut(sh));
        outerPanel.add(iconLabel);
        outerPanel.add(CustomBox.createVerticalStrut(sh));
        outerPanel.add(nameLabel);
        outerPanel.add(CustomBox.createVerticalGlue());
        outerPanel.add(playCountLabel);
        outerPanel.add(CustomBox.createVerticalStrut(sh));
        outerPanel.add(updateFreLabel);
        outerPanel.add(CustomBox.createVerticalStrut(sh));
        outerPanel.add(updateTimeLabel);
        outerPanel.add(CustomBox.createVerticalStrut(sh));
    }

    @Override
    public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
        NetRankInfo rankInfo = (NetRankInfo) value;

        if (rankInfo.hasCoverImgThumb()) {
            coverIcon.setImage(rankInfo.getCoverImgThumb());
            iconLabel.setIcon(coverIcon);
        } else iconLabel.setIcon(rankIcon);

        outerPanel.setForeground(isSelected ? selectedColor : foreColor);
        iconLabel.setForeground(textColor);
        nameLabel.setForeground(textColor);
        playCountLabel.setForeground(textColor);
        updateFreLabel.setForeground(textColor);
        updateTimeLabel.setForeground(textColor);

        int pw = RendererConstants.CELL_WIDTH, tw = RendererConstants.TEXT_WIDTH;
        String source = "<html></html>";
        String name = rankInfo.hasName() ? HtmlUtil.renderFontFallback(HtmlUtil.wrapLineByWidth(StringUtil.shorten(rankInfo.getName(), RendererConstants.STRING_MAX_LENGTH), tw)) : "";
        String playCount = rankInfo.hasPlayCount() ? HtmlUtil.renderFontFallback(LangUtil.formatNumber(rankInfo.getPlayCount()) + " 播放") : "";
        String updateFre = rankInfo.hasUpdateFre() ? HtmlUtil.renderFontFallback(rankInfo.getUpdateFre()) : "";
        String updateTime = rankInfo.hasUpdateTime() ? HtmlUtil.renderFontFallback(rankInfo.getUpdateTime() + " 更新") : "";

        iconLabel.setText(source);
        nameLabel.setText(name);
        playCountLabel.setText(playCount);
        updateFreLabel.setText(updateFre);
        updateTimeLabel.setText(updateTime);

        list.setFixedCellWidth(pw);

        outerPanel.setDrawBg(isSelected || hoverIndex == index);
        // 解决部分 Cell 显示不全问题
        outerPanel.revalidate();

        return outerPanel;
    }

    @Override
    public Component getRootComponent() {
        return outerPanel;
    }
}
