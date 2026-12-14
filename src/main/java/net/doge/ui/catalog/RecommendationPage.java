package net.doge.ui.catalog;

import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.model.base.NetResource;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.recommend.Recommendations;
import net.doge.catalog.source.NetResourceSource;
import net.doge.catalog.source.SourceSupported;
import net.doge.catalog.tag.TagTable;
import net.doge.catalog.tag.Tags;
import net.doge.ui.shell.RecommendTabIndex;
import net.doge.ui.widget.button.CustomButton;
import net.doge.ui.widget.combobox.CustomComboBox;

import java.awt.event.ItemEvent;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.IntConsumer;

// 每个推荐分类只声明一次来源、标签加载器、请求和输出类型。
public final class RecommendationPage {
    private interface Fetch<T extends NetResource> {
        CommonResult<? extends T> load(Recommendations service, int source, String tag, int page, int limit);
    }

    public static final class Section<T extends NetResource> {
        public final int id;
        private final int[] sources;
        private final Tags tags;
        private final Consumer<Recommendations> initialize;
        private final Fetch<T> fetch;

        private Section(int id, int[] sources, Tags tags, Consumer<Recommendations> initialize, Fetch<T> fetch) {
            this.id = id;
            this.sources = sources.clone();
            this.tags = tags;
            this.initialize = initialize;
            this.fetch = fetch;
        }

        // 跨分类保留可用来源，原来源不支持时选用新分类的首个来源。
        private int sourceFor(int previous) {
            for (int source : sources) if (source == previous) return source;
            return sources[0];
        }
    }

    public static final Section<NetResource> RECOMMEND_PLAYLIST = new Section<>(
            RecommendTabIndex.PLAYLIST_RECOMMEND, SourceSupported.RECOMMEND_PLAYLIST, Tags.REC_PLAYLIST,
            Recommendations::initRecPlaylistTag, Recommendations::getRecommendPlaylists);
    public static final Section<NetResource> HIGH_QUALITY_PLAYLIST = new Section<>(
            RecommendTabIndex.HIGH_QUALITY_PLAYLIST_RECOMMEND, SourceSupported.HIGH_QUALITY_PLAYLIST, Tags.HOT_PLAYLIST,
            Recommendations::initPlaylistTag, Recommendations::getHighQualityPlaylists);
    public static final Section<NetMusicInfo> HOT_MUSIC = new Section<>(
            RecommendTabIndex.HOT_MUSIC_RECOMMEND, SourceSupported.HOT_MUSIC, Tags.HOT_SONG,
            Recommendations::initHotSongTag, Recommendations::getHotMusicRecommend);
    public static final Section<NetMusicInfo> NEW_MUSIC = new Section<>(
            RecommendTabIndex.NEW_MUSIC_RECOMMEND, SourceSupported.NEW_MUSIC, Tags.NEW_SONG,
            Recommendations::initNewSongTag, Recommendations::getNewMusic);
    public static final Section<NetResource> NEW_ALBUM = new Section<>(
            RecommendTabIndex.NEW_ALBUM_RECOMMEND, SourceSupported.NEW_ALBUM, Tags.NEW_ALBUM,
            Recommendations::initNewAlbumTag, Recommendations::getNewAlbums);
    public static final Section<NetResource> ARTIST_LIST = new Section<>(
            RecommendTabIndex.ARTIST_LIST_RECOMMEND, SourceSupported.ARTIST_LIST, Tags.ARTIST,
            Recommendations::initArtistTag, Recommendations::getArtistLists);
    public static final Section<NetResource> NEW_RADIO = new Section<>(
            RecommendTabIndex.NEW_RADIO_RECOMMEND, SourceSupported.NEW_RADIO, null,
            ignored -> {
            }, (service, source, tag, page, limit) -> service.getNewRadios(source, page, limit));
    public static final Section<NetResource> HOT_RADIO = new Section<>(
            RecommendTabIndex.HOT_RADIO_RECOMMEND, SourceSupported.HOT_RADIO, Tags.RADIO,
            Recommendations::initRadioTag, Recommendations::getHotRadios);
    public static final Section<NetMusicInfo> RECOMMEND_PROGRAM = new Section<>(
            RecommendTabIndex.PROGRAM_RECOMMEND, SourceSupported.RECOMMEND_PROGRAM, Tags.PROGRAM,
            Recommendations::initProgramTag, Recommendations::getRecommendPrograms);
    public static final Section<NetResource> RECOMMEND_MV = new Section<>(
            RecommendTabIndex.MV_RECOMMEND, SourceSupported.RECOMMEND_MV, Tags.MV,
            Recommendations::initMvTag, Recommendations::getRecommendMvs);

    private final Recommendations service;
    private final SearchController requests;
    private final CustomComboBox<String> sources, tags;
    private int limit;

    public void setPageSize(int limit) {
        this.limit = limit;
    }
    private boolean changing;
    private final CustomButton reset = CustomButton.icon("action.reset", "toolbar.resetFilters", 30);
    private Section<?> active;
    private IntConsumer fetch;
    private int pendingPage;

    public RecommendationPage(Recommendations service, SearchController requests, int limit,
                              CustomComboBox<String> sources, CustomComboBox<String> tags) {
        this.service = service;
        this.requests = requests;
        this.limit = limit;
        this.sources = sources;
        this.tags = tags;
    }

    // 批量替换选项时屏蔽中间事件，避免额外发起默认标签请求。
    public void bindFilters() {
        reset.setVisible(false);
        reset.addActionListener(e -> resetFilters());
        for (String name : NetResourceSource.NAMES) sources.addItem(name);
        sources.addItemListener(e -> {
            if (changing || active == null || e.getStateChange() != ItemEvent.SELECTED) return;
            refreshTags(false);
            goTo(1);
        });
        tags.addItemListener(e -> {
            if (!changing && active != null && e.getStateChange() == ItemEvent.SELECTED) goTo(1);
        });
    }

    public <T extends NetResource> void select(Section<T> section, BiConsumer<Integer, CommonResult<? extends T>> show) {
        active = section;
        changing = true;
        try {
            sources.applyIndicesSupported(section.sources);
            sources.setSelectedIndex(section.sourceFor(sources.getSelectedIndex()));
        } finally {
            changing = false;
        }
        tags.setVisible(hasTags());
        refreshTags(false);
        fetch = page -> load(section, page, show);
        goTo(1);
    }

    // 从其他页面回来时，只有离开前被取消的查询需要重发。
    public void resume() {
        if (pendingPage > 0) goTo(pendingPage);
        else if (sources.isVisible()) requests.resumeArtwork();
    }

    public void cancel() {
        requests.invalidate();
    }

    public void goTo(int page) {
        reset.setVisible(sources.isVisible() && filtered());
        if (fetch != null) fetch.accept(page);
    }

    public CustomButton resetButton() {
        return reset;
    }

    // 进入实体详情后连同来源、标签一起收起，返回时保留本分类筛选。
    public void showFilters(boolean visible) {
        if (visible) requests.resumeArtwork();
        else requests.pauseArtwork();
        sources.setVisible(visible);
        tags.setVisible(visible && hasTags());
        reset.setVisible(visible && filtered());
    }

    private boolean filtered() {
        return active != null && (sources.getSelectedIndex() != active.sources[0]
                || hasTags() && tags.getSelectedIndex() > 0);
    }

    // 一次性恢复来源和标签，屏蔽中间选择事件，只请求一次第一页。
    void resetFilters() {
        if (!filtered()) return;
        changing = true;
        try {
            sources.setSelectedIndex(active.sources[0]);
        } finally {
            changing = false;
        }
        refreshTags(false);
        goTo(1);
    }

    public boolean hasTags() {
        return active != null && active.tags != null;
    }

    public int[] supportedSources() {
        return active == null ? null : active.sources.clone();
    }

    private void refreshTags(boolean preserve) {
        changing = true;
        try {
            String previous = preserve ? (String) tags.getSelectedItem() : null;
            tags.removeAllItems();
            if (active.tags == null) return;
            for (String name : active.tags.names(sources.getSelectedIndex())) tags.addItem(name);
            if (previous != null) tags.setSelectedItem(previous);
        } finally {
            changing = false;
        }
    }

    // 在事件线程读取筛选条件，后台只接触本次请求的数据和服务。
    private <T extends NetResource> void load(Section<T> section, int page,
                                              BiConsumer<Integer, CommonResult<? extends T>> show) {
        int source = sources.getSelectedIndex();
        String name = (String) tags.getSelectedItem();
        boolean needsTags = section.tags != null && section.tags.needsRefresh();
        pendingPage = page;
        requests.submitPage(null, () -> {
            if (needsTags) section.initialize.accept(service);
            return section.fetch.load(service, source, TagTable.isDefault(name) ? TagTable.defaultName() : name, page, limit);
        }, result -> {
            pendingPage = 0;
            if (needsTags) refreshTags(true);
            show.accept(page, result);
        });
    }
}
