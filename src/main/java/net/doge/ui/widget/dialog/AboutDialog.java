package net.doge.ui.widget.dialog;

import net.doge.constant.core.lang.I18n;
import net.doge.constant.core.meta.SoftInfo;
import net.doge.constant.core.ui.style.UIStyleStorage;
import net.doge.ui.MainFrame;
import net.doge.ui.core.layout.HDFlowLayout;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.button.DialogButton;
import net.doge.ui.widget.dialog.base.AbstractTitledDialog;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.util.core.img.ImageUtil;
import net.doge.util.core.os.DesktopUtil;
import net.doge.util.lmdata.manager.LMIconManager;
import net.doge.util.ui.ScaleUtil;

import javax.swing.*;
import java.awt.*;

/**
 * @author Doge
 * @description 关于对话框
 * @date 2021/1/5
 */
public class AboutDialog extends AbstractTitledDialog {
    private final DialogButton yes;
    private final DialogButton lightMusicSourceButton;
    private final DialogButton foliaSourceButton;
    private final DialogButton licenseButton;

    private final ImageIcon appIcon = LMIconManager.getIcon("title.title");

    private final CustomPanel centerPanel = new CustomPanel();
    private final CustomPanel appPanel = new CustomPanel();
    private final CustomLabel appLabel = new CustomLabel();
    private final CustomPanel versionPanel = new CustomPanel();
    private final CustomLabel versionLabel = new CustomLabel(I18n.getText("version") + SoftInfo.VERSION);
    private final CustomPanel jdkVersionPanel = new CustomPanel();
    private final CustomLabel jdkVersionLabel = new CustomLabel(I18n.getText("jdkVersion") + SoftInfo.JDK_VERSION);
    private final CustomPanel technoPanel = new CustomPanel();
    private final CustomLabel technoLabel = new CustomLabel(I18n.getText("techno"));
    private final CustomPanel websitePanel = new CustomPanel();
    private final CustomLabel websiteLabel = new CustomLabel(I18n.getText("website") + SoftInfo.WEBSITE);
    private final CustomPanel mailPanel = new CustomPanel();
    private final CustomLabel mailLabel = new CustomLabel(I18n.getText("mail") + SoftInfo.MAIL);
    private final CustomPanel licensePanel = new CustomPanel();
    private final CustomLabel copyrightLabel = new CustomLabel("Copyright © 2023 AffectionParadise");
    private final CustomLabel licenseLabel = new CustomLabel(I18n.getText("aboutLicenseNotice"));
    private final CustomPanel sourcePanel = new CustomPanel();
    private final CustomPanel buttonPanel = new CustomPanel();

    public AboutDialog(MainFrame f) {
        super(f, I18n.getText("aboutTitle"));

        Color textColor = UIStyleStorage.currUIStyle.getTextColor();
        yes = new DialogButton(I18n.getText("ok"), textColor);
        lightMusicSourceButton = new DialogButton(I18n.getText("lightMusicSource"), textColor);
        foliaSourceButton = new DialogButton(I18n.getText("foliaSource"), textColor);
        licenseButton = new DialogButton(I18n.getText("agplLicense"), textColor);
    }

    public void showDialog() {
        initView();
        initTitleBar();

        pack();
        updateBgImg();
        setLocationRelativeTo(null);

        f.currDialogs.add(this);
        setVisible(true);
    }

    private void initView() {
        Color textColor = UIStyleStorage.currUIStyle.getTextColor();

        appLabel.setText(f.TITLE);
        appLabel.setIcon(ImageUtil.dye(appIcon, textColor));
        appLabel.setIconTextGap(ScaleUtil.scale(15));

        appLabel.setForeground(textColor);
        versionLabel.setForeground(textColor);
        jdkVersionLabel.setForeground(textColor);
        technoLabel.setForeground(textColor);
        websiteLabel.setForeground(textColor);
        mailLabel.setForeground(textColor);
        copyrightLabel.setForeground(textColor);
        licenseLabel.setForeground(textColor);

        float opacity = 0.8f;
        appLabel.setOpacity(opacity);
        versionLabel.setOpacity(opacity);
        jdkVersionLabel.setOpacity(opacity);
        technoLabel.setOpacity(opacity);
        websiteLabel.setOpacity(opacity);
        mailLabel.setOpacity(opacity);
        copyrightLabel.setOpacity(opacity);
        licenseLabel.setOpacity(opacity);

        appPanel.add(appLabel);
        versionPanel.add(versionLabel);
        jdkVersionPanel.add(jdkVersionLabel);
        technoPanel.add(technoLabel);
        websitePanel.add(websiteLabel);
        mailPanel.add(mailLabel);
        licensePanel.setLayout(new BoxLayout(licensePanel, BoxLayout.Y_AXIS));
        copyrightLabel.setAlignmentX(CENTER_ALIGNMENT);
        licenseLabel.setAlignmentX(CENTER_ALIGNMENT);
        licensePanel.add(copyrightLabel);
        licensePanel.add(licenseLabel);
        sourcePanel.add(lightMusicSourceButton);
        sourcePanel.add(foliaSourceButton);
        sourcePanel.add(licenseButton);

        HDEmptyBorder eb = new HDEmptyBorder(0, 0, 10, 0);
        appPanel.setBorder(eb);
        versionPanel.setBorder(eb);
        jdkVersionPanel.setBorder(eb);
        technoPanel.setBorder(eb);
        websitePanel.setBorder(eb);
        mailPanel.setBorder(eb);
        licensePanel.setBorder(eb);

        centerPanel.setLayout(new BoxLayout(centerPanel, BoxLayout.Y_AXIS));
        centerPanel.add(appPanel);
        centerPanel.add(versionPanel);
        centerPanel.add(jdkVersionPanel);
        centerPanel.add(technoPanel);
        centerPanel.add(websitePanel);
        centerPanel.add(mailPanel);
        centerPanel.add(licensePanel);
        centerPanel.add(sourcePanel);

        HDFlowLayout fl = new HDFlowLayout();
        fl.setHgap(ScaleUtil.scale(20));
        buttonPanel.setLayout(fl);
        buttonPanel.add(yes);
        buttonPanel.setBorder(new HDEmptyBorder(15, 0, 10, 0));

        globalPanel.add(centerPanel, BorderLayout.CENTER);
        globalPanel.add(buttonPanel, BorderLayout.SOUTH);

        yes.addActionListener(e -> close());
        lightMusicSourceButton.addActionListener(e -> DesktopUtil.browse(SoftInfo.WEBSITE));
        foliaSourceButton.addActionListener(e -> DesktopUtil.browse(SoftInfo.FOLIA_SOURCE));
        licenseButton.addActionListener(e -> DesktopUtil.browse(SoftInfo.LICENSE));
    }
}
