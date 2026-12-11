package net.doge.ui.widget.list.renderer.service;

import lombok.Data;
import net.doge.constant.core.ui.Fonts;
import net.doge.constant.core.ui.image.ImageConstants;
import net.doge.entity.service.NetRadioInfo;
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
public class NetRadioListRenderer extends CoverListCellRenderer {
    private final Font tinyFont = Fonts.NORMAL_TINY;
    private Color foreColor;
    private Color selectedColor;
    private Color textColor;
    private Color iconColor;
    private int hoverIndex = -1;

    private CustomPanel outerPanel = new CustomPanel();
    private CustomLabel iconLabel = new CustomLabel();
    private CustomLabel nameLabel = new CustomLabel();
    private CustomLabel dCustomLabel = new CustomLabel();
    private CustomLabel categoryLabel = new CustomLabel();
    private CustomLabel trackCountLabel = new CustomLabel();
//    private CustomLabel createTimeLabel = new CustomLabel();

    private static ImageIcon radioIcon = new ImageIcon(ImageUtil.width(LMIconManager.getImage("list.radioItem"), ImageConstants.MEDIUM_WIDTH));

    public NetRadioListRenderer() {
        init();
    }

    public void setIconColor(Color iconColor) {
        this.iconColor = iconColor;
        radioIcon = ImageUtil.dye(radioIcon, iconColor);
    }

    private void init() {
        dCustomLabel.setFont(tinyFont);
        categoryLabel.setFont(tinyFont);
        trackCountLabel.setFont(tinyFont);
//        createTimeLabel.setFont(tinyFont);

        float opacity = 0.5f;
        dCustomLabel.setOpacity(opacity);
        categoryLabel.setOpacity(opacity);
        trackCountLabel.setOpacity(opacity);

        layoutCard(outerPanel, iconLabel, nameLabel, dCustomLabel, categoryLabel, trackCountLabel);
    }

    @Override
    public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
        NetRadioInfo radioInfo = (NetRadioInfo) value;

        setArtwork(radioInfo.getCoverImgThumb(), radioIcon);

        outerPanel.setForeground(isSelected ? selectedColor : foreColor);
        iconLabel.setForeground(textColor);
        nameLabel.setForeground(textColor);
        dCustomLabel.setForeground(textColor);
        categoryLabel.setForeground(textColor);
        trackCountLabel.setForeground(textColor);
//        createTimeLabel.setForeground(textColor);

        String name = radioInfo.hasName() ? radioInfo.getName() : "";
        String dj = radioInfo.hasDj() ? radioInfo.getDj() : "";
        String category = radioInfo.hasCategory() ? radioInfo.getCategory() : "";
        String trackCount = radioInfo.hasTrackCount() ? radioInfo.getTrackCount() + " 节目" : "";
        String playCount = radioInfo.hasPlayCount() ? LangUtil.formatNumber(radioInfo.getPlayCount()) + " 播放" : "";
//        String createTime = radioInfo.hasCreateTime() ? radioInfo.getCreateTime() : "";

        setCardText(nameLabel, name);
        setCardText(dCustomLabel, dj);
        setCardText(categoryLabel, category);
        setCardDetails(trackCountLabel, trackCount, playCount);
//        createTimeLabel.setText(createTime);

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
