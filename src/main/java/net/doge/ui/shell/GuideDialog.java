package net.doge.ui.shell;

import net.doge.app.SoftInfo;
import net.doge.config.ConfigConstants;
import net.doge.ui.widget.box.CustomBox;

import java.awt.*;

// 从首次使用到排查故障的操作指南。
final class GuideDialog extends InformationDialog {
    GuideDialog(Window owner) {
        super(owner, "guide.title", "guide.start", "guide.listening", "guide.audio", "guide.data", "guide.trouble");
        enablePageNavigation();
    }

    // 按使用场景组织操作步骤，配置文件名随实际存储配置变化。
    @Override
    void populate(CustomBox articles, int topic) {
        switch (topic) {
            case 0:
                article(articles, "guide.search");
                article(articles, "guide.playlists");
                article(articles, "guide.local");
                break;
            case 1:
                article(articles, "guide.controls");
                article(articles, "guide.lyrics");
                article(articles, "guide.shortcuts");
                break;
            case 2:
                article(articles, "guide.quality");
                article(articles, "guide.effects");
                article(articles, "guide.device");
                break;
            case 3:
                article(articles, "guide.backup");
                article(articles, "guide.config", ConfigConstants.CONFIG_FILE_NAME);
                article(articles, "guide.cache");
                break;
            case 4:
                article(articles, "guide.mismatch");
                article(articles, "guide.loading");
                article(articles, "guide.silence");
                links(article(articles, "guide.report"), link("about.issues", SoftInfo.WEBSITE + "/issues"));
                break;
        }
    }
}
