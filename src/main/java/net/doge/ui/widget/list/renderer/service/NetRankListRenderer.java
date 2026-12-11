package net.doge.ui.widget.list.renderer.service;

import lombok.Data;
import net.doge.constant.core.ui.Fonts;
import net.doge.constant.core.ui.image.ImageConstants;
import net.doge.entity.service.NetRankInfo;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.list.renderer.base.CoverListCellRenderer;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.util.core.img.ImageUtil;
import net.doge.util.core.text.LangUtil;
import net.doge.util.lmdata.manager.LMIconManager;

import javax.swing.*;
import java.awt.*;

/**
 * @author Doge
 * @description
 * @date 2020/12/7
 */
@Data
public class NetRankListRenderer extends CoverListCellRenderer {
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

    private ImageIcon rankIcon = new ImageIcon(ImageUtil.width(LMIconManager.getImage("list.rankItem"), ImageConstants.MEDIUM_WIDTH));

    public NetRankListRenderer() {
        init();
    }

    public void setIconColor(Color iconColor) {
        this.iconColor = iconColor;
        rankIcon = ImageUtil.dye(rankIcon, iconColor);
    }

    private void init() {
        playCountLabel.setFont(tinyFont);
        updateFreLabel.setFont(tinyFont);
        updateTimeLabel.setFont(tinyFont);

        float opacity = 0.5f;
        playCountLabel.setOpacity(opacity);
        updateFreLabel.setOpacity(opacity);
        updateTimeLabel.setOpacity(opacity);

        layoutCard(outerPanel, iconLabel, nameLabel, playCountLabel, updateFreLabel, updateTimeLabel);
    }

    @Override
    public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
        NetRankInfo rankInfo = (NetRankInfo) value;

        setArtwork(rankInfo.getCoverImgThumb(), rankIcon);

        outerPanel.setForeground(isSelected ? selectedColor : foreColor);
        iconLabel.setForeground(textColor);
        nameLabel.setForeground(textColor);
        playCountLabel.setForeground(textColor);
        updateFreLabel.setForeground(textColor);
        updateTimeLabel.setForeground(textColor);

        String name = rankInfo.hasName() ? rankInfo.getName() : "";
        String playCount = rankInfo.hasPlayCount() ? LangUtil.formatNumber(rankInfo.getPlayCount()) + " 播放" : "";
        String updateFre = rankInfo.hasUpdateFre() ? rankInfo.getUpdateFre() : "";
        String updateTime = rankInfo.hasUpdateTime() ? rankInfo.getUpdateTime() + " 更新" : "";

        setCardText(nameLabel, name);
        setCardText(playCountLabel, playCount);
        setCardText(updateFreLabel, updateFre);
        setCardText(updateTimeLabel, updateTime);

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
