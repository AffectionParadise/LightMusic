package net.doge.ui.shell;

import net.doge.app.SoftInfo;
import net.doge.config.ConfigConstants;
import net.doge.ui.widget.box.CustomBox;

import java.awt.Window;

// 从首次使用到排查故障的操作指南。
final class GuideDialog extends InformationDialog {
    GuideDialog(Window owner) {
        super(owner, "help", "guideStart", "guideListening", "guideAudio", "guideData", "guideTrouble");
    }

    // 按使用场景组织操作步骤，配置文件名随实际存储配置变化。
    @Override
    void populate(CustomBox articles, int topic) {
        switch (topic) {
            case 0:
                article(articles, "guideSearch");
                article(articles, "guidePlaylists");
                article(articles, "guideLocal");
                break;
            case 1:
                article(articles, "guideControls");
                article(articles, "guideLyrics");
                article(articles, "guideShortcuts");
                break;
            case 2:
                article(articles, "guideQuality");
                article(articles, "guideEffects");
                article(articles, "guideDevice");
                break;
            case 3:
                article(articles, "guideBackup");
                article(articles, "guideConfig", ConfigConstants.CONFIG_FILE_NAME);
                article(articles, "guideCache");
                break;
            case 4:
                article(articles, "guideMismatch");
                article(articles, "guideLoading");
                article(articles, "guideSilence");
                links(article(articles, "guideReport"), link("aboutIssues", SoftInfo.WEBSITE + "/issues"));
                break;
        }
    }
}
