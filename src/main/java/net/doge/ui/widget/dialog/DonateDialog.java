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
import net.doge.util.core.os.DesktopUtil;
import net.doge.util.lmdata.manager.LMIconManager;
import net.doge.util.ui.ScaleUtil;

import javax.swing.*;
import java.awt.*;

/**
 * @author Doge
 * @description 捐赠对话框
 * @date 2021/1/5
 */
public class DonateDialog extends AbstractTitledDialog {
    private static final String[][] THANK_PROJECTS = {
            {"Folia", SoftInfo.FOLIA_SOURCE},
            {"NeteaseCloudMusicApi", "https://github.com/Binaryify/NeteaseCloudMusicApi"},
            {"Kugou-api", "https://github.com/ecitlm/Kugou-api"},
            {"KuGouMusicApi", "https://github.com/MakcRe/KuGouMusicApi"},
            {"QQMusicApi", "https://github.com/jsososo/QQMusicApi"},
            {"kuwoMusicApi", "https://github.com/QiuYaohong/kuwoMusicApi"},
            {"MiguMusicApi", "https://github.com/jsososo/MiguMusicApi"},
            {"bilibili-API-collect", "https://github.com/SocialSisterYi/bilibili-API-collect"},
            {"lx-music-source", "https://github.com/lyswhut/lx-music-source"},
            {"MusicDownload", "https://github.com/QiuChenlyOpenSource/MusicDownload"},
            {"musicdl", "https://github.com/CharlesPikachu/musicdl"}
    };

    private final DialogButton yes;

    // 收款码
    private final ImageIcon weixinIcon = LMIconManager.getIcon("dialog.weixin");
    private final ImageIcon alipayIcon = LMIconManager.getIcon("dialog.alipay");

    private final CustomPanel messagePanel = new CustomPanel();
    private final CustomLabel messageLabel = new CustomLabel();
    private final CustomPanel centerPanel = new CustomPanel();
    private final CustomPanel cPanel = new CustomPanel();
    private final CustomPanel leftPanel = new CustomPanel();
    private final CustomLabel weixinLabel = new CustomLabel(I18n.getText("weixin"));
    private final CustomPanel rightPanel = new CustomPanel();
    private final CustomLabel alipayLabel = new CustomLabel(I18n.getText("alipay"));
    private final CustomPanel thankPanel = new CustomPanel();
    private final CustomLabel thankTitleLabel = new CustomLabel(I18n.getText("openSourceThanks"));
    private final CustomPanel buttonPanel = new CustomPanel();

    public DonateDialog(MainFrame f) {
        super(f, I18n.getText("donateTitle"));

        Color textColor = UIStyleStorage.currUIStyle.getTextColor();
        yes = new DialogButton(I18n.getText("ok"), textColor);
    }

    public void showDialog() {
        initTitleBar();
        initView();
        pack();
        updateBgImg();
        setLocationRelativeTo(null);

        f.currDialogs.add(this);
        setVisible(true);
    }

    private void initView() {
        Color textColor = UIStyleStorage.currUIStyle.getTextColor();

        messageLabel.setForeground(textColor);
        weixinLabel.setForeground(textColor);
        alipayLabel.setForeground(textColor);
        thankTitleLabel.setForeground(textColor);
        thankTitleLabel.setOpacity(0.8f);

        messagePanel.add(messageLabel);
        messagePanel.setBorder(new HDEmptyBorder(0, 0, 20, 0));

        weixinLabel.setVerticalTextPosition(SwingConstants.TOP);
        alipayLabel.setVerticalTextPosition(SwingConstants.TOP);
        weixinLabel.setHorizontalTextPosition(SwingConstants.CENTER);
        alipayLabel.setHorizontalTextPosition(SwingConstants.CENTER);
        int gap = ScaleUtil.scale(15);
        weixinLabel.setIconTextGap(gap);
        alipayLabel.setIconTextGap(gap);
        weixinLabel.setIcon(weixinIcon);
        alipayLabel.setIcon(alipayIcon);
        leftPanel.add(weixinLabel);
        rightPanel.add(alipayLabel);
        cPanel.setLayout(new BoxLayout(cPanel, BoxLayout.X_AXIS));
        cPanel.add(leftPanel);
        cPanel.add(rightPanel);

        thankPanel.setBorder(new HDEmptyBorder(15, 0, 0, 0));
        thankPanel.setLayout(new BoxLayout(thankPanel, BoxLayout.Y_AXIS));
        thankTitleLabel.setAlignmentX(Component.CENTER_ALIGNMENT);
        thankPanel.add(thankTitleLabel);

        int projectGap = ScaleUtil.scale(8);
        CustomPanel projectPanel = new CustomPanel(new GridLayout(0, 3, projectGap, projectGap));
        projectPanel.setBorder(new HDEmptyBorder(10, 20, 0, 20));
        projectPanel.setAlignmentX(Component.CENTER_ALIGNMENT);
        for (String[] project : THANK_PROJECTS) {
            String name = project[0], url = project[1];
            DialogButton projectButton = new DialogButton(name, textColor);
            projectButton.addActionListener(e -> DesktopUtil.browse(url));
            projectPanel.add(projectButton);
        }
        thankPanel.add(projectPanel);

        centerPanel.setLayout(new BorderLayout());
        centerPanel.add(messagePanel, BorderLayout.NORTH);
        centerPanel.add(cPanel, BorderLayout.CENTER);
        centerPanel.add(thankPanel, BorderLayout.SOUTH);

        HDFlowLayout fl = new HDFlowLayout();
        fl.setHgap(ScaleUtil.scale(20));
        buttonPanel.setLayout(fl);
        buttonPanel.add(yes);
        buttonPanel.setBorder(new HDEmptyBorder(15, 0, 10, 0));

        globalPanel.add(centerPanel, BorderLayout.CENTER);
        globalPanel.add(buttonPanel, BorderLayout.SOUTH);

        yes.addActionListener(e -> close());
    }
}
