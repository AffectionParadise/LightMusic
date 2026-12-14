package net.doge.ui.catalog.detail;

import net.doge.app.GlobalExecutors;
import net.doge.catalog.model.*;
import net.doge.catalog.model.base.NetResource;
import net.doge.catalog.query.CommonResult;
import net.doge.i18n.I18n;
import net.doge.ui.playback.video.VideoRequest;
import net.doge.infra.log.LogUtil;
import net.doge.ui.catalog.ArtistChooser;
import net.doge.ui.catalog.renderer.ItemRecommendListRenderer;
import net.doge.ui.theme.ThemeIcon;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.widget.button.CustomButton;
import net.doge.ui.widget.button.NavigationButton;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.list.CustomList;
import net.doge.ui.widget.list.ListAction;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.ui.widget.scrollpane.CustomScrollPane;
import net.doge.ui.widget.textfield.CustomTextField;
import net.doge.ui.widget.toolbar.WrappingToolBar;
import net.doge.util.core.PageUtil;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.Future;
import java.util.function.BiConsumer;
import java.util.function.IntSupplier;

import static net.doge.infra.image.ScaleUtil.scale;
import static net.doge.ui.catalog.detail.ResourceHistory.*;

// 一个详情入口拥有一个浏览器，负责局部导航、分页、查询及共享曲目列表的交接。
public final class ResourceBrowser implements AutoCloseable {
    public interface Actions {
        void findContributor(String name, boolean user);

        void queue(List<NetMusicInfo> tracks, boolean play);

        void video(NetMvInfo item);

        void favorite(NetResource item);

        boolean collected(NetResource item);

        void sync(NetMusicInfo track);

        void photo(NetAlbumInfo item);
    }

    private final ResourceHistory history = new ResourceHistory();
    private final ResourcePage page;
    private final net.doge.catalog.detail.ResourceDetails details;
    private final CustomList<NetMusicInfo> songs;
    private final CustomList<NetResource> cards = new CustomList<>();
    private final CustomScrollPane scroll;
    private final DetailContent content;
    private TrackPageModel model;
    private ArtworkQueue.Batch displayedArtwork;
    private final JComponent pagination;
    private final IntSupplier order;
    private final BiConsumer<Integer, Integer> updatePage;
    private final int limit;
    private final Actions actions;
    private final DetailActions toolbar = new DetailActions(() -> queue(true), () -> queue(false));
    private final WrappingToolBar tabs = toolbar.tabs;
    private final CustomPanel message = new CustomPanel(new BorderLayout(scale(6), 0));
    private final CustomLabel status = new CustomLabel();
    private final CustomButton retry = button("update.retry");
    private final CustomTextField search = toolbar.search;
    private final Timer filterTimer = new Timer(110, e -> filter());
    private final Timer loading = new Timer(150, e -> message("detail.loading", null));
    private final Runnable changed;
    private Future<?> task;
    private long ticket, layoutTicket;
    private boolean closed, rendering, bound;
    private Runnable retryAction;
    private List<NetMusicInfo> visible = Collections.emptyList();

    public ResourceBrowser(ResourcePage page, net.doge.catalog.detail.ResourceDetails details,
                           CustomList<NetMusicInfo> songs, CustomScrollPane scroll,
                           IntSupplier order, JComponent pagination, BiConsumer<Integer, Integer> updatePage,
                           int limit, Actions actions, Runnable changed) {
        this.page = page;
        this.details = details;
        this.songs = songs;
        content = new DetailContent(page, scroll, toolbar, message);
        this.scroll = new CustomScrollPane(content);
        this.scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        this.pagination = pagination;
        this.order = order;
        this.updatePage = updatePage;
        this.limit = limit;
        this.actions = actions;
        this.changed = changed;
        loading.setRepeats(false);
        filterTimer.setRepeats(false);
        cards.setHorizontalCardLayout();
        ItemRecommendListRenderer renderer = new ItemRecommendListRenderer();
        renderer.setFavorite(actions::collected);
        cards.setCellRenderer(renderer);
        cards.on(ListAction.PLAY, this::openCard);
        cards.on(ListAction.FAVORITE, () -> {
            if (cards.getSelectedValue() != null) actions.favorite(cards.getSelectedValue());
            cards.repaint();
        });
        cards.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e) && cards.indexAt(e.getPoint()) >= 0)
                    openCard();
            }
        });
        search.addDocumentListener(new DocumentListener() {
            public void changedUpdate(DocumentEvent e) {
                schedule();
            }

            public void insertUpdate(DocumentEvent e) {
                schedule();
            }

            public void removeUpdate(DocumentEvent e) {
                schedule();
            }

            private void schedule() {
                if (!rendering && !closed) filterTimer.restart();
            }
        });
        search.addActionListener(e -> filter());
        toolbar.deselect.addActionListener(e -> songs.clearSelection());
        search.registerKeyboardAction(e -> {
            search.setText("");
            filter();
            songs.requestFocusInWindow();
        }, KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), JComponent.WHEN_FOCUSED);
        message.add(status, BorderLayout.CENTER);
        message.add(retry, BorderLayout.EAST);
        retry.addActionListener(e -> {
            if (retryAction != null) retryAction.run();
        });
        message.setVisible(false);
        applyTheme();
    }

    private static CustomButton button(String key) {
        CustomButton button = new CustomButton(I18n.getText(key));
        button.setForeground(ThemeManager.target().text);
        return button;
    }

    void applyTheme() {
        Color color = ThemeManager.target().text;
        retry.setForeground(color);
        retry.setThemedIcon(ThemeIcon.load("action.refresh", 16));
        status.setForeground(color);
        toolbar.refresh();
        for (Component component : tabs.getComponents()) {
            NavigationButton tab = (NavigationButton) component;
            Section section = (Section) tab.getClientProperty("section");
            tab.setText(I18n.getText(section.title));
            tab.updateTheme(ThemeManager.displayed());
        }
        retry.setText(I18n.getText("update.retry"));
        updateButtons();
        ItemRecommendListRenderer renderer = (ItemRecommendListRenderer) cards.getCellRenderer();
        renderer.setTextColor(color);
        renderer.setIconColor(ThemeManager.target().icon);
    }

    public void open(NetResource item) {
        toolbar.install(pagination);
        page.showResults(scroll);
        history.push(item, order.getAsInt());
        showEntry();
    }

    private void showEntry() {
        Entry entry = history.current();
        page.display(entry.item, entry.metadataLoaded ? null : () -> {
            details.fillResourceInfo(entry.item);
            entry.metadataLoaded = true;
        }, changed, entry.expanded);
        changed.run();
        tabs.select(null);
        tabs.removeAll();
        if (entry.item instanceof NetArtistInfo || entry.item instanceof NetUserInfo) {
            tab(Section.SONGS);
            if (entry.item instanceof NetUserInfo) {
                tab(Section.PLAYLISTS);
                tab(Section.RADIOS);
            }
            tab(Section.ALBUMS);
            tab(Section.VIDEOS);
        }
        tabs.setVisible(tabs.getComponentCount() > 0);
        showSection();
    }

    private void tab(Section section) {
        NavigationButton button = NavigationButton.create(I18n.getText(section.title), section.icon, true);
        button.setFocusable(true);
        button.putClientProperty("section", section);
        button.addActionListener(e -> {
            if (history.current().section == section) return;
            save();
            cancelRequest();
            history.current().section = section;
            showSection();
        });
        tabs.add(button);
    }

    private void showSection() {
        Entry entry = history.current();
        for (Component c : tabs.getComponents()) {
            NavigationButton button = (NavigationButton) c;
            if (button.getClientProperty("section") == entry.section) tabs.select(button);
        }
        message.setVisible(false);
        if (entry.state().data != null) render();
        else {
            clearContent();
            updatePage.accept(1, 0);
            load(1);
        }
    }

    private void clearContent() {
        bound = false;
        layoutTicket++;
        toolbar.showActions(false);
        content.showRows(null, false);
        content.revalidate();
        content.repaint();
        scroll.scrollToTop();
    }

    private void openCard() {
        NetResource item = cards.getSelectedValue();
        if (item instanceof NetMvInfo) actions.video((NetMvInfo) item);
        else if (item instanceof NetAlbumInfo && ((NetAlbumInfo) item).isPhoto()) actions.photo((NetAlbumInfo) item);
        else if (item != null) deeper(item);
    }

    void deeper(NetResource item) {
        Rectangle origin = ResourcePage.coverOrigin(cards, item);
        save();
        if (!history.push(item, 0)) return;
        history.current().fromCard = origin != null;
        cancelRequest();
        showEntry();
        page.animateCover(origin);
    }

    // 详情内的关联跳转不改变主导航。没有稳定 ID 时交给现有搜索入口。
    public boolean related(NetMusicInfo track, boolean artist) {
        if (closed || !bound || track == null || !page.isShowing() || songs.getModel() != model) return false;
        if (artist) {
            contributor(track.getSource(), track.getArtist(), track.getArtistId(), track.isProgram());
            return true;
        }
        NetResource collection = trackCollection(track);
        if (collection == null) return false;
        deeper(collection);
        return true;
    }

    // 播放页与列表详情共用歌曲所属资源，避免把歌曲编号当作专辑编号。
    public static NetResource trackCollection(NetMusicInfo track) {
        String id = track.getAlbumId();
        if (!ArtistCredits.validId(id) || id.matches(".*[,;/、].*")) return null;
        if (track.isProgram()) {
            NetRadioInfo radio = new NetRadioInfo();
            radio.setSource(track.getSource());
            radio.setId(id.trim());
            radio.setName(track.getAlbumName());
            return radio;
        }
        NetAlbumInfo album = new NetAlbumInfo();
        album.setSource(track.getSource());
        album.setId(id.trim());
        album.setName(track.getAlbumName());
        album.setArtist(track.getArtist());
        album.setArtistId(track.getArtistId());
        album.setCoverImgThumbUrl(track.getAlbumThumbUrl());
        return album;
    }

    // 在当前详情历史栈中进入选定的歌手或作者，返回时恢复原列表。
    private void contributor(int source, String names, String ids, boolean user) {
        Entry parent = history.current();
        ArtistChooser.choose(page, names, ids, user, credit -> {
            if (closed || !page.isShowing() || history.current() != parent) return;
            if (!ArtistCredits.validId(credit.ids)) {
                actions.findContributor(credit.names, user);
            } else if (user) {
                NetUserInfo author = new NetUserInfo();
                author.setSource(source);
                author.setId(credit.ids);
                author.setName(credit.names);
                deeper(author);
            } else {
                NetArtistInfo artist = new NetArtistInfo();
                artist.setSource(source);
                artist.setId(credit.ids);
                artist.setName(credit.names);
                deeper(artist);
            }
        });
    }

    void creator() {
        if (history.current().item instanceof NetAlbumInfo) {
            NetAlbumInfo album = (NetAlbumInfo) history.current().item;
            contributor(album.getSource(), album.getArtist(), album.getArtistId(), album.isPhoto());
        } else if (history.current().item instanceof NetPlaylistInfo) {
            NetPlaylistInfo list = (NetPlaylistInfo) history.current().item;
            if (list.hasCreatorId()) {
                NetUserInfo creator = new NetUserInfo();
                creator.setSource(list.getSource());
                creator.setId(list.getCreatorId());
                creator.setName(list.getCreator());
                deeper(creator);
            }
        } else if (history.current().item instanceof NetRadioInfo) {
            NetRadioInfo radio = (NetRadioInfo) history.current().item;
            if (ArtistCredits.validId(radio.getDjId())) {
                NetUserInfo host = new NetUserInfo();
                host.setSource(radio.getSource());
                host.setId(radio.getDjId());
                host.setName(radio.getDj());
                deeper(host);
            }
        }
    }

    public boolean back() {
        if (closed || !history.nested()) return false;
        if (history.current().fromCard) page.returnCover(cards);
        history.back();
        cancelRequest();
        showEntry();
        return true;
    }

    // 每个历史页保留自己的未完成图片，仅可见页允许继续下载。
    private void displayArtwork(ArtworkQueue.Batch batch) {
        if (batch == displayedArtwork) return;
        if (displayedArtwork != null) displayedArtwork.pause();
        displayedArtwork = batch;
        if (batch != null) batch.resume();
    }

    private void cancelRequest() {
        displayArtwork(null);
        ticket++;
        layoutTicket++;
        loading.stop();
        filterTimer.stop();
        if (task != null) task.cancel(true);
        task = null;
    }

    // 只有本次请求成功才切换页码、清空选区。未知总量在出现短页时才确认末页。
    public void load(int number) {
        if (closed || number < 1) return;
        save();
        cancelRequest();
        long id = ticket;
        Entry entry = history.current();
        State state = entry.state();
        Section section = entry.section;
        int sort = history.nested() ? entry.order : order.getAsInt();
        String cursor = state.cursors.getOrDefault(number, "");
        if (entry.item instanceof NetUserInfo && section == Section.VIDEOS && number > 1
                && state.pages == 0 && cursor.isEmpty() && number > state.number + 1) {
            message("page.unknownTotal", null);
            return;
        }
        message.setVisible(false);
        loading.restart();
        task = GlobalExecutors.requestExecutor.submit(() -> {
            try {
                ArtworkQueue.Batch batch = new ArtworkQueue.Batch();
                CommonResult<? extends NetResource> result = batch.query(() -> query(entry.item, section, sort, number, cursor));
                List<? extends NetResource> data = new ArrayList<>(result.data);
                int pages = result.hasTotal() ? PageUtil.totalPageAtLeastOne(result.total, limit)
                        : !result.hasCursor() && data.size() < limit ? number : 0;
                SwingUtilities.invokeLater(() -> {
                    if (id != ticket || closed) return;
                    loading.stop();
                    task = null;
                    if (data.isEmpty() && number > 1 && state.data != null) {
                        if (page.isShowing()) displayArtwork(state.artwork);
                        state.pages = state.number;
                        updatePage.accept(state.number, state.pages);
                        message("page.last", null);
                        return;
                    }
                    save();
                    state.artwork = batch;
                    state.replace(data, state.number == number && entry.order == sort);
                    if (number == 1 || entry.order != sort) state.cursors.clear();
                    else state.cursors.keySet().removeIf(pageNumber -> pageNumber > number);
                    if (result.hasCursor()) state.cursors.put(number + 1, result.cursor);
                    entry.order = sort;
                    state.number = number;
                    state.pages = pages;
                    state.complete = number == 1 && pages == 1 && !result.hasCursor()
                            && (!result.hasTotal() || result.total == data.size());
                    if (page.isShowing()) render();
                    else bound = false;
                });
            } catch (Exception error) {
                if (Thread.currentThread().isInterrupted()) return;
                SwingUtilities.invokeLater(() -> {
                    if (id != ticket || closed) return;
                    loading.stop();
                    task = null;
                    if (page.isShowing()) displayArtwork(state.artwork);
                    LogUtil.error("加载详情页 " + section + " #" + id, error);
                    message("common.loadFailed", () -> load(number));
                });
            }
        });
    }

    private CommonResult<? extends NetResource> query(NetResource item, Section section, int sort, int number, String cursor) {
        switch (section) {
            case ALBUMS:
                return item instanceof NetArtistInfo ? details.getAlbumInfoInArtist((NetArtistInfo) item, number, limit)
                        : details.getUserAlbums((NetUserInfo) item, number, limit);
            case VIDEOS:
                return item instanceof NetArtistInfo ? details.getMvInfoInArtist((NetArtistInfo) item, number, limit)
                        : details.getUserVideos((NetUserInfo) item, sort, number, limit, cursor);
            case PLAYLISTS:
                return details.getUserPlaylists((NetUserInfo) item, number, limit);
            case RADIOS:
                return details.getUserRadios((NetUserInfo) item, number, limit);
            default:
                return details.getMusicInfoInResource(item, sort, number, limit);
        }
    }

    private void message(String key, Runnable action) {
        retryAction = action;
        retry.setVisible(action != null);
        message.setVisible(key != null);
        if (key != null) status.setLocalizedText(() -> I18n.getText(key));
        content.revalidate();
        content.repaint();
    }

    void save() {
        if (!bound || closed) return;
        Entry entry = history.current();
        entry.expanded = page.isDescriptionExpanded();
        if (entry.section != Section.SONGS) entry.state().save(cards);
        else if (songs.getModel() == model && songs.getParent() == content) entry.state().save(songs);
    }

    public void activate() {
        if (closed || !page.isShowing()) return;
        if (history.current().state().data != null && (!bound || history.current().section == Section.SONGS
                && (songs.getParent() != content || songs.getModel() != model))) render();
        changed.run();
    }

    void deactivate() {
        displayArtwork(null);
        save();
        bound = false;
        layoutTicket++;
        if (songs.getParent() == content) content.showRows(null, false);
    }

    private void filter() {
        filterTimer.stop();
        if (closed || rendering || !bound || history.current().section != Section.SONGS) return;
        State state = history.current().state();
        String next = search.isHintHolding() ? "" : search.getText().trim();
        if (next.equals(state.filter)) return;
        save();
        state.filter(next);
        render();
    }

    private void render() {
        if (closed) return;
        bound = false;
        Entry entry = history.current();
        State state = entry.state();
        boolean music = entry.section == Section.SONGS;
        if (entry.section == Section.VIDEOS) VideoRequest.anticipate(page);
        toolbar.showActions(music);
        updatePage.accept(state.number, state.pages);
        if (music) {
            rendering = true;
            try {
                if (!state.filter.equals(search.isHintHolding() ? "" : search.getText())) {
                    search.setText(state.filter);
                    if (state.filter.isEmpty()) search.setHintText(I18n.getText("detail.find"));
                }
                model = new TrackPageModel(state, limit);
                visible = Collections.list(model.elements());
                for (NetMusicInfo track : visible) actions.sync(track);
                songs.setModel(model);
            } finally {
                rendering = false;
            }
            message(visible.isEmpty() ? state.filter.isEmpty() ? "library.emptyHint" : "detail.noMatch" : null, null);
            content.showRows(songs, true);
        } else {
            DefaultListModel<NetResource> data = new DefaultListModel<>();
            for (NetResource item : state.data) data.addElement(item);
            cards.setModel(data);
            content.showRows(cards, false);
            message(data.isEmpty() ? "library.emptyHint" : null, null);
        }
        bound = true;
        if (page.isShowing()) displayArtwork(state.artwork);
        CustomList<?> list = music ? songs : cards;
        scroll.stopWheelScrolling();
        list.setSelectedIndices(state.selection);
        updateButtons();
        content.revalidate();
        content.repaint();
        long layout = ++layoutTicket;
        SwingUtilities.invokeLater(() -> {
            if (closed || !bound || layout != layoutTicket || !page.isShowing()) return;
            scroll.getViewport().doLayout();
            content.doLayout();
            Rectangle row = state.first < 0 ? null : list.getCellBounds(state.first, state.first);
            int max = Math.max(0, content.getHeight() - scroll.getViewport().getHeight());
            int position = row == null ? state.offset : list.getY() + row.y + state.offset;
            scroll.setVBarValue(Math.min(max, Math.max(0, position)));
        });
    }

    void updateButtons() {
        if (!bound || history.current().section != Section.SONGS || songs.getModel() != model) return;
        State state = history.current().state();
        int count = songs.getSelectedIndices().length;
        String key = count > 1 ? "detail.selected" : !state.filter.isEmpty() ? "detail.filtered"
                : state.complete ? "toolbar.playAll" : "detail.page";
        toolbar.update(key, count > 1 ? count : visible.size());
    }

    private void queue(boolean start) {
        if (songs.getModel() != model || visible.isEmpty()) return;
        List<NetMusicInfo> values = songs.getSelectedIndices().length > 1 ? songs.getSelectedValuesList() : visible;
        actions.queue(new ArrayList<>(values), start);
    }

    // 先退出多选，再清除本页过滤，不改变外部搜索框内容。
    void escape() {
        if (!bound || closed || !page.isShowing()) return;
        if (history.current().section != Section.SONGS) cards.clearSelection();
        else if (songs.getModel() == model) {
            if (songs.getSelectedIndices().length > 1) songs.clearSelection();
            else if (!search.isHintHolding()) {
                search.setText("");
                filter();
                search.setHintText(I18n.getText("detail.find"));
                songs.requestFocusInWindow();
            }
        }
    }

    void find() {
        if (!bound || history.current().section != Section.SONGS) return;
        SwingUtilities.invokeLater(() -> {
            if (closed || !search.isShowing()) return;
            scroll.stopWheelScrolling();
            search.scrollRectToVisible(new Rectangle(0, 0, search.getWidth(), search.getHeight()));
            search.setFocusable(true);
            search.requestFocusInWindow();
            search.setCaretVisible(true);
            if (!search.isHintHolding()) search.selectAll();
        });
    }

    boolean editing() {
        return search.hasFocus();
    }

    JViewport viewport() {
        return scroll.getViewport();
    }

    void setBottomClearance(int pixels) {
        cards.setBottomClearance(pixels);
        content.setClearance(pixels);
    }

    @Override
    public void close() {
        closed = true;
        cancelRequest();
        clearContent();
        toolbar.release();
        if (model != null && songs.getModel() == model) songs.setModel(new DefaultListModel<>());
    }
}
