package net.doge.ui.widget.list.renderer.service;

import lombok.Data;
import net.doge.constant.core.ui.Fonts;
import net.doge.constant.core.ui.image.ImageConstants;
import net.doge.constant.core.ui.list.RendererConstants;
import net.doge.entity.service.NetUserInfo;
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
public class NetUserListRenderer extends CustomListCellRenderer {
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
    private CustomLabel fanLabel = new CustomLabel();
    private CustomLabel playlistCountLabel = new CustomLabel();

    private ImageIcon avatarIcon = new ImageIcon();
    private static ImageIcon userIcon = new ImageIcon(ImageUtil.width(LMIconManager.getImage("list.userItem"), ImageConstants.MEDIUM_WIDTH));

    public NetUserListRenderer() {
        init();
    }

    public void setIconColor(Color iconColor) {
        this.iconColor = iconColor;
        userIcon = ImageUtil.dye(userIcon, iconColor);
    }

    private void init() {
        avatarLabel.setIconTextGap(ScaleUtil.scale(0));

        genderLabel.setFont(tinyFont);
//        birthdayLabel.setFont(tinyFont);
//        areaLabel.setFont(tinyFont);
        followLabel.setFont(tinyFont);
        fanLabel.setFont(tinyFont);
        playlistCountLabel.setFont(tinyFont);

        float opacity = 0.5f;
        genderLabel.setOpacity(opacity);
        followLabel.setOpacity(opacity);
        fanLabel.setOpacity(opacity);
        playlistCountLabel.setOpacity(opacity);

        outerPanel.setLayout(new BoxLayout(outerPanel, BoxLayout.Y_AXIS));

        int sh = ScaleUtil.scale(10);
        outerPanel.add(CustomBox.createVerticalStrut(sh));
        outerPanel.add(avatarLabel);
        outerPanel.add(CustomBox.createVerticalStrut(sh));
        outerPanel.add(nameLabel);
        outerPanel.add(CustomBox.createVerticalGlue());
        outerPanel.add(genderLabel);
        outerPanel.add(CustomBox.createVerticalStrut(sh));
        outerPanel.add(followLabel);
        outerPanel.add(CustomBox.createVerticalStrut(sh));
        outerPanel.add(fanLabel);
        outerPanel.add(CustomBox.createVerticalStrut(sh));
        outerPanel.add(playlistCountLabel);
        outerPanel.add(CustomBox.createVerticalStrut(sh));
    }

    @Override
    public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
        NetUserInfo userInfo = (NetUserInfo) value;

        if (userInfo.hasAvatarThumb()) {
            avatarIcon.setImage(userInfo.getAvatarThumb());
            avatarLabel.setIcon(avatarIcon);
        } else avatarLabel.setIcon(userIcon);

        outerPanel.setForeground(isSelected ? selectedColor : foreColor);
        avatarLabel.setForeground(textColor);
        nameLabel.setForeground(textColor);
        genderLabel.setForeground(textColor);
//        birthdayLabel.setForeground(textColor);
//        areaLabel.setForeground(textColor);
        followLabel.setForeground(textColor);
        fanLabel.setForeground(textColor);
        playlistCountLabel.setForeground(textColor);

        int pw = RendererConstants.CELL_WIDTH, tw = RendererConstants.TEXT_WIDTH;
        String source = "<html></html>";
        String name = userInfo.hasName() ? HtmlUtil.renderFontFallback(HtmlUtil.wrapLineByWidth(StringUtil.shorten(userInfo.getName(), RendererConstants.STRING_MAX_LENGTH), tw)) : "";
        String gender = userInfo.hasGender() ? HtmlUtil.renderFontFallback(userInfo.getGender()) : "";
        boolean hasRadioCount = userInfo.hasRadioCount(), hasProgramCount = userInfo.hasProgramCount();
        String playlistCount = userInfo.hasPlaylistCount() ? HtmlUtil.renderFontFallback(userInfo.getPlaylistCount() + " 歌单")
                : hasRadioCount && hasProgramCount ? HtmlUtil.renderFontFallback(userInfo.getRadioCount() + " 电台，" + userInfo.getProgramCount() + " 节目")
                : hasRadioCount ? HtmlUtil.renderFontFallback(userInfo.getRadioCount() + " 电台")
                : hasProgramCount ? HtmlUtil.renderFontFallback(userInfo.getProgramCount() + (userInfo.fromDt() ? " 专辑" : userInfo.fromBI() ? " 视频" : " 节目"))
                : "";
        String follow = userInfo.hasFollow() ? HtmlUtil.renderFontFallback(LangUtil.formatNumber(userInfo.getFollow()) + " 关注") : "";
        String fan = userInfo.hasFan() ? HtmlUtil.renderFontFallback(LangUtil.formatNumber(userInfo.getFan()) + " 粉丝") : "";

        avatarLabel.setText(source);
        nameLabel.setText(name);
        genderLabel.setText(gender);
        playlistCountLabel.setText(playlistCount);
        followLabel.setText(follow);
        fanLabel.setText(fan);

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