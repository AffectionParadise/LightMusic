package net.doge.ui.widget.list.renderer.service;

import lombok.Data;
import net.doge.constant.core.ui.Fonts;
import net.doge.constant.core.ui.image.ImageConstants;
import net.doge.entity.service.NetPlaylistInfo;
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
public class NetPlaylistListRenderer extends CoverListCellRenderer {
    private final Font tinyFont = Fonts.NORMAL_TINY;
    private Color foreColor;
    private Color selectedColor;
    private Color textColor;
    private Color iconColor;
    private int hoverIndex = -1;

    private CustomPanel outerPanel = new CustomPanel();
    private CustomLabel iconLabel = new CustomLabel();
    private CustomLabel nameLabel = new CustomLabel();
    private CustomLabel creatorLabel = new CustomLabel();
    private CustomLabel playCountLabel = new CustomLabel();
    private CustomLabel trackCountLabel = new CustomLabel();

    private static ImageIcon playlistIcon = new ImageIcon(ImageUtil.width(LMIconManager.getImage("list.playlistItem"), ImageConstants.MEDIUM_WIDTH));

    public NetPlaylistListRenderer() {
        init();
    }

    public void setIconColor(Color iconColor) {
        this.iconColor = iconColor;
        playlistIcon = ImageUtil.dye(playlistIcon, iconColor);
    }

    private void init() {
        creatorLabel.setFont(tinyFont);
        playCountLabel.setFont(tinyFont);
        trackCountLabel.setFont(tinyFont);

        float opacity = 0.5f;
        creatorLabel.setOpacity(opacity);
        playCountLabel.setOpacity(opacity);
        trackCountLabel.setOpacity(opacity);

        layoutCard(outerPanel, iconLabel, nameLabel, creatorLabel, trackCountLabel, playCountLabel);
    }

    @Override
    public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
        NetPlaylistInfo playlistInfo = (NetPlaylistInfo) value;

        setArtwork(playlistInfo.getCoverImgThumb(), playlistIcon);

        outerPanel.setForeground(isSelected ? selectedColor : foreColor);

        iconLabel.setForeground(textColor);
        nameLabel.setForeground(textColor);
        creatorLabel.setForeground(textColor);
        playCountLabel.setForeground(textColor);
        trackCountLabel.setForeground(textColor);

        String name = playlistInfo.hasName() ? playlistInfo.getName() : "";
        String creator = playlistInfo.hasCreator() ? playlistInfo.getCreator() : "";
        String playCount = playlistInfo.hasPlayCount() ? LangUtil.formatNumber(playlistInfo.getPlayCount()) + " 播放" : "";
        String trackCount = playlistInfo.hasTrackCount() ? playlistInfo.getTrackCount() + " 歌曲" : "";

        setCardText(nameLabel, name);
        setCardText(creatorLabel, creator);
        setCardText(playCountLabel, playCount);
        setCardText(trackCountLabel, trackCount);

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
