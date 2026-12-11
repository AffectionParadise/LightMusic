package net.doge.ui.widget.list.renderer.service;

import lombok.Data;
import net.doge.constant.core.ui.Fonts;
import net.doge.constant.core.ui.image.ImageConstants;
import net.doge.entity.service.NetArtistInfo;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.list.renderer.base.CoverListCellRenderer;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.util.core.img.ImageUtil;
import net.doge.util.lmdata.manager.LMIconManager;

import javax.swing.*;
import java.awt.*;

/**
 * @author Doge
 * @description
 * @date 2020/12/7
 */
@Data
public class NetArtistListRenderer extends CoverListCellRenderer {
    private final Font tinyFont = Fonts.NORMAL_TINY;
    private Color foreColor;
    private Color selectedColor;
    private Color textColor;
    private Color iconColor;
    private int hoverIndex = -1;

    private CustomPanel outerPanel = new CustomPanel();
    private CustomLabel iconLabel = new CustomLabel();
    private CustomLabel nameLabel = new CustomLabel();
    private CustomLabel songNumLabel = new CustomLabel();
    private CustomLabel albumNumLabel = new CustomLabel();
    private CustomLabel mvNumLabel = new CustomLabel();

    private static ImageIcon artistIcon = new ImageIcon(ImageUtil.width(LMIconManager.getImage("list.artistItem"), ImageConstants.MEDIUM_WIDTH));

    public NetArtistListRenderer() {
        init();
    }

    public void setIconColor(Color iconColor) {
        this.iconColor = iconColor;
        artistIcon = ImageUtil.dye(artistIcon, iconColor);
    }

    private void init() {
        songNumLabel.setFont(tinyFont);
        albumNumLabel.setFont(tinyFont);
        mvNumLabel.setFont(tinyFont);

        float opacity = 0.5f;
        songNumLabel.setOpacity(opacity);
        albumNumLabel.setOpacity(opacity);
        mvNumLabel.setOpacity(opacity);

        layoutCard(outerPanel, iconLabel, nameLabel, songNumLabel, albumNumLabel, mvNumLabel);
    }

    @Override
    public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
        NetArtistInfo artistInfo = (NetArtistInfo) value;

        setArtwork(artistInfo.getCoverImgThumb(), artistIcon);

        outerPanel.setForeground(isSelected ? selectedColor : foreColor);
        iconLabel.setForeground(textColor);
        nameLabel.setForeground(textColor);
        songNumLabel.setForeground(textColor);
        albumNumLabel.setForeground(textColor);
        mvNumLabel.setForeground(textColor);

        String name = artistInfo.hasName() ? artistInfo.getName() : "";
        String songNum = artistInfo.hasSongNum() ? artistInfo.fromME() ? artistInfo.getSongNum() + " 电台" : artistInfo.getSongNum() + " 歌曲" : "";
        String albumNum = artistInfo.hasAlbumNum() ? artistInfo.getAlbumNum() + " 专辑" : "";
        String mvNum = artistInfo.hasMvNum() ? artistInfo.getMvNum() + " MV" : "";

        setCardText(nameLabel, name);
        setCardText(songNumLabel, songNum);
        setCardText(albumNumLabel, albumNum);
        setCardText(mvNumLabel, mvNum);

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
