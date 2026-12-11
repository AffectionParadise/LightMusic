package net.doge.ui.widget.list.renderer.service;

import lombok.Data;
import net.doge.constant.core.ui.Fonts;
import net.doge.constant.core.ui.image.ImageConstants;
import net.doge.entity.service.NetSheetInfo;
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
public class NetSheetListRenderer extends CoverListCellRenderer {
    private final Font tinyFont = Fonts.NORMAL_TINY;
    private Color foreColor;
    private Color selectedColor;
    private Color textColor;
    private Color iconColor;
    private int hoverIndex = -1;

    private CustomPanel outerPanel = new CustomPanel();
    private CustomLabel iconLabel = new CustomLabel();
    private CustomLabel nameLabel = new CustomLabel();
    private CustomLabel difficultyLabel = new CustomLabel();
    private CustomLabel playVersionLabel = new CustomLabel();
    private CustomLabel chordNameLabel = new CustomLabel();
    private CustomLabel bpmLabel = new CustomLabel();

    private static ImageIcon sheetIcon = new ImageIcon(ImageUtil.width(LMIconManager.getImage("list.sheetItem"), ImageConstants.MEDIUM_WIDTH));

    public NetSheetListRenderer() {
        init();
    }

    public void setIconColor(Color iconColor) {
        this.iconColor = iconColor;
        sheetIcon = ImageUtil.dye(sheetIcon, iconColor);
    }

    private void init() {
        difficultyLabel.setFont(tinyFont);
        playVersionLabel.setFont(tinyFont);
        chordNameLabel.setFont(tinyFont);
        bpmLabel.setFont(tinyFont);

        float opacity = 0.5f;
        difficultyLabel.setOpacity(opacity);
        playVersionLabel.setOpacity(opacity);
        chordNameLabel.setOpacity(opacity);
        bpmLabel.setOpacity(opacity);

        layoutCard(outerPanel, iconLabel, nameLabel, difficultyLabel, playVersionLabel, chordNameLabel, bpmLabel);
    }

    @Override
    public Component getListCellRendererComponent(JList<?> list, Object value, int index, boolean isSelected, boolean cellHasFocus) {
        NetSheetInfo sheetInfo = (NetSheetInfo) value;

        setArtwork(sheetInfo.getCoverImg(), sheetIcon);

        outerPanel.setForeground(isSelected ? selectedColor : foreColor);
        iconLabel.setForeground(textColor);
        nameLabel.setForeground(textColor);
        difficultyLabel.setForeground(textColor);
        playVersionLabel.setForeground(textColor);
        chordNameLabel.setForeground(textColor);
        bpmLabel.setForeground(textColor);

        String name = sheetInfo.hasName() ? sheetInfo.getName() : "";
        String difficulty = sheetInfo.hasDifficulty() ? sheetInfo.getDifficulty() + "难度" : "";
        String musicKey = sheetInfo.hasMusicKey() ? sheetInfo.getMusicKey() + "调" : "";
        String playVersion = sheetInfo.hasPlayVersion() ? sheetInfo.getPlayVersion() : "";
        String chordName = sheetInfo.hasChordName() ? sheetInfo.getChordName() : "";
        String bpm = sheetInfo.hasBpm() ? sheetInfo.getBpm() + " 拍/分钟" : "";
        String pageSize = sheetInfo.hasPageSize() ? sheetInfo.getPageSize() + " 页" : "";

        setCardText(nameLabel, name);
        setCardDetails(difficultyLabel, difficulty, musicKey);
        setCardText(playVersionLabel, playVersion);
        setCardText(chordNameLabel, chordName);
        setCardDetails(bpmLabel, bpm, pageSize);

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
