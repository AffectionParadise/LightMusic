package net.doge.ui.shell;

import net.doge.app.SoftInfo;
import net.doge.ui.theme.ThemeIcon;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.widget.box.CustomBox;

import java.awt.*;

// 展示应用版本、运行环境、反馈方式和开源组件来源。
public final class AboutDialog extends InformationDialog {
    public AboutDialog(Window owner) {
        super(owner, "about.title", "about.overview", "about.sources", "about.contact");
        titleLabel.setIcon(ThemeIcon.dye(ThemeIcon.load("brand.mark"), ThemeManager.target().text));
    }

    // 版本与联系方式统一读取应用元数据，避免在翻译文件中硬编码。
    @Override
    void populate(CustomBox articles, int topic) {
        switch (topic) {
            case 0:
                links(article(articles, "about.app", SoftInfo.VERSION), link("about.lightMusicSource", SoftInfo.WEBSITE));
                article(articles, "about.runtime", SoftInfo.JDK_VERSION);
                links(article(articles, "about.rights"), link("about.agplLicense", SoftInfo.LICENSE));
                break;
            case 1:
                links(article(articles, "about.folia"), link("about.foliaSource", SoftInfo.FOLIA_SOURCE));
                links(article(articles, "about.folium"), link("about.foliumSource", SoftInfo.FOLIUM_MARKET));
                links(article(articles, "about.lizi"), link("about.liziSource", SoftInfo.LIZI_SOURCE));
                article(articles, "about.notices");
                break;
            case 2:
                links(article(articles, "guide.report"), link("about.issues", SoftInfo.WEBSITE + "/issues"));
                article(articles, "about.mail", SoftInfo.MAIL);
                break;
        }
    }
}
