package net.doge.ui.catalog;

import net.doge.catalog.query.CommonResult;
import net.doge.catalog.recommend.Recommendations;
import net.doge.catalog.source.NetResourceSource;
import net.doge.catalog.tag.TagModule;
import net.doge.catalog.tag.TagTable;
import net.doge.catalog.tag.Tags;
import net.doge.ui.widget.combobox.CustomComboBox;

import javax.swing.*;
import java.lang.reflect.Proxy;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Queue;

// 使用可控队列验证分类切换、中断恢复和筛选联动，不访问在线平台。
public final class RecommendationPageChecks {
    private final Queue<Runnable> tasks = new ArrayDeque<>();
    private final List<String> delivered = new ArrayList<>();
    private final List<String> queries = new ArrayList<>();
    private final CustomComboBox<String> sources = new CustomComboBox<>();
    private final CustomComboBox<String> tags = new CustomComboBox<>();
    private final SearchController controller = new SearchController(tasks::add, () -> 1,
            loading -> {
            }, error -> {
        throw new AssertionError(error);
    });
    private final Recommendations service = (Recommendations) Proxy.newProxyInstance(
            Recommendations.class.getClassLoader(), new Class<?>[]{Recommendations.class}, (proxy, method, args) -> {
                if ("initRecPlaylistTag".equals(method.getName())) {
                    Tags.REC_PLAYLIST.initialize(() -> {
                        TagTable.Builder builder = new TagTable.Builder(Tags.REC_PLAYLIST);
                        builder.put("A", TagModule.STYLE_PLAYLIST_NC, "a");
                        builder.put("B", TagModule.NEW_PLAYLIST_QQ, "b");
                        return builder.build();
                    });
                    return null;
                }
                queries.add(method.getName() + "/" + args[0] + "/" + args[1]);
                return CommonResult.create();
            });
    private final RecommendationPage page = new RecommendationPage(service, controller, 20, sources, tags);

    public static void main(String[] args) throws Exception {
        RecommendationPageChecks[] test = new RecommendationPageChecks[1];
        SwingUtilities.invokeAndWait(() -> {
            test[0] = new RecommendationPageChecks();
            test[0].select();
        });
        SwingUtilities.invokeAndWait(test[0]::changeFilters);
        SwingUtilities.invokeAndWait(test[0]::verifyResume);
    }

    // 模拟第一次请求尚未完成时切换到另一类，并在返回后重发被取消的页码。
    private void select() {
        page.bindFilters();
        page.select(RecommendationPage.NEW_RADIO, (p, r) -> delivered.add("radio"));
        if (tags.isVisible()) throw new AssertionError("radio filters");
        page.select(RecommendationPage.RECOMMEND_PLAYLIST, (p, r) -> delivered.add("playlist" + p));
        tasks.remove().run();
        tasks.remove().run();
    }

    private void changeFilters() {
        if (!delivered.equals(Arrays.asList("playlist1")) || queries.size() != 1 || !tasks.isEmpty())
            throw new AssertionError("obsolete request or duplicate load");
        if (!tags.isVisible() || !"A".equals(tags.getItemAt(1))) throw new AssertionError("source NC");
        tags.setSelectedIndex(1);
        sources.setSelectedIndex(NetResourceSource.QQ);
        if (!"B".equals(tags.getItemAt(1)) || tasks.size() != 2) throw new AssertionError("source QQ");
        page.goTo(3);
        page.cancel();
        page.resume();
        while (!tasks.isEmpty()) tasks.remove().run();
    }

    private void verifyResume() {
        page.resume();
        if (!delivered.equals(Arrays.asList("playlist1", "playlist3")) || queries.size() != 2 || !tasks.isEmpty())
            throw new AssertionError("resume");
        if (!queries.get(1).endsWith("/" + NetResourceSource.QQ + "/" + TagTable.defaultName()))
            throw new AssertionError("previous tag retained");
        // 歌单支持酷狗，新晋电台不支持。回退选择不能触发旧分类的额外请求。
        sources.setSelectedIndex(NetResourceSource.KG);
        page.select(RecommendationPage.NEW_RADIO, (p, r) -> delivered.add("radio"));
        if (sources.getSelectedIndex() != NetResourceSource.NC || tags.isVisible() || tasks.size() != 2)
            throw new AssertionError("unsupported source retained or duplicate request");
        page.cancel();
        page.select(RecommendationPage.RECOMMEND_PLAYLIST, (p, r) -> delivered.add("playlist" + p));
        int defaultSource = page.supportedSources()[0];
        sources.setSelectedIndex(defaultSource == NetResourceSource.QQ ? NetResourceSource.NC : NetResourceSource.QQ);
        tags.setSelectedIndex(1);
        int before = tasks.size();
        if (!page.resetButton().isVisible()) throw new AssertionError("Missing filter reset");
        page.showFilters(false);
        if (page.resetButton().isVisible()) throw new AssertionError("Reset shown over details");
        page.showFilters(true);
        page.resetButton().doClick(0);
        page.resetFilters();
        if (sources.getSelectedIndex() != defaultSource || tags.getSelectedIndex() != 0
                || page.resetButton().isVisible() || tasks.size() != before + 1)
            throw new AssertionError("Reset must make only one request");
        page.cancel();
    }
}
