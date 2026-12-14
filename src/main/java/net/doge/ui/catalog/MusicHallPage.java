package net.doge.ui.catalog;

import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.model.base.Resource;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.search.SearchQueries;
import net.doge.catalog.search.SearchQuery;
import net.doge.catalog.tag.TagTable;
import net.doge.catalog.search.MusicSearchType;
import net.doge.catalog.tag.Tags;
import net.doge.ui.catalog.detail.ResourcePage;
import net.doge.ui.widget.box.CustomBox;
import net.doge.ui.widget.button.CustomButton;
import net.doge.ui.widget.list.CustomList;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.ui.widget.scrollpane.CustomScrollPane;
import net.doge.ui.widget.toolbar.CustomToolBar;

import javax.swing.*;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.concurrent.Callable;
import java.util.function.Consumer;
import java.util.function.Function;

// 七种检索共用结果区切换与返回逻辑。列表、分页和滚动位置统一在事件线程提交。
public final class MusicHallPage {
    private final Map<DefaultListModel<?>, SearchQuery> displayed = new IdentityHashMap<>();
    private final SearchController controller;
    private final SearchQueries service;
    private final CustomPanel emptyHintPanel;
    private final Consumer<Resource> updateCollection;
    private final Runnable onEmptyPage;

    public MusicHallPage(SearchController controller, SearchQueries service, CustomPanel emptyHintPanel,
                         Consumer<Resource> updateCollection, Runnable onEmptyPage) {
        this.controller = controller;
        this.service = service;
        this.emptyHintPanel = emptyHintPanel;
        this.updateCollection = updateCollection;
        this.onEmptyPage = onEmptyPage;
    }

    // 部分平台返回的总页数偏大，翻到空页时保留当前内容、页码、选中和视口。
    public <T> void search(DefaultListModel<T> model, SearchQuery query, Callable<CommonResult<T>> request,
                           Consumer<CommonResult<T>> apply) {
        controller.submitPage(query, request, result -> {
            if (query.page > 1 && result.data.isEmpty()) onEmptyPage.run();
            else {
                apply.accept(result);
                if (!model.isEmpty()) displayed.put(model, query);
            }
        });
    }

    // 回切时只复用当前列表对应的成功检索，保留已有页码、游标、选中项和滚动位置。
    public boolean canRestore(DefaultListModel<?> model, SearchQuery request) {
        SearchQuery shown = displayed.get(model);
        if (model.isEmpty() || shown == null || !shown.keyword.equals(request.keyword)
                || shown.source != request.source || shown.limit != request.limit || shown.type != request.type
                || shown.byId != request.byId) return false;
        if (!shown.program()) return true;
        String tag = shown.tag == null ? TagTable.defaultName() : shown.tag;
        return Objects.equals(tag, request.tag == null ? TagTable.defaultName() : request.tag);
    }

    // 节目检索需要先准备分类数据。
    public void tracks(DefaultListModel<NetMusicInfo> model, SearchQuery query, Consumer<CommonResult<NetMusicInfo>> apply) {
        search(model, query, () -> {
            String tag = query.tag;
            if (query.program()) {
                if (MusicSearchType.supportsTag(query.source) && Tags.PROGRAM_SEARCH.needsRefresh()) service.initProgramSearchTag();
                if (tag == null) tag = TagTable.defaultName();
            }
            return service.searchMusic(query.source, query.type, tag, query.keyword, query.page, query.limit);
        }, apply);
    }

    // 在提交时捕获关联资源，不在后台读取窗口中随时可能变化的当前条目。
    public <S, T> void related(S item, Function<S, CommonResult<T>> fetch, Consumer<CommonResult<T>> apply) {
        controller.submitPage(null, () -> fetch.apply(item), apply);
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
                                                 CustomBox page, CustomScrollPane keywords, CustomScrollPane scroll) {
        // 关联推荐等入口也会复用列表，旧检索条件随列表内容一起失效。
        displayed.remove(model);
        list.setModel(new DefaultListModel<>());
        model.clear();
        for (T item : results) {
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
