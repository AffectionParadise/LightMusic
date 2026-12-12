package net.doge.ui.shell;

import net.doge.app.SoftInfo;
import net.doge.ui.theme.ThemeIcon;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.widget.box.CustomBox;

import java.awt.Window;

// 展示应用版本、运行环境、反馈方式和开源组件来源。
public final class AboutDialog extends InformationDialog {
    public AboutDialog(Window owner) {
        super(owner, "aboutTitle", "aboutOverview", "aboutSources", "aboutContact");
        titleLabel.setIcon(ThemeIcon.dye(ThemeIcon.load("brand.mark"), ThemeManager.target().text));
    }

    // 版本与联系方式统一读取应用元数据，避免在翻译文件中硬编码。
    @Override
    void populate(CustomBox articles, int topic) {
        switch (topic) {
            case 0:
                links(article(articles, "aboutApp", SoftInfo.VERSION), link("lightMusicSource", SoftInfo.WEBSITE));
                article(articles, "aboutRuntime", SoftInfo.JDK_VERSION);
                links(article(articles, "aboutRights"), link("agplLicense", SoftInfo.LICENSE));
                break;
            case 1:
                links(article(articles, "aboutFolia"), link("foliaSource", SoftInfo.FOLIA_SOURCE));
                links(article(articles, "aboutLizi"), link("aboutLiziSource", SoftInfo.LIZI_SOURCE));
                article(articles, "aboutNotices");
                break;
            case 2:
                links(article(articles, "guideReport"), link("aboutIssues", SoftInfo.WEBSITE + "/issues"));
                article(articles, "aboutMail", SoftInfo.MAIL);
                break;
        }
    }
}
