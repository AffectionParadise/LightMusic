package net.doge.ui.widget.list.renderer.service;

import lombok.Data;
import net.doge.constant.core.ui.Fonts;
import net.doge.constant.core.ui.image.ImageConstants;
import net.doge.entity.service.NetMvInfo;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.list.renderer.base.CoverListCellRenderer;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.util.core.img.ImageUtil;
import net.doge.util.core.text.LangUtil;
import net.doge.util.lmdata.manager.LMIconManager;
import net.doge.util.media.DurationUtil;

import javax.swing.*;
import java.awt.*;

/**
 * @author Doge
 * @description
 * @date 2020/12/7
 */
@Data
public class NetMvListRenderer extends CoverListCellRenderer {
    private final Font tinyFont = Fonts.NORMAL_TINY;
    private Color foreColor;
    private Color selectedColor;
    private Color textColor;
    private Color iconColor;
    private int hoverIndex = -1;

    private CustomPanel outerPanel = new CustomPanel();
    private CustomLabel iconLabel = new CustomLabel();
    private CustomLabel nameLabel = new CustomLabel();
    private CustomLabel artistLabel = new CustomLabel();
    private CustomLabel durationLabel = new CustomLabel();
    private CustomLabel pubTimeLabel = new CustomLabel();

    private static ImageIcon mvIcon = new ImageIcon(ImageUtil.width(LMIconManager.getImage("list.mvItem"), ImageConstants.MEDIUM_WIDTH));

    public NetMvListRenderer() {
        super(WIDE_ARTWORK_WIDTH, WIDE_ARTWORK_HEIGHT, SQUARE_ARTWORK_SIZE);
        init();
    }

    public void setIconColor(Color iconColor) {
        this.iconColor = iconColor;
        mvIcon = ImageUtil.dye(mvIcon, iconColor);
    }

    private void init() {
        artistLabel.setFont(tinyFont);
        durationLabel.setFont(tinyFont);
        pubTimeLabel.setFont(tinyFont);

        float opacity = 0.5f;
        artistLabel.setOpacity(opacity);
        durationLabel.setOpacity(opacity);
        pubTimeLabel.setOpacity(opacity);

        layoutCard(outerPanel, iconLabel, nameLabel, artistLabel, durationLabel, pubTimeLabel);
    }

    @Override
    public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
        NetMvInfo mvInfo = (NetMvInfo) value;

        setArtwork(mvInfo.getCoverImgThumb(), mvIcon);

        outerPanel.setForeground(isSelected ? selectedColor : foreColor);
        iconLabel.setForeground(textColor);
        nameLabel.setForeground(textColor);
        artistLabel.setForeground(textColor);
        durationLabel.setForeground(textColor);
        pubTimeLabel.setForeground(textColor);

        String name = mvInfo.hasName() ? mvInfo.getName() : "";
        String artist = mvInfo.hasArtist() ? mvInfo.getArtist() : "";
        String duration = mvInfo.hasDuration() ? DurationUtil.format(mvInfo.getDuration()) : "--:--";
        String playCount = mvInfo.hasPlayCount() ? LangUtil.formatNumber(mvInfo.getPlayCount()) + " 播放" : "";
        String pubTime = mvInfo.hasPubTime() ? mvInfo.getPubTime() : "";

        setCardText(nameLabel, name);
        setCardText(artistLabel, artist);
        setCardDetails(durationLabel, duration, playCount);
        setCardText(pubTimeLabel, pubTime);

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
