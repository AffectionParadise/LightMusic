package net.doge.ui.widget.list.renderer.service;

import lombok.Data;
import net.doge.constant.core.ui.Fonts;
import net.doge.constant.core.ui.image.ImageConstants;
import net.doge.entity.service.NetUserInfo;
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
public class NetUserListRenderer extends CoverListCellRenderer {
    private final Font tinyFont = Fonts.NORMAL_TINY;
    private Color foreColor;
    private Color selectedColor;
    private Color textColor;
    private Color iconColor;
    private int hoverIndex = -1;

    private CustomPanel outerPanel = new CustomPanel();
    private CustomLabel avatarLabel = new CustomLabel();
    private CustomLabel nameLabel = new CustomLabel();
    private CustomLabel genderLabel = new CustomLabel();
    //    private CustomLabel birthdayLabel = new CustomLabel();
//    private CustomLabel areaLabel = new CustomLabel();
    private CustomLabel followLabel = new CustomLabel();
    private CustomLabel playlistCountLabel = new CustomLabel();

    private static ImageIcon userIcon = new ImageIcon(ImageUtil.width(LMIconManager.getImage("list.userItem"), ImageConstants.MEDIUM_WIDTH));

    public NetUserListRenderer() {
        init();
    }

    public void setIconColor(Color iconColor) {
        this.iconColor = iconColor;
        userIcon = ImageUtil.dye(userIcon, iconColor);
    }

    private void init() {
        genderLabel.setFont(tinyFont);
//        birthdayLabel.setFont(tinyFont);
//        areaLabel.setFont(tinyFont);
        followLabel.setFont(tinyFont);
        playlistCountLabel.setFont(tinyFont);

        float opacity = 0.5f;
        genderLabel.setOpacity(opacity);
        followLabel.setOpacity(opacity);
        playlistCountLabel.setOpacity(opacity);

        layoutCard(outerPanel, avatarLabel, nameLabel, genderLabel, followLabel, playlistCountLabel);
    }

    @Override
    public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
        NetUserInfo userInfo = (NetUserInfo) value;

        setArtwork(userInfo.getAvatarThumb(), userIcon);

        outerPanel.setForeground(isSelected ? selectedColor : foreColor);
        avatarLabel.setForeground(textColor);
        nameLabel.setForeground(textColor);
        genderLabel.setForeground(textColor);
//        birthdayLabel.setForeground(textColor);
//        areaLabel.setForeground(textColor);
        followLabel.setForeground(textColor);
        playlistCountLabel.setForeground(textColor);

        String name = userInfo.hasName() ? userInfo.getName() : "";
        String gender = userInfo.hasGender() ? userInfo.getGender() : "";
        boolean hasRadioCount = userInfo.hasRadioCount(), hasProgramCount = userInfo.hasProgramCount();
        String playlistCount = userInfo.hasPlaylistCount() ? userInfo.getPlaylistCount() + " 歌单"
                : hasRadioCount && hasProgramCount ? userInfo.getRadioCount() + " 电台，" + userInfo.getProgramCount() + " 节目"
                : hasRadioCount ? userInfo.getRadioCount() + " 电台"
                : hasProgramCount ? userInfo.getProgramCount() + (userInfo.fromDt() ? " 专辑" : userInfo.fromBI() ? " 视频" : " 节目")
                : "";
        String follow = userInfo.hasFollow() ? LangUtil.formatNumber(userInfo.getFollow()) + " 关注" : "";
        String fan = userInfo.hasFan() ? LangUtil.formatNumber(userInfo.getFan()) + " 粉丝" : "";

        setCardText(nameLabel, name);
        setCardText(genderLabel, gender);
        setCardText(playlistCountLabel, playlistCount);
        setCardDetails(followLabel, follow, fan);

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
