package net.doge.ui.catalog;

import java.util.function.Function;

import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.model.base.Resource;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.search.SearchQueries;
import net.doge.catalog.search.SearchQuery;
import net.doge.catalog.tag.Tags;
import net.doge.catalog.tag.TagTable;
import net.doge.ui.catalog.detail.ResourcePage;
import net.doge.ui.widget.box.CustomBox;
import net.doge.ui.widget.button.CustomButton;
import net.doge.ui.widget.list.CustomList;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.ui.widget.scrollpane.CustomScrollPane;
import net.doge.ui.widget.toolbar.CustomToolBar;

import javax.swing.*;
import java.util.List;
import java.util.function.BiConsumer;
import java.util.function.Consumer;

// 七种检索共用结果区切换与返回逻辑。列表、分页和滚动位置统一在事件线程提交。
public final class MusicHallPage {
    private final SearchController controller;
    private final SearchQueries service;
    private final CustomPanel emptyHintPanel;
    private final Consumer<Resource> updateCollection;
    private final Consumer<CustomList<?>> refresh;

    public MusicHallPage(SearchController controller, SearchQueries service, CustomPanel emptyHintPanel,
                         Consumer<Resource> updateCollection, Consumer<CustomList<?>> refresh) {
        this.controller = controller;
        this.service = service;
        this.emptyHintPanel = emptyHintPanel;
        this.updateCollection = updateCollection;
        this.refresh = refresh;
    }

    // 首次检索、刷新与翻页使用相同的请求归属检查。
    public void tracks(SearchQuery query, Consumer<CommonResult<NetMusicInfo>> apply) {
        controller.submit(query, () -> {
            String tag = query.tag;
            if (query.program()) {
                if (!Tags.PROGRAM_SEARCH.ready()) service.initProgramSearchTag();
                if (tag == null) tag = TagTable.defaultName();
            }
            return service.searchMusic(query.source, query.type, tag, query.keyword, query.page, query.limit);
        }, apply);
    }

    // 在提交时捕获关联资源，不在后台读取窗口中随时可能变化的当前条目。
    public <S, T> void related(S item, Function<S, CommonResult<T>> fetch, Consumer<CommonResult<T>> apply) {
        controller.submitRelated(() -> fetch.apply(item), apply);
    }

    public void back(CustomBox page, CustomScrollPane keywords, CustomScrollPane results,
                     CustomToolBar toolbar, CustomButton back, CustomPanel count) {
        controller.invalidate();
        count.setVisible(false);
        page.remove(emptyHintPanel);
        page.remove(results);
        page.add(keywords);
        back.setEnabled(false);
        toolbar.removeAll();
        page.revalidate();
        page.repaint();
    }

    // 顶部搜索也可从详情页发起，结果页继续使用对应模块原有的工具栏和列表
    public void reset(CustomBox page, ResourcePage details, CustomToolBar toolbar,
                      CustomButton back, CustomPanel count) {
        if (details != null) page.remove(details);
        toolbar.removeAll();
        back.setEnabled(true);
        page.add(count);
        count.setVisible(true);
    }

    public <T extends Resource> void showResults(List<T> results, CustomList<T> list, DefaultListModel<T> model,
                                                 CustomBox page, CustomScrollPane keywords, CustomScrollPane scroll,
                                                 BiConsumer<T, Runnable> onArtworkLoaded) {
        list.setModel(new DefaultListModel<>());
        model.clear();
        for (T item : results) {
            if (onArtworkLoaded != null) onArtworkLoaded.accept(item, () -> SwingUtilities.invokeLater(() -> {
                if (list.getModel() == model && model.contains(item)) refresh.accept(list);
            }));
            updateCollection.accept(item);
            model.addElement(item);
        }
        list.setModel(model);
        page.remove(keywords);
        page.remove(emptyHintPanel);
        page.remove(scroll);
        page.add(model.isEmpty() ? emptyHintPanel : scroll);
        scroll.scrollToTop();
        page.revalidate();
        page.repaint();
    }
}
