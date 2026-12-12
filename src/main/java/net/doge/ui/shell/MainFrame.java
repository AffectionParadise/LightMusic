package net.doge.ui.shell;

import net.doge.ui.typography.SwingText;
import net.doge.platform.TerminalUtil;
import net.doge.config.keys.AppearanceKeys;
import net.doge.config.keys.DownloadKeys;
import net.doge.config.keys.LibraryKeys;
import net.doge.config.keys.LyricKeys;
import net.doge.config.keys.NavigationKeys;
import net.doge.config.keys.NetworkKeys;
import net.doge.config.keys.PlaybackKeys;
import net.doge.ui.widget.base.PopupHost;
import net.doge.ui.widget.dialog.base.DialogHost;
import net.doge.playback.queue.TrackPreloader;
import net.doge.playback.queue.TrackPreloader.QueuedTrack;
import net.doge.catalog.search.MusicSearchType;
import net.doge.catalog.search.SearchQuery;
import net.doge.ui.catalog.MusicHallPage;
import net.doge.ui.catalog.PageControls;
import net.doge.ui.catalog.RecommendationPage;
import net.doge.catalog.detail.ResourceDetails;
import net.doge.catalog.recommend.Recommendations;
import net.doge.catalog.search.SearchQueries;
import net.doge.catalog.source.SourceResolver;
import net.doge.config.WindowConfig;
import net.doge.config.SearchHistoryConfig;
import net.doge.ui.playback.QueueSelection;
import net.doge.ui.playback.PlaybackProgress;
import net.doge.ui.lyrics.LyricNavigation;
import net.doge.lyrics.LyricTimeline;
import net.doge.ui.playback.PlaybackPage;
import net.doge.ui.playback.PlaybackMetadata;
import net.doge.playback.PlaybackController;
import net.doge.ui.catalog.SearchController;
import net.doge.ui.library.ModelList;
import net.doge.app.Bootstrap;
import net.doge.playback.PlaybackEnvironment;
import net.doge.catalog.model.NetAlbumInfo;
import net.doge.catalog.model.NetArtistInfo;
import net.doge.catalog.model.NetCommentInfo;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.model.NetMvInfo;
import net.doge.catalog.model.NetPlaylistInfo;
import net.doge.catalog.model.NetRadioInfo;
import net.doge.catalog.model.NetRankInfo;
import net.doge.catalog.model.NetSheetInfo;
import net.doge.catalog.model.NetUserInfo;
import net.doge.library.model.AudioFile;
import net.doge.library.model.LocalPlaylist;
import net.doge.playback.audio.AudioEffectSettings;
import net.doge.playback.engine.AudioOutputSettings;
import net.doge.playback.engine.MediaNetworkSettings;
import net.doge.playback.engine.gstreamer.AudioDevices;
import net.doge.playback.engine.gstreamer.GstDiagnostics;
import net.doge.playback.engine.gstreamer.GstMediaSession;
import net.doge.ui.UIPreProcessor;
import net.doge.ui.UiAppearance;
import net.doge.ui.background.BackgroundEffectDialog;
import net.doge.ui.catalog.detail.ResourcePage;
import net.doge.ui.catalog.renderer.ItemRecommendListRenderer;
import net.doge.ui.catalog.renderer.MusicListRenderer;
import net.doge.ui.catalog.renderer.NetAlbumListRenderer;
import net.doge.ui.catalog.renderer.NetArtistListRenderer;
import net.doge.ui.catalog.renderer.NetCommentListRenderer;
import net.doge.ui.catalog.renderer.NetMusicListRenderer;
import net.doge.ui.catalog.renderer.NetMvListRenderer;
import net.doge.ui.catalog.renderer.NetPlaylistListRenderer;
import net.doge.ui.catalog.renderer.NetRadioListRenderer;
import net.doge.ui.catalog.renderer.NetRankListRenderer;
import net.doge.ui.catalog.renderer.NetSheetListRenderer;
import net.doge.ui.catalog.renderer.NetUserListRenderer;
import net.doge.ui.library.AddToFavoritesDialog;
import net.doge.ui.library.CreateLocalPlaylistDialog;
import net.doge.ui.library.EditInfoDialog;
import net.doge.ui.library.EditLocalPlaylistDialog;
import net.doge.ui.library.ManageCatalogDialog;
import net.doge.ui.lyrics.DesktopLyricDialog;
import net.doge.ui.playback.AudioDetailsDialog;
import net.doge.ui.playback.AudioEffectsDialog;
import net.doge.ui.playback.FloatingPlaybackBar;
import net.doge.ui.playback.MiniDialog;
import net.doge.ui.playback.PlaybackActionsPanel;
import net.doge.ui.playback.PlaybackSidebar;
import net.doge.ui.playback.SpectrumPanel;
import net.doge.ui.playback.SpeedDialog;
import net.doge.ui.playback.VideoDialog;
import net.doge.ui.settings.SettingDialog;
import net.doge.ui.theme.editor.CustomThemeDialog;
import net.doge.ui.theme.editor.ManageCustomThemeDialog;
import net.doge.ui.background.*;
import net.doge.ui.theme.*;
import net.doge.ui.theme.color.ColorContrast;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.app.GlobalExecutors;
import net.doge.ui.catalog.HistorySearchType;
import net.doge.i18n.I18n;
import net.doge.lyrics.LyricState;
import net.doge.lyrics.LyricType;
import net.doge.lyrics.NextLyric;
import net.doge.playback.AudioQuality;
import net.doge.playback.VideoQuality;
import net.doge.app.SoftInfo;
import net.doge.platform.Format;
import net.doge.platform.SimplePath;
import net.doge.playback.queue.PlayMode;
import net.doge.playback.PlaybackSpeed;
import net.doge.library.SortMethod;
import net.doge.library.SortOrder;
import net.doge.download.TaskType;
import net.doge.ui.theme.Colors;
import net.doge.ui.typography.Fonts;
import net.doge.ui.core.IconSizes;
import net.doge.ui.widget.dialog.ConfirmDialogOptions;
import net.doge.infra.image.ImageConstants;
import net.doge.ui.catalog.MvCompSourceType;
import net.doge.ui.widget.list.RendererConstants;
import net.doge.ui.lyrics.LyricAlignment;
import net.doge.ui.lyrics.LyricListStyle;
import net.doge.playback.audio.SpectrumConstants;
import net.doge.catalog.source.NetResourceSource;
import net.doge.catalog.source.SourceSupported;
import net.doge.catalog.tag.Tags;
import net.doge.lyrics.LyricData;
import net.doge.lyrics.Statement;
import net.doge.playback.MetaMusicInfo;
import net.doge.playback.MusicPlayer;
import net.doge.playback.PlaybackPreferences;
import net.doge.download.Task;
import net.doge.catalog.model.base.MusicResource;
import net.doge.catalog.model.base.NetResource;
import net.doge.catalog.model.base.Resource;
import net.doge.playback.engine.gstreamer.GstMediaException;
import net.doge.playback.InvalidResourceException;
import net.doge.catalog.query.CommonResult;
import net.doge.ui.core.animation.ComponentChangeFadingAnimation;
import net.doge.platform.WindowsAnimationTimer;
import net.doge.ui.core.animation.handler.ComponentChangeHandler;
import net.doge.ui.core.dimension.HDDimension;
import net.doge.ui.core.layout.BackgroundBorderLayout;
import net.doge.ui.core.layout.HDFlowLayout;
import net.doge.ui.playback.PlaybackTransportLayout;
import net.doge.ui.widget.base.OpacityTransition;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.box.CustomBox;
import net.doge.ui.shell.navigation.ChangePaneButton;
import net.doge.ui.widget.button.CustomButton;
import net.doge.ui.widget.button.DialogButton;
import net.doge.ui.widget.button.NavigationButton;
import net.doge.ui.shell.navigation.ChangePaneButtonUI;
import net.doge.ui.widget.checkbox.CustomCheckBox;
import net.doge.ui.widget.combobox.CustomComboBox;
import net.doge.ui.widget.combobox.LocalizedComboBoxModel;
import net.doge.ui.library.LocalPlaylistComboBoxUI;
import net.doge.ui.widget.combobox.ui.StringComboBoxUI;
import net.doge.ui.widget.dialog.*;
import net.doge.ui.widget.dialog.base.AbstractShadowDialog;
import net.doge.ui.playback.AlbumCoverLabel;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.label.SplitLabel;
import net.doge.ui.widget.list.CustomList;
import net.doge.ui.widget.list.ListAction;
import net.doge.ui.widget.list.ListHeader;
import net.doge.ui.download.DownloadList;
import net.doge.download.TaskStatus;
import net.doge.ui.lyrics.LyricList;
import net.doge.ui.widget.list.renderer.base.CoverListCellRenderer;
import net.doge.ui.widget.list.renderer.base.ListCellView;
import net.doge.ui.download.DownloadListRenderer;
import net.doge.ui.lyrics.LyricListRenderer;
import net.doge.ui.lyrics.LyricListUI;
import net.doge.ui.lyrics.HighlightLyric;
import net.doge.ui.lyrics.LyricTextLayout;
import net.doge.ui.lyrics.folia.FoliaLyricPanel;
import net.doge.ui.widget.menu.*;
import net.doge.ui.widget.panel.*;
import net.doge.platform.chooser.PathChooser;
import net.doge.ui.widget.popupfactory.CustomPopupFactory;
import net.doge.ui.widget.scrollpane.CustomScrollPane;
import net.doge.ui.widget.slider.CustomSlider;
import net.doge.ui.playback.TimeSliderUI;
import net.doge.ui.widget.tabbedpane.CustomTabbedPane;
import net.doge.ui.widget.tabbedpane.ui.CustomTabbedPaneUI;
import net.doge.ui.widget.textfield.CustomTextField;
import net.doge.ui.widget.toolbar.CustomToolBar;
import net.doge.ui.widget.toolbar.WrappingToolBar;
import net.doge.util.core.PageUtil;
import net.doge.util.core.StringUtil;
import net.doge.util.core.VersionUtil;
import net.doge.util.core.collection.ListUtil;
import net.doge.util.core.crypto.CryptoUtil;
import net.doge.infra.http.HttpRequest;
import net.doge.util.core.img.ImageUtil;
import net.doge.infra.io.FileUtil;
import net.doge.playback.cache.PlaybackCache;
import net.doge.infra.log.LogUtil;
import net.doge.platform.DesktopUtil;
import net.doge.util.core.text.LangUtil;
import net.doge.lyrics.LyricUtil;
import net.doge.config.*;
import net.doge.infra.resources.manager.LMIconManager;
import net.doge.util.media.DurationUtil;
import net.doge.library.metadata.MediaUtil;
import net.doge.infra.image.ColorUtil;
import net.doge.infra.image.GraphicsUtil;
import net.doge.infra.image.ScaleUtil;
import net.doge.ui.core.SwingUtil;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.select.Elements;

import javax.swing.*;
import javax.swing.Timer;
import javax.swing.border.EmptyBorder;
import javax.swing.event.*;
import javax.swing.plaf.basic.BasicHTML;
import javax.swing.text.SimpleAttributeSet;
import javax.swing.text.StyleConstants;
import javax.swing.text.View;
import javax.swing.text.html.HTML;
import javax.swing.text.html.HTMLDocument;
import java.awt.*;
import java.awt.datatransfer.Clipboard;
import java.awt.datatransfer.StringSelection;
import java.awt.event.*;
import java.awt.geom.*;
import java.awt.image.BufferedImage;
import java.io.File;
import java.io.IOException;
import java.nio.file.Path;
import java.util.*;
import java.util.List;
import java.util.concurrent.*;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.IntSupplier;

public class MainFrame extends JFrame implements PlaybackEnvironment, PopupHost, DialogHost {
    // 启动层提供平台实现，界面只依赖查询与资源契约。
    public static void open(SearchQueries searches, ResourceDetails details, Recommendations recommendations, SourceResolver sources) {
        new MainFrame(searches, details, recommendations, sources).initUI();
    }

    @Override
    public long cacheLimitBytes() {
        return maxCacheSize * 1024L * 1024L;
    }

    @Override
    public BufferedImage defaultArtwork() {
        return ImageConstants.DEFAULT_IMG;
    }

    private MainFrame(SearchQueries searches, ResourceDetails details, Recommendations recommendations, SourceResolver sources) {
        this.searches = searches;
        this.details = details;
        this.recommendations = recommendations;
        this.sources = sources;
        player = new MusicPlayer(THIS, sources, GlobalExecutors.requestExecutor);
        progress = new PlaybackProgress(timeBar, currTimeLabel, durationLabel,
                playback, player::getSession, this::seekPlayback);
        preloader = new TrackPreloader(player, THIS, details, sources,
                track -> adoptQueuedTrack(track, track.origin, false));
        backgrounds = new BackgroundManager(globalPanel, player::isPlaying, this::updateUpperComp);
        hallPage = new MusicHallPage(hallSearch, searches, emptyHintPanel,
                this::updateCollection, list -> {
            updateRenderer(list);
            updateRenderer(collectionList);
            list.repaint();
            collectionList.repaint();
        });
        recommendationPage = new RecommendationPage(recommendations,
                new SearchController(globalExecutor, this::getSelectedTab, busy -> {
                    if (busy) startLoading();
                    else stopLoading();
                }, failure -> UiErrors.handleResourceException(failure, this)),
                limit, netRecommendSourceComboBox, netRecommendTagComboBox);
        desktopLyricDialog = new DesktopLyricDialog(THIS);
    }

    private final MainFrame THIS = this;
    // 窗口宽高
    public int windowWidth;
    public int windowHeight;
    // 默认音量
    private final int DEFAULT_VOLUME = 90;
    // 最大音量
    private final int MAX_VOLUME = 100;
    // 默认快进/快退时间
    private final int DEFAULT_FORWARD_OR_BACKWARD_TIME = 10;
    // 默认播放速度
    private final double DEFAULT_SPEED = PlaybackSpeed.toMultiplier(PlaybackSpeed.NORMAL);
    // 历史记录最大条数
    public int maxHistoryCount;
    // 搜索历史最大条数
    public int maxSearchHistoryCount;
    // 最大尝试播放次数
    private final int MAX_RETRY = 3;
    // 图片圆角半径弧度
    private final double TINY_ARC = ScaleUtil.scale(0.2);
    private final double MIDDLE_ARC = ScaleUtil.scale(0.1);
    private final double LARGE_ARC = ScaleUtil.scale(0.03);
    private final String DEFAULT_TIME = DurationUtil.format(0);

    // 托盘图标
    private final ImageIcon trayIcon = ThemeIcon.load("brand.tray");
    // 打开主界面图标
    private final ImageIcon openMainFrameIcon = ThemeIcon.load("window.open");
    // 退出图标
    private final ImageIcon exitIcon = ThemeIcon.load("window.exit");
    // 主界面标题图标
    private final ImageIcon titleIcon = ThemeIcon.load("brand.mark");
    // 加载中图标
    private final ImageIcon loadingIcon = ThemeIcon.load("status.loading");
    // 隐藏歌曲详情图标
    private final ImageIcon hideDetailIcon = ThemeIcon.load("window.hideDetails");
    // 迷你模式图标
    private final ImageIcon miniIcon = ThemeIcon.load("window.mini");
    // 最小化图标
    private final ImageIcon minimizeIcon = ThemeIcon.load("window.minimize");
    // 最大化图标
    private final ImageIcon maximizeIcon = ThemeIcon.load("window.maximize");
    // 恢复图标
    private final ImageIcon restoreIcon = ThemeIcon.load("window.restore");
    // 关闭窗口图标
    public final ImageIcon closeWindowIcon = ThemeIcon.load("window.close");
    // 菜单图标
    private final ImageIcon menuIcon = ThemeIcon.load("window.menu");
    // 更换主题图标
    private final ImageIcon themeIcon = ThemeIcon.load("theme.palette");
    // 添加自定义主题图标
    private final ImageIcon addCustomThemeIcon = ThemeIcon.load("theme.create");
    // 关闭歌曲图标
    private final ImageIcon closeSongIcon = ThemeIcon.load("action.closeTrack");
    // 清空缓存图标
    private final ImageIcon clearCacheIcon = ThemeIcon.load("action.clear");
    // 设置图标
    private final ImageIcon settingsIcon = ThemeIcon.load("app.settings");
    // 捐赠图标
    private final ImageIcon donateIcon = ThemeIcon.load("app.donate");
    // 发布页图标
    private final ImageIcon releaseIcon = ThemeIcon.load("app.release");
    // 检查更新图标
    private final ImageIcon updateIcon = ThemeIcon.load("app.update");
    // 指南图标
    private final ImageIcon helpIcon = ThemeIcon.load("app.help");
    // 关于图标
    private final ImageIcon aboutIcon = ThemeIcon.load("app.info");
    // 列表为空提示图标
    private final ImageIcon emptyHintIcon = ThemeIcon.load("status.empty");
    // 添加歌曲文件图标
    private final ImageIcon fileIcon = ThemeIcon.load("action.file");
    // 添加文件夹图标
    private final ImageIcon folderIcon = ThemeIcon.load("action.folder");
    // 未收藏图标
    private final ImageIcon collectIcon = ThemeIcon.load("action.favorite");
    // 已收藏图标
    private final ImageIcon hasCollectedIcon = ThemeIcon.load("action.favorited");
    // 未收藏图标
    private final ImageIcon collectItemIcon = ThemeIcon.load("action.favorite", IconSizes.COLLECTION);
    // 已收藏图标
    private final ImageIcon collectedItemIcon = ThemeIcon.load("action.favorited", IconSizes.COLLECTION);
    // MV 图标
    private final ImageIcon mvIcon = ThemeIcon.load("media.video");
    // 下载图标
    private final ImageIcon downloadIcon = ThemeIcon.load("action.download");
    // 评论图标
    private final ImageIcon commentIcon = ThemeIcon.load("action.comment");
    // 乐谱图标
    private final ImageIcon sheetIcon = ThemeIcon.load("media.sheet");
    // 播放图标
    private final ImageIcon playIcon = ThemeIcon.load("player.play");
    // 暂停图标
    private final ImageIcon pauseIcon = ThemeIcon.load("player.pause");
    // 上一曲图标
    private final ImageIcon lastIcon = ThemeIcon.load("player.previous");
    // 下一曲图标
    private final ImageIcon nextIcon = ThemeIcon.load("player.next");
    // 快退图标
    private final ImageIcon backwIcon = ThemeIcon.load("player.rewind");
    // 快进图标
    private final ImageIcon forwIcon = ThemeIcon.load("player.fastForward");
    // 播完暂停图标
    private final ImageIcon playModeDisabledIcon = ThemeIcon.load("mode.stopAfter");
    // 单曲循环图标
    private final ImageIcon singleIcon = ThemeIcon.load("mode.repeatOne");
    // 顺序播放图标
    private final ImageIcon sequenceIcon = ThemeIcon.load("mode.sequence");
    // 列表循环图标
    private final ImageIcon listCycleIcon = ThemeIcon.load("mode.repeat");
    // 随机播放图标
    private final ImageIcon shuffleIcon = ThemeIcon.load("mode.shuffle");
    // 声音图标
    private final ImageIcon soundIcon = ThemeIcon.load("player.volume");
    // 静音图标
    private final ImageIcon muteIcon = ThemeIcon.load("player.mute");
    // 播放速度图标
    private final ImageIcon speedIcon = ThemeIcon.load("player.speed");
    // 频谱开启图标
    private final ImageIcon spectrumOnIcon = ThemeIcon.load("player.spectrum");
    // 频谱关闭图标
    private final ImageIcon spectrumOffIcon = ThemeIcon.load("player.spectrumOff");
    // 歌曲封面图标
    private final ImageIcon cvBgIcon = ThemeIcon.load("theme.artwork");
    // 纯主色调图标
    private final ImageIcon mcBgIcon = ThemeIcon.load("theme.solid");
    // 线性渐变图标
    private final ImageIcon lgBgIcon = ThemeIcon.load("theme.gradient");
    // 迷幻纹理图标
    private final ImageIcon fbmBgIcon = ThemeIcon.load("theme.texture");
    // 跟随主题图标
    private final ImageIcon bgOffIcon = ThemeIcon.load("theme.inherit");
    // 音效图标
    private final ImageIcon audioEffectsIcon = ThemeIcon.load("player.effects");
    // 转到播放队列图标
    private final ImageIcon goToPlayQueueIcon = ThemeIcon.load("player.queue");
    // 开启桌面歌词图标
    private final ImageIcon desktopLyricOnIcon = ThemeIcon.load("lyrics.desktop");
    // 关闭桌面歌词图标
    private final ImageIcon desktopLyricOffIcon = ThemeIcon.load("lyrics.desktopOff");
    // 繁体中文图标
    private final ImageIcon tradChineseIcon = ThemeIcon.load("lyrics.traditional");
    // 罗马音图标
    private final ImageIcon romajiIcon = ThemeIcon.load("lyrics.romaji");
    // 歌词翻译图标
    private final ImageIcon translationIcon = ThemeIcon.load("lyrics.translate");
    // 歌词样式图标
    private final ImageIcon lyricStyleIcon = ThemeIcon.load("lyrics.style");
    // 收藏夹图标
    private final ImageIcon localPlaylistIcon = ThemeIcon.load("collection.folder");
    // 新建收藏夹图标
    private final ImageIcon createLocalPlaylistIcon = ThemeIcon.load("collection.create");
    // 编辑收藏夹图标
    private final ImageIcon editLocalPlaylistIcon = ThemeIcon.load("collection.edit");
    // 删除收藏夹图标
    private final ImageIcon removeLocalPlaylistIcon = ThemeIcon.load("collection.remove");
    // 添加歌曲图标
    private final ImageIcon addIcon = ThemeIcon.load("action.add");
    // 重新导入图标
    private final ImageIcon reimportIcon = ThemeIcon.load("action.reimport");
    // 管理歌曲目录图标
    private final ImageIcon manageCatalogIcon = ThemeIcon.load("action.catalog");
    // 删除歌曲图标
    private final ImageIcon removeIcon = ThemeIcon.load("action.remove");
    // 去重图标
    private final ImageIcon duplicateIcon = ThemeIcon.load("action.deduplicate");
    // 倒序图标
    private final ImageIcon reverseIcon = ThemeIcon.load("action.reverse");
    // 排序图标
    private final ImageIcon sortIcon = ThemeIcon.load("action.sort");
    // 换肤图标
    // 搜索图标
    private final ImageIcon searchIcon = ThemeIcon.load("action.search");
    // 清空搜索历史图标
    private final ImageIcon clearHistorySearchIcon = ThemeIcon.load("action.clearHistory");
    // 返回图标
    private final ImageIcon backwardIcon = ThemeIcon.load("page.back");
    // 刷新图标
    private final ImageIcon refreshIcon = ThemeIcon.load("action.refresh");
    // 播放全部图标
    private final ImageIcon playAllIcon = ThemeIcon.load("player.playAll");
    // 清空图标
    private final ImageIcon clearIcon = ThemeIcon.load("action.clear");
    // 重新开始全部任务图标
    private final ImageIcon restartAllTasksIcon = ThemeIcon.load("action.restartAll");
    // 取消全部任务图标
    private final ImageIcon cancelAllTasksIcon = ThemeIcon.load("action.cancelAll");
    // 删除全部任务图标
    private final ImageIcon removeAllTasksIcon = ThemeIcon.load("action.removeAll");

    // 下一条格言图标
    private final ImageIcon nextMottoIcon = ThemeIcon.load("app.quote");
    // 播放菜单项图标
    private final ImageIcon playMenuItemIcon = ThemeIcon.load("player.play", IconSizes.MENU);
    // 下一首播放菜单项图标
    private final ImageIcon nextPlayMenuItemIcon = ThemeIcon.load("player.playNext");
    // 打开菜单项图标
    private final ImageIcon openMenuItemIcon = ThemeIcon.load("action.open");
    // 查看专辑菜单项图标
    private final ImageIcon browseAlbumMenuItemIcon = ThemeIcon.load("media.album", IconSizes.MENU);
    // 播放 MV 菜单项图标
    private final ImageIcon playMvMenuItemIcon = ThemeIcon.load("media.video", IconSizes.MENU);
    // 收藏菜单项图标
    private final ImageIcon collectMenuItemIcon = ThemeIcon.load("action.favorite", IconSizes.MENU);
    // 取消收藏菜单项图标
    private final ImageIcon cancelCollectionMenuItemIcon = ThemeIcon.load("action.unfavorite");
    // 下载菜单项图标
    private final ImageIcon downloadMenuItemIcon = ThemeIcon.load("action.download", IconSizes.MENU);
    // 查看评论菜单项图标
    private final ImageIcon commentMenuItemIcon = ThemeIcon.load("action.comment", IconSizes.MENU);
    // 查看乐谱菜单项图标
    private final ImageIcon sheetMenuItemIcon = ThemeIcon.load("media.sheet", IconSizes.MENU);
    // 搜索这首歌曲菜单项图标
    private final ImageIcon searchSongItemIcon = ThemeIcon.load("action.findTrack");
    // 查看相似歌曲菜单项图标
    private final ImageIcon similarMenuItemIcon = ThemeIcon.load("discover.relatedTracks");
    // 查看相关歌单菜单项图标
    private final ImageIcon relatedPlaylistMenuItemIcon = ThemeIcon.load("discover.relatedPlaylists");
    // 查看电台菜单项图标
    private final ImageIcon radioMenuItemIcon = ThemeIcon.load("media.radio", IconSizes.MENU);
    // 查看用户图标
    private final ImageIcon userMenuItemIcon = ThemeIcon.load("media.user", IconSizes.MENU);
    // 查看相似 MV 菜单项图标
    private final ImageIcon similarMvMenuItemIcon = ThemeIcon.load("discover.relatedVideos");
    // 查看视频视频分集菜单项图标
    private final ImageIcon videoEpisodeMenuItemIcon = ThemeIcon.load("media.episodes");
    // 查看相似歌手菜单项图标
    private final ImageIcon similarArtistMenuItemIcon = ThemeIcon.load("discover.relatedArtists");
    // 查看歌手合作人菜单项图标
    private final ImageIcon buddyMenuItemIcon = ThemeIcon.load("social.friends");
    // 查看用户关注菜单项图标
    private final ImageIcon userFollowMenuItemIcon = ThemeIcon.load("social.follow");
    // 查看用户粉丝菜单项图标
    private final ImageIcon userFanMenuItemIcon = ThemeIcon.load("social.fans");
    // 复制名称菜单项图标
    private final ImageIcon copyNameMenuItemIcon = ThemeIcon.load("action.copy");
    // 查看乐谱菜单项图标
    private final ImageIcon browseSheetMenuItemIcon = ThemeIcon.load("media.sheet", IconSizes.MENU);
    // 删除菜单项图标
    private final ImageIcon removeMenuItemIcon = ThemeIcon.load("action.remove");
    // 定位歌词时间菜单项图标
    private final ImageIcon locateLyricMenuItemIcon = ThemeIcon.load("lyrics.locate");
    // 查看歌词文件菜单项图标
    private final ImageIcon browseLyricMenuItemIcon = ThemeIcon.load("lyrics.browse");
    // 频谱透明度菜单项图标
    private final ImageIcon spectrumOpacityMenuItemIcon = ThemeIcon.load("theme.opacity");
    // 歌词偏移菜单项图标
    private final ImageIcon lyricOffsetMenuItemIcon = ThemeIcon.load("lyrics.offset");
    // 导出专辑图片菜单项图标
    private final ImageIcon saveAlbumImgMenuItemIcon = ThemeIcon.load("view.save");
    // 查看海报菜单项图标
    private final ImageIcon posterMenuItemIcon = ThemeIcon.load("view.poster");
    // 取消任务菜单项图标
    private final ImageIcon cancelTaskMenuItemIcon = ThemeIcon.load("action.cancelTask");
    // 重新开始任务菜单项图标
    private final ImageIcon restartTaskMenuItemIcon = ThemeIcon.load("action.refresh");
    // 打开文件所在位置图标
    private final ImageIcon locateFileMenuItemIcon = ThemeIcon.load("action.locateFile");
    // 编辑歌曲信息图标
    private final ImageIcon editInfoMenuItemIcon = ThemeIcon.load("action.edit");

    // 托盘图标
    private final TrayIcon trayIconImg = new TrayIcon(trayIcon.getImage(), I18n.getText("title"));

    // 悬浮帮助提示

    // 当前包含的所有歌曲目录
    public final List<File> catalogs = new ArrayList<>();

    public boolean autoUpdate;
    public WindowState windowState = WindowState.NORMAL;
    // 关闭窗口操作
    public int currCloseWindowOption;
    public int windowSize;
    public int forwardOrBackwardTime;
    public int videoForwardOrBackwardTime;
    // 是否显示已播放时间
    public boolean videoTimeElapsedMode;
    // 播放视频时是否关闭主界面
    public boolean videoOnly;
    // 是否启用标签页
    public boolean recommendTabEnabled;
    public boolean rankTabEnabled;
    public boolean playlistTabEnabled;
    public boolean albumTabEnabled;
    public boolean artistTabEnabled;
    public boolean radioTabEnabled;
    public boolean mvTabEnabled;
    public boolean userTabEnabled;
    // 显示侧边栏文字
    public boolean showTabText;
    // 显示乐谱按钮
    public boolean showSheetButton;
    // 显示快进/快退按钮
    public boolean showFobButton;
    // 是否启用专辑封面果冻动画
    public boolean albumCoverJellyEnabled;
    // 是否启用专辑封面悬停倾斜
    public boolean albumCoverTiltEnabled;
    // 当前播放速率
    public double currSpeed = DEFAULT_SPEED;
    public double currVideoSpeed = DEFAULT_SPEED;
    // 当前频谱样式
    public int currSpecStyle;
    private AudioEffectSettings audioEffects = new AudioEffectSettings();
    private volatile PlaybackPreferences playbackPreferences = new PlaybackPreferences();
    private volatile MediaNetworkSettings mediaNetworkSettings = new MediaNetworkSettings();
    private volatile GstMediaSession reconnectingSession;
    private volatile AudioOutputSettings audioOutputSettings = new AudioOutputSettings();
    private double resumePosition;
    private String knownDefaultAudioDevice = "";
    private String audioDeviceToRestore = "";
    // 最大缓存大小(MB，超出后自动清理)
    public volatile long maxCacheSize;
    // 当前排序方式
    private SortMethod currSortMethod;
    // 当前排序顺序
    private SortOrder currSortOrder;
    // 当前播放曲目的索引
    private int currSong;
    // 播放失败后重试次数
    private int retry = 0;
    // 当前播放模式
    private PlayMode currPlayMode;
    private final java.util.concurrent.atomic.AtomicLong playRequest = new java.util.concurrent.atomic.AtomicLong();
    private GstMediaSession outgoingSession;
    private final PlaybackController playback = new PlaybackController();
    // 当前歌词类型
    private volatile LyricType currLyricType;
    // 歌词显示比率(源)
    private double originalRatio;
    // 搜索每页大小
    private final int limit = 50;
    private final int commentLimit = 30;
    // 当前正在搜索的关键词
    private String netMusicCurrKeyword;
    private String netPlaylistCurrKeyword;
    private boolean netPlaylistSearchById;
    private String netAlbumCurrKeyword;
    private String netArtistCurrKeyword;
    private String netRadioCurrKeyword;
    private String netMvCurrKeyword;
    private String netUserCurrKeyword;
    // 当前页码
    private int netMusicCurrPage = 1;
    private int netPlaylistCurrPage = 1;
    private int netMusicInPlaylistCurrPage = 1;
    private int netAlbumCurrPage = 1;
    private int netMusicInAlbumCurrPage = 1;
    private int netArtistCurrPage = 1;
    private int netMusicInArtistCurrPage = 1;
    private int netRadioCurrPage = 1;
    private int netMusicInRadioCurrPage = 1;
    private int netMvCurrPage = 1;
    private int netMusicInRecommendCurrPage = 1;
    private int netMusicInCollectionCurrPage = 1;
    private int netRankCurrPage = 1;
    private int netMusicInRankCurrPage = 1;
    private int netUserCurrPage = 1;
    private int netMusicInUserCurrPage = 1;
    private int netCommentCurrPage = 1;
    private int netSheetCurrPage = 1;
    private int netRecommendCurrPage = 1;
    // 最大页码
    private int netMusicMaxPage;
    private int netPlaylistMaxPage;
    private int netMusicInPlaylistMaxPage;
    private int netAlbumMaxPage;
    private int netMusicInAlbumMaxPage;
    private int netArtistMaxPage;
    private int netMusicInArtistMaxPage;
    private int netRadioMaxPage;
    private int netMusicInRadioMaxPage;
    private int netMvMaxPage;
    private int netRankMaxPage;
    private int netMusicInRankMaxPage;
    private int netUserMaxPage;
    private int netMusicInUserMaxPage;
    private int netCommentMaxPage;
    private int netSheetMaxPage;
    private int netRecommendMaxPage;
    private int netMusicInRecommendMaxPage;
    private int netMusicInCollectionMaxPage;
    // 当前个人音乐展示的标签
    public int currPersonalMusicTab = -1;
    // 当前推荐展示的标签
    private int currRecommendTab = -1;
    private int preRecommendTab;
    // 是否静音
    public boolean isMute;
    // 是否显示频谱
    public boolean showSpectrum;
    // 是否自动下载歌词
    public boolean autoDownloadLyric;
    // 是否带逐字时间轴
    public boolean verbatimTimeline;
    // 是否显示桌面歌词
    public boolean showDesktopLyric;
    // 是否锁定桌面歌词
    public boolean desktopLyricLocked;
    public int desktopLyricX;
    public int desktopLyricY;
    // 桌面歌词是否置顶
    public boolean desktopLyricOnTop;
    // 桌面歌词透明度
    public float desktopLyricOpacity;
    // 桌面歌词字体大小
    public int desktopLyricFontSize;
    // 播放页封面按左侧栏的实际尺寸缩放
    private BufferedImage playbackCover = ImageConstants.DEFAULT_IMG;
    private BufferedImage displayedPlaybackCover;
    private int displayedPlaybackCoverSize;
    // 切换面板按钮图片宽度
    private final int changePaneImageWidth = ScaleUtil.scale(42);
    // 当前面板类型
    private CenterPaneType currPaneType = CenterPaneType.TAB;
    // 上一个面板类型(评论跳转要用到)
    private CenterPaneType lastPaneType;

    // 加载中图片
    private final BufferedImage loadingImage = LMIconManager.getImage("status.cover");

    // 全局字体

    private final ResourceDetails details;
    private final Recommendations recommendations;
    private final SearchQueries searches;
    private final SourceResolver sources;
    public final MusicPlayer player;

    // 标题部分
    private final CustomPanel topPanel = new CustomPanel();
    private final CustomPanel windowCtrlPanel = new CustomPanel();
    // 窗口控制按钮
    private final CustomButton hideDetailButton = new CustomButton(hideDetailIcon);
    private final SplitLabel splitLabel = new SplitLabel();
    private final CustomButton miniButton = new CustomButton(miniIcon);
    private final CustomButton minimizeButton = new CustomButton(minimizeIcon);
    private final CustomButton maximizeButton = new CustomButton(maximizeIcon);
    private final CustomButton closeButton = new CustomButton(closeWindowIcon);

    // 主菜单
    private final CustomButton mainMenuButton = new CustomButton(menuIcon);
    private final CustomPopupMenu mainMenu = new CustomPopupMenu(THIS);
    private final CustomMenuItem settingMenuItem = new CustomMenuItem(I18n.getText("setting"));
    private final CustomMenuItem closeSong = new CustomMenuItem(I18n.getText("closeSong"));
    private final CustomMenuItem clearCache = new CustomMenuItem(I18n.getText("clearCache"));
    private boolean cacheClearing;
    private final CustomMenuItem manageThemeMenuItem = new CustomMenuItem(I18n.getText("manageTheme"));
    private final CustomMenuItem addThemeMenuItem = new CustomMenuItem(I18n.getText("addCustomTheme"));
    private final CustomMenuItem donateMenuItem = new CustomMenuItem(I18n.getText("donate"));
    private final CustomMenuItem releaseMenuItem = new CustomMenuItem(I18n.getText("release"));
    private final CustomMenuItem updateMenuItem = new CustomMenuItem(I18n.getText("update"));
    private final CustomMenuItem helpMenuItem = new CustomMenuItem(I18n.getText("help"));
    private final CustomMenuItem aboutMenuItem = new CustomMenuItem(I18n.getText("about"));

    // 歌名
    private final CustomLabel songNameLabel = new CustomLabel();
    private final CustomLabel playbackStatusLabel = new CustomLabel();
    // 艺术家
    private final CustomLabel artistLabel = new CustomLabel();
    // 专辑
    private final CustomLabel albumLabel = new CustomLabel();
    // 专辑图片
    private final AlbumCoverLabel albumImageLabel = new AlbumCoverLabel();
    // 歌曲信息弹出菜单
    private final CustomPopupMenu leftInfoPopupMenu = new CustomPopupMenu(THIS);
    private final CustomMenuItem audioDetailsMenuItem = new CustomMenuItem(I18n.getText("audioDetailsMenu"));
    private final ImageIcon audioDetailsMenuItemIcon = ThemeIcon.load("media.audioInfo");
    private final CustomMenuItem saveAlbumImageMenuItem = new CustomMenuItem(I18n.getText("saveAlbumImage"));
    private final CustomMenuItem copySongNameMenuItem = new CustomMenuItem(I18n.getText("copySongName"));
    private final CustomMenuItem copyArtistMenuItem = new CustomMenuItem(I18n.getText("copyArtist"));
    private final CustomMenuItem copyAlbumMenuItem = new CustomMenuItem(I18n.getText("copyAlbum"));

    private final CustomSlider timeBar = new CustomSlider();
    private final CustomLabel currTimeLabel = new CustomLabel(DEFAULT_TIME);
    private final CustomLabel durationLabel = new CustomLabel(DEFAULT_TIME);
    private final PlaybackProgress progress;

    // 换肤按钮
    private final CustomButton themeToolButton = new CustomButton(themeIcon);
    // 换肤按钮弹出菜单
    private final CustomPopupMenu themePopupMenu = new CustomPopupMenu(THIS) {
        @Override
        public void show(Component invoker, int x, int y) {
            refreshThemeMenu();
            super.show(invoker, x, y);
        }
    };

    // 歌词列表
    public final LyricList<Statement> lyricList = new LyricList<>();
    private final CustomScrollPane lyricScrollPane = new CustomScrollPane(lyricList);
    private final FoliaLyricPanel foliaLyricPanel = new FoliaLyricPanel();
    private final AtomicReference<FoliaLyrics> foliaLyrics = new AtomicReference<>();
    private volatile LyricListStyle lyricListStyle = LyricListStyle.NORMAL;
    private final DefaultListModel<Statement> lyricListModel = new DefaultListModel<>();
    // 频谱面板
    public final SpectrumPanel spectrumPanel = new SpectrumPanel(THIS, this::relayoutSpectrum);
    private final CustomPopupMenu spectrumPopupMenu = new CustomPopupMenu(THIS);
    private final List<CustomRadioButtonMenuItem> spectrumStyleButtonGroup = new ArrayList<>();
    public boolean specGradient;
    private final CustomCheckBoxMenuItem spectrumGradientMenuItem = new CustomCheckBoxMenuItem(I18n.getText("specGradientMsg"));
    public float specOpacity;
    private final CustomMenuItem spectrumOpacityMenuItem = new CustomMenuItem();
    private final CustomMenuItem[] calcSpectrumOpacityMenuItems = {
            new CustomMenuItem("+10%"),
            new CustomMenuItem("+20%"),
            new CustomMenuItem("-10%"),
            new CustomMenuItem("-20%")
    };
    // 歌词右键弹出菜单
    private final CustomPopupMenu lyricPopupMenu = new CustomPopupMenu(THIS);
    private final CustomMenuItem copyLyricMenuItem = new CustomMenuItem(I18n.getText("copyLyric"));
    private final CustomMenuItem locateLyricMenuItem = new CustomMenuItem(I18n.getText("locateLyric"));
    private final CustomMenuItem browseLyricMenuItem = new CustomMenuItem(I18n.getText("browseLyric"));
    private final CustomMenuItem downloadLyricMenuItem = new CustomMenuItem(I18n.getText("downloadLyric"));
    private double lyricOffset;
    private final double lyricOffsetRadius = 5;
    private final CustomMenuItem currLyricOffsetMenuItem = new CustomMenuItem();
    private final CustomMenuItem[] calcLyricOffsetMenuItems = {
            new CustomMenuItem("+0.5 s"),
            new CustomMenuItem("+0.1 s"),
            new CustomMenuItem(I18n.getText("reset")),
            new CustomMenuItem("-0.1 s"),
            new CustomMenuItem("-0.5 s")
    };
    // 歌词
    private List<Statement> statements;
    private int nextLyric = NextLyric.NOT_EXISTS;

    public final ChangePaneButton changePaneButton = new ChangePaneButton();
    private final CustomButton mvButton = new CustomButton(mvIcon);
    private final CustomButton collectButton = new CustomButton(collectIcon);
    private final CustomButton downloadButton = new CustomButton(downloadIcon);
    private final CustomButton commentButton = new CustomButton(commentIcon);
    public final CustomButton playOrPauseButton = new CustomButton(playIcon);
    public final CustomButton lastButton = new CustomButton(lastIcon);
    public final CustomButton nextButton = new CustomButton(nextIcon);
    // 播放模式切换按钮
    private final CustomButton playModeButton = new CustomButton(listCycleIcon);
    private final CustomButton forwardButton = new CustomButton(forwIcon);
    private final CustomButton backwardButton = new CustomButton(backwIcon);
    private final CustomPanel volumePanel = new CustomPanel();
    private final CustomButton audioDeviceButton = new CustomButton(ThemeIcon.load("player.output"));
    private final CustomPopupMenu audioDeviceMenu = new CustomPopupMenu(THIS);
    private final Map<String, CustomRadioButtonMenuItem> audioDeviceChoices = new HashMap<>();
    private final CustomSeparator audioDeviceSeparator = new CustomSeparator();
    public final CustomButton muteButton = new CustomButton(soundIcon);
    public final CustomSlider volumeSlider = new CustomSlider();
    private final CustomButton speedButton = new CustomButton(speedIcon);
    private final CustomButton switchSpectrumButton = new CustomButton(spectrumOnIcon);
    private final CustomButton backgroundEffectButton = new CustomButton(cvBgIcon);
    private final CustomButton audioEffectsButton = new CustomButton(audioEffectsIcon);
    private final CustomButton sheetButton = new CustomButton(sheetIcon);
    private final CustomButton goToPlayQueueButton = new CustomButton(goToPlayQueueIcon);
    public final CustomButton desktopLyricButton = new CustomButton(desktopLyricOnIcon);
    private final CustomButton switchLyricTypeButton = new CustomButton(translationIcon);
    private final CustomButton lyricStyleButton = new CustomButton(lyricStyleIcon);
    // 歌词类型右键菜单
    private final CustomPopupMenu lyricTypePopupMenu = new CustomPopupMenu(THIS);
    private final CustomMenuItem translationMenuItem = new CustomMenuItem(I18n.getText("translation"));
    private final CustomMenuItem romaMenuItem = new CustomMenuItem(I18n.getText("roma"));
    private final CustomMenuItem tradChineseMenuItem = new CustomMenuItem(I18n.getText("tradChinese"));
    // 歌词列表样式弹出菜单
    private final CustomPopupMenu lyricStylePopupMenu = new CustomPopupMenu(THIS);
    private final List<CustomRadioButtonMenuItem> lyricStyleButtonGroup = new ArrayList<>();

    // 播放模式右键菜单
    private final CustomPopupMenu playModePopupMenu = new CustomPopupMenu(THIS);
    private final CustomMenuItem playModeDisabledMenuItem = new CustomMenuItem(I18n.getText("playModeDisabled"));
    private final CustomMenuItem singleMenuItem = new CustomMenuItem(I18n.getText("single"));
    private final CustomMenuItem sequenceMenuItem = new CustomMenuItem(I18n.getText("sequence"));
    private final CustomMenuItem listCycleMenuItem = new CustomMenuItem(I18n.getText("listCycle"));
    private final CustomMenuItem shuffleMenuItem = new CustomMenuItem(I18n.getText("shuffle"));

    // 背景效果右键菜单
    private final CustomPopupMenu backgroundEffectPopupMenu = new CustomPopupMenu(THIS);
    private final CustomTabbedPane tabbedPane = new CustomTabbedPane(CustomTabbedPane.LEFT);
    private final CustomTabbedPane musicHallTabbedPane = new CustomTabbedPane(CustomTabbedPane.TOP);
    private final CustomPanel musicHallPanel = new CustomPanel(new BorderLayout());
    private final CustomButton musicHallBackButton = new CustomButton(backwardIcon);
    private final CustomTextField musicHallSearchTextField = new CustomTextField(20, true);
    private final CustomButton musicHallSearchButton = new CustomButton(searchIcon);
    private final Navigator navigator = new Navigator(tabbedPane, musicHallTabbedPane, musicHallPanel);
    private boolean addingProgramSearchTags;
    private PlaylistIdSlot playlistIdSlot;

    // 收藏标签页
    private final CustomTabbedPane collectionTabbedPane = new CustomTabbedPane(CustomTabbedPane.TOP);
    // 空 ListModel，用于其他 ListModel 的 clear 时暂时显示，防止卡顿
    private final DefaultListModel emptyListModel = new DefaultListModel<>();
    private final DefaultListModel emptyLyricListModel = new DefaultListModel<>();

    // 列表为空提示面板
    private final CustomPanel emptyHintPanel = new CustomPanel();
    // 列表为空提示标签
    private final CustomLabel emptyHintLabel = new CustomLabel(I18n.getText("emptyHint"));

    // 本地歌单
    private final List<LocalPlaylist> localPlaylists = ListUtil.of(new LocalPlaylist("我的歌曲", true));
    // 收藏夹
    public final List<LocalPlaylist> collectionPlaylists = ListUtil.of(new LocalPlaylist("我的收藏", true));
    private LocalPlaylist currLocalPlaylist = localPlaylists.get(0);
    private LocalPlaylist currCollectionPlaylist = collectionPlaylists.get(0);

    // 个人音乐歌曲列表
    private final CustomList<MusicResource> musicList = new CustomList<>();
    private final CustomScrollPane musicScrollPane = new CustomScrollPane(musicList);
    // 本地音乐 ListModel
    private DefaultListModel<MusicResource> musicListModel = ModelList.bind(currLocalPlaylist);
    // 播放历史 ListModel
    public final DefaultListModel<MusicResource> historyModel = new DefaultListModel<>();
    // 个人音乐歌曲表头
    private ListHeader musicHeaderPanel;
    private final CustomLabel musicSourceHeaderLabel = new CustomLabel(I18n.getText("sourceHeader"));
    private final CustomLabel musicNameHeaderLabel = new CustomLabel(I18n.getText("nameHeader"));
    private final CustomLabel musicArtistHeaderLabel = new CustomLabel(I18n.getText("artistHeader"));
    private final CustomLabel musicAlbumHeaderLabel = new CustomLabel(I18n.getText("albumHeader"));
    private final CustomLabel musicDurationHeaderLabel = new CustomLabel(I18n.getText("durationHeader"));

    // 收藏列表
    public final CustomList<NetResource> collectionList = new CustomList<>();
    private final CustomScrollPane collectionScrollPane = new CustomScrollPane(collectionList);
    // 歌曲收藏 ListModel
    private DefaultListModel<MusicResource> collectionModel = ModelList.bind(currCollectionPlaylist);
    // 歌单收藏 ListModel
    private final DefaultListModel<NetResource> playlistCollectionModel = new DefaultListModel<>();
    // 作为收藏歌单单独的 ListModel，切换
    private final DefaultListModel<NetMusicInfo> netMusicListForPlaylistCollectionModel = new DefaultListModel<>();
    // 专辑收藏 ListModel
    private final DefaultListModel<NetResource> albumCollectionModel = new DefaultListModel<>();
    // 作为专辑单独的 ListModel，切换
    private final DefaultListModel<NetMusicInfo> netMusicListForAlbumCollectionModel = new DefaultListModel<>();
    // 歌手收藏 ListModel
    private final DefaultListModel<NetResource> artistCollectionModel = new DefaultListModel<>();
    // 作为收藏歌手单独的 ListModel，切换
    private final DefaultListModel<NetMusicInfo> netMusicListForArtistCollectionModel = new DefaultListModel<>();
    // 电台收藏 ListModel
    private final DefaultListModel<NetResource> radioCollectionModel = new DefaultListModel<>();
    // 作为收藏电台单独的 ListModel，切换
    private final DefaultListModel<NetMusicInfo> netMusicListForRadioCollectionModel = new DefaultListModel<>();
    // MV 收藏 ListModel
    public final DefaultListModel<NetResource> mvCollectionModel = new DefaultListModel<>();
    // 榜单收藏 ListModel
    private final DefaultListModel<NetResource> rankCollectionModel = new DefaultListModel<>();
    // 作为收藏榜单单独的 ListModel，切换
    private final DefaultListModel<NetMusicInfo> netMusicListForRankCollectionModel = new DefaultListModel<>();
    // 用户收藏 ListModel
    private final DefaultListModel<NetResource> userCollectionModel = new DefaultListModel<>();
    // 作为收藏用户单独的 ListModel，切换
    private final DefaultListModel<NetMusicInfo> netMusicListForUserCollectionModel = new DefaultListModel<>();
    // 收藏数量面板
    private final CustomPanel collectionCountPanel = new CustomPanel();
    // 收藏数量标签
    private final CustomLabel collectionCountLabel = new CustomLabel();
    // 收藏音乐工具栏
    private final CustomToolBar musicCollectionToolBar = new CustomToolBar();
    // 收藏返回按钮
    private final CustomButton collectionBackwardButton = new CustomButton(backwardIcon);
    // 收藏用户听歌记录类型下拉框
    private final CustomComboBox<String> collectionRecordTypeComboBox = new CustomComboBox<>();
    private final DefaultComboBoxModel<String> collectionRecordTypeComboBoxModel = new LocalizedComboBoxModel<>();
    private final DefaultComboBoxModel<String> collectionOrderComboBoxModel = new LocalizedComboBoxModel<>();
    private final DefaultComboBoxModel<String> collectionSortTypeComboBoxModel = new LocalizedComboBoxModel<>();
    // 收藏播放全部按钮
    private final CustomButton collectionPlayAllButton = new CustomButton(I18n.getText("playAll"), playAllIcon);
    // 收藏刷新按钮
    private final CustomButton collectionRefreshButton = new CustomButton(refreshIcon);
    // 收藏分页
    private final PageControls collectionPages = new PageControls();

    // 筛选 ListModel
    private final DefaultListModel filterModel = new DefaultListModel<>();
    // 音乐右键弹出菜单
    private final CustomPopupMenu musicPopupMenu = new CustomPopupMenu(THIS);
    // 右键菜单：播放
    private final CustomMenuItem playMenuItem = new CustomMenuItem(I18n.getText("playMenuItem"));
    // 右键菜单：下一首播放
    private final CustomMenuItem nextPlayMenuItem = new CustomMenuItem(I18n.getText("nextPlayMenuItem"));
    // 右键菜单：播放 MV
    private final CustomMenuItem playMvMenuItem = new CustomMenuItem(I18n.getText("playMvMenuItem"));
    // 右键菜单：收藏
    private final CustomMenuItem collectMenuItem = new CustomMenuItem(I18n.getText("collectMenuItem"));
    // 右键菜单：下载
    private final CustomMenuItem downloadMenuItem = new CustomMenuItem(I18n.getText("downloadMenuItem"));
    // 右键菜单：查看评论
    private final CustomMenuItem commentMenuItem = new CustomMenuItem(I18n.getText("commentMenuItem"));
    // 右键菜单：查看乐谱
    private final CustomMenuItem sheetMenuItem = new CustomMenuItem(I18n.getText("sheetMenuItem"));
    // 右键菜单：搜索这首歌曲
    private final CustomMenuItem searchSongMenuItem = new CustomMenuItem(I18n.getText("searchSongMenuItem"));
    // 右键菜单：查看相似歌曲
    private final CustomMenuItem similarSongMenuItem = new CustomMenuItem(I18n.getText("similarSongMenuItem"));
    // 右键菜单：查看相关歌单
    private final CustomMenuItem relatedPlaylistMenuItem = new CustomMenuItem(I18n.getText("relatedPlaylistMenuItem"));
    // 右键菜单：查看歌手/作者
    private final CustomMenuItem authorMenuItem = new CustomMenuItem(I18n.getText("authorMenuItem"));
    // 右键菜单：查看专辑
    private final CustomMenuItem albumMenuItem = new CustomMenuItem(I18n.getText("albumMenuItem"));
    // 右键菜单：查看推荐电台
    private final CustomMenuItem recRadioMenuItem = new CustomMenuItem(I18n.getText("recRadioMenuItem"));
    // 右键菜单：查看相关 MV
    private final CustomMenuItem relatedMvMenuItem = new CustomMenuItem(I18n.getText("relatedMvMenuItem"));
    // 右键菜单：复制名称
    private final CustomMenuItem copyNameMenuItem = new CustomMenuItem(I18n.getText("copyNameMenuItem"));
    // 右键菜单：打开文件所在位置
    private final CustomMenuItem locateFileMenuItem = new CustomMenuItem(I18n.getText("locateFileMenuItem"));
    // 右键菜单：编辑歌曲信息
    private final CustomMenuItem editInfoMenuItem = new CustomMenuItem(I18n.getText("editInfoMenuItem"));
    // 右键菜单：删除
    private final CustomMenuItem removeMenuItem = new CustomMenuItem(I18n.getText("removeMenuItem"));
    // 个人音乐工具栏
    private final WrappingToolBar personalMusicToolBar = new WrappingToolBar();
    // 本地音乐按钮
    private final NavigationButton localMusicButton = createNavigationButton(I18n.getText("localMusic"), "nav.local", true);
    // 播放历史按钮
    private final NavigationButton historyButton = createNavigationButton(I18n.getText("history"), "nav.history", true);
    // 收藏按钮
    private final NavigationButton collectionButton = createNavigationButton(I18n.getText("collection"), "nav.collections", true);

    // 歌曲列表工具栏
    private final CustomToolBar musicToolBar = createSearchToolBar();
    // 本地歌单下拉框
    public final CustomComboBox<LocalPlaylist> localPlaylistComboBox = new CustomComboBox<>();
    // 收藏夹按钮
    private final CustomButton localPlaylistToolButton = new CustomButton(localPlaylistIcon);
    // 歌曲列表工具栏分割条
    private final SplitLabel musicToolBarSplitLabel = new SplitLabel();
    // 收藏夹按钮弹出菜单
    private final CustomPopupMenu localPlaylistPopupMenu = new CustomPopupMenu(THIS);
    private final CustomMenuItem createLocalPlaylistMenuItem = new CustomMenuItem(I18n.getText("createLocalPlaylist"));
    private final CustomMenuItem editLocalPlaylistMenuItem = new CustomMenuItem(I18n.getText("editLocalPlaylist"));
    private final CustomMenuItem removeLocalPlaylistMenuItem = new CustomMenuItem(I18n.getText("removeLocalPlaylist"));
    // 添加按钮
    private final CustomButton addToolButton = new CustomButton(addIcon);
    // 添加按钮弹出菜单
    private final CustomPopupMenu addPopupMenu = new CustomPopupMenu(THIS);
    private final CustomMenuItem addFileMenuItem = new CustomMenuItem(I18n.getText("addFile"));
    private final CustomMenuItem addDirMenuItem = new CustomMenuItem(I18n.getText("addDir"));
    // 重新导入按钮
    private final CustomButton reimportToolButton = new CustomButton(reimportIcon);
    // 管理歌曲目录按钮
    private final CustomButton manageCatalogToolButton = new CustomButton(manageCatalogIcon);
    // 删除按钮
    private final CustomButton removeToolButton = new CustomButton(removeIcon);
    // 清空按钮
    private final CustomButton clearToolButton = new CustomButton(clearIcon);
    // 去重按钮
    private final CustomButton duplicateToolButton = new CustomButton(duplicateIcon);
    // 倒序按钮
    private final CustomButton reverseToolButton = new CustomButton(reverseIcon);
    // 排序按钮
    private final CustomButton sortToolButton = new CustomButton(sortIcon);
    // 排序按钮弹出菜单
    private final CustomPopupMenu sortPopupMenu = new CustomPopupMenu(THIS);
    private final List<CustomRadioButtonMenuItem> sortOrderButtonGroup = new ArrayList<>();
    private final List<CustomRadioButtonMenuItem> sortMethodButtonGroup = new ArrayList<>();
    private final CustomRadioButtonMenuItem ascendingMenuItem = new CustomRadioButtonMenuItem(I18n.getText("ascending"));
    private final CustomRadioButtonMenuItem descendingMenuItem = new CustomRadioButtonMenuItem(I18n.getText("descending"));
    private final CustomRadioButtonMenuItem sortBySongNameAndFileNameMenuItem = new CustomRadioButtonMenuItem(I18n.getText("sortBySongNameAndFileName"));
    private final CustomRadioButtonMenuItem sortBySongNameMenuItem = new CustomRadioButtonMenuItem(I18n.getText("sortBySongName"));
    private final CustomRadioButtonMenuItem sortByArtistNameMenuItem = new CustomRadioButtonMenuItem(I18n.getText("sortByArtist"));
    private final CustomRadioButtonMenuItem sortByAlbumNameMenuItem = new CustomRadioButtonMenuItem(I18n.getText("sortByAlbumName"));
    private final CustomRadioButtonMenuItem sortByFileNameMenuItem = new CustomRadioButtonMenuItem(I18n.getText("sortByFileName"));
    private final CustomRadioButtonMenuItem sortByTimeMenuItem = new CustomRadioButtonMenuItem(I18n.getText("sortByTime"));
    private final CustomRadioButtonMenuItem sortByCreationTimeMenuItem = new CustomRadioButtonMenuItem(I18n.getText("sortByCreationTime"));
    private final CustomRadioButtonMenuItem sortByLastModifiedTimeMenuItem = new CustomRadioButtonMenuItem(I18n.getText("sortByLastModifiedTime"));
    private final CustomRadioButtonMenuItem sortByLastAccessTimeMenuItem = new CustomRadioButtonMenuItem(I18n.getText("sortByLastAccessTime"));
    private final CustomRadioButtonMenuItem sortBySizeMenuItem = new CustomRadioButtonMenuItem(I18n.getText("sortBySize"));
    // 个人音乐筛选框
    private final CustomTextField filterTextField = new CustomTextField(10, true);
    // 歌曲数量标签
    private final CustomLabel countLabel = new CustomLabel();

    // 在线歌曲列表
    private final CustomList<NetMusicInfo> netMusicList = new CustomList<>();
    private final CustomScrollPane netMusicScrollPane = new CustomScrollPane(netMusicList);
    private final DefaultListModel<NetMusicInfo> netMusicListModel = new DefaultListModel<>();
    // 在线歌曲表头
    private ListHeader netMusicHeaderPanel;
    private final CustomLabel netMusicSourceHeaderLabel = new CustomLabel(I18n.getText("sourceHeader"));
    private final CustomLabel netMusicNameHeaderLabel = new CustomLabel(I18n.getText("nameHeader"));
    private final CustomLabel netMusicArtistHeaderLabel = new CustomLabel(I18n.getText("artistHeader"));
    private final CustomLabel netMusicAlbumHeaderLabel = new CustomLabel(I18n.getText("albumHeader"));
    private final CustomLabel netMusicDurationHeaderLabel = new CustomLabel(I18n.getText("durationHeader"));
    // 在线音乐右键弹出菜单
    private final CustomPopupMenu netMusicPopupMenu = new CustomPopupMenu(THIS);
    // 在线音乐右键菜单：播放
    private final CustomMenuItem netMusicPlayMenuItem = new CustomMenuItem(I18n.getText("playMenuItem"));
    // 在线音乐右键菜单：下一首播放
    private final CustomMenuItem netMusicNextPlayMenuItem = new CustomMenuItem(I18n.getText("nextPlayMenuItem"));
    // 在线音乐右键菜单：播放 MV
    private final CustomMenuItem netMusicPlayMvMenuItem = new CustomMenuItem(I18n.getText("playMvMenuItem"));
    // 在线音乐右键菜单：收藏
    private final CustomMenuItem netMusicCollectMenuItem = new CustomMenuItem(I18n.getText("collectMenuItem"));
    // 在线音乐右键菜单：下载
    private final CustomMenuItem netMusicDownloadMenuItem = new CustomMenuItem(I18n.getText("downloadMenuItem"));
    // 在线音乐右键菜单：查看评论
    private final CustomMenuItem netMusicCommentMenuItem = new CustomMenuItem(I18n.getText("commentMenuItem"));
    // 在线音乐右键菜单：查看乐谱
    private final CustomMenuItem netMusicSheetMenuItem = new CustomMenuItem(I18n.getText("sheetMenuItem"));
    // 在线音乐右键菜单：搜索这首歌曲
    private final CustomMenuItem netMusicSearchSongMenuItem = new CustomMenuItem(I18n.getText("searchSongMenuItem"));
    // 在线音乐右键菜单：查看相似歌曲
    private final CustomMenuItem netMusicSimilarSongMenuItem = new CustomMenuItem(I18n.getText("similarSongMenuItem"));
    // 在线音乐右键菜单：查看相关歌单
    private final CustomMenuItem netMusicRelatedPlaylistMenuItem = new CustomMenuItem(I18n.getText("relatedPlaylistMenuItem"));
    // 在线音乐右键菜单：查看歌手/作者
    private final CustomMenuItem netMusicAuthorMenuItem = new CustomMenuItem(I18n.getText("authorMenuItem"));
    // 在线音乐右键菜单：查看专辑/电台
    private final CustomMenuItem netMusicAlbumMenuItem = new CustomMenuItem(I18n.getText("albumMenuItem"));
    // 在线音乐右键菜单：查看推荐电台
    private final CustomMenuItem netMusicRecRadioMenuItem = new CustomMenuItem(I18n.getText("recRadioMenuItem"));
    // 在线音乐右键菜单：查看相关 MV
    private final CustomMenuItem netMusicRelatedMvMenuItem = new CustomMenuItem(I18n.getText("relatedMvMenuItem"));
    // 在线音乐右键菜单：复制名称
    private final CustomMenuItem netMusicCopyNameMenuItem = new CustomMenuItem(I18n.getText("copyNameMenuItem"));
    // 在线音乐工具栏
    private final CustomToolBar netMusicToolBar = createSearchToolBar();
    // 在线音乐标题标签
    private final CustomLabel netMusicTitleLabel = new CustomLabel();
    // 歌曲数量面板
    private final CustomPanel netMusicCountPanel = new CustomPanel();
    // 歌曲数量标签
    private final CustomLabel netMusicCountLabel = new CustomLabel();
    // 在线音乐关键词面板
    private final KeywordsPanel netMusicKeywordsPanel = new KeywordsPanel();
    private final CustomScrollPane netMusicKeywordsPanelScrollPane = new CustomScrollPane(netMusicKeywordsPanel);
    // 在线音乐搜索建议面板
    private final CustomPanel netMusicSearchSuggestionPanel = new CustomPanel();
    // 在线音乐搜索建议面板 内部面板1
    private final CustomPanel netMusicSearchSuggestionInnerPanel1 = new CustomPanel();
    // 在线音乐搜索建议标签
    private final CustomLabel netMusicSearchSuggestionLabel = new CustomLabel(I18n.getText("searchSuggestion"));
    // 刷新搜索建议按钮
    private final CustomButton netMusicRefreshSearchSuggestionButton = new CustomButton(refreshIcon);
    // 在线音乐搜索建议面板 内部面板2
    private final CustomPanel netMusicSearchSuggestionInnerPanel2 = new CustomPanel();
    // 在线音乐热搜面板
    private final CustomPanel netMusicHotSearchPanel = new CustomPanel();
    // 在线音乐热搜面板 内部面板1
    private final CustomPanel netMusicHotSearchInnerPanel1 = new CustomPanel();
    // 在线音乐热搜标签
    private final CustomLabel netMusicHotSearchLabel = new CustomLabel(I18n.getText("hotSearch"));
    // 刷新热搜按钮
    private final CustomButton netMusicRefreshHotSearchButton = new CustomButton(refreshIcon);
    // 在线音乐热搜面板 内部面板2
    private final CustomPanel netMusicHotSearchInnerPanel2 = new CustomPanel();
    // 在线音乐搜索历史面板
    private final CustomPanel netMusicHistorySearchPanel = new CustomPanel();
    // 在线音乐搜索历史面板 内部面板1
    private final CustomPanel netMusicHistorySearchInnerPanel1 = new CustomPanel();
    // 在线音乐搜索历史标签
    private final CustomLabel netMusicHistorySearchLabel = new CustomLabel(I18n.getText("historySearch"));
    // 清空搜索历史按钮
    private final CustomButton netMusicClearHistorySearchButton = new CustomButton(clearHistorySearchIcon);
    // 在线音乐搜索历史面板 内部面板2
    public final CustomPanel netMusicHistorySearchInnerPanel2 = new CustomPanel();
    // 返回关键词面板按钮
    private final CustomButton netMusicBackwardButton = new CustomButton(backwardIcon);
    // 在线音乐搜索类型下拉框
    private final CustomComboBox<String> netMusicSourceComboBox = new CustomComboBox<>();
    private final CustomComboBox<String> netMusicSearchTypeComboBox = new CustomComboBox<>();
    private final CustomComboBox<String> netMusicSearchSubTypeComboBox = new CustomComboBox<>();
    // 在线音乐刷新按钮
    private final CustomButton netMusicRefreshButton = new CustomButton(refreshIcon);
    // 在线音乐分页
    private final PageControls netMusicPages = new PageControls();

    // 歌单列表
    private final CustomList<NetPlaylistInfo> netPlaylistList = new CustomList<>();
    private final CustomScrollPane netPlaylistScrollPane = new CustomScrollPane(netPlaylistList);
    private final DefaultListModel<NetPlaylistInfo> netPlaylistListModel = new DefaultListModel<>();
    // 作为歌单单独的 ListModel，与 netMusicListModel 在同一 CustomList 中切换
    private final DefaultListModel<NetMusicInfo> netMusicListForPlaylistModel = new DefaultListModel<>();
    // 歌单右键弹出菜单
    private final CustomPopupMenu netPlaylistPopupMenu = new CustomPopupMenu(THIS);
    // 歌单右键菜单：打开
    private final CustomMenuItem netPlaylistOpenMenuItem = new CustomMenuItem(I18n.getText("openMenuItem"));
    // 歌单右键菜单：播放全部
    private final CustomMenuItem netPlaylistPlayAllMenuItem = new CustomMenuItem(I18n.getText("playAllMenuItem"));
    // 歌单右键菜单：收藏
    private final CustomMenuItem netPlaylistCollectMenuItem = new CustomMenuItem(I18n.getText("collectMenuItem"));
    // 歌单右键菜单：查看评论
    private final CustomMenuItem netPlaylistCommentMenuItem = new CustomMenuItem(I18n.getText("commentMenuItem"));
    // 歌单右键菜单：查看相似歌单
    private final CustomMenuItem netPlaylistSimilarPlaylistMenuItem = new CustomMenuItem(I18n.getText("similarPlaylistMenuItem"));
    // 歌单右键菜单：查看创建者
    private final CustomMenuItem netPlaylistCreatorMenuItem = new CustomMenuItem(I18n.getText("playlistCreatorMenuItem"));
    // 歌单右键菜单：查看收藏者
    private final CustomMenuItem netPlaylistSubscriberMenuItem = new CustomMenuItem(I18n.getText("playlistSubscriberMenuItem"));
    // 歌单右键菜单：复制名称
    private final CustomMenuItem netPlaylistCopyNameMenuItem = new CustomMenuItem(I18n.getText("copyNameMenuItem"));
    // 在线歌单工具栏
    private final CustomToolBar netPlaylistToolBar = createSearchToolBar();
    // 歌单标题标签
    private final CustomLabel netPlaylistTitleLabel = new CustomLabel();
    // 返回歌单按钮
    private final CustomButton netPlaylistBackwardButton = new CustomButton(backwardIcon);
    // 歌单 id
    private final CustomCheckBox netPlaylistIdCheckBox = new CustomCheckBox(I18n.getText("playlistId"));
    // 歌单播放全部按钮
    private final CustomButton netPlaylistPlayAllButton = new CustomButton(I18n.getText("playAll"), playAllIcon);
    // 歌单刷新按钮
    private final CustomButton netPlaylistRefreshButton = new CustomButton(refreshIcon);
    // 歌单分页
    private final PageControls netPlaylistPages = new PageControls();
    // 歌单数量面板
    private final CustomPanel netPlaylistCountPanel = new CustomPanel();
    // 歌单源
    private final CustomComboBox<String> netPlaylistSourceComboBox = new CustomComboBox<>();
    // 歌单数量标签
    private final CustomLabel netPlaylistCountLabel = new CustomLabel();
    // 歌单关键词面板
    private final KeywordsPanel netPlaylistKeywordsPanel = new KeywordsPanel();
    private final CustomScrollPane netPlaylistKeywordsPanelScrollPane = new CustomScrollPane(netPlaylistKeywordsPanel);
    // 歌单搜索历史面板
    private final CustomPanel netPlaylistHistorySearchPanel = new CustomPanel();
    // 歌单搜索历史面板 内部面板1
    private final CustomPanel netPlaylistHistorySearchInnerPanel1 = new CustomPanel();
    // 歌单搜索历史标签
    private final CustomLabel netPlaylistHistorySearchLabel = new CustomLabel(I18n.getText("historySearch"));
    // 清空搜索历史按钮
    private final CustomButton netPlaylistClearHistorySearchButton = new CustomButton(clearHistorySearchIcon);
    // 歌单搜索历史面板 内部面板2
    public final CustomPanel netPlaylistHistorySearchInnerPanel2 = new CustomPanel();

    // 专辑列表
    private final CustomList<NetAlbumInfo> netAlbumList = new CustomList<>();
    private final CustomScrollPane netAlbumScrollPane = new CustomScrollPane(netAlbumList);
    private final DefaultListModel<NetAlbumInfo> netAlbumListModel = new DefaultListModel<>();
    // 作为专辑单独的 ListModel，与 netMusicListModel 在同一 CustomList 中切换
    private final DefaultListModel<NetMusicInfo> netMusicListForAlbumModel = new DefaultListModel<>();
    // 专辑右键弹出菜单
    private final CustomPopupMenu netAlbumPopupMenu = new CustomPopupMenu(THIS);
    // 专辑右键菜单：打开
    private final CustomMenuItem netAlbumOpenMenuItem = new CustomMenuItem(I18n.getText("openMenuItem"));
    // 专辑右键菜单：播放全部
    private final CustomMenuItem netAlbumPlayAllMenuItem = new CustomMenuItem(I18n.getText("playAllMenuItem"));
    // 专辑右键菜单：收藏
    private final CustomMenuItem netAlbumCollectMenuItem = new CustomMenuItem(I18n.getText("collectMenuItem"));
    // 专辑右键菜单：查看评论
    private final CustomMenuItem netAlbumCommentMenuItem = new CustomMenuItem(I18n.getText("commentMenuItem"));
    // 专辑右键菜单：查看歌手/作者
    private final CustomMenuItem netAlbumArtistMenuItem = new CustomMenuItem(I18n.getText("albumArtistMenuItem"));
    // 专辑右键菜单：查看相似专辑
    private final CustomMenuItem netAlbumSimilarMenuItem = new CustomMenuItem(I18n.getText("similarAlbumMenuItem"));
    // 专辑右键菜单：查看专辑照片
    private final CustomMenuItem netAlbumPhotosMenuItem = new CustomMenuItem(I18n.getText("albumPhotosMenuItem"));
    // 专辑右键菜单：复制名称
    private final CustomMenuItem netAlbumCopyNameMenuItem = new CustomMenuItem(I18n.getText("copyNameMenuItem"));
    // 在线专辑工具栏
    private final CustomToolBar netAlbumToolBar = createSearchToolBar();
    // 返回专辑按钮
    private final CustomButton netAlbumBackwardButton = new CustomButton(backwardIcon);
    // 专辑标题标签
    private final CustomLabel netAlbumTitleLabel = new CustomLabel();
    // 专辑播放全部按钮
    private final CustomButton netAlbumPlayAllButton = new CustomButton(I18n.getText("playAll"), playAllIcon);
    // 专辑刷新按钮
    private final CustomButton netAlbumRefreshButton = new CustomButton(refreshIcon);
    // 专辑分页
    private final PageControls netAlbumPages = new PageControls();
    // 专辑数量面板
    private final CustomPanel netAlbumCountPanel = new CustomPanel();
    // 专辑源
    private final CustomComboBox<String> netAlbumSourceComboBox = new CustomComboBox<>();
    // 专辑数量标签
    private final CustomLabel netAlbumCountLabel = new CustomLabel();
    // 专辑关键词面板
    private final KeywordsPanel netAlbumKeywordsPanel = new KeywordsPanel();
    private final CustomScrollPane netAlbumKeywordsPanelScrollPane = new CustomScrollPane(netAlbumKeywordsPanel);
    // 专辑搜索历史面板
    private final CustomPanel netAlbumHistorySearchPanel = new CustomPanel();
    // 专辑搜索历史面板 内部面板1
    private final CustomPanel netAlbumHistorySearchInnerPanel1 = new CustomPanel();
    // 专辑搜索历史标签
    private final CustomLabel netAlbumHistorySearchLabel = new CustomLabel(I18n.getText("historySearch"));
    // 清空搜索历史按钮
    private final CustomButton netAlbumClearHistorySearchButton = new CustomButton(clearHistorySearchIcon);
    // 专辑搜索历史面板 内部面板2
    public final CustomPanel netAlbumHistorySearchInnerPanel2 = new CustomPanel();
    // 当前专辑原歌曲
    private NetMusicInfo currAlbumMusicInfo;
    // 当前艺术家
    private NetArtistInfo currAlbumArtistInfo;
    // 当前相似专辑原专辑
    private NetAlbumInfo currAlbumAlbumInfo;
    // 当前专辑原用户
    private NetUserInfo currAlbumUserInfo;

    // 歌手列表
    private final CustomList<NetArtistInfo> netArtistList = new CustomList<>();
    private final CustomScrollPane netArtistScrollPane = new CustomScrollPane(netArtistList);
    private final DefaultListModel netArtistListModel = new DefaultListModel<>();
    // 作为歌手单独的 ListModel，与 netMusicListModel 在同一 CustomList 中切换
    private final DefaultListModel<NetMusicInfo> netMusicListForArtistModel = new DefaultListModel<>();
    // 歌手右键弹出菜单
    private final CustomPopupMenu netArtistPopupMenu = new CustomPopupMenu(THIS);
    // 歌手右键菜单：打开
    private final CustomMenuItem netArtistOpenMenuItem = new CustomMenuItem(I18n.getText("openMenuItem"));
    // 歌手右键菜单：播放全部
    private final CustomMenuItem netArtistPlayAllMenuItem = new CustomMenuItem(I18n.getText("playAllMenuItem"));
    // 歌手右键菜单：收藏
    private final CustomMenuItem netArtistCollectMenuItem = new CustomMenuItem(I18n.getText("collectMenuItem"));
    // 歌手右键菜单：查看歌手专辑
    private final CustomMenuItem netArtistBrowseAlbumMenuItem = new CustomMenuItem(I18n.getText("browseAlbumMenuItem"));
    // 歌手右键菜单：查看歌手 MV
    private final CustomMenuItem netArtistBrowseMvMenuItem = new CustomMenuItem(I18n.getText("browseMvMenuItem"));
    // 歌手右键菜单：查看相似歌手
    private final CustomMenuItem netArtistSimilarArtistMenuItem = new CustomMenuItem(I18n.getText("similarArtistMenuItem"));
    // 歌手右键菜单：查看歌手粉丝
    private final CustomMenuItem netArtistFansMenuItem = new CustomMenuItem(I18n.getText("artistFansMenuItem"));
    // 歌手右键菜单：查看歌手合作人
    private final CustomMenuItem netArtistBuddyMenuItem = new CustomMenuItem(I18n.getText("artistBuddyMenuItem"));
    // 歌手右键菜单：查看歌手电台
    private final CustomMenuItem netArtistRadiosMenuItem = new CustomMenuItem(I18n.getText("artistRadioMenuItem"));
    // 歌手右键菜单：查看歌手照片
    private final CustomMenuItem netArtistPhotosMenuItem = new CustomMenuItem(I18n.getText("artistPhotosMenuItem"));
    // 歌手右键菜单：复制名称
    private final CustomMenuItem netArtistCopyNameMenuItem = new CustomMenuItem(I18n.getText("copyNameMenuItem"));
    // 歌手工具栏
    private final CustomToolBar netArtistToolBar = createSearchToolBar();
    // 歌手标题标签
    private final CustomLabel netArtistTitleLabel = new CustomLabel();
    // 返回歌手按钮
    private final CustomButton netArtistBackwardButton = new CustomButton(backwardIcon);
    // 歌手播放全部按钮
    private final CustomButton netArtistPlayAllButton = new CustomButton(I18n.getText("playAll"), playAllIcon);
    // 歌手刷新按钮
    private final CustomButton netArtistRefreshButton = new CustomButton(refreshIcon);
    // 歌手分页
    private final PageControls netArtistPages = new PageControls();
    // 歌手数量面板
    private final CustomPanel netArtistCountPanel = new CustomPanel();
    // 歌手源
    private final CustomComboBox<String> netArtistSourceComboBox = new CustomComboBox<>();
    // 歌手数量标签
    private final CustomLabel netArtistCountLabel = new CustomLabel();
    // 歌手关键词面板
    private final KeywordsPanel netArtistKeywordsPanel = new KeywordsPanel();
    private final CustomScrollPane netArtistKeywordsPanelScrollPane = new CustomScrollPane(netArtistKeywordsPanel);
    // 歌手搜索历史面板
    private final CustomPanel netArtistHistorySearchPanel = new CustomPanel();
    // 歌手搜索历史面板 内部面板1
    private final CustomPanel netArtistHistorySearchInnerPanel1 = new CustomPanel();
    // 歌手搜索历史标签
    private final CustomLabel netArtistHistorySearchLabel = new CustomLabel(I18n.getText("historySearch"));
    // 清空搜索历史按钮
    private final CustomButton netArtistClearHistorySearchButton = new CustomButton(clearHistorySearchIcon);
    // 歌手搜索历史面板 内部面板2
    public final CustomPanel netArtistHistorySearchInnerPanel2 = new CustomPanel();

    // 电台列表
    private final CustomList<NetRadioInfo> netRadioList = new CustomList<>();
    private final CustomScrollPane netRadioScrollPane = new CustomScrollPane(netRadioList);
    private final DefaultListModel netRadioListModel = new DefaultListModel<>();
    // 作为电台单独的 ListModel，与 netMusicListModel 在同一 CustomList 中切换
    private final DefaultListModel<NetMusicInfo> netMusicListForRadioModel = new DefaultListModel<>();
    // 电台右键弹出菜单
    private final CustomPopupMenu netRadioPopupMenu = new CustomPopupMenu(THIS);
    // 电台右键菜单：打开
    private final CustomMenuItem netRadioOpenMenuItem = new CustomMenuItem(I18n.getText("openMenuItem"));
    // 电台右键菜单：播放全部
    private final CustomMenuItem netRadioPlayAllMenuItem = new CustomMenuItem(I18n.getText("playAllMenuItem"));
    // 电台右键菜单：收藏
    private final CustomMenuItem netRadioCollectMenuItem = new CustomMenuItem(I18n.getText("collectMenuItem"));
    // 电台右键菜单：查看评论
    private final CustomMenuItem netRadioCommentMenuItem = new CustomMenuItem(I18n.getText("commentMenuItem"));
    // 电台右键菜单：查看主播
    private final CustomMenuItem netRadioDjMenuItem = new CustomMenuItem(I18n.getText("radioDjMenuItem"));
    // 电台右键菜单：查看订阅者
    private final CustomMenuItem netRadioSubscriberMenuItem = new CustomMenuItem(I18n.getText("radioSubscriberMenuItem"));
    // 电台右键菜单：查看相似电台
    private final CustomMenuItem netRadioSimilarMenuItem = new CustomMenuItem(I18n.getText("similarRadioMenuItem"));
    // 电台右键菜单：查看电台演职员/CV
    private final CustomMenuItem netRadioArtistsMenuItem = new CustomMenuItem(I18n.getText("radioArtistsMenuItem"));
    // 电台右键菜单：查看电台照片
    private final CustomMenuItem netRadioPhotosMenuItem = new CustomMenuItem(I18n.getText("radioPhotosMenuItem"));
    // 电台右键菜单：查看电台海报
    private final CustomMenuItem netRadioPostersMenuItem = new CustomMenuItem(I18n.getText("radioPostersMenuItem"));
    // 电台右键菜单：复制名称
    private final CustomMenuItem netRadioCopyNameMenuItem = new CustomMenuItem(I18n.getText("copyNameMenuItem"));
    // 电台工具栏
    private final CustomToolBar netRadioToolBar = createSearchToolBar();
    // 电台标题标签
    private final CustomLabel netRadioTitleLabel = new CustomLabel();
    // 返回电台按钮
    private final CustomButton netRadioBackwardButton = new CustomButton(backwardIcon);
    // 电台排序类型下拉框
    private final CustomComboBox<String> netRadioSortTypeComboBox = new CustomComboBox<>();
    // 电台播放全部按钮
    private final CustomButton netRadioPlayAllButton = new CustomButton(I18n.getText("playAll"), playAllIcon);
    // 电台刷新按钮
    private final CustomButton netRadioRefreshButton = new CustomButton(refreshIcon);
    // 电台分页
    private final PageControls netRadioPages = new PageControls();
    // 电台数量面板
    private final CustomPanel netRadioCountPanel = new CustomPanel();
    // 电台源
    private final CustomComboBox<String> netRadioSourceComboBox = new CustomComboBox<>();
    // 电台数量标签
    private final CustomLabel netRadioCountLabel = new CustomLabel();
    // 电台关键词面板
    private final KeywordsPanel netRadioKeywordsPanel = new KeywordsPanel();
    private final CustomScrollPane netRadioKeywordsPanelScrollPane = new CustomScrollPane(netRadioKeywordsPanel);
    // 电台搜索历史面板
    private final CustomPanel netRadioHistorySearchPanel = new CustomPanel();
    // 电台搜索历史面板 内部面板1
    private final CustomPanel netRadioHistorySearchInnerPanel1 = new CustomPanel();
    // 电台搜索历史标签
    private final CustomLabel netRadioHistorySearchLabel = new CustomLabel(I18n.getText("historySearch"));
    // 清空搜索历史按钮
    private final CustomButton netRadioClearHistorySearchButton = new CustomButton(clearHistorySearchIcon);
    // 电台搜索历史面板 内部面板2
    public final CustomPanel netRadioHistorySearchInnerPanel2 = new CustomPanel();

    //  MV 列表
    private final CustomList<NetMvInfo> netMvList = new CustomList<>();
    private final CustomScrollPane netMvScrollPane = new CustomScrollPane(netMvList);
    private final DefaultListModel netMvListModel = new DefaultListModel<>();
    // MV 右键弹出菜单
    private final CustomPopupMenu netMvPopupMenu = new CustomPopupMenu(THIS);
    // MV 右键菜单：播放
    private final CustomMenuItem netMvPlayMenuItem = new CustomMenuItem(I18n.getText("playMenuItem"));
    // MV 右键菜单：收藏
    private final CustomMenuItem netMvCollectMenuItem = new CustomMenuItem(I18n.getText("collectMenuItem"));
    // MV 右键菜单：下载
    private final CustomMenuItem netMvDownloadMenuItem = new CustomMenuItem(I18n.getText("downloadMenuItem"));
    // MV 右键菜单：查看评论
    private final CustomMenuItem netMvCommentMenuItem = new CustomMenuItem(I18n.getText("commentMenuItem"));
    // MV 右键菜单：查看相似 MV
    private final CustomMenuItem netMvSimilarMvMenuItem = new CustomMenuItem(I18n.getText("similarMvMenuItem"));
    // MV 右键菜单：查看视频分集
    private final CustomMenuItem netMvVideoEpisodeMenuItem = new CustomMenuItem(I18n.getText("videoEpisodeMenuItem"));
    // MV 右键菜单：查看发布者
    private final CustomMenuItem netMvCreatorMenuItem = new CustomMenuItem(I18n.getText("mvCreatorMenuItem"));
    // MV 右键菜单：复制名称
    private final CustomMenuItem netMvCopyNameMenuItem = new CustomMenuItem(I18n.getText("copyNameMenuItem"));
    // MV 工具栏
    private final CustomToolBar netMvToolBar = createSearchToolBar();
    // MV 标题标签
    private final CustomLabel netMvTitleLabel = new CustomLabel();
    // MV 排序类型下拉框
    private final CustomComboBox<String> netMvSortTypeComboBox = new CustomComboBox<>();
    // MV 刷新按钮
    private final CustomButton netMvRefreshButton = new CustomButton(refreshIcon);
    // MV 分页
    private final PageControls netMvPages = new PageControls();
    // MV 数量面板
    private final CustomPanel netMvCountPanel = new CustomPanel();
    // MV 源
    private final CustomComboBox<String> netMvSourceComboBox = new CustomComboBox<>();
    //  MV 数量标签
    private final CustomLabel netMvCountLabel = new CustomLabel();
    // MV 关键词面板
    private final KeywordsPanel netMvKeywordsPanel = new KeywordsPanel();
    private final CustomScrollPane netMvKeywordsPanelScrollPane = new CustomScrollPane(netMvKeywordsPanel);
    // MV 搜索历史面板
    private final CustomPanel netMvHistorySearchPanel = new CustomPanel();
    // MV 搜索历史面板 内部面板1
    private final CustomPanel netMvHistorySearchInnerPanel1 = new CustomPanel();
    // MV 搜索历史标签
    private final CustomLabel netMvHistorySearchLabel = new CustomLabel(I18n.getText("historySearch"));
    // 清空搜索历史按钮
    private final CustomButton netMvClearHistorySearchButton = new CustomButton(clearHistorySearchIcon);
    // MV 搜索历史面板 内部面板2
    public final CustomPanel netMvHistorySearchInnerPanel2 = new CustomPanel();
    // 返回关键词面板按钮
    private final CustomButton netMvBackwardButton = new CustomButton(backwardIcon);
    // 当前艺术家
    private NetArtistInfo currMvArtistInfo;

    // 榜单列表
    private final CustomList<NetRankInfo> netRankList = new CustomList<>();
    private final CustomScrollPane netRankScrollPane = new CustomScrollPane(netRankList);
    private final DefaultListModel netRankListModel = new DefaultListModel<>();
    // 作为榜单单独的 ListModel，与 netMusicListModel 在同一 CustomList 中切换
    private final DefaultListModel<NetMusicInfo> netMusicListForRankModel = new DefaultListModel<>();
    // 榜单右键弹出菜单
    private final CustomPopupMenu netRankPopupMenu = new CustomPopupMenu(THIS);
    // 榜单右键菜单：打开
    private final CustomMenuItem netRankOpenMenuItem = new CustomMenuItem(I18n.getText("openMenuItem"));
    // 榜单右键菜单：播放全部
    private final CustomMenuItem netRankPlayAllMenuItem = new CustomMenuItem(I18n.getText("playAllMenuItem"));
    // 榜单右键菜单：收藏
    private final CustomMenuItem netRankCollectMenuItem = new CustomMenuItem(I18n.getText("collectMenuItem"));
    // 榜单右键菜单：查看评论
    private final CustomMenuItem netRankCommentMenuItem = new CustomMenuItem(I18n.getText("commentMenuItem"));
    // 榜单右键菜单：复制名称
    private final CustomMenuItem netRankCopyNameMenuItem = new CustomMenuItem(I18n.getText("copyNameMenuItem"));
    // 榜单工具栏
    private final CustomToolBar netRankToolBar = new CustomToolBar();
    // 返回榜单按钮
    private final CustomButton netRankBackwardButton = new CustomButton(backwardIcon);
    // 榜单播放全部按钮
    private final CustomButton netRankPlayAllButton = new CustomButton(I18n.getText("playAll"), playAllIcon);
    // 榜单刷新按钮
    private final CustomButton netRankRefreshButton = new CustomButton(refreshIcon);
    // 榜单分页
    private final PageControls netRankPages = new PageControls();
    // 榜单数量面板
    private final CustomPanel netRankCountPanel = new CustomPanel();
    // 榜单源
    private final CustomComboBox<String> netRankSourceComboBox = new CustomComboBox<>();
    // 榜单数量标签
    private final CustomLabel netRankCountLabel = new CustomLabel();

    // 用户列表
    private final CustomList<NetUserInfo> netUserList = new CustomList<>();
    private final CustomScrollPane netUserScrollPane = new CustomScrollPane(netUserList);
    private final DefaultListModel netUserListModel = new DefaultListModel<>();
    // 作为用户单独的 ListModel，与 netMusicListModel 在同一 CustomList 中切换
    private final DefaultListModel<NetMusicInfo> netMusicListForUserModel = new DefaultListModel<>();
    // 用户右键弹出菜单
    private final CustomPopupMenu netUserPopupMenu = new CustomPopupMenu(THIS);
    // 用户右键菜单：打开
    private final CustomMenuItem netUserOpenMenuItem = new CustomMenuItem(I18n.getText("openMenuItem"));
    // 用户右键菜单：播放全部
    private final CustomMenuItem netUserPlayAllMenuItem = new CustomMenuItem(I18n.getText("playAllMenuItem"));
    // 用户右键菜单：收藏
    private final CustomMenuItem netUserCollectMenuItem = new CustomMenuItem(I18n.getText("collectMenuItem"));
    // 用户右键菜单：查看用户歌单
    private final CustomMenuItem netUserPlaylistMenuItem = new CustomMenuItem(I18n.getText("userPlaylistMenuItem"));
    // 用户右键菜单：查看用户专辑
    private final CustomMenuItem netUserAlbumMenuItem = new CustomMenuItem(I18n.getText("userAlbumMenuItem"));
    // 用户右键菜单：查看用户电台
    private final CustomMenuItem netUserRadioMenuItem = new CustomMenuItem(I18n.getText("userRadioMenuItem"));
    // 用户右键菜单：查看用户视频
    private final CustomMenuItem netUserVideoMenuItem = new CustomMenuItem(I18n.getText("userVideoMenuItem"));
    // 用户右键菜单：查看用户关注
    private final CustomMenuItem netUserFollowMenuItem = new CustomMenuItem(I18n.getText("userFollowMenuItem"));
    // 用户右键菜单：查看用户粉丝
    private final CustomMenuItem netUserFanMenuItem = new CustomMenuItem(I18n.getText("userFanMenuItem"));
    // 用户右键菜单：复制名称
    private final CustomMenuItem netUserCopyNameMenuItem = new CustomMenuItem(I18n.getText("copyNameMenuItem"));
    // 用户工具栏
    private final CustomToolBar netUserToolBar = createSearchToolBar();
    // 用户标题标签
    private final CustomLabel netUserTitleLabel = new CustomLabel();
    // 用户听歌记录类型下拉框
    private final CustomComboBox<String> netUserRecordTypeComboBox = new CustomComboBox<>();
    private final DefaultComboBoxModel<String> recordTypeComboBoxModel = new LocalizedComboBoxModel<>();
    private final DefaultComboBoxModel<String> orderComboBoxModel = new LocalizedComboBoxModel<>();
    private final DefaultComboBoxModel<String> sortTypeComboBoxModel = new LocalizedComboBoxModel<>();
    // 返回用户按钮
    private final CustomButton netUserBackwardButton = new CustomButton(backwardIcon);
    private final CustomButton[] musicHallBackActions = {netMusicBackwardButton, netPlaylistBackwardButton,
            netAlbumBackwardButton, netArtistBackwardButton, netRadioBackwardButton, netMvBackwardButton, netUserBackwardButton};
    // 用户播放全部按钮
    private final CustomButton netUserPlayAllButton = new CustomButton(I18n.getText("playAll"), playAllIcon);
    // 用户刷新按钮
    private final CustomButton netUserRefreshButton = new CustomButton(refreshIcon);
    // 用户分页
    private final PageControls netUserPages = new PageControls();
    // 用户数量面板
    private final CustomPanel netUserCountPanel = new CustomPanel();
    // 用户源
    private final CustomComboBox<String> netUserSourceComboBox = new CustomComboBox<>();
    // 用户数量标签
    private final CustomLabel netUserCountLabel = new CustomLabel();
    // 用户关键词面板
    private final KeywordsPanel netUserKeywordsPanel = new KeywordsPanel();
    private final CustomScrollPane netUserKeywordsPanelScrollPane = new CustomScrollPane(netUserKeywordsPanel);
    // 用户搜索历史面板
    private final CustomPanel netUserHistorySearchPanel = new CustomPanel();
    // 用户搜索历史面板 内部面板1
    private final CustomPanel netUserHistorySearchInnerPanel1 = new CustomPanel();
    // 用户搜索历史标签
    private final CustomLabel netUserHistorySearchLabel = new CustomLabel(I18n.getText("historySearch"));
    // 清空搜索历史按钮
    private final CustomButton netUserClearHistorySearchButton = new CustomButton(clearHistorySearchIcon);
    // 用户搜索历史面板 内部面板2
    public final CustomPanel netUserHistorySearchInnerPanel2 = new CustomPanel();

    // 推荐歌单/专辑/歌手/电台列表
    private final CustomList<NetResource> itemRecommendList = new CustomList<>();
    private final CustomScrollPane itemRecommendScrollPane = new CustomScrollPane(itemRecommendList);
    // 作为推荐歌单单独的 ListModel，切换
    private final DefaultListModel<NetMusicInfo> netMusicListForPlaylistRecommendModel = new DefaultListModel<>();
    // 作为推荐专辑单独的 ListModel，切换
    private final DefaultListModel<NetMusicInfo> netMusicListForAlbumRecommendModel = new DefaultListModel<>();
    // 作为推荐歌手单独的 ListModel，切换
    private final DefaultListModel<NetMusicInfo> netMusicListForArtistRecommendModel = new DefaultListModel<>();
    // 作为推荐电台单独的 ListModel，切换
    private final DefaultListModel<NetMusicInfo> netMusicListForRadioRecommendModel = new DefaultListModel<>();
    // 推荐单曲 ListModel
    private final DefaultListModel<NetMusicInfo> netMusicRecommendListModel = new DefaultListModel<>();
    // 推荐工具栏
    private final WrappingToolBar recommendToolBar = new WrappingToolBar();
    // 推荐歌单按钮
    private final NavigationButton playlistRecommendButton = createNavigationButton(I18n.getText("playlistRecommend"), "discover.playlists", true);
    // 精品歌单按钮
    private final NavigationButton highQualityPlaylistButton = createNavigationButton(I18n.getText("highQualityPlaylist"), "discover.premium", true);
    // 飙升歌曲按钮
    private final NavigationButton hotMusicButton = createNavigationButton(I18n.getText("hotMusic"), "discover.trending", true);
    // 推荐单曲按钮
    private final NavigationButton newMusicButton = createNavigationButton(I18n.getText("newMusic"), "discover.newTracks", true);
    // 新碟上架按钮
    private final NavigationButton newAlbumRecommendButton = createNavigationButton(I18n.getText("newAlbum"), "discover.newAlbums", true);
    // 歌手排行按钮
    private final NavigationButton artistListRecommendButton = createNavigationButton(I18n.getText("artistList"), "discover.artists", true);
    // 新晋电台按钮
    private final NavigationButton newRadioRecommendButton = createNavigationButton(I18n.getText("newRadio"), "discover.newRadio", true);
    // 热门电台按钮
    private final NavigationButton hotRadioRecommendButton = createNavigationButton(I18n.getText("hotRadio"), "discover.hotRadio", true);
    // 推荐节目按钮
    private final NavigationButton programRecommendButton = createNavigationButton(I18n.getText("programRecommend"), "media.podcast", true);
    // 推荐 MV 按钮
    private final NavigationButton mvRecommendButton = createNavigationButton(I18n.getText("mvRecommend"), "discover.videos", true);
    // 推荐数量面板
    private final CustomPanel recommendCountPanel = new CustomPanel();
    // 推荐源
    private final CustomComboBox<String> netRecommendSourceComboBox = new CustomComboBox<>();
    // 推荐排序
    private final CustomComboBox<String> netRecommendSortTypeComboBox = new CustomComboBox<>();
    // 推荐数量标签
    private final CustomLabel recommendCountLabel = new CustomLabel();
    // 推荐歌单/专辑/歌手/电台音乐工具栏
    private final CustomToolBar musicRecommendToolBar = new CustomToolBar();
    // 返回推荐歌单/专辑/歌手/电台按钮
    private final CustomButton recommendBackwardButton = new CustomButton(backwardIcon);
    // 推荐歌单标签下拉框
    private final CustomComboBox<String> netRecommendTagComboBox = new CustomComboBox<>();
    // 推荐播放全部按钮
    private final CustomButton netRecommendPlayAllButton = new CustomButton(I18n.getText("playAll"), playAllIcon);
    // 推荐刷新按钮
    private final CustomButton netRecommendRefreshButton = new CustomButton(refreshIcon);
    // 推荐分页
    private final PageControls netRecommendPages = new PageControls();

    // 下载列表
    private final DefaultListModel<Task> downloadListModel = new DefaultListModel<>();
    private final DownloadList downloadList = new DownloadList(downloadListModel);
    private final CustomComboBox<String> taskFilter = new CustomComboBox<>();
    private final CustomScrollPane downloadListScrollPane = new CustomScrollPane(downloadList);
    // 下载列表表头
    private ListHeader downloadHeaderPanel;
    private final CustomLabel downloadIconHeaderLabel = new CustomLabel();
    private final CustomLabel downloadNameHeaderLabel = new CustomLabel(I18n.getText("nameHeader"));
    private final CustomLabel downloadTypeHeaderLabel = new CustomLabel(I18n.getText("typeHeader"));
    private final CustomLabel downloadSizeHeaderLabel = new CustomLabel(I18n.getText("sizeHeader"));
    private final CustomLabel downloadProgressHeaderLabel = new CustomLabel(I18n.getText("progressHeader"));
    private final CustomLabel downloadPercentHeaderLabel = new CustomLabel(I18n.getText("percentHeader"));
    private final CustomLabel downloadStatusHeaderLabel = new CustomLabel(I18n.getText("statusHeader"));
    // 下载右键弹出菜单
    private final CustomPopupMenu downloadPopupMenu = new CustomPopupMenu(THIS);
    // 下载右键菜单：播放
    private final CustomMenuItem downloadPlayMenuItem = new CustomMenuItem(I18n.getText("playMenuItem"));
    // 下载右键菜单：下一首播放
    private final CustomMenuItem downloadNextPlayMenuItem = new CustomMenuItem(I18n.getText("nextPlayMenuItem"));
    // 下载右键菜单：打开文件所在位置
    private final CustomMenuItem downloadLocateFileMenuItem = new CustomMenuItem(I18n.getText("locateFileMenuItem"));
    // 下载右键菜单：编辑歌曲信息
    private final CustomMenuItem downloadEditInfoMenuItem = new CustomMenuItem(I18n.getText("editInfoMenuItem"));
    // 下载右键菜单：取消任务
    private final CustomMenuItem cancelTaskMenuItem = new CustomMenuItem(I18n.getText("cancelTaskMenuItem"));
    // 下载右键菜单：重新开始
    private final CustomMenuItem restartTaskMenuItem = new CustomMenuItem(I18n.getText("restartTaskMenuItem"));
    // 下载右键菜单：删除任务
    private final CustomMenuItem removeTaskMenuItem = new CustomMenuItem(I18n.getText("removeTaskMenuItem"));
    // 下载工具栏
    private final CustomToolBar downloadToolBar = new CustomToolBar();
    // 重新开始选中任务按钮
    private final CustomButton restartSelectedTasksButton = new CustomButton(restartTaskMenuItemIcon);
    // 取消选中任务按钮
    private final CustomButton cancelSelectedTasksButton = new CustomButton(cancelTaskMenuItemIcon);
    // 删除选中任务按钮
    private final CustomButton removeSelectedTasksButton = new CustomButton(removeMenuItemIcon);
    // 重新开始全部任务按钮
    private final CustomButton restartAllTasksButton = new CustomButton(restartAllTasksIcon);
    // 取消全部任务按钮
    private final CustomButton cancelAllTasksButton = new CustomButton(cancelAllTasksIcon);
    // 删除全部任务按钮
    private final CustomButton removeAllTasksButton = new CustomButton(removeAllTasksIcon);
    // 下载任务数量标签
    private final CustomLabel taskCountLabel = CustomLabel.formatted("totalMsg", 0);

    // 播放队列
    private final CustomList<MusicResource> playQueue = new CustomList<>();
    private boolean compactLists;
    private final CustomScrollPane playQueueScrollPane = new CustomScrollPane(playQueue);
    // 播放队列 ListModel
    private final DefaultListModel<MusicResource> playQueueModel = new DefaultListModel<>();
    // 播放队列表头
    private ListHeader playQueueHeaderPanel;
    private final CustomLabel playQueueSourceHeaderLabel = new CustomLabel(I18n.getText("sourceHeader"));
    private final CustomLabel playQueueNameHeaderLabel = new CustomLabel(I18n.getText("nameHeader"));
    private final CustomLabel playQueueArtistHeaderLabel = new CustomLabel(I18n.getText("artistHeader"));
    private final CustomLabel playQueueAlbumHeaderLabel = new CustomLabel(I18n.getText("albumHeader"));
    private final CustomLabel playQueueDurationHeaderLabel = new CustomLabel(I18n.getText("durationHeader"));
    // 播放队列右键弹出菜单
    private final CustomPopupMenu playQueuePopupMenu = new CustomPopupMenu(THIS);
    // 播放队列右键菜单：播放
    private final CustomMenuItem playQueuePlayMenuItem = new CustomMenuItem(I18n.getText("playMenuItem"));
    // 播放队列右键菜单：下一首播放
    private final CustomMenuItem playQueueNextPlayMenuItem = new CustomMenuItem(I18n.getText("nextPlayMenuItem"));
    // 播放队列右键菜单：播放 MV
    private final CustomMenuItem playQueuePlayMvMenuItem = new CustomMenuItem(I18n.getText("playMvMenuItem"));
    // 播放队列右键菜单：收藏
    private final CustomMenuItem playQueueCollectMenuItem = new CustomMenuItem(I18n.getText("collectMenuItem"));
    // 播放队列右键菜单：下载
    private final CustomMenuItem playQueueDownloadMenuItem = new CustomMenuItem(I18n.getText("downloadMenuItem"));
    // 播放队列右键菜单：查看评论
    private final CustomMenuItem playQueueCommentMenuItem = new CustomMenuItem(I18n.getText("commentMenuItem"));
    // 播放队列右键菜单：查看乐谱
    private final CustomMenuItem playQueueSheetMenuItem = new CustomMenuItem(I18n.getText("sheetMenuItem"));
    // 播放队列右键菜单：搜索这首歌曲
    private final CustomMenuItem playQueueSearchSongMenuItem = new CustomMenuItem(I18n.getText("searchSongMenuItem"));
    // 播放队列右键菜单：查看相似歌曲
    private final CustomMenuItem playQueueSimilarSongMenuItem = new CustomMenuItem(I18n.getText("similarSongMenuItem"));
    // 播放队列右键菜单：查看相关歌单
    private final CustomMenuItem playQueueRelatedPlaylistMenuItem = new CustomMenuItem(I18n.getText("relatedPlaylistMenuItem"));
    // 播放队列右键菜单：查看歌手/作者
    private final CustomMenuItem playQueueAuthorMenuItem = new CustomMenuItem(I18n.getText("authorMenuItem"));
    // 播放队列右键菜单：查看专辑/电台
    private final CustomMenuItem playQueueAlbumMenuItem = new CustomMenuItem(I18n.getText("albumMenuItem"));
    // 播放队列右键菜单：查看推荐电台
    private final CustomMenuItem playQueueRecRadioMenuItem = new CustomMenuItem(I18n.getText("recRadioMenuItem"));
    // 播放队列右键菜单：查看相关 MV
    private final CustomMenuItem playQueueRelatedMvMenuItem = new CustomMenuItem(I18n.getText("relatedMvMenuItem"));
    // 播放队列右键菜单：复制名称
    private final CustomMenuItem playQueueCopyNameMenuItem = new CustomMenuItem(I18n.getText("copyNameMenuItem"));
    // 播放队列右键菜单：打开文件所在位置
    private final CustomMenuItem playQueueLocateFileMenuItem = new CustomMenuItem(I18n.getText("locateFileMenuItem"));
    // 播放队列右键菜单：编辑歌曲信息
    private final CustomMenuItem playQueueEditInfoMenuItem = new CustomMenuItem(I18n.getText("editInfoMenuItem"));
    // 播放队列右键菜单：删除
    private final CustomMenuItem playQueueRemoveMenuItem = new CustomMenuItem(I18n.getText("removeMenuItem"));
    // 播放队列工具栏
    private final CustomToolBar playQueueToolBar = new CustomToolBar();
    // 删除选中歌曲按钮
    private final CustomButton playQueueRemoveToolButton = new CustomButton(removeIcon);
    // 清空播放队列按钮
    private final CustomButton playQueueClearToolButton = new CustomButton(clearIcon);
    // 去重按钮
    private final CustomButton playQueueDuplicateToolButton = new CustomButton(duplicateIcon);
    // 倒序按钮
    private final CustomButton playQueueReverseToolButton = new CustomButton(reverseIcon);
    // 歌曲数量标签
    private final CustomButton locatePlayingButton = new CustomButton(ThemeIcon.load("action.findTrack", 19));
    private final Timer queueSummaryTimer = new Timer(100, e -> updateQueueSummary());
    private final CustomLabel playQueueCountLabel = CustomLabel.formatted("totalMsg", 0);

    // 描述面板弹出菜单
    private ResourcePage detailMenuPage;
    private final CustomPopupMenu descriptionPanelPopupMenu = new CustomPopupMenu(THIS) {
        @Override
        public void show(Component invoker, int x, int y) {
            ResourcePage page = (ResourcePage) SwingUtilities.getAncestorOfClass(ResourcePage.class, invoker);
            if (page == null || page.resource() == null) return;
            detailMenuPage = page;
            saveDescCoverImgMenuItem.setEnabled(page.original() != null);
            saveDescBgImgMenuItem.setVisible(page.background() != null);
            copyDescNameMenuItem.setEnabled(!page.name().isEmpty());
            copyDescTagMenuItem.setVisible(!page.tags().isEmpty());
            copyDescMenuItem.setEnabled(!page.description().isEmpty());
            super.show(invoker, x, y);
        }
    };
    private final CustomMenuItem saveDescCoverImgMenuItem = new CustomMenuItem(I18n.getText("saveDescCover"));
    private final CustomMenuItem saveDescBgImgMenuItem = new CustomMenuItem(I18n.getText("saveDescBg"));
    private final CustomMenuItem copyDescNameMenuItem = new CustomMenuItem(I18n.getText("copyDescName"));
    private final CustomMenuItem copyDescTagMenuItem = new CustomMenuItem(I18n.getText("copyDescTag"));
    private final CustomMenuItem copyDescMenuItem = new CustomMenuItem(I18n.getText("copyDesc"));
    // 描述部分收藏按钮
    private final CustomButton playlistDescriptionCollectionButton = new CustomButton();
    private final CustomButton albumDescriptionCollectionButton = new CustomButton();
    private final CustomButton artistDescriptionCollectionButton = new CustomButton();
    private final CustomButton radioDescriptionCollectionButton = new CustomButton();
    private final CustomButton rankDescriptionCollectionButton = new CustomButton();
    private final CustomButton userDescriptionCollectionButton = new CustomButton();
    private final CustomButton recommendItemDescriptionCollectionButton = new CustomButton();
    private final CustomButton collectionItemDescriptionCollectionButton = new CustomButton();

    // 全局 Panel
    public final GlobalPanel globalPanel = new GlobalPanel(new BackgroundBorderLayout());
    // 底栏的中心播放组和右侧歌词工具
    private final CustomPanel controlPanel = new CustomPanel();
    private final CustomBox playbackCardBox = CustomBox.createHorizontalBox();
    private final CustomPanel lyricToolsPanel = new CustomPanel(new HDFlowLayout(FlowLayout.TRAILING, 4, 0));
    private final CustomButton playbackMoreButton = new CustomButton();
    private final CustomPanel playbackVolumeSlot = new CustomPanel(new BorderLayout());
    // 圆角底栏和它上方的悬停辅助工具
    private final FloatingPlaybackBar controlBox = new FloatingPlaybackBar(globalPanel, this::updatePlaybackClearance);
    private final PlaybackActionsPanel playbackToolsPanel = new PlaybackActionsPanel(controlBox);

    // 左部工具条和歌曲列表盒子
    private final CustomBox leftBox = createNavigationColumn();
    private final CustomBox netLeftBox = new CustomBox(BoxLayout.Y_AXIS);
    private final CustomBox netPlaylistLeftBox = new CustomBox(BoxLayout.Y_AXIS);
    private final CustomBox netAlbumLeftBox = new CustomBox(BoxLayout.Y_AXIS);
    private final CustomBox netArtistLeftBox = new CustomBox(BoxLayout.Y_AXIS);
    private final CustomBox netRadioLeftBox = new CustomBox(BoxLayout.Y_AXIS);
    private final CustomBox netMvLeftBox = new CustomBox(BoxLayout.Y_AXIS);
    private final CustomBox netRankLeftBox = new CustomBox(BoxLayout.Y_AXIS);
    private final CustomBox netUserLeftBox = new CustomBox(BoxLayout.Y_AXIS);
    private final CustomBox recommendLeftBox = createNavigationColumn();
    private final CustomBox collectionLeftBox = new CustomBox(BoxLayout.Y_AXIS);
    private final CustomBox downloadLeftBox = new CustomBox(BoxLayout.Y_AXIS);
    private final CustomBox playQueueLeftBox = new CustomBox(BoxLayout.Y_AXIS);
    // 左部收藏列表盒子
    private final CustomBox musicCollectionLeftBox = new CustomBox(BoxLayout.Y_AXIS);
    private final CustomBox playlistCollectionLeftBox = new CustomBox(BoxLayout.Y_AXIS);
    private final CustomBox albumCollectionLeftBox = new CustomBox(BoxLayout.Y_AXIS);
    private final CustomBox artistCollectionLeftBox = new CustomBox(BoxLayout.Y_AXIS);
    private final CustomBox radioCollectionLeftBox = new CustomBox(BoxLayout.Y_AXIS);
    private final CustomBox mvCollectionLeftBox = new CustomBox(BoxLayout.Y_AXIS);
    private final CustomBox rankCollectionLeftBox = new CustomBox(BoxLayout.Y_AXIS);
    private final CustomBox userCollectionLeftBox = new CustomBox(BoxLayout.Y_AXIS);
    // 将频谱与时间条对齐，整组随播放控件移动
    private final CustomPanel progressBox = new CustomPanel(new GridBagLayout());
    // 普通播放器的封面区和歌词区，Folia 使用主窗口背景层
    private final PlaybackMetadata playbackMetadata = new PlaybackMetadata(songNameLabel, artistLabel, albumLabel);
    private final CustomPanel playbackControlsSlot = new CustomPanel();
    private final PlaybackSidebar playbackSidebar = new PlaybackSidebar(albumImageLabel, playbackMetadata, playbackStatusLabel,
            collectButton, playbackMoreButton, spectrumPanel, playbackControlsSlot, controlBox::getSidebarHeight);
    private final PlaybackPage lyricViewPanel = new PlaybackPage(playbackSidebar, lyricScrollPane);
    // 列表盒子(除搜索工具框，下面所有部分)
    private final ResourcePage playlistListBox = new ResourcePage();
    private final ResourcePage albumListBox = new ResourcePage();
    private final ResourcePage artistListBox = new ResourcePage();
    private final ResourcePage radioListBox = new ResourcePage();
    private final ResourcePage rankListBox = new ResourcePage();
    private final ResourcePage userListBox = new ResourcePage();
    private final ResourcePage recommendItemListBox = new ResourcePage();
    private final ResourcePage collectionItemListBox = new ResourcePage();
    // 列表和数量标签盒子
    private final CustomBox playlistListCountBox = new CustomBox(BoxLayout.Y_AXIS);
    private final CustomBox albumListCountBox = new CustomBox(BoxLayout.Y_AXIS);
    private final CustomBox artistListCountBox = new CustomBox(BoxLayout.Y_AXIS);
    private final CustomBox radioListCountBox = new CustomBox(BoxLayout.Y_AXIS);
    private final CustomBox rankListCountBox = new CustomBox(BoxLayout.Y_AXIS);
    private final CustomBox userListCountBox = new CustomBox(BoxLayout.Y_AXIS);
    private final CustomBox recommendItemListCountBox = new CustomBox(BoxLayout.Y_AXIS);
    private final CustomBox collectionItemListCountBox = new CustomBox(BoxLayout.Y_AXIS);

    // 评论盒子
    private final CustomBox netCommentBox = new CustomBox(BoxLayout.Y_AXIS);
    // 评论列表
    private final CustomList<NetCommentInfo> netCommentList = new CustomList<>();
    private final CustomScrollPane netCommentScrollPane = new CustomScrollPane(netCommentList);
    private final DefaultListModel<NetCommentInfo> netCommentListModel = new DefaultListModel<>();
    // 评论右键弹出菜单
    private final CustomPopupMenu netCommentPopupMenu = new CustomPopupMenu(THIS);
    // 评论右键菜单：复制评论
    private final CustomMenuItem netCommentCopyMenuItem = new CustomMenuItem(I18n.getText("commentCopy"));
    // 评论右键菜单：导出用户头像
    private final CustomMenuItem netCommentSaveProfileMenuItem = new CustomMenuItem(I18n.getText("saveProfile"));
    // 评论右键菜单：查看用户
    private final CustomMenuItem netCommentUserMenuItem = new CustomMenuItem(I18n.getText("commentUser"));
    // 评论右键菜单：查看用户歌单
    private final CustomMenuItem netCommentPlaylistMenuItem = new CustomMenuItem(I18n.getText("commentPlaylist"));
    // 评论右键菜单：查看用户专辑
    private final CustomMenuItem netCommentAlbumMenuItem = new CustomMenuItem(I18n.getText("commentAlbum"));
    // 评论工具栏
    private final CustomToolBar netCommentToolBar = new CustomToolBar();
    // 评论返回按钮
    private final CustomButton netCommentBackwardButton = new CustomButton(backwardIcon);
    // 评论标题标签
    private final CustomLabel netCommentTitleLabel = new CustomLabel();
    // 评论类型下拉框
    private final CustomComboBox<String> netCommentTypeComboBox = new CustomComboBox<>();
    // 评论刷新按钮
    private final CustomButton netCommentRefreshButton = new CustomButton(refreshIcon);
    // 评论分页
    private final PageControls netCommentPages = new PageControls();
    // 评论数量面板
    private final CustomPanel netCommentCountPanel = new CustomPanel();
    // 评论数量标签
    private final CustomLabel netCommentCountLabel = new CustomLabel();
    // 当前显示评论的对象信息
    private NetResource currCommentResource;

    // 乐谱盒子
    private final CustomBox netSheetBox = new CustomBox(BoxLayout.Y_AXIS);
    // 乐谱列表
    private final CustomList<NetSheetInfo> netSheetList = new CustomList<>();
    private final CustomScrollPane netSheetScrollPane = new CustomScrollPane(netSheetList);
    private final DefaultListModel<NetSheetInfo> netSheetListModel = new DefaultListModel<>();
    // 乐谱右键弹出菜单
    private final CustomPopupMenu netSheetPopupMenu = new CustomPopupMenu(THIS);
    // 乐谱右键菜单：查看乐谱
    private final CustomMenuItem netSheetBrowseMenuItem = new CustomMenuItem(I18n.getText("sheetBrowse"));
    // 乐谱右键菜单：复制名称
    private final CustomMenuItem netSheetCopyNameMenuItem = new CustomMenuItem(I18n.getText("sheetCopy"));
    // 乐谱工具栏
    private final CustomToolBar netSheetToolBar = new CustomToolBar();
    // 乐谱返回按钮
    private final CustomButton netSheetBackwardButton = new CustomButton(backwardIcon);
    // 乐谱标题标签
    private final CustomLabel netSheetTitleLabel = new CustomLabel();
    //    // 乐谱类型下拉框
//    private CustomComboBox<String> netSheetTypeComboBox = new CustomComboBox<>();
    // 乐谱刷新按钮
    private final CustomButton netSheetRefreshButton = new CustomButton(refreshIcon);
    // 乐谱分页
    private final PageControls netSheetPages = new PageControls();
    // 乐谱数量面板
    private final CustomPanel netSheetCountPanel = new CustomPanel();
    // 乐谱数量标签
    private final CustomLabel netSheetCountLabel = new CustomLabel();
    // 当前显示乐谱的歌曲信息
    private NetMusicInfo currSheetMusicInfo;

    // 收藏打开事件
    private Runnable openCollectionItemAction;
    // 推荐打开事件
    private Runnable openRecommendItemAction;

    // 当前相似歌曲原歌曲
    private NetMusicInfo currMusicMusicInfo;
    // 当前相关歌单原歌曲
    private NetMusicInfo currPlaylistMusicInfo;
    // 当前相关 MV 原歌曲
    private NetMusicInfo currMvMusicInfo;
    // 当前相似歌单原歌单
    private NetPlaylistInfo currPlaylistPlaylistInfo;
    // 当前歌单原评论
    private NetCommentInfo currPlaylistCommentInfo;
    // 当前歌单原用户
    private NetUserInfo currPlaylistUserInfo;
    // 当前电台原歌曲
    private NetMusicInfo currRadioMusicInfo;
    // 当前推荐电台原歌曲
    private NetMusicInfo currRecRadioMusicInfo;
    // 当前电台原用户
    private NetUserInfo currRadioUserInfo;
    // 当前专辑原评论
    private NetCommentInfo currAlbumCommentInfo;
    // 当前相似 MV 原 MV
    private NetMvInfo currMvMvInfo;
    // 当前分集原 MV
    private NetMvInfo currEpisodesMvInfo;
    // 当前视频原用户
    private NetUserInfo currMvUserInfo;
    // 当前歌手原歌曲
    private NetMusicInfo currArtistMusicInfo;
    // 当前歌手原专辑
    private NetAlbumInfo currArtistAlbumInfo;
    // 当前相似歌手原歌手
    private NetArtistInfo currArtistArtistInfo;
    // 当前合作人原歌手
    private NetArtistInfo currBuddyArtistInfo;
    // 当前电台原歌手
    private NetArtistInfo currRadioArtistInfo;
    // 当前相似电台原电台
    private NetRadioInfo currRadioRadioInfo;
    // 当前歌手原 MV
    private NetMvInfo currArtistMvInfo;
    // 当前 CV 原电台
    private NetRadioInfo currCVRadioInfo;
    // 当前演职员原电台
    private NetRadioInfo currArtistRadioInfo;
    // 当前关注用户原用户
    private NetUserInfo currFollowUserUserInfo;
    // 当前粉丝用户原用户
    private NetUserInfo currFanUserUserInfo;
    // 当前用户(作者)原歌曲
    private NetMusicInfo currAuthorMusicInfo;
    // 当前用户(作者)原专辑
    private NetAlbumInfo currAuthorAlbumInfo;
    // 当前用户(创建者)原歌单
    private NetPlaylistInfo currUserPlaylistInfo;
    // 当前用户(收藏者)原歌单
    private NetPlaylistInfo currSubscriberPlaylistInfo;
    // 当前用户(粉丝)原歌手
    private NetArtistInfo currUserArtistInfo;
    // 当前用户(发布者)原 MV
    private NetMvInfo currUserMvInfo;
    // 当前用户(主播)原电台
    private NetRadioInfo currUserRadioInfo;
    // 当前用户(订阅者)原电台
    private NetRadioInfo currSubscriberRadioInfo;
    // 当前用户原评论
    private NetCommentInfo currUserCommentInfo;

    // 格言
    private String motto;
    // 格言弹出菜单
    private final CustomPopupMenu mottoPopupMenu = new CustomPopupMenu(THIS);
    // 格言右键菜单：复制格言
    private final CustomMenuItem copyMottoMenuItem = new CustomMenuItem(I18n.getText("copyMotto"));
    // 格言右键菜单：下一条格言
    private final CustomMenuItem nextMottoMenuItem = new CustomMenuItem(I18n.getText("nextMotto"));

    // loading 面板
    private final LoadingPanel loading = new LoadingPanel();
    private int loadingTasks;

    // 托盘
    private final CustomPopupMenu trayPopupMenu = new CustomPopupMenu(THIS);
    private final CustomMenuItem openMainFrameMenuItem = new CustomMenuItem(I18n.getText("openMainFrame"));
    private final CustomMenuItem exitMenuItem = new CustomMenuItem(I18n.getText("exit") + I18n.getText("title"));

    private final WindowsAnimationTimer animationTimerResolution = new WindowsAnimationTimer(this);

    // 频谱动画
    private Timer spectrumTimer;
    // 歌词动画
    private Timer lyricTimer;
    private LyricNavigation lyricNavigation;
    // 切换面板动画
    private ComponentChangeFadingAnimation componentChangeFadingAnimation;
    private boolean playbackPageTogglePending;
    // 搜索建议动画
    private Timer searchSuggestionTimer;
    // 热搜处理状态
    private boolean hotSearchProcessing;

    private int row;

    // 执行多个动画的线程池，是使用多个 Timer 造成卡顿的替代方案！
    private final ExecutorService spectrumExecutor = Executors.newSingleThreadExecutor();
    private final ExecutorService playExecutor = Executors.newSingleThreadExecutor();
    private final TrackPreloader preloader;
    private volatile GstMediaSession fadingTrack;
    public final BackgroundManager backgrounds;

    // 其他需要多线程的操作提交给该线程池
    private final ExecutorService globalExecutor = Executors.newFixedThreadPool(5);
    private final SearchController hallSearch = new SearchController(globalExecutor, this::getSelectedTab, busy -> {
        musicHallSearchButton.setCursor(Cursor.getPredefinedCursor(busy ? Cursor.WAIT_CURSOR : Cursor.HAND_CURSOR));
        if (busy) startLoading();
        else stopLoading();
    }, failure -> UiErrors.handleResourceException(failure, this));

    private final MusicHallPage hallPage;
    private final RecommendationPage recommendationPage;

    // 桌面歌词对话框
    public final DesktopLyricDialog desktopLyricDialog;
    // MV 播放对话框
    private VideoDialog videoDialog;
    // 迷你窗口
    public MiniDialog miniDialog;
    // 迷你窗口坐标
    public int miniX;
    public int miniY;
    // 速率对话框
    private SpeedDialog speedDialog;
    // 图片预览对话框
    private ImageViewDialog imageViewDialog;
    // 是否仅显示自定义主题
    public boolean customOnly;

    // 当前弹出的菜单
    private JPopupMenu currPopup;

    @Override
    public void popupVisibilityChanged(JPopupMenu popup, boolean visible) {
        if (visible) currPopup = popup;
        else if (popup == currPopup) currPopup = null;
    }

    @Override
    public BufferedImage dialogBackground() {
        return backgrounds.dialogImage();
    }

    @Override
    public void dialogVisibilityChanged(AbstractShadowDialog<?> dialog, boolean visible) {
        if (!visible) currDialogs.remove(dialog);
        else if (!currDialogs.contains(dialog)) currDialogs.add(dialog);
    }

    // 当前弹出的对话框
    private final List<AbstractShadowDialog<?>> currDialogs = new ArrayList<>();

    // 当前窗口坐标
    public int x;
    public int y;

    // 更新格言
    private void updateMotto() {
        globalExecutor.execute(() -> {
            try {
                String quote = recommendations.getMotto();
                if (quote == null || quote.trim().isEmpty()) return;
                SwingUtilities.invokeLater(() -> {
                    motto = quote;
                    if (player.isEmpty()) updatePlaybackCard();
                });
            } catch (Exception e) {
                LogUtil.error("刷新一言", e);
            }
        });
    }

    // 初始化 Popup
    private void initPopup() {
        ToolTipManager toolTips = ToolTipManager.sharedInstance();
        toolTips.setInitialDelay(250);
        toolTips.setReshowDelay(250);

        PopupFactory.setSharedInstance(new CustomPopupFactory());
    }

    private void initUI() {
        // 主界面
        setTitle(I18n.getText("title"));
        setIconImage(titleIcon.getImage());
        setUndecorated(true);
        // 窗口关闭事件
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                closeButton.doClick();
            }
        });
        // 窗口焦点事件：调整桌面歌词的显示
        addWindowFocusListener(new WindowAdapter() {
            @Override
            public void windowGainedFocus(WindowEvent e) {
                // 清除由于失去焦点未出队的按键，避免快捷键失效
                shortcuts.clearPressed();
                if (windowState == WindowState.MAXIMIZED) desktopLyricDialog.setVisible(false);
                if (nextLyric != NextLyric.BAD_FORMAT) lyricList.updateActiveIndex();
            }

            @Override
            public void windowLostFocus(WindowEvent e) {
                if (windowState == WindowState.MAXIMIZED && (speedDialog == null || !speedDialog.isShowing()))
                    desktopLyricDialog.setVisible(showDesktopLyric);
            }
        });
        // 窗口圆角前置调用
        setDefaultLookAndFeelDecorated(true);
        // 窗口透明(存在性能问题，别用)
//        setBackground(Colors.TRANSPARENT);
//        AWTUtilities.setWindowOpaque(THIS, false);
        // 窗口大小适应
        addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                if (x == 0x3f3f3f3f && y == 0x3f3f3f3f) setLocationRelativeTo(null);
                else if (windowState != WindowState.MAXIMIZED) setLocation(x, y);
                globalExecutor.execute(() -> {
                    int w = getWidth(), h = getHeight();
                    // 窗口圆角
                    double arc = ScaleUtil.scale(10);
                    SwingUtilities.invokeLater(() -> setShape(windowState == WindowState.MAXIMIZED ? new Rectangle2D.Double(0, 0, w, h)
                            : new RoundRectangle2D.Double(0, 0, w, h, arc, arc)));
                    // 歌词面板
                    int lw = (int) Math.round(w * 0.6);
                    Dimension d = new Dimension(lw, h);
                    lyricScrollPane.setPreferredSize(d);
                    updateBgImg();
                });
            }
        });
        // 主面板
        setContentPane(globalPanel);

        // loading 面板
        setGlassPane(loading);

        // 初始化 Popup
        initPopup();

        // 初始化标题栏
        initTitleBar();

        // 初始化主菜单
        initMainMenu();

        // 初始化标签页
        initTabbedPane();

        // 初始化收藏标签页
        initCollectionTabbedPane();

        // 初始化收藏工具条
        initCollectionToolBar();

        // 初始化收藏列表
        initCollectionList();

        // 初始化标签
        initLabel();

        // 初始化个人音乐工具条
        initPersonalMusicToolBar();

        // 初始化本地音乐工具条
        initMusicToolBar();

        // 初始化个人音乐列表
        initMusicList();

        // 初始化在线音乐工具条
        initNetMusicToolBar();

        // 初始化在线音乐列表
        initNetMusicList();

        // 初始化描述盒子
        initDescriptionPanel();

        // 初始化歌单工具条
        initNetPlaylistToolBar();

        // 初始化歌单列表
        initNetPlaylistList();

        // 初始化专辑工具条
        initNetAlbumToolBar();

        // 初始化专辑列表
        initNetAlbumList();

        // 初始化歌手工具条
        initNetArtistToolBar();

        // 初始化歌手列表
        initNetArtistList();

        // 初始化电台工具条
        initNetRadioToolBar();

        // 初始化电台列表
        initNetRadioList();

        // 初始化 MV 工具条
        initNetMvToolBar();

        // 初始化 MV 列表
        initNetMvList();

        // 初始化榜单工具条
        initNetRankToolBar();

        // 初始化榜单列表
        initNetRankList();

        // 初始化用户工具条
        initNetUserToolBar();

        // 初始化用户列表
        initNetUserList();

        // 初始化评论工具条
        initNetCommentToolBar();

        // 初始化评论列表
        initNetCommentList();

        // 初始化乐谱工具条
        initNetSheetToolBar();

        // 初始化乐谱列表
        initNetSheetList();

        // 初始化推荐工具条
        initRecommendToolBar();

        // 初始化推荐列表
        initItemRecommendList();

        // 初始化下载工具条
        initDownloadToolBar();

        // 初始化下载列表
        initDownloadList();

        // 初始化播放队列工具条
        initPlayQueueToolBar();

        // 初始化播放队列列表
        initPlayQueue();

        // 初始化歌词列表
        initLyricList();

        // 初始化动画 Timer
        initTimer();

        // 初始化进度条
        initTimeBar();

        // 初始化控制面板
        initControlPanel();

        // 加载全局快捷键监听器
        loadHotKeyListener();

        // 初始化托盘
        initTray();

        // 格言
        updateMotto();

        // 加载配置
        boolean succeed = loadConfig();

        setVisible(true);

        // 显示托盘
        try {
            SystemTray.getSystemTray().add(trayIconImg);
        } catch (AWTException e) {
            LogUtil.error(e);
        }

        AudioDevices.watch(() -> postPlaybackEvent(this::audioDevicesChanged));
        // 按设置载入上次歌曲、位置及播放状态
        if (currSong > -1) {
            playQueue.setSelectedIndex(currSong);
            double position = resumePosition;
            requestPlayback(playQueue, false, playbackPreferences.autoResume, position);
        }

        // 首次使用显示指南
        if (!succeed) helpMenuItem.doClick();
    }

    // 初始化标题栏
    private void initTitleBar() {
        // 隐藏歌曲详情
        hideDetailButton.addActionListener(e -> changePaneButton.doClick());
        // 换肤按钮
        themePopupMenu.bindToButton(themeToolButton);
        // 主菜单弹出按钮
        mainMenu.bindToButton(mainMenuButton);
        // 迷你模式
        miniButton.addActionListener(e -> {
            // 关闭频谱
            closeSpectrum();
            dispose();
            miniButton.transitionDrawBg(false);
            miniDialog = new MiniDialog(THIS);
            initPlaybackCardStatusTheme(miniDialog.infoLabel);
            updatePlaybackCard();
            miniDialog.showDialog();
            miniButton.setIcon(ThemeIcon.dye(miniIcon, ThemeManager.target().icon));
        });
        // 最小化
        minimizeButton.addActionListener(e -> {
            setExtendedState(ICONIFIED);
//            windowState = WindowState.MINIMIZED;
        });
        // 最大化
        maximizeButton.addActionListener(e -> {
            if (windowState == WindowState.NORMAL) {
                windowState = WindowState.MAXIMIZED;
                maximizeButton.setIcon(ThemeIcon.dye(restoreIcon, ThemeManager.target().icon));
                // 取消桌面歌词显示
                desktopLyricDialog.setVisible(false);
                // 不覆盖任务栏
                Dimension screenSize = Toolkit.getDefaultToolkit().getScreenSize();
                Insets insets = Toolkit.getDefaultToolkit().getScreenInsets(getGraphicsConfiguration());
                setBounds(0, 0, screenSize.width, screenSize.height - insets.bottom);
            } else {
                windowState = WindowState.NORMAL;
                maximizeButton.setIcon(ThemeIcon.dye(maximizeIcon, ThemeManager.target().icon));
                // 如果开启桌面歌词，恢复桌面歌词显示
                desktopLyricDialog.setVisible(showDesktopLyric);
                // 恢复窗口大小
                setSize(windowWidth, windowHeight);
            }
        });
        // 关闭窗口
        closeButton.addActionListener(e -> {
            // 询问隐藏到托盘还是退出程序
            if (currCloseWindowOption == CloseWindowOptions.ASK) {
                ConfirmDialog confirmDialog = new ConfirmDialog(THIS, I18n.getText("askDisposeMsg"), I18n.getText("exitOption1"), I18n.getText("exitOption2"), I18n.getText("exitOption3"), true, I18n.getText("rememberChoiceMsg"));
                confirmDialog.showDialog();
                int response = confirmDialog.getResponse();
                boolean checked = confirmDialog.isChecked();
                if (response == ConfirmDialogOptions.YES) {
                    if (checked) currCloseWindowOption = CloseWindowOptions.DISPOSE;
                    hideWindow();
                } else if (response == ConfirmDialogOptions.NO) {
                    if (checked) currCloseWindowOption = CloseWindowOptions.EXIT;
                    exit();
                }
            }
            // 隐藏到托盘
            else if (currCloseWindowOption == CloseWindowOptions.DISPOSE) hideWindow();
                // 退出程序
            else if (currCloseWindowOption == CloseWindowOptions.EXIT) exit();
        });
        // 隐藏详情暂时不可见
        hideDetailButton.setVisible(false);
        // 悬浮提示
        hideDetailButton.setToolTipText(I18n.getText("hideDetailTip"));
        themeToolButton.setToolTipText(I18n.getText("themeTip"));
        mainMenuButton.setToolTipText(I18n.getText("menuTip"));
        miniButton.setToolTipText(I18n.getText("miniWindowTip"));
        minimizeButton.setToolTipText(I18n.getText("minimizeWindowTip"));
        maximizeButton.setToolTipText(I18n.getText("maximizeWindowTip"));
        closeButton.setToolTipText(I18n.getText("closeWindowTip"));

        windowCtrlPanel.setLayout(new HDFlowLayout(FlowLayout.RIGHT, 8, 0));
        windowCtrlPanel.add(themeToolButton);
        windowCtrlPanel.add(mainMenuButton);
        windowCtrlPanel.add(splitLabel);
        windowCtrlPanel.add(miniButton);
        windowCtrlPanel.add(minimizeButton);
        windowCtrlPanel.add(maximizeButton);
        windowCtrlPanel.add(closeButton);

        topPanel.setLayout(new GridBagLayout());
        topPanel.setBorder(new HDEmptyBorder(3, 8, 3, 8));
        GridBagConstraints titlePosition = new GridBagConstraints();
        titlePosition.gridx = titlePosition.gridy = 0;
        titlePosition.weightx = 1;
        // 隐藏详情按钮相对整个标题栏居中，窗口控制按钮仍靠右
        topPanel.add(hideDetailButton, titlePosition);
        titlePosition.anchor = GridBagConstraints.EAST;
        topPanel.add(windowCtrlPanel, titlePosition);
        globalPanel.add(topPanel, BorderLayout.NORTH);

        // 在无边框窗口的标题栏空白处按住左键拖动
        MouseAdapter windowDrag = new MouseAdapter() {
            private Point offset;

            @Override
            public void mousePressed(MouseEvent e) {
                if (!SwingUtilities.isLeftMouseButton(e) || windowState == WindowState.MAXIMIZED) return;
                offset = new Point(e.getXOnScreen() - getX(), e.getYOnScreen() - getY());
            }

            @Override
            public void mouseDragged(MouseEvent e) {
                if (offset == null || windowState == WindowState.MAXIMIZED) return;
                setLocation(x = e.getXOnScreen() - offset.x, y = e.getYOnScreen() - offset.y);
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e)) offset = null;
            }
        };
        topPanel.addMouseListener(windowDrag);
        topPanel.addMouseMotionListener(windowDrag);
        windowCtrlPanel.addMouseListener(windowDrag);
        windowCtrlPanel.addMouseMotionListener(windowDrag);
    }

    public final ShortcutBindings shortcuts = new ShortcutBindings();

    // 加载全局快捷键监听器，AWTEventListener
    private void loadHotKeyListener() {
        Toolkit toolkit = Toolkit.getDefaultToolkit();
        toolkit.addAWTEventListener(event -> {
            if (!(event instanceof KeyEvent)) return;
            KeyEvent keyEvent = (KeyEvent) event;
            if (PathChooser.isDialogOpen()) {
                shortcuts.clearPressed();
                return;
            }
            boolean released = keyEvent.getID() == KeyEvent.KEY_RELEASED, pressed = keyEvent.getID() == KeyEvent.KEY_PRESSED;
            if (!released && !pressed) return;

            int code = keyEvent.getKeyCode();
            if (released) shortcuts.release(code);

            // 图片浏览窗口的监听事件
            if (imageViewDialog != null && released && !imageViewDialog.pageTextField.hasFocus()) {
                if (code == KeyEvent.VK_LEFT) imageViewDialog.lastImgButton.doClick();
                else if (code == KeyEvent.VK_RIGHT) imageViewDialog.nextImgButton.doClick();
            }
            // 视频界面快捷键
            else if (videoDialog != null) {
                if (!pressed) return;
                ShortcutBindings.Action action = shortcuts.press(code, true);
                if (action == ShortcutBindings.Action.PLAY_PAUSE) videoDialog.playOrPause();
                else if (action == ShortcutBindings.Action.BACKWARD) videoDialog.backwardButton.doClick();
                else if (action == ShortcutBindings.Action.FORWARD) videoDialog.forwardButton.doClick();
                else if (action == ShortcutBindings.Action.VIDEO_FULLSCREEN) videoDialog.switchWindow();
            } else {
                // 搜索框输入时不受影响
                if (!collectionPages.editing() && !musicHallSearchTextField.hasFocus()
                        && !netMusicPages.editing()
                        && !netPlaylistPages.editing()
                        && !netAlbumPages.editing()
                        && !netArtistPages.editing()
                        && !netRadioPages.editing()
                        && !netMvPages.editing()
                        && !netRankPages.editing()
                        && !netUserPages.editing()
                        && !netCommentPages.editing()
                        && !netSheetPages.editing()
                        && !netRecommendPages.editing()
                        && !filterTextField.hasFocus() && currDialogs.isEmpty()) {
                    // 播放或暂停、上下一首
                    if (!pressed) return;
                    ShortcutBindings.Action action = shortcuts.press(code, false);
                    if (action == ShortcutBindings.Action.PLAY_PAUSE) playOrPause();
                    else if (action == ShortcutBindings.Action.PREVIOUS) playLast();
                    else if (action == ShortcutBindings.Action.NEXT) playNext();
                    else if (action == ShortcutBindings.Action.BACKWARD) backwardButton.doClick();
                    else if (action == ShortcutBindings.Action.FORWARD) forwardButton.doClick();
                } else if (currDialogs.isEmpty() && code == KeyEvent.VK_ENTER && !loading.isShowing() && released) {
                    // 回车跳页
                    if (collectionPages.editing()) collectionPages.jump();
                    else if (netMusicPages.editing()) netMusicPages.jump();
                    else if (netPlaylistPages.editing()) netPlaylistPages.jump();
                    else if (netAlbumPages.editing()) netAlbumPages.jump();
                    else if (netArtistPages.editing()) netArtistPages.jump();
                    else if (netRadioPages.editing()) netRadioPages.jump();
                    else if (netMvPages.editing()) netMvPages.jump();
                    else if (netRankPages.editing()) netRankPages.jump();
                    else if (netUserPages.editing()) netUserPages.jump();
                    else if (netCommentPages.editing()) netCommentPages.jump();
                    else if (netSheetPages.editing()) netSheetPages.jump();
                    else if (netRecommendPages.editing()) netRecommendPages.jump();
                }
            }
        }, AWTEvent.KEY_EVENT_MASK);
    }

    // 有序应用配置，窗口初始化完毕后再绑定列表和恢复导航。
    private boolean loadConfig() {
        JSONObject config = ConfigStore.application().snapshot();
        applyWindowConfig(config);
        applyMediaConfig(config);
        restoreLibrary(config);
        restoreNavigation(config);
        restoreSearchHistory(config);
        initThemeControls();
        ThemeManager.install(this);
        return !config.isEmpty();
    }

    private void applyWindowConfig(JSONObject config) {
        WindowConfig window = WindowConfig.read(config, WindowSize.MIDDLE, WindowSize.DIMENSIONS.length,
                CloseWindowOptions.ASK, CloseWindowOptions.NAMES.length);
        miniX = window.miniX;
        miniY = window.miniY;
        // 载入是否自动更新
        autoUpdate = window.autoUpdate;
        if (autoUpdate) checkUpdate(true);
        ThemeManager.load(config);
        backgrounds.load(config);
        // 载入快捷键，只有未配置时才使用默认值
        shortcuts.load(window);
        // 载入关闭窗口操作
        currCloseWindowOption = window.currCloseWindowOption;
        // 载入窗口大小
        windowSize = window.windowSize;
        windowWidth = WindowSize.DIMENSIONS[windowSize][0];
        windowHeight = WindowSize.DIMENSIONS[windowSize][1];
        x = y = 0x3f3f3f3f;
        setSize(windowWidth, windowHeight);
        // 右侧显示总时长或剩余时间，沿用旧配置键
        progress.setShowTotal(window.showTotal);
        videoTimeElapsedMode = window.videoTimeElapsedMode;
        // 载入播放视频是否关闭主界面
        videoOnly = window.videoOnly;
        loadTabEnabledConfig(config);
        // 是否显示侧边栏文字
        showTabText = window.showTabText;
        updateTabSize();
        // 是否显示乐谱按钮
        showSheetButton = window.showSheetButton;
        updateSheetButtonShowing();
        // 是否显示快进/快退按钮
        showFobButton = window.showFobButton;
        updateFobButtonShowing();
        // 载入是否启用专辑封面果冻动画
        albumCoverJellyEnabled = window.albumCoverJellyEnabled;
        // 载入是否启用专辑封面悬停倾斜
        albumCoverTiltEnabled = window.albumCoverTiltEnabled;
        updateAlbumCoverEffects();
        // 载入歌词列表样式
        CustomList.setReduceMotion(window.reduceListMotion);
        compactLists = window.compactLists;
        applyListDensity();
        setLyricListStyle(LyricListStyle.fromId(config.getString(LyricKeys.LYRIC_LIST_STYLE)));
        // 载入歌词对齐方式
        LyricAlignment.lyricAlignmentIndex = ConfigValues.index(config, LyricKeys.LYRIC_ALIGNMENT, LyricAlignment.lyricAlignmentIndex, LyricAlignment.VALUES.length);
    }

    private void applyMediaConfig(JSONObject config) {
        // 载入歌曲下载路径
        String musicDownPath = config.getString(DownloadKeys.MUSIC_DOWN_PATH);
        if (StringUtil.notEmpty(musicDownPath)) SimplePath.downloadMusicPath = musicDownPath;
        FileUtil.mkDir(SimplePath.downloadMusicPath);
        // 载入 MV 下载路径
        String mvDownPath = config.getString(DownloadKeys.MV_DOWN_PATH);
        if (StringUtil.notEmpty(mvDownPath)) SimplePath.downloadMvPath = mvDownPath;
        FileUtil.mkDir(SimplePath.downloadMvPath);
        // 载入缓存路径
        String cachePath = config.getString(NetworkKeys.CACHE_PATH);
        if (StringUtil.notEmpty(cachePath)) SimplePath.cachePath = cachePath;
        FileUtil.mkDir(SimplePath.cachePath);
        FileUtil.mkDir(SimplePath.getImageCacheDirectory());
        // 载入最大缓存大小
        maxCacheSize = ConfigValues.bounded(config, NetworkKeys.MAX_CACHE_SIZE, 1024, 0, ConfigValues.MAX_CACHE_MB);
        // 载入最大播放历史数量
        maxHistoryCount = ConfigValues.bounded(config, LibraryKeys.MAX_HISTORY_COUNT, 300, 0, ConfigValues.MAX_HISTORY);
        // 载入最大搜索历史数量
        maxSearchHistoryCount = ConfigValues.bounded(config, LibraryKeys.MAX_SEARCH_HISTORY_COUNT, 50, 0, ConfigValues.MAX_SEARCH_HISTORY);
        // 载入同时下载的最大任务数
        int maxConcurrentTaskCount = ConfigValues.bounded(config, DownloadKeys.MAX_CONCURRENT_TASK_COUNT, 3, 1, ConfigValues.MAX_TASKS);
        GlobalExecutors.configureDownloads(maxConcurrentTaskCount);
        // 载入是否显示频谱
        showSpectrum = ConfigValues.flag(config, PlaybackKeys.SHOW_SPECTRUM, true);
        switchSpectrumButton.setIcon(ThemeIcon.dye(showSpectrum ? spectrumOnIcon : spectrumOffIcon, ThemeManager.target().icon));
        // 载入是否自动下载歌词
        autoDownloadLyric = ConfigValues.flag(config, DownloadKeys.AUTO_DOWNLOAD_LYRIC, true);
        // 载入是否使用逐字时间轴
        verbatimTimeline = ConfigValues.flag(config, LyricKeys.VERBATIM_TIMELINE, false);
        // 载入下载音质
        AudioQuality.downQuality = ConfigValues.index(config, DownloadKeys.AUDIO_DOWN_QUALITY, AudioQuality.downQuality, AudioQuality.NAMES.length);
        // 载入下载画质
        VideoQuality.downQuality = ConfigValues.index(config, DownloadKeys.VIDEO_DOWN_QUALITY, VideoQuality.downQuality, VideoQuality.NAMES.length);
        // 载入歌词偏移
        lyricOffset = ConfigValues.read(LyricKeys.LYRIC_OFFSET, () -> config.getDoubleValue(LyricKeys.LYRIC_OFFSET), () -> 0d);
        currLyricOffsetMenuItem.setText(String.format(I18n.getText("lyricOffsetMsg"), lyricOffset).replace(".0", ""));
        // 载入频谱透明渐变
        specGradient = ConfigValues.flag(config, PlaybackKeys.SPEC_GRADIENT, true);
        spectrumGradientMenuItem.setSelected(specGradient);
        // 载入频谱透明度
        specOpacity = ConfigValues.opacity(config, PlaybackKeys.SPEC_OPACITY, 0.6f);
        spectrumOpacityMenuItem.setText(String.format(I18n.getText("specOpacityMsg"), Math.round(specOpacity * 100)));
        // 载入桌面歌词坐标
        desktopLyricX = ConfigValues.integer(config, LyricKeys.DESKTOP_LYRIC_X, -1);
        desktopLyricY = ConfigValues.integer(config, LyricKeys.DESKTOP_LYRIC_Y, -1);
        if (desktopLyricX >= 0) desktopLyricDialog.setLocation(desktopLyricX, desktopLyricY);
        // 载入是否桌面歌词置顶
        desktopLyricOnTop = ConfigValues.flag(config, LyricKeys.DESKTOP_LYRIC_ON_TOP, true);
        desktopLyricDialog.updateOnTop();
        // 载入桌面歌词透明度
        desktopLyricOpacity = ConfigValues.opacity(config, LyricKeys.DESKTOP_LYRIC_OPACITY, 1f);
        desktopLyricDialog.setAlpha(desktopLyricOpacity);
        // 载入桌面歌词字体大小
        desktopLyricFontSize = ConfigValues.bounded(config, LyricKeys.DESKTOP_LYRIC_FONT_SIZE, Fonts.DEFAULT_DESKTOP_LYRIC_SIZE,
                DesktopLyricDialog.MIN_FONT_SIZE, DesktopLyricDialog.MAX_FONT_SIZE);
        desktopLyricDialog.updateFontSize(desktopLyricFontSize);
        // 初始化桌面歌词
        desktopLyricDialog.updateLyric(noLyricStatement, 0);
        // 载入是否显示桌面歌词
        showDesktopLyric = ConfigValues.flag(config, LyricKeys.SHOW_DESKTOP_LYRIC, true);
        if (showDesktopLyric) desktopLyricDialog.setVisible(true);
        else desktopLyricButton.setIcon(ThemeIcon.dye(desktopLyricOffIcon, ThemeManager.target().icon));
        // 载入是否锁定桌面歌词
        desktopLyricLocked = ConfigValues.flag(config, LyricKeys.LOCK_DESKTOP_LYRIC, false);
        updateDesktopLyricLocking();
        // 载入播放模式
        switch (ConfigValues.enumValue(config, PlaybackKeys.PLAY_MODE, PlayMode::fromCode, PlayMode.LIST_CYCLE)) {
            case DISABLED:
                changeToDisabled(false);
                break;
            case SEQUENCE:
                changeToSequence(false);
                break;
            case LIST_CYCLE:
                changeToListCycle(false);
                break;
            case SINGLE:
                changeToSingle(false);
                break;
            case SHUFFLE:
                changeToShuffle(false);
                break;
        }
        // 载入播放音质
        AudioQuality.playQuality = ConfigValues.index(config, PlaybackKeys.AUDIO_PLAY_QUALITY, AudioQuality.playQuality, AudioQuality.NAMES.length);
        // 载入播放画质
        VideoQuality.playQuality = ConfigValues.index(config, PlaybackKeys.VIDEO_PLAY_QUALITY, VideoQuality.playQuality, VideoQuality.NAMES.length);
        // 载入快进/快退时间
        forwardOrBackwardTime = ConfigValues.integer(config, PlaybackKeys.FOB_TIME, DEFAULT_FORWARD_OR_BACKWARD_TIME);
        // 载入视频快进/快退时间
        videoForwardOrBackwardTime = ConfigValues.integer(config, PlaybackKeys.VIDEO_FOB_TIME, DEFAULT_FORWARD_OR_BACKWARD_TIME);
        PlaybackConfig playback = PlaybackConfig.read(config);
        currSpeed = playback.speed;
        currVideoSpeed = playback.videoSpeed;
        // 载入频谱样式
        currSpecStyle = ConfigValues.index(config, PlaybackKeys.SPECTRUM_STYLE, SpectrumConstants.GROUND, SpectrumConstants.NAMES.length);
        updateMenuItemStatus(spectrumStyleButtonGroup, spectrumStyleButtonGroup.get(currSpecStyle));
        // 载入音效并兼容旧版声道平衡与均衡器配置
        audioEffects = playback.effects;
        playbackPreferences = playback.preferences;
        mediaNetworkSettings = playback.network;
        AudioQuality.preferLossless = mediaNetworkSettings.preferLossless;
        audioOutputSettings = playback.output;
        resumePosition = playback.position;
        // 载入音量
        volumeSlider.setValue(ConfigValues.integer(config, PlaybackKeys.VOLUME, DEFAULT_VOLUME));
        // 载入是否静音
        isMute = ConfigValues.flag(config, PlaybackKeys.MUTE, false);
        if (isMute) muteButton.setIcon(ThemeIcon.dye(muteIcon, ThemeManager.target().icon));
        // 载入歌词类型
        currLyricType = ConfigValues.enumValue(config, LyricKeys.LYRIC_TYPE, LyricType::fromIndex, LyricType.TRANSLATION);
        switch (currLyricType) {
            case TRANSLATION:
                switchLyricTypeButton.setIcon(ThemeIcon.dye(translationIcon, ThemeManager.target().icon));
                switchLyricTypeButton.setToolTipText(I18n.getText("translationTip"));
                break;
            case ROMA:
                switchLyricTypeButton.setIcon(ThemeIcon.dye(romajiIcon, ThemeManager.target().icon));
                switchLyricTypeButton.setToolTipText(I18n.getText("romaTip"));
                break;
            case TRADITIONAL_CN:
                switchLyricTypeButton.setIcon(ThemeIcon.dye(tradChineseIcon, ThemeManager.target().icon));
                switchLyricTypeButton.setToolTipText(I18n.getText("tradChineseTip"));
                break;
        }

        // 载入排序顺序
        currSortOrder = ConfigValues.enumValue(config, LibraryKeys.SORT_ORDER, SortOrder::fromIndex, SortOrder.ASCENDING);
        updateMenuItemStatus(sortOrderButtonGroup, sortOrderButtonGroup.get(currSortOrder.getIndex()));
    }

    private void restoreLibrary(JSONObject config) {
        for (Object path : ConfigValues.array(config, LibraryKeys.CATALOGS))
            if (path instanceof String) catalogs.add(new File((String) path));
        loadLocalMusicList(config);
        LibraryConfig.loadTracks(ConfigValues.array(config, LibraryKeys.HISTORY), new ModelList<>(historyModel),
                file -> preloadLocalTrack(file, musicList));
        loadCollectedMusicList(config);
        DownloadConfig.load(config, new ModelList<>(downloadListModel), this::createMusicDownloadTask,
                video -> new Task(downloadList, TaskType.MV, video));
        LibraryConfig.loadTracks(ConfigValues.array(config, LibraryKeys.PLAY_QUEUE), new ModelList<>(playQueueModel),
                file -> preloadLocalTrack(file, playQueue));
        currSong = ConfigValues.index(config, LibraryKeys.CURR_SONG, -1, playQueueModel.size());
    }

    private void restoreNavigation(JSONObject config) {
        // 载入收藏选项卡
        collectionTabbedPane.setSelectedIndex(ConfigValues.index(config, NavigationKeys.COLLECTION_TAB_INDEX, CollectionTabIndex.MUSIC, collectionTabbedPane.getTabCount()));
        // 载入收藏夹选项
        int localPlaylistIndex = ConfigValues.index(config, NavigationKeys.LOCAL_PLAYLIST_INDEX, 0, localPlaylists.size());
        currLocalPlaylist = localPlaylists.get(localPlaylistIndex);
        int collectionPlaylistIndex = ConfigValues.index(config, NavigationKeys.COLLECTION_PLAYLIST_INDEX, 0, collectionPlaylists.size());
        currCollectionPlaylist = collectionPlaylists.get(collectionPlaylistIndex);
        // 载入个人音乐选项卡
        int personalMusicTab = ConfigValues.bounded(config, NavigationKeys.PERSONAL_TAB_INDEX, PersonalMusicTabIndex.LOCAL_MUSIC,
                PersonalMusicTabIndex.LOCAL_MUSIC, PersonalMusicTabIndex.COLLECTION);
        if (personalMusicTab == PersonalMusicTabIndex.LOCAL_MUSIC) localMusicButton.doClick();
        else if (personalMusicTab == PersonalMusicTabIndex.HISTORY) historyButton.doClick();
        else if (personalMusicTab == PersonalMusicTabIndex.COLLECTION) collectionButton.doClick();
        // 载入推荐选项卡
        preRecommendTab = ConfigValues.bounded(config, NavigationKeys.RECOMMEND_TAB_INDEX, RecommendTabIndex.PLAYLIST_RECOMMEND,
                RecommendTabIndex.PLAYLIST_RECOMMEND, RecommendTabIndex.MV_RECOMMEND);
        // 载入选项卡
        updateTabVisibility();
        int savedTab = ConfigValues.integer(config, NavigationKeys.TAB_INDEX, TabIndex.PERSONAL);
        if (savedTab >= TabIndex.PERSONAL && savedTab <= TabIndex.PLAY_QUEUE && isNavigationTabEnabled(savedTab))
            selectTab(savedTab);
        else selectTab(TabIndex.PERSONAL);
    }

    // 历史关键词的读取与保存共用栏目映射，各搜索入口保留自己的历史顺序。
    private Map<SearchHistoryConfig, CustomPanel> searchHistorySections() {
        Map<SearchHistoryConfig, CustomPanel> sections = new EnumMap<>(SearchHistoryConfig.class);
        sections.put(SearchHistoryConfig.MUSIC, netMusicHistorySearchInnerPanel2);
        sections.put(SearchHistoryConfig.PLAYLIST, netPlaylistHistorySearchInnerPanel2);
        sections.put(SearchHistoryConfig.ALBUM, netAlbumHistorySearchInnerPanel2);
        sections.put(SearchHistoryConfig.ARTIST, netArtistHistorySearchInnerPanel2);
        sections.put(SearchHistoryConfig.RADIO, netRadioHistorySearchInnerPanel2);
        sections.put(SearchHistoryConfig.MV, netMvHistorySearchInnerPanel2);
        sections.put(SearchHistoryConfig.USER, netUserHistorySearchInnerPanel2);
        return sections;
    }

    private void restoreSearchHistory(JSONObject config) {
        searchHistorySections().forEach((key, entries) -> {
            for (String item : key.read(config, maxSearchHistoryCount))
                entries.add(historyButton(item, entries));
        });
    }

    private void preloadLocalTrack(AudioFile file, JComponent view) {
        globalExecutor.execute(() -> {
            MediaUtil.fillAudioFileInfo(file);
            view.repaint();
        });
    }

    // 备份恢复和启动加载使用相同的播放列表模型绑定流程。
    private void restorePlaylists(JSONObject config, boolean local) {
        List<LocalPlaylist> lists = local ? localPlaylists : collectionPlaylists;
        for (LocalPlaylist playlist : LibraryConfig.playlists(config, local, file -> preloadLocalTrack(file, musicList))) {
            DefaultListModel<MusicResource> tracks = ModelList.bind(playlist);
            if (playlist.isDefault()) {
                DefaultListModel<MusicResource> target = ModelList.bind(lists.get(0));
                for (int i = 0; i < tracks.size(); i++) target.addElement(tracks.get(i));
            } else {
                tracks.addListDataListener(countListener);
                lists.add(playlist);
            }
        }
    }

    public void loadLocalMusicList(JSONObject config) {
        restorePlaylists(config, true);
    }

    public void loadCollectedMusicList(JSONObject config) {
        restorePlaylists(config, false);
        LibraryConfig.PLAYLIST.load(config, new ModelList<>(playlistCollectionModel));
        LibraryConfig.ALBUM.load(config, new ModelList<>(albumCollectionModel));
        LibraryConfig.ARTIST.load(config, new ModelList<>(artistCollectionModel));
        LibraryConfig.RADIO.load(config, new ModelList<>(radioCollectionModel));
        LibraryConfig.MV.load(config, new ModelList<>(mvCollectionModel));
        LibraryConfig.RANK.load(config, new ModelList<>(rankCollectionModel));
        LibraryConfig.USER.load(config, new ModelList<>(userCollectionModel));
    }

    // 保存配置
    private void saveConfig() {
        JSONObject config = new JSONObject();
        try {
            putWindowConfig(config);
            putMediaConfig(config);
            putLibraryConfig(config);
            putSearchHistory(config);
            ConfigStore.application().save(config);
        } catch (IOException | RuntimeException error) {
            LogUtil.error("保存配置失败，保留上次配置", error);
        }
    }

    private void putWindowConfig(JSONObject config) {
        ThemeManager.save(config);
        backgrounds.save(config);
        WindowConfig window = new WindowConfig();
        window.autoUpdate = autoUpdate;
        shortcuts.save(window);
        window.currCloseWindowOption = currCloseWindowOption;
        window.windowSize = windowSize;
        window.videoTimeElapsedMode = videoTimeElapsedMode;
        window.videoOnly = videoOnly;
        window.showTabText = showTabText;
        window.showSheetButton = showSheetButton;
        window.showFobButton = showFobButton;
        window.albumCoverJellyEnabled = albumCoverJellyEnabled;
        window.albumCoverTiltEnabled = albumCoverTiltEnabled;
        window.compactLists = compactLists;
        window.miniX = miniX;
        window.miniY = miniY;
        window.showTotal = progress.isShowTotal();
        window.reduceListMotion = CustomList.isReduceMotion();
        window.write(config);
        // 存入选项卡
        config.put(NavigationKeys.TAB_INDEX, getSelectedTab());
        // 存入个人音乐选项卡
        config.put(NavigationKeys.PERSONAL_TAB_INDEX, currPersonalMusicTab);
        // 存入收藏夹选项
        config.put(NavigationKeys.LOCAL_PLAYLIST_INDEX, ListUtil.indexOf(localPlaylists, currLocalPlaylist));
        config.put(NavigationKeys.COLLECTION_PLAYLIST_INDEX, ListUtil.indexOf(collectionPlaylists, currCollectionPlaylist));
        // 存入收藏选项卡
        config.put(NavigationKeys.COLLECTION_TAB_INDEX, collectionTabbedPane.getSelectedIndex());
        // 存入推荐选项卡
        config.put(NavigationKeys.RECOMMEND_TAB_INDEX, currRecommendTab == -1 ? preRecommendTab : currRecommendTab);
        // 存入界面语言
        config.put(AppearanceKeys.UI_LANGUAGE, I18n.getConfiguredLanguageIndex());
        // 存入界面字体
        config.put(AppearanceKeys.UI_FONT, Fonts.currFont);
        putTabEnabledConfig(config);
        // 存入歌词列表样式
        config.put(LyricKeys.LYRIC_LIST_STYLE, lyricListStyle.getId());
        // 存入歌词对齐方式
        config.put(LyricKeys.LYRIC_ALIGNMENT, LyricAlignment.lyricAlignmentIndex);
    }

    private void putMediaConfig(JSONObject config) {
        // 存入歌曲下载路径
        config.put(DownloadKeys.MUSIC_DOWN_PATH, SimplePath.downloadMusicPath);
        // 存入 MV 下载路径
        config.put(DownloadKeys.MV_DOWN_PATH, SimplePath.downloadMvPath);
        // 存入缓存路径
        config.put(NetworkKeys.CACHE_PATH, SimplePath.cachePath);
        // 存入最大缓存大小
        config.put(NetworkKeys.MAX_CACHE_SIZE, maxCacheSize);
        // 存入最大播放历史数量
        config.put(LibraryKeys.MAX_HISTORY_COUNT, maxHistoryCount);
        // 存入最大搜索历史数量
        config.put(LibraryKeys.MAX_SEARCH_HISTORY_COUNT, maxSearchHistoryCount);
        // 存入同时下载的最大任务数
        config.put(DownloadKeys.MAX_CONCURRENT_TASK_COUNT, GlobalExecutors.downloadExecutor.getCorePoolSize());
        // 存入当前播放模式
        config.put(PlaybackKeys.PLAY_MODE, currPlayMode.getCode());
        // 存入是否显示频谱
        config.put(PlaybackKeys.SHOW_SPECTRUM, showSpectrum);
        // 存入是否自动下载歌词
        config.put(DownloadKeys.AUTO_DOWNLOAD_LYRIC, autoDownloadLyric);
        // 存入是否使用逐字时间轴
        config.put(LyricKeys.VERBATIM_TIMELINE, verbatimTimeline);
        // 存入下载音质
        config.put(DownloadKeys.AUDIO_DOWN_QUALITY, AudioQuality.downQuality);
        // 存入下载画质
        config.put(DownloadKeys.VIDEO_DOWN_QUALITY, VideoQuality.downQuality);
        // 存入歌词偏移
        config.put(LyricKeys.LYRIC_OFFSET, lyricOffset);
        // 存入频谱透明渐变
        config.put(PlaybackKeys.SPEC_GRADIENT, specGradient);
        // 存入频谱透明度
        config.put(PlaybackKeys.SPEC_OPACITY, specOpacity);
        // 存入是否显示桌面歌词
        config.put(LyricKeys.SHOW_DESKTOP_LYRIC, showDesktopLyric);
        // 存入是否锁定桌面歌词
        config.put(LyricKeys.LOCK_DESKTOP_LYRIC, desktopLyricLocked);
        // 存入桌面歌词坐标
        config.put(LyricKeys.DESKTOP_LYRIC_X, desktopLyricX);
        config.put(LyricKeys.DESKTOP_LYRIC_Y, desktopLyricY);
        // 存入是否桌面歌词置顶
        config.put(LyricKeys.DESKTOP_LYRIC_ON_TOP, desktopLyricOnTop);
        // 存入桌面歌词透明度
        config.put(LyricKeys.DESKTOP_LYRIC_OPACITY, desktopLyricOpacity);
        // 存入桌面歌词字体大小
        config.put(LyricKeys.DESKTOP_LYRIC_FONT_SIZE, desktopLyricFontSize);
        // 存入播放音质
        config.put(PlaybackKeys.AUDIO_PLAY_QUALITY, AudioQuality.playQuality);
        // 存入播放画质
        config.put(PlaybackKeys.VIDEO_PLAY_QUALITY, VideoQuality.playQuality);
        // 存入快进/快退时间
        config.put(PlaybackKeys.FOB_TIME, forwardOrBackwardTime);
        // 存入视频快进/快退时间
        config.put(PlaybackKeys.VIDEO_FOB_TIME, videoForwardOrBackwardTime);
        config.put(PlaybackKeys.SPECTRUM_STYLE, currSpecStyle);
        new PlaybackConfig(audioEffects, playbackPreferences, mediaNetworkSettings, audioOutputSettings,
                currSpeed, currVideoSpeed, resumePosition).write(config);
        // 存入是否静音
        config.put(PlaybackKeys.MUTE, isMute);
        // 存入音量
        config.put(PlaybackKeys.VOLUME, volumeSlider.getValue());
        // 存入歌词类型
        config.put(LyricKeys.LYRIC_TYPE, currLyricType.getIndex());
        // 存入排序顺序
        config.put(LibraryKeys.SORT_ORDER, currSortOrder.getIndex());
    }

    private void putLibraryConfig(JSONObject config) {
        JSONArray paths = new JSONArray();
        for (File dir : catalogs) paths.add(dir.getAbsolutePath());
        config.put(LibraryKeys.CATALOGS, paths);
        putLocalMusicList(config);
        putCollectedItemList(config);
        config.put(LibraryKeys.CURR_SONG, currSong);
        config.put(LibraryKeys.HISTORY, LibraryConfig.tracks(new ModelList<>(historyModel)));
        config.put(LibraryKeys.PLAY_QUEUE, LibraryConfig.tracks(new ModelList<>(playQueueModel)));
        DownloadConfig.save(config, new ModelList<>(downloadListModel));
    }

    private void putSearchHistory(JSONObject config) {
        searchHistorySections().forEach((key, entries) -> {
            List<String> keywords = new ArrayList<>();
            for (Component entry : entries.getComponents())
                if (entry instanceof DialogButton) keywords.add(((DialogButton) entry).getPlainText());
            key.write(config, keywords, maxSearchHistoryCount);
        });
    }

    public void putLocalMusicList(JSONObject config) {
        LibraryConfig.savePlaylists(config, true, localPlaylists);
    }

    public void putCollectedItemList(JSONObject config) {
        LibraryConfig.savePlaylists(config, false, collectionPlaylists);
        LibraryConfig.PLAYLIST.save(config, new ModelList<>(playlistCollectionModel));
        LibraryConfig.ALBUM.save(config, new ModelList<>(albumCollectionModel));
        LibraryConfig.ARTIST.save(config, new ModelList<>(artistCollectionModel));
        LibraryConfig.RADIO.save(config, new ModelList<>(radioCollectionModel));
        LibraryConfig.MV.save(config, new ModelList<>(mvCollectionModel));
        LibraryConfig.RANK.save(config, new ModelList<>(rankCollectionModel));
        LibraryConfig.USER.save(config, new ModelList<>(userCollectionModel));
    }

    // 下载任务使用持久化设置指定的并发度，恢复任务也通过同一入口。
    private void startDownload(Task task) {
        task.start(GlobalExecutors.downloadExecutor, details, sources);
    }

    // 开始更新
    private void startUpdate(boolean mute, String keyMD5) {
        if (!TerminalUtil.launch(SoftInfo.UPDATER_FILE_NAME, keyMD5)) return;
        if (mute) System.exit(0);
        else exit();
    }

    // 检查更新
    private void checkUpdate(boolean mute) {
        globalExecutor.execute(() -> {
            TipDialog td = null;
            if (!mute) td = new TipDialog(THIS, I18n.getText("updateCheckingMsg"), 0);
            try {
                if (!mute) td.showDialog();
                String body = HttpRequest.get(SoftInfo.RELEASE).executeAsStr();
                if (!mute) td.transitionClose();
                Document doc = Jsoup.parse(body);
                String latest = doc.select("h1.d-inline").first().text().split(" ")[1], now = SoftInfo.VERSION;
                String keyMD5 = doc.select("tbody tr td").last().text();
                Elements li = doc.select(".markdown-body ul").first().select("li");
                StringJoiner sj = new StringJoiner("\n");
                li.forEach(l -> sj.add("- " + l.text()));
                String detail = sj.toString();
                String updateInfo = StringUtil.notEmpty(detail) ? I18n.getText("updateInfoMsg") + detail : "";
                // 有新版本
                if (VersionUtil.isGreaterVersion(latest, now)) {
                    File packageFile = new File(SimplePath.TEMP_PATH, SoftInfo.PACKAGE_FILE_NAME);
                    boolean packageFileValid = packageFile.exists() && keyMD5.equalsIgnoreCase(CryptoUtil.md5Hex(packageFile));
                    // 启动时，若更新包存在且 MD5 值相同，直接更新
                    if (mute && packageFileValid) startUpdate(true, keyMD5);
                    // 弹出更新提示框
                    ConfirmDialog d = new ConfirmDialog(THIS, String.format(I18n.getText("updateMsg"), latest, now) + updateInfo,
                            I18n.getText("yes"), I18n.getText("no"), I18n.getText("toRelease"), mute, I18n.getText("ignoreUpdateMsg"));
                    d.showDialog();
                    int response = d.getResponse();
                    boolean checked = d.isChecked();
                    // 勾选禁用自动更新
                    if (mute && checked) autoUpdate = false;
                    // 在线更新
                    if (response == ConfirmDialogOptions.YES) {
                        UpdateDialog ud = null;
                        // 若更新包不存在或 MD5 值有差异，先开启下载框进行下载
                        if (!packageFileValid) {
                            ud = new UpdateDialog(THIS, keyMD5);
                            ud.showDialog();
                        }
                        // 更新包已存在，或者下载成功，询问是否重启
                        if (ud == null || !ud.isCanceled()) {
                            ConfirmDialog cd = new ConfirmDialog(THIS, I18n.getText("updateReadyMsg"), I18n.getText("restartNow"), I18n.getText("later"));
                            cd.showDialog();
                            int resp = cd.getResponse();
                            if (resp == ConfirmDialogOptions.YES) startUpdate(false, keyMD5);
                        }
                    } else if (response == ConfirmDialogOptions.CANCEL) releaseMenuItem.doClick();
                }
                // 已是最新版
                else if (!mute) {
                    ConfirmDialog d = new ConfirmDialog(THIS, String.format(I18n.getText("latestMsg"), latest, now) + updateInfo, I18n.getText("ok"));
                    d.showDialog();
                }
            } catch (Exception ex) {
                if (!mute) new TipDialog(THIS, I18n.getText("updateCheckFailedMsg")).showDialog();
            } finally {
                if (!mute) td.transitionClose();
            }
        });
    }

    // 初始化托盘
    private void initTray() {
        // 显示图片必须设置
        trayIconImg.setImageAutoSize(true);
        openMainFrameMenuItem.addActionListener(e -> {
            if (videoDialog != null || miniDialog != null) return;
            // 从托盘还原窗口
            setExtendedState(NORMAL);
            if (showSpectrum) openSpectrum();
            setVisible(true);
        });
        exitMenuItem.addActionListener(e -> {
            // 移除托盘图标、保存数据并退出
            exit();
        });
        trayPopupMenu.add(openMainFrameMenuItem);
        trayPopupMenu.addSeparator();
        trayPopupMenu.add(exitMenuItem);
        musicHallSearchButton.addFocusListener(new FocusAdapter() {
            @Override
            public void focusLost(FocusEvent e) {
                trayPopupMenu.setVisible(false);
            }
        });
        trayIconImg.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseReleased(MouseEvent e) {
                if (SwingUtilities.isLeftMouseButton(e)) {
                    if (videoDialog != null || miniDialog != null) return;
                    // 从托盘还原窗口
                    setExtendedState(NORMAL);
                    if (showSpectrum) openSpectrum();
                    setVisible(true);
                }
                // 右键弹出菜单
                else if (SwingUtilities.isRightMouseButton(e)) {
                    if (!e.isPopupTrigger()) return;
                    trayPopupMenu.showAtScreenPoint(e.getPoint());
                    musicHallSearchButton.requestFocus();
                }
            }
        });
    }

    // 初始化主菜单
    private void initMainMenu() {
        initOpenFile();
        initOpenDir();
        initIndividuationMenu();

        closeSong.setEnabled(false);
        closeSong.addActionListener(e -> unload(playbackPreferences.fadeStop));
        clearCache.addActionListener(e -> requestCacheClear(null));
        settingMenuItem.addActionListener(e -> new SettingDialog(THIS).showDialog());
        donateMenuItem.addActionListener(e -> new DonateDialog(THIS).showDialog());
        releaseMenuItem.addActionListener(e -> DesktopUtil.browse(SoftInfo.WEBSITE));
        updateMenuItem.addActionListener(e -> checkUpdate(false));
        helpMenuItem.addActionListener(e -> new GuideDialog(THIS).showDialog());
        aboutMenuItem.addActionListener(e -> new AboutDialog(THIS).showDialog());

        mainMenu.add(closeSong);
        mainMenu.add(clearCache);
        mainMenu.addSeparator();
        mainMenu.add(settingMenuItem);
        mainMenu.addSeparator();
        mainMenu.add(donateMenuItem);
        mainMenu.add(releaseMenuItem);
        mainMenu.add(updateMenuItem);
        mainMenu.add(helpMenuItem);
        mainMenu.add(aboutMenuItem);
    }

    // 打开文件
    private void initOpenFile() {
        // 添加歌曲菜单项也是同一个监听器
        addFileMenuItem.addActionListener(e -> {
            List<File> files = PathChooser.openFiles(THIS, I18n.getText("chooseTrackFile"), I18n.getText("audioFile"), Format.AUDIO_TYPE_SUPPORTED);
            if (files.isEmpty()) return;
            for (File file : files) addImportedTrack(file);
            refreshImportedTracks(musicList.getModel() == filterModel, files.size());
        });
    }

    // 打开歌曲文件夹
    private void initOpenDir() {
        // 添加歌曲文件夹菜单项也是同一个监听器
        addDirMenuItem.addActionListener(e -> {
            File dir = PathChooser.openDirectory(THIS, I18n.getText("chooseTrackFolder"), null);
            if (dir == null) return;
            globalExecutor.execute(() -> {
                File[] files = dir.listFiles(file -> file.isFile() && player.support(FileUtil.getSuffix(file)));
                SwingUtilities.invokeLater(() -> importTrackDirectory(dir, files));
            });
        });
    }

    // 确认文件夹可读后再更新目录和歌曲列表
    private void importTrackDirectory(File dir, File[] files) {
        if (files == null) {
            new TipDialog(THIS, I18n.getText("catalogNotFoundMsg"), true).showDialog();
            return;
        }
        ListModel<MusicResource> model = musicList.getModel();
        if (!musicListModel.isEmpty()) {
            ConfirmDialog dialog = new ConfirmDialog(THIS, I18n.getText("askRetainMusicListMsg"), I18n.getText("yes"), I18n.getText("no"), I18n.getText("cancel"));
            dialog.showDialog();
            int response = dialog.getResponse();
            if (response == ConfirmDialogOptions.NO) {
                musicList.setModel(emptyListModel);
                musicListModel.clear();
            } else if (response == ConfirmDialogOptions.CANCEL) return;
        }
        if (!catalogs.contains(dir)) catalogs.add(dir);
        for (File file : files) addImportedTrack(file);
        musicList.setModel(model);
        refreshImportedTracks(model == filterModel, files.length);
    }

    // 文件标签在后台读取，列表模型由 Swing 事件线程更新
    private void addImportedTrack(File file) {
        AudioFile audioFile = new AudioFile(file);
        globalExecutor.execute(() -> {
            MediaUtil.fillAudioFileInfo(audioFile);
            musicList.repaint();
        });
        musicListModel.addElement(audioFile);
    }

    // 导入完成后按当前筛选状态刷新歌曲列表及数量
    private void refreshImportedTracks(boolean filtered, int count) {
        filterPersonalMusic();
        if (!filtered) {
            musicList.setModel(musicListModel);
            countLabel.setFormattedText("totalMsg", musicList.getModel().getSize());
        }
        new TipDialog(THIS, String.format(I18n.getText("trackAdded"), count)).showDialog();
    }

    // 在计算弹窗位置之前重建快捷切换项，收藏优先，同一主题只出现一次
    private void refreshThemeMenu() {
        while (themePopupMenu.getComponentCount() > 3) themePopupMenu.remove(3);
        java.util.Set<String> ids = new java.util.LinkedHashSet<>(ThemeManager.favorites());
        ids.addAll(ThemeManager.recent());
        int count = 0;
        for (String id : ids) {
            Theme item = ThemeManager.byId(id);
            if (item == null || item == ThemeManager.current()) continue;
            if (count++ == 0) themePopupMenu.addSeparator();
            CustomMenuItem action = new CustomMenuItem();
            action.putClientProperty("html.disable", Boolean.TRUE);
            action.setText(StringUtil.shorten(item.getName(), 22));
            action.setForeground(ThemeManager.target().text);
            action.setIcon(ThemeIcon.dye(themeIcon, item.palette().accent));
            action.addActionListener(event -> changeTheme(item));
            themePopupMenu.add(action);
            if (count >= 5) break;
        }
    }

    // 初始化个性化菜单
    private void initIndividuationMenu() {
        // 自定义主题
        addThemeMenuItem.addActionListener(e -> customTheme());
        manageThemeMenuItem.addActionListener(e -> {
            ManageCustomThemeDialog dialog = new ManageCustomThemeDialog(THIS);
            dialog.showDialog();
        });
    }

    // 加载标签是否启用
    private void loadTabEnabledConfig(JSONObject config) {
        recommendTabEnabled = ConfigValues.flag(config, NavigationKeys.RECOMMEND_TAB_ENABLED, true);
        rankTabEnabled = ConfigValues.flag(config, NavigationKeys.RANK_TAB_ENABLED, true);
        playlistTabEnabled = ConfigValues.flag(config, NavigationKeys.PLAYLIST_TAB_ENABLED, true);
        albumTabEnabled = ConfigValues.flag(config, NavigationKeys.ALBUM_TAB_ENABLED, true);
        artistTabEnabled = ConfigValues.flag(config, NavigationKeys.ARTIST_TAB_ENABLED, true);
        radioTabEnabled = ConfigValues.flag(config, NavigationKeys.RADIO_TAB_ENABLED, true);
        mvTabEnabled = ConfigValues.flag(config, NavigationKeys.MV_TAB_ENABLED, true);
        userTabEnabled = ConfigValues.flag(config, NavigationKeys.USER_TAB_ENABLED, true);
    }

    // 存入标签是否启用
    private void putTabEnabledConfig(JSONObject config) {
        config.put(NavigationKeys.RECOMMEND_TAB_ENABLED, recommendTabEnabled);
        config.put(NavigationKeys.RANK_TAB_ENABLED, rankTabEnabled);
        config.put(NavigationKeys.PLAYLIST_TAB_ENABLED, playlistTabEnabled);
        config.put(NavigationKeys.ALBUM_TAB_ENABLED, albumTabEnabled);
        config.put(NavigationKeys.ARTIST_TAB_ENABLED, artistTabEnabled);
        config.put(NavigationKeys.RADIO_TAB_ENABLED, radioTabEnabled);
        config.put(NavigationKeys.MV_TAB_ENABLED, mvTabEnabled);
        config.put(NavigationKeys.USER_TAB_ENABLED, userTabEnabled);
    }

    // 主导航或音乐馆中的页面是否启用
    private boolean isNavigationTabEnabled(int index) {
        switch (index) {
            case TabIndex.RECOMMEND:
                return recommendTabEnabled;
            case TabIndex.NET_RANK:
                return rankTabEnabled;
            case TabIndex.NET_PLAYLIST:
                return playlistTabEnabled;
            case TabIndex.NET_ALBUM:
                return albumTabEnabled;
            case TabIndex.NET_ARTIST:
                return artistTabEnabled;
            case TabIndex.NET_RADIO:
                return radioTabEnabled;
            case TabIndex.NET_MV:
                return mvTabEnabled;
            case TabIndex.NET_USER:
                return userTabEnabled;
            default:
                return true;
        }
    }

    // 对调用方返回原有页面编号，供菜单、搜索和配置读写使用
    private int getSelectedTab() {
        return navigator.current();
    }

    private void selectTab(int route) {
        navigator.select(route);
    }

    private void selectMusicHallDetail(int route) {
        hallSearch.invalidate();
        navigator.detail(route);
    }

    // 两级导航共用原有启用设置，隐藏当前分类时返回有效页面
    public void updateTabVisibility() {
        int primaryIndex = tabbedPane.getSelectedIndex();
        for (int i = 0; i < tabbedPane.getTabCount(); i++) {
            setNavigationTabEnabled(tabbedPane, i, isNavigationTabEnabled(navigator.routeAt(i)));
        }
        int searchIndex = musicHallTabbedPane.getSelectedIndex();
        for (int i = 0; i < musicHallTabbedPane.getTabCount(); i++) {
            setNavigationTabEnabled(musicHallTabbedPane, i, isNavigationTabEnabled(TabIndex.NET_MUSIC + i));
        }
        if (searchIndex >= 0 && !musicHallTabbedPane.isEnabledAt(searchIndex)) musicHallTabbedPane.setSelectedIndex(0);
        if (primaryIndex >= 0 && !tabbedPane.isEnabledAt(primaryIndex)) selectTab(TabIndex.PERSONAL);
        musicHallTabbedPane.revalidate();
        musicHallTabbedPane.repaint();
        tabbedPane.revalidate();
        tabbedPane.repaint();
    }

    // 隐藏标签头并保留页面内容和原有编号
    private void setNavigationTabEnabled(CustomTabbedPane pane, int index, boolean enabled) {
        Component header = pane.getTabComponentAt(index);
        header.setEnabled(enabled);
        header.setVisible(enabled);
        pane.setEnabledAt(index, enabled);
    }

    // 主导航按当前语言的最长标题统一宽度，纯图标模式采用紧凑宽度
    public void updateTabSize() {
        int width = ScaleUtil.scale(showTabText ? 116 : 46);
        for (int i = 0; i < tabbedPane.getTabCount(); i++) {
            NavigationButton header = (NavigationButton) tabbedPane.getTabComponentAt(i);
            String title = I18n.getText(header.getName());
            tabbedPane.setTitleAt(i, title);
            header.setToolTipText(showTabText ? null : title);
            header.getAccessibleContext().setAccessibleName(title);
            header.setText(showTabText ? title : "");
            header.setHorizontalAlignment(showTabText ? SwingConstants.LEADING : SwingConstants.CENTER);
            header.setPreferredSize(null);
            width = Math.max(width, header.getPreferredSize().width);
        }
        for (int i = 0; i < tabbedPane.getTabCount(); i++) {
            tabbedPane.getTabComponentAt(i).setPreferredSize(new Dimension(width, ScaleUtil.scale(40)));
        }
        for (int i = 0; i < musicHallTabbedPane.getTabCount(); i++) {
            NavigationButton header = (NavigationButton) musicHallTabbedPane.getTabComponentAt(i);
            String title = I18n.getText(header.getName());
            musicHallTabbedPane.setTitleAt(i, title);
            header.setText(title);
        }
        if (navigator.category() >= TabIndex.NET_MUSIC && navigator.category() <= TabIndex.NET_USER)
            updateMusicHallSearchHint(navigator.category());
        musicHallTabbedPane.revalidate();
        tabbedPane.revalidate();
        tabbedPane.repaint();
    }

    // 主导航和各二级导航共用按钮样式，由层级决定图标、间距和选中标记
    private static NavigationButton createNavigationButton(String title, String iconKey, boolean secondary) {
        int iconSize = secondary ? IconSizes.SECONDARY_NAVIGATION : IconSizes.PRIMARY_NAVIGATION;
        NavigationButton button = new NavigationButton(title, ThemeIcon.load(iconKey, iconSize), secondary);
        button.setFocusable(false);
        button.setIconTextGap(ScaleUtil.scale(secondary ? 7 : 9));
        int vertical = secondary ? 6 : 7;
        int horizontal = secondary ? 9 : 11;
        button.setBorder(new HDEmptyBorder(vertical, horizontal, vertical, horizontal));
        return button;
    }

    // 将导航按钮与对应标签页绑定
    private void addNavigationTab(CustomTabbedPane pane, Component content, String titleKey, String iconKey) {
        String title = I18n.getText(titleKey);
        NavigationButton header = createNavigationButton(title, iconKey, pane != tabbedPane);
        header.setName(titleKey);
        int index = pane.getTabCount();
        pane.addTab(title, content);
        pane.setTabComponentAt(index, header);
        header.setSelected(index == pane.getSelectedIndex());
        header.addActionListener(e -> pane.setSelectedIndex(index));
    }

    // 搜索栏固定在音乐馆顶部，分类页只维护各自的结果和翻页控制
    private void initMusicHallSearch() {
        CustomBox searchBar = CustomBox.createHorizontalBox();
        searchBar.setBorder(new HDEmptyBorder(7, 12, 4, 12));
        musicHallBackButton.setPreferredSize(new HDDimension(32, 32));
        musicHallBackButton.setMinimumSize(musicHallBackButton.getPreferredSize());
        musicHallBackButton.setMaximumSize(musicHallBackButton.getPreferredSize());
        musicHallBackButton.setAlignmentY(Component.CENTER_ALIGNMENT);
        musicHallBackButton.updateIconTheme();
        musicHallBackButton.setToolTipText(I18n.getText("backwardTip"));
        musicHallBackButton.getAccessibleContext().setAccessibleName(I18n.getText("backwardTip"));
        musicHallBackButton.setEnabled(false);
        musicHallBackButton.addActionListener(e -> {
            CustomButton action = getMusicHallBackAction();
            if (action != null && action.isEnabled()) action.doClick(0);
        });
        musicHallSearchTextField.setPreferredSize(new HDDimension(260, 32));
        musicHallSearchTextField.setMaximumSize(new HDDimension(260, 32));
        musicHallSearchTextField.setMinimumSize(new HDDimension(100, 32));
        musicHallSearchTextField.setAlignmentY(Component.CENTER_ALIGNMENT);
        musicHallSearchButton.setPreferredSize(new HDDimension(32, 32));
        musicHallSearchButton.setAlignmentY(Component.CENTER_ALIGNMENT);
        musicHallSearchButton.updateIconTheme();
        musicHallSearchButton.setToolTipText(I18n.getText("searchTip"));
        musicHallSearchButton.getAccessibleContext().setAccessibleName(I18n.getText("searchTip"));
        musicHallSearchButton.addActionListener(e -> submitMusicHallSearch());
        musicHallSearchTextField.addActionListener(e -> submitMusicHallSearch());
        netPlaylistIdCheckBox.setForeground(ThemeManager.target().text);
        netPlaylistIdCheckBox.addItemListener(e -> {
            if (navigator.category() == TabIndex.NET_PLAYLIST) updateMusicHallSearchHint(TabIndex.NET_PLAYLIST);
        });
        playlistIdSlot = new PlaylistIdSlot();
        playlistIdSlot.setAlignmentY(Component.CENTER_ALIGNMENT);
        searchBar.add(musicHallBackButton);
        searchBar.add(CustomBox.createHorizontalStrut(ScaleUtil.scale(4)));
        searchBar.add(musicHallSearchTextField);
        searchBar.add(CustomBox.createHorizontalStrut(ScaleUtil.scale(4)));
        searchBar.add(musicHallSearchButton);
        searchBar.add(playlistIdSlot);
        searchBar.add(CustomBox.createHorizontalGlue());
        musicHallPanel.add(searchBar, BorderLayout.NORTH);
        musicHallPanel.add(musicHallTabbedPane, BorderLayout.CENTER);

        for (CustomButton action : musicHallBackActions) {
            action.addPropertyChangeListener("enabled", e -> updateMusicHallBackButton());
            action.addActionListener(e -> hallSearch.invalidate());
        }
        updateMusicHallSearchHint(TabIndex.NET_MUSIC);
    }

    // 共用按钮沿用当前搜索分类的返回行为和可用状态
    private CustomButton getMusicHallBackAction() {
        int index = getSelectedTab() - TabIndex.NET_MUSIC;
        return index >= 0 && index < musicHallBackActions.length ? musicHallBackActions[index] : null;
    }

    private void updateMusicHallBackButton() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::updateMusicHallBackButton);
            return;
        }
        CustomButton action = getMusicHallBackAction();
        musicHallBackButton.setEnabled(action != null && action.isEnabled());
    }

    // 分开跟踪音乐馆可见性和分类选择，返回已选分类时保留原结果
    private void syncMusicHallSearchNavigation(boolean categoryEvent) {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> syncMusicHallSearchNavigation(false));
            return;
        }
        boolean visible = tabbedPane.getSelectedComponent() == musicHallPanel;
        Navigator.Change change = navigator.update(categoryEvent);
        if (change == Navigator.Change.NONE) return;
        int route = navigator.category();
        boolean search = change == Navigator.Change.SEARCH;
        long version = hallSearch.invalidate();
        if (searchSuggestionTimer != null) searchSuggestionTimer.stop();
        updateMusicHallBackButton();
        playlistIdSlot.setRevealed(visible && route == TabIndex.NET_PLAYLIST);
        if (!visible) return;
        updateMusicHallSearchHint(route);
        if (search && !getMusicHallKeyword().isEmpty()) SwingUtilities.invokeLater(() -> {
            if (hallSearch.current(version) && getSelectedTab() == route) submitMusicHallSearch();
        });
    }

    private void updateMusicHallSearchHint(int route) {
        String hintKey = route == TabIndex.NET_MUSIC ? "musicHallTrackHint"
                : route == TabIndex.NET_PLAYLIST && netPlaylistIdCheckBox.isSelected() ? "playlistId"
                : musicHallTabbedPane.getTabComponentAt(route - TabIndex.NET_MUSIC).getName();
        String hint = I18n.getText(hintKey);
        musicHallSearchTextField.setHintText(hint);
        musicHallSearchTextField.getAccessibleContext().setAccessibleName(hint);
    }

    // 只将实际输入作为搜索词，过滤占位提示和全空白输入
    private String getMusicHallKeyword() {
        if (musicHallSearchTextField.isHintHolding()) return "";
        String keyword = musicHallSearchTextField.getText().trim();
        return StringUtil.shortenBlank(keyword).trim().isEmpty() ? "" : keyword;
    }

    private void submitMusicHallSearch() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::submitMusicHallSearch);
            return;
        }
        int route = getSelectedTab();
        String keyword = getMusicHallKeyword();
        if (keyword.isEmpty() || !isNavigationTabEnabled(route)) return;
        switch (route) {
            case TabIndex.NET_MUSIC:
                searchMusicHallTracks(keyword);
                break;
            case TabIndex.NET_PLAYLIST:
                searchMusicHallPlaylists(keyword);
                break;
            case TabIndex.NET_ALBUM:
                searchMusicHallAlbums(keyword);
                break;
            case TabIndex.NET_ARTIST:
                searchMusicHallArtists(keyword);
                break;
            case TabIndex.NET_RADIO:
                searchMusicHallRadios(keyword);
                break;
            case TabIndex.NET_MV:
                searchMusicHallMvs(keyword);
                break;
            case TabIndex.NET_USER:
                searchMusicHallUsers(keyword);
                break;
        }
    }

    private DialogButton historyButton(String keyword, CustomPanel entries) {
        DialogButton item = new DialogButton(keyword, ThemeManager.target().text, true);
        item.addActionListener(e -> searchMusicHallKeyword(keyword));
        item.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseReleased(MouseEvent e) {
                if (!SwingUtilities.isRightMouseButton(e)) return;
                entries.remove(item);
                entries.revalidate();
                entries.repaint();
            }
        });
        item.setToolTipText(I18n.getText("removeHistoryKeywordTip"));
        return item;
    }

    private void recordMusicHallSearch(String keyword, HistorySearchType type, CustomPanel history, CustomPanel entries) {
        removeKeywordInHistorySearch(keyword, type);
        entries.add(historyButton(keyword, entries), 0);
        if (entries.getComponentCount() > maxSearchHistoryCount) entries.remove(entries.getComponentCount() - 1);
        history.revalidate();
        history.repaint();
    }

    private void searchMusicHallKeyword(String keyword) {
        musicHallSearchTextField.setText(keyword);
        musicHallSearchTextField.requestFocus();
        submitMusicHallSearch();
    }

    private void searchMusicHallTracks(String keyword) {
        recordMusicHallSearch(keyword, HistorySearchType.NET_MUSIC, netMusicHistorySearchPanel, netMusicHistorySearchInnerPanel2);
        loadTrackPage(keyword, 1);
    }

    // 查询启动前冻结所有筛选项，完成后只应用仍属于当前页面的结果。
    private void loadTrackPage(String keyword, int page) {
        SearchQuery query = new SearchQuery(keyword, netMusicSourceComboBox.getSelectedIndex(), page, limit,
                netMusicSearchTypeComboBox.getSelectedIndex(), (String) netMusicSearchSubTypeComboBox.getSelectedItem(), false);
        hallPage.tracks(query, result -> {
            if (query.program() && netMusicSearchSubTypeComboBox.getItemCount() == 0) {
                addingProgramSearchTags = true;
                try {
                    for (String tag : Tags.PROGRAM_SEARCH.names(NetResourceSource.ME))
                        netMusicSearchSubTypeComboBox.addItem(tag);
                } finally {
                    addingProgramSearchTags = false;
                }
            }
            currMusicMusicInfo = null;
            netMusicCurrKeyword = keyword;
            netMusicCurrPage = page;
            netMusicMaxPage = PageUtil.totalPageAtLeastOne(result.total, limit);
            netMusicCountLabel.setFormattedText("paginationMsg", page, netMusicMaxPage);
            netMusicSourceComboBox.setVisible(true);
            netMusicSearchTypeComboBox.setVisible(true);
            netMusicSearchSubTypeComboBox.setVisible(query.program());
            hallPage.reset(netLeftBox, null, netMusicToolBar, netMusicBackwardButton, netMusicCountPanel);
            hallPage.showResults(result.data, netMusicList, netMusicListModel, netLeftBox,
                    netMusicKeywordsPanelScrollPane, netMusicScrollPane, null);
        });
    }

    private void searchMusicHallPlaylists(String keyword) {
        recordMusicHallSearch(keyword, HistorySearchType.NET_PLAYLIST, netPlaylistHistorySearchPanel, netPlaylistHistorySearchInnerPanel2);
        loadPlaylistPage(keyword, 1, netPlaylistIdCheckBox.isSelected());
    }

    // 首次搜索和翻页共用请求快照，结果有效时才替换当前分类。
    private void loadPlaylistPage(String keyword, int page, boolean byId) {
        int source = netPlaylistSourceComboBox.getSelectedIndex();
        hallSearch.submit(new SearchQuery(keyword, source, page, limit, MusicSearchType.NORMAL, null, byId), () -> byId ? details.getPlaylistInfo(source, keyword)
                : searches.searchPlaylists(source, keyword, page, limit), result -> {
            clearRequestForPlaylist();
            netPlaylistCurrKeyword = keyword;
            netPlaylistSearchById = byId;
            netPlaylistPlayAllButton.setVisible(false);
            netPlaylistSourceComboBox.setVisible(true);
            hallPage.reset(netPlaylistLeftBox, playlistListBox, netPlaylistToolBar, netPlaylistBackwardButton, netPlaylistCountPanel);
            renderPlaylistPage(page, result);
        });
    }

    // 搜索和关联资源共用分页显示，保留各自的工具栏状态。
    private void renderPlaylistPage(int page, CommonResult<NetPlaylistInfo> result) {
        netPlaylistCurrPage = page;
        netPlaylistMaxPage = PageUtil.totalPageAtLeastOne(result.total, limit);
        netPlaylistCountLabel.setFormattedText("paginationMsg", page, netPlaylistMaxPage);
        netPlaylistCountPanel.setVisible(true);
        hallPage.showResults(result.data, netPlaylistList, netPlaylistListModel, netPlaylistLeftBox,
                netPlaylistKeywordsPanelScrollPane, netPlaylistScrollPane, NetPlaylistInfo::setInvokeLater);
    }

    private void searchMusicHallAlbums(String keyword) {
        recordMusicHallSearch(keyword, HistorySearchType.NET_ALBUM, netAlbumHistorySearchPanel, netAlbumHistorySearchInnerPanel2);
        loadAlbumPage(keyword, 1);
    }

    // 首次搜索和翻页共用请求快照，结果有效时才替换当前分类。
    private void loadAlbumPage(String keyword, int page) {
        int source = netAlbumSourceComboBox.getSelectedIndex();
        hallSearch.submit(new SearchQuery(keyword, source, page, limit), () -> searches.searchAlbums(source, keyword, page, limit), result -> {
            clearRequestForAlbum();
            netAlbumCurrKeyword = keyword;
            netAlbumPlayAllButton.setVisible(false);
            netAlbumSourceComboBox.setVisible(true);
            hallPage.reset(netAlbumLeftBox, albumListBox, netAlbumToolBar, netAlbumBackwardButton, netAlbumCountPanel);
            renderAlbumPage(page, result);
        });
    }

    // 搜索和关联资源共用分页显示，保留各自的工具栏状态。
    private void renderAlbumPage(int page, CommonResult<NetAlbumInfo> result) {
        netAlbumCurrPage = page;
        netAlbumMaxPage = PageUtil.totalPageAtLeastOne(result.total, limit);
        netAlbumCountLabel.setFormattedText("paginationMsg", page, netAlbumMaxPage);
        netAlbumCountPanel.setVisible(true);
        hallPage.showResults(result.data, netAlbumList, netAlbumListModel, netAlbumLeftBox,
                netAlbumKeywordsPanelScrollPane, netAlbumScrollPane, NetAlbumInfo::setInvokeLater);
    }

    private void searchMusicHallArtists(String keyword) {
        recordMusicHallSearch(keyword, HistorySearchType.NET_ARTIST, netArtistHistorySearchPanel, netArtistHistorySearchInnerPanel2);
        loadArtistPage(keyword, 1);
    }

    // 首次搜索和翻页共用请求快照，结果有效时才替换当前分类。
    private void loadArtistPage(String keyword, int page) {
        int source = netArtistSourceComboBox.getSelectedIndex();
        hallSearch.submit(new SearchQuery(keyword, source, page, limit), () -> searches.searchArtists(source, keyword, page, limit), result -> {
            clearRequestForArtist();
            netArtistCurrKeyword = keyword;
            netArtistPlayAllButton.setVisible(false);
            netArtistSourceComboBox.setVisible(true);
            hallPage.reset(netArtistLeftBox, artistListBox, netArtistToolBar, netArtistBackwardButton, netArtistCountPanel);
            renderArtistPage(page, result);
        });
    }

    // 搜索和关联资源共用分页显示，保留各自的工具栏状态。
    private void renderArtistPage(int page, CommonResult<NetArtistInfo> result) {
        netArtistCurrPage = page;
        netArtistMaxPage = PageUtil.totalPageAtLeastOne(result.total, limit);
        netArtistCountLabel.setFormattedText("paginationMsg", page, netArtistMaxPage);
        netArtistCountPanel.setVisible(true);
        hallPage.showResults(result.data, netArtistList, netArtistListModel, netArtistLeftBox,
                netArtistKeywordsPanelScrollPane, netArtistScrollPane, NetArtistInfo::setInvokeLater);
    }

    private void searchMusicHallRadios(String keyword) {
        recordMusicHallSearch(keyword, HistorySearchType.NET_RADIO, netRadioHistorySearchPanel, netRadioHistorySearchInnerPanel2);
        loadRadioPage(keyword, 1);
    }

    // 首次搜索和翻页共用请求快照，结果有效时才替换当前分类。
    private void loadRadioPage(String keyword, int page) {
        int source = netRadioSourceComboBox.getSelectedIndex();
        hallSearch.submit(new SearchQuery(keyword, source, page, limit), () -> searches.searchRadios(source, keyword, page, limit), result -> {
            clearRequestForRadio();
            netRadioCurrKeyword = keyword;
            netRadioPlayAllButton.setVisible(false);
            netRadioSourceComboBox.setVisible(true);
            netRadioSortTypeComboBox.setVisible(false);
            hallPage.reset(netRadioLeftBox, radioListBox, netRadioToolBar, netRadioBackwardButton, netRadioCountPanel);
            renderRadioPage(page, result);
        });
    }

    // 搜索和关联资源共用分页显示，保留各自的工具栏状态。
    private void renderRadioPage(int page, CommonResult<NetRadioInfo> result) {
        netRadioCurrPage = page;
        netRadioMaxPage = PageUtil.totalPageAtLeastOne(result.total, limit);
        netRadioCountLabel.setFormattedText("paginationMsg", page, netRadioMaxPage);
        netRadioCountPanel.setVisible(true);
        hallPage.showResults(result.data, netRadioList, netRadioListModel, netRadioLeftBox,
                netRadioKeywordsPanelScrollPane, netRadioScrollPane, NetRadioInfo::setInvokeLater);
    }

    private void searchMusicHallMvs(String keyword) {
        recordMusicHallSearch(keyword, HistorySearchType.NET_MV, netMvHistorySearchPanel, netMvHistorySearchInnerPanel2);
        loadMvPage(keyword, 1, "");
    }

    // 首次搜索和翻页共用请求快照，结果有效时才替换当前分类。
    private void loadMvPage(String keyword, int page, String cursor) {
        int source = netMvSourceComboBox.getSelectedIndex();
        hallSearch.submit(new SearchQuery(keyword, source, page, limit, cursor), () -> searches.searchMvs(source, keyword, page, limit, cursor), result -> {
            clearRequestForMv();
            netMvCurrKeyword = keyword;
            netMvSourceComboBox.setVisible(true);
            netMvSortTypeComboBox.setVisible(false);
            hallPage.reset(netMvLeftBox, null, netMvToolBar, netMvBackwardButton, netMvCountPanel);
            renderMvPage(page, result);
        });
    }

    // 搜索和关联资源共用分页显示，保留各自的工具栏状态。
    private void renderMvPage(int page, CommonResult<NetMvInfo> result) {
        netMvCurrPage = page;
        mvCursor = result.cursor;
        netMvMaxPage = PageUtil.totalPageAtLeastOne(result.total, limit);
        netMvCountLabel.setFormattedText("paginationMsg", page, netMvMaxPage);
        netMvCountPanel.setVisible(true);
        hallPage.showResults(result.data, netMvList, netMvListModel, netMvLeftBox,
                netMvKeywordsPanelScrollPane, netMvScrollPane, NetMvInfo::setInvokeLater);
    }

    private void searchMusicHallUsers(String keyword) {
        recordMusicHallSearch(keyword, HistorySearchType.NET_USER, netUserHistorySearchPanel, netUserHistorySearchInnerPanel2);
        loadUserPage(keyword, 1);
    }

    // 首次搜索和翻页共用请求快照，结果有效时才替换当前分类。
    private void loadUserPage(String keyword, int page) {
        int source = netUserSourceComboBox.getSelectedIndex();
        hallSearch.submit(new SearchQuery(keyword, source, page, limit), () -> searches.searchUsers(source, keyword, page, limit), result -> {
            clearRequestForUser();
            netUserCurrKeyword = keyword;
            netUserPlayAllButton.setVisible(false);
            netUserSourceComboBox.setVisible(true);
            netUserRecordTypeComboBox.setVisible(false);
            hallPage.reset(netUserLeftBox, userListBox, netUserToolBar, netUserBackwardButton, netUserCountPanel);
            renderUserPage(page, result);
        });
    }

    // 搜索和关联资源共用分页显示，保留各自的工具栏状态。
    private void renderUserPage(int page, CommonResult<NetUserInfo> result) {
        netUserCurrPage = page;
        netUserMaxPage = PageUtil.totalPageAtLeastOne(result.total, limit);
        netUserCountLabel.setFormattedText("paginationMsg", page, netUserMaxPage);
        netUserCountPanel.setVisible(true);
        hallPage.showResults(result.data, netUserList, netUserListModel, netUserLeftBox,
                netUserKeywordsPanelScrollPane, netUserScrollPane, NetUserInfo::setInvokeLater);
    }

    // 给歌单 ID 选项同时过渡占位宽度和透明度
    private final class PlaylistIdSlot extends CustomPanel {
        private final int gap = ScaleUtil.scale(10);
        private final OpacityTransition reveal = new OpacityTransition(this, this::refreshReveal);
        private boolean revealed;

        private PlaylistIdSlot() {
            super(null);
            add(netPlaylistIdCheckBox);
            setVisible(false);
        }

        private void setRevealed(boolean visible) {
            revealed = visible;
            netPlaylistIdCheckBox.setEnabled(visible);
            if (visible) setVisible(true);
            reveal.transitionTo(visible);
        }

        private void refreshReveal() {
            if (!revealed && reveal.getProgress() == 0) setVisible(false);
            revalidate();
            repaint();
        }

        @Override
        public Dimension getPreferredSize() {
            Dimension size = netPlaylistIdCheckBox.getPreferredSize();
            return new Dimension(Math.round((size.width + gap) * reveal.getProgress()), size.height);
        }

        @Override
        public Dimension getMinimumSize() {
            return new Dimension(0, getPreferredSize().height);
        }

        @Override
        public Dimension getMaximumSize() {
            return getPreferredSize();
        }

        @Override
        public void doLayout() {
            Dimension size = netPlaylistIdCheckBox.getPreferredSize();
            netPlaylistIdCheckBox.setBounds(gap, (getHeight() - size.height) / 2, size.width, size.height);
        }

        @Override
        protected void paintChildren(Graphics g) {
            Graphics2D canvas = (Graphics2D) g.create();
            GraphicsUtil.srcOver(canvas, reveal.getProgress());
            super.paintChildren(canvas);
            canvas.dispose();
        }
    }

    // 初始化主导航和音乐馆的搜索分类
    private void initTabbedPane() {
        addNavigationTab(musicHallTabbedPane, netLeftBox, "musicCollection", "media.track");
        addNavigationTab(musicHallTabbedPane, netPlaylistLeftBox, "netPlaylist", "media.playlist");
        addNavigationTab(musicHallTabbedPane, netAlbumLeftBox, "netAlbum", "media.album");
        addNavigationTab(musicHallTabbedPane, netArtistLeftBox, "netArtist", "media.artist");
        addNavigationTab(musicHallTabbedPane, netRadioLeftBox, "netRadio", "media.radio");
        addNavigationTab(musicHallTabbedPane, netMvLeftBox, "netMv", "media.video");
        addNavigationTab(musicHallTabbedPane, netUserLeftBox, "netUser", "media.user");

        addNavigationTab(tabbedPane, leftBox, "personalMusic", "nav.library");
        addNavigationTab(tabbedPane, recommendLeftBox, "netRecommend", "nav.discover");
        addNavigationTab(tabbedPane, netRankLeftBox, "netRank", "media.chart");
        initMusicHallSearch();
        addNavigationTab(tabbedPane, musicHallPanel, "netMusic", "nav.hall");
        addNavigationTab(tabbedPane, downloadLeftBox, "downloadManagement", "nav.downloads");
        addNavigationTab(tabbedPane, playQueueLeftBox, "playQueue", "player.queue");

        tabbedPane.setUI(new CustomTabbedPaneUI());
        musicHallTabbedPane.setUI(new CustomTabbedPaneUI());
        updateTabSize();

        // 两级导航共用页面切换逻辑，后台切换音乐馆分类时不刷新当前其他页面
        ChangeListener tabChanged = e -> {
            boolean categoryEvent = e.getSource() == musicHallTabbedPane;
            boolean musicHallSelected = tabbedPane.getSelectedComponent() == musicHallPanel;
            syncMusicHallSearchNavigation(categoryEvent);
            if (categoryEvent && !musicHallSelected) return;
            Theme theme = ThemeManager.displayed();
            if (e.getSource() == tabbedPane) updateTabUI(tabbedPane, theme);
            if (musicHallSelected) updateTabUI(musicHallTabbedPane, theme);
            int selectedIndex = getSelectedTab();
            if (selectedIndex != TabIndex.RECOMMEND) recommendationPage.cancel();
            // 个人音乐
            if (selectedIndex == TabIndex.PERSONAL) {
                int index = collectionTabbedPane.getSelectedIndex();

                DefaultListModel model = null;
                if (currPersonalMusicTab == PersonalMusicTabIndex.LOCAL_MUSIC) model = musicListModel;
                else if (currPersonalMusicTab == PersonalMusicTabIndex.HISTORY) model = historyModel;
                else if (currPersonalMusicTab == PersonalMusicTabIndex.COLLECTION) {
                    if (index == CollectionTabIndex.MUSIC) model = collectionModel;
                    else if (index == CollectionTabIndex.PLAYLIST) model = playlistCollectionModel;
                    else if (index == CollectionTabIndex.ALBUM) model = albumCollectionModel;
                    else if (index == CollectionTabIndex.ARTIST) model = artistCollectionModel;
                    else if (index == CollectionTabIndex.RADIO) model = radioCollectionModel;
                    else if (index == CollectionTabIndex.MV) model = mvCollectionModel;
                    else if (index == CollectionTabIndex.RANK) model = rankCollectionModel;
                    else if (index == CollectionTabIndex.USER) model = userCollectionModel;
                }
                boolean modelEmpty = model.isEmpty();

                if (currPersonalMusicTab != PersonalMusicTabIndex.COLLECTION) {
                    if (modelEmpty) {
                        leftBox.remove(musicScrollPane);
                        leftBox.add(emptyHintPanel);
                    } else {
                        musicList.setModel(model);
                        leftBox.remove(emptyHintPanel);
                        leftBox.add(musicScrollPane);
                    }
                } else if (index == CollectionTabIndex.MUSIC) {
                    if (modelEmpty) {
                        musicCollectionLeftBox.remove(musicScrollPane);
                        musicCollectionLeftBox.add(emptyHintPanel);
                    } else {
                        musicCollectionLeftBox.remove(emptyHintPanel);
                        musicCollectionLeftBox.add(musicScrollPane);
                    }
                } else {
                    CustomBox box = null;
                    if (index == CollectionTabIndex.PLAYLIST) box = playlistCollectionLeftBox;
                    else if (index == CollectionTabIndex.ALBUM) box = albumCollectionLeftBox;
                    else if (index == CollectionTabIndex.ARTIST) box = artistCollectionLeftBox;
                    else if (index == CollectionTabIndex.RADIO) box = radioCollectionLeftBox;
                    else if (index == CollectionTabIndex.MV) box = mvCollectionLeftBox;
                    else if (index == CollectionTabIndex.RANK) box = rankCollectionLeftBox;
                    else if (index == CollectionTabIndex.USER) box = userCollectionLeftBox;
                    if (modelEmpty) {
                        box.remove(collectionScrollPane);
                        box.add(emptyHintPanel);
                    } else {
                        collectionList.setModel(model);
                        box.remove(emptyHintPanel);
                        box.add(collectionScrollPane);
                    }
                }

                if (!filterTextField.isHintHolding()) filterPersonalMusic();

                if (collectionBackwardButton.isShowing()) {
                    if (index == CollectionTabIndex.PLAYLIST) {
                        // 显示收藏歌单的歌曲列表
                        netMusicList.setModel(netMusicListForPlaylistCollectionModel);
                    } else if (index == CollectionTabIndex.ALBUM) {
                        // 显示收藏专辑的歌曲列表
                        netMusicList.setModel(netMusicListForAlbumCollectionModel);
                    } else if (index == CollectionTabIndex.ARTIST) {
                        // 显示收藏歌手的歌曲列表
                        netMusicList.setModel(netMusicListForArtistCollectionModel);
                    } else if (index == CollectionTabIndex.RADIO) {
                        // 显示收藏电台的歌曲列表
                        netMusicList.setModel(netMusicListForRadioCollectionModel);
                    } else if (index == CollectionTabIndex.RANK) {
                        // 显示收藏榜单的歌曲列表
                        netMusicList.setModel(netMusicListForRankCollectionModel);
                    } else if (index == CollectionTabIndex.USER) {
                        // 显示收藏用户的歌曲列表
                        netMusicList.setModel(netMusicListForUserCollectionModel);
                    }
                    checkDescriptionCollectionStatus(collectionItemDescriptionCollectionButton, collectionItemListBox.resource());
                    if (netMusicList.getModel().getSize() == 0) {
                        collectionItemListCountBox.remove(netMusicScrollPane);
                        collectionItemListCountBox.add(emptyHintPanel);
                    } else {
                        collectionItemListCountBox.remove(emptyHintPanel);
                        collectionItemListCountBox.add(netMusicScrollPane);
                    }

                    collectionLeftBox.add(collectionItemListBox);
                }
            }
            // 在线音乐
            else if (selectedIndex == TabIndex.NET_MUSIC) {
                updateRenderer(netMusicList);
                netMusicList.setModel(netMusicListModel);
                // 首次切到在线音乐标签页时加载热搜
                if (netMusicListModel.isEmpty()) {
                    netLeftBox.remove(netMusicScrollPane);
                    netLeftBox.add(netMusicKeywordsPanelScrollPane);
                }
                if (netMusicHotSearchInnerPanel2.getComponentCount() == 0 && !hotSearchProcessing) {
                    hotSearchProcessing = true;
                    globalExecutor.execute(() -> updateHotSearch());
                } else if (!netMusicListModel.isEmpty()) {
                    netLeftBox.remove(netMusicKeywordsPanelScrollPane);
                    netLeftBox.add(netMusicScrollPane);
                }
            }
            // 在线歌单音乐
            else if (selectedIndex == TabIndex.NET_PLAYLIST) {
                // 显示歌单的歌曲列表
                if (netPlaylistLeftBox.getComponent(netPlaylistLeftBox.getComponentCount() - 1) == playlistListBox) {
                    updateRenderer(netMusicList);
                    netMusicList.setModel(netMusicListForPlaylistModel);
                    checkDescriptionCollectionStatus(playlistDescriptionCollectionButton, playlistListBox.resource());
                    if (netMusicListForPlaylistModel.isEmpty()) playlistListCountBox.add(emptyHintPanel);
                    else playlistListCountBox.add(netMusicScrollPane);

                    netPlaylistLeftBox.add(playlistListBox);
                }
                // 显示歌单列表
                else if (netPlaylistBackwardButton.isEnabled()) {
                    netPlaylistLeftBox.remove(playlistListBox);
                    if (netPlaylistListModel.isEmpty()) netPlaylistLeftBox.add(emptyHintPanel);
                    else netPlaylistLeftBox.add(netPlaylistScrollPane);
                }
                // 显示关键词面板
                else {
                    netPlaylistLeftBox.remove(netPlaylistScrollPane);
                    netPlaylistLeftBox.add(netPlaylistKeywordsPanelScrollPane);
                }
            }
            // 在线专辑音乐
            else if (selectedIndex == TabIndex.NET_ALBUM) {
                // 显示专辑的歌曲列表
                if (netAlbumLeftBox.getComponent(netAlbumLeftBox.getComponentCount() - 1) == albumListBox) {
                    updateRenderer(netMusicList);
                    netMusicList.setModel(netMusicListForAlbumModel);
                    checkDescriptionCollectionStatus(albumDescriptionCollectionButton, albumListBox.resource());
                    if (netMusicListForAlbumModel.isEmpty()) albumListCountBox.add(emptyHintPanel);
                    else albumListCountBox.add(netMusicScrollPane);

                    netAlbumLeftBox.add(albumListBox);
                }
                // 显示专辑列表
                else if (netAlbumBackwardButton.isEnabled()) {
                    netAlbumLeftBox.remove(albumListBox);
                    if (netAlbumListModel.isEmpty()) netAlbumLeftBox.add(emptyHintPanel);
                    else netAlbumLeftBox.add(netAlbumScrollPane);
                }
                // 显示关键词面板
                else {
                    netAlbumLeftBox.remove(netAlbumScrollPane);
                    netAlbumLeftBox.add(netAlbumKeywordsPanelScrollPane);
                }
            }
            // 歌手音乐
            else if (selectedIndex == TabIndex.NET_ARTIST) {
                // 显示歌手的歌曲列表
                if (netArtistLeftBox.getComponent(netArtistLeftBox.getComponentCount() - 1) == artistListBox) {
                    updateRenderer(netMusicList);
                    netMusicList.setModel(netMusicListForArtistModel);
                    checkDescriptionCollectionStatus(artistDescriptionCollectionButton, artistListBox.resource());
                    if (netMusicListForArtistModel.isEmpty()) artistListCountBox.add(emptyHintPanel);
                    else artistListCountBox.add(netMusicScrollPane);

                    netArtistLeftBox.add(artistListBox);
                }
                // 显示歌手列表
                else if (netArtistBackwardButton.isEnabled()) {
                    netArtistLeftBox.remove(artistListBox);
                    if (netArtistListModel.isEmpty()) netArtistLeftBox.add(emptyHintPanel);
                    else netArtistLeftBox.add(netArtistScrollPane);
                }
                // 显示关键词面板
                else {
                    netArtistLeftBox.remove(netArtistScrollPane);
                    netArtistLeftBox.add(netArtistKeywordsPanelScrollPane);
                }
            }
            // 电台音乐
            else if (selectedIndex == TabIndex.NET_RADIO) {
                // 显示电台的歌曲列表
                if (netRadioLeftBox.getComponent(netRadioLeftBox.getComponentCount() - 1) == radioListBox) {
                    updateRenderer(netMusicList);
                    netMusicList.setModel(netMusicListForRadioModel);
                    checkDescriptionCollectionStatus(radioDescriptionCollectionButton, radioListBox.resource());
                    if (netMusicListForRadioModel.isEmpty()) radioListCountBox.add(emptyHintPanel);
                    else radioListCountBox.add(netMusicScrollPane);

                    netRadioLeftBox.add(radioListBox);
                }
                // 显示电台列表
                else if (netRadioBackwardButton.isEnabled()) {
                    netRadioLeftBox.remove(radioListBox);
                    if (netRadioListModel.isEmpty()) netRadioLeftBox.add(emptyHintPanel);
                    else netRadioLeftBox.add(netRadioScrollPane);
                }
                // 显示关键词面板
                else {
                    netRadioLeftBox.remove(netRadioScrollPane);
                    netRadioLeftBox.add(netRadioKeywordsPanelScrollPane);
                }
            }
            // MV
            else if (selectedIndex == TabIndex.NET_MV) {
                if (netMvBackwardButton.isEnabled()) {
                    if (netMvListModel.isEmpty()) netMvLeftBox.add(emptyHintPanel);
                    else netMvLeftBox.add(netMvScrollPane);
                } else {
                    netMvLeftBox.remove(netMvScrollPane);
                    netMvLeftBox.add(netMvKeywordsPanelScrollPane);
                }
            }
            // 榜单音乐
            else if (selectedIndex == TabIndex.NET_RANK) {
                if (netRankListModel.isEmpty()) {
                    getRankGoPage(netRankCurrPage);
                    return;
                }
                // 显示榜单的歌曲列表
                if (netRankLeftBox.getComponent(netRankLeftBox.getComponentCount() - 1) == rankListBox) {
                    netMusicList.setModel(netMusicListForRankModel);
                    checkDescriptionCollectionStatus(rankDescriptionCollectionButton, rankListBox.resource());
                    if (netMusicListForRankModel.isEmpty()) rankListCountBox.add(emptyHintPanel);
                    else rankListCountBox.add(netMusicScrollPane);

                    netRankLeftBox.add(rankListBox);
                }
                // 显示榜单列表
                else {
                    netRankLeftBox.remove(rankListBox);
                    if (netRankListModel.isEmpty()) netRankLeftBox.add(emptyHintPanel);
                    else netRankLeftBox.add(netRankScrollPane);
                }
            }
            // 用户音乐
            else if (selectedIndex == TabIndex.NET_USER) {
                // 显示用户的歌曲列表
                if (netUserLeftBox.getComponent(netUserLeftBox.getComponentCount() - 1) == userListBox) {
                    updateRenderer(netMusicList);
                    netMusicList.setModel(netMusicListForUserModel);
                    checkDescriptionCollectionStatus(userDescriptionCollectionButton, userListBox.resource());
                    if (netMusicListForUserModel.isEmpty()) userListCountBox.add(emptyHintPanel);
                    else userListCountBox.add(netMusicScrollPane);

                    netUserLeftBox.add(userListBox);
                }
                // 显示用户列表
                else if (netUserBackwardButton.isEnabled()) {
                    netUserLeftBox.remove(userListBox);
                    if (netUserListModel.isEmpty()) netUserLeftBox.add(emptyHintPanel);
                    else netUserLeftBox.add(netUserScrollPane);
                }
                // 显示关键词面板
                else {
                    netUserLeftBox.remove(netUserScrollPane);
                    netUserLeftBox.add(netUserKeywordsPanelScrollPane);
                }
            }
            // 推荐
            else if (selectedIndex == TabIndex.RECOMMEND) {
                if (currRecommendTab == -1) {
                    if (preRecommendTab == RecommendTabIndex.PLAYLIST_RECOMMEND) playlistRecommendButton.doClick();
                    else if (preRecommendTab == RecommendTabIndex.HIGH_QUALITY_PLAYLIST_RECOMMEND)
                        highQualityPlaylistButton.doClick();
                    else if (preRecommendTab == RecommendTabIndex.HOT_MUSIC_RECOMMEND) hotMusicButton.doClick();
                    else if (preRecommendTab == RecommendTabIndex.NEW_MUSIC_RECOMMEND) newMusicButton.doClick();
                    else if (preRecommendTab == RecommendTabIndex.NEW_ALBUM_RECOMMEND)
                        newAlbumRecommendButton.doClick();
                    else if (preRecommendTab == RecommendTabIndex.ARTIST_LIST_RECOMMEND)
                        artistListRecommendButton.doClick();
                    else if (preRecommendTab == RecommendTabIndex.NEW_RADIO_RECOMMEND)
                        newRadioRecommendButton.doClick();
                    else if (preRecommendTab == RecommendTabIndex.HOT_RADIO_RECOMMEND)
                        hotRadioRecommendButton.doClick();
                    else if (preRecommendTab == RecommendTabIndex.PROGRAM_RECOMMEND) programRecommendButton.doClick();
                    else if (preRecommendTab == RecommendTabIndex.MV_RECOMMEND) mvRecommendButton.doClick();
                    return;
                }
                recommendationPage.resume();
                // 加载推荐歌单/专辑/歌手/电台
                if (currRecommendTab != RecommendTabIndex.NEW_MUSIC_RECOMMEND
                        && currRecommendTab != RecommendTabIndex.HOT_MUSIC_RECOMMEND
                        && currRecommendTab != RecommendTabIndex.PROGRAM_RECOMMEND) {
                    if (recommendBackwardButton.isEnabled()) {
                        // 显示歌单的歌曲列表
                        if (currRecommendTab == RecommendTabIndex.PLAYLIST_RECOMMEND
                                || currRecommendTab == RecommendTabIndex.HIGH_QUALITY_PLAYLIST_RECOMMEND) {
                            netMusicList.setModel(netMusicListForPlaylistRecommendModel);
                        }
                        // 显示专辑的歌曲列表
                        else if (currRecommendTab == RecommendTabIndex.NEW_ALBUM_RECOMMEND) {
                            netMusicList.setModel(netMusicListForAlbumRecommendModel);
                        }
                        // 显示歌手的歌曲列表
                        else if (currRecommendTab == RecommendTabIndex.ARTIST_LIST_RECOMMEND) {
                            netMusicList.setModel(netMusicListForArtistRecommendModel);
                        }
                        // 显示电台的歌曲列表
                        else if (currRecommendTab == RecommendTabIndex.HOT_RADIO_RECOMMEND
                                || currRecommendTab == RecommendTabIndex.NEW_RADIO_RECOMMEND) {
                            netMusicList.setModel(netMusicListForRadioRecommendModel);
                        }
                        checkDescriptionCollectionStatus(recommendItemDescriptionCollectionButton, recommendItemListBox.resource());
                        if (netMusicList.getModel().getSize() == 0) recommendItemListCountBox.add(emptyHintPanel);
                        else recommendItemListCountBox.add(netMusicScrollPane);

                        recommendLeftBox.add(recommendItemListBox);
                    } else {
                        if (itemRecommendList.getModel().getSize() == 0) recommendLeftBox.add(emptyHintPanel);
                        else recommendLeftBox.add(itemRecommendScrollPane);
                    }
                }
                // 加载推荐音乐/节目
                else {
                    netMusicList.setModel(netMusicRecommendListModel);
                    if (netMusicRecommendListModel.isEmpty()) recommendLeftBox.add(emptyHintPanel);
                    else recommendLeftBox.add(netMusicScrollPane);
                }
            }
            // 下载管理
            else if (selectedIndex == TabIndex.DOWNLOAD_MANAGEMENT) {
                if (downloadListModel.isEmpty()) {
                    downloadLeftBox.remove(downloadListScrollPane);
                    downloadLeftBox.add(emptyHintPanel);
                }
            }
            // 播放队列
            else if (selectedIndex == TabIndex.PLAY_QUEUE) {
                if (playQueueModel.isEmpty()) {
                    playQueueLeftBox.remove(playQueueScrollPane);
                    playQueueLeftBox.add(emptyHintPanel);
                }
            }

        };
        tabbedPane.addChangeListener(tabChanged);
        musicHallTabbedPane.addChangeListener(tabChanged);

        globalPanel.add(tabbedPane, BorderLayout.CENTER);
    }

    // 初始化收藏标签页
    private void initCollectionTabbedPane() {
        addNavigationTab(collectionTabbedPane, musicCollectionLeftBox, "musicCollection", "media.track");
        addNavigationTab(collectionTabbedPane, playlistCollectionLeftBox, "playlistCollection", "media.playlist");
        addNavigationTab(collectionTabbedPane, rankCollectionLeftBox, "rankCollection", "media.chart");
        addNavigationTab(collectionTabbedPane, albumCollectionLeftBox, "albumCollection", "media.album");
        addNavigationTab(collectionTabbedPane, artistCollectionLeftBox, "artistCollection", "media.artist");
        addNavigationTab(collectionTabbedPane, radioCollectionLeftBox, "radioCollection", "media.radio");
        addNavigationTab(collectionTabbedPane, mvCollectionLeftBox, "mvCollection", "media.video");
        addNavigationTab(collectionTabbedPane, userCollectionLeftBox, "userCollection", "media.user");
        collectionTabbedPane.setUI(new CustomTabbedPaneUI());

        // 改变收藏列表状态
        collectionTabbedPane.addChangeListener(e -> {
            updateTabUI(collectionTabbedPane, ThemeManager.displayed());
            int selectedIndex = collectionTabbedPane.getSelectedIndex();
            if (selectedIndex == CollectionTabIndex.MUSIC) {
                musicList.switchModel(collectionModel, musicScrollPane);
                int size = collectionModel.size();
                if (size > 0) {
                    musicCollectionLeftBox.remove(emptyHintPanel);
                    musicCollectionLeftBox.add(musicScrollPane);
                } else {
                    musicCollectionLeftBox.remove(musicScrollPane);
                    musicCollectionLeftBox.add(emptyHintPanel);
                }
                countLabel.setFormattedText("totalMsg", collectionModel.size());
            } else if (selectedIndex == CollectionTabIndex.PLAYLIST) {
                collectionList.switchModel(playlistCollectionModel, collectionScrollPane);
                int size = playlistCollectionModel.size();
                if (size > 0) {
                    playlistCollectionLeftBox.remove(emptyHintPanel);
                    playlistCollectionLeftBox.add(collectionScrollPane);
                } else {
                    playlistCollectionLeftBox.remove(collectionScrollPane);
                    playlistCollectionLeftBox.add(emptyHintPanel);
                }
                countLabel.setFormattedText("totalMsg", size);

                for (int i = 0, s = playlistCollectionModel.size(); i < s; i++) {
                    int finalI = i;
                    globalExecutor.execute(() -> {
                        NetPlaylistInfo playlistInfo = (NetPlaylistInfo) playlistCollectionModel.get(finalI);
                        if (playlistInfo.isIntegrated()) return;
                        playlistInfo.setInvokeLater(() -> updateRenderer(collectionList));
                        details.preloadPlaylistInfo(playlistInfo);
                    });
                }
            } else if (selectedIndex == CollectionTabIndex.ALBUM) {
                collectionList.switchModel(albumCollectionModel, collectionScrollPane);
                int size = albumCollectionModel.size();
                if (size > 0) {
                    albumCollectionLeftBox.remove(emptyHintPanel);
                    albumCollectionLeftBox.add(collectionScrollPane);
                } else {
                    albumCollectionLeftBox.remove(collectionScrollPane);
                    albumCollectionLeftBox.add(emptyHintPanel);
                }
                countLabel.setFormattedText("totalMsg", size);

                for (int i = 0, s = albumCollectionModel.size(); i < s; i++) {
                    int finalI = i;
                    globalExecutor.execute(() -> {
                        NetAlbumInfo albumInfo = (NetAlbumInfo) albumCollectionModel.get(finalI);
                        if (albumInfo.isIntegrated()) return;
                        albumInfo.setInvokeLater(() -> updateRenderer(collectionList));
                        details.preloadAlbumInfo(albumInfo);
                    });
                }
            } else if (selectedIndex == CollectionTabIndex.ARTIST) {
                collectionList.switchModel(artistCollectionModel, collectionScrollPane);
                int size = artistCollectionModel.size();
                if (size > 0) {
                    artistCollectionLeftBox.remove(emptyHintPanel);
                    artistCollectionLeftBox.add(collectionScrollPane);
                } else {
                    artistCollectionLeftBox.remove(collectionScrollPane);
                    artistCollectionLeftBox.add(emptyHintPanel);
                }
                countLabel.setFormattedText("totalMsg", size);

                for (int i = 0, s = artistCollectionModel.size(); i < s; i++) {
                    int finalI = i;
                    globalExecutor.execute(() -> {
                        NetArtistInfo artistInfo = (NetArtistInfo) artistCollectionModel.get(finalI);
                        if (artistInfo.isIntegrated()) return;
                        artistInfo.setInvokeLater(() -> updateRenderer(collectionList));
                        details.preloadArtistInfo(artistInfo);
                    });
                }
            } else if (selectedIndex == CollectionTabIndex.RADIO) {
                collectionList.switchModel(radioCollectionModel, collectionScrollPane);
                int size = radioCollectionModel.size();
                if (size > 0) {
                    radioCollectionLeftBox.remove(emptyHintPanel);
                    radioCollectionLeftBox.add(collectionScrollPane);
                } else {
                    radioCollectionLeftBox.remove(collectionScrollPane);
                    radioCollectionLeftBox.add(emptyHintPanel);
                }
                countLabel.setFormattedText("totalMsg", size);

                for (int i = 0, s = radioCollectionModel.size(); i < s; i++) {
                    int finalI = i;
                    globalExecutor.execute(() -> {
                        NetRadioInfo radioInfo = (NetRadioInfo) radioCollectionModel.get(finalI);
                        if (radioInfo.isIntegrated()) return;
                        radioInfo.setInvokeLater(() -> updateRenderer(collectionList));
                        details.preloadRadioInfo(radioInfo);
                    });
                }
            } else if (selectedIndex == CollectionTabIndex.MV) {
                collectionList.switchModel(mvCollectionModel, collectionScrollPane);
                int size = mvCollectionModel.size();
                if (size > 0) {
                    mvCollectionLeftBox.remove(emptyHintPanel);
                    mvCollectionLeftBox.add(collectionScrollPane);
                } else {
                    mvCollectionLeftBox.remove(collectionScrollPane);
                    mvCollectionLeftBox.add(emptyHintPanel);
                }
                countLabel.setFormattedText("totalMsg", size);

                for (int i = 0, s = mvCollectionModel.size(); i < s; i++) {
                    int finalI = i;
                    globalExecutor.execute(() -> {
                        NetMvInfo mvInfo = (NetMvInfo) mvCollectionModel.get(finalI);
                        if (mvInfo.isIntegrated()) return;
                        mvInfo.setInvokeLater(() -> updateRenderer(collectionList));
                        details.preloadMvInfo(mvInfo);
                    });
                }
            } else if (selectedIndex == CollectionTabIndex.RANK) {
                collectionList.switchModel(rankCollectionModel, collectionScrollPane);
                int size = rankCollectionModel.size();
                if (size > 0) {
                    rankCollectionLeftBox.remove(emptyHintPanel);
                    rankCollectionLeftBox.add(collectionScrollPane);
                } else {
                    rankCollectionLeftBox.remove(collectionScrollPane);
                    rankCollectionLeftBox.add(emptyHintPanel);
                }
                countLabel.setFormattedText("totalMsg", size);

                for (int i = 0, s = rankCollectionModel.size(); i < s; i++) {
                    int finalI = i;
                    globalExecutor.execute(() -> {
                        NetRankInfo rankInfo = (NetRankInfo) rankCollectionModel.get(finalI);
                        if (rankInfo.isIntegrated()) return;
                        rankInfo.setInvokeLater(() -> updateRenderer(collectionList));
                        details.preloadRankInfo(rankInfo);
                    });
                }
            } else if (selectedIndex == CollectionTabIndex.USER) {
                collectionList.switchModel(userCollectionModel, collectionScrollPane);
                int size = userCollectionModel.size();
                if (size > 0) {
                    userCollectionLeftBox.remove(emptyHintPanel);
                    userCollectionLeftBox.add(collectionScrollPane);
                } else {
                    userCollectionLeftBox.remove(collectionScrollPane);
                    userCollectionLeftBox.add(emptyHintPanel);
                }
                countLabel.setFormattedText("totalMsg", size);

                for (int i = 0, s = userCollectionModel.size(); i < s; i++) {
                    int finalI = i;
                    globalExecutor.execute(() -> {
                        NetUserInfo userInfo = (NetUserInfo) userCollectionModel.get(finalI);
                        if (userInfo.isIntegrated()) return;
                        userInfo.setInvokeLater(() -> updateRenderer(collectionList));
                        details.preloadUserInfo(userInfo);
                    });
                }
            }
            localPlaylistComboBox.setVisible(selectedIndex == CollectionTabIndex.MUSIC);
            localPlaylistToolButton.setVisible(selectedIndex == CollectionTabIndex.MUSIC);
            // 切换收藏标签页后筛选
            if (!filterTextField.isHintHolding()) filterPersonalMusic();
        });
    }

    // 详情中取消收藏会改变原列表的选区，播放全部仍需使用当前打开的实体。
    private NetResource collectionActionResource() {
        return collectionItemListBox.isShowing() ? collectionItemListBox.resource() : collectionList.getSelectedValue();
    }

    // 收藏模块跳页事件，可复用
    private void collectionGoPage(int page) {
        if (collectionBackwardButton.isEnabled()) collectionItemListBox.goToPage(page);
    }

    // 初始化收藏工具条
    private void initCollectionToolBar() {
        // 收藏后退按钮事件
        collectionBackwardButton.addActionListener(e -> {
            collectionBackwardButton.transitionDrawBg(false);
            // 返回到歌单/专辑/歌手/电台
            // 先清空在线音乐列表
            ((DefaultListModel) netMusicList.getModel()).clear();
            tabbedPane.setComponentAt(TabIndex.PERSONAL, leftBox);
            collectionRecordTypeComboBox.setVisible(false);
            leftBox.repaint();
        });

        collectionRecordTypeComboBoxModel.addElement(I18n.getText("recentWeek"));
        collectionRecordTypeComboBoxModel.addElement(I18n.getText("allTime"));
        collectionOrderComboBoxModel.addElement(I18n.getText("latest"));
        collectionOrderComboBoxModel.addElement(I18n.getText("mostPlayed"));
        collectionSortTypeComboBoxModel.addElement(I18n.getText("ascend"));
        collectionSortTypeComboBoxModel.addElement(I18n.getText("descend"));
        collectionRecordTypeComboBox.setModel(collectionRecordTypeComboBoxModel);
        // 用户听歌记录类型
        collectionRecordTypeComboBox.addItemListener(e -> {
            // 避免事件被处理 2 次！
            if (collectionRecordTypeComboBox.getItemCount() <= 1
                    || collectionRecordTypeComboBox.getSelectedItem() == null
                    || e.getStateChange() != ItemEvent.SELECTED) return;
            collectionGoPage(1);
        });
        // 播放全部
        collectionPlayAllButton.addActionListener(e -> {
            NetResource resource = collectionItemListBox.resource();
            if (resource instanceof NetPlaylistInfo) netPlaylistPlayAllButton.doClick();
            else if (resource instanceof NetAlbumInfo) netAlbumPlayAllButton.doClick();
            else if (resource instanceof NetArtistInfo) netArtistPlayAllButton.doClick();
            else if (resource instanceof NetRadioInfo) netRadioPlayAllButton.doClick();
            else if (resource instanceof NetRankInfo) netRankPlayAllButton.doClick();
            else if (resource instanceof NetUserInfo) netUserPlayAllButton.doClick();
        });
        // 刷新按钮事件
        collectionRefreshButton.addActionListener(e -> {
            collectionGoPage(netMusicInCollectionCurrPage);
        });

        collectionRecordTypeComboBox.setVisible(false);
        // 控制按钮大小
        HDDimension d = new HDDimension(30, 30);
        collectionRefreshButton.setPreferredSize(d);
        // 提示语
        collectionBackwardButton.setToolTipText(I18n.getText("backwardTip"));
        collectionPlayAllButton.setToolTipText(I18n.getText("playAllTip"));
        collectionRefreshButton.setToolTipText(I18n.getText("refreshTip"));

        collectionPlayAllButton.setIconTextGap(ScaleUtil.scale(5));

        // 透明度
        collectionCountLabel.setOpacity(0.5f);

        // 收藏歌单/专辑/歌手/电台/榜单中歌曲的工具栏，暂时不放入
        musicCollectionToolBar.add(collectionBackwardButton);
        musicCollectionToolBar.add(CustomBox.createHorizontalGlue());

        // 数量标签
        collectionCountPanel.add(collectionRecordTypeComboBox);
        collectionCountPanel.add(collectionPlayAllButton);
        collectionPages.install(THIS, collectionCountPanel, collectionCountLabel, collectionRefreshButton, () ->
                new PageControls.Page(netMusicInCollectionCurrPage, netMusicInCollectionMaxPage, this::collectionGoPage));
        collectionCountPanel.setMaximumSize(new HDDimension(Integer.MAX_VALUE, 30));
        collectionLeftBox.add(collectionCountPanel);
    }

    // 初始化收藏列表
    private void initCollectionList() {
        collectionList.setHorizontalCardLayout();
        collectionList.setModel(playlistCollectionModel);
        collectionList.on(ListAction.PLAY, openCollectionItemAction);
        collectionList.on(ListAction.FAVORITE, () -> toggleCardFavorite(collectionList.getSelectedValue()));
        collectionList.on(ListAction.PLAY_ALL, () -> playCard(collectionList.getSelectedValue()));
        openCollectionItemAction = () -> {
            NetResource resource = collectionList.getSelectedValue();
            if (resource == null) return;
            // 打开的是 MV
            if (resource instanceof NetMvInfo) {
                playMv(MvCompSourceType.COLLECTION);
                return;
            }
            // 检查收藏按钮
            checkDescriptionCollectionStatus(collectionItemDescriptionCollectionButton, resource);
            DefaultListModel<NetMusicInfo> model;
            boolean ordered = false;
            if (resource instanceof NetPlaylistInfo) model = netMusicListForPlaylistCollectionModel;
            else if (resource instanceof NetAlbumInfo) model = netMusicListForAlbumCollectionModel;
            else if (resource instanceof NetArtistInfo) model = netMusicListForArtistCollectionModel;
            else if (resource instanceof NetRankInfo) model = netMusicListForRankCollectionModel;
            else if (resource instanceof NetRadioInfo) {
                model = netMusicListForRadioCollectionModel;
                collectionRecordTypeComboBox.setModel(collectionSortTypeComboBoxModel);
                ordered = ((NetRadioInfo) resource).fromXM();
            } else if (resource instanceof NetUserInfo) {
                model = netMusicListForUserCollectionModel;
                NetUserInfo userInfo = (NetUserInfo) resource;
                if (userInfo.fromNetCloud()) collectionRecordTypeComboBox.setModel(collectionRecordTypeComboBoxModel);
                else if (userInfo.fromME() || userInfo.fromBI())
                    collectionRecordTypeComboBox.setModel(collectionOrderComboBoxModel);
                else if (userInfo.fromXM()) collectionRecordTypeComboBox.setModel(collectionSortTypeComboBoxModel);
                ordered = userInfo.fromNetCloud() || userInfo.fromME() || userInfo.fromXM() || userInfo.fromBI();
            } else return;
            collectionRecordTypeComboBox.setVisible(ordered);
            openResourcePage(collectionItemListBox, resource, collectionList, model,
                    collectionRecordTypeComboBox::getSelectedIndex, collectionCountPanel, (number, pages) -> {
                        netMusicInCollectionCurrPage = number;
                        netMusicInCollectionMaxPage = pages;
                        collectionCountLabel.setFormattedText("paginationMsg", number, pages);
                    }, () -> {
                        collectionLeftBox.add(collectionItemListBox);
                        collectionLeftBox.add(musicCollectionToolBar, 0);
                        tabbedPane.setComponentAt(TabIndex.PERSONAL, collectionLeftBox);
                        collectionLeftBox.revalidate();
                        collectionLeftBox.repaint();
                    });
        };
        collectionList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseReleased(MouseEvent e) {
                // 鼠标左键双击打开歌单/专辑/歌手/电台/MV
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
                    openCollectionItemAction.run();
                }

                // 右键收藏列表
                else if (SwingUtilities.isRightMouseButton(e)) {
                    if (collectionList.getModel().getSize() != 0) {
                        // 得到鼠标光标所在的选项并选中
                        int index = collectionList.indexAt(e.getPoint());
                        if (index != -1 && !collectionList.isSelectedIndex(index)
                                || collectionList.isSelectedIndex(index) && collectionList.getSelectedIndices().length == 1) {
                            collectionList.setSelectedIndex(index);
                        }
                        int selectedIndex = collectionTabbedPane.getSelectedIndex();
                        if (selectedIndex == CollectionTabIndex.PLAYLIST) {
                            netPlaylistCollectMenuItem.setIcon(ThemeIcon.dye(cancelCollectionMenuItemIcon, ThemeManager.target().icon));
                            netPlaylistCollectMenuItem.setText(I18n.getText("collectedMenuItem"));

                            netPlaylistPopupMenu.show(collectionList, e.getX(), e.getY());
                        } else if (selectedIndex == CollectionTabIndex.ALBUM) {
                            netAlbumCollectMenuItem.setIcon(ThemeIcon.dye(cancelCollectionMenuItemIcon, ThemeManager.target().icon));
                            netAlbumCollectMenuItem.setText(I18n.getText("collectedMenuItem"));

                            netAlbumPopupMenu.show(collectionList, e.getX(), e.getY());
                        } else if (selectedIndex == CollectionTabIndex.ARTIST) {
                            netArtistCollectMenuItem.setIcon(ThemeIcon.dye(cancelCollectionMenuItemIcon, ThemeManager.target().icon));
                            netArtistCollectMenuItem.setText(I18n.getText("collectedMenuItem"));

                            netArtistPopupMenu.show(collectionList, e.getX(), e.getY());
                        } else if (selectedIndex == CollectionTabIndex.RADIO) {
                            netRadioCollectMenuItem.setIcon(ThemeIcon.dye(cancelCollectionMenuItemIcon, ThemeManager.target().icon));
                            netRadioCollectMenuItem.setText(I18n.getText("collectedMenuItem"));

                            netRadioPopupMenu.show(collectionList, e.getX(), e.getY());
                        } else if (selectedIndex == CollectionTabIndex.MV) {
                            netMvCollectMenuItem.setIcon(ThemeIcon.dye(cancelCollectionMenuItemIcon, ThemeManager.target().icon));
                            netMvCollectMenuItem.setText(I18n.getText("collectedMenuItem"));

                            netMvPopupMenu.show(collectionList, e.getX(), e.getY());
                        } else if (selectedIndex == CollectionTabIndex.RANK) {
                            netRankCollectMenuItem.setIcon(ThemeIcon.dye(cancelCollectionMenuItemIcon, ThemeManager.target().icon));
                            netRankCollectMenuItem.setText(I18n.getText("collectedMenuItem"));

                            netRankPopupMenu.show(collectionList, e.getX(), e.getY());
                        } else if (selectedIndex == CollectionTabIndex.USER) {
                            netUserCollectMenuItem.setIcon(ThemeIcon.dye(cancelCollectionMenuItemIcon, ThemeManager.target().icon));
                            netUserCollectMenuItem.setText(I18n.getText("collectedMenuItem"));

                            netUserPopupMenu.show(collectionList, e.getX(), e.getY());
                        }
                    }
                }
            }
        });
        // 最佳大小
        collectionScrollPane.setPreferredSize(new HDDimension(200, 600));
        playlistCollectionLeftBox.add(collectionScrollPane);
    }

    // 初始化标签
    private void initLabel() {
        MetaMusicInfo musicInfo = player.getMetaMusicInfo();
        // 导出专辑图片事件
        saveAlbumImageMenuItem.addActionListener(e -> saveImg(musicInfo.getAlbumImage()));
        copySongNameMenuItem.addActionListener(e -> copyToClipboard(musicInfo.getName()));
        copyArtistMenuItem.addActionListener(e -> copyToClipboard(musicInfo.getArtist()));
        copyAlbumMenuItem.addActionListener(e -> copyToClipboard(musicInfo.getAlbumName()));
        audioDetailsMenuItem.addActionListener(e -> {
            if (player.loadedMusicResource()) new AudioDetailsDialog(THIS).showDialog();
        });
        audioDetailsMenuItem.setIcon(ThemeIcon.dye(audioDetailsMenuItemIcon, ThemeManager.target().icon));
        leftInfoPopupMenu.add(saveAlbumImageMenuItem);
        leftInfoPopupMenu.addSeparator();
        leftInfoPopupMenu.add(copySongNameMenuItem);
        leftInfoPopupMenu.add(copyArtistMenuItem);
        leftInfoPopupMenu.add(copyAlbumMenuItem);
        leftInfoPopupMenu.addSeparator();
        leftInfoPopupMenu.add(audioDetailsMenuItem);
        MouseAdapter leftInfoMenuListener = new MouseAdapter() {
            @Override
            public void mouseReleased(MouseEvent e) {
                if (!SwingUtilities.isRightMouseButton(e) || !player.loadedMusicResource()) return;
                leftInfoPopupMenu.show(e.getComponent(), e.getX(), e.getY());
            }
        };
        playbackSidebar.addMouseListener(leftInfoMenuListener);
        albumImageLabel.addMouseListener(leftInfoMenuListener);
        songNameLabel.addMouseListener(leftInfoMenuListener);
        albumImageLabel.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                updatePlaybackCoverSize();
            }
        });
        // 字体
        CustomLabel[] metadataLabels = {currTimeLabel, durationLabel, countLabel, collectionCountLabel,
                netMusicCountLabel, netPlaylistCountLabel, netAlbumCountLabel, netArtistCountLabel, netRadioCountLabel,
                netMvCountLabel, netRankCountLabel, netUserCountLabel, recommendCountLabel, taskCountLabel,
                playQueueCountLabel, netCommentCountLabel, netSheetCountLabel};
        for (CustomLabel label : metadataLabels) label.setFont(Fonts.NORMAL_TINY);

        // 透明度
        float opacity = 0.72f;
        artistLabel.setOpacity(opacity);
        albumLabel.setOpacity(opacity);
        artistLabel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                artistLabel.transitionOpacity(1f);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                artistLabel.transitionOpacity(opacity);
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (SwingUtilities.isRightMouseButton(e)) {
                    leftInfoMenuListener.mouseReleased(e);
                } else if (SwingUtilities.isLeftMouseButton(e) && player.loadedNetMusic()) {
                    artistLabel.transitionOpacity(opacity);
                    netMusicAuthorMenuItem.doClick();
                    toTabView(true);
                }
            }
        });
        albumLabel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseEntered(MouseEvent e) {
                albumLabel.transitionOpacity(1f);
            }

            @Override
            public void mouseExited(MouseEvent e) {
                albumLabel.transitionOpacity(opacity);
            }

            @Override
            public void mouseReleased(MouseEvent e) {
                if (SwingUtilities.isRightMouseButton(e)) {
                    leftInfoMenuListener.mouseReleased(e);
                } else if (SwingUtilities.isLeftMouseButton(e) && player.loadedNetMusic()) {
                    albumLabel.transitionOpacity(opacity);
                    netMusicAlbumMenuItem.doClick();
                    toTabView(true);
                }
            }
        });

        // 曲名、歌手和专辑与封面共用左侧栏的中线
        playbackStatusLabel.setFont(Fonts.NORMAL_TINY);
        playbackStatusLabel.addMouseListener(leftInfoMenuListener);
        playbackStatusLabel.setHorizontalAlignment(SwingConstants.LEADING);
        playbackStatusLabel.setOpacity(.78f);

        // 列表为空提示
        emptyHintPanel.setLayout(new BorderLayout());
        emptyHintPanel.add(emptyHintLabel, BorderLayout.CENTER);
        emptyHintPanel.setPreferredSize(new HDDimension(260, 1000));
    }

    // 下拉框添加第一个元素时会产生选择事件，该变量决定是否屏蔽
    private boolean localPlaylistComboBoxInvalidSelection;

    // 初始化个人音乐工具栏
    private void initPersonalMusicToolBar() {
        // 本地音乐事件
        localMusicButton.addActionListener(e -> {
            if (currPersonalMusicTab == PersonalMusicTabIndex.LOCAL_MUSIC) return;
            currPersonalMusicTab = PersonalMusicTabIndex.LOCAL_MUSIC;
            updateTabButtonTheme();
            leftBox.remove(collectionTabbedPane);
            if (musicListModel.isEmpty()) {
                leftBox.remove(musicScrollPane);
                leftBox.add(emptyHintPanel);
            } else {
                leftBox.remove(emptyHintPanel);
                leftBox.add(musicScrollPane);
            }

            localPlaylistComboBoxInvalidSelection = true;
            ((DefaultComboBoxModel) localPlaylistComboBox.getModel()).removeAllElements();
            for (LocalPlaylist localPlaylist : localPlaylists) localPlaylistComboBox.addItem(localPlaylist);
            localPlaylistComboBoxInvalidSelection = false;
            localPlaylistComboBox.setSelectedItem(currLocalPlaylist);

            localPlaylistComboBox.setVisible(true);
            localPlaylistToolButton.setVisible(true);
            addToolButton.setVisible(true);
            reimportToolButton.setVisible(true);
            sortToolButton.setVisible(true);
            leftBox.repaint();
            // 筛选框活跃状态时进行筛选
            if (!filterTextField.isHintHolding()) filterPersonalMusic();
            else musicList.switchModel(musicListModel, musicScrollPane);

            countLabel.setFormattedText("totalMsg", musicList.getModel().getSize());
        });
        // 播放历史事件
        historyButton.addActionListener(e -> {
            if (currPersonalMusicTab == PersonalMusicTabIndex.HISTORY) return;
            currPersonalMusicTab = PersonalMusicTabIndex.HISTORY;
            updateTabButtonTheme();
            leftBox.remove(collectionTabbedPane);
            if (historyModel.isEmpty()) {
                leftBox.remove(musicScrollPane);
                leftBox.add(emptyHintPanel);
            } else {
                leftBox.remove(emptyHintPanel);
                leftBox.add(musicScrollPane);
            }
            localPlaylistComboBox.setVisible(false);
            localPlaylistToolButton.setVisible(false);
            addToolButton.setVisible(false);
            reimportToolButton.setVisible(false);
            sortToolButton.setVisible(false);
            leftBox.repaint();
            // 筛选框活跃状态时进行筛选
            if (!filterTextField.isHintHolding()) filterPersonalMusic();
            else musicList.switchModel(historyModel, musicScrollPane);

            countLabel.setFormattedText("totalMsg", musicList.getModel().getSize());
        });
        // 收藏事件
        collectionButton.addActionListener(e -> {
            if (currPersonalMusicTab == PersonalMusicTabIndex.COLLECTION) return;
            currPersonalMusicTab = PersonalMusicTabIndex.COLLECTION;
            updateTabButtonTheme();

            // 收藏标签页
            leftBox.remove(emptyHintPanel);
            leftBox.remove(musicScrollPane);

            int index = collectionTabbedPane.getSelectedIndex();
            CustomBox box = null;
            DefaultListModel model = null;
            if (index == CollectionTabIndex.MUSIC) {
                box = musicCollectionLeftBox;
                model = collectionModel;
            } else if (index == CollectionTabIndex.PLAYLIST) {
                box = playlistCollectionLeftBox;
                model = playlistCollectionModel;
            } else if (index == CollectionTabIndex.ALBUM) {
                box = albumCollectionLeftBox;
                model = albumCollectionModel;
            } else if (index == CollectionTabIndex.ARTIST) {
                box = artistCollectionLeftBox;
                model = artistCollectionModel;
            } else if (index == CollectionTabIndex.RADIO) {
                box = radioCollectionLeftBox;
                model = radioCollectionModel;
            } else if (index == CollectionTabIndex.MV) {
                box = mvCollectionLeftBox;
                model = mvCollectionModel;
            } else if (index == CollectionTabIndex.RANK) {
                box = rankCollectionLeftBox;
                model = rankCollectionModel;
            } else if (index == CollectionTabIndex.USER) {
                box = userCollectionLeftBox;
                model = userCollectionModel;
            }
            if (model.isEmpty()) {
                box.remove(index == CollectionTabIndex.MUSIC ? musicScrollPane : collectionScrollPane);
                box.add(emptyHintPanel);
            } else {
                box.remove(emptyHintPanel);
                box.add(index == CollectionTabIndex.MUSIC ? musicScrollPane : collectionScrollPane);
            }
            leftBox.add(collectionTabbedPane);

            localPlaylistComboBoxInvalidSelection = true;
            ((DefaultComboBoxModel) localPlaylistComboBox.getModel()).removeAllElements();
            for (LocalPlaylist localPlaylist : collectionPlaylists) localPlaylistComboBox.addItem(localPlaylist);
            localPlaylistComboBoxInvalidSelection = false;
            localPlaylistComboBox.setSelectedItem(currCollectionPlaylist);

            localPlaylistComboBox.setVisible(index == CollectionTabIndex.MUSIC);
            localPlaylistToolButton.setVisible(index == CollectionTabIndex.MUSIC);
            addToolButton.setVisible(false);
            reimportToolButton.setVisible(false);
            sortToolButton.setVisible(false);
            leftBox.repaint();

            int selectedIndex = collectionTabbedPane.getSelectedIndex();
            // 筛选框活跃状态时进行筛选
            if (!filterTextField.isHintHolding()) filterPersonalMusic();
            else musicList.switchModel(collectionModel, musicScrollPane);

            if (selectedIndex == CollectionTabIndex.MUSIC)
                countLabel.setFormattedText("totalMsg", musicList.getModel().getSize());
            else countLabel.setFormattedText("totalMsg", collectionList.getModel().getSize());
        });

        initSecondaryNavigation(leftBox, personalMusicToolBar, localMusicButton, historyButton, collectionButton);
    }

    // 列宽变化时清除 BoxLayout 的尺寸缓存，重新为换行后的工具栏分配高度
    private static CustomBox createNavigationColumn() {
        return new CustomBox(BoxLayout.Y_AXIS) {
            private int layoutWidth = -1;

            @Override
            public void doLayout() {
                if (layoutWidth != getWidth()) {
                    layoutWidth = getWidth();
                    ((BoxLayout) getLayout()).invalidateLayout(this);
                }
                super.doLayout();
            }
        };
    }

    // 按分类顺序加入导航按钮，保留原有的选中索引
    private void initSecondaryNavigation(CustomBox page, WrappingToolBar toolBar, NavigationButton... buttons) {
        for (NavigationButton button : buttons) toolBar.add(button);
        page.add(toolBar);
        updateTabButtonTheme();
    }

    // 让工具栏占满内容区，搜索控件保持紧凑并靠左排列
    private static CustomToolBar createSearchToolBar() {
        return new CustomToolBar() {
            @Override
            public Dimension getMaximumSize() {
                Dimension size = super.getMaximumSize();
                return new Dimension(Integer.MAX_VALUE, size.height);
            }
        };
    }

    // 初始化本地音乐工具栏
    private void initMusicToolBar() {
        // 标签左间距
        countLabel.setBorder(new HDEmptyBorder(0, 10, 0, 0));
        // 透明度
        countLabel.setOpacity(0.5f);

        // 下拉框事件
        localPlaylistComboBox.addItemListener(e -> {
            // 避免事件被处理 2 次！
            if (e.getStateChange() != ItemEvent.SELECTED) return;
            if (currPersonalMusicTab == PersonalMusicTabIndex.LOCAL_MUSIC) {
                // 修复下拉框添加第一个元素产生的事件导致干扰取值
                if (!localPlaylistComboBoxInvalidSelection)
                    currLocalPlaylist = (LocalPlaylist) localPlaylistComboBox.getSelectedItem();
                // 禁用默认收藏夹的编辑/删除
                editLocalPlaylistMenuItem.setEnabled(!currLocalPlaylist.isDefault());
                removeLocalPlaylistMenuItem.setEnabled(!currLocalPlaylist.isDefault());
                DefaultListModel<MusicResource> newModel = ModelList.bind(currLocalPlaylist);
                musicListModel = newModel;
                // 筛选框活跃状态时进行筛选
                if (!filterTextField.isHintHolding()) filterPersonalMusic();
                else {
                    musicList.switchModel(musicListModel, musicScrollPane);
                    if (!musicListModel.isEmpty()) {
                        leftBox.remove(emptyHintPanel);
                        leftBox.add(musicScrollPane);
                    } else {
                        leftBox.remove(musicScrollPane);
                        leftBox.add(emptyHintPanel);
                    }
                    leftBox.repaint();
                    countLabel.setFormattedText("totalMsg", newModel.size());

                }
            } else if (currPersonalMusicTab == PersonalMusicTabIndex.COLLECTION) {
                // 修复下拉框添加第一个元素产生的事件导致干扰取值
                if (!localPlaylistComboBoxInvalidSelection)
                    currCollectionPlaylist = (LocalPlaylist) localPlaylistComboBox.getSelectedItem();
                // 禁用默认收藏夹的编辑/删除
                editLocalPlaylistMenuItem.setEnabled(!currCollectionPlaylist.isDefault());
                removeLocalPlaylistMenuItem.setEnabled(!currCollectionPlaylist.isDefault());
                DefaultListModel<MusicResource> newModel = ModelList.bind(currCollectionPlaylist);
                collectionModel = newModel;
                // 筛选框活跃状态时进行筛选
                if (!filterTextField.isHintHolding()) filterPersonalMusic();
                else {
                    musicList.switchModel(collectionModel, musicScrollPane);
                    if (!collectionModel.isEmpty()) {
                        musicCollectionLeftBox.remove(emptyHintPanel);
                        musicCollectionLeftBox.add(musicScrollPane);
                    } else {
                        musicCollectionLeftBox.remove(musicScrollPane);
                        musicCollectionLeftBox.add(emptyHintPanel);
                    }
                    musicCollectionLeftBox.repaint();
                    countLabel.setFormattedText("totalMsg", newModel.size());

                }
            }
        });

        createLocalPlaylistMenuItem.addActionListener(e -> {
            CreateLocalPlaylistDialog d = new CreateLocalPlaylistDialog(THIS);
            d.showDialog();
            if (!d.isConfirmed()) return;
            String name = d.getResult();
            LocalPlaylist playlist = new LocalPlaylist(name);
            // 为新的 ListModel 添加监听器
            DefaultListModel<MusicResource> newModel = ModelList.bind(playlist);
            newModel.addListDataListener(countListener);
            if (currPersonalMusicTab == PersonalMusicTabIndex.LOCAL_MUSIC) {
                localPlaylists.add(playlist);
            } else if (currPersonalMusicTab == PersonalMusicTabIndex.COLLECTION) {
                collectionPlaylists.add(playlist);
            }
            localPlaylistComboBox.addItem(playlist);
        });
        editLocalPlaylistMenuItem.addActionListener(e -> {
            LocalPlaylist playlist = currPersonalMusicTab == PersonalMusicTabIndex.LOCAL_MUSIC ? currLocalPlaylist : currCollectionPlaylist;
            if (playlist.isDefault()) return;
            EditLocalPlaylistDialog d = new EditLocalPlaylistDialog(THIS, playlist);
            d.showDialog();
            localPlaylistComboBox.refreshItemWidths();
        });
        removeLocalPlaylistMenuItem.addActionListener(e -> {
            LocalPlaylist playlist = currPersonalMusicTab == PersonalMusicTabIndex.LOCAL_MUSIC ? currLocalPlaylist : currCollectionPlaylist;
            if (playlist.isDefault()) return;
            ConfirmDialog d = new ConfirmDialog(THIS, I18n.getText("askRemoveLocalPlaylistMsg"), I18n.getText("yes"), I18n.getText("no"));
            d.showDialog();
            int response = d.getResponse();
            if (response == ConfirmDialogOptions.YES) {
                if (currPersonalMusicTab == PersonalMusicTabIndex.LOCAL_MUSIC) {
                    localPlaylists.remove(currLocalPlaylist);
                } else if (currPersonalMusicTab == PersonalMusicTabIndex.COLLECTION) {
                    collectionPlaylists.remove(currCollectionPlaylist);
                }
                localPlaylistComboBox.removeItem(playlist);
                localPlaylistComboBox.setSelectedIndex(0);
            }
        });
        // 禁用默认收藏夹的编辑/删除
        editLocalPlaylistMenuItem.setEnabled(!currLocalPlaylist.isDefault());
        removeLocalPlaylistMenuItem.setEnabled(!currLocalPlaylist.isDefault());
        localPlaylistPopupMenu.add(createLocalPlaylistMenuItem);
        localPlaylistPopupMenu.addSeparator();
        localPlaylistPopupMenu.add(editLocalPlaylistMenuItem);
        localPlaylistPopupMenu.add(removeLocalPlaylistMenuItem);
        localPlaylistPopupMenu.bindToButton(localPlaylistToolButton);
        // 分割条随收藏夹按钮一同显示
        localPlaylistToolButton.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentShown(ComponentEvent e) {
                musicToolBarSplitLabel.setVisible(true);
            }

            @Override
            public void componentHidden(ComponentEvent e) {
                musicToolBarSplitLabel.setVisible(false);
            }
        });

        addPopupMenu.add(addFileMenuItem);
        addPopupMenu.add(addDirMenuItem);
        addPopupMenu.bindToButton(addToolButton);
        // 点击重新导入按钮事件
        reimportToolButton.addActionListener(e -> {
            ConfirmDialog confirmDialog = new ConfirmDialog(THIS, I18n.getText("askReimportMsg"), I18n.getText("yes"), I18n.getText("no"));
            confirmDialog.showDialog();
            int response = confirmDialog.getResponse();
            if (response != ConfirmDialogOptions.YES) return;
            if (catalogs.isEmpty()) {
                new TipDialog(THIS, I18n.getText("noCatalogMsg")).showDialog();
                return;
            }
            ListModel model = musicList.getModel();
            musicList.setModel(emptyListModel);
            musicListModel.clear();
            int audioFileCount = 0;
            for (File dir : catalogs) {
                // 文件夹不存在，跳过
                if (!dir.exists()) continue;
                File[] files = dir.listFiles();
                for (File file : files) {
                    // 支持这种文件格式才添加
                    if (!player.support(FileUtil.getSuffix(file))) continue;
                    audioFileCount++;
                    AudioFile audioFile = new AudioFile(file);
                    globalExecutor.execute(() -> {
                        MediaUtil.fillAudioFileInfo(audioFile);
                        musicList.repaint();
                    });
                    musicListModel.addElement(audioFile);
                }
            }
            musicList.setModel(model);
            boolean f = model == filterModel;
            filterPersonalMusic();
            if (!f) {
                musicList.setModel(musicListModel);
                countLabel.setFormattedText("totalMsg", musicList.getModel().getSize());
            }
            String msg = String.format(I18n.getText("trackAdded"), audioFileCount);
            new TipDialog(THIS, msg).showDialog();
        });
        // 点击管理歌曲目录按钮事件
        manageCatalogToolButton.addActionListener(e -> {
            ManageCatalogDialog dialog = new ManageCatalogDialog(THIS);
            dialog.showDialog();
        });
        // 点击删除按钮事件
        removeToolButton.addActionListener(e -> {
            int selectedIndex = collectionTabbedPane.getSelectedIndex();
            if (currPersonalMusicTab != PersonalMusicTabIndex.COLLECTION || selectedIndex == CollectionTabIndex.MUSIC) {
                List<MusicResource> selectedValues = musicList.getSelectedValuesList();
                if (selectedValues.isEmpty()) return;
                ConfirmDialog confirmDialog = new ConfirmDialog(THIS, I18n.getText("askRemoveItemsMsg"), I18n.getText("yes"), I18n.getText("no"));
                confirmDialog.showDialog();
                int response = confirmDialog.getResponse();
                if (response != ConfirmDialogOptions.YES) return;
                // 删除选中的文件
                DefaultListModel<MusicResource> model = (DefaultListModel<MusicResource>) musicList.getModel();
                for (MusicResource resource : selectedValues) {
                    // 改变取消收藏状态
                    if (currPersonalMusicTab == PersonalMusicTabIndex.COLLECTION && player.loadedMusicResource(resource) && hasBeenCollected(resource))
                        collectButton.setIcon(ThemeIcon.dye(collectIcon, ThemeManager.target().icon));
                    model.removeElement(resource);
                    if (model == filterModel) {
                        if (currPersonalMusicTab == PersonalMusicTabIndex.LOCAL_MUSIC)
                            musicListModel.removeElement(resource);
                        else if (currPersonalMusicTab == PersonalMusicTabIndex.HISTORY)
                            historyModel.removeElement(resource);
                        else if (currPersonalMusicTab == PersonalMusicTabIndex.COLLECTION)
                            collectionModel.removeElement(resource);
                    }
                }
                new TipDialog(THIS, I18n.getText("removeSuccessMsg")).showDialog();
            } else {
                List<NetResource> selectedValues = collectionList.getSelectedValuesList();
                if (selectedValues.isEmpty()) return;
                ConfirmDialog confirmDialog = new ConfirmDialog(THIS, I18n.getText("askRemoveItemsMsg"), I18n.getText("yes"), I18n.getText("no"));
                confirmDialog.showDialog();
                int response = confirmDialog.getResponse();
                if (response != ConfirmDialogOptions.YES) return;
                // 删除选中的项目
                for (NetResource resource : selectedValues) {
                    DefaultListModel<NetResource> model = (DefaultListModel<NetResource>) collectionList.getModel();
                    model.removeElement(resource);
                    if (model == filterModel) {
                        if (selectedIndex == CollectionTabIndex.PLAYLIST)
                            playlistCollectionModel.removeElement(resource);
                        else if (selectedIndex == CollectionTabIndex.ALBUM)
                            albumCollectionModel.removeElement(resource);
                        else if (selectedIndex == CollectionTabIndex.ARTIST)
                            artistCollectionModel.removeElement(resource);
                        else if (selectedIndex == CollectionTabIndex.RADIO)
                            radioCollectionModel.removeElement(resource);
                        else if (selectedIndex == CollectionTabIndex.MV)
                            mvCollectionModel.removeElement(resource);
                        else if (selectedIndex == CollectionTabIndex.RANK)
                            rankCollectionModel.removeElement(resource);
                        else if (selectedIndex == CollectionTabIndex.USER)
                            userCollectionModel.removeElement(resource);
                    }
                }
                new TipDialog(THIS, I18n.getText("removeSuccessMsg")).showDialog();
            }
        });
        // 点击清空按钮事件
        clearToolButton.addActionListener(e -> {
            ConfirmDialog confirmDialog = new ConfirmDialog(THIS, I18n.getText("askClearListMsg"), I18n.getText("yes"), I18n.getText("no"));
            confirmDialog.showDialog();
            int response = confirmDialog.getResponse();
            if (response != ConfirmDialogOptions.YES) return;
            // 清空列表
            int selectedIndex = collectionTabbedPane.getSelectedIndex();
            if (currPersonalMusicTab != PersonalMusicTabIndex.COLLECTION || selectedIndex == CollectionTabIndex.MUSIC) {
                DefaultListModel<MusicResource> model = (DefaultListModel<MusicResource>) musicList.getModel();
                musicList.setModel(emptyListModel);
                model.clear();
                if (model == filterModel) {
                    if (currPersonalMusicTab == PersonalMusicTabIndex.LOCAL_MUSIC)
                        musicListModel.clear();
                    else if (currPersonalMusicTab == PersonalMusicTabIndex.HISTORY)
                        historyModel.clear();
                    else if (currPersonalMusicTab == PersonalMusicTabIndex.COLLECTION) {
                        collectionModel.clear();
                        collectButton.setIcon(ThemeIcon.dye(collectIcon, ThemeManager.target().icon));
                    }
                } else if (model == collectionModel) {
                    collectButton.setIcon(ThemeIcon.dye(collectIcon, ThemeManager.target().icon));
                }
            } else {
                DefaultListModel<NetResource> model = (DefaultListModel<NetResource>) collectionList.getModel();
                collectionList.setModel(emptyListModel);
                model.clear();
                if (model == filterModel) {
                    if (selectedIndex == CollectionTabIndex.PLAYLIST) playlistCollectionModel.clear();
                    else if (selectedIndex == CollectionTabIndex.ALBUM) albumCollectionModel.clear();
                    else if (selectedIndex == CollectionTabIndex.ARTIST) artistCollectionModel.clear();
                    else if (selectedIndex == CollectionTabIndex.RADIO) radioCollectionModel.clear();
                    else if (selectedIndex == CollectionTabIndex.MV) mvCollectionModel.clear();
                    else if (selectedIndex == CollectionTabIndex.RANK) rankCollectionModel.clear();
                    else if (selectedIndex == CollectionTabIndex.USER) userCollectionModel.clear();
                }
            }
            new TipDialog(THIS, I18n.getText("clearSuccessMsg")).showDialog();
        });
        // 去重事件
        duplicateToolButton.addActionListener(e -> {
            ConfirmDialog confirmDialog = new ConfirmDialog(THIS, I18n.getText("askDuplicateMsg"), I18n.getText("yes"), I18n.getText("no"));
            confirmDialog.showDialog();
            int response = confirmDialog.getResponse();
            if (response != ConfirmDialogOptions.YES) return;
            Set<Object> set = new HashSet<>();
            DefaultListModel model = null;
            if (currPersonalMusicTab == PersonalMusicTabIndex.LOCAL_MUSIC) model = musicListModel;
            else if (currPersonalMusicTab == PersonalMusicTabIndex.HISTORY) model = historyModel;
            else if (currPersonalMusicTab == PersonalMusicTabIndex.COLLECTION) {
                int selectedIndex = collectionTabbedPane.getSelectedIndex();
                if (selectedIndex == CollectionTabIndex.MUSIC) model = collectionModel;
                else if (selectedIndex == CollectionTabIndex.PLAYLIST) model = playlistCollectionModel;
                else if (selectedIndex == CollectionTabIndex.ALBUM) model = albumCollectionModel;
                else if (selectedIndex == CollectionTabIndex.ARTIST) model = artistCollectionModel;
                else if (selectedIndex == CollectionTabIndex.RADIO) model = radioCollectionModel;
                else if (selectedIndex == CollectionTabIndex.MV) model = mvCollectionModel;
                else if (selectedIndex == CollectionTabIndex.RANK) model = rankCollectionModel;
                else if (selectedIndex == CollectionTabIndex.USER) model = userCollectionModel;
            }
            for (int i = 0; i < model.size(); i++) {
                Resource elem = (Resource) model.get(i);
                if (!set.contains(elem)) set.add(elem);
                else model.remove(i--);
            }
            set.clear();
            for (int i = 0; i < filterModel.size(); i++) {
                Resource elem = (Resource) filterModel.get(i);
                if (!set.contains(elem)) set.add(elem);
                else filterModel.remove(i--);
            }
            new TipDialog(THIS, I18n.getText("duplicateSuccessMsg")).showDialog();
        });
        // 倒序事件
        reverseToolButton.addActionListener(e -> {
            ConfirmDialog confirmDialog = new ConfirmDialog(THIS, I18n.getText("askReverseMsg"), I18n.getText("yes"), I18n.getText("no"));
            confirmDialog.showDialog();
            int response = confirmDialog.getResponse();
            if (response != ConfirmDialogOptions.YES) return;
            DefaultListModel model = null;
            if (currPersonalMusicTab == PersonalMusicTabIndex.LOCAL_MUSIC) model = musicListModel;
            else if (currPersonalMusicTab == PersonalMusicTabIndex.HISTORY) model = historyModel;
            else if (currPersonalMusicTab == PersonalMusicTabIndex.COLLECTION) {
                int selectedIndex = collectionTabbedPane.getSelectedIndex();
                if (selectedIndex == CollectionTabIndex.MUSIC) model = collectionModel;
                else if (selectedIndex == CollectionTabIndex.PLAYLIST) model = playlistCollectionModel;
                else if (selectedIndex == CollectionTabIndex.ALBUM) model = albumCollectionModel;
                else if (selectedIndex == CollectionTabIndex.ARTIST) model = artistCollectionModel;
                else if (selectedIndex == CollectionTabIndex.RADIO) model = radioCollectionModel;
                else if (selectedIndex == CollectionTabIndex.MV) model = mvCollectionModel;
                else if (selectedIndex == CollectionTabIndex.RANK) model = rankCollectionModel;
                else if (selectedIndex == CollectionTabIndex.USER) model = userCollectionModel;
            }
            for (int i = 0, s = model.size(), half = s / 2; i < half; i++) {
                Resource t = (Resource) model.get(i);
                model.set(i, model.get(s - 1 - i));
                model.set(s - 1 - i, t);
            }
            new TipDialog(THIS, I18n.getText("reverseSuccessMsg")).showDialog();
        });
        // 升序
        ascendingMenuItem.addActionListener(e -> {
            updateMenuItemStatus(sortOrderButtonGroup, ascendingMenuItem);
            sortMusicList(currSortMethod, currSortOrder = SortOrder.ASCENDING);
        });
        // 降序
        descendingMenuItem.addActionListener(e -> {
            updateMenuItemStatus(sortOrderButtonGroup, descendingMenuItem);
            sortMusicList(currSortMethod, currSortOrder = SortOrder.DESCENDING);
        });
        // 按曲名/文件名混合排序
        sortBySongNameAndFileNameMenuItem.addActionListener(e -> {
            updateMenuItemStatus(sortMethodButtonGroup, sortBySongNameAndFileNameMenuItem);
            sortMusicList(currSortMethod = SortMethod.BY_SONG_AND_FILE_NAME, currSortOrder);
        });
        // 按曲名排序
        sortBySongNameMenuItem.addActionListener(e -> {
            updateMenuItemStatus(sortMethodButtonGroup, sortBySongNameMenuItem);
            sortMusicList(currSortMethod = SortMethod.BY_SONG_NAME, currSortOrder);
        });
        // 按艺术家排序
        sortByArtistNameMenuItem.addActionListener(e -> {
            updateMenuItemStatus(sortMethodButtonGroup, sortByArtistNameMenuItem);
            sortMusicList(currSortMethod = SortMethod.BY_ARTIST_NAME, currSortOrder);
        });
        // 按专辑排序
        sortByAlbumNameMenuItem.addActionListener(e -> {
            updateMenuItemStatus(sortMethodButtonGroup, sortByAlbumNameMenuItem);
            sortMusicList(currSortMethod = SortMethod.BY_ALBUM_NAME, currSortOrder);
        });
        // 按文件名排序
        sortByFileNameMenuItem.addActionListener(e -> {
            updateMenuItemStatus(sortMethodButtonGroup, sortByFileNameMenuItem);
            sortMusicList(currSortMethod = SortMethod.BY_FILE_NAME, currSortOrder);
        });
        // 按时长排序
        sortByTimeMenuItem.addActionListener(e -> {
            updateMenuItemStatus(sortMethodButtonGroup, sortByTimeMenuItem);
            sortMusicList(currSortMethod = SortMethod.BY_DURATION, currSortOrder);
        });
        // 按创建时间排序
        sortByCreationTimeMenuItem.addActionListener(e -> {
            updateMenuItemStatus(sortMethodButtonGroup, sortByCreationTimeMenuItem);
            sortMusicList(currSortMethod = SortMethod.BY_CREATION_TIME, currSortOrder);
        });
        // 按修改时间排序
        sortByLastModifiedTimeMenuItem.addActionListener(e -> {
            updateMenuItemStatus(sortMethodButtonGroup, sortByLastModifiedTimeMenuItem);
            sortMusicList(currSortMethod = SortMethod.BY_LAST_MODIFIED_TIME, currSortOrder);
        });
        // 按访问时间排序
        sortByLastAccessTimeMenuItem.addActionListener(e -> {
            updateMenuItemStatus(sortMethodButtonGroup, sortByLastAccessTimeMenuItem);
            sortMusicList(currSortMethod = SortMethod.BY_LAST_ACCESS_TIME, currSortOrder);
        });
        // 按大小排序
        sortBySizeMenuItem.addActionListener(e -> {
            updateMenuItemStatus(sortMethodButtonGroup, sortBySizeMenuItem);
            sortMusicList(currSortMethod = SortMethod.BY_SIZE, currSortOrder);
        });

        sortOrderButtonGroup.add(ascendingMenuItem);
        sortOrderButtonGroup.add(descendingMenuItem);

        sortMethodButtonGroup.add(sortBySongNameAndFileNameMenuItem);
        sortMethodButtonGroup.add(sortBySongNameMenuItem);
        sortMethodButtonGroup.add(sortByArtistNameMenuItem);
        sortMethodButtonGroup.add(sortByAlbumNameMenuItem);
        sortMethodButtonGroup.add(sortByFileNameMenuItem);
        sortMethodButtonGroup.add(sortByTimeMenuItem);
        sortMethodButtonGroup.add(sortByCreationTimeMenuItem);
        sortMethodButtonGroup.add(sortByLastModifiedTimeMenuItem);
        sortMethodButtonGroup.add(sortByLastAccessTimeMenuItem);
        sortMethodButtonGroup.add(sortBySizeMenuItem);

        sortPopupMenu.add(ascendingMenuItem);
        sortPopupMenu.add(descendingMenuItem);
        sortPopupMenu.addSeparator();
        sortPopupMenu.add(sortBySongNameAndFileNameMenuItem);
        sortPopupMenu.add(sortBySongNameMenuItem);
        sortPopupMenu.add(sortByArtistNameMenuItem);
        sortPopupMenu.add(sortByAlbumNameMenuItem);
        sortPopupMenu.add(sortByFileNameMenuItem);
        sortPopupMenu.add(sortByTimeMenuItem);
        sortPopupMenu.add(sortByCreationTimeMenuItem);
        sortPopupMenu.add(sortByLastModifiedTimeMenuItem);
        sortPopupMenu.add(sortByLastAccessTimeMenuItem);
        sortPopupMenu.add(sortBySizeMenuItem);
        sortPopupMenu.bindToButton(sortToolButton);
        themePopupMenu.add(manageThemeMenuItem);
        themePopupMenu.addSeparator();
        themePopupMenu.add(addThemeMenuItem);
        // 个人音乐筛选框
        filterTextField.setHintText(I18n.getText("filterByKeyword"));
        filterTextField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                if (filterTextField.isHintHolding()) return;
                filterPersonalMusic();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                filterPersonalMusic();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {

            }
        });
        // 帮助提示
        localPlaylistToolButton.setToolTipText(I18n.getText("localPlaylistTip"));
        addToolButton.setToolTipText(I18n.getText("addTip"));
        reimportToolButton.setToolTipText(I18n.getText("reimportTip"));
        manageCatalogToolButton.setToolTipText(I18n.getText("manageCatalogTip"));
        removeToolButton.setToolTipText(I18n.getText("removeTip"));
        clearToolButton.setToolTipText(I18n.getText("clearTip"));
        duplicateToolButton.setToolTipText(I18n.getText("duplicateTip"));
        reverseToolButton.setToolTipText(I18n.getText("reverseTip"));
        sortToolButton.setToolTipText(I18n.getText("sortTip"));

        musicToolBar.add(localPlaylistComboBox);
        musicToolBar.add(localPlaylistToolButton);
        musicToolBar.add(musicToolBarSplitLabel);
        musicToolBar.add(addToolButton);
        musicToolBar.add(reimportToolButton);
        musicToolBar.add(manageCatalogToolButton);
        musicToolBar.add(removeToolButton);
        musicToolBar.add(clearToolButton);
        musicToolBar.add(duplicateToolButton);
        musicToolBar.add(reverseToolButton);
        musicToolBar.add(sortToolButton);
        musicToolBar.add(filterTextField);
        musicToolBar.add(countLabel);
        // 加胶水让工具栏左对齐
        musicToolBar.add(CustomBox.createHorizontalGlue());
        leftBox.add(musicToolBar);
    }

    public final ListDataListener countListener = new ListDataListener() {
        @Override
        public void intervalAdded(ListDataEvent e) {
            DefaultListModel model = (DefaultListModel) e.getSource();
            int size = model.size();
            int selectedIndex = collectionTabbedPane.getSelectedIndex();
            if (currPersonalMusicTab == PersonalMusicTabIndex.LOCAL_MUSIC && (model == musicListModel || model == filterModel)
                    || currPersonalMusicTab == PersonalMusicTabIndex.HISTORY && (model == historyModel || model == filterModel)) {
                countLabel.setFormattedText("totalMsg", size);
                musicList.setModel(model);
                if (size == 1) {
                    leftBox.remove(emptyHintPanel);
                    leftBox.add(musicScrollPane);
                    leftBox.repaint();
                }
            } else if (currPersonalMusicTab == PersonalMusicTabIndex.COLLECTION && selectedIndex == CollectionTabIndex.MUSIC
                    && (model == collectionModel || model == filterModel)) {
                countLabel.setFormattedText("totalMsg", size);
                musicList.setModel(model);
                if (size == 1) {
                    musicCollectionLeftBox.remove(emptyHintPanel);
                    musicCollectionLeftBox.add(musicScrollPane);
                    musicCollectionLeftBox.repaint();
                }
            } else if (currPersonalMusicTab == PersonalMusicTabIndex.COLLECTION && selectedIndex != CollectionTabIndex.MUSIC) {
                if (selectedIndex == CollectionTabIndex.PLAYLIST && (model == playlistCollectionModel || model == filterModel)) {
                    countLabel.setFormattedText("totalMsg", size);
                    collectionList.setModel(model);
                } else if (selectedIndex == CollectionTabIndex.ALBUM && (model == albumCollectionModel || model == filterModel)) {
                    countLabel.setFormattedText("totalMsg", size);
                    collectionList.setModel(model);
                } else if (selectedIndex == CollectionTabIndex.ARTIST && (model == artistCollectionModel || model == filterModel)) {
                    countLabel.setFormattedText("totalMsg", size);
                    collectionList.setModel(model);
                } else if (selectedIndex == CollectionTabIndex.RADIO && (model == radioCollectionModel || model == filterModel)) {
                    countLabel.setFormattedText("totalMsg", size);
                    collectionList.setModel(model);
                } else if (selectedIndex == CollectionTabIndex.MV && (model == mvCollectionModel || model == filterModel)) {
                    countLabel.setFormattedText("totalMsg", size);
                    collectionList.setModel(model);
                } else if (selectedIndex == CollectionTabIndex.RANK && (model == rankCollectionModel || model == filterModel)) {
                    countLabel.setFormattedText("totalMsg", size);
                    collectionList.setModel(model);
                } else if (selectedIndex == CollectionTabIndex.USER && (model == userCollectionModel || model == filterModel)) {
                    countLabel.setFormattedText("totalMsg", size);
                    collectionList.setModel(model);
                }
                if (size == 1) {
                    CustomBox box = null;
                    if (selectedIndex == CollectionTabIndex.PLAYLIST) box = playlistCollectionLeftBox;
                    else if (selectedIndex == CollectionTabIndex.ALBUM) box = albumCollectionLeftBox;
                    else if (selectedIndex == CollectionTabIndex.ARTIST) box = artistCollectionLeftBox;
                    else if (selectedIndex == CollectionTabIndex.RADIO) box = radioCollectionLeftBox;
                    else if (selectedIndex == CollectionTabIndex.MV) box = mvCollectionLeftBox;
                    else if (selectedIndex == CollectionTabIndex.RANK) box = rankCollectionLeftBox;
                    else if (selectedIndex == CollectionTabIndex.USER) box = userCollectionLeftBox;
                    box.remove(emptyHintPanel);
                    box.add(collectionScrollPane);
                    box.repaint();
                }
            }
        }

        @Override
        public void intervalRemoved(ListDataEvent e) {
            DefaultListModel model = (DefaultListModel) e.getSource();
            int size = model.size();
            int selectedIndex = collectionTabbedPane.getSelectedIndex();
            if (currPersonalMusicTab == PersonalMusicTabIndex.LOCAL_MUSIC && (model == musicListModel || model == filterModel)
                    || currPersonalMusicTab == PersonalMusicTabIndex.HISTORY && (model == historyModel || model == filterModel)) {
                countLabel.setFormattedText("totalMsg", size);
                if (size == 0) {
                    leftBox.add(emptyHintPanel);
                    leftBox.remove(musicScrollPane);
                    leftBox.repaint();
                }
            } else if (currPersonalMusicTab == PersonalMusicTabIndex.COLLECTION && selectedIndex == CollectionTabIndex.MUSIC
                    && (model == collectionModel || model == filterModel)) {
                countLabel.setFormattedText("totalMsg", size);
                if (size == 0) {
                    musicCollectionLeftBox.remove(musicScrollPane);
                    musicCollectionLeftBox.add(emptyHintPanel);
                    musicCollectionLeftBox.repaint();
                }
            } else if (currPersonalMusicTab == PersonalMusicTabIndex.COLLECTION && selectedIndex != CollectionTabIndex.MUSIC) {
                if (selectedIndex == CollectionTabIndex.PLAYLIST && (model == playlistCollectionModel || model == filterModel)) {
                    countLabel.setFormattedText("totalMsg", size);
                } else if (selectedIndex == CollectionTabIndex.ALBUM && (model == albumCollectionModel || model == filterModel)) {
                    countLabel.setFormattedText("totalMsg", size);
                } else if (selectedIndex == CollectionTabIndex.ARTIST && (model == artistCollectionModel || model == filterModel)) {
                    countLabel.setFormattedText("totalMsg", size);
                } else if (selectedIndex == CollectionTabIndex.RADIO && (model == radioCollectionModel || model == filterModel)) {
                    countLabel.setFormattedText("totalMsg", size);
                } else if (selectedIndex == CollectionTabIndex.MV && (model == mvCollectionModel || model == filterModel)) {
                    countLabel.setFormattedText("totalMsg", size);
                } else if (selectedIndex == CollectionTabIndex.RANK && (model == rankCollectionModel || model == filterModel)) {
                    countLabel.setFormattedText("totalMsg", size);
                } else if (selectedIndex == CollectionTabIndex.USER && (model == userCollectionModel || model == filterModel)) {
                    countLabel.setFormattedText("totalMsg", size);
                }
                if (size == 0) {
                    CustomBox box = null;
                    if (selectedIndex == CollectionTabIndex.PLAYLIST) box = playlistCollectionLeftBox;
                    else if (selectedIndex == CollectionTabIndex.ALBUM) box = albumCollectionLeftBox;
                    else if (selectedIndex == CollectionTabIndex.ARTIST) box = artistCollectionLeftBox;
                    else if (selectedIndex == CollectionTabIndex.RADIO) box = radioCollectionLeftBox;
                    else if (selectedIndex == CollectionTabIndex.MV) box = mvCollectionLeftBox;
                    else if (selectedIndex == CollectionTabIndex.RANK) box = rankCollectionLeftBox;
                    else if (selectedIndex == CollectionTabIndex.USER) box = userCollectionLeftBox;
                    box.remove(collectionScrollPane);
                    box.add(emptyHintPanel);
                    box.repaint();
                }
            }
        }

        @Override
        public void contentsChanged(ListDataEvent e) {

        }
    };

    // 初始化个人音乐列表
    private void initMusicList() {
        musicListModel.addListDataListener(countListener);
        historyModel.addListDataListener(countListener);
        collectionModel.addListDataListener(countListener);
        playlistCollectionModel.addListDataListener(countListener);
        albumCollectionModel.addListDataListener(countListener);
        artistCollectionModel.addListDataListener(countListener);
        radioCollectionModel.addListDataListener(countListener);
        mvCollectionModel.addListDataListener(countListener);
        rankCollectionModel.addListDataListener(countListener);
        userCollectionModel.addListDataListener(countListener);
        filterModel.addListDataListener(countListener);

        musicList.setModel(musicListModel);
        musicList.on(ListAction.PLAY, () -> playListRow(musicList));
        musicList.on(ListAction.NEXT, () -> queueSelectionNext(musicList));
        musicList.setAvailableWhen(ListAction.DOWNLOAD, () -> musicList.getSelectedValuesList().stream().anyMatch(NetMusicInfo.class::isInstance));
        musicList.on(ListAction.FAVORITE, () -> collectMenuItem.doClick(0));
        musicList.on(ListAction.REMOVE, () -> removeMenuItem.doClick(0));
        musicList.enableReorder(() -> musicList.getModel() == musicListModel || musicList.getModel() == collectionModel, order -> {
        });
        musicList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseReleased(MouseEvent e) {
                // 鼠标左键双击播放
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
                    requestPlayback(musicList, false);
                }
                // 鼠标右键弹出菜单
                else if (SwingUtilities.isRightMouseButton(e)) {
                    if (musicList.getModel().getSize() != 0) {
                        // 得到鼠标光标所在的选项并选中
                        int index = musicList.indexAt(e.getPoint());
                        if (index != -1 && !musicList.isSelectedIndex(index)
                                || musicList.isSelectedIndex(index) && musicList.getSelectedIndices().length == 1) {
                            musicList.setSelectedIndex(index);
                            MusicResource resource = musicList.getSelectedValue();
                            boolean isNet = resource instanceof NetMusicInfo;
                            boolean fileExists = resource instanceof AudioFile && ((AudioFile) resource).exists();
                            downloadMenuItem.setEnabled(isNet);
                            commentMenuItem.setEnabled(isNet);
                            sheetMenuItem.setEnabled(isNet);
                            similarSongMenuItem.setEnabled(isNet);
                            relatedPlaylistMenuItem.setEnabled(isNet);
                            authorMenuItem.setEnabled(isNet);
                            albumMenuItem.setEnabled(isNet);
                            recRadioMenuItem.setEnabled(isNet);
                            relatedMvMenuItem.setEnabled(isNet);
                            playMvMenuItem.setEnabled(isNet && ((NetMusicInfo) resource).hasMv());
                            if (hasBeenCollected(resource)) {
                                collectMenuItem.setIcon(ThemeIcon.dye(cancelCollectionMenuItemIcon, ThemeManager.target().icon));
                                collectMenuItem.setText(I18n.getText("collectedMenuItem"));
                            } else {
                                collectMenuItem.setIcon(ThemeIcon.dye(collectMenuItemIcon, ThemeManager.target().icon));
                                collectMenuItem.setText(I18n.getText("collectMenuItem"));
                            }
                            locateFileMenuItem.setEnabled(!isNet && fileExists);
                            editInfoMenuItem.setEnabled(!isNet && fileExists);
                        } else {
                            List<MusicResource> list = musicList.getSelectedValuesList();
                            for (MusicResource resource : list) {
                                downloadMenuItem.setEnabled(resource instanceof NetMusicInfo);
                                if (downloadMenuItem.isEnabled()) break;
                            }
                            MusicResource first = list.get(0);
                            boolean isNet = first instanceof NetMusicInfo;
                            boolean fileExists = first instanceof AudioFile && ((AudioFile) first).exists();
                            commentMenuItem.setEnabled(isNet);
                            sheetMenuItem.setEnabled(isNet);
                            similarSongMenuItem.setEnabled(isNet);
                            relatedPlaylistMenuItem.setEnabled(isNet);
                            authorMenuItem.setEnabled(isNet);
                            albumMenuItem.setEnabled(isNet);
                            recRadioMenuItem.setEnabled(isNet);
                            relatedMvMenuItem.setEnabled(isNet);
                            playMvMenuItem.setEnabled(isNet);
                            if (hasBeenCollected(first)) {
                                collectMenuItem.setIcon(ThemeIcon.dye(cancelCollectionMenuItemIcon, ThemeManager.target().icon));
                                collectMenuItem.setText(I18n.getText("collectedMenuItem"));
                            } else {
                                collectMenuItem.setIcon(ThemeIcon.dye(collectMenuItemIcon, ThemeManager.target().icon));
                                collectMenuItem.setText(I18n.getText("collectMenuItem"));
                            }
                            locateFileMenuItem.setEnabled(!isNet && fileExists);
                            editInfoMenuItem.setEnabled(!isNet && fileExists);
                        }

                        musicPopupMenu.show(musicList, e.getX(), e.getY());
                    }
                }
            }
        });
        // 右键菜单播放
        playMenuItem.addActionListener(e -> requestPlayback(musicList, false));
        // 下一首播放
        nextPlayMenuItem.addActionListener(e -> queueSelectionNext(musicList));
        // 右键菜单打开文件所在位置
        musicList.bind(ListAction.LOCATE, locateFileMenuItem, () -> {
            MusicResource resource = musicList.getSelectedValue();
            if (resource instanceof AudioFile) {
                File file = ((AudioFile) resource);
                DesktopUtil.explore(file.exists() ? file : file.getParentFile());
            }
        });
        // 右键菜单编辑歌曲信息
        editInfoMenuItem.addActionListener(e -> {
            MusicResource resource = musicList.getSelectedValue();
            if (resource instanceof AudioFile) {
                AudioFile file = ((AudioFile) resource);
                if (file.exists()) {
                    editInfo(file);
                    updateRenderer(musicList);
                } else new TipDialog(THIS, I18n.getText("fileNotFoundMsg")).showDialog();
            }
        });
        // 右键菜单删除
        removeMenuItem.addActionListener(e -> removeToolButton.doClick());
        // 右键菜单收藏/取消收藏
        collectMenuItem.addActionListener(e -> {
//            ListModel<MusicResource> model = musicList.getModel();
//            boolean needRefresh = model == collectionModel;
//            if (collectMenuItem.getText().equals(COLLECT_MENU_ITEM_TEXT)) {
//                List<MusicResource> values = musicList.getSelectedValuesList();
//                if (needRefresh) musicList.setModel(emptyListModel);
//                for (int i = values.size() - 1; i >= 0; i--) {
//                    MusicResource resource = values.get(i);
//                    if (hasBeenCollected(resource)) continue;
//                    collectionModel.add(0, resource);
//                    if (player.loadedMusicResource(resource))
//                        collectButton.setIcon(ThemeIcon.dye(hasCollectedIcon, ThemeManager.target().icon));
//                }
//                if (needRefresh) musicList.setModel(model);
//                new TipDialog(THIS, COLLECT_SUCCESS_MSG).showDialog();
//            } else {
//                List<MusicResource> values = musicList.getSelectedValuesList();
//                if (needRefresh) musicList.setModel(emptyListModel);
//                values.forEach(resource -> {
//                    if (hasBeenCollected(resource)) {
//                        collectionModel.removeElement(resource);
//                        if (player.loadedMusicResource(resource))
//                            collectButton.setIcon(ThemeIcon.dye(collectIcon, ThemeManager.target().icon));
//                    }
//                });
//                if (needRefresh) musicList.setModel(model);
//                new TipDialog(THIS, CANCEL_COLLECTION_SUCCESS_MSG).showDialog();
//            }
            AddToFavoritesDialog d = new AddToFavoritesDialog(THIS, musicList.getSelectedValuesList());
            d.showDialog();
        });
        // 右键菜单播放 MV
        musicList.bind(ListAction.VIDEO, playMvMenuItem, () -> playMv(MvCompSourceType.MUSIC_LIST));
        // 右键菜单下载
        musicList.bind(ListAction.DOWNLOAD, downloadMenuItem, () -> {
            List values = musicList.getSelectedValuesList();
            multiDownload(values);
        });
        // 右键菜单查看评论
        commentMenuItem.addActionListener(e -> {
            MusicResource resource = musicList.getSelectedValue();
            if (resource instanceof NetMusicInfo) {
                getComments((NetMusicInfo) resource, true);
            }
        });
        // 右键菜单查看乐谱
        sheetMenuItem.addActionListener(e -> {
            MusicResource resource = musicList.getSelectedValue();
            if (resource instanceof NetMusicInfo) {
                getSheets((NetMusicInfo) resource, true);
            }
        });
        // 右键菜单搜索这首歌曲
        searchSongMenuItem.addActionListener(e -> {
            MusicResource resource = musicList.getSelectedValue();
            selectMusicHallDetail(TabIndex.NET_MUSIC);
            if (currMusicMusicInfo != null) netMusicBackwardButton.doClick();
            musicHallSearchTextField.requestFocus();
            if (resource instanceof NetMusicInfo) {
                musicHallSearchTextField.setText(((NetMusicInfo) resource).toKeywords());
            } else musicHallSearchTextField.setText(((AudioFile) resource).toKeywords());
            submitMusicHallSearch();
        });
        // 右键菜单查看相似歌曲
        similarSongMenuItem.addActionListener(e -> netMusicSimilarSongMenuItem.doClick());
        // 右键菜单查看相关歌单
        relatedPlaylistMenuItem.addActionListener(e -> netMusicRelatedPlaylistMenuItem.doClick());
        // 查看歌手/作者
        musicList.bind(ListAction.ARTIST, authorMenuItem, () -> netMusicAuthorMenuItem.doClick());
        // 查看专辑/电台
        musicList.bind(ListAction.ALBUM, albumMenuItem, () -> netMusicAlbumMenuItem.doClick());
        // 查看推荐电台
        recRadioMenuItem.addActionListener(e -> netMusicRecRadioMenuItem.doClick());
        // 右键菜单查看相关 MV
        relatedMvMenuItem.addActionListener(e -> netMusicRelatedMvMenuItem.doClick());
        // 右键菜单复制名称
        copyNameMenuItem.addActionListener(e -> {
            MusicResource resource = musicList.getSelectedValue();
            String s = null;
            if (resource instanceof AudioFile) s = resource.toString();
            else if (resource instanceof NetMusicInfo) s = ((NetMusicInfo) resource).toSimpleString();
            copyToClipboard(s);
        });

        musicPopupMenu.add(playMenuItem);
        musicPopupMenu.add(nextPlayMenuItem);
        musicPopupMenu.add(playMvMenuItem);
        musicPopupMenu.addSeparator();
        musicPopupMenu.add(collectMenuItem);
        musicPopupMenu.add(downloadMenuItem);
        musicPopupMenu.add(commentMenuItem);
        musicPopupMenu.add(sheetMenuItem);
        musicPopupMenu.addSeparator();
        musicPopupMenu.add(searchSongMenuItem);
        musicPopupMenu.add(similarSongMenuItem);
        musicPopupMenu.addSeparator();
        musicPopupMenu.add(relatedPlaylistMenuItem);
        musicPopupMenu.add(authorMenuItem);
        musicPopupMenu.add(albumMenuItem);
        musicPopupMenu.add(recRadioMenuItem);
        musicPopupMenu.add(relatedMvMenuItem);
        musicPopupMenu.addSeparator();
        musicPopupMenu.add(copyNameMenuItem);
        musicPopupMenu.add(locateFileMenuItem);
        musicPopupMenu.add(editInfoMenuItem);
        musicPopupMenu.add(removeMenuItem);

        musicHeaderPanel = new ListHeader(musicList, this::toggleListDensity,
                musicSourceHeaderLabel, musicNameHeaderLabel, musicArtistHeaderLabel,
                musicAlbumHeaderLabel, musicDurationHeaderLabel);
        musicScrollPane.setColumnHeaderView(musicHeaderPanel);
        // 最佳大小
        musicScrollPane.setPreferredSize(new HDDimension(260, 3000));
        leftBox.add(musicScrollPane);
    }

    // 在线音乐跳页事件
    private void netMusicGoPage(int page) {
        if (currMusicMusicInfo != null) loadSimilarTracks(currMusicMusicInfo);
        else if (StringUtil.notEmpty(netMusicCurrKeyword)) loadTrackPage(netMusicCurrKeyword, page);
    }

    // 相似歌曲与关键词结果共用返回、遮罩与请求取消逻辑。
    private void loadSimilarTracks(NetMusicInfo track) {
        hallPage.related(track, details::getSimilarSongs, result -> {
            selectMusicHallDetail(TabIndex.NET_MUSIC);
            currMusicMusicInfo = track;
            netMusicCurrPage = netMusicMaxPage = 1;
            hallPage.reset(netLeftBox, null, netMusicToolBar, netMusicBackwardButton, netMusicCountPanel);
            netMusicTitleLabel.setLocalizedHtml(track.toSimpleString(), I18n.getText("similarTrackSuffix"));
            netMusicToolBar.add(CustomBox.createHorizontalGlue());
            netMusicToolBar.add(netMusicTitleLabel);
            netMusicToolBar.add(CustomBox.createHorizontalGlue());
            netMusicCountLabel.setFormattedText("paginationMsg", 1, 1);
            netMusicSourceComboBox.setVisible(false);
            netMusicSearchTypeComboBox.setVisible(false);
            netMusicSearchSubTypeComboBox.setVisible(false);
            hallPage.showResults(result.data, netMusicList, netMusicListModel, netLeftBox,
                    netMusicKeywordsPanelScrollPane, netMusicScrollPane, NetMusicInfo::setInvokeLater);
        });
    }

    // 初始化在线音乐工具栏
    private void initNetMusicToolBar() {
        musicHallSearchTextField.getDocument().addDocumentListener(new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
                scheduleSearchSuggestions();
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
                scheduleSearchSuggestions();
            }

            @Override
            public void changedUpdate(DocumentEvent e) {

            }

        });
        // 返回关键词面板事件
        netMusicBackwardButton.addActionListener(e -> {
            netMusicListModel.clear();
            currMusicMusicInfo = null;
            hallPage.back(netLeftBox, netMusicKeywordsPanelScrollPane, netMusicScrollPane,
                    netMusicToolBar, netMusicBackwardButton, netMusicCountPanel);
        });
        // 搜索按钮事件

        for (String name : NetResourceSource.NAMES) netMusicSourceComboBox.addItem(name);
        netMusicSourceComboBox.addItemListener(e -> {
            // 避免事件被处理 2 次！
            if (e.getStateChange() != ItemEvent.SELECTED) return;
            if (getSelectedTab() == TabIndex.NET_MUSIC) submitMusicHallSearch();
        });
        netMusicSearchTypeComboBox.addItem(I18n.getText("general"));
        netMusicSearchTypeComboBox.addItem(I18n.getText("lyric"));
        netMusicSearchTypeComboBox.addItem(I18n.getText("program"));
        netMusicSearchTypeComboBox.addItemListener(e -> {
            // 避免事件被处理 2 次！
            if (e.getStateChange() != ItemEvent.SELECTED) return;
            if (getSelectedTab() == TabIndex.NET_MUSIC) submitMusicHallSearch();
        });
        netMusicSearchSubTypeComboBox.addItemListener(e -> {
            // 避免事件被处理 2 次！
            if (e.getStateChange() != ItemEvent.SELECTED) return;
            if (!addingProgramSearchTags && getSelectedTab() == TabIndex.NET_MUSIC) submitMusicHallSearch();
        });
        netMusicSearchSubTypeComboBox.setVisible(false);
        // 刷新按钮事件
        netMusicRefreshButton.addActionListener(e -> {
            netMusicGoPage(netMusicCurrPage);
        });

        // 按钮大小限制
        HDDimension d = new HDDimension(30, 30);
        netMusicRefreshButton.setPreferredSize(d);
        // 帮助提示
        netMusicBackwardButton.setToolTipText(I18n.getText("showKeywordPanelTip"));
        netMusicRefreshButton.setToolTipText(I18n.getText("refreshTip"));

        // 透明度
        netMusicCountLabel.setOpacity(0.5f);

        // 回到关键词面板起始不可用
        netMusicBackwardButton.setEnabled(false);

        netLeftBox.add(netMusicToolBar);

        // 歌曲数量标签
        netMusicCountPanel.add(netMusicSourceComboBox);
        netMusicCountPanel.add(netMusicSearchTypeComboBox);
        netMusicCountPanel.add(netMusicSearchSubTypeComboBox);
        netMusicPages.install(THIS, netMusicCountPanel, netMusicCountLabel, netMusicRefreshButton, () ->
                new PageControls.Page(netMusicCurrPage, netMusicMaxPage, this::netMusicGoPage));
        netMusicCountPanel.setMaximumSize(new HDDimension(Integer.MAX_VALUE, 30));
        netMusicCountPanel.setVisible(false);
        netLeftBox.add(netMusicCountPanel);
    }

    // 初始化在线音乐列表
    private void initNetMusicList() {
        netMusicList.setModel(netMusicListModel);
        netMusicList.on(ListAction.PLAY, () -> playListRow(netMusicList));
        netMusicList.on(ListAction.NEXT, () -> queueSelectionNext(netMusicList));
        netMusicList.on(ListAction.FAVORITE, () -> netMusicCollectMenuItem.doClick(0));
        netMusicList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseReleased(MouseEvent e) {
                // 鼠标左键双击播放
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
                    requestPlayback(netMusicList, false);
                }
                // 右键弹出菜单
                else if (SwingUtilities.isRightMouseButton(e)) {
                    if (netMusicList.getModel().getSize() != 0) {
                        // 得到鼠标光标所在的选项并选中
                        int index = netMusicList.indexAt(e.getPoint());
                        if (index == -1) return;
                        if (!netMusicList.isSelectedIndex(index)) netMusicList.setSelectedIndex(index);
                        NetMusicInfo musicInfo = netMusicList.getSelectedValue();
                        netMusicPlayMvMenuItem.setEnabled(musicInfo.hasMv());
                        if (hasBeenCollected(musicInfo)) {
                            netMusicCollectMenuItem.setIcon(ThemeIcon.dye(cancelCollectionMenuItemIcon, ThemeManager.target().icon));
                            netMusicCollectMenuItem.setText(I18n.getText("collectedMenuItem"));
                        } else {
                            netMusicCollectMenuItem.setIcon(ThemeIcon.dye(collectMenuItemIcon, ThemeManager.target().icon));
                            netMusicCollectMenuItem.setText(I18n.getText("collectMenuItem"));
                        }

                        netMusicPopupMenu.show(netMusicList, e.getX(), e.getY());
                    }
                }
            }
        });
        // 播放在线音乐
        netMusicPlayMenuItem.addActionListener(e -> {
            requestPlayback(netMusicList, false);
        });
        // 下一首播放
        netMusicNextPlayMenuItem.addActionListener(e -> queueSelectionNext(netMusicList));
        // 收藏在线音乐
        netMusicCollectMenuItem.addActionListener(e -> {
//            ListModel<MusicResource> model = musicList.getModel();
//            boolean needRefresh = model == collectionModel;
//            if (netMusicCollectMenuItem.getText().equals(COLLECT_MENU_ITEM_TEXT)) {
//                List<NetMusicInfo> values = netMusicList.getSelectedValuesList();
//                if (needRefresh) musicList.setModel(emptyListModel);
//                for (int i = values.size() - 1; i >= 0; i--) {
//                    NetMusicInfo musicInfo = values.get(i);
//                    if (hasBeenCollected(musicInfo)) continue;
//                    collectionModel.add(0, musicInfo);
//                    if (player.loadedMusicResource(musicInfo))
//                        collectButton.setIcon(ThemeIcon.dye(hasCollectedIcon, ThemeManager.target().icon));
//                }
//                if (needRefresh) musicList.setModel(model);
//                new TipDialog(THIS, COLLECT_SUCCESS_MSG).showDialog();
//            } else {
//                List<NetMusicInfo> values = netMusicList.getSelectedValuesList();
//                if (needRefresh) musicList.setModel(emptyListModel);
//                values.forEach(musicInfo -> {
//                    if (hasBeenCollected(musicInfo)) {
//                        collectionModel.removeElement(musicInfo);
//                        if (player.loadedMusicResource(musicInfo))
//                            collectButton.setIcon(ThemeIcon.dye(collectIcon, ThemeManager.target().icon));
//                    }
//                });
//                if (needRefresh) musicList.setModel(model);
//                new TipDialog(THIS, CANCEL_COLLECTION_SUCCESS_MSG).showDialog();
//            }
            List<NetMusicInfo> values = netMusicList.getSelectedValuesList();
            // 集合中元素类型向上转换
            List<MusicResource> resources = new ArrayList<>(values);
            AddToFavoritesDialog d = new AddToFavoritesDialog(THIS, resources);
            d.showDialog();
        });
        // 播放在线音乐的 MV
        netMusicList.bind(ListAction.VIDEO, netMusicPlayMvMenuItem, () -> {
            playMv(MvCompSourceType.NET_MUSIC_LIST);
        });
        // 下载在线音乐
        netMusicList.bind(ListAction.DOWNLOAD, netMusicDownloadMenuItem, () -> {
            List values = netMusicList.getSelectedValuesList();
            multiDownload(values);
        });
        // 查看评论
        netMusicCommentMenuItem.addActionListener(e -> {
            getComments(netMusicList.getSelectedValue(), true);
        });
        // 查看乐谱
        netMusicSheetMenuItem.addActionListener(e -> {
            getSheets(netMusicList.getSelectedValue(), true);
        });
        // 搜索这首歌曲
        netMusicSearchSongMenuItem.addActionListener(e -> {
            NetMusicInfo musicInfo = netMusicList.getSelectedValue();
            selectMusicHallDetail(TabIndex.NET_MUSIC);
            if (currMusicMusicInfo != null) netMusicBackwardButton.doClick();
            musicHallSearchTextField.requestFocus();
            musicHallSearchTextField.setText(musicInfo.toKeywords());
            submitMusicHallSearch();
        });
        // 查看相似歌曲
        netMusicSimilarSongMenuItem.addActionListener(e -> {
            NetMusicInfo musicInfo;
            int selectedIndex = getSelectedTab();
            if (selectedIndex == TabIndex.PERSONAL && currPersonalMusicTab != PersonalMusicTabIndex.COLLECTION
                    || selectedIndex == TabIndex.PERSONAL && collectionTabbedPane.getSelectedIndex() == CollectionTabIndex.MUSIC) {
                musicInfo = (NetMusicInfo) musicList.getSelectedValue();
            } else if (selectedIndex == TabIndex.PLAY_QUEUE) musicInfo = (NetMusicInfo) playQueue.getSelectedValue();
            else musicInfo = netMusicList.getSelectedValue();
            if (musicInfo != null) loadSimilarTracks(musicInfo);
        });
        // 查看相关歌单
        netMusicRelatedPlaylistMenuItem.addActionListener(e -> {
            NetMusicInfo musicInfo;
            int selectedIndex = getSelectedTab();
            if (selectedIndex == TabIndex.PERSONAL && currPersonalMusicTab != PersonalMusicTabIndex.COLLECTION
                    || selectedIndex == TabIndex.PERSONAL && collectionTabbedPane.getSelectedIndex() == CollectionTabIndex.MUSIC) {
                musicInfo = (NetMusicInfo) musicList.getSelectedValue();
            } else if (selectedIndex == TabIndex.PLAY_QUEUE) musicInfo = (NetMusicInfo) playQueue.getSelectedValue();
            else musicInfo = netMusicList.getSelectedValue();
            loadingAndRun(() -> {
                try {
                    clearRequestForPlaylist();
                    // 搜索相关歌单
                    CommonResult<NetPlaylistInfo> result = details.getRelatedPlaylists(currPlaylistMusicInfo = musicInfo);
                    List<NetPlaylistInfo> playlistInfos = result.data;
                    netPlaylistCurrPage = netPlaylistMaxPage = 1;
                    // 标题
                    netPlaylistTitleLabel.setLocalizedHtml(musicInfo.toSimpleString(), I18n.getText("relatedPlaylistSuffix"));
                    netPlaylistToolBar.removeAll();
                    netPlaylistToolBar.add(CustomBox.createHorizontalGlue());
                    netPlaylistToolBar.add(netPlaylistTitleLabel);
                    netPlaylistToolBar.add(CustomBox.createHorizontalGlue());
                    // 更新数量显示
                    netPlaylistCountLabel.setFormattedText("paginationMsg", netPlaylistCurrPage, netPlaylistMaxPage);
                    netPlaylistCountPanel.add(netPlaylistCountLabel, netPlaylistCountPanel.getComponentIndex(netPlaylistCountLabel));
                    netPlaylistLeftBox.add(netPlaylistCountPanel);
                    netPlaylistSourceComboBox.setVisible(false);
                    netPlaylistPlayAllButton.setVisible(false);
                    netPlaylistCountPanel.setVisible(true);
                    // 添加数据建议在更新数量显示之后，不然有时候会出现显示不出来的情况！
                    netPlaylistList.setModel(emptyListModel);
                    netPlaylistListModel.clear();
                    playlistInfos.forEach(playlistInfo -> {
                        updateCollection(playlistInfo);
                        // 设置图片加载后重绘的事件
                        playlistInfo.setInvokeLater(() -> {
                            updateRenderer(netPlaylistList);
                            updateRenderer(collectionList);
                            netPlaylistList.repaint();
                            collectionList.repaint();
                        });
                        netPlaylistListModel.addElement(playlistInfo);
                    });
                    netPlaylistList.setModel(netPlaylistListModel);
                    netPlaylistBackwardButton.setEnabled(true);
                    netPlaylistLeftBox.remove(netPlaylistKeywordsPanelScrollPane);
                    netPlaylistLeftBox.remove(playlistListBox);
                    if (netPlaylistListModel.isEmpty()) {
                        netPlaylistLeftBox.remove(netPlaylistScrollPane);
                        netPlaylistLeftBox.add(emptyHintPanel);
                    } else {
                        netPlaylistLeftBox.remove(emptyHintPanel);
                        netPlaylistLeftBox.add(netPlaylistScrollPane);
                    }
                    netPlaylistScrollPane.setVBarValue(0);
                    selectMusicHallDetail(TabIndex.NET_PLAYLIST);
                } catch (Exception exception) {
                    UiErrors.handleResourceException(exception, THIS);
                }
            });
        });
        // 查看歌手/作者
        netMusicList.bind(ListAction.ARTIST, netMusicAuthorMenuItem, () -> {
            NetMusicInfo musicInfo;
            if (currPaneType == CenterPaneType.LYRIC) musicInfo = player.getMusicInfo();
            else {
                int selectedIndex = getSelectedTab();
                if (selectedIndex == TabIndex.PERSONAL && currPersonalMusicTab != PersonalMusicTabIndex.COLLECTION
                        || selectedIndex == TabIndex.PERSONAL && collectionTabbedPane.getSelectedIndex() == CollectionTabIndex.MUSIC) {
                    musicInfo = (NetMusicInfo) musicList.getSelectedValue();
                } else if (selectedIndex == TabIndex.PLAY_QUEUE)
                    musicInfo = (NetMusicInfo) playQueue.getSelectedValue();
                else musicInfo = netMusicList.getSelectedValue();
            }
            loadingAndRun(() -> {
                try {
                    if (musicInfo.isProgram()) {
                        clearRequestForUser();
                        // 获取作者
                        currAuthorMusicInfo = musicInfo;
                        CommonResult<NetUserInfo> result = details.getUserInfo(musicInfo.getSource(), musicInfo.getArtistId());
                        List<NetUserInfo> userInfos = result.data;
                        netUserCurrPage = netUserMaxPage = 1;
                        // 标题
                        netUserTitleLabel.setLocalizedHtml(musicInfo.toSimpleString(), I18n.getText("authorSuffix"));
                        netUserToolBar.removeAll();
                        netUserToolBar.add(CustomBox.createHorizontalGlue());
                        netUserToolBar.add(netUserTitleLabel);
                        netUserToolBar.add(CustomBox.createHorizontalGlue());
                        // 更新数量显示
                        netUserCountLabel.setFormattedText("paginationMsg", netUserCurrPage, netUserMaxPage);
                        netUserCountPanel.add(netUserCountLabel, netUserCountPanel.getComponentIndex(netUserCountLabel));
                        netUserLeftBox.add(netUserCountPanel);
                        netUserSourceComboBox.setVisible(false);
                        netUserPlayAllButton.setVisible(false);
                        netUserRecordTypeComboBox.setVisible(false);
                        netUserCountPanel.setVisible(true);
                        // 添加数据建议在更新数量显示之后，不然有时候会出现显示不出来的情况！
                        netUserList.setModel(emptyListModel);
                        netUserListModel.clear();
                        userInfos.forEach(userInfo -> {
                            updateCollection(userInfo);
                            // 设置图片加载后重绘的事件
                            userInfo.setInvokeLater(() -> {
                                updateRenderer(netUserList);
                                updateRenderer(collectionList);
                                netUserList.repaint();
                                collectionList.repaint();
                            });
                            netUserListModel.addElement(userInfo);
                        });
                        netUserList.setModel(netUserListModel);
                        netUserBackwardButton.setEnabled(true);
                        netUserLeftBox.remove(netUserKeywordsPanelScrollPane);
                        netUserLeftBox.remove(userListBox);
                        if (netUserListModel.isEmpty()) {
                            netUserLeftBox.remove(netUserScrollPane);
                            netUserLeftBox.add(emptyHintPanel);
                        } else {
                            netUserLeftBox.remove(emptyHintPanel);
                            netUserLeftBox.add(netUserScrollPane);
                        }
                        netUserScrollPane.setVBarValue(0);
                        selectMusicHallDetail(TabIndex.NET_USER);
                    } else {
                        clearRequestForArtist();
                        // 获取歌手
                        currArtistMusicInfo = musicInfo;
                        CommonResult<NetArtistInfo> result = details.getArtistInfo(musicInfo.getSource(), musicInfo.getArtistId());
                        List<NetArtistInfo> artistInfos = result.data;
                        netArtistCurrPage = netArtistMaxPage = 1;
                        // 标题
                        netArtistTitleLabel.setLocalizedHtml(currArtistMusicInfo.toSimpleString(), I18n.getText("artistSuffix"));
                        netArtistToolBar.removeAll();
                        netArtistToolBar.add(CustomBox.createHorizontalGlue());
                        netArtistToolBar.add(netArtistTitleLabel);
                        netArtistToolBar.add(CustomBox.createHorizontalGlue());
                        // 更新数量显示
                        netArtistCountLabel.setFormattedText("paginationMsg", netArtistCurrPage, netArtistMaxPage);
                        netArtistCountPanel.add(netArtistCountLabel, netArtistCountPanel.getComponentIndex(netArtistCountLabel));
                        netArtistLeftBox.add(netArtistCountPanel);
                        netArtistSourceComboBox.setVisible(false);
                        netArtistPlayAllButton.setVisible(false);
                        netArtistCountPanel.setVisible(true);
                        // 添加数据建议在更新数量显示之后，不然有时候会出现显示不出来的情况！
                        netArtistList.setModel(emptyListModel);
                        netArtistListModel.clear();
                        artistInfos.forEach(artistInfo -> {
                            updateCollection(artistInfo);
                            // 设置图片加载后重绘的事件
                            artistInfo.setInvokeLater(() -> {
                                updateRenderer(netArtistList);
                                updateRenderer(collectionList);
                                netArtistList.repaint();
                                collectionList.repaint();
                            });
                            netArtistListModel.addElement(artistInfo);
                        });
                        netArtistList.setModel(netArtistListModel);
                        netArtistBackwardButton.setEnabled(true);
                        netArtistLeftBox.remove(netArtistKeywordsPanelScrollPane);
                        netArtistLeftBox.remove(artistListBox);
                        if (netArtistListModel.isEmpty()) {
                            netArtistLeftBox.remove(netArtistScrollPane);
                            netArtistLeftBox.add(emptyHintPanel);
                        } else {
                            netArtistLeftBox.remove(emptyHintPanel);
                            netArtistLeftBox.add(netArtistScrollPane);
                        }
                        netArtistScrollPane.setVBarValue(0);
                        selectMusicHallDetail(TabIndex.NET_ARTIST);
                    }
                } catch (Exception exception) {
                    UiErrors.handleResourceException(exception, THIS);
                }
            });
        });
        // 查看专辑/电台
        netMusicList.bind(ListAction.ALBUM, netMusicAlbumMenuItem, () -> {
            NetMusicInfo musicInfo;
            if (currPaneType == CenterPaneType.LYRIC) musicInfo = player.getMusicInfo();
            else {
                int selectedIndex = getSelectedTab();
                if (selectedIndex == TabIndex.PERSONAL && currPersonalMusicTab != PersonalMusicTabIndex.COLLECTION
                        || selectedIndex == TabIndex.PERSONAL && collectionTabbedPane.getSelectedIndex() == CollectionTabIndex.MUSIC) {
                    musicInfo = (NetMusicInfo) musicList.getSelectedValue();
                } else if (selectedIndex == TabIndex.PLAY_QUEUE)
                    musicInfo = (NetMusicInfo) playQueue.getSelectedValue();
                else musicInfo = netMusicList.getSelectedValue();
            }
            loadingAndRun(() -> {
                try {
                    if (musicInfo.isProgram()) {
                        clearRequestForRadio();
                        // 获取歌曲电台
                        currRadioMusicInfo = musicInfo;
                        CommonResult<NetRadioInfo> result = details.getRadioInfo(musicInfo.getSource(), musicInfo.getAlbumId());
                        List<NetRadioInfo> radioInfos = result.data;
                        Integer total = result.total;
                        netRadioMaxPage = PageUtil.totalPageAtLeastOne(total, limit);
                        // 标题
                        netRadioTitleLabel.setLocalizedHtml(musicInfo.toSimpleString(), I18n.getText("radioSuffix"));
                        netRadioToolBar.removeAll();
                        netRadioToolBar.add(CustomBox.createHorizontalGlue());
                        netRadioToolBar.add(netRadioTitleLabel);
                        netRadioToolBar.add(CustomBox.createHorizontalGlue());
                        // 更新数量显示
                        netRadioCountLabel.setFormattedText("paginationMsg", netRadioCurrPage, netRadioMaxPage);
                        netRadioCountPanel.add(netRadioCountLabel, netRadioCountPanel.getComponentIndex(netRadioCountLabel));
                        netRadioLeftBox.add(netRadioCountPanel);
                        netRadioSourceComboBox.setVisible(false);
                        netRadioSortTypeComboBox.setVisible(false);
                        netRadioPlayAllButton.setVisible(false);
                        netRadioCountPanel.setVisible(true);
                        // 添加数据建议在更新数量显示之后，不然有时候会出现显示不出来的情况！
                        netRadioList.setModel(emptyListModel);
                        netRadioListModel.clear();
                        radioInfos.forEach(radioInfo -> {
                            updateCollection(radioInfo);
                            // 设置图片加载后重绘的事件
                            radioInfo.setInvokeLater(() -> {
                                updateRenderer(netRadioList);
                                updateRenderer(collectionList);
                                netRadioList.repaint();
                                collectionList.repaint();
                            });
                            netRadioListModel.addElement(radioInfo);
                        });
                        netRadioList.setModel(netRadioListModel);
                        netRadioBackwardButton.setEnabled(true);
                        netRadioLeftBox.remove(netRadioKeywordsPanelScrollPane);
                        netRadioLeftBox.remove(radioListBox);
                        if (netRadioListModel.isEmpty()) {
                            netRadioLeftBox.remove(netRadioScrollPane);
                            netRadioLeftBox.add(emptyHintPanel);
                        } else {
                            netRadioLeftBox.remove(emptyHintPanel);
                            netRadioLeftBox.add(netRadioScrollPane);
                        }
                        netRadioScrollPane.setVBarValue(0);
                        selectMusicHallDetail(TabIndex.NET_RADIO);
                    } else {
                        clearRequestForAlbum();
                        // 查看歌曲专辑
                        currAlbumMusicInfo = musicInfo;
                        CommonResult<NetAlbumInfo> result = details.getAlbumInfo(musicInfo.getSource(), musicInfo.getAlbumId());
                        List<NetAlbumInfo> albumInfos = result.data;
                        Integer total = result.total;
                        netAlbumMaxPage = PageUtil.totalPageAtLeastOne(total, limit);
                        // 标题
                        netAlbumTitleLabel.setLocalizedHtml(musicInfo.toSimpleString(), I18n.getText("albumSuffix"));
                        netAlbumToolBar.removeAll();
                        netAlbumToolBar.add(CustomBox.createHorizontalGlue());
                        netAlbumToolBar.add(netAlbumTitleLabel);
                        netAlbumToolBar.add(CustomBox.createHorizontalGlue());
                        // 更新数量显示
                        netAlbumCountLabel.setFormattedText("paginationMsg", netAlbumCurrPage, netAlbumMaxPage);
                        netAlbumCountPanel.add(netAlbumCountLabel, netAlbumCountPanel.getComponentIndex(netAlbumCountLabel));
                        netAlbumLeftBox.add(netAlbumCountPanel);
                        netAlbumSourceComboBox.setVisible(false);
                        netAlbumPlayAllButton.setVisible(false);
                        netAlbumCountPanel.setVisible(true);
                        // 添加数据建议在更新数量显示之后，不然有时候会出现显示不出来的情况！
                        netAlbumList.setModel(emptyListModel);
                        netAlbumListModel.clear();
                        albumInfos.forEach(albumInfo -> {
                            updateCollection(albumInfo);
                            // 设置图片加载后重绘的事件
                            albumInfo.setInvokeLater(() -> {
                                updateRenderer(netAlbumList);
                                updateRenderer(collectionList);
                                netAlbumList.repaint();
                                collectionList.repaint();
                            });
                            netAlbumListModel.addElement(albumInfo);
                        });
                        netAlbumList.setModel(netAlbumListModel);
                        netAlbumBackwardButton.setEnabled(true);
                        netAlbumLeftBox.remove(netAlbumKeywordsPanelScrollPane);
                        netAlbumLeftBox.remove(albumListBox);
                        if (netAlbumListModel.isEmpty()) {
                            netAlbumLeftBox.remove(netAlbumScrollPane);
                            netAlbumLeftBox.add(emptyHintPanel);
                        } else {
                            netAlbumLeftBox.remove(emptyHintPanel);
                            netAlbumLeftBox.add(netAlbumScrollPane);
                        }
                        netAlbumScrollPane.setVBarValue(0);
                        selectMusicHallDetail(TabIndex.NET_ALBUM);
                    }
                } catch (Exception exception) {
                    UiErrors.handleResourceException(exception, THIS);
                }
            });
        });
        // 查看推荐电台
        netMusicRecRadioMenuItem.addActionListener(e -> {
            NetMusicInfo musicInfo;
            int selectedIndex = getSelectedTab();
            if (selectedIndex == TabIndex.PERSONAL && currPersonalMusicTab != PersonalMusicTabIndex.COLLECTION
                    || selectedIndex == TabIndex.PERSONAL && collectionTabbedPane.getSelectedIndex() == CollectionTabIndex.MUSIC) {
                musicInfo = (NetMusicInfo) musicList.getSelectedValue();
            } else if (selectedIndex == TabIndex.PLAY_QUEUE) musicInfo = (NetMusicInfo) playQueue.getSelectedValue();
            else musicInfo = netMusicList.getSelectedValue();
            loadingAndRun(() -> {
                try {
                    clearRequestForRadio();
                    // 获取歌曲推荐电台
                    currRecRadioMusicInfo = musicInfo;
                    CommonResult<NetRadioInfo> result = recommendations.getRecRadios(musicInfo);
                    List<NetRadioInfo> radioInfos = result.data;
                    Integer total = result.total;
                    netRadioMaxPage = PageUtil.totalPageAtLeastOne(total, limit);
                    // 标题
                    netRadioTitleLabel.setLocalizedHtml(musicInfo.toSimpleString(), I18n.getText("recRadioSuffix"));
                    netRadioToolBar.removeAll();
                    netRadioToolBar.add(CustomBox.createHorizontalGlue());
                    netRadioToolBar.add(netRadioTitleLabel);
                    netRadioToolBar.add(CustomBox.createHorizontalGlue());
                    // 更新数量显示
                    netRadioCountLabel.setFormattedText("paginationMsg", netRadioCurrPage, netRadioMaxPage);
                    netRadioCountPanel.add(netRadioCountLabel, netRadioCountPanel.getComponentIndex(netRadioCountLabel));
                    netRadioLeftBox.add(netRadioCountPanel);
                    netRadioSourceComboBox.setVisible(false);
                    netRadioSortTypeComboBox.setVisible(false);
                    netRadioPlayAllButton.setVisible(false);
                    netRadioCountPanel.setVisible(true);
                    // 添加数据建议在更新数量显示之后，不然有时候会出现显示不出来的情况！
                    netRadioList.setModel(emptyListModel);
                    netRadioListModel.clear();
                    radioInfos.forEach(radioInfo -> {
                        updateCollection(radioInfo);
                        // 设置图片加载后重绘的事件
                        radioInfo.setInvokeLater(() -> {
                            updateRenderer(netRadioList);
                            updateRenderer(collectionList);
                            netRadioList.repaint();
                            collectionList.repaint();
                        });
                        netRadioListModel.addElement(radioInfo);
                    });
                    netRadioList.setModel(netRadioListModel);
                    netRadioBackwardButton.setEnabled(true);
                    netRadioLeftBox.remove(netRadioKeywordsPanelScrollPane);
                    netRadioLeftBox.remove(radioListBox);
                    if (netRadioListModel.isEmpty()) {
                        netRadioLeftBox.remove(netRadioScrollPane);
                        netRadioLeftBox.add(emptyHintPanel);
                    } else {
                        netRadioLeftBox.remove(emptyHintPanel);
                        netRadioLeftBox.add(netRadioScrollPane);
                    }
                    netRadioScrollPane.setVBarValue(0);
                    selectMusicHallDetail(TabIndex.NET_RADIO);
                } catch (Exception exception) {
                    UiErrors.handleResourceException(exception, THIS);
                }
            });
        });
        // 查看相关 MV
        netMusicRelatedMvMenuItem.addActionListener(e -> {
            NetMusicInfo musicInfo;
            int selectedIndex = getSelectedTab();
            if (selectedIndex == TabIndex.PERSONAL && currPersonalMusicTab != PersonalMusicTabIndex.COLLECTION
                    || selectedIndex == TabIndex.PERSONAL && collectionTabbedPane.getSelectedIndex() == CollectionTabIndex.MUSIC) {
                musicInfo = (NetMusicInfo) musicList.getSelectedValue();
            } else if (selectedIndex == TabIndex.PLAY_QUEUE) musicInfo = (NetMusicInfo) playQueue.getSelectedValue();
            else musicInfo = netMusicList.getSelectedValue();
            loadingAndRun(() -> {
                try {
                    clearRequestForMv();
                    // 获取相关 MV
                    CommonResult<NetMvInfo> result = details.getRelatedMvs(currMvMusicInfo = musicInfo, netMvCurrPage = 1, limit);
                    List<NetMvInfo> mvInfos = result.data;
                    Integer total = result.total;
                    netMvMaxPage = PageUtil.totalPageAtLeastOne(total, limit);
                    // 标题
                    netMvTitleLabel.setLocalizedHtml(musicInfo.toSimpleString(), I18n.getText("relatedMvSuffix"));
                    netMvToolBar.removeAll();
                    netMvToolBar.add(CustomBox.createHorizontalGlue());
                    netMvToolBar.add(netMvTitleLabel);
                    netMvToolBar.add(CustomBox.createHorizontalGlue());
                    // 更新数量显示
                    netMvCountLabel.setFormattedText("paginationMsg", netMvCurrPage, netMvMaxPage);
                    netMvCountPanel.add(netMvCountLabel, netMvCountPanel.getComponentIndex(netMvCountLabel));
                    netMvLeftBox.add(netMvCountPanel);
                    netMvCountPanel.setVisible(true);
                    netMvSourceComboBox.setVisible(false);
                    netMvSortTypeComboBox.setVisible(false);
                    // 添加数据建议在更新数量显示之后，不然有时候会出现显示不出来的情况！
                    netMvList.setModel(emptyListModel);
                    netMvListModel.clear();
                    mvInfos.forEach(mvInfo -> {
                        updateCollection(mvInfo);
                        // 设置图片加载后重绘的事件
                        mvInfo.setInvokeLater(() -> {
                            updateRenderer(netMvList);
                            updateRenderer(collectionList);
                            netMvList.repaint();
                            collectionList.repaint();
                        });
                        netMvListModel.addElement(mvInfo);
                    });
                    netMvList.setModel(netMvListModel);
                    netMvBackwardButton.setEnabled(true);
                    netMvLeftBox.remove(netMvKeywordsPanelScrollPane);
                    if (netMvListModel.isEmpty()) {
                        netMvLeftBox.remove(netMvScrollPane);
                        netMvLeftBox.add(emptyHintPanel);
                    } else {
                        netMvLeftBox.remove(emptyHintPanel);
                        netMvLeftBox.add(netMvScrollPane);
                    }
                    netMvScrollPane.setVBarValue(0);
                    selectMusicHallDetail(TabIndex.NET_MV);
                } catch (Exception exception) {
                    UiErrors.handleResourceException(exception, THIS);
                }
            });
        });
        // 右键菜单复制名称
        netMusicCopyNameMenuItem.addActionListener(e -> {
            NetMusicInfo musicInfo = netMusicList.getSelectedValue();
            copyToClipboard(musicInfo.toSimpleString());
        });

        netMusicPopupMenu.add(netMusicPlayMenuItem);
        netMusicPopupMenu.add(netMusicNextPlayMenuItem);
        netMusicPopupMenu.add(netMusicPlayMvMenuItem);
        netMusicPopupMenu.addSeparator();
        netMusicPopupMenu.add(netMusicCollectMenuItem);
        netMusicPopupMenu.add(netMusicDownloadMenuItem);
        netMusicPopupMenu.add(netMusicCommentMenuItem);
        netMusicPopupMenu.add(netMusicSheetMenuItem);
        netMusicPopupMenu.addSeparator();
        netMusicPopupMenu.add(netMusicSearchSongMenuItem);
        netMusicPopupMenu.add(netMusicSimilarSongMenuItem);
        netMusicPopupMenu.addSeparator();
        netMusicPopupMenu.add(netMusicRelatedPlaylistMenuItem);
        netMusicPopupMenu.add(netMusicAuthorMenuItem);
        netMusicPopupMenu.add(netMusicAlbumMenuItem);
        netMusicPopupMenu.add(netMusicRecRadioMenuItem);
        netMusicPopupMenu.add(netMusicRelatedMvMenuItem);
        netMusicPopupMenu.addSeparator();
        netMusicPopupMenu.add(netMusicCopyNameMenuItem);

        // 搜索建议面板
        // 刷新搜索建议按钮
        netMusicRefreshSearchSuggestionButton.addActionListener(e -> updateSearchSuggestion());
        netMusicRefreshSearchSuggestionButton.setPreferredSize(new HDDimension(30, 30));
        netMusicRefreshSearchSuggestionButton.setToolTipText(I18n.getText("refreshTip"));

        Font font = Fonts.NORMAL_TITLE2;
        netMusicSearchSuggestionLabel.setFont(font);

        netMusicSearchSuggestionInnerPanel1.add(netMusicSearchSuggestionLabel);
        netMusicSearchSuggestionInnerPanel1.add(netMusicRefreshSearchSuggestionButton);
        netMusicSearchSuggestionInnerPanel1.setBorder(new HDEmptyBorder(0, 20, 0, 20));
        netMusicSearchSuggestionInnerPanel2.setBorder(new HDEmptyBorder(0, 20, 0, 20));
        netMusicSearchSuggestionPanel.setVisible(false);

        // 热搜面板
        // 刷新热门搜索按钮
        netMusicRefreshHotSearchButton.addActionListener(e -> {
            if (hotSearchProcessing) return;
            hotSearchProcessing = true;
            globalExecutor.execute(() -> updateHotSearch());
        });
        netMusicRefreshHotSearchButton.setPreferredSize(new HDDimension(30, 30));
        netMusicRefreshHotSearchButton.setToolTipText(I18n.getText("refreshTip"));

        netMusicHotSearchLabel.setFont(font);

        netMusicHotSearchInnerPanel1.add(netMusicHotSearchLabel);
        netMusicHotSearchInnerPanel1.add(netMusicRefreshHotSearchButton);
        netMusicHotSearchInnerPanel1.setBorder(new HDEmptyBorder(0, 20, 0, 20));
        netMusicHotSearchInnerPanel2.setBorder(new HDEmptyBorder(0, 20, 0, 20));
        netMusicHotSearchPanel.setVisible(false);

        // 搜索历史面板
        // 清空搜索历史按钮
        netMusicClearHistorySearchButton.addActionListener(e -> netMusicHistorySearchInnerPanel2.removeAll());
        netMusicClearHistorySearchButton.setPreferredSize(new HDDimension(30, 30));
        netMusicClearHistorySearchButton.setToolTipText(I18n.getText("clearHistorySearchTip"));

        netMusicHistorySearchLabel.setFont(font);

        netMusicHistorySearchInnerPanel1.setVisible(false);
        netMusicHistorySearchInnerPanel1.add(netMusicHistorySearchLabel);
        netMusicHistorySearchInnerPanel1.add(netMusicClearHistorySearchButton);
        netMusicHistorySearchInnerPanel1.setBorder(new HDEmptyBorder(0, 20, 0, 20));
        netMusicHistorySearchInnerPanel2.setBorder(new HDEmptyBorder(0, 20, 0, 20));
        netMusicHistorySearchInnerPanel2.addContainerListener(new ContainerAdapter() {
            @Override
            public void componentAdded(ContainerEvent e) {
                netMusicHistorySearchInnerPanel1.setVisible(true);
            }

            @Override
            public void componentRemoved(ContainerEvent e) {
                if (netMusicHistorySearchInnerPanel2.getComponentCount() == 0)
                    netMusicHistorySearchInnerPanel1.setVisible(false);
            }
        });

        // 关键词面板
        netMusicKeywordsPanel.addSection(netMusicSearchSuggestionPanel, netMusicSearchSuggestionInnerPanel1,
                netMusicSearchSuggestionInnerPanel2);
        netMusicKeywordsPanel.addSection(netMusicHotSearchPanel, netMusicHotSearchInnerPanel1,
                netMusicHotSearchInnerPanel2);
        netMusicKeywordsPanel.addSection(netMusicHistorySearchPanel, netMusicHistorySearchInnerPanel1,
                netMusicHistorySearchInnerPanel2);
        netMusicKeywordsPanelScrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        // 滚动条
        netMusicScrollPane.addComponentListener(new ComponentAdapter() {
            @Override
            public void componentResized(ComponentEvent e) {
                // 修复部分情况在线音乐列表宽度显示不正确问题
                DefaultListModel model = (DefaultListModel) netMusicList.getModel();
                netMusicList.setModel(emptyListModel);
                netMusicList.setModel(model);
            }
        });

        netMusicHeaderPanel = new ListHeader(netMusicList, this::toggleListDensity,
                netMusicSourceHeaderLabel, netMusicNameHeaderLabel, netMusicArtistHeaderLabel,
                netMusicAlbumHeaderLabel, netMusicDurationHeaderLabel);
        netMusicScrollPane.setColumnHeaderView(netMusicHeaderPanel);

        // 在线歌单最佳大小
        netMusicScrollPane.setPreferredSize(new HDDimension(200, 600));
        netLeftBox.add(netMusicScrollPane);
    }

    // 居中的标签在换行后也保持每一行与封面中线对齐
    private String summaryHtml(CustomLabel label, String text, int width, boolean centered) {
        String shortened = StringUtil.shorten(text, RendererConstants.STRING_MAX_LENGTH);
        String html = SwingText.renderFontFallback(SwingText.wrapLineByWidth(shortened, width, label.getFont().getSize()));
        if (centered && StringUtil.notEmpty(html)) html = html.replaceFirst("<div ", "<div align=\"center\" ");
        label.setToolTipText(Objects.equals(shortened, text) ? null : SwingText.renderFontFallback(text));
        return html;
    }

    private long detailRequest;

    // 首次打开和后续翻页绑定同一实体。排序条件在事件线程取值，网络请求留在后台。
    private void openResourcePage(ResourcePage page, NetResource item, CustomList<?> source,
                                  DefaultListModel<NetMusicInfo> model, IntSupplier order, JComponent pagination,
                                  BiConsumer<Integer, Integer> updatePage, Runnable navigate) {
        page.open(item, () -> details.fillResourceInfo(item), source::repaint);
        page.bindPagination((number, opening) -> {
            long ticket = ++detailRequest;
            int route = getSelectedTab(), sort = order.getAsInt();
            loadingAndRun(() -> {
                try {
                    CommonResult<NetMusicInfo> result = details.getMusicInfoInResource(item, sort, number, limit);
                    int pages = PageUtil.totalPageAtLeastOne(result.total, limit);
                    SwingUtilities.invokeLater(() -> {
                        if (ticket != detailRequest || route != getSelectedTab() || page.resource() != item) return;
                        if (opening ? source.getSelectedValue() != item : page.getParent() == null) return;
                        if (netMusicList.getModel() == model) netMusicList.setModel(emptyListModel);
                        model.clear();
                        for (NetMusicInfo music : result.data) {
                            model.addElement(music);
                            updateCollection(music);
                        }
                        netMusicList.setModel(model);
                        updatePage.accept(number, pages);
                        page.showResults(pagination, model.isEmpty() ? emptyHintPanel : netMusicScrollPane);
                        if (opening) navigate.run();
                        netMusicScrollPane.scrollToTop();
                    });
                } catch (Exception ex) {
                    SwingUtilities.invokeLater(() -> {
                        if (ticket == detailRequest && route == getSelectedTab() && page.resource() == item)
                            UiErrors.handleResourceException(ex, THIS);
                    });
                }
            });
        });
    }

    // 各入口只需要装配一次，随后仅更新资源、分页工具和右侧列表。
    private void initDescriptionPanel() {
        descriptionPanelPopupMenu.add(saveDescCoverImgMenuItem);
        descriptionPanelPopupMenu.add(saveDescBgImgMenuItem);
        descriptionPanelPopupMenu.addSeparator();
        descriptionPanelPopupMenu.add(copyDescNameMenuItem);
        descriptionPanelPopupMenu.add(copyDescTagMenuItem);
        descriptionPanelPopupMenu.add(copyDescMenuItem);
        saveDescCoverImgMenuItem.addActionListener(e -> saveImg(detailMenuPage.original()));
        saveDescBgImgMenuItem.addActionListener(e -> saveImg(detailMenuPage.background()));
        copyDescNameMenuItem.addActionListener(e -> copyToClipboard(detailMenuPage.name()));
        copyDescTagMenuItem.addActionListener(e -> copyToClipboard(detailMenuPage.tags()));
        copyDescMenuItem.addActionListener(e -> copyToClipboard(detailMenuPage.description()));

        installResourcePage(playlistListBox, playlistListCountBox, playlistDescriptionCollectionButton);
        installResourcePage(albumListBox, albumListCountBox, albumDescriptionCollectionButton);
        installResourcePage(artistListBox, artistListCountBox, artistDescriptionCollectionButton);
        installResourcePage(radioListBox, radioListCountBox, radioDescriptionCollectionButton);
        installResourcePage(rankListBox, rankListCountBox, rankDescriptionCollectionButton);
        installResourcePage(userListBox, userListCountBox, userDescriptionCollectionButton);
        installResourcePage(recommendItemListBox, recommendItemListCountBox, recommendItemDescriptionCollectionButton);
        installResourcePage(collectionItemListBox, collectionItemListCountBox, collectionItemDescriptionCollectionButton);
    }

    // 右键菜单绑定发起操作的页面，避免从收藏夹删除后错误引用新选中的条目。
    private void installResourcePage(ResourcePage page, CustomBox results, CustomButton favorite) {
        page.install(results, favorite, descriptionPanelPopupMenu, this::showDetailImage);
        favorite.addActionListener(event -> {
            NetResource item = page.resource();
            if (item == null) return;
            toggleCardFavorite(item);
            if (page == collectionItemListBox && hasBeenCollected(item))
                collectionList.setSelectedValue(item, true);
            checkDescriptionCollectionStatus(favorite, item);
        });
    }

    // 双击封面或个人主页背景，沿用图片查看器的缩放、保存等交互。
    private void showDetailImage(String url) {
        if (StringUtil.isEmpty(url)) return;
        try {
            imageViewDialog = new ImageViewDialog(THIS, 1) {
                @Override
                public CommonResult<String> requestImgUrls(int pn, int limit, String cursor) {
                    return new CommonResult<>(java.util.Collections.singletonList(url), 1);
                }

                @Override
                public void requestFailed() {
                    new TipDialog(THIS, I18n.getText("noImgMsg")).showDialog();
                }
            };
            imageViewDialog.showDialog();
        } catch (Exception exception) {
            UiErrors.handleResourceException(exception, THIS);
        } finally {
            imageViewDialog = null;
        }
    }

    // 收藏状态由模型决定，与界面语言、按钮标题和操作是否成功解耦。
    private void checkDescriptionCollectionStatus(CustomButton btn, NetResource resource) {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> checkDescriptionCollectionStatus(btn, resource));
            return;
        }
        boolean collected = hasBeenCollected(resource);
        btn.setSelected(collected);
        btn.setThemedIcon(collected ? collectedItemIcon : collectItemIcon);
        btn.setText(I18n.getText(collected ? "collectedTip" : "collectTip"));
        btn.setToolTipText(btn.getText());
    }

    // 搜索歌单跳页事件
    private void searchPlaylistGoPage(int page) {
        Consumer<CommonResult<NetPlaylistInfo>> show = result -> renderPlaylistPage(page, result);
        if (currPlaylistMusicInfo != null)
            hallPage.related(currPlaylistMusicInfo, item -> details.getRelatedPlaylists(item), show);
        else if (currPlaylistPlaylistInfo != null)
            hallPage.related(currPlaylistPlaylistInfo, item -> details.getSimilarPlaylists(item), show);
        else if (currPlaylistCommentInfo != null)
            hallPage.related(currPlaylistCommentInfo, item -> details.getUserPlaylists(item, page, limit), show);
        else if (currPlaylistUserInfo != null)
            hallPage.related(currPlaylistUserInfo, item -> details.getUserPlaylists(item, page, limit), show);
        else if (StringUtil.notEmpty(netPlaylistCurrKeyword))
            loadPlaylistPage(netPlaylistCurrKeyword, page, netPlaylistSearchById);
    }

    // 获取歌单内歌曲并显示在在线歌曲列表
    private void getMusicInPlaylistGoPage(int page) {
        playlistListBox.goToPage(page);
    }

    // 初始化在线歌单工具栏
    private void initNetPlaylistToolBar() {
        // 后退按钮事件
        netPlaylistBackwardButton.addActionListener(e -> {
            int lastComponentIndex = netPlaylistLeftBox.getComponentCount() - 1;
            Component c = netPlaylistLeftBox.getComponent(lastComponentIndex);
            if (c != netPlaylistScrollPane && c != emptyHintPanel) {
                netMusicListForPlaylistModel.clear();
                // 从在线音乐列表切换回歌单列表
                netPlaylistPlayAllButton.setVisible(false);
                netPlaylistLeftBox.remove(playlistListBox);
                netPlaylistLeftBox.add(netPlaylistCountPanel);
                netPlaylistLeftBox.add(netPlaylistScrollPane);
                // 添加回工具栏的搜索/标题
                netPlaylistToolBar.removeAll();
                if (currPlaylistMusicInfo == null && currPlaylistPlaylistInfo == null
                        && currPlaylistCommentInfo == null && currPlaylistUserInfo == null) {
                    // 删除标题标签
                    netPlaylistSourceComboBox.setVisible(true);
                } else {
                    netPlaylistToolBar.add(CustomBox.createHorizontalGlue());
                    netPlaylistToolBar.add(netPlaylistTitleLabel);
                    netPlaylistToolBar.add(CustomBox.createHorizontalGlue());
                }
                // 更新歌单歌曲数量显示
//                netCurrPlaylistLabel.setText("");
                netPlaylistCountLabel.setFormattedText("paginationMsg", netPlaylistCurrPage, netPlaylistMaxPage);
//                netPlaylistBackwardButton.setEnabled(false);
            }
            // 后退到关键词面板
            else {
                // 删除标题标签
                netPlaylistToolBar.removeAll();
                clearRequestForPlaylist();

                netPlaylistListModel.clear();
                netPlaylistCountPanel.setVisible(false);
                netPlaylistLeftBox.remove(emptyHintPanel);
                netPlaylistLeftBox.remove(netPlaylistScrollPane);
                netPlaylistLeftBox.add(netPlaylistKeywordsPanelScrollPane);
                netPlaylistBackwardButton.setEnabled(false);
            }
            // 切换后一定要刷新！
            netPlaylistLeftBox.repaint();
        });
        // 搜索歌单按钮事件

        // 播放全部
        netPlaylistPlayAllButton.addActionListener(e -> netPlaylistPlayAllMenuItem.doClick());
        // 刷新按钮事件
        netPlaylistRefreshButton.addActionListener(e -> {
            Component lc = netPlaylistLeftBox.getComponent(netPlaylistLeftBox.getComponentCount() - 1);
            // 当前显示的是歌单列表，刷新歌单
            if (lc == netPlaylistScrollPane || lc == emptyHintPanel) {
                searchPlaylistGoPage(netPlaylistCurrPage);
            }
            // 当前显示的是某歌单的歌曲，刷新歌曲
            else {
                getMusicInPlaylistGoPage(netMusicInPlaylistCurrPage);
            }
        });

        // 按钮被禁止的图标
        netPlaylistBackwardButton.setEnabled(false);
        netPlaylistPlayAllButton.setVisible(false);
        // 按钮大小限制
        HDDimension d = new HDDimension(30, 30);
        netPlaylistRefreshButton.setPreferredSize(d);
        // 帮助提示
        netPlaylistBackwardButton.setToolTipText(I18n.getText("backwardTip"));
        netPlaylistPlayAllButton.setToolTipText(I18n.getText("playAllTip"));
        netPlaylistRefreshButton.setToolTipText(I18n.getText("refreshTip"));

        netPlaylistPlayAllButton.setIconTextGap(ScaleUtil.scale(5));

        // 透明度
        netPlaylistCountLabel.setOpacity(0.5f);

        netPlaylistLeftBox.add(netPlaylistToolBar);

        for (String name : NetResourceSource.NAMES) netPlaylistSourceComboBox.addItem(name);
        netPlaylistSourceComboBox.addItemListener(e -> {
            // 避免事件被处理 2 次！
            if (e.getStateChange() != ItemEvent.SELECTED) return;
            if (getSelectedTab() == TabIndex.NET_PLAYLIST) submitMusicHallSearch();
        });

        // 歌单数量和当前歌曲标签
        netPlaylistCountPanel.add(netPlaylistSourceComboBox);
        netPlaylistCountPanel.add(netPlaylistPlayAllButton);
        netPlaylistPages.install(THIS, netPlaylistCountPanel, netPlaylistCountLabel, netPlaylistRefreshButton, () -> isCatalogList(netPlaylistLeftBox, netPlaylistScrollPane)
                ? new PageControls.Page(netPlaylistCurrPage, netPlaylistMaxPage, this::searchPlaylistGoPage)
                : new PageControls.Page(netMusicInPlaylistCurrPage, netMusicInPlaylistMaxPage, this::getMusicInPlaylistGoPage));
        netPlaylistCountPanel.setMaximumSize(new HDDimension(Integer.MAX_VALUE, 30));
        netPlaylistCountPanel.setVisible(false);
        netPlaylistLeftBox.add(netPlaylistCountPanel);
    }

    // 初始化在线歌单
    private void initNetPlaylistList() {
        netPlaylistList.setHorizontalCardLayout();
        netPlaylistList.setModel(netPlaylistListModel);
        // 打开歌单事件
        Runnable openPlaylistAction = () -> {
            NetPlaylistInfo playlistInfo = netPlaylistList.getSelectedValue();
            if (playlistInfo == null) return;
            checkDescriptionCollectionStatus(playlistDescriptionCollectionButton, playlistInfo);
            openResourcePage(playlistListBox, playlistInfo, netPlaylistList, netMusicListForPlaylistModel,
                    () -> 0, netPlaylistCountPanel, (number, pages) -> {
                        netMusicInPlaylistCurrPage = number;
                        netMusicInPlaylistMaxPage = pages;
                        netPlaylistCountLabel.setFormattedText("paginationMsg", number, pages);
                    }, () -> {
                        netPlaylistLeftBox.remove(netPlaylistScrollPane);
                        netPlaylistLeftBox.add(playlistListBox);
                        netPlaylistToolBar.removeAll();
                        netPlaylistToolBar.add(CustomBox.createHorizontalGlue());
                        netPlaylistBackwardButton.setEnabled(true);
                        netPlaylistSourceComboBox.setVisible(false);
                        netPlaylistPlayAllButton.setVisible(true);
                        netPlaylistLeftBox.revalidate();
                        netPlaylistLeftBox.repaint();
                    });
        };
        netPlaylistList.on(ListAction.PLAY, openPlaylistAction);
        netPlaylistList.on(ListAction.FAVORITE, () -> toggleCardFavorite(netPlaylistList.getSelectedValue()));
        netPlaylistList.on(ListAction.PLAY_ALL, () -> netPlaylistPlayAllMenuItem.doClick(0));
        netPlaylistList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseReleased(MouseEvent e) {
                // 鼠标左键双击打开歌单
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
                    openPlaylistAction.run();
                }
                // 右键弹出菜单
                else if (SwingUtilities.isRightMouseButton(e)) {
                    if (netPlaylistList.getModel().getSize() != 0) {
                        // 得到鼠标光标所在的选项并选中
                        int index = netPlaylistList.indexAt(e.getPoint());
                        if (index == -1) return;
                        if (!netPlaylistList.isSelectedIndex(index)) netPlaylistList.setSelectedIndex(index);
                        if (hasBeenCollected(netPlaylistList.getSelectedValue())) {
                            netPlaylistCollectMenuItem.setIcon(ThemeIcon.dye(cancelCollectionMenuItemIcon, ThemeManager.target().icon));
                            netPlaylistCollectMenuItem.setText(I18n.getText("collectedMenuItem"));
                        } else {
                            netPlaylistCollectMenuItem.setIcon(ThemeIcon.dye(collectMenuItemIcon, ThemeManager.target().icon));
                            netPlaylistCollectMenuItem.setText(I18n.getText("collectMenuItem"));
                        }

                        netPlaylistPopupMenu.show(netPlaylistList, e.getX(), e.getY());
                    }
                }
            }
        });
        // 打开歌单
        netPlaylistOpenMenuItem.addActionListener(e -> {
            int index = getSelectedTab();
            if (index == TabIndex.NET_PLAYLIST) openPlaylistAction.run();
            else if (index == TabIndex.PERSONAL) openCollectionItemAction.run();
            else openRecommendItemAction.run();
        });
        // 播放全部
        netPlaylistPlayAllMenuItem.addActionListener(e -> {
            NetPlaylistInfo playlistInfo;
            int selectedIndex = getSelectedTab();
            if (selectedIndex == TabIndex.NET_PLAYLIST) playlistInfo = netPlaylistList.getSelectedValue();
            else if (selectedIndex == TabIndex.PERSONAL)
                playlistInfo = (NetPlaylistInfo) collectionActionResource();
            else playlistInfo = (NetPlaylistInfo) itemRecommendList.getSelectedValue();
            loadingAndRun(() -> {
                CommonResult<NetMusicInfo> result = details.getMusicInfoInPlaylist(playlistInfo, 1, playlistInfo.hasTrackCount() ? playlistInfo.getTrackCount() : 10000);
                List<NetMusicInfo> musicInfos = result.data;
                if (musicInfos.isEmpty()) {
                    new TipDialog(THIS, I18n.getText("noMusicMsg")).showDialog();
                    return;
                }
                playQueue.setModel(emptyListModel);
                playQueueModel.clear();
                musicInfos.forEach(musicInfo -> {
                    updateCollection(musicInfo);
                    playQueueModel.addElement(musicInfo);
                });
                playQueue.setModel(playQueueModel);
                playQueue.setSelectedIndex(0);
                requestPlayback(playQueue, true);
            });
        });
        // 收藏歌单
        netPlaylistCollectMenuItem.addActionListener(e -> {
            int index = getSelectedTab();
            CustomList<? extends NetResource> list;
            if (index == TabIndex.NET_PLAYLIST) list = netPlaylistList;
            else if (index == TabIndex.PERSONAL) list = collectionList;
            else list = itemRecommendList;
            toggleFavorites(list.getSelectedValuesList());
        });
        // 查看评论
        netPlaylistCommentMenuItem.addActionListener(e -> {
            NetPlaylistInfo playlistInfo;
            int selectedIndex = getSelectedTab();
            if (selectedIndex == TabIndex.NET_PLAYLIST) playlistInfo = netPlaylistList.getSelectedValue();
            else if (selectedIndex == TabIndex.PERSONAL)
                playlistInfo = (NetPlaylistInfo) collectionList.getSelectedValue();
            else playlistInfo = (NetPlaylistInfo) itemRecommendList.getSelectedValue();
            getComments(playlistInfo, true);
        });
        // 查看相似歌单
        netPlaylistSimilarPlaylistMenuItem.addActionListener(e -> {
            NetPlaylistInfo playlistInfo;
            int selectedIndex = getSelectedTab();
            if (selectedIndex == TabIndex.NET_PLAYLIST) playlistInfo = netPlaylistList.getSelectedValue();
            else if (selectedIndex == TabIndex.PERSONAL)
                playlistInfo = (NetPlaylistInfo) collectionList.getSelectedValue();
            else playlistInfo = (NetPlaylistInfo) itemRecommendList.getSelectedValue();
            loadingAndRun(() -> {
                try {
                    clearRequestForPlaylist();
                    // 搜索相似歌单
                    CommonResult<NetPlaylistInfo> result = details.getSimilarPlaylists(currPlaylistPlaylistInfo = playlistInfo);
                    List<NetPlaylistInfo> playlistInfos = result.data;
                    netPlaylistCurrPage = netPlaylistMaxPage = 1;
                    // 标题
                    netPlaylistTitleLabel.setLocalizedHtml(playlistInfo.getName(), I18n.getText("similarPlaylistSuffix"));
                    netPlaylistToolBar.removeAll();
                    netPlaylistToolBar.add(CustomBox.createHorizontalGlue());
                    netPlaylistToolBar.add(netPlaylistTitleLabel);
                    netPlaylistToolBar.add(CustomBox.createHorizontalGlue());
                    // 更新数量显示
                    netPlaylistCountLabel.setFormattedText("paginationMsg", netPlaylistCurrPage, netPlaylistMaxPage);
                    netPlaylistCountPanel.add(netPlaylistCountLabel, netPlaylistCountPanel.getComponentIndex(netPlaylistCountLabel));
                    netPlaylistLeftBox.add(netPlaylistCountPanel);
                    netPlaylistSourceComboBox.setVisible(false);
                    netPlaylistPlayAllButton.setVisible(false);
                    netPlaylistCountPanel.setVisible(true);
                    // 添加数据建议在更新数量显示之后，不然有时候会出现显示不出来的情况！
                    netPlaylistList.setModel(emptyListModel);
                    netPlaylistListModel.clear();
                    playlistInfos.forEach(info -> {
                        updateCollection(info);
                        // 设置图片加载后重绘的事件
                        info.setInvokeLater(() -> {
                            updateRenderer(netPlaylistList);
                            updateRenderer(collectionList);
                            netPlaylistList.repaint();
                            collectionList.repaint();
                        });
                        netPlaylistListModel.addElement(info);
                    });
                    netPlaylistList.setModel(netPlaylistListModel);
                    netPlaylistBackwardButton.setEnabled(true);
                    netPlaylistLeftBox.remove(netPlaylistKeywordsPanelScrollPane);
                    if (netPlaylistListModel.isEmpty()) {
                        netPlaylistLeftBox.remove(netPlaylistScrollPane);
                        netPlaylistLeftBox.add(emptyHintPanel);
                    } else {
                        netPlaylistLeftBox.remove(emptyHintPanel);
                        netPlaylistLeftBox.add(netPlaylistScrollPane);
                    }
                    netPlaylistScrollPane.setVBarValue(0);
                    selectMusicHallDetail(TabIndex.NET_PLAYLIST);
                } catch (Exception exception) {
                    UiErrors.handleResourceException(exception, THIS);
                }
            });
        });
        // 查看创建者
        netPlaylistCreatorMenuItem.addActionListener(e -> {
            NetPlaylistInfo playlistInfo;
            int selectedIndex = getSelectedTab();
            if (selectedIndex == TabIndex.NET_PLAYLIST) playlistInfo = netPlaylistList.getSelectedValue();
            else if (selectedIndex == TabIndex.PERSONAL)
                playlistInfo = (NetPlaylistInfo) collectionList.getSelectedValue();
            else playlistInfo = (NetPlaylistInfo) itemRecommendList.getSelectedValue();
            loadingAndRun(() -> {
                try {
                    clearRequestForUser();
                    // 获取歌单创建者
                    currUserPlaylistInfo = playlistInfo;
                    CommonResult<NetUserInfo> result = details.getUserInfo(playlistInfo.getSource(), playlistInfo.getCreatorId());
                    List<NetUserInfo> userInfos = result.data;
                    netUserCurrPage = netUserMaxPage = 1;
                    // 标题
                    netUserTitleLabel.setLocalizedHtml(playlistInfo.getName(), I18n.getText("creatorSuffix"));
                    netUserToolBar.removeAll();
                    netUserToolBar.add(CustomBox.createHorizontalGlue());
                    netUserToolBar.add(netUserTitleLabel);
                    netUserToolBar.add(CustomBox.createHorizontalGlue());
                    // 更新数量显示
                    netUserCountLabel.setFormattedText("paginationMsg", netUserCurrPage, netUserMaxPage);
                    netUserCountPanel.add(netUserCountLabel, netUserCountPanel.getComponentIndex(netUserCountLabel));
                    netUserLeftBox.add(netUserCountPanel);
                    netUserSourceComboBox.setVisible(false);
                    netUserPlayAllButton.setVisible(false);
                    netUserRecordTypeComboBox.setVisible(false);
                    netUserCountPanel.setVisible(true);
                    // 添加数据建议在更新数量显示之后，不然有时候会出现显示不出来的情况！
                    netUserList.setModel(emptyListModel);
                    netUserListModel.clear();
                    userInfos.forEach(userInfo -> {
                        updateCollection(userInfo);
                        // 设置图片加载后重绘的事件
                        userInfo.setInvokeLater(() -> {
                            updateRenderer(netUserList);
                            updateRenderer(collectionList);
                            netUserList.repaint();
                            collectionList.repaint();
                        });
                        netUserListModel.addElement(userInfo);
                    });
                    netUserList.setModel(netUserListModel);
                    netUserBackwardButton.setEnabled(true);
                    netUserLeftBox.remove(netUserKeywordsPanelScrollPane);
                    if (netUserListModel.isEmpty()) {
                        netUserLeftBox.remove(netUserScrollPane);
                        netUserLeftBox.add(emptyHintPanel);
                    } else {
                        netUserLeftBox.remove(emptyHintPanel);
                        netUserLeftBox.add(netUserScrollPane);
                    }
                    netUserScrollPane.setVBarValue(0);
                    selectMusicHallDetail(TabIndex.NET_USER);
                } catch (Exception exception) {
                    UiErrors.handleResourceException(exception, THIS);
                }
            });
        });
        // 查看收藏者
        netPlaylistSubscriberMenuItem.addActionListener(e -> {
            NetPlaylistInfo playlistInfo;
            int selectedIndex = getSelectedTab();
            if (selectedIndex == TabIndex.NET_PLAYLIST) playlistInfo = netPlaylistList.getSelectedValue();
            else if (selectedIndex == TabIndex.PERSONAL)
                playlistInfo = (NetPlaylistInfo) collectionList.getSelectedValue();
            else playlistInfo = (NetPlaylistInfo) itemRecommendList.getSelectedValue();
            loadingAndRun(() -> {
                try {
                    clearRequestForUser();
                    // 获取歌单收藏者
                    CommonResult<NetUserInfo> result = details.getPlaylistSubscribers(currSubscriberPlaylistInfo = playlistInfo, netUserCurrPage = 1, limit);
                    List<NetUserInfo> userInfos = result.data;
                    Integer total = result.total;
                    netUserMaxPage = PageUtil.totalPageAtLeastOne(total, limit);
                    // 标题
                    netUserTitleLabel.setLocalizedHtml(playlistInfo.getName(), I18n.getText("collectorSuffix"));
                    netUserToolBar.removeAll();
                    netUserToolBar.add(CustomBox.createHorizontalGlue());
                    netUserToolBar.add(netUserTitleLabel);
                    netUserToolBar.add(CustomBox.createHorizontalGlue());
                    // 更新数量显示
                    netUserCountLabel.setFormattedText("paginationMsg", netUserCurrPage, netUserMaxPage);
                    netUserCountPanel.add(netUserCountLabel, netUserCountPanel.getComponentIndex(netUserCountLabel));
                    netUserLeftBox.add(netUserCountPanel);
                    netUserSourceComboBox.setVisible(false);
                    netUserPlayAllButton.setVisible(false);
                    netUserRecordTypeComboBox.setVisible(false);
                    netUserCountPanel.setVisible(true);
                    // 添加数据建议在更新数量显示之后，不然有时候会出现显示不出来的情况！
                    netUserList.setModel(emptyListModel);
                    netUserListModel.clear();
                    userInfos.forEach(userInfo -> {
                        updateCollection(userInfo);
                        // 设置图片加载后重绘的事件
                        userInfo.setInvokeLater(() -> {
                            updateRenderer(netUserList);
                            updateRenderer(collectionList);
                            netUserList.repaint();
                            collectionList.repaint();
                        });
                        netUserListModel.addElement(userInfo);
                    });
                    netUserList.setModel(netUserListModel);
                    netUserBackwardButton.setEnabled(true);
                    netUserLeftBox.remove(netUserKeywordsPanelScrollPane);
                    if (netUserListModel.isEmpty()) {
                        netUserLeftBox.remove(netUserScrollPane);
                        netUserLeftBox.add(emptyHintPanel);
                    } else {
                        netUserLeftBox.remove(emptyHintPanel);
                        netUserLeftBox.add(netUserScrollPane);
                    }
                    netUserScrollPane.setVBarValue(0);
                    selectMusicHallDetail(TabIndex.NET_USER);
                } catch (Exception exception) {
                    UiErrors.handleResourceException(exception, THIS);
                }
            });
        });
        // 复制名称
        netPlaylistCopyNameMenuItem.addActionListener(e -> {
            NetResource resource;
            int selectedIndex = getSelectedTab();
            if (selectedIndex == TabIndex.NET_PLAYLIST) resource = netPlaylistList.getSelectedValue();
            else if (selectedIndex == TabIndex.PERSONAL) resource = collectionList.getSelectedValue();
            else resource = itemRecommendList.getSelectedValue();
            copyToClipboard(((NetPlaylistInfo) resource).toSimpleString());
        });
        // 歌单列表右键菜单项
        netPlaylistPopupMenu.add(netPlaylistOpenMenuItem);
        netPlaylistPopupMenu.add(netPlaylistPlayAllMenuItem);
        netPlaylistPopupMenu.addSeparator();
        netPlaylistPopupMenu.add(netPlaylistCollectMenuItem);
        netPlaylistPopupMenu.add(netPlaylistCommentMenuItem);
        netPlaylistPopupMenu.addSeparator();
        netPlaylistPopupMenu.add(netPlaylistSimilarPlaylistMenuItem);
        netPlaylistPopupMenu.add(netPlaylistCreatorMenuItem);
        netPlaylistPopupMenu.add(netPlaylistSubscriberMenuItem);
        netPlaylistPopupMenu.addSeparator();
        netPlaylistPopupMenu.add(netPlaylistCopyNameMenuItem);

        // 搜索历史面板
        // 清空搜索历史按钮
        netPlaylistClearHistorySearchButton.addActionListener(e -> netPlaylistHistorySearchInnerPanel2.removeAll());
        netPlaylistClearHistorySearchButton.setPreferredSize(new HDDimension(30, 30));
        netPlaylistClearHistorySearchButton.setToolTipText(I18n.getText("clearHistorySearchTip"));

        netPlaylistHistorySearchLabel.setFont(Fonts.NORMAL_TITLE2);

        netPlaylistHistorySearchInnerPanel1.setVisible(false);
        netPlaylistHistorySearchInnerPanel1.add(netPlaylistHistorySearchLabel);
        netPlaylistHistorySearchInnerPanel1.add(netPlaylistClearHistorySearchButton);
        netPlaylistHistorySearchInnerPanel1.setBorder(new HDEmptyBorder(0, 20, 0, 20));
        netPlaylistHistorySearchInnerPanel2.setBorder(new HDEmptyBorder(0, 20, 0, 20));
        netPlaylistHistorySearchInnerPanel2.addContainerListener(new ContainerAdapter() {
            @Override
            public void componentAdded(ContainerEvent e) {
                netPlaylistHistorySearchInnerPanel1.setVisible(true);
            }

            @Override
            public void componentRemoved(ContainerEvent e) {
                if (netPlaylistHistorySearchInnerPanel2.getComponentCount() == 0)
                    netPlaylistHistorySearchInnerPanel1.setVisible(false);
            }
        });

        // 关键词面板
        netPlaylistKeywordsPanel.addSection(netPlaylistHistorySearchPanel, netPlaylistHistorySearchInnerPanel1,
                netPlaylistHistorySearchInnerPanel2);
        netPlaylistKeywordsPanelScrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);

        // 在线歌单最佳大小
        netPlaylistScrollPane.setPreferredSize(new HDDimension(200, 600));
        netPlaylistLeftBox.add(netPlaylistScrollPane);
    }

    // 搜索专辑跳页事件
    private void searchAlbumGoPage(int page) {
        Consumer<CommonResult<NetAlbumInfo>> show = result -> renderAlbumPage(page, result);
        if (currAlbumArtistInfo != null)
            hallPage.related(currAlbumArtistInfo, item -> details.getAlbumInfoInArtist(item, page, limit), show);
        else if (currAlbumAlbumInfo != null)
            hallPage.related(currAlbumAlbumInfo, item -> details.getSimilarAlbums(item), show);
        else if (currAlbumUserInfo != null)
            hallPage.related(currAlbumUserInfo, item -> details.getUserAlbums(item, page, limit), show);
        else if (currAlbumCommentInfo != null)
            hallPage.related(currAlbumCommentInfo, item -> details.getUserAlbums(item, page, limit), show);
        else if (currAlbumMusicInfo != null)
            hallPage.related(currAlbumMusicInfo, item -> details.getAlbumInfo(item.getSource(), item.getAlbumId()), show);
        else if (StringUtil.notEmpty(netAlbumCurrKeyword))
            loadAlbumPage(netAlbumCurrKeyword, page);
    }

    // 获取专辑内歌曲并显示在在线歌曲列表
    private void getMusicInAlbumGoPage(int page) {
        albumListBox.goToPage(page);
    }

    // 初始化在线专辑工具栏
    private void initNetAlbumToolBar() {
        // 后退按钮事件
        netAlbumBackwardButton.addActionListener(e -> {
            int lastComponentIndex = netAlbumLeftBox.getComponentCount() - 1;
            Component c = netAlbumLeftBox.getComponent(lastComponentIndex);
            if (c != netAlbumScrollPane && c != emptyHintPanel) {
                netMusicListForAlbumModel.clear();
                // 从在线音乐列表切换回专辑列表
                netAlbumPlayAllButton.setVisible(false);
                netAlbumLeftBox.remove(albumListBox);
                netAlbumLeftBox.add(netAlbumCountPanel);
                netAlbumLeftBox.add(netAlbumScrollPane);
                // 添加回工具栏的搜索/标题
                netAlbumToolBar.removeAll();
                if (currAlbumArtistInfo == null
                        && currAlbumMusicInfo == null
                        && currAlbumAlbumInfo == null
                        && currAlbumUserInfo == null
                        && currAlbumCommentInfo == null) {
                    // 删除标题标签
                    netAlbumSourceComboBox.setVisible(true);
                } else {
                    netAlbumToolBar.add(CustomBox.createHorizontalGlue());
                    netAlbumToolBar.add(netAlbumTitleLabel);
                    netAlbumToolBar.add(CustomBox.createHorizontalGlue());
                }
                // 更新专辑歌曲数量显示
//                netCurrAlbumLabel.setText("");
                netAlbumCountLabel.setFormattedText("paginationMsg", netAlbumCurrPage, netAlbumMaxPage);
//                netAlbumBackwardButton.setEnabled(false);
            }
            // 后退到关键词面板
            else {
                // 删除标题标签
                netAlbumToolBar.removeAll();
                clearRequestForAlbum();

                netAlbumListModel.clear();
                netAlbumCountPanel.setVisible(false);
                netAlbumLeftBox.remove(emptyHintPanel);
                netAlbumLeftBox.remove(netAlbumScrollPane);
                netAlbumLeftBox.add(netAlbumKeywordsPanelScrollPane);
                netAlbumBackwardButton.setEnabled(false);
            }
            // 切换后一定要刷新！
            netAlbumLeftBox.repaint();
        });
        // 搜索专辑按钮事件

        // 播放全部
        netAlbumPlayAllButton.addActionListener(e -> netAlbumPlayAllMenuItem.doClick());
        // 刷新按钮事件
        netAlbumRefreshButton.addActionListener(e -> {
            Component lc = netAlbumLeftBox.getComponent(netAlbumLeftBox.getComponentCount() - 1);
            // 当前显示的是专辑列表，刷新专辑
            if (lc == netAlbumScrollPane || lc == emptyHintPanel) {
                searchAlbumGoPage(netAlbumCurrPage);
            }
            // 当前显示的是某专辑的歌曲，刷新歌曲
            else {
                getMusicInAlbumGoPage(netMusicInAlbumCurrPage);
            }
        });

        // 按钮被禁止的图标
        netAlbumBackwardButton.setEnabled(false);
        netAlbumPlayAllButton.setVisible(false);
        // 按钮大小限制
        HDDimension d = new HDDimension(30, 30);
        netAlbumRefreshButton.setPreferredSize(d);
        // 帮助提示
        netAlbumBackwardButton.setToolTipText(I18n.getText("backwardTip"));
        netAlbumPlayAllButton.setToolTipText(I18n.getText("playAllTip"));
        netAlbumRefreshButton.setToolTipText(I18n.getText("refreshTip"));

        netAlbumPlayAllButton.setIconTextGap(ScaleUtil.scale(5));

        // 透明度
        netAlbumCountLabel.setOpacity(0.5f);

        netAlbumLeftBox.add(netAlbumToolBar);

        for (String name : NetResourceSource.NAMES) netAlbumSourceComboBox.addItem(name);
        netAlbumSourceComboBox.addItemListener(e -> {
            // 避免事件被处理 2 次！
            if (e.getStateChange() != ItemEvent.SELECTED) return;
            if (getSelectedTab() == TabIndex.NET_ALBUM) submitMusicHallSearch();
        });

        // 专辑数量和当前歌曲标签
        netAlbumCountPanel.add(netAlbumSourceComboBox);
        netAlbumCountPanel.add(netAlbumPlayAllButton);
        netAlbumPages.install(THIS, netAlbumCountPanel, netAlbumCountLabel, netAlbumRefreshButton, () -> isCatalogList(netAlbumLeftBox, netAlbumScrollPane)
                ? new PageControls.Page(netAlbumCurrPage, netAlbumMaxPage, this::searchAlbumGoPage)
                : new PageControls.Page(netMusicInAlbumCurrPage, netMusicInAlbumMaxPage, this::getMusicInAlbumGoPage));
        netAlbumCountPanel.setMaximumSize(new HDDimension(Integer.MAX_VALUE, 30));
        netAlbumCountPanel.setVisible(false);
        netAlbumLeftBox.add(netAlbumCountPanel);
    }

    // 初始化在线专辑列表
    private void initNetAlbumList() {
        netAlbumList.setHorizontalCardLayout();
        netAlbumList.setModel(netAlbumListModel);
        // 打开专辑
        Runnable openAlbumAction = () -> {
            NetAlbumInfo albumInfo = netAlbumList.getSelectedValue();
            if (albumInfo == null) return;
            checkDescriptionCollectionStatus(albumDescriptionCollectionButton, albumInfo);
            openResourcePage(albumListBox, albumInfo, netAlbumList, netMusicListForAlbumModel,
                    () -> 0, netAlbumCountPanel, (number, pages) -> {
                        netMusicInAlbumCurrPage = number;
                        netMusicInAlbumMaxPage = pages;
                        netAlbumCountLabel.setFormattedText("paginationMsg", number, pages);
                    }, () -> {
                        netAlbumLeftBox.remove(netAlbumScrollPane);
                        netAlbumLeftBox.add(albumListBox);
                        netAlbumToolBar.remove(netAlbumTitleLabel);
                        netAlbumToolBar.add(CustomBox.createHorizontalGlue());
                        netAlbumBackwardButton.setEnabled(true);
                        netAlbumSourceComboBox.setVisible(false);
                        netAlbumPlayAllButton.setVisible(true);
                        netAlbumLeftBox.revalidate();
                        netAlbumLeftBox.repaint();
                    });
        };
        netAlbumList.on(ListAction.PLAY, openAlbumAction);
        netAlbumList.on(ListAction.FAVORITE, () -> toggleCardFavorite(netAlbumList.getSelectedValue()));
        netAlbumList.on(ListAction.PLAY_ALL, () -> netAlbumPlayAllMenuItem.doClick(0));
        netAlbumList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseReleased(MouseEvent e) {
                // 鼠标左键双击打开专辑
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
                    openAlbumAction.run();
                }
                // 右键弹出菜单
                else if (SwingUtilities.isRightMouseButton(e)) {
                    if (netAlbumList.getModel().getSize() != 0) {
                        // 得到鼠标光标所在的选项并选中
                        int index = netAlbumList.indexAt(e.getPoint());
                        if (index == -1) return;
                        if (!netAlbumList.isSelectedIndex(index)) netAlbumList.setSelectedIndex(index);
                        if (hasBeenCollected(netAlbumList.getSelectedValue())) {
                            netAlbumCollectMenuItem.setIcon(ThemeIcon.dye(cancelCollectionMenuItemIcon, ThemeManager.target().icon));
                            netAlbumCollectMenuItem.setText(I18n.getText("collectedMenuItem"));
                        } else {
                            netAlbumCollectMenuItem.setIcon(ThemeIcon.dye(collectMenuItemIcon, ThemeManager.target().icon));
                            netAlbumCollectMenuItem.setText(I18n.getText("collectMenuItem"));
                        }

                        netAlbumPopupMenu.show(netAlbumList, e.getX(), e.getY());
                    }
                }
            }
        });
        // 打开专辑
        netAlbumOpenMenuItem.addActionListener(e -> {
            int index = getSelectedTab();
            if (index == TabIndex.NET_ALBUM) openAlbumAction.run();
            else if (index == TabIndex.PERSONAL) openCollectionItemAction.run();
            else openRecommendItemAction.run();
        });
        // 播放全部
        netAlbumPlayAllMenuItem.addActionListener(e -> {
            NetAlbumInfo albumInfo;
            int selectedIndex = getSelectedTab();
            if (selectedIndex == TabIndex.NET_ALBUM) albumInfo = netAlbumList.getSelectedValue();
            else if (selectedIndex == TabIndex.PERSONAL)
                albumInfo = (NetAlbumInfo) collectionActionResource();
            else albumInfo = (NetAlbumInfo) itemRecommendList.getSelectedValue();
            loadingAndRun(() -> {
                CommonResult<NetMusicInfo> result = details.getMusicInfoInAlbum(albumInfo, 1, albumInfo.hasSongNum() ? albumInfo.getSongNum() : 10000);
                List<NetMusicInfo> musicInfos = result.data;
                if (musicInfos.isEmpty()) {
                    new TipDialog(THIS, I18n.getText("noMusicMsg")).showDialog();
                    return;
                }
                playQueue.setModel(emptyListModel);
                playQueueModel.clear();
                musicInfos.forEach(musicInfo -> {
                    updateCollection(musicInfo);
                    playQueueModel.addElement(musicInfo);
                });
                playQueue.setModel(playQueueModel);
                playQueue.setSelectedIndex(0);
                requestPlayback(playQueue, true);
            });
        });
        // 收藏专辑
        netAlbumCollectMenuItem.addActionListener(e -> {
            int index = getSelectedTab();
            CustomList<? extends NetResource> list;
            if (index == TabIndex.NET_ALBUM) list = netAlbumList;
            else if (index == TabIndex.PERSONAL) list = collectionList;
            else list = itemRecommendList;
            toggleFavorites(list.getSelectedValuesList());
        });
        // 查看评论
        netAlbumCommentMenuItem.addActionListener(e -> {
            NetAlbumInfo albumInfo;
            int selectedIndex = getSelectedTab();
            if (selectedIndex == TabIndex.NET_ALBUM) albumInfo = netAlbumList.getSelectedValue();
            else if (selectedIndex == TabIndex.PERSONAL)
                albumInfo = (NetAlbumInfo) collectionList.getSelectedValue();
            else albumInfo = (NetAlbumInfo) itemRecommendList.getSelectedValue();
            getComments(albumInfo, true);
        });
        // 查看歌手/作者
        netAlbumArtistMenuItem.addActionListener(e -> {
            NetAlbumInfo albumInfo;
            int selectedIndex = getSelectedTab();
            if (selectedIndex == TabIndex.NET_ALBUM) albumInfo = netAlbumList.getSelectedValue();
            else if (selectedIndex == TabIndex.PERSONAL)
                albumInfo = (NetAlbumInfo) collectionList.getSelectedValue();
            else albumInfo = (NetAlbumInfo) itemRecommendList.getSelectedValue();
            loadingAndRun(() -> {
                try {
                    if (albumInfo.isPhoto()) {
                        clearRequestForUser();
                        // 获取歌手/作者
                        currAuthorAlbumInfo = albumInfo;
                        CommonResult<NetUserInfo> result = details.getUserInfo(albumInfo.getSource(), albumInfo.getArtistId());
                        List<NetUserInfo> userInfos = result.data;
                        netUserCurrPage = netUserMaxPage = 1;
                        // 标题
                        netUserTitleLabel.setLocalizedHtml(albumInfo.toSimpleString(), I18n.getText("authorSuffix"));
                        netUserToolBar.removeAll();
                        netUserToolBar.add(CustomBox.createHorizontalGlue());
                        netUserToolBar.add(netUserTitleLabel);
                        netUserToolBar.add(CustomBox.createHorizontalGlue());
                        // 更新数量显示
                        netUserCountLabel.setFormattedText("paginationMsg", netUserCurrPage, netUserMaxPage);
                        netUserCountPanel.add(netUserCountLabel, netUserCountPanel.getComponentIndex(netUserCountLabel));
                        netUserLeftBox.add(netUserCountPanel);
                        netUserSourceComboBox.setVisible(false);
                        netUserPlayAllButton.setVisible(false);
                        netUserRecordTypeComboBox.setVisible(false);
                        netUserCountPanel.setVisible(true);
                        // 添加数据建议在更新数量显示之后，不然有时候会出现显示不出来的情况！
                        netUserList.setModel(emptyListModel);
                        netUserListModel.clear();
                        userInfos.forEach(userInfo -> {
                            updateCollection(userInfo);
                            // 设置图片加载后重绘的事件
                            userInfo.setInvokeLater(() -> {
                                updateRenderer(netUserList);
                                updateRenderer(collectionList);
                                netUserList.repaint();
                                collectionList.repaint();
                            });
                            netUserListModel.addElement(userInfo);
                        });
                        netUserList.setModel(netUserListModel);
                        netUserBackwardButton.setEnabled(true);
                        netUserLeftBox.remove(netUserKeywordsPanelScrollPane);
                        netUserLeftBox.remove(userListBox);
                        if (netUserListModel.isEmpty()) {
                            netUserLeftBox.remove(netUserScrollPane);
                            netUserLeftBox.add(emptyHintPanel);
                        } else {
                            netUserLeftBox.remove(emptyHintPanel);
                            netUserLeftBox.add(netUserScrollPane);
                        }
                        netUserScrollPane.setVBarValue(0);
                        selectMusicHallDetail(TabIndex.NET_USER);
                    } else {
                        clearRequestForArtist();
                        // 搜索专辑歌手
                        currArtistAlbumInfo = albumInfo;
                        CommonResult<NetArtistInfo> result = details.getArtistInfo(albumInfo.getSource(), albumInfo.getArtistId());
                        List<NetArtistInfo> artistInfos = result.data;
                        netArtistCurrPage = netArtistMaxPage = 1;
                        // 标题
                        netArtistTitleLabel.setLocalizedHtml(albumInfo.toSimpleString(), I18n.getText("artistSuffix"));
                        netArtistToolBar.removeAll();
                        netArtistToolBar.add(CustomBox.createHorizontalGlue());
                        netArtistToolBar.add(netArtistTitleLabel);
                        netArtistToolBar.add(CustomBox.createHorizontalGlue());
                        // 更新数量显示
                        netArtistCountLabel.setFormattedText("paginationMsg", netArtistCurrPage, netArtistMaxPage);
                        netArtistCountPanel.add(netArtistCountLabel, netArtistCountPanel.getComponentIndex(netArtistCountLabel));
                        netArtistLeftBox.add(netArtistCountPanel);
                        netArtistSourceComboBox.setVisible(false);
                        netArtistPlayAllButton.setVisible(false);
                        netArtistCountPanel.setVisible(true);
                        // 添加数据建议在更新数量显示之后，不然有时候会出现显示不出来的情况！
                        netArtistList.setModel(emptyListModel);
                        netArtistListModel.clear();
                        artistInfos.forEach(artistInfo -> {
                            updateCollection(artistInfo);
                            // 设置图片加载后重绘的事件
                            artistInfo.setInvokeLater(() -> {
                                updateRenderer(netArtistList);
                                updateRenderer(collectionList);
                                netArtistList.repaint();
                                collectionList.repaint();
                            });
                            netArtistListModel.addElement(artistInfo);
                        });
                        netArtistList.setModel(netArtistListModel);
                        netArtistBackwardButton.setEnabled(true);
                        netArtistLeftBox.remove(netArtistKeywordsPanelScrollPane);
                        netArtistLeftBox.remove(artistListBox);
                        if (netArtistListModel.isEmpty()) {
                            netArtistLeftBox.remove(netArtistScrollPane);
                            netArtistLeftBox.add(emptyHintPanel);
                        } else {
                            netArtistLeftBox.remove(emptyHintPanel);
                            netArtistLeftBox.add(netArtistScrollPane);
                        }
                        netArtistScrollPane.setVBarValue(0);
                        selectMusicHallDetail(TabIndex.NET_ARTIST);
                    }
                } catch (Exception exception) {
                    UiErrors.handleResourceException(exception, THIS);
                }
            });
        });
        // 查看相似专辑
        netAlbumSimilarMenuItem.addActionListener(e -> {
            NetAlbumInfo albumInfo;
            int selectedIndex = getSelectedTab();
            if (selectedIndex == TabIndex.NET_ALBUM) albumInfo = netAlbumList.getSelectedValue();
            else if (selectedIndex == TabIndex.PERSONAL)
                albumInfo = (NetAlbumInfo) collectionList.getSelectedValue();
            else albumInfo = (NetAlbumInfo) itemRecommendList.getSelectedValue();
            loadingAndRun(() -> {
                try {
                    clearRequestForAlbum();
                    // 搜索歌手专辑并显示专辑列表
                    CommonResult<NetAlbumInfo> result = details.getSimilarAlbums(currAlbumAlbumInfo = albumInfo);
                    List<NetAlbumInfo> albumInfos = result.data;
                    netAlbumCurrPage = netAlbumMaxPage = 1;
                    // 标题
                    netAlbumTitleLabel.setLocalizedHtml(albumInfo.getName(), I18n.getText("similarAlbumSuffix"));
                    netAlbumToolBar.removeAll();
                    netAlbumToolBar.add(CustomBox.createHorizontalGlue());
                    netAlbumToolBar.add(netAlbumTitleLabel);
                    netAlbumToolBar.add(CustomBox.createHorizontalGlue());
                    // 更新数量显示
                    netAlbumCountLabel.setFormattedText("paginationMsg", netAlbumCurrPage, netAlbumMaxPage);
                    netAlbumCountPanel.add(netAlbumCountLabel, netAlbumCountPanel.getComponentIndex(netAlbumCountLabel));
                    netAlbumLeftBox.add(netAlbumCountPanel);
                    netAlbumSourceComboBox.setVisible(false);
                    netAlbumPlayAllButton.setVisible(false);
                    netAlbumCountPanel.setVisible(true);
                    // 添加数据建议在更新数量显示之后，不然有时候会出现显示不出来的情况！
                    netAlbumList.setModel(emptyListModel);
                    netAlbumListModel.clear();
                    albumInfos.forEach(info -> {
                        updateCollection(info);
                        // 设置图片加载后重绘的事件
                        info.setInvokeLater(() -> {
                            updateRenderer(netAlbumList);
                            updateRenderer(collectionList);
                            netAlbumList.repaint();
                            collectionList.repaint();
                        });
                        netAlbumListModel.addElement(info);
                    });
                    netAlbumList.setModel(netAlbumListModel);
                    netAlbumBackwardButton.setEnabled(true);
                    netAlbumLeftBox.remove(netAlbumKeywordsPanelScrollPane);
                    if (netAlbumListModel.isEmpty()) {
                        netAlbumLeftBox.remove(netAlbumScrollPane);
                        netAlbumLeftBox.add(emptyHintPanel);
                    } else {
                        netAlbumLeftBox.remove(emptyHintPanel);
                        netAlbumLeftBox.add(netAlbumScrollPane);
                    }
                    netAlbumScrollPane.setVBarValue(0);
                    selectMusicHallDetail(TabIndex.NET_ALBUM);
                } catch (Exception exception) {
                    UiErrors.handleResourceException(exception, THIS);
                }
            });
        });
        // 查看专辑照片
        netAlbumPhotosMenuItem.addActionListener(e -> {
            NetAlbumInfo albumInfo;
            int selectedIndex = getSelectedTab();
            if (selectedIndex == TabIndex.NET_ALBUM) albumInfo = netAlbumList.getSelectedValue();
            else if (selectedIndex == TabIndex.PERSONAL)
                albumInfo = (NetAlbumInfo) collectionList.getSelectedValue();
            else albumInfo = (NetAlbumInfo) itemRecommendList.getSelectedValue();
            try {
//                CommonResult<String> results = MusicServerUtils.getArtistImgUrls(netArtistInfo, 1);
//                List<String> imgUrls = results.data;
//                Integer total = results.total;
                imageViewDialog = new ImageViewDialog(THIS, limit) {
                    @Override
                    public CommonResult<String> requestImgUrls(int pn, int limit, String cursor) {
                        return details.getAlbumImgUrls(albumInfo, pn, limit, cursor);
                    }

                    @Override
                    public void requestFailed() {
                        new TipDialog(THIS, I18n.getText("noImgMsg")).showDialog();
                    }
                };
                imageViewDialog.showDialog();
                imageViewDialog = null;
            } catch (Exception exception) {
                UiErrors.handleResourceException(exception, THIS);
            }
        });
        // 复制名称
        netAlbumCopyNameMenuItem.addActionListener(e -> {
            NetResource resource;
            int selectedIndex = getSelectedTab();
            if (selectedIndex == TabIndex.NET_ALBUM) resource = netAlbumList.getSelectedValue();
            else if (selectedIndex == TabIndex.PERSONAL) resource = collectionList.getSelectedValue();
            else resource = itemRecommendList.getSelectedValue();
            copyToClipboard(((NetAlbumInfo) resource).toSimpleString());
        });
        // 专辑列表右键菜单项
        netAlbumPopupMenu.add(netAlbumOpenMenuItem);
        netAlbumPopupMenu.add(netAlbumPlayAllMenuItem);
        netAlbumPopupMenu.addSeparator();
        netAlbumPopupMenu.add(netAlbumCollectMenuItem);
        netAlbumPopupMenu.add(netAlbumCommentMenuItem);
        netAlbumPopupMenu.addSeparator();
        netAlbumPopupMenu.add(netAlbumArtistMenuItem);
        netAlbumPopupMenu.add(netAlbumSimilarMenuItem);
        netAlbumPopupMenu.add(netAlbumPhotosMenuItem);
        netAlbumPopupMenu.addSeparator();
        netAlbumPopupMenu.add(netAlbumCopyNameMenuItem);

        // 搜索历史面板
        // 清空搜索历史按钮
        netAlbumClearHistorySearchButton.addActionListener(e -> netAlbumHistorySearchInnerPanel2.removeAll());
        netAlbumClearHistorySearchButton.setPreferredSize(new HDDimension(30, 30));
        netAlbumClearHistorySearchButton.setToolTipText(I18n.getText("clearHistorySearchTip"));

        netAlbumHistorySearchLabel.setFont(Fonts.NORMAL_TITLE2);

        netAlbumHistorySearchInnerPanel1.setVisible(false);
        netAlbumHistorySearchInnerPanel1.add(netAlbumHistorySearchLabel);
        netAlbumHistorySearchInnerPanel1.add(netAlbumClearHistorySearchButton);
        netAlbumHistorySearchInnerPanel1.setBorder(new HDEmptyBorder(0, 20, 0, 20));
        netAlbumHistorySearchInnerPanel2.setBorder(new HDEmptyBorder(0, 20, 0, 20));
        netAlbumHistorySearchInnerPanel2.addContainerListener(new ContainerAdapter() {
            @Override
            public void componentAdded(ContainerEvent e) {
                netAlbumHistorySearchInnerPanel1.setVisible(true);
            }

            @Override
            public void componentRemoved(ContainerEvent e) {
                if (netAlbumHistorySearchInnerPanel2.getComponentCount() == 0)
                    netAlbumHistorySearchInnerPanel1.setVisible(false);
            }
        });

        // 关键词面板
        netAlbumKeywordsPanel.addSection(netAlbumHistorySearchPanel, netAlbumHistorySearchInnerPanel1,
                netAlbumHistorySearchInnerPanel2);
        netAlbumKeywordsPanelScrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);

        // 在线专辑最佳大小
        netAlbumScrollPane.setPreferredSize(new HDDimension(200, 600));
        netAlbumLeftBox.add(netAlbumScrollPane);
    }

    // 搜索歌手跳页事件
    private void searchArtistGoPage(int page) {
        Consumer<CommonResult<NetArtistInfo>> show = result -> renderArtistPage(page, result);
        if (currArtistArtistInfo != null)
            hallPage.related(currArtistArtistInfo, item -> details.getSimilarArtists(item), show);
        else if (currBuddyArtistInfo != null)
            hallPage.related(currBuddyArtistInfo, item -> details.getArtistBuddies(item, page, limit), show);
        else if (currArtistRadioInfo != null)
            hallPage.related(currArtistRadioInfo, item -> details.getRadioArtists(item), show);
        else if (currCVRadioInfo != null)
            hallPage.related(currCVRadioInfo, item -> details.getRadioArtists(item), show);
        else if (currArtistMusicInfo != null)
            hallPage.related(currArtistMusicInfo, item -> details.getArtistInfo(item.getSource(), item.getArtistId()), show);
        else if (currArtistAlbumInfo != null)
            hallPage.related(currArtistAlbumInfo, item -> details.getArtistInfo(item.getSource(), item.getArtistId()), show);
        else if (currArtistMvInfo != null)
            hallPage.related(currArtistMvInfo, item -> details.getArtistInfo(item.getSource(), item.getCreatorId()), show);
        else if (StringUtil.notEmpty(netArtistCurrKeyword))
            loadArtistPage(netArtistCurrKeyword, page);
    }

    // 获取歌手内歌曲并显示在在线歌曲列表
    private void getMusicInArtistGoPage(int page) {
        artistListBox.goToPage(page);
    }

    // 初始化歌手工具栏
    private void initNetArtistToolBar() {
        // 后退按钮事件
        netArtistBackwardButton.addActionListener(e -> {
            int lastComponentIndex = netArtistLeftBox.getComponentCount() - 1;
            Component c = netArtistLeftBox.getComponent(lastComponentIndex);
            if (c != netArtistScrollPane && c != emptyHintPanel) {
                netMusicListForArtistModel.clear();
                // 从在线音乐列表切换回歌手列表
                netArtistPlayAllButton.setVisible(false);
                netArtistLeftBox.remove(artistListBox);
                netArtistLeftBox.add(netArtistCountPanel);
                netArtistLeftBox.add(netArtistScrollPane);
                // 添加回工具栏的搜索/标题
                netArtistToolBar.removeAll();
                if (currArtistArtistInfo == null
                        && currArtistMusicInfo == null
                        && currArtistAlbumInfo == null
                        && currBuddyArtistInfo == null
                        && currArtistMvInfo == null
                        && currArtistRadioInfo == null
                        && currCVRadioInfo == null) {
                    // 删除标题标签
                    netArtistSourceComboBox.setVisible(true);
                } else {
                    netArtistToolBar.add(CustomBox.createHorizontalGlue());
                    netArtistToolBar.add(netArtistTitleLabel);
                    netArtistToolBar.add(CustomBox.createHorizontalGlue());
                }
                // 更新歌手歌曲数量显示
//                netCurrArtistLabel.setText("");
                netArtistCountLabel.setFormattedText("paginationMsg", netArtistCurrPage, netArtistMaxPage);
//                netArtistBackwardButton.setEnabled(false);
            }
            // 后退到关键词面板
            else {
                // 删除标题标签
                netArtistToolBar.removeAll();
                clearRequestForArtist();

                netArtistListModel.clear();
                netArtistCountPanel.setVisible(false);
                netArtistLeftBox.remove(emptyHintPanel);
                netArtistLeftBox.remove(netArtistScrollPane);
                netArtistLeftBox.add(netArtistKeywordsPanelScrollPane);
                netArtistBackwardButton.setEnabled(false);
            }
            // 切换后一定要刷新！
            netArtistLeftBox.repaint();
        });
        // 搜索歌手按钮事件

        // 播放全部
        netArtistPlayAllButton.addActionListener(e -> netArtistPlayAllMenuItem.doClick());
        // 刷新按钮事件
        netArtistRefreshButton.addActionListener(e -> {
            Component lc = netArtistLeftBox.getComponent(netArtistLeftBox.getComponentCount() - 1);
            // 当前显示的是歌手列表，刷新歌手
            if (lc == netArtistScrollPane || lc == emptyHintPanel) {
                searchArtistGoPage(netArtistCurrPage);
            }
            // 当前显示的是某歌手的歌曲，刷新歌曲
            else {
                getMusicInArtistGoPage(netMusicInArtistCurrPage);
            }
        });

        // 按钮被禁止的图标
        netArtistBackwardButton.setEnabled(false);
        netArtistPlayAllButton.setVisible(false);
        // 按钮大小限制
        HDDimension d = new HDDimension(30, 30);
        netArtistRefreshButton.setPreferredSize(d);
        // 帮助提示
        netArtistBackwardButton.setToolTipText(I18n.getText("backwardTip"));
        netArtistPlayAllButton.setToolTipText(I18n.getText("playAllTip"));
        netArtistRefreshButton.setToolTipText(I18n.getText("refreshTip"));

        netArtistPlayAllButton.setIconTextGap(ScaleUtil.scale(5));

        // 透明度
        netArtistCountLabel.setOpacity(0.5f);

        netArtistLeftBox.add(netArtistToolBar);

        for (String name : NetResourceSource.NAMES) netArtistSourceComboBox.addItem(name);
        netArtistSourceComboBox.addItemListener(e -> {
            // 避免事件被处理 2 次！
            if (e.getStateChange() != ItemEvent.SELECTED) return;
            if (getSelectedTab() == TabIndex.NET_ARTIST) submitMusicHallSearch();
        });

        // 歌手数量和当前歌曲标签
        netArtistCountPanel.add(netArtistSourceComboBox);
        netArtistCountPanel.add(netArtistPlayAllButton);
        netArtistPages.install(THIS, netArtistCountPanel, netArtistCountLabel, netArtistRefreshButton, () -> isCatalogList(netArtistLeftBox, netArtistScrollPane)
                ? new PageControls.Page(netArtistCurrPage, netArtistMaxPage, this::searchArtistGoPage)
                : new PageControls.Page(netMusicInArtistCurrPage, netMusicInArtistMaxPage, this::getMusicInArtistGoPage));
        netArtistCountPanel.setMaximumSize(new HDDimension(Integer.MAX_VALUE, 30));
        netArtistCountPanel.setVisible(false);
        netArtistLeftBox.add(netArtistCountPanel);
    }

    // 初始化在线歌手列表
    private void initNetArtistList() {
        netArtistList.setHorizontalCardLayout();
        netArtistList.setModel(netArtistListModel);
        // 打开歌手
        Runnable openArtistAction = () -> {
            NetArtistInfo artistInfo = netArtistList.getSelectedValue();
            if (artistInfo == null) return;
            checkDescriptionCollectionStatus(artistDescriptionCollectionButton, artistInfo);
            openResourcePage(artistListBox, artistInfo, netArtistList, netMusicListForArtistModel,
                    () -> 0, netArtistCountPanel, (number, pages) -> {
                        netMusicInArtistCurrPage = number;
                        netMusicInArtistMaxPage = pages;
                        netArtistCountLabel.setFormattedText("paginationMsg", number, pages);
                    }, () -> {
                        netArtistLeftBox.remove(netArtistScrollPane);
                        netArtistLeftBox.add(artistListBox);
                        netArtistToolBar.remove(netArtistTitleLabel);
                        netArtistToolBar.add(CustomBox.createHorizontalGlue());
                        netArtistBackwardButton.setEnabled(true);
                        netArtistSourceComboBox.setVisible(false);
                        netArtistPlayAllButton.setVisible(true);
                        netArtistLeftBox.revalidate();
                        netArtistLeftBox.repaint();
                    });
        };
        netArtistList.on(ListAction.PLAY, openArtistAction);
        netArtistList.on(ListAction.FAVORITE, () -> toggleCardFavorite(netArtistList.getSelectedValue()));
        netArtistList.on(ListAction.PLAY_ALL, () -> netArtistPlayAllMenuItem.doClick(0));
        netArtistList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseReleased(MouseEvent e) {
                // 鼠标左键双击打开歌手
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
                    openArtistAction.run();
                }
                // 右键弹出菜单
                else if (SwingUtilities.isRightMouseButton(e)) {
                    if (netArtistList.getModel().getSize() != 0) {
                        // 得到鼠标光标所在的选项并选中
                        int index = netArtistList.indexAt(e.getPoint());
                        if (index == -1) return;
                        if (!netArtistList.isSelectedIndex(index)) netArtistList.setSelectedIndex(index);
                        if (hasBeenCollected(netArtistList.getSelectedValue())) {
                            netArtistCollectMenuItem.setIcon(ThemeIcon.dye(cancelCollectionMenuItemIcon, ThemeManager.target().icon));
                            netArtistCollectMenuItem.setText(I18n.getText("collectedMenuItem"));
                        } else {
                            netArtistCollectMenuItem.setIcon(ThemeIcon.dye(collectMenuItemIcon, ThemeManager.target().icon));
                            netArtistCollectMenuItem.setText(I18n.getText("collectMenuItem"));
                        }

                        netArtistPopupMenu.show(netArtistList, e.getX(), e.getY());
                    }
                }
            }
        });
        // 打开歌手
        netArtistOpenMenuItem.addActionListener(e -> {
            int index = getSelectedTab();
            if (index == TabIndex.NET_ARTIST) openArtistAction.run();
            else if (index == TabIndex.PERSONAL) openCollectionItemAction.run();
            else openRecommendItemAction.run();
        });
        // 播放全部
        netArtistPlayAllMenuItem.addActionListener(e -> {
            NetArtistInfo artistInfo;
            int selectedIndex = getSelectedTab();
            if (selectedIndex == TabIndex.NET_ARTIST) artistInfo = netArtistList.getSelectedValue();
            else if (selectedIndex == TabIndex.PERSONAL)
                artistInfo = (NetArtistInfo) collectionActionResource();
            else artistInfo = (NetArtistInfo) itemRecommendList.getSelectedValue();
            loadingAndRun(() -> {
                try {
                    CommonResult<NetMusicInfo> result = details.getMusicInfoInArtist(artistInfo, 1, artistInfo.hasSongNum() ? artistInfo.getSongNum() : 10000);
                    List<NetMusicInfo> musicInfos = result.data;
                    if (musicInfos.isEmpty()) {
                        new TipDialog(THIS, I18n.getText("noMusicMsg")).showDialog();
                        return;
                    }
                    playQueue.setModel(emptyListModel);
                    playQueueModel.clear();
                    musicInfos.forEach(musicInfo -> {
                        updateCollection(musicInfo);
                        playQueueModel.addElement(musicInfo);
                    });
                    playQueue.setModel(playQueueModel);
                    playQueue.setSelectedIndex(0);
                    requestPlayback(playQueue, true);
                } catch (Exception ex) {
                    new TipDialog(THIS, I18n.getText("noMusicMsg")).showDialog();
                }
            });
        });
        // 收藏歌手
        netArtistCollectMenuItem.addActionListener(e -> {
            int index = getSelectedTab();
            CustomList<? extends NetResource> list;
            if (index == TabIndex.NET_ARTIST) list = netArtistList;
            else if (index == TabIndex.PERSONAL) list = collectionList;
            else list = itemRecommendList;
            toggleFavorites(list.getSelectedValuesList());
        });
        // 查看歌手专辑
        netArtistBrowseAlbumMenuItem.addActionListener(e -> {
            NetArtistInfo artistInfo;
            int selectedIndex = getSelectedTab();
            if (selectedIndex == TabIndex.NET_ARTIST) artistInfo = netArtistList.getSelectedValue();
            else if (selectedIndex == TabIndex.PERSONAL)
                artistInfo = (NetArtistInfo) collectionList.getSelectedValue();
            else artistInfo = (NetArtistInfo) itemRecommendList.getSelectedValue();
            loadingAndRun(() -> {
                try {
                    clearRequestForAlbum();
                    // 搜索歌手专辑并显示专辑列表
                    CommonResult<NetAlbumInfo> result = details.getAlbumInfoInArtist(currAlbumArtistInfo = artistInfo, netAlbumCurrPage = 1, limit);
                    List<NetAlbumInfo> albumInfos = result.data;
                    Integer total = result.total;
                    netAlbumMaxPage = PageUtil.totalPageAtLeastOne(total, limit);
                    // 标题
                    netAlbumTitleLabel.setLocalizedHtml(artistInfo.getName(), I18n.getText("albumSuffix"));
                    netAlbumToolBar.removeAll();
                    netAlbumToolBar.add(CustomBox.createHorizontalGlue());
                    netAlbumToolBar.add(netAlbumTitleLabel);
                    netAlbumToolBar.add(CustomBox.createHorizontalGlue());
                    // 更新数量显示
                    netAlbumCountLabel.setFormattedText("paginationMsg", netAlbumCurrPage, netAlbumMaxPage);
                    netAlbumCountPanel.add(netAlbumCountLabel, netAlbumCountPanel.getComponentIndex(netAlbumCountLabel));
                    netAlbumLeftBox.add(netAlbumCountPanel);
                    netAlbumSourceComboBox.setVisible(false);
                    netAlbumPlayAllButton.setVisible(false);
                    netAlbumCountPanel.setVisible(true);
                    // 添加数据建议在更新数量显示之后，不然有时候会出现显示不出来的情况！
                    netAlbumList.setModel(emptyListModel);
                    netAlbumListModel.clear();
                    albumInfos.forEach(albumInfo -> {
                        updateCollection(albumInfo);
                        // 设置图片加载后重绘的事件
                        albumInfo.setInvokeLater(() -> {
                            updateRenderer(netAlbumList);
                            updateRenderer(collectionList);
                            netAlbumList.repaint();
                            collectionList.repaint();
                        });
                        netAlbumListModel.addElement(albumInfo);
                    });
                    netAlbumList.setModel(netAlbumListModel);
                    netAlbumBackwardButton.setEnabled(true);
                    netAlbumLeftBox.remove(netAlbumKeywordsPanelScrollPane);
                    if (netAlbumListModel.isEmpty()) {
                        netAlbumLeftBox.remove(netAlbumScrollPane);
                        netAlbumLeftBox.add(emptyHintPanel);
                    } else {
                        netAlbumLeftBox.remove(emptyHintPanel);
                        netAlbumLeftBox.add(netAlbumScrollPane);
                    }
                    netAlbumScrollPane.setVBarValue(0);
                    selectMusicHallDetail(TabIndex.NET_ALBUM);
                } catch (Exception exception) {
                    UiErrors.handleResourceException(exception, THIS);
                }
            });
        });
        // 查看歌手 MV
        netArtistBrowseMvMenuItem.addActionListener(e -> {
            NetArtistInfo artistInfo;
            int selectedIndex = getSelectedTab();
            if (selectedIndex == TabIndex.NET_ARTIST) artistInfo = netArtistList.getSelectedValue();
            else if (selectedIndex == TabIndex.PERSONAL)
                artistInfo = (NetArtistInfo) collectionList.getSelectedValue();
            else artistInfo = (NetArtistInfo) itemRecommendList.getSelectedValue();
            loadingAndRun(() -> {
                try {
                    // 网易云的 total 依赖于 mvNum 属性，需要先补全信息
                    if (!artistInfo.hasMvNum()) details.fillArtistInfo(artistInfo);
                    clearRequestForMv();
                    // 搜索歌手 MV 并显示 MV 列表
                    CommonResult<NetMvInfo> result = details.getMvInfoInArtist(currMvArtistInfo = artistInfo, netMvCurrPage = 1, limit);
                    List<NetMvInfo> mvInfos = result.data;
                    Integer total = result.total;
                    netMvMaxPage = PageUtil.totalPageAtLeastOne(total, limit);
                    // 标题
                    netMvTitleLabel.setLocalizedHtml(artistInfo.getName(), I18n.getText("mvSuffix"));
                    netMvToolBar.removeAll();
                    netMvToolBar.add(CustomBox.createHorizontalGlue());
                    netMvToolBar.add(netMvTitleLabel);
                    netMvToolBar.add(CustomBox.createHorizontalGlue());
                    // 更新数量显示
                    netMvCountLabel.setFormattedText("paginationMsg", netMvCurrPage, netMvMaxPage);
                    netMvCountPanel.setVisible(true);
                    netMvSourceComboBox.setVisible(false);
                    netMvSortTypeComboBox.setVisible(false);
                    // 添加数据建议在更新数量显示之后，不然有时候会出现显示不出来的情况！
                    netMvList.setModel(emptyListModel);
                    netMvListModel.clear();
                    mvInfos.forEach(mvInfo -> {
                        updateCollection(mvInfo);
                        // 设置图片加载后重绘的事件
                        mvInfo.setInvokeLater(() -> {
                            updateRenderer(netMvList);
                            updateRenderer(collectionList);
                            netMvList.repaint();
                            collectionList.repaint();
                        });
                        netMvListModel.addElement(mvInfo);
                    });
                    netMvList.setModel(netMvListModel);
                    netMvBackwardButton.setEnabled(true);
                    netMvLeftBox.remove(netMvKeywordsPanelScrollPane);
                    if (netMvListModel.isEmpty()) {
                        netMvLeftBox.remove(netMvScrollPane);
                        netMvLeftBox.add(emptyHintPanel);
                    } else {
                        netMvLeftBox.remove(emptyHintPanel);
                        netMvLeftBox.add(netMvScrollPane);
                    }
                    netMvScrollPane.setVBarValue(0);
                    selectMusicHallDetail(TabIndex.NET_MV);
                } catch (Exception exception) {
                    UiErrors.handleResourceException(exception, THIS);
                }
            });
        });
        // 查看相似歌手
        netArtistSimilarArtistMenuItem.addActionListener(e -> {
            NetArtistInfo artistInfo;
            int selectedIndex = getSelectedTab();
            if (selectedIndex == TabIndex.NET_ARTIST) artistInfo = netArtistList.getSelectedValue();
            else if (selectedIndex == TabIndex.PERSONAL)
                artistInfo = (NetArtistInfo) collectionList.getSelectedValue();
            else artistInfo = (NetArtistInfo) itemRecommendList.getSelectedValue();
            loadingAndRun(() -> {
                try {
                    clearRequestForArtist();
                    // 搜索相似歌手
                    CommonResult<NetArtistInfo> result = details.getSimilarArtists(currArtistArtistInfo = artistInfo);
                    List<NetArtistInfo> artistInfos = result.data;
                    Integer total = result.total;
                    netArtistMaxPage = PageUtil.totalPageAtLeastOne(total, limit);
                    // 标题
                    netArtistTitleLabel.setLocalizedHtml(artistInfo.getName(), I18n.getText("similarArtistSuffix"));
                    netArtistToolBar.removeAll();
                    netArtistToolBar.add(CustomBox.createHorizontalGlue());
                    netArtistToolBar.add(netArtistTitleLabel);
                    netArtistToolBar.add(CustomBox.createHorizontalGlue());
                    // 更新数量显示
                    netArtistCountLabel.setFormattedText("paginationMsg", netArtistCurrPage, netArtistMaxPage);
                    netArtistCountPanel.add(netArtistCountLabel, netArtistCountPanel.getComponentIndex(netArtistCountLabel));
                    netArtistLeftBox.add(netArtistCountPanel);
                    netArtistSourceComboBox.setVisible(false);
                    netArtistPlayAllButton.setVisible(false);
                    netArtistCountPanel.setVisible(true);
                    // 添加数据建议在更新数量显示之后，不然有时候会出现显示不出来的情况！
                    netArtistList.setModel(emptyListModel);
                    netArtistListModel.clear();
                    artistInfos.forEach(info -> {
                        updateCollection(info);
                        // 设置图片加载后重绘的事件
                        info.setInvokeLater(() -> {
                            updateRenderer(netArtistList);
                            updateRenderer(collectionList);
                            netArtistList.repaint();
                            collectionList.repaint();
                        });
                        netArtistListModel.addElement(info);
                    });
                    netArtistList.setModel(netArtistListModel);
                    netArtistBackwardButton.setEnabled(true);
                    netArtistLeftBox.remove(netArtistKeywordsPanelScrollPane);
                    if (netArtistListModel.isEmpty()) {
                        netArtistLeftBox.remove(netArtistScrollPane);
                        netArtistLeftBox.add(emptyHintPanel);
                    } else {
                        netArtistLeftBox.remove(emptyHintPanel);
                        netArtistLeftBox.add(netArtistScrollPane);
                    }
                    netArtistScrollPane.setVBarValue(0);
                    selectMusicHallDetail(TabIndex.NET_ARTIST);
                } catch (Exception exception) {
                    UiErrors.handleResourceException(exception, THIS);
                }
            });
        });
        // 查看歌手粉丝
        netArtistFansMenuItem.addActionListener(e -> {
            NetArtistInfo artistInfo;
            int selectedIndex = getSelectedTab();
            if (selectedIndex == TabIndex.NET_ARTIST) artistInfo = netArtistList.getSelectedValue();
            else if (selectedIndex == TabIndex.PERSONAL)
                artistInfo = (NetArtistInfo) collectionList.getSelectedValue();
            else artistInfo = (NetArtistInfo) itemRecommendList.getSelectedValue();
            loadingAndRun(() -> {
                try {
                    clearRequestForUser();
                    // 获取歌手粉丝
                    currUserArtistInfo = artistInfo;
                    CommonResult<NetUserInfo> result = details.getArtistFans(artistInfo, netUserCurrPage = 1, limit);
                    List<NetUserInfo> userInfos = result.data;
                    Integer total = result.total;
                    netUserMaxPage = PageUtil.totalPageAtLeastOne(total, limit);
                    // 标题
                    netUserTitleLabel.setLocalizedHtml(artistInfo.getName(), I18n.getText("fanSuffix"));
                    netUserToolBar.removeAll();
                    netUserToolBar.add(CustomBox.createHorizontalGlue());
                    netUserToolBar.add(netUserTitleLabel);
                    netUserToolBar.add(CustomBox.createHorizontalGlue());
                    // 更新数量显示
                    netUserCountLabel.setFormattedText("paginationMsg", netUserCurrPage, netUserMaxPage);
                    netUserCountPanel.add(netUserCountLabel, netUserCountPanel.getComponentIndex(netUserCountLabel));
                    netUserLeftBox.add(netUserCountPanel);
                    netUserSourceComboBox.setVisible(false);
                    netUserPlayAllButton.setVisible(false);
                    netUserRecordTypeComboBox.setVisible(false);
                    netUserCountPanel.setVisible(true);
                    // 添加数据建议在更新数量显示之后，不然有时候会出现显示不出来的情况！
                    netUserList.setModel(emptyListModel);
                    netUserListModel.clear();
                    userInfos.forEach(userInfo -> {
                        updateCollection(userInfo);
                        // 设置图片加载后重绘的事件
                        userInfo.setInvokeLater(() -> {
                            updateRenderer(netUserList);
                            updateRenderer(collectionList);
                            netUserList.repaint();
                            collectionList.repaint();
                        });
                        netUserListModel.addElement(userInfo);
                    });
                    netUserList.setModel(netUserListModel);
                    netUserBackwardButton.setEnabled(true);
                    netUserLeftBox.remove(netUserKeywordsPanelScrollPane);
                    if (netUserListModel.isEmpty()) {
                        netUserLeftBox.remove(netUserScrollPane);
                        netUserLeftBox.add(emptyHintPanel);
                    } else {
                        netUserLeftBox.remove(emptyHintPanel);
                        netUserLeftBox.add(netUserScrollPane);
                    }
                    netUserScrollPane.setVBarValue(0);
                    selectMusicHallDetail(TabIndex.NET_USER);
                } catch (Exception exception) {
                    UiErrors.handleResourceException(exception, THIS);
                }
            });
        });
        // 查看歌手合作人
        netArtistBuddyMenuItem.addActionListener(e -> {
            NetArtistInfo artistInfo;
            int selectedIndex = getSelectedTab();
            if (selectedIndex == TabIndex.NET_ARTIST) artistInfo = netArtistList.getSelectedValue();
            else if (selectedIndex == TabIndex.PERSONAL)
                artistInfo = (NetArtistInfo) collectionList.getSelectedValue();
            else artistInfo = (NetArtistInfo) itemRecommendList.getSelectedValue();
            loadingAndRun(() -> {
                try {
                    clearRequestForArtist();
                    // 搜索歌手合作人
                    CommonResult<NetArtistInfo> result = details.getArtistBuddies(currBuddyArtistInfo = artistInfo, netArtistCurrPage = 1, limit);
                    List<NetArtistInfo> artistInfos = result.data;
                    Integer total = result.total;
                    netArtistMaxPage = PageUtil.totalPageAtLeastOne(total, limit);
                    // 标题
                    netArtistTitleLabel.setLocalizedHtml(artistInfo.getName(), I18n.getText("buddySuffix"));
                    netArtistToolBar.removeAll();
                    netArtistToolBar.add(CustomBox.createHorizontalGlue());
                    netArtistToolBar.add(netArtistTitleLabel);
                    netArtistToolBar.add(CustomBox.createHorizontalGlue());
                    // 更新数量显示
                    netArtistCountLabel.setFormattedText("paginationMsg", netArtistCurrPage, netArtistMaxPage);
                    netArtistCountPanel.add(netArtistCountLabel, netArtistCountPanel.getComponentIndex(netArtistCountLabel));
                    netArtistLeftBox.add(netArtistCountPanel);
                    netArtistSourceComboBox.setVisible(false);
                    netArtistPlayAllButton.setVisible(false);
                    netArtistCountPanel.setVisible(true);
                    // 添加数据建议在更新数量显示之后，不然有时候会出现显示不出来的情况！
                    netArtistList.setModel(emptyListModel);
                    netArtistListModel.clear();
                    artistInfos.forEach(info -> {
                        updateCollection(info);
                        // 设置图片加载后重绘的事件
                        info.setInvokeLater(() -> {
                            updateRenderer(netArtistList);
                            updateRenderer(collectionList);
                            netArtistList.repaint();
                            collectionList.repaint();
                        });
                        netArtistListModel.addElement(info);
                    });
                    netArtistList.setModel(netArtistListModel);
                    netArtistBackwardButton.setEnabled(true);
                    netArtistLeftBox.remove(netArtistKeywordsPanelScrollPane);
                    if (netArtistListModel.isEmpty()) {
                        netArtistLeftBox.remove(netArtistScrollPane);
                        netArtistLeftBox.add(emptyHintPanel);
                    } else {
                        netArtistLeftBox.remove(emptyHintPanel);
                        netArtistLeftBox.add(netArtistScrollPane);
                    }
                    netArtistScrollPane.setVBarValue(0);
                    selectMusicHallDetail(TabIndex.NET_ARTIST);
                } catch (Exception exception) {
                    UiErrors.handleResourceException(exception, THIS);
                }
            });
        });
        // 查看歌手电台
        netArtistRadiosMenuItem.addActionListener(e -> {
            NetArtistInfo artistInfo;
            int selectedIndex = getSelectedTab();
            if (selectedIndex == TabIndex.NET_ARTIST) artistInfo = netArtistList.getSelectedValue();
            else if (selectedIndex == TabIndex.PERSONAL)
                artistInfo = (NetArtistInfo) collectionList.getSelectedValue();
            else artistInfo = (NetArtistInfo) itemRecommendList.getSelectedValue();
            loadingAndRun(() -> {
                try {
                    clearRequestForRadio();
                    // 搜索用户电台
                    CommonResult<NetRadioInfo> result = details.getArtistRadios(currRadioArtistInfo = artistInfo, netRadioCurrPage = 1, limit);
                    List<NetRadioInfo> radioInfos = result.data;
                    Integer total = result.total;
                    netRadioMaxPage = PageUtil.totalPageAtLeastOne(total, limit);
                    // 标题
                    netRadioTitleLabel.setLocalizedHtml(artistInfo.getName(), I18n.getText("radioSuffix"));
                    netRadioToolBar.removeAll();
                    netRadioToolBar.add(CustomBox.createHorizontalGlue());
                    netRadioToolBar.add(netRadioTitleLabel);
                    netRadioToolBar.add(CustomBox.createHorizontalGlue());
                    // 更新数量显示
                    netRadioCountLabel.setFormattedText("paginationMsg", netRadioCurrPage, netRadioMaxPage);
                    netRadioCountPanel.add(netRadioCountLabel, netRadioCountPanel.getComponentIndex(netRadioCountLabel));
                    netRadioLeftBox.add(netRadioCountPanel);
                    netRadioSourceComboBox.setVisible(false);
                    netRadioSortTypeComboBox.setVisible(false);
                    netRadioPlayAllButton.setVisible(false);
                    netRadioCountPanel.setVisible(true);
                    // 添加数据建议在更新数量显示之后，不然有时候会出现显示不出来的情况！
                    netRadioList.setModel(emptyListModel);
                    netRadioListModel.clear();
                    radioInfos.forEach(radioInfo -> {
                        updateCollection(radioInfo);
                        // 设置图片加载后重绘的事件
                        radioInfo.setInvokeLater(() -> {
                            updateRenderer(netRadioList);
                            updateRenderer(collectionList);
                            netRadioList.repaint();
                            collectionList.repaint();
                        });
                        netRadioListModel.addElement(radioInfo);
                    });
                    netRadioList.setModel(netRadioListModel);
                    netRadioBackwardButton.setEnabled(true);
                    netRadioLeftBox.remove(netRadioKeywordsPanelScrollPane);
                    if (netRadioListModel.isEmpty()) {
                        netRadioLeftBox.remove(netRadioScrollPane);
                        netRadioLeftBox.add(emptyHintPanel);
                    } else {
                        netRadioLeftBox.remove(emptyHintPanel);
                        netRadioLeftBox.add(netRadioScrollPane);
                    }
                    netRadioScrollPane.setVBarValue(0);
                    selectMusicHallDetail(TabIndex.NET_RADIO);
                } catch (Exception exception) {
                    UiErrors.handleResourceException(exception, THIS);
                }
            });
        });
        // 查看歌手照片
        netArtistPhotosMenuItem.addActionListener(e -> {
            NetArtistInfo artistInfo;
            int selectedIndex = getSelectedTab();
            if (selectedIndex == TabIndex.NET_ARTIST) artistInfo = netArtistList.getSelectedValue();
            else if (selectedIndex == TabIndex.PERSONAL)
                artistInfo = (NetArtistInfo) collectionList.getSelectedValue();
            else artistInfo = (NetArtistInfo) itemRecommendList.getSelectedValue();
            try {
//                CommonResult<String> results = MusicServerUtils.getArtistImgUrls(artistInfo, 1);
//                List<String> imgUrls = results.data;
//                Integer total = results.total;
                imageViewDialog = new ImageViewDialog(THIS, 30) {
                    @Override
                    public CommonResult<String> requestImgUrls(int pn, int limit, String cursor) {
                        return details.getArtistImgUrls(artistInfo, pn);
                    }

                    @Override
                    public void requestFailed() {
                        new TipDialog(THIS, I18n.getText("noImgMsg")).showDialog();
                    }
                };
                imageViewDialog.showDialog();
                imageViewDialog = null;
            } catch (Exception exception) {
                UiErrors.handleResourceException(exception, THIS);
            }
        });
        // 复制名称
        netArtistCopyNameMenuItem.addActionListener(e -> {
            NetResource resource;
            int selectedIndex = getSelectedTab();
            if (selectedIndex == TabIndex.NET_ARTIST) resource = netArtistList.getSelectedValue();
            else if (selectedIndex == TabIndex.PERSONAL) resource = collectionList.getSelectedValue();
            else resource = itemRecommendList.getSelectedValue();
            copyToClipboard(((NetArtistInfo) resource).toSimpleString());
        });
        // 歌手右键菜单项
        netArtistPopupMenu.add(netArtistOpenMenuItem);
        netArtistPopupMenu.add(netArtistPlayAllMenuItem);
        netArtistPopupMenu.addSeparator();
        netArtistPopupMenu.add(netArtistCollectMenuItem);
        netArtistPopupMenu.addSeparator();
        netArtistPopupMenu.add(netArtistBrowseAlbumMenuItem);
        netArtistPopupMenu.add(netArtistBrowseMvMenuItem);
        netArtistPopupMenu.add(netArtistSimilarArtistMenuItem);
        netArtistPopupMenu.addSeparator();
        netArtistPopupMenu.add(netArtistFansMenuItem);
        netArtistPopupMenu.add(netArtistBuddyMenuItem);
        netArtistPopupMenu.add(netArtistRadiosMenuItem);
        netArtistPopupMenu.add(netArtistPhotosMenuItem);
        netArtistPopupMenu.addSeparator();
        netArtistPopupMenu.add(netArtistCopyNameMenuItem);

        // 搜索历史面板
        // 清空搜索历史按钮
        netArtistClearHistorySearchButton.addActionListener(e -> netArtistHistorySearchInnerPanel2.removeAll());
        netArtistClearHistorySearchButton.setPreferredSize(new HDDimension(30, 30));
        netArtistClearHistorySearchButton.setToolTipText(I18n.getText("clearHistorySearchTip"));

        netArtistHistorySearchLabel.setFont(Fonts.NORMAL_TITLE2);

        netArtistHistorySearchInnerPanel1.setVisible(false);
        netArtistHistorySearchInnerPanel1.add(netArtistHistorySearchLabel);
        netArtistHistorySearchInnerPanel1.add(netArtistClearHistorySearchButton);
        netArtistHistorySearchInnerPanel1.setBorder(new HDEmptyBorder(0, 20, 0, 20));
        netArtistHistorySearchInnerPanel2.setBorder(new HDEmptyBorder(0, 20, 0, 20));
        netArtistHistorySearchInnerPanel2.addContainerListener(new ContainerAdapter() {
            @Override
            public void componentAdded(ContainerEvent e) {
                netArtistHistorySearchInnerPanel1.setVisible(true);
            }

            @Override
            public void componentRemoved(ContainerEvent e) {
                if (netArtistHistorySearchInnerPanel2.getComponentCount() == 0)
                    netArtistHistorySearchInnerPanel1.setVisible(false);
            }
        });

        // 关键词面板
        netArtistKeywordsPanel.addSection(netArtistHistorySearchPanel, netArtistHistorySearchInnerPanel1,
                netArtistHistorySearchInnerPanel2);
        netArtistKeywordsPanelScrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);

        // 歌手最佳大小
        netArtistScrollPane.setPreferredSize(new HDDimension(200, 600));
        netArtistLeftBox.add(netArtistScrollPane);
    }

    // 搜索电台跳页事件
    private void searchRadioGoPage(int page) {
        Consumer<CommonResult<NetRadioInfo>> show = result -> renderRadioPage(page, result);
        if (currRadioUserInfo != null)
            hallPage.related(currRadioUserInfo, item -> details.getUserRadios(item, page, limit), show);
        else if (currRadioArtistInfo != null)
            hallPage.related(currRadioArtistInfo, item -> details.getArtistRadios(item, page, limit), show);
        else if (currRadioRadioInfo != null)
            hallPage.related(currRadioRadioInfo, item -> details.getSimilarRadios(item), show);
        else if (currRadioMusicInfo != null)
            hallPage.related(currRadioMusicInfo, item -> details.getRadioInfo(item.getSource(), item.getAlbumId()), show);
        else if (currRecRadioMusicInfo != null)
            hallPage.related(currRecRadioMusicInfo, item -> recommendations.getRecRadios(item), show);
        else if (StringUtil.notEmpty(netRadioCurrKeyword))
            loadRadioPage(netRadioCurrKeyword, page);
    }

    // 获取电台内歌曲并显示在在线歌曲列表
    private void getMusicInRadioGoPage(int page) {
        radioListBox.goToPage(page);
    }

    // 初始化电台工具栏
    private void initNetRadioToolBar() {
        // 后退按钮事件
        netRadioBackwardButton.addActionListener(e -> {
            int lastComponentIndex = netRadioLeftBox.getComponentCount() - 1;
            Component c = netRadioLeftBox.getComponent(lastComponentIndex);
            if (c != netRadioScrollPane && c != emptyHintPanel) {
                netMusicListForRadioModel.clear();
                // 从在线音乐列表切换回用户列表
                netRadioPlayAllButton.setVisible(false);
                netRadioLeftBox.remove(radioListBox);
                netRadioLeftBox.add(netRadioCountPanel);
                netRadioLeftBox.add(netRadioScrollPane);
                // 添加回工具栏的搜索/标题
                netRadioToolBar.removeAll();
                if (currRadioUserInfo == null
                        && currRadioMusicInfo == null
                        && currRecRadioMusicInfo == null
                        && currRadioArtistInfo == null
                        && currRadioRadioInfo == null) {
                    // 删除标题标签
                    netRadioSourceComboBox.setVisible(true);
                    netRadioSortTypeComboBox.setVisible(false);
                } else {
                    netRadioToolBar.add(CustomBox.createHorizontalGlue());
                    netRadioToolBar.add(netRadioTitleLabel);
                    netRadioToolBar.add(CustomBox.createHorizontalGlue());
                }
                // 更新用户歌曲数量显示
//                netCurrRadioLabel.setText("");
                netRadioCountLabel.setFormattedText("paginationMsg", netRadioCurrPage, netRadioMaxPage);
//                netRadioBackwardButton.setEnabled(false);
            }
            // 后退到关键词面板
            else {
                // 删除标题标签
                netRadioToolBar.removeAll();
                clearRequestForRadio();

                netRadioListModel.clear();
                netRadioCountPanel.setVisible(false);
                netRadioLeftBox.remove(emptyHintPanel);
                netRadioLeftBox.remove(netRadioScrollPane);
                netRadioLeftBox.add(netRadioKeywordsPanelScrollPane);
                netRadioBackwardButton.setEnabled(false);
            }
            // 切换后一定要刷新！
            netRadioLeftBox.repaint();
        });
        // 搜索电台按钮事件

        // 播放全部
        netRadioPlayAllButton.addActionListener(e -> netRadioPlayAllMenuItem.doClick());
        // 刷新按钮事件
        netRadioRefreshButton.addActionListener(e -> {
            Component lc = netRadioLeftBox.getComponent(netRadioLeftBox.getComponentCount() - 1);
            // 当前显示的是电台列表，刷新电台
            if (lc == netRadioScrollPane || lc == emptyHintPanel) {
                searchRadioGoPage(netRadioCurrPage);
            }
            // 当前显示的是某电台的歌曲，刷新歌曲
            else {
                getMusicInRadioGoPage(netMusicInRadioCurrPage);
            }
        });

        // 按钮被禁止的图标
        netRadioBackwardButton.setEnabled(false);
        netRadioSortTypeComboBox.setVisible(false);
        netRadioPlayAllButton.setVisible(false);
        // 按钮大小限制
        HDDimension d = new HDDimension(30, 30);
        netRadioRefreshButton.setPreferredSize(d);
        // 帮助提示
        netRadioBackwardButton.setToolTipText(I18n.getText("backwardTip"));
        netRadioPlayAllButton.setToolTipText(I18n.getText("playAllTip"));
        netRadioRefreshButton.setToolTipText(I18n.getText("refreshTip"));

        netRadioPlayAllButton.setIconTextGap(ScaleUtil.scale(5));

        // 透明度
        netRadioCountLabel.setOpacity(0.5f);

        netRadioLeftBox.add(netRadioToolBar);

        for (String name : NetResourceSource.NAMES) netRadioSourceComboBox.addItem(name);
        netRadioSourceComboBox.addItemListener(e -> {
            // 避免事件被处理 2 次！
            if (e.getStateChange() != ItemEvent.SELECTED) return;
            if (getSelectedTab() == TabIndex.NET_RADIO) submitMusicHallSearch();
        });

        netRadioSortTypeComboBox.addItem(I18n.getText("ascend"));
        netRadioSortTypeComboBox.addItem(I18n.getText("descend"));
        // 电台排序类型切换事件
        netRadioSortTypeComboBox.addItemListener(e -> {
            // 避免事件被处理 2 次！
            if (e.getStateChange() != ItemEvent.SELECTED) return;
            netMusicInRadioCurrPage = 1;
            netRadioRefreshButton.doClick();
        });

        // 电台数量和当前歌曲标签
        netRadioCountPanel.add(netRadioSourceComboBox);
        netRadioCountPanel.add(netRadioSortTypeComboBox);
        netRadioCountPanel.add(netRadioPlayAllButton);
        netRadioPages.install(THIS, netRadioCountPanel, netRadioCountLabel, netRadioRefreshButton, () -> isCatalogList(netRadioLeftBox, netRadioScrollPane)
                ? new PageControls.Page(netRadioCurrPage, netRadioMaxPage, this::searchRadioGoPage)
                : new PageControls.Page(netMusicInRadioCurrPage, netMusicInRadioMaxPage, this::getMusicInRadioGoPage));
        netRadioCountPanel.setMaximumSize(new HDDimension(Integer.MAX_VALUE, 30));
        netRadioCountPanel.setVisible(false);
        netRadioLeftBox.add(netRadioCountPanel);
    }

    // 初始化在线电台列表
    private void initNetRadioList() {
        netRadioList.setHorizontalCardLayout();
        netRadioList.setModel(netRadioListModel);
        // 打开电台
        Runnable openRadioAction = () -> {
            NetRadioInfo radioInfo = netRadioList.getSelectedValue();
            if (radioInfo == null) return;
            checkDescriptionCollectionStatus(radioDescriptionCollectionButton, radioInfo);
            openResourcePage(radioListBox, radioInfo, netRadioList, netMusicListForRadioModel,
                    netRadioSortTypeComboBox::getSelectedIndex, netRadioCountPanel, (number, pages) -> {
                        netMusicInRadioCurrPage = number;
                        netMusicInRadioMaxPage = pages;
                        netRadioCountLabel.setFormattedText("paginationMsg", number, pages);
                    }, () -> {
                        netRadioLeftBox.remove(netRadioScrollPane);
                        netRadioLeftBox.add(radioListBox);
                        netRadioToolBar.remove(netRadioTitleLabel);
                        netRadioToolBar.add(CustomBox.createHorizontalGlue());
                        netRadioBackwardButton.setEnabled(true);
                        netRadioSourceComboBox.setVisible(false);
                        netRadioSortTypeComboBox.setVisible(radioInfo.fromXM());
                        netRadioPlayAllButton.setVisible(true);
                        netRadioLeftBox.revalidate();
                        netRadioLeftBox.repaint();
                    });
        };
        netRadioList.on(ListAction.PLAY, openRadioAction);
        netRadioList.on(ListAction.FAVORITE, () -> toggleCardFavorite(netRadioList.getSelectedValue()));
        netRadioList.on(ListAction.PLAY_ALL, () -> netRadioPlayAllMenuItem.doClick(0));
        netRadioList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseReleased(MouseEvent e) {
                // 鼠标左键双击打开电台
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
                    openRadioAction.run();
                }
                // 右键弹出菜单
                else if (SwingUtilities.isRightMouseButton(e)) {
                    if (netRadioList.getModel().getSize() != 0) {
                        // 得到鼠标光标所在的选项并选中
                        int index = netRadioList.indexAt(e.getPoint());
                        if (index == -1) return;
                        if (!netRadioList.isSelectedIndex(index)) netRadioList.setSelectedIndex(index);
                        if (hasBeenCollected(netRadioList.getSelectedValue())) {
                            netRadioCollectMenuItem.setIcon(ThemeIcon.dye(cancelCollectionMenuItemIcon, ThemeManager.target().icon));
                            netRadioCollectMenuItem.setText(I18n.getText("collectedMenuItem"));
                        } else {
                            netRadioCollectMenuItem.setIcon(ThemeIcon.dye(collectMenuItemIcon, ThemeManager.target().icon));
                            netRadioCollectMenuItem.setText(I18n.getText("collectMenuItem"));
                        }

                        netRadioPopupMenu.show(netRadioList, e.getX(), e.getY());
                    }
                }
            }
        });
        // 打开电台
        netRadioOpenMenuItem.addActionListener(e -> {
            int index = getSelectedTab();
            if (index == TabIndex.NET_RADIO) openRadioAction.run();
            else if (index == TabIndex.PERSONAL) openCollectionItemAction.run();
            else openRecommendItemAction.run();
        });
        // 播放全部
        netRadioPlayAllMenuItem.addActionListener(e -> {
            NetRadioInfo radioInfo;
            int selectedIndex = getSelectedTab();
            if (selectedIndex == TabIndex.NET_RADIO) radioInfo = netRadioList.getSelectedValue();
            else if (selectedIndex == TabIndex.PERSONAL)
                radioInfo = (NetRadioInfo) collectionActionResource();
            else radioInfo = (NetRadioInfo) itemRecommendList.getSelectedValue();
            loadingAndRun(() -> {
                CommonResult<NetMusicInfo> result = details.getMusicInfoInRadio(
                        radioInfo, netRadioSortTypeComboBox.getSelectedIndex(), 1, radioInfo.hasTrackCount() ? radioInfo.getTrackCount() : 10000);
                List<NetMusicInfo> musicInfos = result.data;
                if (musicInfos.isEmpty()) {
                    new TipDialog(THIS, I18n.getText("noMusicMsg")).showDialog();
                    return;
                }
                playQueue.setModel(emptyListModel);
                playQueueModel.clear();
                musicInfos.forEach(musicInfo -> {
                    updateCollection(musicInfo);
                    playQueueModel.addElement(musicInfo);
                });
                playQueue.setModel(playQueueModel);
                playQueue.setSelectedIndex(0);
                requestPlayback(playQueue, true);
            });
        });
        // 收藏电台
        netRadioCollectMenuItem.addActionListener(e -> {
            int index = getSelectedTab();
            CustomList<? extends NetResource> list;
            if (index == TabIndex.NET_RADIO) list = netRadioList;
            else if (index == TabIndex.PERSONAL) list = collectionList;
            else list = itemRecommendList;
            toggleFavorites(list.getSelectedValuesList());
        });
        // 查看评论
        netRadioCommentMenuItem.addActionListener(e -> {
            NetRadioInfo radioInfo;
            int selectedIndex = getSelectedTab();
            if (selectedIndex == TabIndex.NET_RADIO) radioInfo = netRadioList.getSelectedValue();
            else if (selectedIndex == TabIndex.PERSONAL)
                radioInfo = (NetRadioInfo) collectionList.getSelectedValue();
            else radioInfo = (NetRadioInfo) itemRecommendList.getSelectedValue();
            getComments(radioInfo, true);
        });
        // 查看主播
        netRadioDjMenuItem.addActionListener(e -> {
            NetRadioInfo radioInfo;
            int selectedIndex = getSelectedTab();
            if (selectedIndex == TabIndex.NET_RADIO) radioInfo = netRadioList.getSelectedValue();
            else if (selectedIndex == TabIndex.PERSONAL)
                radioInfo = (NetRadioInfo) collectionList.getSelectedValue();
            else radioInfo = (NetRadioInfo) itemRecommendList.getSelectedValue();
            loadingAndRun(() -> {
                try {
                    clearRequestForUser();
                    // 获取电台主播
                    currUserRadioInfo = radioInfo;
                    CommonResult<NetUserInfo> result = details.getUserInfo(radioInfo.getSource(), radioInfo.getDjId());
                    List<NetUserInfo> userInfos = result.data;
                    netUserCurrPage = netUserMaxPage = 1;
                    // 标题
                    netUserTitleLabel.setLocalizedHtml(radioInfo.getName(), I18n.getText("djSuffix"));
                    netUserToolBar.removeAll();
                    netUserToolBar.add(CustomBox.createHorizontalGlue());
                    netUserToolBar.add(netUserTitleLabel);
                    netUserToolBar.add(CustomBox.createHorizontalGlue());
                    // 更新数量显示
                    netUserCountLabel.setFormattedText("paginationMsg", netUserCurrPage, netUserMaxPage);
                    netUserCountPanel.add(netUserCountLabel, netUserCountPanel.getComponentIndex(netUserCountLabel));
                    netUserLeftBox.add(netUserCountPanel);
                    netUserSourceComboBox.setVisible(false);
                    netUserPlayAllButton.setVisible(false);
                    netUserRecordTypeComboBox.setVisible(false);
                    netUserCountPanel.setVisible(true);
                    // 添加数据建议在更新数量显示之后，不然有时候会出现显示不出来的情况！
                    netUserList.setModel(emptyListModel);
                    netUserListModel.clear();
                    userInfos.forEach(userInfo -> {
                        updateCollection(userInfo);
                        // 设置图片加载后重绘的事件
                        userInfo.setInvokeLater(() -> {
                            updateRenderer(netUserList);
                            updateRenderer(collectionList);
                            netUserList.repaint();
                            collectionList.repaint();
                        });
                        netUserListModel.addElement(userInfo);
                    });
                    netUserList.setModel(netUserListModel);
                    netUserBackwardButton.setEnabled(true);
                    netUserLeftBox.remove(netUserKeywordsPanelScrollPane);
                    if (netUserListModel.isEmpty()) {
                        netUserLeftBox.remove(netUserScrollPane);
                        netUserLeftBox.add(emptyHintPanel);
                    } else {
                        netUserLeftBox.remove(emptyHintPanel);
                        netUserLeftBox.add(netUserScrollPane);
                    }
                    netUserScrollPane.setVBarValue(0);
                    selectMusicHallDetail(TabIndex.NET_USER);
                } catch (Exception exception) {
                    UiErrors.handleResourceException(exception, THIS);
                }
            });
        });
        // 查看订阅者
        netRadioSubscriberMenuItem.addActionListener(e -> {
            NetRadioInfo radioInfo;
            int selectedIndex = getSelectedTab();
            if (selectedIndex == TabIndex.NET_RADIO) radioInfo = netRadioList.getSelectedValue();
            else if (selectedIndex == TabIndex.PERSONAL)
                radioInfo = (NetRadioInfo) collectionList.getSelectedValue();
            else radioInfo = (NetRadioInfo) itemRecommendList.getSelectedValue();
            loadingAndRun(() -> {
                try {
                    clearRequestForUser();
                    // 获取电台订阅者
                    CommonResult<NetUserInfo> result = details.getRadioSubscribers(currSubscriberRadioInfo = radioInfo, netUserCurrPage = 1, limit);
                    List<NetUserInfo> userInfos = result.data;
                    Integer total = result.total;
                    netUserMaxPage = PageUtil.totalPageAtLeastOne(total, limit);
                    // 标题
                    netUserTitleLabel.setLocalizedHtml(radioInfo.getName(), I18n.getText("subscriberSuffix"));
                    netUserToolBar.removeAll();
                    netUserToolBar.add(CustomBox.createHorizontalGlue());
                    netUserToolBar.add(netUserTitleLabel);
                    netUserToolBar.add(CustomBox.createHorizontalGlue());
                    // 更新数量显示
                    netUserCountLabel.setFormattedText("paginationMsg", netUserCurrPage, netUserMaxPage);
                    netUserCountPanel.add(netUserCountLabel, netUserCountPanel.getComponentIndex(netUserCountLabel));
                    netUserLeftBox.add(netUserCountPanel);
                    netUserSourceComboBox.setVisible(false);
                    netUserPlayAllButton.setVisible(false);
                    netUserRecordTypeComboBox.setVisible(false);
                    netUserCountPanel.setVisible(true);
                    // 添加数据建议在更新数量显示之后，不然有时候会出现显示不出来的情况！
                    netUserList.setModel(emptyListModel);
                    netUserListModel.clear();
                    userInfos.forEach(userInfo -> {
                        updateCollection(userInfo);
                        // 设置图片加载后重绘的事件
                        userInfo.setInvokeLater(() -> {
                            updateRenderer(netUserList);
                            updateRenderer(collectionList);
                            netUserList.repaint();
                            collectionList.repaint();
                        });
                        netUserListModel.addElement(userInfo);
                    });
                    netUserList.setModel(netUserListModel);
                    netUserBackwardButton.setEnabled(true);
                    netUserLeftBox.remove(netUserKeywordsPanelScrollPane);
                    if (netUserListModel.isEmpty()) {
                        netUserLeftBox.remove(netUserScrollPane);
                        netUserLeftBox.add(emptyHintPanel);
                    } else {
                        netUserLeftBox.remove(emptyHintPanel);
                        netUserLeftBox.add(netUserScrollPane);
                    }
                    netUserScrollPane.setVBarValue(0);
                    selectMusicHallDetail(TabIndex.NET_USER);
                } catch (Exception exception) {
                    UiErrors.handleResourceException(exception, THIS);
                }
            });
        });
        // 查看相似电台
        netRadioSimilarMenuItem.addActionListener(e -> {
            NetRadioInfo radioInfo;
            int selectedIndex = getSelectedTab();
            if (selectedIndex == TabIndex.NET_RADIO) radioInfo = netRadioList.getSelectedValue();
            else if (selectedIndex == TabIndex.PERSONAL)
                radioInfo = (NetRadioInfo) collectionList.getSelectedValue();
            else radioInfo = (NetRadioInfo) itemRecommendList.getSelectedValue();
            loadingAndRun(() -> {
                try {
                    clearRequestForRadio();
                    // 搜索用户电台
                    CommonResult<NetRadioInfo> result = details.getSimilarRadios(currRadioRadioInfo = radioInfo);
                    List<NetRadioInfo> radioInfos = result.data;
                    Integer total = result.total;
                    netRadioCurrPage = netRadioMaxPage = 1;
                    // 标题
                    netRadioTitleLabel.setLocalizedHtml(radioInfo.getName(), I18n.getText("similarRadioSuffix"));
                    netRadioToolBar.removeAll();
                    netRadioToolBar.add(CustomBox.createHorizontalGlue());
                    netRadioToolBar.add(netRadioTitleLabel);
                    netRadioToolBar.add(CustomBox.createHorizontalGlue());
                    // 更新数量显示
                    netRadioCountLabel.setFormattedText("paginationMsg", netRadioCurrPage, netRadioMaxPage);
                    netRadioCountPanel.add(netRadioCountLabel, netRadioCountPanel.getComponentIndex(netRadioCountLabel));
                    netRadioLeftBox.add(netRadioCountPanel);
                    netRadioSourceComboBox.setVisible(false);
                    netRadioSortTypeComboBox.setVisible(false);
                    netRadioPlayAllButton.setVisible(false);
                    netRadioCountPanel.setVisible(true);
                    // 添加数据建议在更新数量显示之后，不然有时候会出现显示不出来的情况！
                    netRadioList.setModel(emptyListModel);
                    netRadioListModel.clear();
                    radioInfos.forEach(info -> {
                        updateCollection(info);
                        // 设置图片加载后重绘的事件
                        info.setInvokeLater(() -> {
                            updateRenderer(netRadioList);
                            updateRenderer(collectionList);
                            netRadioList.repaint();
                            collectionList.repaint();
                        });
                        netRadioListModel.addElement(info);
                    });
                    netRadioList.setModel(netRadioListModel);
                    netRadioBackwardButton.setEnabled(true);
                    netRadioLeftBox.remove(netRadioKeywordsPanelScrollPane);
                    if (netRadioListModel.isEmpty()) {
                        netRadioLeftBox.remove(netRadioScrollPane);
                        netRadioLeftBox.add(emptyHintPanel);
                    } else {
                        netRadioLeftBox.remove(emptyHintPanel);
                        netRadioLeftBox.add(netRadioScrollPane);
                    }
                    netRadioScrollPane.setVBarValue(0);
                    selectMusicHallDetail(TabIndex.NET_RADIO);
                } catch (Exception exception) {
                    UiErrors.handleResourceException(exception, THIS);
                }
            });
        });
        // 查看演职员/CV
        netRadioArtistsMenuItem.addActionListener(e -> {
            NetRadioInfo radioInfo;
            int selectedIndex = getSelectedTab();
            if (selectedIndex == TabIndex.NET_RADIO) radioInfo = netRadioList.getSelectedValue();
            else if (selectedIndex == TabIndex.PERSONAL)
                radioInfo = (NetRadioInfo) collectionList.getSelectedValue();
            else radioInfo = (NetRadioInfo) itemRecommendList.getSelectedValue();
            loadingAndRun(() -> {
                try {
                    clearRequestForArtist();
                    // 搜索演职员
                    CommonResult<NetArtistInfo> result = details.getRadioArtists(currArtistRadioInfo = radioInfo);
                    List<NetArtistInfo> artistInfos = result.data;
                    netArtistCurrPage = netArtistMaxPage = 1;
                    // 标题
                    netArtistTitleLabel.setLocalizedHtml(radioInfo.getName(), I18n.getText("castSuffix"));
                    netArtistToolBar.removeAll();
                    netArtistToolBar.add(CustomBox.createHorizontalGlue());
                    netArtistToolBar.add(netArtistTitleLabel);
                    netArtistToolBar.add(CustomBox.createHorizontalGlue());
                    // 更新数量显示
                    netArtistCountLabel.setFormattedText("paginationMsg", netArtistCurrPage, netArtistMaxPage);
                    netArtistCountPanel.add(netArtistCountLabel, netArtistCountPanel.getComponentIndex(netArtistCountLabel));
                    netArtistLeftBox.add(netArtistCountPanel);
                    netArtistSourceComboBox.setVisible(false);
                    netArtistPlayAllButton.setVisible(false);
                    netArtistCountPanel.setVisible(true);
                    // 添加数据建议在更新数量显示之后，不然有时候会出现显示不出来的情况！
                    netArtistList.setModel(emptyListModel);
                    netArtistListModel.clear();
                    artistInfos.forEach(artistInfo -> {
                        updateCollection(artistInfo);
                        // 设置图片加载后重绘的事件
                        artistInfo.setInvokeLater(() -> {
                            updateRenderer(netArtistList);
                            updateRenderer(collectionList);
                            netArtistList.repaint();
                            collectionList.repaint();
                        });
                        netArtistListModel.addElement(artistInfo);
                    });
                    netArtistList.setModel(netArtistListModel);
                    netArtistBackwardButton.setEnabled(true);
                    netArtistLeftBox.remove(netArtistKeywordsPanelScrollPane);
                    if (netArtistListModel.isEmpty()) {
                        netArtistLeftBox.remove(netArtistScrollPane);
                        netArtistLeftBox.add(emptyHintPanel);
                    } else {
                        netArtistLeftBox.remove(emptyHintPanel);
                        netArtistLeftBox.add(netArtistScrollPane);
                    }
                    netArtistScrollPane.setVBarValue(0);
                    selectMusicHallDetail(TabIndex.NET_ARTIST);
                } catch (Exception exception) {
                    UiErrors.handleResourceException(exception, THIS);
                }
            });
        });
        // 查看电台照片
        netRadioPhotosMenuItem.addActionListener(e -> {
            NetRadioInfo radioInfo;
            int selectedIndex = getSelectedTab();
            if (selectedIndex == TabIndex.NET_RADIO) radioInfo = netRadioList.getSelectedValue();
            else if (selectedIndex == TabIndex.PERSONAL)
                radioInfo = (NetRadioInfo) collectionList.getSelectedValue();
            else radioInfo = (NetRadioInfo) itemRecommendList.getSelectedValue();
            try {
                imageViewDialog = new ImageViewDialog(THIS, radioInfo.isGame() ? 24 : 30) {
                    @Override
                    public CommonResult<String> requestImgUrls(int pn, int limit, String cursor) {
                        return details.getRadioImgUrls(radioInfo, pn);
                    }

                    @Override
                    public void requestFailed() {
                        new TipDialog(THIS, I18n.getText("noImgMsg")).showDialog();
                    }
                };
                imageViewDialog.showDialog();
                imageViewDialog = null;
            } catch (Exception exception) {
                UiErrors.handleResourceException(exception, THIS);
            }
        });
        // 查看电台海报
        netRadioPostersMenuItem.addActionListener(e -> {
            NetRadioInfo radioInfo;
            int selectedIndex = getSelectedTab();
            if (selectedIndex == TabIndex.NET_RADIO) radioInfo = netRadioList.getSelectedValue();
            else if (selectedIndex == TabIndex.PERSONAL)
                radioInfo = (NetRadioInfo) collectionList.getSelectedValue();
            else radioInfo = (NetRadioInfo) itemRecommendList.getSelectedValue();
            try {
                imageViewDialog = new ImageViewDialog(THIS, 30) {
                    @Override
                    public CommonResult<String> requestImgUrls(int pn, int limit, String cursor) {
                        return details.getRadioPosterUrls(radioInfo, pn);
                    }

                    @Override
                    public void requestFailed() {
                        new TipDialog(THIS, I18n.getText("noImgMsg")).showDialog();
                    }
                };
                imageViewDialog.showDialog();
                imageViewDialog = null;
            } catch (Exception exception) {
                UiErrors.handleResourceException(exception, THIS);
            }
        });
        // 复制名称
        netRadioCopyNameMenuItem.addActionListener(e -> {
            NetResource resource;
            int selectedIndex = getSelectedTab();
            if (selectedIndex == TabIndex.NET_RADIO) resource = netRadioList.getSelectedValue();
            else if (selectedIndex == TabIndex.PERSONAL) resource = collectionList.getSelectedValue();
            else resource = itemRecommendList.getSelectedValue();
            copyToClipboard(((NetRadioInfo) resource).toSimpleString());
        });
        // 电台列表右键菜单项
        netRadioPopupMenu.add(netRadioOpenMenuItem);
        netRadioPopupMenu.add(netRadioPlayAllMenuItem);
        netRadioPopupMenu.addSeparator();
        netRadioPopupMenu.add(netRadioCollectMenuItem);
        netRadioPopupMenu.add(netRadioCommentMenuItem);
        netRadioPopupMenu.addSeparator();
        netRadioPopupMenu.add(netRadioDjMenuItem);
        netRadioPopupMenu.add(netRadioSubscriberMenuItem);
        netRadioPopupMenu.add(netRadioSimilarMenuItem);
        netRadioPopupMenu.addSeparator();
        netRadioPopupMenu.add(netRadioArtistsMenuItem);
        netRadioPopupMenu.add(netRadioPhotosMenuItem);
        netRadioPopupMenu.add(netRadioPostersMenuItem);
        netRadioPopupMenu.addSeparator();
        netRadioPopupMenu.add(netRadioCopyNameMenuItem);

        // 搜索历史面板
        // 清空搜索历史按钮
        netRadioClearHistorySearchButton.addActionListener(e -> netRadioHistorySearchInnerPanel2.removeAll());
        netRadioClearHistorySearchButton.setPreferredSize(new HDDimension(30, 30));
        netRadioClearHistorySearchButton.setToolTipText(I18n.getText("clearHistorySearchTip"));

        netRadioHistorySearchLabel.setFont(Fonts.NORMAL_TITLE2);

        netRadioHistorySearchInnerPanel1.setVisible(false);
        netRadioHistorySearchInnerPanel1.add(netRadioHistorySearchLabel);
        netRadioHistorySearchInnerPanel1.add(netRadioClearHistorySearchButton);
        netRadioHistorySearchInnerPanel1.setBorder(new HDEmptyBorder(0, 20, 0, 20));
        netRadioHistorySearchInnerPanel2.setBorder(new HDEmptyBorder(0, 20, 0, 20));
        netRadioHistorySearchInnerPanel2.addContainerListener(new ContainerAdapter() {
            @Override
            public void componentAdded(ContainerEvent e) {
                netRadioHistorySearchInnerPanel1.setVisible(true);
            }

            @Override
            public void componentRemoved(ContainerEvent e) {
                if (netRadioHistorySearchInnerPanel2.getComponentCount() == 0)
                    netRadioHistorySearchInnerPanel1.setVisible(false);
            }
        });

        // 关键词面板
        netRadioKeywordsPanel.addSection(netRadioHistorySearchPanel, netRadioHistorySearchInnerPanel1,
                netRadioHistorySearchInnerPanel2);
        netRadioKeywordsPanelScrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);

        // 电台最佳大小
        netRadioScrollPane.setPreferredSize(new HDDimension(200, 600));
        netRadioLeftBox.add(netRadioScrollPane);
    }

    // 搜索 MV 跳页事件
    private void searchMvGoPage(int page) {
        int sort = netMvSortTypeComboBox.getSelectedIndex();
        String cursor = page == 1 ? "" : mvCursor;
        Consumer<CommonResult<NetMvInfo>> show = result -> renderMvPage(page, result);
        if (currMvArtistInfo != null)
            hallPage.related(currMvArtistInfo, item -> details.getMvInfoInArtist(item, page, limit), show);
        else if (currMvMusicInfo != null)
            hallPage.related(currMvMusicInfo, item -> details.getRelatedMvs(item, page, limit), show);
        else if (currMvMvInfo != null)
            hallPage.related(currMvMvInfo, item -> details.getSimilarMvs(item), show);
        else if (currEpisodesMvInfo != null)
            hallPage.related(currEpisodesMvInfo, item -> details.getVideoEpisodes(item, page, limit), show);
        else if (currMvUserInfo != null)
            hallPage.related(currMvUserInfo, item -> details.getUserVideos(item, sort, page, limit, cursor), show);
        else if (StringUtil.notEmpty(netMvCurrKeyword))
            loadMvPage(netMvCurrKeyword, page, cursor);
    }

    // 初始化 MV 工具栏
    private void initNetMvToolBar() {
        // 返回关键词面板事件
        netMvBackwardButton.addActionListener(e -> {
            // 删除标题标签
            netMvToolBar.removeAll();
            clearRequestForMv();

            netMvListModel.clear();
            netMvCountPanel.setVisible(false);
            netMvLeftBox.remove(emptyHintPanel);
            netMvLeftBox.remove(netMvScrollPane);
            netMvLeftBox.add(netMvKeywordsPanelScrollPane);
            netMvBackwardButton.setEnabled(false);
            netMvLeftBox.repaint();
        });
        // 搜索 MV 按钮事件

        netMvSortTypeComboBox.addItem(I18n.getText("latest"));
        netMvSortTypeComboBox.addItem(I18n.getText("mostPlayed"));
        netMvSortTypeComboBox.addItem(I18n.getText("mostCollected"));
        // MV 排序类型切换事件
        netMvSortTypeComboBox.addItemListener(e -> {
            // 避免事件被处理 2 次！
            if (e.getStateChange() != ItemEvent.SELECTED) return;
            netMvCurrPage = 1;
            netMvRefreshButton.doClick();
        });
        // 刷新按钮事件
        netMvRefreshButton.addActionListener(e -> {
            searchMvGoPage(netMvCurrPage);
        });

        // 按钮大小限制
        HDDimension d = new HDDimension(30, 30);
        netMvRefreshButton.setPreferredSize(d);
        // 不可见
        netMvSortTypeComboBox.setVisible(false);
        // 帮助提示
        netMvBackwardButton.setToolTipText(I18n.getText("showKeywordPanelTip"));
        netMvRefreshButton.setToolTipText(I18n.getText("refreshTip"));
        // 透明度
        netMvCountLabel.setOpacity(0.5f);
        // 回到关键词面板起始不可用
        netMvBackwardButton.setEnabled(false);

        netMvLeftBox.add(netMvToolBar);

        for (String name : NetResourceSource.NAMES) netMvSourceComboBox.addItem(name);
        netMvSourceComboBox.addItemListener(e -> {
            // 避免事件被处理 2 次！
            if (e.getStateChange() != ItemEvent.SELECTED) return;
            if (getSelectedTab() == TabIndex.NET_MV) submitMusicHallSearch();
        });

        //  MV 数量和当前歌曲标签
        netMvCountPanel.add(netMvSourceComboBox);
        netMvCountPanel.add(netMvSortTypeComboBox);
        netMvPages.install(THIS, netMvCountPanel, netMvCountLabel, netMvRefreshButton, () ->
                new PageControls.Page(netMvCurrPage, netMvMaxPage, this::searchMvGoPage));
        netMvCountPanel.setMaximumSize(new HDDimension(Integer.MAX_VALUE, 30));
        netMvCountPanel.setVisible(false);
        netMvLeftBox.add(netMvCountPanel);
    }

    // 初始化在线 MV 列表
    private void initNetMvList() {
        netMvList.setHorizontalCardLayout();
        netMvList.setModel(netMvListModel);
        // 打开 MV
        Runnable playMvAction = () -> {
            try {
                playMv(MvCompSourceType.MV_LIST);
            } catch (Exception exception) {
                UiErrors.handleResourceException(exception, THIS);
            }
        };
        netMvList.on(ListAction.PLAY, playMvAction);
        netMvList.on(ListAction.FAVORITE, () -> toggleCardFavorite(netMvList.getSelectedValue()));
        netMvList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseReleased(MouseEvent e) {
                // 鼠标左键双击打开 MV
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
                    playMvAction.run();
                }
                // 右键弹出菜单
                else if (SwingUtilities.isRightMouseButton(e)) {
                    if (netMvList.getModel().getSize() != 0) {
                        // 得到鼠标光标所在的选项并选中
                        int index = netMvList.indexAt(e.getPoint());
                        if (index == -1) return;
                        if (!netMvList.isSelectedIndex(index)) netMvList.setSelectedIndex(index);
                        if (hasBeenCollected(netMvList.getSelectedValue())) {
                            netMvCollectMenuItem.setIcon(ThemeIcon.dye(cancelCollectionMenuItemIcon, ThemeManager.target().icon));
                            netMvCollectMenuItem.setText(I18n.getText("collectedMenuItem"));
                        } else {
                            netMvCollectMenuItem.setIcon(ThemeIcon.dye(collectMenuItemIcon, ThemeManager.target().icon));
                            netMvCollectMenuItem.setText(I18n.getText("collectMenuItem"));
                        }

                        netMvPopupMenu.show(netMvList, e.getX(), e.getY());
                    }
                }
            }
        });
        // 播放 MV
        netMvPlayMenuItem.addActionListener(e -> {
            int index = getSelectedTab();
            if (index == TabIndex.NET_MV) playMvAction.run();
            else if (index == TabIndex.PERSONAL) openCollectionItemAction.run();
            else openRecommendItemAction.run();
        });
        // 收藏 MV
        netMvCollectMenuItem.addActionListener(e -> {
            int index = getSelectedTab();
            CustomList<? extends NetResource> list;
            if (index == TabIndex.NET_MV) list = netMvList;
            else if (index == TabIndex.PERSONAL) list = collectionList;
            else list = itemRecommendList;
            toggleFavorites(list.getSelectedValuesList());
        });
        // 下载 MV
        netMvDownloadMenuItem.addActionListener(e -> {
            int selectedIndex = getSelectedTab();
            if (selectedIndex == TabIndex.NET_MV) multiDownloadMv(netMvList.getSelectedValuesList(), false);
            else if (selectedIndex == TabIndex.PERSONAL) multiDownloadMv(collectionList.getSelectedValuesList(), false);
            else multiDownloadMv(itemRecommendList.getSelectedValuesList(), false);
        });
        // 查看评论
        netMvCommentMenuItem.addActionListener(e -> {
            NetMvInfo mvInfo;
            int selectedIndex = getSelectedTab();
            if (selectedIndex == TabIndex.NET_MV) mvInfo = netMvList.getSelectedValue();
            else if (selectedIndex == TabIndex.PERSONAL) mvInfo = (NetMvInfo) collectionList.getSelectedValue();
            else mvInfo = (NetMvInfo) itemRecommendList.getSelectedValue();
            getComments(mvInfo, true);
        });
        // 查看相似 MV
        netMvSimilarMvMenuItem.addActionListener(e -> {
            NetMvInfo mvInfo;
            int selectedIndex = getSelectedTab();
            if (selectedIndex == TabIndex.NET_MV) mvInfo = netMvList.getSelectedValue();
            else if (selectedIndex == TabIndex.PERSONAL)
                mvInfo = (NetMvInfo) collectionList.getSelectedValue();
            else mvInfo = (NetMvInfo) itemRecommendList.getSelectedValue();
            loadingAndRun(() -> {
                try {
                    clearRequestForMv();
                    // 获取相似 MV
                    CommonResult<NetMvInfo> result = details.getSimilarMvs(currMvMvInfo = mvInfo);
                    List<NetMvInfo> mvInfos = result.data;
                    netMvCurrPage = netMvMaxPage = 1;
                    // 标题
                    netMvTitleLabel.setLocalizedHtml(mvInfo.toSimpleString(), I18n.getText("similarMvSuffix"));
                    netMvToolBar.removeAll();
                    netMvToolBar.add(CustomBox.createHorizontalGlue());
                    netMvToolBar.add(netMvTitleLabel);
                    netMvToolBar.add(CustomBox.createHorizontalGlue());
                    // 更新数量显示
                    netMvCountLabel.setFormattedText("paginationMsg", netMvCurrPage, netMvMaxPage);
                    netMvCountPanel.add(netMvCountLabel, netMvCountPanel.getComponentIndex(netMvCountLabel));
                    netMvLeftBox.add(netMvCountPanel);
                    netMvCountPanel.setVisible(true);
                    netMvSourceComboBox.setVisible(false);
                    netMvSortTypeComboBox.setVisible(false);
                    // 添加数据建议在更新数量显示之后，不然有时候会出现显示不出来的情况！
                    netMvList.setModel(emptyListModel);
                    netMvListModel.clear();
                    mvInfos.forEach(info -> {
                        updateCollection(info);
                        // 设置图片加载后重绘的事件
                        info.setInvokeLater(() -> {
                            updateRenderer(netMvList);
                            updateRenderer(collectionList);
                            netMvList.repaint();
                            collectionList.repaint();
                        });
                        netMvListModel.addElement(info);
                    });
                    netMvList.setModel(netMvListModel);
                    netMvBackwardButton.setEnabled(true);
                    netMvLeftBox.remove(netMvKeywordsPanelScrollPane);
                    if (netMvListModel.isEmpty()) {
                        netMvLeftBox.remove(netMvScrollPane);
                        netMvLeftBox.add(emptyHintPanel);
                    } else {
                        netMvLeftBox.remove(emptyHintPanel);
                        netMvLeftBox.add(netMvScrollPane);
                    }
                    netMvScrollPane.setVBarValue(0);
                    selectMusicHallDetail(TabIndex.NET_MV);
                } catch (Exception exception) {
                    UiErrors.handleResourceException(exception, THIS);
                }
            });
        });
        // 查看视频分集
        netMvVideoEpisodeMenuItem.addActionListener(e -> {
            NetMvInfo mvInfo;
            int selectedIndex = getSelectedTab();
            if (selectedIndex == TabIndex.NET_MV) mvInfo = netMvList.getSelectedValue();
            else if (selectedIndex == TabIndex.PERSONAL)
                mvInfo = (NetMvInfo) collectionList.getSelectedValue();
            else mvInfo = (NetMvInfo) itemRecommendList.getSelectedValue();
            loadingAndRun(() -> {
                try {
                    clearRequestForMv();
                    // 获取视频分集
                    CommonResult<NetMvInfo> result = details.getVideoEpisodes(currEpisodesMvInfo = mvInfo, netMvCurrPage = 1, limit);
                    List<NetMvInfo> mvInfos = result.data;
                    Integer total = result.total;
                    netMvMaxPage = PageUtil.totalPageAtLeastOne(total, limit);
                    // 标题
                    netMvTitleLabel.setLocalizedHtml(mvInfo.toSimpleString(), I18n.getText("episodeSuffix"));
                    netMvToolBar.removeAll();
                    netMvToolBar.add(CustomBox.createHorizontalGlue());
                    netMvToolBar.add(netMvTitleLabel);
                    netMvToolBar.add(CustomBox.createHorizontalGlue());
                    // 更新数量显示
                    netMvCountLabel.setFormattedText("paginationMsg", netMvCurrPage, netMvMaxPage);
                    netMvCountPanel.add(netMvCountLabel, netMvCountPanel.getComponentIndex(netMvCountLabel));
                    netMvLeftBox.add(netMvCountPanel);
                    netMvCountPanel.setVisible(true);
                    netMvSourceComboBox.setVisible(false);
                    netMvSortTypeComboBox.setVisible(false);
                    // 添加数据建议在更新数量显示之后，不然有时候会出现显示不出来的情况！
                    netMvList.setModel(emptyListModel);
                    netMvListModel.clear();
                    mvInfos.forEach(info -> {
                        updateCollection(info);
                        // 设置图片加载后重绘的事件
                        info.setInvokeLater(() -> {
                            updateRenderer(netMvList);
                            updateRenderer(collectionList);
                            netMvList.repaint();
                            collectionList.repaint();
                        });
                        netMvListModel.addElement(info);
                    });
                    netMvList.setModel(netMvListModel);
                    netMvBackwardButton.setEnabled(true);
                    netMvLeftBox.remove(netMvKeywordsPanelScrollPane);
                    if (netMvListModel.isEmpty()) {
                        netMvLeftBox.remove(netMvScrollPane);
                        netMvLeftBox.add(emptyHintPanel);
                    } else {
                        netMvLeftBox.remove(emptyHintPanel);
                        netMvLeftBox.add(netMvScrollPane);
                    }
                    netMvScrollPane.setVBarValue(0);
                    selectMusicHallDetail(TabIndex.NET_MV);
                } catch (Exception exception) {
                    UiErrors.handleResourceException(exception, THIS);
                }
            });
        });
        // 查看 MV 歌手/发布者
        netMvCreatorMenuItem.addActionListener(e -> {
            NetMvInfo mvInfo;
            int selectedIndex = getSelectedTab();
            if (selectedIndex == TabIndex.NET_MV) mvInfo = netMvList.getSelectedValue();
            else if (selectedIndex == TabIndex.PERSONAL)
                mvInfo = (NetMvInfo) collectionList.getSelectedValue();
            else mvInfo = (NetMvInfo) itemRecommendList.getSelectedValue();
            loadingAndRun(() -> {
                try {
                    if (mvInfo.isRealMV()) {
                        clearRequestForArtist();
                        // 查看歌手
                        currArtistMvInfo = mvInfo;
                        CommonResult<NetArtistInfo> result = details.getArtistInfo(mvInfo.getSource(), mvInfo.getCreatorId());
                        List<NetArtistInfo> artistInfos = result.data;
                        netArtistCurrPage = netArtistMaxPage = 1;
                        // 标题
                        netArtistTitleLabel.setLocalizedHtml(mvInfo.toSimpleString(), I18n.getText("artistSuffix"));
                        netArtistToolBar.removeAll();
                        netArtistToolBar.add(CustomBox.createHorizontalGlue());
                        netArtistToolBar.add(netArtistTitleLabel);
                        netArtistToolBar.add(CustomBox.createHorizontalGlue());
                        // 更新数量显示
                        netArtistCountLabel.setFormattedText("paginationMsg", netArtistCurrPage, netArtistMaxPage);
                        netArtistCountPanel.add(netArtistCountLabel, netArtistCountPanel.getComponentIndex(netArtistCountLabel));
                        netArtistLeftBox.add(netArtistCountPanel);
                        netArtistSourceComboBox.setVisible(false);
                        netArtistPlayAllButton.setVisible(false);
                        netArtistCountPanel.setVisible(true);
                        // 添加数据建议在更新数量显示之后，不然有时候会出现显示不出来的情况！
                        netArtistList.setModel(emptyListModel);
                        netArtistListModel.clear();
                        artistInfos.forEach(artistInfo -> {
                            updateCollection(artistInfo);
                            // 设置图片加载后重绘的事件
                            artistInfo.setInvokeLater(() -> {
                                updateRenderer(netArtistList);
                                updateRenderer(collectionList);
                                netArtistList.repaint();
                                collectionList.repaint();
                            });
                            netArtistListModel.addElement(artistInfo);
                        });
                        netArtistList.setModel(netArtistListModel);
                        netArtistBackwardButton.setEnabled(true);
                        netArtistLeftBox.remove(netArtistKeywordsPanelScrollPane);
                        if (netArtistListModel.isEmpty()) {
                            netArtistLeftBox.remove(netArtistScrollPane);
                            netArtistLeftBox.add(emptyHintPanel);
                        } else {
                            netArtistLeftBox.remove(emptyHintPanel);
                            netArtistLeftBox.add(netArtistScrollPane);
                        }
                        netArtistScrollPane.setVBarValue(0);
                        selectMusicHallDetail(TabIndex.NET_ARTIST);
                    } else {
                        clearRequestForUser();
                        // 获取 MV 发布者
                        currUserMvInfo = mvInfo;
                        CommonResult<NetUserInfo> result = details.getUserInfo(mvInfo.getSource(), mvInfo.getCreatorId());
                        List<NetUserInfo> userInfos = result.data;
                        netUserCurrPage = netUserMaxPage = 1;
                        // 标题
                        netUserTitleLabel.setLocalizedHtml(mvInfo.getName(), I18n.getText("publisherSuffix"));
                        netUserToolBar.removeAll();
                        netUserToolBar.add(CustomBox.createHorizontalGlue());
                        netUserToolBar.add(netUserTitleLabel);
                        netUserToolBar.add(CustomBox.createHorizontalGlue());
                        // 更新数量显示
                        netUserCountLabel.setFormattedText("paginationMsg", netUserCurrPage, netUserMaxPage);
                        netUserCountPanel.add(netUserCountLabel, netUserCountPanel.getComponentIndex(netUserCountLabel));
                        netUserLeftBox.add(netUserCountPanel);
                        netUserSourceComboBox.setVisible(false);
                        netUserPlayAllButton.setVisible(false);
                        netUserRecordTypeComboBox.setVisible(false);
                        netUserCountPanel.setVisible(true);
                        // 添加数据建议在更新数量显示之后，不然有时候会出现显示不出来的情况！
                        netUserList.setModel(emptyListModel);
                        netUserListModel.clear();
                        userInfos.forEach(userInfo -> {
                            updateCollection(userInfo);
                            // 设置图片加载后重绘的事件
                            userInfo.setInvokeLater(() -> {
                                updateRenderer(netUserList);
                                updateRenderer(collectionList);
                                netUserList.repaint();
                                collectionList.repaint();
                            });
                            netUserListModel.addElement(userInfo);
                        });
                        netUserList.setModel(netUserListModel);
                        netUserBackwardButton.setEnabled(true);
                        netUserLeftBox.remove(netUserKeywordsPanelScrollPane);
                        if (netUserListModel.isEmpty()) {
                            netUserLeftBox.remove(netUserScrollPane);
                            netUserLeftBox.add(emptyHintPanel);
                        } else {
                            netUserLeftBox.remove(emptyHintPanel);
                            netUserLeftBox.add(netUserScrollPane);
                        }
                        netUserScrollPane.setVBarValue(0);
                        selectMusicHallDetail(TabIndex.NET_USER);
                    }
                } catch (Exception exception) {
                    UiErrors.handleResourceException(exception, THIS);
                }
            });
        });
        // 复制名称
        netMvCopyNameMenuItem.addActionListener(e -> {
            NetResource resource;
            int selectedIndex = getSelectedTab();
            if (selectedIndex == TabIndex.NET_MV) resource = netMvList.getSelectedValue();
            else if (selectedIndex == TabIndex.PERSONAL) resource = collectionList.getSelectedValue();
            else resource = itemRecommendList.getSelectedValue();
            copyToClipboard(((NetMvInfo) resource).toSimpleString());
        });
        // MV 列表右键菜单项
        netMvPopupMenu.add(netMvPlayMenuItem);
        netMvPopupMenu.addSeparator();
        netMvPopupMenu.add(netMvCollectMenuItem);
        netMvPopupMenu.add(netMvDownloadMenuItem);
        netMvPopupMenu.add(netMvCommentMenuItem);
        netMvPopupMenu.addSeparator();
        netMvPopupMenu.add(netMvSimilarMvMenuItem);
        netMvPopupMenu.add(netMvVideoEpisodeMenuItem);
        netMvPopupMenu.add(netMvCreatorMenuItem);
        netMvPopupMenu.addSeparator();
        netMvPopupMenu.add(netMvCopyNameMenuItem);

        // 搜索历史面板
        // 清空搜索历史按钮
        netMvClearHistorySearchButton.addActionListener(e -> netMvHistorySearchInnerPanel2.removeAll());
        netMvClearHistorySearchButton.setPreferredSize(new HDDimension(30, 30));
        netMvClearHistorySearchButton.setToolTipText(I18n.getText("clearHistorySearchTip"));

        netMvHistorySearchLabel.setFont(Fonts.NORMAL_TITLE2);

        netMvHistorySearchInnerPanel1.setVisible(false);
        netMvHistorySearchInnerPanel1.add(netMvHistorySearchLabel);
        netMvHistorySearchInnerPanel1.add(netMvClearHistorySearchButton);
        netMvHistorySearchInnerPanel1.setBorder(new HDEmptyBorder(0, 20, 0, 20));
        netMvHistorySearchInnerPanel2.setBorder(new HDEmptyBorder(0, 20, 0, 20));
        netMvHistorySearchInnerPanel2.addContainerListener(new ContainerAdapter() {
            @Override
            public void componentAdded(ContainerEvent e) {
                netMvHistorySearchInnerPanel1.setVisible(true);
            }

            @Override
            public void componentRemoved(ContainerEvent e) {
                if (netMvHistorySearchInnerPanel2.getComponentCount() == 0)
                    netMvHistorySearchInnerPanel1.setVisible(false);
            }
        });

        // 关键词面板
        netMvKeywordsPanel.addSection(netMvHistorySearchPanel, netMvHistorySearchInnerPanel1,
                netMvHistorySearchInnerPanel2);
        netMvKeywordsPanelScrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);

        //  MV 最佳大小
        netMvScrollPane.setPreferredSize(new HDDimension(200, 600));
        netMvLeftBox.add(netMvScrollPane);
    }

    // 获取榜单事件
    private void getRankGoPage(int page) {
        loadingAndRun(() -> {
            try {
                // 搜索榜单并显示榜单列表
                CommonResult<NetRankInfo> result = recommendations.getRanks(netRankSourceComboBox.getSelectedIndex());
                List<NetRankInfo> rankInfos = result.data;
//                        Integer total = result.total;
//                        netRankMaxPage = PageUtil.totalPage(total, limit);
                netRankMaxPage = 1;
                // 更新数量显示
                netRankCountLabel.setFormattedText("paginationMsg", page, netRankMaxPage);
                netRankCountPanel.setVisible(true);
                netRankSourceComboBox.setVisible(true);
                // 添加数据建议在更新数量显示之后，不然有时候会出现显示不出来的情况！
                netRankList.setModel(emptyListModel);
                netRankListModel.clear();
                rankInfos.forEach(rankInfo -> {
                    updateCollection(rankInfo);
                    // 设置图片加载后重绘的事件
                    rankInfo.setInvokeLater(() -> {
                        updateRenderer(netRankList);
                        updateRenderer(collectionList);
                        netRankList.repaint();
                        collectionList.repaint();
                    });
                    netRankListModel.addElement(rankInfo);
                });
                netRankList.setModel(netRankListModel);
                if (netRankListModel.isEmpty()) {
                    netRankLeftBox.remove(netRankScrollPane);
                    netRankLeftBox.add(emptyHintPanel);
                } else {
                    netRankLeftBox.remove(emptyHintPanel);
                    netRankLeftBox.add(netRankScrollPane);
                }
                netRankScrollPane.scrollToTop();
                netRankCurrPage = page;
            } catch (Exception exception) {
                UiErrors.handleResourceException(exception, THIS);
            }
        });
    }

    // 获取榜单内歌曲并显示在在线歌曲列表
    private void getMusicInRankGoPage(int page) {
        rankListBox.goToPage(page);
    }

    // 初始化榜单工具栏
    private void initNetRankToolBar() {
        // 后退按钮事件
        netRankBackwardButton.addActionListener(e -> {
            netMusicListForRankModel.clear();
            // 从在线音乐列表切换回榜单列表
            netRankPlayAllButton.setVisible(false);
            netRankLeftBox.remove(rankListBox);
            netRankLeftBox.add(netRankCountPanel);
            netRankLeftBox.add(netRankScrollPane);
            // 更新榜单歌曲数量显示
            netRankCountLabel.setFormattedText("paginationMsg", netRankCurrPage, netRankMaxPage);
            netRankBackwardButton.setEnabled(false);
            netRankSourceComboBox.setVisible(true);
            // 切换后一定要刷新！
            netRankLeftBox.repaint();
        });

        // 播放全部
        netRankPlayAllButton.addActionListener(e -> netRankPlayAllMenuItem.doClick());
        // 刷新按钮事件
        netRankRefreshButton.addActionListener(e -> {
            Component lc = netRankLeftBox.getComponent(netRankLeftBox.getComponentCount() - 1);
            // 当前显示的是榜单列表，刷新榜单
            if (lc == netRankScrollPane || lc == emptyHintPanel) {
                getRankGoPage(netRankCurrPage);
            }
            // 当前显示的是某榜单的歌曲，刷新歌曲
            else {
                getMusicInRankGoPage(netMusicInRankCurrPage);
            }
        });

        // 按钮被禁止的图标
        netRankBackwardButton.setEnabled(false);
        // 按钮初始不可见
        netRankPlayAllButton.setVisible(false);
        // 按钮大小限制
        HDDimension d = new HDDimension(30, 30);
        netRankRefreshButton.setPreferredSize(d);
        // 帮助提示
        netRankBackwardButton.setToolTipText(I18n.getText("backwardTip"));
        netRankPlayAllButton.setToolTipText(I18n.getText("playAllTip"));
        netRankRefreshButton.setToolTipText(I18n.getText("refreshTip"));

        netRankPlayAllButton.setIconTextGap(ScaleUtil.scale(5));

        // 透明度
        netRankCountLabel.setOpacity(0.5f);

        netRankToolBar.add(netRankBackwardButton);
        netRankToolBar.add(CustomBox.createHorizontalGlue());
        netRankLeftBox.add(netRankToolBar);

        for (String name : NetResourceSource.NAMES) netRankSourceComboBox.addItem(name);
        netRankSourceComboBox.addItemListener(e -> {
            // 避免事件被处理 2 次！
            if (e.getStateChange() != ItemEvent.SELECTED) return;
            netRankCurrPage = 1;
            netRankRefreshButton.doClick();
        });

        // 榜单数量和当前歌曲标签
        netRankCountPanel.add(netRankSourceComboBox);
        netRankCountPanel.add(netRankPlayAllButton);
        netRankPages.install(THIS, netRankCountPanel, netRankCountLabel, netRankRefreshButton, () -> isCatalogList(netRankLeftBox, netRankScrollPane)
                ? new PageControls.Page(netRankCurrPage, netRankMaxPage, this::getRankGoPage)
                : new PageControls.Page(netMusicInRankCurrPage, netMusicInRankMaxPage, this::getMusicInRankGoPage));
        netRankCountPanel.setMaximumSize(new HDDimension(Integer.MAX_VALUE, 30));
        netRankCountPanel.setVisible(false);
        netRankLeftBox.add(netRankCountPanel);
    }

    // 初始化在线榜单列表
    private void initNetRankList() {
        netRankList.setHorizontalCardLayout();
        netRankList.setModel(netRankListModel);
        // 打开榜单
        Runnable openRankAction = () -> {
            NetRankInfo rankInfo = netRankList.getSelectedValue();
            if (rankInfo == null) return;
            checkDescriptionCollectionStatus(rankDescriptionCollectionButton, rankInfo);
            openResourcePage(rankListBox, rankInfo, netRankList, netMusicListForRankModel,
                    () -> 0, netRankCountPanel, (number, pages) -> {
                        netMusicInRankCurrPage = number;
                        netMusicInRankMaxPage = pages;
                        netRankCountLabel.setFormattedText("paginationMsg", number, pages);
                    }, () -> {
                        netRankLeftBox.remove(netRankScrollPane);
                        netRankLeftBox.add(rankListBox);
                        netRankBackwardButton.setEnabled(true);
                        netRankSourceComboBox.setVisible(false);
                        netRankPlayAllButton.setVisible(true);
                        netRankLeftBox.revalidate();
                        netRankLeftBox.repaint();
                    });
        };
        netRankList.on(ListAction.PLAY, openRankAction);
        netRankList.on(ListAction.FAVORITE, () -> toggleCardFavorite(netRankList.getSelectedValue()));
        netRankList.on(ListAction.PLAY_ALL, () -> netRankPlayAllMenuItem.doClick(0));
        netRankList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseReleased(MouseEvent e) {
                // 鼠标左键双击打开榜单
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
                    openRankAction.run();
                }
                // 右键弹出菜单
                else if (SwingUtilities.isRightMouseButton(e)) {
                    if (netRankList.getModel().getSize() != 0) {
                        // 得到鼠标光标所在的选项并选中
                        int index = netRankList.indexAt(e.getPoint());
                        if (index == -1) return;
                        if (!netRankList.isSelectedIndex(index)) netRankList.setSelectedIndex(index);
                        if (hasBeenCollected(netRankList.getSelectedValue())) {
                            netRankCollectMenuItem.setIcon(ThemeIcon.dye(cancelCollectionMenuItemIcon, ThemeManager.target().icon));
                            netRankCollectMenuItem.setText(I18n.getText("collectedMenuItem"));
                        } else {
                            netRankCollectMenuItem.setIcon(ThemeIcon.dye(collectMenuItemIcon, ThemeManager.target().icon));
                            netRankCollectMenuItem.setText(I18n.getText("collectMenuItem"));
                        }

                        netRankPopupMenu.show(netRankList, e.getX(), e.getY());
                    }
                }
            }
        });
        // 打开榜单
        netRankOpenMenuItem.addActionListener(e -> {
            int index = getSelectedTab();
            if (index == TabIndex.NET_RANK) openRankAction.run();
            else if (index == TabIndex.PERSONAL) openCollectionItemAction.run();
            else openRecommendItemAction.run();
        });
        // 播放全部
        netRankPlayAllMenuItem.addActionListener(e -> {
            NetRankInfo rankInfo;
            int selectedIndex = getSelectedTab();
            if (selectedIndex == TabIndex.NET_RANK) rankInfo = netRankList.getSelectedValue();
            else if (selectedIndex == TabIndex.PERSONAL)
                rankInfo = (NetRankInfo) collectionActionResource();
            else rankInfo = (NetRankInfo) itemRecommendList.getSelectedValue();
            loadingAndRun(() -> {
                CommonResult<NetMusicInfo> result = details.getMusicInfoInRank(
                        rankInfo.getId(), rankInfo.getSource(), 1, 1000);
                List<NetMusicInfo> musicInfos = result.data;
                if (musicInfos.isEmpty()) {
                    new TipDialog(THIS, I18n.getText("noMusicMsg")).showDialog();
                    return;
                }
                playQueue.setModel(emptyListModel);
                playQueueModel.clear();
                musicInfos.forEach(musicInfo -> {
                    updateCollection(musicInfo);
                    playQueueModel.addElement(musicInfo);
                });
                playQueue.setModel(playQueueModel);
                playQueue.setSelectedIndex(0);
                requestPlayback(playQueue, true);
            });
        });
        // 收藏榜单
        netRankCollectMenuItem.addActionListener(e -> {
            int index = getSelectedTab();
            CustomList<? extends NetResource> list;
            if (index == TabIndex.NET_RANK) list = netRankList;
            else if (index == TabIndex.PERSONAL) list = collectionList;
            else list = itemRecommendList;
            toggleFavorites(list.getSelectedValuesList());
        });
        // 查看评论
        netRankCommentMenuItem.addActionListener(e -> {
            NetRankInfo rankInfo;
            int selectedIndex = getSelectedTab();
            if (selectedIndex == TabIndex.NET_RANK) rankInfo = netRankList.getSelectedValue();
            else rankInfo = (NetRankInfo) collectionList.getSelectedValue();
            getComments(rankInfo, true);
        });
        // 复制名称
        netRankCopyNameMenuItem.addActionListener(e -> {
            NetRankInfo rankInfo;
            int selectedIndex = getSelectedTab();
            if (selectedIndex == TabIndex.NET_RANK) rankInfo = netRankList.getSelectedValue();
            else rankInfo = (NetRankInfo) collectionList.getSelectedValue();
            copyToClipboard(rankInfo.toSimpleString());
        });
        // 榜单列表右键菜单项
        netRankPopupMenu.add(netRankOpenMenuItem);
        netRankPopupMenu.add(netRankPlayAllMenuItem);
        netRankPopupMenu.addSeparator();
        netRankPopupMenu.add(netRankCollectMenuItem);
        netRankPopupMenu.add(netRankCommentMenuItem);
        netRankPopupMenu.addSeparator();
        netRankPopupMenu.add(netRankCopyNameMenuItem);

        // 榜单最佳大小
        netRankScrollPane.setPreferredSize(new HDDimension(200, 600));
        netRankLeftBox.add(netRankScrollPane);
    }

    // 搜索用户跳页事件
    private void searchUserGoPage(int page) {
        Consumer<CommonResult<NetUserInfo>> show = result -> renderUserPage(page, result);
        if (currFollowUserUserInfo != null)
            hallPage.related(currFollowUserUserInfo, item -> details.getUserFollows(item, page, limit), show);
        else if (currFanUserUserInfo != null)
            hallPage.related(currFanUserUserInfo, item -> details.getUserFans(item, page, limit), show);
        else if (currSubscriberPlaylistInfo != null)
            hallPage.related(currSubscriberPlaylistInfo, item -> details.getPlaylistSubscribers(item, page, limit), show);
        else if (currSubscriberRadioInfo != null)
            hallPage.related(currSubscriberRadioInfo, item -> details.getRadioSubscribers(item, page, limit), show);
        else if (currUserArtistInfo != null)
            hallPage.related(currUserArtistInfo, item -> details.getArtistFans(item, page, limit), show);
        else if (currUserPlaylistInfo != null)
            hallPage.related(currUserPlaylistInfo, item -> details.getUserInfo(item.getSource(), item.getCreatorId()), show);
        else if (currUserMvInfo != null)
            hallPage.related(currUserMvInfo, item -> details.getUserInfo(item.getSource(), item.getCreatorId()), show);
        else if (currUserRadioInfo != null)
            hallPage.related(currUserRadioInfo, item -> details.getUserInfo(item.getSource(), item.getDjId()), show);
        else if (currUserCommentInfo != null)
            hallPage.related(currUserCommentInfo, item -> details.getUserInfo(item.getSource(), item.getUserId()), show);
        else if (currAuthorMusicInfo != null)
            hallPage.related(currAuthorMusicInfo, item -> details.getUserInfo(item.getSource(), item.getArtistId()), show);
        else if (currAuthorAlbumInfo != null)
            hallPage.related(currAuthorAlbumInfo, item -> details.getUserInfo(item.getSource(), item.getArtistId()), show);
        else if (StringUtil.notEmpty(netUserCurrKeyword))
            loadUserPage(netUserCurrKeyword, page);
    }

    // 获取用户内歌曲并显示在在线歌曲列表
    private void getMusicInUserGoPage(int page) {
        userListBox.goToPage(page);
    }

    // 初始化用户工具栏
    private void initNetUserToolBar() {
        // 后退按钮事件
        netUserBackwardButton.addActionListener(e -> {
            int lastComponentIndex = netUserLeftBox.getComponentCount() - 1;
            Component c = netUserLeftBox.getComponent(lastComponentIndex);
            if (c != netUserScrollPane && c != emptyHintPanel) {
                netMusicListForUserModel.clear();
                // 用户播放记录下拉框不可见
                netUserRecordTypeComboBox.setVisible(false);
                // 从在线音乐列表切换回用户列表
                netUserPlayAllButton.setVisible(false);
                netUserLeftBox.remove(userListBox);
                netUserLeftBox.add(netUserCountPanel);
                netUserLeftBox.add(netUserScrollPane);
                // 添加回工具栏的搜索/标题
                netUserToolBar.removeAll();
                if (currFollowUserUserInfo == null && currFanUserUserInfo == null
                        && currUserPlaylistInfo == null && currUserMvInfo == null && currUserRadioInfo == null
                        && currUserCommentInfo == null && currSubscriberPlaylistInfo == null
                        && currSubscriberRadioInfo == null && currUserArtistInfo == null
                        && currAuthorMusicInfo == null && currAuthorAlbumInfo == null) {
                    // 删除标题标签
                    netUserSourceComboBox.setVisible(true);
                } else {
                    netUserToolBar.add(CustomBox.createHorizontalGlue());
                    netUserToolBar.add(netUserTitleLabel);
                    netUserToolBar.add(CustomBox.createHorizontalGlue());
                }
                // 更新用户歌曲数量显示
//                netCurrUserLabel.setText("");
                netUserCountLabel.setFormattedText("paginationMsg", netUserCurrPage, netUserMaxPage);
//                netUserBackwardButton.setEnabled(false);
            }
            // 后退到关键词面板
            else {
                // 删除标题标签
                netUserToolBar.removeAll();
                clearRequestForUser();

                netUserListModel.clear();
                netUserCountPanel.setVisible(false);
                netUserLeftBox.remove(emptyHintPanel);
                netUserLeftBox.remove(netUserScrollPane);
                netUserLeftBox.add(netUserKeywordsPanelScrollPane);
                netUserBackwardButton.setEnabled(false);
            }
            // 切换后一定要刷新！
            netUserLeftBox.repaint();
        });
        // 搜索用户按钮事件

        recordTypeComboBoxModel.addElement(I18n.getText("recentWeek"));
        recordTypeComboBoxModel.addElement(I18n.getText("allTime"));
        orderComboBoxModel.addElement(I18n.getText("latest"));
        orderComboBoxModel.addElement(I18n.getText("mostPlayed"));
        sortTypeComboBoxModel.addElement(I18n.getText("ascend"));
        sortTypeComboBoxModel.addElement(I18n.getText("descend"));
        netUserRecordTypeComboBox.setModel(recordTypeComboBoxModel);
        // 用户播放记录类型
        netUserRecordTypeComboBox.addItemListener(e -> {
            // 避免事件被处理 2 次！
            if (netUserRecordTypeComboBox.getItemCount() <= 1
                    || netUserRecordTypeComboBox.getSelectedItem() == null
                    || e.getStateChange() != ItemEvent.SELECTED) return;
            getMusicInUserGoPage(1);
        });
        // 播放全部
        netUserPlayAllButton.addActionListener(e -> netUserPlayAllMenuItem.doClick());
        // 刷新按钮事件
        netUserRefreshButton.addActionListener(e -> {
            Component lc = netUserLeftBox.getComponent(netUserLeftBox.getComponentCount() - 1);
            // 当前显示的是用户列表，刷新用户
            if (lc == netUserScrollPane || lc == emptyHintPanel) {
                searchUserGoPage(netUserCurrPage);
            }
            // 当前显示的是某用户的歌曲，刷新歌曲
            else {
                getMusicInUserGoPage(netMusicInUserCurrPage);
            }
        });

        // 按钮被禁止的图标
        netUserBackwardButton.setEnabled(false);
        netUserPlayAllButton.setVisible(false);
        netUserRecordTypeComboBox.setVisible(false);
        // 按钮大小限制
        HDDimension d = new HDDimension(30, 30);
        netUserRefreshButton.setPreferredSize(d);
        // 帮助提示
        netUserBackwardButton.setToolTipText(I18n.getText("backwardTip"));
        netUserPlayAllButton.setToolTipText(I18n.getText("playAllTip"));
        netUserRefreshButton.setToolTipText(I18n.getText("refreshTip"));

        netUserPlayAllButton.setIconTextGap(ScaleUtil.scale(5));

        // 透明度
        netUserCountLabel.setOpacity(0.5f);

        netUserLeftBox.add(netUserToolBar);

        for (String name : NetResourceSource.NAMES) netUserSourceComboBox.addItem(name);
        netUserSourceComboBox.addItemListener(e -> {
            // 避免事件被处理 2 次！
            if (e.getStateChange() != ItemEvent.SELECTED) return;
            if (getSelectedTab() == TabIndex.NET_USER) submitMusicHallSearch();
        });

        // 用户数量和当前歌曲标签
        netUserCountPanel.add(netUserSourceComboBox);
        netUserCountPanel.add(netUserRecordTypeComboBox);
        netUserCountPanel.add(netUserPlayAllButton);
        netUserPages.install(THIS, netUserCountPanel, netUserCountLabel, netUserRefreshButton, () -> isCatalogList(netUserLeftBox, netUserScrollPane)
                ? new PageControls.Page(netUserCurrPage, netUserMaxPage, this::searchUserGoPage)
                : new PageControls.Page(netMusicInUserCurrPage, netMusicInUserMaxPage, this::getMusicInUserGoPage));
        netUserCountPanel.setMaximumSize(new HDDimension(Integer.MAX_VALUE, 30));
        netUserCountPanel.setVisible(false);
        netUserLeftBox.add(netUserCountPanel);
    }

    // 初始化在线用户列表
    private void initNetUserList() {
        netUserList.setHorizontalCardLayout();
        netUserList.setModel(netUserListModel);
        // 打开用户
        Runnable openUserAction = () -> {
            NetUserInfo userInfo = netUserList.getSelectedValue();
            if (userInfo == null) return;
            checkDescriptionCollectionStatus(userDescriptionCollectionButton, userInfo);
            if (userInfo.fromNetCloud()) netUserRecordTypeComboBox.setModel(recordTypeComboBoxModel);
            else if (userInfo.fromME() || userInfo.fromBI()) netUserRecordTypeComboBox.setModel(orderComboBoxModel);
            else if (userInfo.fromXM()) netUserRecordTypeComboBox.setModel(sortTypeComboBoxModel);
            openResourcePage(userListBox, userInfo, netUserList, netMusicListForUserModel,
                    netUserRecordTypeComboBox::getSelectedIndex, netUserCountPanel, (number, pages) -> {
                        netMusicInUserCurrPage = number;
                        netMusicInUserMaxPage = pages;
                        netUserCountLabel.setFormattedText("paginationMsg", number, pages);
                    }, () -> {
                        netUserLeftBox.remove(netUserScrollPane);
                        netUserLeftBox.add(userListBox);
                        netUserToolBar.remove(netUserTitleLabel);
                        netUserToolBar.add(CustomBox.createHorizontalGlue());
                        netUserBackwardButton.setEnabled(true);
                        netUserSourceComboBox.setVisible(false);
                        netUserRecordTypeComboBox.setVisible(userInfo.fromNetCloud() || userInfo.fromME() || userInfo.fromXM() || userInfo.fromBI());
                        netUserPlayAllButton.setVisible(true);
                        netUserLeftBox.revalidate();
                        netUserLeftBox.repaint();
                    });
        };
        netUserList.on(ListAction.PLAY, openUserAction);
        netUserList.on(ListAction.FAVORITE, () -> toggleCardFavorite(netUserList.getSelectedValue()));
        netUserList.on(ListAction.PLAY_ALL, () -> netUserPlayAllMenuItem.doClick(0));
        netUserList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseReleased(MouseEvent e) {
                // 鼠标左键双击打开用户
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
                    openUserAction.run();
                }
                // 右键弹出菜单
                else if (SwingUtilities.isRightMouseButton(e)) {
                    if (netUserList.getModel().getSize() != 0) {
                        // 得到鼠标光标所在的选项并选中
                        int index = netUserList.indexAt(e.getPoint());
                        if (index == -1) return;
                        if (!netUserList.isSelectedIndex(index)) netUserList.setSelectedIndex(index);
                        if (hasBeenCollected(netUserList.getSelectedValue())) {
                            netUserCollectMenuItem.setIcon(ThemeIcon.dye(cancelCollectionMenuItemIcon, ThemeManager.target().icon));
                            netUserCollectMenuItem.setText(I18n.getText("collectedMenuItem"));
                        } else {
                            netUserCollectMenuItem.setIcon(ThemeIcon.dye(collectMenuItemIcon, ThemeManager.target().icon));
                            netUserCollectMenuItem.setText(I18n.getText("collectMenuItem"));
                        }

                        netUserPopupMenu.show(netUserList, e.getX(), e.getY());
                    }
                }
            }
        });
        // 打开用户
        netUserOpenMenuItem.addActionListener(e -> {
            int index = getSelectedTab();
            if (index == TabIndex.NET_USER) openUserAction.run();
            else if (index == TabIndex.PERSONAL) openCollectionItemAction.run();
            else openRecommendItemAction.run();
        });
        // 播放全部
        netUserPlayAllMenuItem.addActionListener(e -> {
            NetUserInfo userInfo;
            int selectedIndex = getSelectedTab();
            if (selectedIndex == TabIndex.NET_USER) userInfo = netUserList.getSelectedValue();
            else if (selectedIndex == TabIndex.PERSONAL)
                userInfo = (NetUserInfo) collectionActionResource();
            else userInfo = (NetUserInfo) itemRecommendList.getSelectedValue();
            loadingAndRun(() -> {
                CommonResult<NetMusicInfo> result = details.getMusicInfoInUser(
                        netUserRecordTypeComboBox.getSelectedIndex(), userInfo, 1, 10000);
                List<NetMusicInfo> musicInfos = result.data;
                if (musicInfos.isEmpty()) {
                    new TipDialog(THIS, I18n.getText("noMusicMsg")).showDialog();
                    return;
                }
                playQueue.setModel(emptyListModel);
                playQueueModel.clear();
                musicInfos.forEach(musicInfo -> {
                    updateCollection(musicInfo);
                    playQueueModel.addElement(musicInfo);
                });
                playQueue.setModel(playQueueModel);
                playQueue.setSelectedIndex(0);
                requestPlayback(playQueue, true);
            });
        });
        // 收藏用户
        netUserCollectMenuItem.addActionListener(e -> {
            int index = getSelectedTab();
            CustomList<? extends NetResource> list;
            if (index == TabIndex.NET_USER) list = netUserList;
            else if (index == TabIndex.PERSONAL) list = collectionList;
            else list = itemRecommendList;
            toggleFavorites(list.getSelectedValuesList());
        });
        // 查看用户歌单
        netUserPlaylistMenuItem.addActionListener(e -> {
            NetUserInfo userInfo;
            int selectedIndex = getSelectedTab();
            if (selectedIndex == TabIndex.NET_USER) userInfo = netUserList.getSelectedValue();
            else userInfo = (NetUserInfo) collectionList.getSelectedValue();
            loadingAndRun(() -> {
                try {
                    clearRequestForPlaylist();
                    // 搜索用户歌单
                    CommonResult<NetPlaylistInfo> result = details.getUserPlaylists(currPlaylistUserInfo = userInfo, netPlaylistCurrPage = 1, limit);
                    List<NetPlaylistInfo> playlistInfos = result.data;
                    Integer total = result.total;
                    netPlaylistMaxPage = PageUtil.totalPageAtLeastOne(total, limit);
                    // 标题
                    netPlaylistTitleLabel.setLocalizedHtml(userInfo.getName(), I18n.getText("playlistSuffix"));
                    netPlaylistToolBar.removeAll();
                    netPlaylistToolBar.add(CustomBox.createHorizontalGlue());
                    netPlaylistToolBar.add(netPlaylistTitleLabel);
                    netPlaylistToolBar.add(CustomBox.createHorizontalGlue());
                    // 更新数量显示
                    netPlaylistCountLabel.setFormattedText("paginationMsg", netPlaylistCurrPage, netPlaylistMaxPage);
                    netPlaylistCountPanel.add(netPlaylistCountLabel, netPlaylistCountPanel.getComponentIndex(netPlaylistCountLabel));
                    netPlaylistLeftBox.add(netPlaylistCountPanel);
                    netPlaylistSourceComboBox.setVisible(false);
                    netPlaylistPlayAllButton.setVisible(false);
                    netPlaylistCountPanel.setVisible(true);
                    // 添加数据建议在更新数量显示之后，不然有时候会出现显示不出来的情况！
                    netPlaylistList.setModel(emptyListModel);
                    netPlaylistListModel.clear();
                    playlistInfos.forEach(playlistInfo -> {
                        updateCollection(playlistInfo);
                        // 设置图片加载后重绘的事件
                        playlistInfo.setInvokeLater(() -> {
                            updateRenderer(netPlaylistList);
                            updateRenderer(collectionList);
                            netPlaylistList.repaint();
                            collectionList.repaint();
                        });
                        netPlaylistListModel.addElement(playlistInfo);
                    });
                    netPlaylistList.setModel(netPlaylistListModel);
                    netPlaylistBackwardButton.setEnabled(true);
                    netPlaylistLeftBox.remove(netPlaylistKeywordsPanelScrollPane);
                    if (netPlaylistListModel.isEmpty()) {
                        netPlaylistLeftBox.remove(netPlaylistScrollPane);
                        netPlaylistLeftBox.add(emptyHintPanel);
                    } else {
                        netPlaylistLeftBox.remove(emptyHintPanel);
                        netPlaylistLeftBox.add(netPlaylistScrollPane);
                    }
                    netPlaylistScrollPane.setVBarValue(0);
                    selectMusicHallDetail(TabIndex.NET_PLAYLIST);
                } catch (Exception exception) {
                    UiErrors.handleResourceException(exception, THIS);
                }
            });
        });
        // 查看用户专辑
        netUserAlbumMenuItem.addActionListener(e -> {
            NetUserInfo userInfo;
            int selectedIndex = getSelectedTab();
            if (selectedIndex == TabIndex.NET_USER) userInfo = netUserList.getSelectedValue();
            else userInfo = (NetUserInfo) collectionList.getSelectedValue();
            loadingAndRun(() -> {
                try {
                    clearRequestForAlbum();
                    // 搜索歌手专辑并显示专辑列表
                    CommonResult<NetAlbumInfo> result = details.getUserAlbums(currAlbumUserInfo = userInfo, netAlbumCurrPage = 1, limit);
                    List<NetAlbumInfo> albumInfos = result.data;
                    Integer total = result.total;
                    netAlbumMaxPage = PageUtil.totalPageAtLeastOne(total, limit);
                    // 标题
                    netAlbumTitleLabel.setLocalizedHtml(userInfo.getName(), I18n.getText("albumSuffix"));
                    netAlbumToolBar.removeAll();
                    netAlbumToolBar.add(CustomBox.createHorizontalGlue());
                    netAlbumToolBar.add(netAlbumTitleLabel);
                    netAlbumToolBar.add(CustomBox.createHorizontalGlue());
                    // 更新数量显示
                    netAlbumCountLabel.setFormattedText("paginationMsg", netAlbumCurrPage, netAlbumMaxPage);
                    netAlbumCountPanel.add(netAlbumCountLabel, netAlbumCountPanel.getComponentIndex(netAlbumCountLabel));
                    netAlbumLeftBox.add(netAlbumCountPanel);
                    netAlbumSourceComboBox.setVisible(false);
                    netAlbumPlayAllButton.setVisible(false);
                    netAlbumCountPanel.setVisible(true);
                    // 添加数据建议在更新数量显示之后，不然有时候会出现显示不出来的情况！
                    netAlbumList.setModel(emptyListModel);
                    netAlbumListModel.clear();
                    albumInfos.forEach(albumInfo -> {
                        updateCollection(albumInfo);
                        // 设置图片加载后重绘的事件
                        albumInfo.setInvokeLater(() -> {
                            updateRenderer(netAlbumList);
                            updateRenderer(collectionList);
                            netAlbumList.repaint();
                            collectionList.repaint();
                        });
                        netAlbumListModel.addElement(albumInfo);
                    });
                    netAlbumList.setModel(netAlbumListModel);
                    netAlbumBackwardButton.setEnabled(true);
                    netAlbumLeftBox.remove(netAlbumKeywordsPanelScrollPane);
                    if (netAlbumListModel.isEmpty()) {
                        netAlbumLeftBox.remove(netAlbumScrollPane);
                        netAlbumLeftBox.add(emptyHintPanel);
                    } else {
                        netAlbumLeftBox.remove(emptyHintPanel);
                        netAlbumLeftBox.add(netAlbumScrollPane);
                    }
                    netAlbumScrollPane.setVBarValue(0);
                    selectMusicHallDetail(TabIndex.NET_ALBUM);
                } catch (Exception exception) {
                    UiErrors.handleResourceException(exception, THIS);
                }
            });
        });
        // 查看用户电台
        netUserRadioMenuItem.addActionListener(e -> {
            NetUserInfo userInfo;
            int selectedIndex = getSelectedTab();
            if (selectedIndex == TabIndex.NET_USER) userInfo = netUserList.getSelectedValue();
            else userInfo = (NetUserInfo) collectionList.getSelectedValue();
            loadingAndRun(() -> {
                try {
                    // 搜索用户电台
                    CommonResult<NetRadioInfo> result = details.getUserRadios(currRadioUserInfo = userInfo, netRadioCurrPage = 1, limit);
                    List<NetRadioInfo> radioInfos = result.data;
                    Integer total = result.total;
                    netRadioMaxPage = PageUtil.totalPageAtLeastOne(total, limit);
                    // 标题
                    netRadioTitleLabel.setLocalizedHtml(userInfo.getName(), I18n.getText("radioSuffix"));
                    netRadioToolBar.removeAll();
                    netRadioToolBar.add(CustomBox.createHorizontalGlue());
                    netRadioToolBar.add(netRadioTitleLabel);
                    netRadioToolBar.add(CustomBox.createHorizontalGlue());
                    // 更新数量显示
                    netRadioCountLabel.setFormattedText("paginationMsg", netRadioCurrPage, netRadioMaxPage);
                    netRadioCountPanel.add(netRadioCountLabel, netRadioCountPanel.getComponentIndex(netRadioCountLabel));
                    netRadioLeftBox.add(netRadioCountPanel);
                    netRadioSourceComboBox.setVisible(false);
                    netRadioSortTypeComboBox.setVisible(false);
                    netRadioPlayAllButton.setVisible(false);
                    netRadioCountPanel.setVisible(true);
                    // 添加数据建议在更新数量显示之后，不然有时候会出现显示不出来的情况！
                    netRadioList.setModel(emptyListModel);
                    netRadioListModel.clear();
                    radioInfos.forEach(radioInfo -> {
                        updateCollection(radioInfo);
                        // 设置图片加载后重绘的事件
                        radioInfo.setInvokeLater(() -> {
                            updateRenderer(netRadioList);
                            updateRenderer(collectionList);
                            netRadioList.repaint();
                            collectionList.repaint();
                        });
                        netRadioListModel.addElement(radioInfo);
                    });
                    netRadioList.setModel(netRadioListModel);
                    netRadioBackwardButton.setEnabled(true);
                    netRadioLeftBox.remove(netRadioKeywordsPanelScrollPane);
                    if (netRadioListModel.isEmpty()) {
                        netRadioLeftBox.remove(netRadioScrollPane);
                        netRadioLeftBox.add(emptyHintPanel);
                    } else {
                        netRadioLeftBox.remove(emptyHintPanel);
                        netRadioLeftBox.add(netRadioScrollPane);
                    }
                    netRadioScrollPane.setVBarValue(0);
                    selectMusicHallDetail(TabIndex.NET_RADIO);
                } catch (Exception exception) {
                    UiErrors.handleResourceException(exception, THIS);
                }
            });
        });
        // 查看用户视频
        netUserVideoMenuItem.addActionListener(e -> {
            NetUserInfo userInfo;
            int selectedIndex = getSelectedTab();
            if (selectedIndex == TabIndex.NET_USER) userInfo = netUserList.getSelectedValue();
            else userInfo = (NetUserInfo) collectionList.getSelectedValue();
            loadingAndRun(() -> {
                try {
                    clearRequestForMv();
                    // 获取用户视频
                    CommonResult<NetMvInfo> result = details.getUserVideos(currMvUserInfo = userInfo,
                            netMvSortTypeComboBox.getSelectedIndex(), netMvCurrPage = 1, limit, mvCursor = "");
                    List<NetMvInfo> mvInfos = result.data;
                    Integer total = result.total;
                    mvCursor = result.cursor;
                    netMvMaxPage = PageUtil.totalPageAtLeastOne(total, limit);
                    // 标题
                    netMvTitleLabel.setLocalizedHtml(userInfo.getName(), I18n.getText("videoSuffix"));
                    netMvToolBar.removeAll();
                    netMvToolBar.add(CustomBox.createHorizontalGlue());
                    netMvToolBar.add(netMvTitleLabel);
                    netMvToolBar.add(CustomBox.createHorizontalGlue());
                    // 更新数量显示
                    netMvCountLabel.setFormattedText("paginationMsg", netMvCurrPage, netMvMaxPage);
                    netMvCountPanel.add(netMvCountLabel, netMvCountPanel.getComponentIndex(netMvCountLabel));
                    netMvLeftBox.add(netMvCountPanel);
                    netMvCountPanel.setVisible(true);
                    netMvSourceComboBox.setVisible(false);
                    netMvSortTypeComboBox.setVisible(userInfo.fromBI());
                    // 添加数据建议在更新数量显示之后，不然有时候会出现显示不出来的情况！
                    netMvList.setModel(emptyListModel);
                    netMvListModel.clear();
                    mvInfos.forEach(mvInfo -> {
                        updateCollection(mvInfo);
                        // 设置图片加载后重绘的事件
                        mvInfo.setInvokeLater(() -> {
                            updateRenderer(netMvList);
                            updateRenderer(collectionList);
                            netMvList.repaint();
                            collectionList.repaint();
                        });
                        netMvListModel.addElement(mvInfo);
                    });
                    netMvList.setModel(netMvListModel);
                    netMvBackwardButton.setEnabled(true);
                    netMvLeftBox.remove(netMvKeywordsPanelScrollPane);
                    if (netMvListModel.isEmpty()) {
                        netMvLeftBox.remove(netMvScrollPane);
                        netMvLeftBox.add(emptyHintPanel);
                    } else {
                        netMvLeftBox.remove(emptyHintPanel);
                        netMvLeftBox.add(netMvScrollPane);
                    }
                    netMvScrollPane.setVBarValue(0);
                    selectMusicHallDetail(TabIndex.NET_MV);
                } catch (Exception exception) {
                    UiErrors.handleResourceException(exception, THIS);
                }
            });
        });
        // 查看用户关注
        netUserFollowMenuItem.addActionListener(e -> {
            NetUserInfo userInfo;
            int selectedIndex = getSelectedTab();
            if (selectedIndex == TabIndex.NET_USER) userInfo = netUserList.getSelectedValue();
            else userInfo = (NetUserInfo) collectionList.getSelectedValue();
            loadingAndRun(() -> {
                try {
                    clearRequestForUser();
                    // 获取用户关注
                    CommonResult<NetUserInfo> result = details.getUserFollows(currFollowUserUserInfo = userInfo, netUserCurrPage = 1, limit);
                    List<NetUserInfo> userInfos = result.data;
                    Integer total = result.total;
                    netUserMaxPage = PageUtil.totalPageAtLeastOne(total, limit);
                    // 标题
                    netUserTitleLabel.setLocalizedHtml(userInfo.getName(), I18n.getText("followSuffix"));
                    netUserToolBar.removeAll();
                    netUserToolBar.add(CustomBox.createHorizontalGlue());
                    netUserToolBar.add(netUserTitleLabel);
                    netUserToolBar.add(CustomBox.createHorizontalGlue());
                    // 更新数量显示
                    netUserCountLabel.setFormattedText("paginationMsg", netUserCurrPage, netUserMaxPage);
                    netUserCountPanel.add(netUserCountLabel, netUserCountPanel.getComponentIndex(netUserCountLabel));
                    netUserLeftBox.add(netUserCountPanel);
                    netUserSourceComboBox.setVisible(false);
                    netUserPlayAllButton.setVisible(false);
                    netUserRecordTypeComboBox.setVisible(false);
                    netUserCountPanel.setVisible(true);
                    // 添加数据建议在更新数量显示之后，不然有时候会出现显示不出来的情况！
                    netUserList.setModel(emptyListModel);
                    netUserListModel.clear();
                    userInfos.forEach(info -> {
                        updateCollection(info);
                        // 设置图片加载后重绘的事件
                        info.setInvokeLater(() -> {
                            updateRenderer(netUserList);
                            updateRenderer(collectionList);
                            netUserList.repaint();
                            collectionList.repaint();
                        });
                        netUserListModel.addElement(info);
                    });
                    netUserList.setModel(netUserListModel);
                    netUserBackwardButton.setEnabled(true);
                    netUserLeftBox.remove(netUserKeywordsPanelScrollPane);
                    if (netUserListModel.isEmpty()) {
                        netUserLeftBox.remove(netUserScrollPane);
                        netUserLeftBox.add(emptyHintPanel);
                    } else {
                        netUserLeftBox.remove(emptyHintPanel);
                        netUserLeftBox.add(netUserScrollPane);
                    }
                    netUserScrollPane.setVBarValue(0);
                    selectMusicHallDetail(TabIndex.NET_USER);
                } catch (Exception exception) {
                    UiErrors.handleResourceException(exception, THIS);
                }
            });
        });
        // 查看用户粉丝
        netUserFanMenuItem.addActionListener(e -> {
            NetUserInfo userInfo;
            int selectedIndex = getSelectedTab();
            if (selectedIndex == TabIndex.NET_USER) userInfo = netUserList.getSelectedValue();
            else userInfo = (NetUserInfo) collectionList.getSelectedValue();
            loadingAndRun(() -> {
                try {
                    clearRequestForUser();
                    // 获取用户粉丝
                    CommonResult<NetUserInfo> result = details.getUserFans(currFanUserUserInfo = userInfo, netUserCurrPage = 1, limit);
                    List<NetUserInfo> userInfos = result.data;
                    Integer total = result.total;
                    netUserMaxPage = PageUtil.totalPageAtLeastOne(total, limit);
                    // 标题
                    netUserTitleLabel.setLocalizedHtml(userInfo.getName(), I18n.getText("fanSuffix"));
                    netUserToolBar.removeAll();
                    netUserToolBar.add(CustomBox.createHorizontalGlue());
                    netUserToolBar.add(netUserTitleLabel);
                    netUserToolBar.add(CustomBox.createHorizontalGlue());
                    // 更新数量显示
                    netUserCountLabel.setFormattedText("paginationMsg", netUserCurrPage, netUserMaxPage);
                    netUserCountPanel.add(netUserCountLabel, netUserCountPanel.getComponentIndex(netUserCountLabel));
                    netUserLeftBox.add(netUserCountPanel);
                    netUserSourceComboBox.setVisible(false);
                    netUserPlayAllButton.setVisible(false);
                    netUserRecordTypeComboBox.setVisible(false);
                    netUserCountPanel.setVisible(true);
                    // 添加数据建议在更新数量显示之后，不然有时候会出现显示不出来的情况！
                    netUserList.setModel(emptyListModel);
                    netUserListModel.clear();
                    userInfos.forEach(info -> {
                        updateCollection(info);
                        // 设置图片加载后重绘的事件
                        info.setInvokeLater(() -> {
                            updateRenderer(netUserList);
                            updateRenderer(collectionList);
                            netUserList.repaint();
                            collectionList.repaint();
                        });
                        netUserListModel.addElement(info);
                    });
                    netUserList.setModel(netUserListModel);
                    netUserBackwardButton.setEnabled(true);
                    netUserLeftBox.remove(netUserKeywordsPanelScrollPane);
                    if (netUserListModel.isEmpty()) {
                        netUserLeftBox.remove(netUserScrollPane);
                        netUserLeftBox.add(emptyHintPanel);
                    } else {
                        netUserLeftBox.remove(emptyHintPanel);
                        netUserLeftBox.add(netUserScrollPane);
                    }
                    netUserScrollPane.setVBarValue(0);
                    selectMusicHallDetail(TabIndex.NET_USER);
                } catch (Exception exception) {
                    UiErrors.handleResourceException(exception, THIS);
                }
            });
        });
        // 复制名称
        netUserCopyNameMenuItem.addActionListener(e -> {
            NetResource resource;
            int selectedIndex = getSelectedTab();
            if (selectedIndex == TabIndex.NET_USER) resource = netUserList.getSelectedValue();
            else if (selectedIndex == TabIndex.PERSONAL) resource = collectionList.getSelectedValue();
            else resource = itemRecommendList.getSelectedValue();
            copyToClipboard(((NetUserInfo) resource).toSimpleString());
        });
        // 用户列表右键菜单项
        netUserPopupMenu.add(netUserOpenMenuItem);
        netUserPopupMenu.add(netUserPlayAllMenuItem);
        netUserPopupMenu.addSeparator();
        netUserPopupMenu.add(netUserCollectMenuItem);
        netUserPopupMenu.addSeparator();
        netUserPopupMenu.add(netUserPlaylistMenuItem);
        netUserPopupMenu.add(netUserAlbumMenuItem);
        netUserPopupMenu.add(netUserRadioMenuItem);
        netUserPopupMenu.add(netUserVideoMenuItem);
        netUserPopupMenu.addSeparator();
        netUserPopupMenu.add(netUserFollowMenuItem);
        netUserPopupMenu.add(netUserFanMenuItem);
        netUserPopupMenu.addSeparator();
        netUserPopupMenu.add(netUserCopyNameMenuItem);

        // 搜索历史面板
        // 清空搜索历史按钮
        netUserClearHistorySearchButton.addActionListener(e -> netUserHistorySearchInnerPanel2.removeAll());
        netUserClearHistorySearchButton.setPreferredSize(new HDDimension(30, 30));
        netUserClearHistorySearchButton.setToolTipText(I18n.getText("clearHistorySearchTip"));

        netUserHistorySearchLabel.setFont(Fonts.NORMAL_TITLE2);

        netUserHistorySearchInnerPanel1.setVisible(false);
        netUserHistorySearchInnerPanel1.add(netUserHistorySearchLabel);
        netUserHistorySearchInnerPanel1.add(netUserClearHistorySearchButton);
        netUserHistorySearchInnerPanel1.setBorder(new HDEmptyBorder(0, 20, 0, 20));
        netUserHistorySearchInnerPanel2.setBorder(new HDEmptyBorder(0, 20, 0, 20));
        netUserHistorySearchInnerPanel2.addContainerListener(new ContainerAdapter() {
            @Override
            public void componentAdded(ContainerEvent e) {
                netUserHistorySearchInnerPanel1.setVisible(true);
            }

            @Override
            public void componentRemoved(ContainerEvent e) {
                if (netUserHistorySearchInnerPanel2.getComponentCount() == 0)
                    netUserHistorySearchInnerPanel1.setVisible(false);
            }
        });

        // 关键词面板
        netUserKeywordsPanel.addSection(netUserHistorySearchPanel, netUserHistorySearchInnerPanel1,
                netUserHistorySearchInnerPanel2);
        netUserKeywordsPanelScrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);

        // 用户最佳大小
        netUserScrollPane.setPreferredSize(new HDDimension(200, 600));
        netUserLeftBox.add(netUserScrollPane);
    }

    // cursor 用于请求下一页数据
    private String commentCursor;
    private String mvCursor;

    // 获取评论
    private void getComments(NetResource resource, boolean first) {
        loadingAndRun(() -> {
            try {
                // 获取评论并显示评论列表
                CommonResult<NetCommentInfo> result = details.getComments(
                        currCommentResource = resource, (String) netCommentTypeComboBox.getSelectedItem(),
                        first ? netCommentCurrPage = 1 : netCommentCurrPage, commentLimit, first ? commentCursor = "" : commentCursor);
                List<NetCommentInfo> commentInfos = result.data;
                Integer total = result.total;
                commentCursor = result.cursor;
                netCommentMaxPage = PageUtil.totalPageAtLeastOne(total, commentLimit);
                // 更新标题和数量显示
                String s = null;
                if (resource instanceof NetMusicInfo) s = ((NetMusicInfo) resource).toSimpleString();
                else if (resource instanceof NetPlaylistInfo) s = ((NetPlaylistInfo) resource).toSimpleString();
                else if (resource instanceof NetAlbumInfo) s = ((NetAlbumInfo) resource).toSimpleString();
                else if (resource instanceof NetRadioInfo) s = ((NetRadioInfo) resource).toSimpleString();
                else if (resource instanceof NetMvInfo) s = ((NetMvInfo) resource).toSimpleString();
                else if (resource instanceof NetRankInfo) s = ((NetRankInfo) resource).toSimpleString();
                netCommentTitleLabel.setLocalizedHtml(s, I18n.getText("commentSuffix"));
                netCommentCountLabel.setFormattedText("paginationMsg", netCommentCurrPage, netCommentMaxPage);
                netCommentCountPanel.setVisible(true);
                // 添加数据建议在更新数量显示之后，不然有时候会出现显示不出来的情况！
                netCommentList.setModel(emptyListModel);
                netCommentListModel.clear();
                commentInfos.forEach(commentInfo -> {
                    // 设置图片加载后重绘的事件
                    commentInfo.setInvokeLater(() -> {
                        updateRenderer(netCommentList);
                        netCommentList.repaint();
                    });
                    netCommentListModel.addElement(commentInfo);
                });
                netCommentList.setModel(netCommentListModel);
                if (netCommentListModel.isEmpty()) {
                    netCommentBox.remove(netCommentScrollPane);
                    emptyHintPanelParent = emptyHintPanel.getParent();
                    netCommentBox.add(emptyHintPanel);
                } else {
                    netCommentBox.remove(emptyHintPanel);
                    netCommentBox.add(netCommentScrollPane);
                }
                if (first) {
                    // 删除 Tab 面板、歌词面板、乐谱面板，加入评论面板
                    globalPanel.remove(lyricViewPanel);
                    globalPanel.remove(tabbedPane);
                    globalPanel.remove(netSheetBox);
                    globalPanel.add(netCommentBox, BorderLayout.CENTER);
                    netCommentBox.repaint();
                    netSheetListModel.clear();
                    if (currPaneType == CenterPaneType.TAB || currPaneType == CenterPaneType.LYRIC)
                        lastPaneType = currPaneType;
                    currPaneType = CenterPaneType.COMMENT;
                    updatePlaybackControlMode(false, true);
                    refreshLyricListStyle();
                }
                netCommentScrollPane.scrollToTop();
            } catch (Exception exception) {
                UiErrors.handleResourceException(exception, THIS);
            }
        });
    }

    private Container emptyHintPanelParent;

    // 获取乐谱
    private void getSheets(NetMusicInfo info, boolean first) {
        loadingAndRun(() -> {
            try {
                // 获取乐谱并显示乐谱列表
                CommonResult<NetSheetInfo> result = details.getSheets(currSheetMusicInfo = info);
                List<NetSheetInfo> sheetInfos = result.data;
                netSheetCurrPage = netSheetMaxPage = 1;
                // 更新标题和数量显示
                netSheetTitleLabel.setLocalizedHtml(info.toSimpleString(), I18n.getText("sheetSuffix"));
                netSheetCountLabel.setFormattedText("paginationMsg", netSheetCurrPage, netSheetMaxPage);
                netSheetCountPanel.setVisible(true);
                // 添加数据建议在更新数量显示之后，不然有时候会出现显示不出来的情况！
                netSheetList.setModel(emptyListModel);
                netSheetListModel.clear();
                sheetInfos.forEach(SheetInfo -> {
                    // 设置图片加载后重绘的事件
                    SheetInfo.setInvokeLater(() -> {
                        updateRenderer(netSheetList);
                        netSheetList.repaint();
                    });
                    netSheetListModel.addElement(SheetInfo);
                });
                netSheetList.setModel(netSheetListModel);
                if (netSheetListModel.isEmpty()) {
                    netSheetBox.remove(netSheetScrollPane);
                    emptyHintPanelParent = emptyHintPanel.getParent();
                    netSheetBox.add(emptyHintPanel);
                } else {
                    netSheetBox.remove(emptyHintPanel);
                    netSheetBox.add(netSheetScrollPane);
                }
                if (first) {
                    // 删除 Tab 面板、歌词面板、评论面板，加入乐谱面板
                    globalPanel.remove(lyricViewPanel);
                    globalPanel.remove(tabbedPane);
                    globalPanel.remove(netCommentBox);
                    globalPanel.add(netSheetBox, BorderLayout.CENTER);
                    netSheetBox.repaint();
                    netCommentListModel.clear();
                    if (currPaneType == CenterPaneType.TAB || currPaneType == CenterPaneType.LYRIC)
                        lastPaneType = currPaneType;
                    currPaneType = CenterPaneType.SHEET;
                    updatePlaybackControlMode(false, true);
                    refreshLyricListStyle();
                }
                netSheetScrollPane.scrollToTop();
            } catch (Exception exception) {
                UiErrors.handleResourceException(exception, THIS);
            }
        });
    }

    // 初始化评论工具栏
    private void initNetCommentToolBar() {
        // 后退按钮事件
        netCommentBackwardButton.addActionListener(e -> {
            Runnable extraOperation = () -> {
                netCommentBackwardButton.transitionDrawBg(false);
                // 归还占有的空白提示面板
                if (emptyHintPanelParent != null) {
                    emptyHintPanelParent.add(emptyHintPanel);
                    emptyHintPanelParent = null;
                }
            };
            if (lastPaneType == CenterPaneType.TAB) toTabView(extraOperation);
            else if (lastPaneType == CenterPaneType.LYRIC) toLyricView(extraOperation);
        });
        // 添加评论类型
        netCommentTypeComboBox.addItem(I18n.getText("hotComment"));
        netCommentTypeComboBox.addItem(I18n.getText("newComment"));
        // 评论类型
        netCommentTypeComboBox.addItemListener(e -> {
            // 避免事件被处理 2 次！
            if (netCommentTypeComboBox.getItemCount() <= 1
                    || netCommentTypeComboBox.getSelectedItem() == null
                    || e.getStateChange() != ItemEvent.SELECTED) return;
            netCommentCurrPage = 1;
            getComments(currCommentResource, false);
        });
        // 刷新按钮事件
        netCommentRefreshButton.addActionListener(e -> {
            getComments(currCommentResource, false);
        });

        // 按钮大小限制
        HDDimension d = new HDDimension(30, 30);
        netCommentRefreshButton.setPreferredSize(d);
        // 帮助提示
        netCommentBackwardButton.setToolTipText(I18n.getText("backwardTip"));
        netCommentRefreshButton.setToolTipText(I18n.getText("refreshTip"));

        // 透明度
        netCommentCountLabel.setOpacity(0.5f);

        netCommentToolBar.setBorder(new HDEmptyBorder(0, 37, 0, 0));
        netCommentToolBar.add(netCommentBackwardButton);
        netCommentToolBar.add(CustomBox.createHorizontalGlue());
        netCommentToolBar.add(netCommentTitleLabel);
        netCommentToolBar.add(CustomBox.createHorizontalGlue());
        netCommentBox.add(netCommentToolBar);

        // 评论数量和当前歌曲标签
        netCommentCountPanel.add(netCommentTypeComboBox);
        netCommentPages.install(THIS, netCommentCountPanel, netCommentCountLabel, netCommentRefreshButton, () ->
                new PageControls.Page(netCommentCurrPage, netCommentMaxPage, page -> {
                    netCommentCurrPage = page;
                    getComments(currCommentResource, false);
                }));
        netCommentCountPanel.setMaximumSize(new HDDimension(Integer.MAX_VALUE, 30));
        netCommentCountPanel.setVisible(false);
        netCommentBox.add(netCommentCountPanel);
    }

    // 初始化在线评论列表
    private void initNetCommentList() {
        netCommentList.setModel(netCommentListModel);
        netCommentList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseReleased(MouseEvent e) {
                // 右键弹出菜单
                if (SwingUtilities.isRightMouseButton(e)) {
                    if (netCommentList.getModel().getSize() != 0) {
                        // 得到鼠标光标所在的选项并选中
                        int index = netCommentList.indexAt(e.getPoint());
                        if (index != -1 && !netCommentList.isSelectedIndex(index)
                                || netCommentList.isSelectedIndex(index) && netCommentList.getSelectedIndices().length == 1) {
                            netCommentList.setSelectedIndex(index);
                        }
                        netCommentSaveProfileMenuItem.setEnabled(netCommentList.getSelectedValue().hasProfileUrl());
                        netCommentPopupMenu.show(netCommentList, e.getX(), e.getY());
                    }
                }
            }
        });
        // 复制评论
        netCommentCopyMenuItem.addActionListener(e -> {
            NetCommentInfo commentInfo = netCommentList.getSelectedValue();
            copyToClipboard(commentInfo.toSimpleString());
        });
        // 导出用户头像
        netCommentSaveProfileMenuItem.addActionListener(e -> {
            NetCommentInfo commentInfo = netCommentList.getSelectedValue();
            if (!commentInfo.hasProfileUrl()) return;
            File output = PathChooser.saveFile(THIS, I18n.getText("saveImg"), null, Format.WRITE_IMAGE_TYPE_SUPPORTED);
            if (output != null) globalExecutor.execute(() -> ImageUtil.toFile(commentInfo.getProfileUrl(), output));
        });
        // 查看用户
        netCommentUserMenuItem.addActionListener(e -> {
            NetCommentInfo commentInfo = netCommentList.getSelectedValue();
            loadingAndRun(() -> {
                try {
                    clearRequestForUser();
                    // 获取评论用户
                    currUserCommentInfo = commentInfo;
                    CommonResult<NetUserInfo> result = details.getUserInfo(commentInfo.getSource(), commentInfo.getUserId());
                    List<NetUserInfo> userInfos = result.data;
                    netUserCurrPage = netUserMaxPage = 1;
                    // 标题
                    netUserTitleLabel.setText(I18n.getText("userCommented"));
                    netUserToolBar.removeAll();
                    netUserToolBar.add(CustomBox.createHorizontalGlue());
                    netUserToolBar.add(netUserTitleLabel);
                    netUserToolBar.add(CustomBox.createHorizontalGlue());
                    // 更新数量显示
                    netUserCountLabel.setFormattedText("paginationMsg", netUserCurrPage, netUserMaxPage);
                    netUserCountPanel.add(netUserCountLabel, netUserCountPanel.getComponentIndex(netUserCountLabel));
                    netUserLeftBox.add(netUserCountPanel);
                    netUserSourceComboBox.setVisible(false);
                    netUserPlayAllButton.setVisible(false);
                    netUserRecordTypeComboBox.setVisible(false);
                    netUserCountPanel.setVisible(true);
                    // 添加数据建议在更新数量显示之后，不然有时候会出现显示不出来的情况！
                    netUserList.setModel(emptyListModel);
                    netUserListModel.clear();
                    userInfos.forEach(userInfo -> {
                        updateCollection(userInfo);
                        // 设置图片加载后重绘的事件
                        userInfo.setInvokeLater(() -> {
                            updateRenderer(netUserList);
                            updateRenderer(collectionList);
                            netUserList.repaint();
                            collectionList.repaint();
                        });
                        netUserListModel.addElement(userInfo);
                    });
                    netUserList.setModel(netUserListModel);
                    netUserBackwardButton.setEnabled(true);
                    netUserLeftBox.remove(netUserKeywordsPanelScrollPane);
                    if (netUserListModel.isEmpty()) {
                        netUserLeftBox.remove(netUserScrollPane);
                        netUserLeftBox.add(emptyHintPanel);
                    } else {
                        netUserLeftBox.remove(emptyHintPanel);
                        netUserLeftBox.add(netUserScrollPane);
                    }
                    netUserScrollPane.setVBarValue(0);
                    netUserLeftBox.remove(userListBox);
                    selectMusicHallDetail(TabIndex.NET_USER);
                    toTabView(true);
                } catch (Exception exception) {
                    UiErrors.handleResourceException(exception, THIS);
                }
            });
        });
        // 查看用户歌单
        netCommentPlaylistMenuItem.addActionListener(e -> {
            NetCommentInfo commentInfo = netCommentList.getSelectedValue();
            loadingAndRun(() -> {
                try {
                    clearRequestForPlaylist();
                    // 搜索用户歌单
                    CommonResult<NetPlaylistInfo> result = details.getUserPlaylists(currPlaylistCommentInfo = commentInfo, netPlaylistCurrPage = 1, limit);
                    List<NetPlaylistInfo> playlistInfos = result.data;
                    Integer total = result.total;
                    netPlaylistMaxPage = PageUtil.totalPageAtLeastOne(total, limit);
                    // 标题
                    netPlaylistTitleLabel.setLocalizedHtml(commentInfo.getUsername(), I18n.getText("playlistSuffix"));
                    netPlaylistToolBar.removeAll();
                    netPlaylistToolBar.add(CustomBox.createHorizontalGlue());
                    netPlaylistToolBar.add(netPlaylistTitleLabel);
                    netPlaylistToolBar.add(CustomBox.createHorizontalGlue());
                    // 更新数量显示
                    netPlaylistCountLabel.setFormattedText("paginationMsg", netPlaylistCurrPage, netPlaylistMaxPage);
                    netPlaylistCountPanel.add(netPlaylistCountLabel, netPlaylistCountPanel.getComponentIndex(netPlaylistCountLabel));
                    netPlaylistLeftBox.add(netPlaylistCountPanel);
                    netPlaylistSourceComboBox.setVisible(false);
                    netPlaylistPlayAllButton.setVisible(false);
                    netPlaylistCountPanel.setVisible(true);
                    // 添加数据建议在更新数量显示之后，不然有时候会出现显示不出来的情况！
                    netPlaylistList.setModel(emptyListModel);
                    netPlaylistListModel.clear();
                    playlistInfos.forEach(playlistInfo -> {
                        updateCollection(playlistInfo);
                        // 设置图片加载后重绘的事件
                        playlistInfo.setInvokeLater(() -> {
                            updateRenderer(netPlaylistList);
                            updateRenderer(collectionList);
                            netPlaylistList.repaint();
                            collectionList.repaint();
                        });
                        netPlaylistListModel.addElement(playlistInfo);
                    });
                    netPlaylistList.setModel(netPlaylistListModel);
                    netPlaylistBackwardButton.setEnabled(true);
                    netPlaylistLeftBox.remove(netPlaylistKeywordsPanelScrollPane);
                    if (netPlaylistListModel.isEmpty()) {
                        netPlaylistLeftBox.remove(netPlaylistScrollPane);
                        netPlaylistLeftBox.add(emptyHintPanel);
                    } else {
                        netPlaylistLeftBox.remove(emptyHintPanel);
                        netPlaylistLeftBox.add(netPlaylistScrollPane);
                    }
                    netPlaylistScrollPane.setVBarValue(0);
                    netPlaylistLeftBox.remove(playlistListBox);
                    selectMusicHallDetail(TabIndex.NET_PLAYLIST);
                    toTabView(true);
                } catch (Exception exception) {
                    UiErrors.handleResourceException(exception, THIS);
                }
            });
        });
        // 查看用户专辑
        netCommentAlbumMenuItem.addActionListener(e -> {
            NetCommentInfo commentInfo = netCommentList.getSelectedValue();
            loadingAndRun(() -> {
                try {
                    clearRequestForAlbum();
                    // 搜索用户专辑并显示专辑列表
                    CommonResult<NetAlbumInfo> result = details.getUserAlbums(currAlbumCommentInfo = commentInfo, netAlbumCurrPage = 1, limit);
                    List<NetAlbumInfo> albumInfos = result.data;
                    Integer total = result.total;
                    netAlbumMaxPage = PageUtil.totalPageAtLeastOne(total, limit);
                    // 标题
                    netAlbumTitleLabel.setLocalizedHtml(commentInfo.getUsername(), I18n.getText("albumSuffix"));
                    netAlbumToolBar.removeAll();
                    netAlbumToolBar.add(CustomBox.createHorizontalGlue());
                    netAlbumToolBar.add(netAlbumTitleLabel);
                    netAlbumToolBar.add(CustomBox.createHorizontalGlue());
                    // 更新数量显示
                    netAlbumCountLabel.setFormattedText("paginationMsg", netAlbumCurrPage, netAlbumMaxPage);
                    netAlbumCountPanel.add(netAlbumCountLabel, netAlbumCountPanel.getComponentIndex(netAlbumCountLabel));
                    netAlbumLeftBox.add(netAlbumCountPanel);
                    netAlbumSourceComboBox.setVisible(false);
                    netAlbumPlayAllButton.setVisible(false);
                    netAlbumCountPanel.setVisible(true);
                    // 添加数据建议在更新数量显示之后，不然有时候会出现显示不出来的情况！
                    netAlbumList.setModel(emptyListModel);
                    netAlbumListModel.clear();
                    albumInfos.forEach(albumInfo -> {
                        updateCollection(albumInfo);
                        // 设置图片加载后重绘的事件
                        albumInfo.setInvokeLater(() -> {
                            updateRenderer(netAlbumList);
                            updateRenderer(collectionList);
                            netAlbumList.repaint();
                            collectionList.repaint();
                        });
                        netAlbumListModel.addElement(albumInfo);
                    });
                    netAlbumList.setModel(netAlbumListModel);
                    netAlbumBackwardButton.setEnabled(true);
                    netAlbumLeftBox.remove(netAlbumKeywordsPanelScrollPane);
                    if (netAlbumListModel.isEmpty()) {
                        netAlbumLeftBox.remove(netAlbumScrollPane);
                        netAlbumLeftBox.add(emptyHintPanel);
                    } else {
                        netAlbumLeftBox.remove(emptyHintPanel);
                        netAlbumLeftBox.add(netAlbumScrollPane);
                    }
                    netAlbumScrollPane.setVBarValue(0);
                    netAlbumLeftBox.remove(albumListBox);
                    selectMusicHallDetail(TabIndex.NET_ALBUM);
                    toTabView(true);
                } catch (Exception exception) {
                    UiErrors.handleResourceException(exception, THIS);
                }
            });
        });
        // 评论列表右键菜单项
        netCommentPopupMenu.add(netCommentCopyMenuItem);
        netCommentPopupMenu.addSeparator();
        netCommentPopupMenu.add(netCommentSaveProfileMenuItem);
        netCommentPopupMenu.addSeparator();
        netCommentPopupMenu.add(netCommentUserMenuItem);
        netCommentPopupMenu.add(netCommentPlaylistMenuItem);
        netCommentPopupMenu.add(netCommentAlbumMenuItem);

        // 评论最佳大小
        netCommentScrollPane.setPreferredSize(new HDDimension(200, 600));
        // 评论滚动速度
        netCommentBox.setBorder(new HDEmptyBorder(0, 10, 0, 10));
        netCommentBox.add(netCommentScrollPane);
    }

    // 初始化乐谱工具栏
    private void initNetSheetToolBar() {
        // 后退按钮事件
        netSheetBackwardButton.addActionListener(e -> {
            Runnable extraOperation = () -> {
                netSheetBackwardButton.transitionDrawBg(false);
                // 归还占有的空白提示面板
                if (emptyHintPanelParent != null) {
                    emptyHintPanelParent.add(emptyHintPanel);
                    emptyHintPanelParent = null;
                }
            };
            if (lastPaneType == CenterPaneType.TAB) toTabView(extraOperation);
            else if (lastPaneType == CenterPaneType.LYRIC) toLyricView(extraOperation);
        });
        // 刷新按钮事件
        netSheetRefreshButton.addActionListener(e -> {
            getSheets(currSheetMusicInfo, false);
        });

        // 按钮大小限制
        HDDimension d = new HDDimension(30, 30);
        netSheetRefreshButton.setPreferredSize(d);
        // 帮助提示
        netSheetBackwardButton.setToolTipText(I18n.getText("backwardTip"));
        netSheetRefreshButton.setToolTipText(I18n.getText("refreshTip"));

        // 透明度
        netSheetCountLabel.setOpacity(0.5f);

        netSheetToolBar.setBorder(new HDEmptyBorder(0, 37, 0, 0));
        netSheetToolBar.add(netSheetBackwardButton);
        netSheetToolBar.add(CustomBox.createHorizontalGlue());
        netSheetToolBar.add(netSheetTitleLabel);
        netSheetToolBar.add(CustomBox.createHorizontalGlue());
        netSheetBox.add(netSheetToolBar);

        // 乐谱数量和当前歌曲标签
        netSheetPages.install(THIS, netSheetCountPanel, netSheetCountLabel, netSheetRefreshButton, () ->
                new PageControls.Page(netSheetCurrPage, netSheetMaxPage, page -> {
                    netSheetCurrPage = page;
                    getSheets(currSheetMusicInfo, false);
                }));
        netSheetCountPanel.setMaximumSize(new HDDimension(Integer.MAX_VALUE, 30));
        netSheetCountPanel.setVisible(false);
        netSheetBox.add(netSheetCountPanel);
    }

    // 初始化在线乐谱列表
    private void initNetSheetList() {
        netSheetList.setHorizontalCardLayout();
        netSheetList.setModel(netSheetListModel);
        netSheetList.on(ListAction.PLAY, () -> netSheetBrowseMenuItem.doClick());
        netSheetList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseReleased(MouseEvent e) {
                // 鼠标左键双击打开乐谱
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
                    netSheetBrowseMenuItem.doClick();
                }
                // 右键弹出菜单
                else if (SwingUtilities.isRightMouseButton(e)) {
                    if (netSheetList.getModel().getSize() != 0) {
                        // 得到鼠标光标所在的选项并选中
                        int index = netSheetList.indexAt(e.getPoint());
                        if (index != -1 && !netSheetList.isSelectedIndex(index)
                                || netSheetList.isSelectedIndex(index) && netSheetList.getSelectedIndices().length == 1) {
                            netSheetList.setSelectedIndex(index);
                        }
                        netSheetPopupMenu.show(netSheetList, e.getX(), e.getY());
                    }
                }
            }
        });
        // 查看乐谱
        netSheetBrowseMenuItem.addActionListener(e -> {
            try {
                NetSheetInfo sheetInfo = netSheetList.getSelectedValue();
                if (sheetInfo == null) return;
//                CommonResult<String> results = MusicServerUtils.getSheetImgUrls(sheetInfo);
//                List<String> imgUrls = results.data;
//                Integer total = results.total;
//                if (imgUrls.isEmpty()) {
//                    new TipDialog(THIS, NO_IMG_MSG).showDialog();
//                    return;
//                }
                imageViewDialog = new ImageViewDialog(THIS, 30) {
                    @Override
                    public CommonResult<String> requestImgUrls(int pn, int limit, String cursor) {
                        return details.getSheetImgUrls(sheetInfo);
                    }

                    @Override
                    public void requestFailed() {
                        new TipDialog(THIS, I18n.getText("noImgMsg")).showDialog();
                    }
                };
                imageViewDialog.showDialog();
                imageViewDialog = null;
            } catch (Exception exception) {
                UiErrors.handleResourceException(exception, THIS);
            }
        });
        // 复制乐谱名称
        netSheetCopyNameMenuItem.addActionListener(e -> {
            NetSheetInfo sheetInfo = netSheetList.getSelectedValue();
            copyToClipboard(sheetInfo.toString());
        });
        // 乐谱列表右键菜单项
        netSheetPopupMenu.add(netSheetBrowseMenuItem);
        netSheetPopupMenu.addSeparator();
        netSheetPopupMenu.add(netSheetCopyNameMenuItem);

        // 乐谱最佳大小
        netSheetScrollPane.setPreferredSize(new HDDimension(200, 600));
        // 乐谱滚动速度
        netSheetBox.setBorder(new HDEmptyBorder(0, 10, 0, 10));
        netSheetBox.add(netSheetScrollPane);
    }

    // 空结果和搜索列表共用分页，打开资源详情后切换到其中的曲目页。
    private boolean isCatalogList(Container content, Component list) {
        int count = content.getComponentCount();
        if (count == 0) return true;
        Component last = content.getComponent(count - 1);
        return last == list || last == emptyHintPanel;
    }

    // 详情列表保留自己的分页状态，分类页由推荐控制器加载。
    private void recommendGoPage(int page) {
        if (recommendBackwardButton.isEnabled()) recommendItemListBox.goToPage(page);
        else recommendationPage.goTo(page);
    }

    // 统一维护十个推荐分类的选中状态和请求入口。
    private <T extends NetResource> void bindRecommendation(NavigationButton button, RecommendationPage.Section<T> section,
                                                            BiConsumer<Integer, CommonResult<? extends T>> show) {
        button.addActionListener(e -> {
            if (currRecommendTab == section.id) return;
            currRecommendTab = section.id;
            updateTabButtonTheme();
            recommendationPage.select(section, show);
        });
    }

    // 离线构造完整模型再交给视图，避免逐项触发布局和重绘。
    private void showRecommendedCards(int page, CommonResult<? extends NetResource> result) {
        DefaultListModel<NetResource> model = new DefaultListModel<>();
        for (NetResource item : result.data) {
            int index = model.size();
            updateCollection(item);
            item.setInvokeLater(() -> SwingUtilities.invokeLater(() -> {
                ListModel<NetResource> displayed = itemRecommendList.getModel();
                if (index >= displayed.getSize() || displayed.getElementAt(index) != item) return;
                updateRenderer(itemRecommendList);
                updateRenderer(collectionList);
                itemRecommendList.repaint();
                collectionList.repaint();
            }));
            model.addElement(item);
        }
        itemRecommendList.setModel(model);
        showRecommendationResult(page, result, itemRecommendScrollPane);
    }

    // 歌曲和节目共用播放列表，切回推荐页面时恢复该模型。
    private void showRecommendedMusic(int page, CommonResult<? extends NetMusicInfo> result) {
        netMusicList.setModel(emptyListModel);
        netMusicRecommendListModel.clear();
        result.data.forEach(netMusicRecommendListModel::addElement);
        netMusicList.setModel(netMusicRecommendListModel);
        showRecommendationResult(page, result, netMusicScrollPane);
    }

    private void showRecommendationResult(int page, CommonResult<?> result, CustomScrollPane scroll) {
        netRecommendCurrPage = page;
        netRecommendMaxPage = PageUtil.totalPageAtLeastOne(result.total, limit);
        updateRecommendPageLabel(page, netRecommendMaxPage);
        recommendCountPanel.setVisible(true);
        recommendLeftBox.remove(itemRecommendScrollPane);
        recommendLeftBox.remove(netMusicScrollPane);
        recommendLeftBox.remove(emptyHintPanel);
        recommendLeftBox.remove(musicRecommendToolBar);
        recommendLeftBox.add(result.data.isEmpty() ? emptyHintPanel : scroll);
        scroll.scrollToTop();
        recommendLeftBox.revalidate();
        recommendLeftBox.repaint();
    }

    // 更新推荐页码并重新计算数量栏布局
    private void updateRecommendPageLabel(int page, int maxPage) {
        recommendCountLabel.setFormattedText("paginationMsg", page, maxPage);
        recommendCountPanel.revalidate();
    }

    // 初始化推荐工具条
    private void initRecommendToolBar() {
        // 推荐后退按钮事件
        recommendBackwardButton.addActionListener(e -> {
            recommendBackwardButton.transitionDrawBg(false);
            // 返回到歌单/专辑/歌手/电台
            // 先清空在线音乐列表
            ((DefaultListModel) netMusicList.getModel()).clear();
            // 从在线音乐列表切换回歌单/专辑/歌手/电台列表
            netRecommendTagComboBox.setVisible(recommendationPage.hasTags());
            netRecommendPlayAllButton.setVisible(false);
            recommendLeftBox.remove(recommendItemListBox);
            recommendLeftBox.remove(musicRecommendToolBar);
            recommendLeftBox.add(recommendCountPanel);
            recommendLeftBox.add(itemRecommendScrollPane);
            // 添加回推荐工具栏，不需要加载更多才删除之前的工具栏
            recommendLeftBox.remove(musicRecommendToolBar);
            recommendLeftBox.add(recommendToolBar, 0);
            // 更新歌单/专辑/歌手/电台数量显示
            updateRecommendPageLabel(netRecommendCurrPage, netRecommendMaxPage);
            recommendBackwardButton.setEnabled(false);
            netRecommendSourceComboBox.setVisible(true);
            netRecommendSortTypeComboBox.setVisible(false);
            // 切换后一定要刷新！
            recommendLeftBox.repaint();
        });

        // 播放全部
        netRecommendPlayAllButton.addActionListener(e -> {
            NetResource resource = itemRecommendList.getSelectedValue();
            if (resource instanceof NetPlaylistInfo) netPlaylistPlayAllButton.doClick();
            else if (resource instanceof NetAlbumInfo) netAlbumPlayAllButton.doClick();
            else if (resource instanceof NetArtistInfo) netArtistPlayAllButton.doClick();
            else if (resource instanceof NetRadioInfo) netRadioPlayAllButton.doClick();
        });
        netRecommendRefreshButton.addActionListener(e -> recommendGoPage(
                recommendBackwardButton.isEnabled() ? netMusicInRecommendCurrPage : netRecommendCurrPage));

        bindRecommendation(playlistRecommendButton, RecommendationPage.RECOMMEND_PLAYLIST, this::showRecommendedCards);
        bindRecommendation(highQualityPlaylistButton, RecommendationPage.HIGH_QUALITY_PLAYLIST, this::showRecommendedCards);
        this.<NetMusicInfo>bindRecommendation(hotMusicButton, RecommendationPage.HOT_MUSIC, this::showRecommendedMusic);
        this.<NetMusicInfo>bindRecommendation(newMusicButton, RecommendationPage.NEW_MUSIC, this::showRecommendedMusic);
        bindRecommendation(newAlbumRecommendButton, RecommendationPage.NEW_ALBUM, this::showRecommendedCards);
        bindRecommendation(artistListRecommendButton, RecommendationPage.ARTIST_LIST, this::showRecommendedCards);
        bindRecommendation(newRadioRecommendButton, RecommendationPage.NEW_RADIO, this::showRecommendedCards);
        bindRecommendation(hotRadioRecommendButton, RecommendationPage.HOT_RADIO, this::showRecommendedCards);
        this.<NetMusicInfo>bindRecommendation(programRecommendButton, RecommendationPage.RECOMMEND_PROGRAM, this::showRecommendedMusic);
        bindRecommendation(mvRecommendButton, RecommendationPage.RECOMMEND_MV, this::showRecommendedCards);
        recommendBackwardButton.setEnabled(false);
        // 按钮不可见
        netRecommendTagComboBox.setVisible(false);
        netRecommendSortTypeComboBox.setVisible(false);
        netRecommendPlayAllButton.setVisible(false);
        // 控制按钮大小
        HDDimension d = new HDDimension(30, 30);
        netRecommendRefreshButton.setPreferredSize(d);
        // 提示语
        recommendBackwardButton.setToolTipText(I18n.getText("backwardTip"));
        netRecommendPlayAllButton.setToolTipText(I18n.getText("playAllTip"));
        netRecommendRefreshButton.setToolTipText(I18n.getText("refreshTip"));

        netRecommendPlayAllButton.setIconTextGap(ScaleUtil.scale(5));

        // 透明度
        recommendCountLabel.setOpacity(0.5f);

        initSecondaryNavigation(recommendLeftBox, recommendToolBar, playlistRecommendButton, highQualityPlaylistButton,
                hotMusicButton, newMusicButton, newAlbumRecommendButton, artistListRecommendButton,
                newRadioRecommendButton, hotRadioRecommendButton, programRecommendButton, mvRecommendButton);

        // 推荐歌单/专辑中歌曲的工具栏，暂时不放入
        musicRecommendToolBar.add(recommendBackwardButton);
        musicRecommendToolBar.add(CustomBox.createHorizontalGlue());

        recommendationPage.bindFilters();

        netRecommendSortTypeComboBox.addItem(I18n.getText("ascend"));
        netRecommendSortTypeComboBox.addItem(I18n.getText("descend"));
        // 电台排序类型切换事件
        netRecommendSortTypeComboBox.addItemListener(e -> {
            // 避免事件被处理 2 次！
            if (e.getStateChange() != ItemEvent.SELECTED) return;
            netMusicInRecommendCurrPage = 1;
            netRecommendRefreshButton.doClick();
        });

        // 数量标签
        recommendCountPanel.add(netRecommendSourceComboBox);
        recommendCountPanel.add(netRecommendTagComboBox);
        recommendCountPanel.add(netRecommendSortTypeComboBox);
        recommendCountPanel.add(netRecommendPlayAllButton);
        netRecommendPages.install(THIS, recommendCountPanel, recommendCountLabel, netRecommendRefreshButton, () -> recommendBackwardButton.isEnabled()
                ? new PageControls.Page(netMusicInRecommendCurrPage, netMusicInRecommendMaxPage, this::recommendGoPage)
                : new PageControls.Page(netRecommendCurrPage, netRecommendMaxPage, this::recommendGoPage));
        recommendCountPanel.setMaximumSize(new HDDimension(Integer.MAX_VALUE, 30));
        recommendCountPanel.setVisible(false);
        recommendLeftBox.add(recommendCountPanel);
    }

    // 初始化推荐歌单/专辑/歌手/电台列表
    private void initItemRecommendList() {
        itemRecommendList.setHorizontalCardLayout();
        openRecommendItemAction = () -> {
            NetResource resource = itemRecommendList.getSelectedValue();
            if (resource == null) return;
            // 打开的是 MV
            if (resource instanceof NetMvInfo) {
                playMv(MvCompSourceType.MV_RECOMMEND_LIST);
                return;
            }
            // 检查收藏按钮
            checkDescriptionCollectionStatus(recommendItemDescriptionCollectionButton, resource);
            DefaultListModel<NetMusicInfo> model;
            if (resource instanceof NetPlaylistInfo) model = netMusicListForPlaylistRecommendModel;
            else if (resource instanceof NetAlbumInfo) model = netMusicListForAlbumRecommendModel;
            else if (resource instanceof NetArtistInfo) model = netMusicListForArtistRecommendModel;
            else if (resource instanceof NetRadioInfo) model = netMusicListForRadioRecommendModel;
            else return;
            openResourcePage(recommendItemListBox, resource, itemRecommendList, model,
                    netRecommendSortTypeComboBox::getSelectedIndex, recommendCountPanel, (number, pages) -> {
                        netMusicInRecommendCurrPage = number;
                        netMusicInRecommendMaxPage = pages;
                        updateRecommendPageLabel(number, pages);
                    }, () -> {
                        recommendLeftBox.remove(itemRecommendScrollPane);
                        recommendLeftBox.add(recommendItemListBox);
                        recommendLeftBox.add(musicRecommendToolBar, 0);
                        recommendLeftBox.remove(recommendToolBar);
                        recommendBackwardButton.setEnabled(true);
                        netRecommendSourceComboBox.setVisible(false);
                        netRecommendSortTypeComboBox.setVisible(resource instanceof NetRadioInfo && ((NetRadioInfo) resource).fromXM());
                        netRecommendPlayAllButton.setVisible(true);
                        netRecommendTagComboBox.setVisible(false);
                        recommendLeftBox.revalidate();
                        recommendLeftBox.repaint();
                    });
        };
        itemRecommendList.on(ListAction.PLAY, openRecommendItemAction);
        itemRecommendList.on(ListAction.FAVORITE, () -> toggleCardFavorite(itemRecommendList.getSelectedValue()));
        itemRecommendList.on(ListAction.PLAY_ALL, () -> playCard(itemRecommendList.getSelectedValue()));
        itemRecommendList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseReleased(MouseEvent e) {
                // 鼠标左键双击打开歌单/专辑/歌手/电台/MV
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
                    openRecommendItemAction.run();
                }

                // 右键推荐列表
                else if (SwingUtilities.isRightMouseButton(e)) {
                    if (itemRecommendList.getModel().getSize() == 0) return;
                    // 得到鼠标光标所在的选项并选中
                    int index = itemRecommendList.indexAt(e.getPoint());
                    if (index == -1) return;
                    if (!itemRecommendList.isSelectedIndex(index)) itemRecommendList.setSelectedIndex(index);
                    NetResource resource = itemRecommendList.getSelectedValue();
                    CustomMenuItem menuItem = null;
                    if (resource instanceof NetPlaylistInfo) menuItem = netPlaylistCollectMenuItem;
                    else if (resource instanceof NetAlbumInfo) menuItem = netAlbumCollectMenuItem;
                    else if (resource instanceof NetArtistInfo) menuItem = netArtistCollectMenuItem;
                    else if (resource instanceof NetRadioInfo) menuItem = netRadioCollectMenuItem;
                    else if (resource instanceof NetMvInfo) menuItem = netMvCollectMenuItem;
                    if (hasBeenCollected(resource)) {
                        menuItem.setIcon(ThemeIcon.dye(cancelCollectionMenuItemIcon, ThemeManager.target().icon));
                        menuItem.setText(I18n.getText("collectedMenuItem"));
                    } else {
                        menuItem.setIcon(ThemeIcon.dye(collectMenuItemIcon, ThemeManager.target().icon));
                        menuItem.setText(I18n.getText("collectMenuItem"));
                    }

                    if (currRecommendTab == RecommendTabIndex.PLAYLIST_RECOMMEND
                            || currRecommendTab == RecommendTabIndex.HIGH_QUALITY_PLAYLIST_RECOMMEND) {
                        netPlaylistPopupMenu.show(itemRecommendList, e.getX(), e.getY());
                    } else if (currRecommendTab == RecommendTabIndex.NEW_ALBUM_RECOMMEND) {
                        netAlbumPopupMenu.show(itemRecommendList, e.getX(), e.getY());
                    } else if (currRecommendTab == RecommendTabIndex.ARTIST_LIST_RECOMMEND) {
                        netArtistPopupMenu.show(itemRecommendList, e.getX(), e.getY());
                    } else if (currRecommendTab == RecommendTabIndex.HOT_RADIO_RECOMMEND
                            || currRecommendTab == RecommendTabIndex.NEW_RADIO_RECOMMEND) {
                        netRadioPopupMenu.show(itemRecommendList, e.getX(), e.getY());
                    } else if (currRecommendTab == RecommendTabIndex.MV_RECOMMEND) {
                        netMvPopupMenu.show(itemRecommendList, e.getX(), e.getY());
                    }
                }
            }
        });
        // 最佳大小
        itemRecommendScrollPane.setPreferredSize(new HDDimension(200, 3000));
        recommendLeftBox.add(itemRecommendScrollPane);
    }

    // 判断标签是不是可以显示
    // 初始化下载工具条
    private void initDownloadToolBar() {
        // 重新开始选中任务
        restartSelectedTasksButton.addActionListener(e -> downloadList.runAction(ListAction.RETRY));
        // 取消选中任务
        cancelSelectedTasksButton.addActionListener(e -> downloadList.runAction(ListAction.CANCEL));
        // 删除选中任务
        removeSelectedTasksButton.addActionListener(e -> removeTaskMenuItem.doClick());
        // 重新开始全部任务
        restartAllTasksButton.addActionListener(e -> {
            ConfirmDialog dialog = new ConfirmDialog(this, I18n.getText("askRestartAllTasksMsg"), I18n.getText("yes"), I18n.getText("no"));
            dialog.showDialog();
            if (dialog.getResponse() == ConfirmDialogOptions.YES) {
                Enumeration<Task> tasks = downloadListModel.elements();
                while (tasks.hasMoreElements()) {
                    Task task = tasks.nextElement();
                    if (!task.isProcessing()) startDownload(task);
                }
            }
        });
        // 取消全部任务
        cancelAllTasksButton.addActionListener(e -> {
            ConfirmDialog dialog = new ConfirmDialog(this, I18n.getText("askCancelAllTasksMsg"), I18n.getText("yes"), I18n.getText("no"));
            dialog.showDialog();
            if (dialog.getResponse() == ConfirmDialogOptions.YES) {
                Enumeration<Task> tasks = downloadListModel.elements();
                while (tasks.hasMoreElements()) {
                    Task task = tasks.nextElement();
                    if (task.isProcessing()) task.stop();
                }
            }
        });
        // 删除全部任务
        removeAllTasksButton.addActionListener(e -> {
            ConfirmDialog dialog = new ConfirmDialog(this, I18n.getText("askRemoveAllTasksMsg"), I18n.getText("yes"), I18n.getText("no"));
            dialog.showDialog();
            if (dialog.getResponse() == ConfirmDialogOptions.YES) {
                downloadListModel.clear();
                new TipDialog(THIS, I18n.getText("clearSuccessMsg")).showDialog();
            }
        });

        // 标签间距
        taskCountLabel.setBorder(new HDEmptyBorder(0, 10, 0, 0));
        // 帮助提示
        restartSelectedTasksButton.setToolTipText(I18n.getText("restartSelectedTasksTip"));
        cancelSelectedTasksButton.setToolTipText(I18n.getText("cancelSelectedTasksTip"));
        removeSelectedTasksButton.setToolTipText(I18n.getText("removeSelectedTasksTip"));
        restartAllTasksButton.setToolTipText(I18n.getText("restartAllTasksTip"));
        cancelAllTasksButton.setToolTipText(I18n.getText("cancelAllTasksTip"));
        removeAllTasksButton.setToolTipText(I18n.getText("removeAllTasksTip"));

        // 透明度
        taskCountLabel.setOpacity(0.5f);

        downloadToolBar.add(restartSelectedTasksButton);
        downloadToolBar.add(restartAllTasksButton);
        downloadToolBar.add(cancelSelectedTasksButton);
        downloadToolBar.add(cancelAllTasksButton);
        downloadToolBar.add(removeSelectedTasksButton);
        downloadToolBar.add(removeAllTasksButton);
        taskFilter.addItem(I18n.getText("all"));
        int[] states = {TaskStatus.RUNNING, TaskStatus.WAITING, TaskStatus.FINISHED, TaskStatus.FAILED, TaskStatus.INTERRUPTED};
        for (int state : states) taskFilter.addItem(TaskStatus.NAMES[state]);
        taskFilter.addActionListener(e -> {
            int index = taskFilter.getSelectedIndex();
            downloadList.filter(index <= 0 ? -1 : states[index - 1]);
        });
        downloadToolBar.add(taskFilter);
        downloadToolBar.add(taskCountLabel);
        // 加胶水让工具栏左对齐
        downloadToolBar.add(CustomBox.createHorizontalGlue());
        downloadLeftBox.add(downloadToolBar);
    }

    // 初始化下载列表
    private void initDownloadList() {
        ListDataListener countListener = new ListDataListener() {
            @Override
            public void intervalAdded(ListDataEvent e) {
                int size = downloadListModel.size();
                taskCountLabel.setFormattedText("totalMsg", size);
                if (size == 1) {
                    downloadLeftBox.remove(emptyHintPanel);
                    downloadLeftBox.add(downloadListScrollPane);
                    downloadLeftBox.repaint();
                }
            }

            @Override
            public void intervalRemoved(ListDataEvent e) {
                int size = downloadListModel.size();
                taskCountLabel.setFormattedText("totalMsg", size);
                if (size == 0) {
                    downloadLeftBox.remove(downloadListScrollPane);
                    downloadLeftBox.add(emptyHintPanel);
                    downloadLeftBox.repaint();
                }
            }

            @Override
            public void contentsChanged(ListDataEvent e) {

            }
        };
        downloadListModel.addListDataListener(countListener);
        downloadList.showTasks();
        downloadList.setAvailableWhen(ListAction.CANCEL, () -> downloadList.getSelectedValuesList().stream().anyMatch(Task::isProcessing));
        downloadList.setAvailableWhen(ListAction.RETRY, () -> downloadList.getSelectedValuesList().stream().anyMatch(t -> !t.isProcessing()));
        downloadList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseReleased(MouseEvent e) {
                // 鼠标左键双击播放
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
                    downloadPlayMenuItem.doClick();
                }
                // 鼠标右键弹出菜单
                if (SwingUtilities.isRightMouseButton(e)) {
                    if (downloadList.getModel().getSize() != 0) {
                        // 得到鼠标光标所在的选项并选中
                        int index = downloadList.indexAt(e.getPoint());
                        if (index != -1 && !downloadList.isSelectedIndex(index)
                                || downloadList.isSelectedIndex(index) && downloadList.getSelectedIndices().length == 1) {
                            downloadList.setSelectedIndex(index);
                        }
                        // 多选任务时，只要有一个任务满足条件就启用
                        List<Task> tasks = downloadList.getSelectedValuesList();
                        cancelTaskMenuItem.setEnabled(false);
                        restartTaskMenuItem.setEnabled(false);
                        Task t = tasks.get(0);
                        downloadNextPlayMenuItem.setEnabled(t.isMusic());
                        downloadEditInfoMenuItem.setEnabled(t.isFinished() && t.isMusic()
                                && (t.isMp3() || t.isFlac()));
                        for (Task task : tasks) {
                            if (task.isProcessing()) cancelTaskMenuItem.setEnabled(true);
                            else restartTaskMenuItem.setEnabled(true);
                            if (cancelTaskMenuItem.isEnabled() && restartTaskMenuItem.isEnabled()) break;
                        }
                        downloadPopupMenu.show(downloadList, e.getX(), e.getY());
                    }
                }
            }
        });
        // 播放菜单项
        downloadList.bind(ListAction.PLAY, downloadPlayMenuItem, () -> {
            Task task = downloadList.getSelectedValue();
            if (task == null) return;
            if (task.isFinished()) {
                if (task.isMusic()) requestPlayback(downloadList, false);
                else playMv(MvCompSourceType.DOWNLOAD_LIST);
            } else {
                new TipDialog(THIS, I18n.getText("waitForTaskCompletedMsg")).showDialog();
            }
        });
        // 下一首播放
        downloadNextPlayMenuItem.addActionListener(e -> nextPlay(downloadList));
        // 打开文件所在位置菜单项
        downloadList.bind(ListAction.LOCATE, downloadLocateFileMenuItem, () -> {
            Task task = downloadList.getSelectedValue();
            if (task == null) return;
            File file = new File(task.getDest()).getAbsoluteFile();
            File directory = file.getParentFile();
            if (file.exists()) DesktopUtil.explore(file);
            else if (directory != null && directory.isDirectory()) DesktopUtil.explore(directory);
            else
                DesktopUtil.explore(new File(task.isMusic() ? SimplePath.downloadMusicPath : SimplePath.downloadMvPath));
        });
        // 编辑歌曲信息菜单项
        downloadEditInfoMenuItem.addActionListener(e -> {
            Task task = downloadList.getSelectedValue();
            if (task.isMusic()) {
                AudioFile file = new AudioFile(task.getDest());
                if (file.exists()) {
                    MediaUtil.fillAudioFileInfo(file);
                    editInfo(file);
                } else new TipDialog(THIS, I18n.getText("fileNotFoundMsg")).showDialog();
            }
        });
        // 取消任务菜单项
        downloadList.bind(ListAction.CANCEL, cancelTaskMenuItem, () -> {
            List<Task> tasks = downloadList.getSelectedValuesList();
            for (Task task : tasks) {
                if (task.isProcessing()) task.stop();
            }
        });
        // 重新开始任务菜单项
        downloadList.bind(ListAction.RETRY, restartTaskMenuItem, () -> {
            List<Task> tasks = downloadList.getSelectedValuesList();
            for (Task task : tasks) {
                if (!task.isProcessing()) startDownload(task);
            }
        });
        // 删除任务菜单项
        downloadList.bind(ListAction.REMOVE, removeTaskMenuItem, () -> {
            List<Task> tasks = downloadList.getSelectedValuesList();
            if (tasks.isEmpty()) return;
            ConfirmDialog dialog = new ConfirmDialog(this, I18n.getText("askRemoveSelectedTasksMsg"), I18n.getText("yes"), I18n.getText("no"), true, I18n.getText("askRemoveFileMsg"));
            dialog.showDialog();
            if (dialog.getResponse() != ConfirmDialogOptions.YES) return;
            boolean checked = dialog.isChecked();
            downloadList.setModel(emptyListModel);
            for (Task task : tasks) {
                if (task.isProcessing()) task.stop();
                downloadListModel.removeElement(task);
                if (!checked) continue;
                // 删除歌词文件
                String dest = task.getDest();
                if (task.isMusic()) {
                    AudioFile audioFile = new AudioFile(dest);
                    FileUtil.delete(audioFile.toLyricFile());
                    FileUtil.delete(audioFile.toLmlFile());
                    // 卸载正在播放的文件
                    if (player.loadedAudioFile(audioFile)) unload();
                }
                FileUtil.delete(dest);
            }
            downloadList.showTasks();
            new TipDialog(THIS, I18n.getText("removeSuccessMsg")).showDialog();
        });

        downloadPopupMenu.add(downloadPlayMenuItem);
        downloadPopupMenu.add(downloadNextPlayMenuItem);
        downloadPopupMenu.addSeparator();
        downloadPopupMenu.add(downloadLocateFileMenuItem);
        downloadPopupMenu.add(downloadEditInfoMenuItem);
        downloadPopupMenu.addSeparator();
        downloadPopupMenu.add(cancelTaskMenuItem);
        downloadPopupMenu.add(restartTaskMenuItem);
        downloadPopupMenu.add(removeTaskMenuItem);

        downloadHeaderPanel = new ListHeader(downloadList, null,
                downloadIconHeaderLabel, downloadNameHeaderLabel, downloadTypeHeaderLabel,
                downloadSizeHeaderLabel, downloadProgressHeaderLabel, downloadPercentHeaderLabel, downloadStatusHeaderLabel);
        downloadListScrollPane.setColumnHeaderView(downloadHeaderPanel);

        // 最佳大小
        downloadListScrollPane.setPreferredSize(new HDDimension(600, 300));
        downloadLeftBox.add(downloadListScrollPane);
    }

    // 初始化播放队列工具条
    private void initPlayQueueToolBar() {
        // 从播放队列删除
        playQueueRemoveToolButton.addActionListener(e -> {
            List<MusicResource> selectedValues = playQueue.getSelectedValuesList();
            if (!selectedValues.isEmpty()) {
                ConfirmDialog confirmDialog = new ConfirmDialog(THIS,
                        I18n.getText("askRemoveSongsFromPlayQueueMsg"), I18n.getText("yes"), I18n.getText("no"));
                confirmDialog.showDialog();
                int response = confirmDialog.getResponse();
                // 删除选中的歌曲
                if (response == ConfirmDialogOptions.YES) {
                    int[] indices = playQueue.getSelectedIndices();
                    preloader.discard();
                    playQueue.setModel(emptyListModel);
                    for (int i = indices.length - 1; i >= 0; i--) {
                        int index = indices[i];
                        if (index == currSong && player.loadedMusicResource()) unload();
                        else if (index < currSong) currSong--;
                        playQueueModel.remove(index);
                    }
                    playQueue.setModel(playQueueModel);
                    playback.queue.clear();
                    new TipDialog(THIS, I18n.getText("removeSuccessMsg")).showDialog();
                }
            }
        });
        // 清空播放队列
        playQueueClearToolButton.addActionListener(e -> {
            ConfirmDialog confirmDialog = new ConfirmDialog(THIS, I18n.getText("askClearPlayQueueMsg"), I18n.getText("yes"), I18n.getText("no"));
            confirmDialog.showDialog();
            int response = confirmDialog.getResponse();
            if (response == ConfirmDialogOptions.YES) {
                if (!player.isEmpty()) unload();
                playQueueModel.clear();
                updateCurrSong();
                new TipDialog(THIS, I18n.getText("clearSuccessMsg")).showDialog();
            }
        });
        // 去重
        playQueueDuplicateToolButton.addActionListener(e -> {
            ConfirmDialog confirmDialog = new ConfirmDialog(THIS, I18n.getText("askDuplicateMsg"), I18n.getText("yes"), I18n.getText("no"));
            confirmDialog.showDialog();
            int response = confirmDialog.getResponse();
            if (response == ConfirmDialogOptions.YES) {
                Set<Object> set = new HashSet<>();
                // 解决删除元素带来的性能问题
                playQueue.setModel(emptyListModel);
                for (int i = 0; i < playQueueModel.size(); i++) {
                    MusicResource resource = playQueueModel.get(i);
                    if (!set.contains(resource)) set.add(resource);
                    else playQueueModel.remove(i--);
                }
                playQueue.setModel(playQueueModel);
                updateCurrSong();
                new TipDialog(THIS, I18n.getText("duplicateSuccessMsg")).showDialog();
            }
        });
        // 倒序
        playQueueReverseToolButton.addActionListener(e -> {
            ConfirmDialog confirmDialog = new ConfirmDialog(THIS, I18n.getText("askReverseMsg"), I18n.getText("yes"), I18n.getText("no"));
            confirmDialog.showDialog();
            int response = confirmDialog.getResponse();
            if (response == ConfirmDialogOptions.YES) {
                // 解决修改元素带来的性能问题
                playQueue.setModel(emptyListModel);
                for (int i = 0, s = playQueueModel.size(), half = s / 2; i < half; i++) {
                    MusicResource t = playQueueModel.get(i);
                    playQueueModel.set(i, playQueueModel.get(s - 1 - i));
                    playQueueModel.set(s - 1 - i, t);
                }
                playQueue.setModel(playQueueModel);
                updateCurrSong();
                new TipDialog(THIS, I18n.getText("reverseSuccessMsg")).showDialog();
            }
        });

        // 帮助提示
        playQueueRemoveToolButton.setToolTipText(I18n.getText("removeFromPlayQueueTip"));
        playQueueClearToolButton.setToolTipText(I18n.getText("clearPlayQueueTip"));
        playQueueDuplicateToolButton.setToolTipText(I18n.getText("duplicateTip"));
        playQueueReverseToolButton.setToolTipText(I18n.getText("reverseTip"));

        // 透明度
        playQueueCountLabel.setOpacity(0.5f);

        playQueueToolBar.add(playQueueRemoveToolButton);
        playQueueToolBar.add(playQueueClearToolButton);
        playQueueToolBar.add(playQueueDuplicateToolButton);
        playQueueToolBar.add(playQueueReverseToolButton);
        locatePlayingButton.setToolTipText(I18n.getText("listCurrent"));
        locatePlayingButton.addActionListener(e -> {
            if (currSong < 0 || currSong >= playQueueModel.size()) return;
            playQueue.setSelectedIndex(currSong);
            playQueue.ensureIndexIsVisible(currSong);
        });
        playQueueToolBar.add(locatePlayingButton);
        playQueueToolBar.add(playQueueCountLabel);
        // 加胶水让工具栏左对齐
        playQueueToolBar.add(CustomBox.createHorizontalGlue());
        playQueueLeftBox.add(playQueueToolBar);
    }

    // 批量入队完成后只统计一次，时长不完整时仅显示曲目数
    private void updateQueueSummary() {
        Object[] queue = playQueueModel.toArray();
        double total = 0;
        for (Object value : queue) {
            double seconds = value instanceof AudioFile ? ((AudioFile) value).getDuration() : ((NetMusicInfo) value).getDuration();
            if (seconds <= 0) {
                total = 0;
                break;
            }
            total += seconds;
        }
        playQueueCountLabel.setText(String.format(I18n.getText("totalMsg"), queue.length) + (total > 0 ? "   ·   " + DurationUtil.format(total) : ""));
    }

    // 初始化播放队列列表
    private void initPlayQueue() {
        queueSummaryTimer.setRepeats(false);
        ListDataListener countListener = new ListDataListener() {
            @Override
            public void intervalAdded(ListDataEvent e) {
                int size = playQueueModel.size();
                if (!queueSummaryTimer.isRunning()) queueSummaryTimer.start();
                if (size == 1) {
                    playQueueLeftBox.remove(emptyHintPanel);
                    playQueueLeftBox.add(playQueueScrollPane);
                    playQueueLeftBox.repaint();
                }
            }

            @Override
            public void intervalRemoved(ListDataEvent e) {
                int size = playQueueModel.size();
                if (!queueSummaryTimer.isRunning()) queueSummaryTimer.start();
                if (size == 0) {
                    playQueueLeftBox.remove(playQueueScrollPane);
                    playQueueLeftBox.add(emptyHintPanel);
                    playQueueLeftBox.repaint();
                }
            }

            @Override
            public void contentsChanged(ListDataEvent e) {

            }
        };
        playQueueModel.addListDataListener(countListener);
        playQueue.setModel(playQueueModel);

        playQueue.on(ListAction.PLAY, () -> playListRow(playQueue));
        playQueue.on(ListAction.NEXT, () -> queueSelectionNext(playQueue));
        playQueue.setAvailableWhen(ListAction.DOWNLOAD, () -> playQueue.getSelectedValuesList().stream().anyMatch(NetMusicInfo.class::isInstance));
        playQueue.on(ListAction.FAVORITE, () -> playQueueCollectMenuItem.doClick(0));
        playQueue.on(ListAction.REMOVE, () -> playQueueRemoveMenuItem.doClick(0));
        playQueue.enableReorder(() -> playQueue.getModel() == playQueueModel, order -> {
            currSong = order.applyAsInt(currSong);
            playback.queue.reorder(order::applyAsInt);
            preloader.discard();
        });
        playQueue.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseReleased(MouseEvent e) {
                // 鼠标左键双击播放
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
                    requestPlayback(playQueue, false);
                }
                // 鼠标右键弹出菜单
                else if (SwingUtilities.isRightMouseButton(e)) {
                    if (playQueue.getModel().getSize() != 0) {
                        // 得到鼠标光标所在的选项并选中
                        int index = playQueue.indexAt(e.getPoint());
                        if (index != -1 && !playQueue.isSelectedIndex(index)
                                || playQueue.isSelectedIndex(index) && playQueue.getSelectedIndices().length == 1) {
                            playQueue.setSelectedIndex(index);
                            MusicResource resource = playQueue.getSelectedValue();
                            boolean isNet = resource instanceof NetMusicInfo;
                            boolean fileExists = resource instanceof AudioFile && ((AudioFile) resource).exists();
                            playQueueDownloadMenuItem.setEnabled(isNet);
                            playQueueCommentMenuItem.setEnabled(isNet);
                            playQueueSheetMenuItem.setEnabled(isNet);
                            playQueueSimilarSongMenuItem.setEnabled(isNet);
                            playQueueRelatedPlaylistMenuItem.setEnabled(isNet);
                            playQueueAuthorMenuItem.setEnabled(isNet);
                            playQueueAlbumMenuItem.setEnabled(isNet);
                            playQueueRecRadioMenuItem.setEnabled(isNet);
                            playQueueRelatedMvMenuItem.setEnabled(isNet);
                            playQueuePlayMvMenuItem.setEnabled(isNet && ((NetMusicInfo) resource).hasMv());
                            if (hasBeenCollected(resource)) {
                                playQueueCollectMenuItem.setIcon(ThemeIcon.dye(cancelCollectionMenuItemIcon, ThemeManager.target().icon));
                                playQueueCollectMenuItem.setText(I18n.getText("collectedMenuItem"));
                            } else {
                                playQueueCollectMenuItem.setIcon(ThemeIcon.dye(collectMenuItemIcon, ThemeManager.target().icon));
                                playQueueCollectMenuItem.setText(I18n.getText("collectMenuItem"));
                            }
                            playQueueLocateFileMenuItem.setEnabled(!isNet && fileExists);
                            playQueueEditInfoMenuItem.setEnabled(!isNet && fileExists);
                        } else {
                            List<MusicResource> list = playQueue.getSelectedValuesList();
                            for (MusicResource resource : list) {
                                playQueueDownloadMenuItem.setEnabled(resource instanceof NetMusicInfo);
                                if (playQueueDownloadMenuItem.isEnabled()) break;
                            }
                            MusicResource first = list.get(0);
                            boolean isNet = first instanceof NetMusicInfo;
                            boolean fileExists = first instanceof AudioFile && ((AudioFile) first).exists();
                            playQueueCommentMenuItem.setEnabled(isNet);
                            playQueueSheetMenuItem.setEnabled(isNet);
                            playQueueSimilarSongMenuItem.setEnabled(isNet);
                            playQueueRelatedPlaylistMenuItem.setEnabled(isNet);
                            playQueueAuthorMenuItem.setEnabled(isNet);
                            playQueueAlbumMenuItem.setEnabled(isNet);
                            playQueueRecRadioMenuItem.setEnabled(isNet);
                            playQueueRelatedMvMenuItem.setEnabled(isNet);
                            playQueuePlayMvMenuItem.setEnabled(isNet);
                            if (hasBeenCollected(first)) {
                                playQueueCollectMenuItem.setIcon(ThemeIcon.dye(cancelCollectionMenuItemIcon, ThemeManager.target().icon));
                                playQueueCollectMenuItem.setText(I18n.getText("collectedMenuItem"));
                            } else {
                                playQueueCollectMenuItem.setIcon(ThemeIcon.dye(collectMenuItemIcon, ThemeManager.target().icon));
                                playQueueCollectMenuItem.setText(I18n.getText("collectMenuItem"));
                            }
                            playQueueLocateFileMenuItem.setEnabled(!isNet && fileExists);
                            playQueueEditInfoMenuItem.setEnabled(!isNet && fileExists);
                        }

                        playQueuePopupMenu.show(playQueue, e.getX(), e.getY());
                    }
                }
            }
        });
        // 播放菜单项
        playQueuePlayMenuItem.addActionListener(e -> {
            requestPlayback(playQueue, false);
        });
        // 下一首播放
        playQueueNextPlayMenuItem.addActionListener(e -> queueSelectionNext(playQueue));
        // 播放 MV 菜单项
        playQueue.bind(ListAction.VIDEO, playQueuePlayMvMenuItem, () -> {
            playMv(MvCompSourceType.PLAY_QUEUE);
        });
        // 收藏/取消收藏菜单项
        playQueueCollectMenuItem.addActionListener(e -> {
//            ListModel<MusicResource> model = musicList.getModel();
//            boolean needRefresh = model == collectionModel;
//            if (playQueueCollectMenuItem.getText().equals(COLLECT_MENU_ITEM_TEXT)) {
//                List<MusicResource> values = playQueue.getSelectedValuesList();
//                if (needRefresh) musicList.setModel(emptyListModel);
//                for (int i = values.size() - 1; i >= 0; i--) {
//                    MusicResource resource = values.get(i);
//                    if (hasBeenCollected(resource)) continue;
//                    collectionModel.add(0, resource);
//                    if (player.loadedMusicResource(resource))
//                        collectButton.setIcon(ThemeIcon.dye(hasCollectedIcon, ThemeManager.target().icon));
//                }
//                if (needRefresh) musicList.setModel(model);
//                new TipDialog(THIS, COLLECT_SUCCESS_MSG).showDialog();
//            } else {
//                List<MusicResource> values = playQueue.getSelectedValuesList();
//                if (needRefresh) musicList.setModel(emptyListModel);
//                values.forEach(resource -> {
//                    if (hasBeenCollected(resource)) {
//                        collectionModel.removeElement(resource);
//                        if (player.loadedMusicResource(resource))
//                            collectButton.setIcon(ThemeIcon.dye(collectIcon, ThemeManager.target().icon));
//                    }
//                });
//                if (needRefresh) musicList.setModel(model);
//                new TipDialog(THIS, CANCEL_COLLECTION_SUCCESS_MSG).showDialog();
//            }
            AddToFavoritesDialog d = new AddToFavoritesDialog(THIS, playQueue.getSelectedValuesList());
            d.showDialog();
        });
        // 下载菜单项
        playQueue.bind(ListAction.DOWNLOAD, playQueueDownloadMenuItem, () -> {
            List values = playQueue.getSelectedValuesList();
            multiDownload(values);
        });
        // 查看评论菜单项
        playQueueCommentMenuItem.addActionListener(e -> {
            MusicResource resource = playQueue.getSelectedValue();
            if (resource instanceof NetMusicInfo) {
                getComments((NetMusicInfo) resource, true);
            }
        });
        // 查看乐谱菜单项
        playQueueSheetMenuItem.addActionListener(e -> {
            MusicResource resource = playQueue.getSelectedValue();
            if (resource instanceof NetMusicInfo) {
                getSheets((NetMusicInfo) resource, true);
            }
        });
        // 搜索这首歌曲菜单项
        playQueueSearchSongMenuItem.addActionListener(e -> {
            MusicResource resource = playQueue.getSelectedValue();
            selectMusicHallDetail(TabIndex.NET_MUSIC);
            if (currMusicMusicInfo != null) netMusicBackwardButton.doClick();
            musicHallSearchTextField.requestFocus();
            if (resource instanceof NetMusicInfo) {
                musicHallSearchTextField.setText(((NetMusicInfo) resource).toKeywords());
            } else musicHallSearchTextField.setText(((AudioFile) resource).toKeywords());
            submitMusicHallSearch();
        });
        // 查看相似歌曲菜单项
        playQueueSimilarSongMenuItem.addActionListener(e -> netMusicSimilarSongMenuItem.doClick());
        // 查看歌关歌单菜单项
        playQueueRelatedPlaylistMenuItem.addActionListener(e -> netMusicRelatedPlaylistMenuItem.doClick());
        // 查看歌手/作者
        playQueue.bind(ListAction.ARTIST, playQueueAuthorMenuItem, () -> netMusicAuthorMenuItem.doClick());
        // 查看专辑/电台
        playQueue.bind(ListAction.ALBUM, playQueueAlbumMenuItem, () -> netMusicAlbumMenuItem.doClick());
        // 查看推荐电台
        playQueueRecRadioMenuItem.addActionListener(e -> netMusicRecRadioMenuItem.doClick());
        // 查看相关 MV 菜单项
        playQueueRelatedMvMenuItem.addActionListener(e -> netMusicRelatedMvMenuItem.doClick());
        // 复制名称菜单项
        playQueueCopyNameMenuItem.addActionListener(e -> {
            MusicResource resource = playQueue.getSelectedValue();
            String s = null;
            if (resource instanceof AudioFile) s = resource.toString();
            else if (resource instanceof NetMusicInfo) s = ((NetMusicInfo) resource).toSimpleString();
            copyToClipboard(s);
        });
        // 打开文件所在位置菜单项
        playQueue.bind(ListAction.LOCATE, playQueueLocateFileMenuItem, () -> {
            MusicResource resource = playQueue.getSelectedValue();
            if (resource instanceof AudioFile) {
                File file = ((AudioFile) resource);
                DesktopUtil.explore(file.exists() ? file : file.getParentFile());
            }
        });
        // 编辑歌曲信息菜单项
        playQueueEditInfoMenuItem.addActionListener(e -> {
            MusicResource resource = playQueue.getSelectedValue();
            if (resource instanceof AudioFile) {
                AudioFile file = (AudioFile) resource;
                if (file.exists()) {
                    editInfo((AudioFile) resource);
                    updateRenderer(playQueue);
                } else new TipDialog(THIS, I18n.getText("fileNotFoundMsg")).showDialog();
            }
        });
        // 从播放队列删除菜单项
        playQueueRemoveMenuItem.addActionListener(e -> {
            playQueueRemoveToolButton.doClick();
        });
        // 标签间距
        playQueueCountLabel.setBorder(new HDEmptyBorder(0, 10, 0, 0));

        playQueuePopupMenu.add(playQueuePlayMenuItem);
        playQueuePopupMenu.add(playQueueNextPlayMenuItem);
        playQueuePopupMenu.add(playQueuePlayMvMenuItem);
        playQueuePopupMenu.addSeparator();
        playQueuePopupMenu.add(playQueueCollectMenuItem);
        playQueuePopupMenu.add(playQueueDownloadMenuItem);
        playQueuePopupMenu.add(playQueueCommentMenuItem);
        playQueuePopupMenu.add(playQueueSheetMenuItem);
        playQueuePopupMenu.addSeparator();
        playQueuePopupMenu.add(playQueueSearchSongMenuItem);
        playQueuePopupMenu.add(playQueueSimilarSongMenuItem);
        playQueuePopupMenu.addSeparator();
        playQueuePopupMenu.add(playQueueRelatedPlaylistMenuItem);
        playQueuePopupMenu.add(playQueueAuthorMenuItem);
        playQueuePopupMenu.add(playQueueAlbumMenuItem);
        playQueuePopupMenu.add(playQueueRecRadioMenuItem);
        playQueuePopupMenu.add(playQueueRelatedMvMenuItem);
        playQueuePopupMenu.addSeparator();
        playQueuePopupMenu.add(playQueueCopyNameMenuItem);
        playQueuePopupMenu.add(playQueueLocateFileMenuItem);
        playQueuePopupMenu.add(playQueueEditInfoMenuItem);
        playQueuePopupMenu.add(playQueueRemoveMenuItem);

        playQueueHeaderPanel = new ListHeader(playQueue, this::toggleListDensity,
                playQueueSourceHeaderLabel, playQueueNameHeaderLabel, playQueueArtistHeaderLabel,
                playQueueAlbumHeaderLabel, playQueueDurationHeaderLabel);
        playQueueScrollPane.setColumnHeaderView(playQueueHeaderPanel);

        playQueueScrollPane.setPreferredSize(new HDDimension(600, 300));
        playQueueLeftBox.add(playQueueScrollPane);
    }

    // 初始化歌词列表
    private void initLyricList() {
        lyricViewPanel.bindKeys(() -> {
            if (!shortcuts.handlesSpace())
                playOrPause();
        }, () -> {
            if (currPaneType == CenterPaneType.LYRIC) togglePlaybackPage();
        });
        // 复制歌词
        copyLyricMenuItem.addActionListener(e -> {
            Statement stmt = lyricList.getSelectedValue();
            if (stmt == null) return;
            copyToClipboard(stmt.toString());
        });
        // 定位歌词时间
        Runnable locate = () -> {
            Statement stmt = lyricList.getSelectedValue();
            if (stmt != null && nextLyric >= 0) seekPlayback(stmt.getTime() - lyricOffset);
        };
        locateLyricMenuItem.addActionListener(e -> locate.run());
        // 查看歌词文件
        browseLyricMenuItem.addActionListener(e -> {
            File lyricFile;
            // 在线音乐先将歌词存为临时文件再查看
            if (player.loadedNetMusic()) {
                NetMusicInfo musicInfo = player.getMusicInfo();
                String lyricFileName = verbatimTimeline ? musicInfo.toCacheLmlFileName() : musicInfo.toCacheLyricFileName();
                lyricFile = new File(SimplePath.cachePath, lyricFileName);
                String lyricStr = LyricUtil.getAppropriateLyricStr(musicInfo.getLyric(), verbatimTimeline);
                FileUtil.writeStr(lyricStr, lyricFile);
            }
            // 本地音乐直接打开 lml / lrc 文件
            else {
                AudioFile audioFile = player.getAudioFile();
                // 优先读取 LML 歌词
                lyricFile = audioFile.toLmlFile();
                if (!lyricFile.exists()) lyricFile = audioFile.toLyricFile();
            }
            DesktopUtil.edit(lyricFile);
        });
        // 下载歌词文件
        downloadLyricMenuItem.addActionListener(e -> downloadLyric(player.getMusicInfo()));
        currLyricOffsetMenuItem.setEnabled(false);

        lyricPopupMenu.add(locateLyricMenuItem);
        lyricPopupMenu.addSeparator();
        lyricPopupMenu.add(copyLyricMenuItem);
        lyricPopupMenu.addSeparator();
        lyricPopupMenu.add(browseLyricMenuItem);
        lyricPopupMenu.add(downloadLyricMenuItem);
        lyricPopupMenu.addSeparator();
        lyricPopupMenu.add(currLyricOffsetMenuItem);

        for (CustomMenuItem mi : calcLyricOffsetMenuItems) {
            mi.addActionListener(e -> {
                String text = mi.getText();
                if (I18n.getText("reset").equals(text)) lyricOffset = 0;
                else lyricOffset += Double.parseDouble(text.replaceFirst(" s", ""));
                if (lyricOffset > lyricOffsetRadius) lyricOffset = lyricOffsetRadius;
                else if (lyricOffset < -lyricOffsetRadius) lyricOffset = -lyricOffsetRadius;
                currLyricOffsetMenuItem.setText(String.format(I18n.getText("lyricOffsetMsg"), lyricOffset).replace(".0", ""));
                if (nextLyric >= 0) seekLyric(player.getCurrTimeSeconds());
            });
            lyricPopupMenu.add(mi);
        }

        lyricList.setModel(lyricListModel);
        lyricNavigation = new LyricNavigation(lyricList, lyricScrollPane, () -> nextLyric >= 0, () -> lyricOffset,
                lyricPopupMenu::isVisible, locate, e -> {
            boolean available = nextLyric != NextLyric.NOT_EXISTS && nextLyric != NextLyric.LOADING;
            PlaybackController.Binding active = playback.current();
            locateLyricMenuItem.setEnabled(nextLyric >= 0 && active != null && active.active(player.getSession()) && active.canSeek());
            browseLyricMenuItem.setEnabled(available);
            downloadLyricMenuItem.setEnabled(player.loadedNetMusic() && available);
            lyricPopupMenu.show(lyricList, e.getX(), e.getY());
        }, () -> copyLyricMenuItem.doClick(0));
        // 频谱右键菜单
        spectrumGradientMenuItem.addActionListener(e -> spectrumGradientMenuItem.setSelected(specGradient = !specGradient));
        spectrumPopupMenu.add(spectrumGradientMenuItem);
        spectrumPopupMenu.addSeparator();
        spectrumOpacityMenuItem.setEnabled(false);
        spectrumPopupMenu.add(spectrumOpacityMenuItem);
        for (CustomMenuItem mi : calcSpectrumOpacityMenuItems) {
            mi.addActionListener(e -> {
                String text = mi.getText();
                float so = specOpacity + Float.parseFloat(text.replaceFirst("%", "")) / 100;
                specOpacity = Math.min(1, Math.max(0.1f, so));
                spectrumOpacityMenuItem.setText(String.format(I18n.getText("specOpacityMsg"), Math.round(specOpacity * 100)));
            });
            spectrumPopupMenu.add(mi);
        }
        spectrumPopupMenu.addSeparator();
        String[] names = SpectrumConstants.NAMES;
        for (int i = 0, len = names.length; i < len; i++) {
            CustomRadioButtonMenuItem mi = new CustomRadioButtonMenuItem(names[i]);
            int finalI = i;
            mi.addActionListener(e -> {
                currSpecStyle = finalI;
                updateMenuItemStatus(spectrumStyleButtonGroup, mi);
            });
            spectrumStyleButtonGroup.add(mi);
            spectrumPopupMenu.add(mi);
        }
        spectrumPanel.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseReleased(MouseEvent e) {
                if (!SwingUtilities.isRightMouseButton(e)) return;
                spectrumPopupMenu.show(spectrumPanel, e.getX(), e.getY());
            }
        });
        lyricScrollPane.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        lyricScrollPane.setVBarActive(false);
        lyricScrollPane.setBorder(new HDEmptyBorder(0, 0, 0, 10));

        foliaLyricPanel.setVisible(false);
        globalPanel.add(foliaLyricPanel, BackgroundBorderLayout.BACKGROUND);
    }

    // 获取用户选定的歌词列表样式，供外观设置回显
    public LyricListStyle getLyricListStyle() {
        return lyricListStyle;
    }

    // 同步快捷菜单的选中项，并在样式改变时切换歌词视图
    public void setLyricListStyle(LyricListStyle style) {
        updateMenuItemStatus(lyricStyleButtonGroup, lyricStyleButtonGroup.get(style.ordinal()));
        if (lyricListStyle == style) return;
        lyricListStyle = style;
        refreshLyricListStyle();
    }

    // 普通歌词显示左栏，Folia 铺满主窗口并使用紧凑底栏
    private void refreshLyricListStyle() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::refreshLyricListStyle);
            return;
        }
        LyricListStyle style = lyricListStyle;
        boolean active = currPaneType == CenterPaneType.LYRIC && lyricViewPanel.getParent() == globalPanel;
        boolean normal = !style.isFolia();
        playbackSidebar.setVisible(normal);
        lyricScrollPane.setVisible(normal);

        boolean showBackground = active && !normal;
        if (showBackground) {
            FoliaLyrics lyrics = getFoliaLyrics(style);
            boolean loading = lyrics == null || lyrics.isLoading();
            if (!loading) updateFoliaLyrics(style, lyrics);
            foliaLyricPanel.setTrackLoading(loading);
        }
        if (foliaLyricPanel.isVisible() != showBackground) {
            if (showBackground) globalPanel.setComponentZOrder(foliaLyricPanel, globalPanel.getComponentCount() - 1);
            foliaLyricPanel.setVisible(showBackground);
            globalPanel.revalidate();
            globalPanel.repaint();
        }
        if (active) {
            globalPanel.doLayout();
            lyricViewPanel.doLayout();
            if (normal) playbackSidebar.doLayout();
            updatePlaybackControlMode(normal, true);
            if (normal && nextLyric >= 0) lyricList.updateActiveIndex();
        }
        updateSpectrumVisibility(active);
    }

    // 为已载入的无歌词歌曲提供 52Hz 需要的空时间轴
    private FoliaLyrics getFoliaLyrics(LyricListStyle style) {
        FoliaLyrics lyrics = foliaLyrics.get();
        if (lyrics == null && style == LyricListStyle.RINGS_52HZ && player.loadedMusicResource())
            return FoliaLyrics.INSTRUMENTAL;
        return lyrics;
    }

    // 将样式、歌曲、歌词、主题和播放时钟同步到 Folia 面板
    private void updateFoliaLyrics(LyricListStyle style, FoliaLyrics lyrics) {
        // 只发布稳定配色，避免动画每一帧都触发浏览器重建歌词
        ThemeColors colors = ThemeManager.target();
        Color text = ThemeManager.folia == 0 ? Color.WHITE : colors.active;
        Color accent = ThemeManager.folia == 0 ? new Color(0x88BBFF) : colors.highlight;
        if (ThemeManager.folia == 2 && ThemeManager.albumColor() != null)
            accent = ColorContrast.ensure(ThemeManager.albumColor(), colors.background, 3);
        foliaLyricPanel.updateTrack(style, lyrics.lines, lyrics.type, player.getMetaMusicInfo(), text, accent);
        PlaybackController.Binding binding = playback.current();
        double position = player.getCurrTimeSeconds();
        if (binding != null && binding.active(player.getSession())) position = binding.position(position);
        foliaLyricPanel.updatePosition(position, currSpeed, lyricOffset, player.isMediaPlaying());
    }

    // 保留这批行对应的子歌词类型，防止重载期间与选项错配
    private static final class FoliaLyrics {
        private static final FoliaLyrics INSTRUMENTAL = new FoliaLyrics(Collections.emptyList(), LyricType.TRANSLATION);
        private final List<Statement> lines;
        private final LyricType type;

        // 保留请求的子歌词类型，歌词行为空引用时表示尚在加载
        private FoliaLyrics(List<Statement> lines, LyricType type) {
            this.lines = lines == null ? null : new ArrayList<>(lines);
            this.type = type;
        }

        // 区分待加载的歌词与已确认的空时间轴
        private boolean isLoading() {
            return lines == null;
        }
    }

    // 更新歌词下坠动画
    private void updateWordDropAnimation(HighlightLyric hl, int piece) {
        if (hl == null) return;
        int[] wordDrops = hl.wordDrops;
        int[] wordDropOrigins = hl.wordDropOrigins;
        int[] wordDropGaps = hl.wordDropGaps;
        for (int i = 0, len = wordDrops.length; i < len; i++) {
            int wordDrop = wordDrops[i];
            int wordDropOrigin = wordDropOrigins[i];
            int wordDropGap = wordDropGaps[i];
            int step = Math.max(1, wordDropGap / piece);
            if (wordDrop < wordDropOrigin)
                wordDrops[i] = wordDrop + Math.min(step, wordDropOrigin - wordDrop);
            else if (wordDrop > wordDropOrigin)
                wordDrops[i] = wordDrop - Math.min(step, wordDrop - wordDropOrigin);
        }
    }

    private volatile Statement noLyricStatement, badFormatStatement, loadingLyricStatement;

    {
        refreshLyricMessages();
    }

    // 复用提示行，避免歌词定时器逐帧创建相同对象
    private void refreshLyricMessages() {
        noLyricStatement = new Statement(I18n.getText("noLyricMsg"));
        badFormatStatement = new Statement(I18n.getText("badFormatLyricMsg"));
        loadingLyricStatement = new Statement(I18n.getText("lyricLoadingMsg"));
    }

    // 初始化动画 Timer
    private void initTimer() {
        final int specPiece = (int) ((SpectrumConstants.UPDATE_INTERVAL - 0.01) * 1000 / SpectrumConstants.TIMER_INTERVAL);
        spectrumTimer = new Timer(SpectrumConstants.TIMER_INTERVAL, e -> {
            int count = spectrumPanel.getBarCount();
            spectrumExecutor.execute(() -> {
                double[] barHeights = player.barHeights;
                double[] barHeightsOrigin = player.barHeightsOrigin;
                double[] barHeightsGap = player.barHeightsGap;
                for (int i = 0; i < count; i++) {
                    double step = Math.max(1, barHeightsGap[i] / specPiece);
                    if (barHeights[i] < barHeightsOrigin[i])
                        barHeights[i] += Math.min(step, barHeightsOrigin[i] - barHeights[i]);
                    else if (barHeights[i] > barHeightsOrigin[i])
                        barHeights[i] -= Math.min(step, barHeights[i] - barHeightsOrigin[i]);
                }
                spectrumPanel.repaint();
            });
        });
        final int LYRIC_TIMER_INTERVAL = 16, LYRIC_PIECE = 100 / LYRIC_TIMER_INTERVAL;
        lyricTimer = new Timer(LYRIC_TIMER_INTERVAL, e -> {
            if (foliaLyricPanel.isShowing()) {
                LyricListStyle style = lyricListStyle;
                FoliaLyrics lyrics = getFoliaLyrics(style);
                if (lyrics != null && !lyrics.isLoading()) updateFoliaLyrics(style, lyrics);
            }
            if (!lyricScrollPane.isShowing() && !desktopLyricDialog.isShowing()) return;
            LyricListRenderer renderer = (LyricListRenderer) lyricList.getCellRenderer();
            if (nextLyric >= 0 && statements != null && !statements.isEmpty() && nextLyric <= statements.size()) {
                renderer.setRatio(originalRatio);
                desktopLyricDialog.updateLyric(statements.get(Math.max(0, nextLyric - 1)), originalRatio);
                if (!ThemeManager.reduceMotion) {
                    if (desktopLyricDialog.isShowing())
                        updateWordDropAnimation(desktopLyricDialog.getHighlightLyric(), LYRIC_PIECE);
                    updateWordDropAnimation(renderer.getHl(), LYRIC_PIECE);
                }
            } else {
                renderer.setRatio(0);
                desktopLyricDialog.updateLyric(nextLyric == NextLyric.NOT_EXISTS ? noLyricStatement
                        : nextLyric == NextLyric.LOADING ? loadingLyricStatement : badFormatStatement, 0);
            }
            if (lyricScrollPane.isShowing()) lyricScrollPane.repaint();
        });
        searchSuggestionTimer = new Timer(150, e -> updateSearchSuggestion());
        searchSuggestionTimer.setRepeats(false);
    }

    // 初始化进度条
    private void initTimeBar() {
        currTimeLabel.setHorizontalAlignment(SwingConstants.RIGHT);
        currTimeLabel.setBorder(new HDEmptyBorder(0, 0, 0, 6));
        durationLabel.setHorizontalAlignment(SwingConstants.LEFT);
        durationLabel.setBorder(new HDEmptyBorder(0, 6, 0, 0));
        timeBar.setPreferredSize(new HDDimension(272, 24));
        timeBar.setMinimumSize(new HDDimension(84, 24));
        progress.install();

        GridBagConstraints position = new GridBagConstraints();
        position.gridx = 1;
        position.gridy = 0;
        position.weightx = 1;
        position.fill = GridBagConstraints.HORIZONTAL;
        progressBox.add(timeBar, position);
        position.weightx = 0;
        position.gridx = 0;
        progressBox.add(currTimeLabel, position);
        position.gridx = 2;
        progressBox.add(durationLabel, position);
    }

    // 切到标签面板
    private void toTabView() {
        toTabView(null, false);
    }

    private void toTabView(Runnable extraOperation) {
        toTabView(extraOperation, false);
    }

    private void toTabView(boolean force) {
        toTabView(null, force);
    }

    private void toTabView(Runnable extraOperation, boolean force) {
        if (componentChangeFadingAnimation != null && componentChangeFadingAnimation.isRunning()) return;
        currPaneType = CenterPaneType.TAB;
        lastPaneType = null;
        updateSpectrumVisibility(false);
        updatePlaybackControlMode(false, !force);
        Component src = SwingUtil.getBorderLayoutComponent(globalPanel, BorderLayout.CENTER);
        ComponentChangeHandler onFadingOutStopped = (s, t) -> {
            if (extraOperation != null) extraOperation.run();
            globalPanel.remove(s);
            globalPanel.add(t, BorderLayout.CENTER);
            globalPanel.revalidate();
            refreshLyricListStyle();
            // 重置标签透明度
            float opacity = 0.72f;
            artistLabel.setOpacity(opacity);
            albumLabel.setOpacity(opacity);
            // 清空评论数据
            if (!netCommentListModel.isEmpty()) netCommentListModel.clear();
            if (!netSheetListModel.isEmpty()) netSheetListModel.clear();
            hideDetailButton.setVisible(false);
            // 防止事件不起作用
            globalPanel.requestFocus();
            updatePlaybackCard();
        };
        componentChangeFadingAnimation = new ComponentChangeFadingAnimation(src, tabbedPane, onFadingOutStopped,
                (s, t) -> finishPlaybackPageToggle());
        if (force) componentChangeFadingAnimation.force();
        else componentChangeFadingAnimation.transition();
    }

    // 切到歌词面板
    private void toLyricView() {
        toLyricView(null);
    }

    private void toLyricView(Runnable extraOperation) {
        if (componentChangeFadingAnimation != null && componentChangeFadingAnimation.isRunning()) return;
        currPaneType = CenterPaneType.LYRIC;
        lastPaneType = null;
        Component src = SwingUtil.getBorderLayoutComponent(globalPanel, BorderLayout.CENTER);
        ComponentChangeHandler onFadingOutStopped = (s, t) -> {
            if (extraOperation != null) extraOperation.run();
            globalPanel.remove(s);
            globalPanel.add(t, BorderLayout.CENTER);
            globalPanel.revalidate();
            refreshLyricListStyle();
            // 清空评论数据
            if (!netCommentListModel.isEmpty()) netCommentListModel.clear();
            if (!netSheetListModel.isEmpty()) netSheetListModel.clear();
            hideDetailButton.setVisible(true);
            // 防止事件不起作用
            globalPanel.requestFocus();
            updatePlaybackCard();
        };
        // 有时切换到歌词面板，歌词自动滚动失败，在动画结束后再试
        ComponentChangeHandler onFadingInStopped = (s, t) -> {
            if (!lyricListStyle.isFolia() && nextLyric != NextLyric.BAD_FORMAT) lyricList.updateActiveIndex();
            finishPlaybackPageToggle();
        };
        componentChangeFadingAnimation = new ComponentChangeFadingAnimation(src, lyricViewPanel, onFadingOutStopped, onFadingInStopped);
        componentChangeFadingAnimation.transition();
    }

    // 页面正在渐变时记住反向切换，避免按钮先到位时吞掉点击
    private void togglePlaybackPage() {
        if (componentChangeFadingAnimation != null && componentChangeFadingAnimation.isRunning()) {
            playbackPageTogglePending = !playbackPageTogglePending;
            return;
        }
        if (currPaneType == CenterPaneType.LYRIC || lastPaneType == CenterPaneType.LYRIC) toTabView();
        else if (currPaneType == CenterPaneType.TAB || lastPaneType == CenterPaneType.TAB) toLyricView();
    }

    // 当前页面过渡完成后执行最后一次待处理的切换
    private void finishPlaybackPageToggle() {
        if (!playbackPageTogglePending) return;
        playbackPageTogglePending = false;
        togglePlaybackPage();
    }

    // 更新乐谱按钮显示状态
    public void updateSheetButtonShowing() {
        sheetButton.setVisible(showSheetButton);
        playbackToolsPanel.reposition();
    }

    // 更新快进/快退按钮显示状态
    public void updateFobButtonShowing() {
        backwardButton.setVisible(showFobButton);
        forwardButton.setVisible(showFobButton);
        controlBox.reposition();
    }

    // 将外观设置应用到播放页专辑封面
    public void updateAlbumCoverEffects() {
        albumImageLabel.setJellyAnimationEnabled(albumCoverJellyEnabled && !ThemeManager.reduceMotion);
        albumImageLabel.setHoverTiltEnabled(albumCoverTiltEnabled && !ThemeManager.reduceMotion);
    }

    // 更新桌面歌词锁定状态
    public void updateDesktopLyricLocking() {
        desktopLyricDialog.updateLock();
    }

    // 初始化控制面板
    private void initControlPanel() {
        // changePaneButton 图标遮罩 UI
        changePaneButton.setFont(Fonts.NORMAL);
        changePaneButton.addPropertyChangeListener("preferredSize", e -> {
            playbackCardBox.invalidate();
            controlBox.reposition();
        });
        changePaneButton.setIcon(new ImageIcon(ImageUtil.radius(ImageUtil.width(ImageConstants.DEFAULT_IMG, changePaneImageWidth), TINY_ARC)));
        changePaneButton.addActionListener(e -> togglePlaybackPage());
        // 空闲时从左下角歌曲卡片复制或刷新一言
        copyMottoMenuItem.addActionListener(e -> copyToClipboard(motto));
        nextMottoMenuItem.addActionListener(e -> updateMotto());
        mottoPopupMenu.add(copyMottoMenuItem);
        mottoPopupMenu.addSeparator();
        mottoPopupMenu.add(nextMottoMenuItem);
        changePaneButton.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseReleased(MouseEvent e) {
                if (SwingUtilities.isRightMouseButton(e) && player.isEmpty())
                    mottoPopupMenu.show(changePaneButton, 0, 0);
            }
        });
        updatePlaybackCard();
        // MV
        mvButton.setToolTipText(I18n.getText("mvTip"));
        mvButton.setEnabled(false);
        mvButton.addActionListener(e -> playMv(MvCompSourceType.PLAYING));
        // 收藏
        collectButton.setEnabled(false);
        collectButton.setToolTipText(I18n.getText("collectTip"));
        collectButton.addActionListener(e -> {
            MusicResource resource = player.getMusicInfo();
            if (resource == null) resource = player.getAudioFile();
//            if (!hasBeenCollected(resource)) {
//                collectionModel.add(0, resource);
//                collectButton.setIcon(ThemeIcon.dye(hasCollectedIcon, ThemeManager.target().icon));
//                collectButton.setToolTipText(COLLECTED_TIP);
//                new TipDialog(THIS, COLLECT_SUCCESS_MSG).showDialog();
//            } else {
//                collectionModel.removeElement(resource);
//                collectButton.setIcon(ThemeIcon.dye(collectIcon, ThemeManager.target().icon));
//                collectButton.setToolTipText(COLLECT_TIP);
//                new TipDialog(THIS, CANCEL_COLLECTION_SUCCESS_MSG).showDialog();
//            }
            AddToFavoritesDialog d = new AddToFavoritesDialog(THIS, resource);
            d.showDialog();
            if (hasBeenCollected(resource)) {
                collectButton.setIcon(ThemeIcon.dye(hasCollectedIcon, ThemeManager.target().icon));
                collectButton.setToolTipText(I18n.getText("collectedTip"));
            } else {
                collectButton.setIcon(ThemeIcon.dye(collectIcon, ThemeManager.target().icon));
                collectButton.setToolTipText(I18n.getText("collectTip"));
            }
        });
        // 下载
        downloadButton.setToolTipText(I18n.getText("downloadTip"));
        downloadButton.setEnabled(false);
        downloadButton.addActionListener(e -> singleDownload(player.getMusicInfo()));
        // 评论
        commentButton.setToolTipText(I18n.getText("commentTip"));
        commentButton.setEnabled(false);
        commentButton.addActionListener(e -> {
            NetMusicInfo musicInfo = player.getMusicInfo();
            if (currPaneType != CenterPaneType.COMMENT || currCommentResource != musicInfo)
                getComments(musicInfo, currPaneType != CenterPaneType.COMMENT);
        });
        // 乐谱
        sheetButton.setToolTipText(I18n.getText("sheetTip"));
        sheetButton.setEnabled(false);
        sheetButton.addActionListener(e -> {
            NetMusicInfo musicInfo = player.getMusicInfo();
            if (currPaneType != CenterPaneType.SHEET || currSheetMusicInfo != musicInfo)
                getSheets(musicInfo, currPaneType != CenterPaneType.SHEET);
        });
        lastButton.setToolTipText(I18n.getText("lastTip"));
        lastButton.addActionListener(e -> playLast());
        playOrPauseButton.setToolTipText(I18n.getText("playTip"));
        playOrPauseButton.addActionListener(e -> playOrPause());
        nextButton.setToolTipText(I18n.getText("nextTip"));
        nextButton.addActionListener(e -> playNext());
        // 默认提示语为“列表循环”
        playModeButton.setToolTipText(I18n.getText("listCycleTip"));
        // 播放模式切换事件
        playModePopupMenu.bindToButton(playModeButton);
        // 播放模式弹出菜单
        playModeDisabledMenuItem.addActionListener(e -> {
            if (currPlayMode != PlayMode.DISABLED) changeToDisabled(true);
        });
        singleMenuItem.addActionListener(e -> {
            if (currPlayMode != PlayMode.SINGLE) changeToSingle(true);
        });
        sequenceMenuItem.addActionListener(e -> {
            if (currPlayMode != PlayMode.SEQUENCE) changeToSequence(true);
        });
        listCycleMenuItem.addActionListener(e -> {
            if (currPlayMode != PlayMode.LIST_CYCLE) changeToListCycle(true);
        });
        shuffleMenuItem.addActionListener(e -> {
            if (currPlayMode != PlayMode.SHUFFLE) changeToShuffle(true);
        });

        playModePopupMenu.add(playModeDisabledMenuItem);
        playModePopupMenu.add(singleMenuItem);
        playModePopupMenu.add(sequenceMenuItem);
        playModePopupMenu.add(listCycleMenuItem);
        playModePopupMenu.add(shuffleMenuItem);

        backwardButton.setToolTipText(I18n.getText("backwTip"));
        forwardButton.setToolTipText(I18n.getText("forwTip"));
        // 快进快退
        backwardButton.addActionListener(e -> {
            double t = player.getCurrTimeSeconds() - forwardOrBackwardTime;
            seekPlayback(t);
        });
        forwardButton.addActionListener(e -> {
            double t = player.getCurrTimeSeconds() + forwardOrBackwardTime;
            seekPlayback(t);
        });
        // 静音
        muteButton.setToolTipText(I18n.getText("soundTip"));
        muteButton.addActionListener(e -> {
            if (isMute = !isMute) {
                muteButton.setToolTipText(I18n.getText("muteTip"));
                muteButton.setIcon(ThemeIcon.dye(muteIcon, ThemeManager.target().icon));
            } else {
                muteButton.setToolTipText(I18n.getText("soundTip"));
                muteButton.setIcon(ThemeIcon.dye(soundIcon, ThemeManager.target().icon));
            }
            player.setMute(isMute);
        });
        // 音量调节滑动条
        volumeSlider.setPreferredSize(new HDDimension(100, 20));
        volumeSlider.setMaximum(MAX_VOLUME);
        volumeSlider.setValue(DEFAULT_VOLUME);
        volumeSlider.addChangeListener(e -> {
            player.setVolume((float) volumeSlider.getValue() / MAX_VOLUME);
            if (isMute) {
                muteButton.setToolTipText(I18n.getText("soundTip"));
                muteButton.setIcon(ThemeIcon.dye(soundIcon, ThemeManager.target().icon));
                player.setMute(isMute = false);
            }
        });
        speedButton.setToolTipText(I18n.getText("playbackSpeed"));
        speedButton.addActionListener(e -> {
            if (speedDialog == null) speedDialog = new SpeedDialog(THIS, null, speedButton);
            speedDialog.showDialog();
        });
        // 频谱开关按钮
        switchSpectrumButton.setToolTipText(I18n.getText("switchSpectrumTip"));
        switchSpectrumButton.addActionListener(e -> {
            showSpectrum = !showSpectrum;
            updateSpectrumVisibility(true);
            switchSpectrumButton.setIcon(ThemeIcon.dye(showSpectrum ? spectrumOnIcon : spectrumOffIcon, ThemeManager.target().icon));
        });
        // 左键打开完整编辑器，右键快速应用预设。
        for (BackgroundPreset preset : BackgroundPreset.values()) {
            CustomMenuItem item = new CustomMenuItem(I18n.getText("bgPreset" + preset.name()));
            item.setIcon(preset == BackgroundPreset.ORIGINAL ? cvBgIcon : preset == BackgroundPreset.PURE ? mcBgIcon
                    : preset == BackgroundPreset.MIST ? bgOffIcon : preset == BackgroundPreset.NEBULA ? fbmBgIcon : lgBgIcon);
            item.addActionListener(e -> backgrounds.applyPreset(preset));
            backgroundEffectPopupMenu.add(item);
        }
        backgroundEffectButton.setToolTipText(I18n.getText("backgroundEffectTip"));
        backgroundEffectButton.setComponentPopupMenu(backgroundEffectPopupMenu);
        backgroundEffectButton.addActionListener(e -> new BackgroundEffectDialog(THIS).showDialog());
        addWindowStateListener(e -> backgrounds.visibilityChanged());
        // 均衡器按钮
        audioEffectsButton.setToolTipText(I18n.getText("audioEffects"));
        audioEffectsButton.addActionListener(e -> new AudioEffectsDialog(THIS).showDialog());
        // 跳到播放队列按钮
        goToPlayQueueButton.setToolTipText(I18n.getText("goToPlayQueueTip"));
        goToPlayQueueButton.addActionListener(e -> {
            toTabView(() -> selectTab(TabIndex.PLAY_QUEUE));
        });
        // 桌面歌词开关
        desktopLyricButton.setToolTipText(I18n.getText("desktopLyricTip"));
        desktopLyricButton.addActionListener(e -> {
            if (showDesktopLyric = !showDesktopLyric) {
                // 最大化时不显示桌面歌词
                desktopLyricDialog.setVisible(windowState != WindowState.MAXIMIZED);
                desktopLyricButton.setIcon(ThemeIcon.dye(desktopLyricOnIcon, ThemeManager.target().icon));
            } else {
                desktopLyricDialog.setVisible(false);
                desktopLyricButton.setIcon(ThemeIcon.dye(desktopLyricOffIcon, ThemeManager.target().icon));
            }
        });
        // 歌词类型按钮
        // 歌词类型切换事件
        lyricTypePopupMenu.bindToButton(switchLyricTypeButton);
        // 歌词类型弹出菜单
        translationMenuItem.addActionListener(e -> {
            if (currLyricType == LyricType.TRANSLATION) return;
            loadLyric(player.getAudioFile(), player.getMusicInfo(), currLyricType = LyricType.TRANSLATION, true);
            switchLyricTypeButton.setIcon(ThemeIcon.dye(translationIcon, ThemeManager.target().icon));
            switchLyricTypeButton.setToolTipText(I18n.getText("translationTip"));
        });
        romaMenuItem.addActionListener(e -> {
            if (currLyricType == LyricType.ROMA) return;
            loadLyric(player.getAudioFile(), player.getMusicInfo(), currLyricType = LyricType.ROMA, true);
            switchLyricTypeButton.setIcon(ThemeIcon.dye(romajiIcon, ThemeManager.target().icon));
            switchLyricTypeButton.setToolTipText(I18n.getText("romaTip"));
        });
        tradChineseMenuItem.addActionListener(e -> {
            if (currLyricType == LyricType.TRADITIONAL_CN) return;
            loadLyric(player.getAudioFile(), player.getMusicInfo(), currLyricType = LyricType.TRADITIONAL_CN, true);
            switchLyricTypeButton.setIcon(ThemeIcon.dye(tradChineseIcon, ThemeManager.target().icon));
            switchLyricTypeButton.setToolTipText(I18n.getText("tradChineseTip"));
        });

        lyricTypePopupMenu.add(translationMenuItem);
        lyricTypePopupMenu.add(romaMenuItem);
        lyricTypePopupMenu.add(tradChineseMenuItem);

        // 歌词样式按钮
        lyricStyleButton.setToolTipText(I18n.getText("switchLyricStyleTip"));
        lyricStylePopupMenu.bindToButton(lyricStyleButton);
        // 歌词样式三列紧凑排列
        lyricStylePopupMenu.setLayout(new GridLayout(0, 3, ScaleUtil.scale(4), 0));
        String[] lyricStyleNames = LyricListStyle.getNames();
        LyricListStyle[] lyricStyles = LyricListStyle.values();
        for (int i = 0, len = lyricStyleNames.length; i < len; i++) {
            CustomRadioButtonMenuItem mi = new CustomRadioButtonMenuItem(lyricStyleNames[i]);
            LyricListStyle style = lyricStyles[i];
            mi.addActionListener(e -> setLyricListStyle(style));
            lyricStyleButtonGroup.add(mi);
            lyricStylePopupMenu.add(mi);
        }

        // 播放模式和均衡器固定在主播放按钮的两端
        controlPanel.setLayout(new PlaybackTransportLayout());
        controlPanel.add(playModeButton);
        controlPanel.add(backwardButton);
        controlPanel.add(lastButton);
        controlPanel.add(playOrPauseButton);
        controlPanel.add(nextButton);
        controlPanel.add(forwardButton);
        controlPanel.add(audioEffectsButton);
        HDEmptyBorder playbackButtonPadding = new HDEmptyBorder(3, 3, 3, 3);
        for (Component button : controlPanel.getComponents())
            ((JComponent) button).setBorder(playbackButtonPadding);
        for (Component button : controlPanel.getComponents()) {
            int edge = button == playOrPauseButton ? 50 : 38;
            button.setPreferredSize(new HDDimension(edge, edge));
            JComponent control = (JComponent) button;
            control.getAccessibleContext().setAccessibleName(control.getToolTipText());
        }

        // 底栏的收藏按钮贴近当前歌曲卡片
        changePaneButton.setBorder(new HDEmptyBorder(3, 4, 3, 4));
        changePaneButton.setAlignmentY(Component.CENTER_ALIGNMENT);
        collectButton.setAlignmentY(Component.CENTER_ALIGNMENT);
        Dimension collectButtonSize = collectButton.getPreferredSize();
        collectButton.setPreferredSize(collectButtonSize);
        collectButton.setMaximumSize(collectButtonSize);
        playbackCardBox.add(changePaneButton);
        playbackCardBox.add(collectButton);

        lyricToolsPanel.add(desktopLyricButton);
        lyricToolsPanel.add(switchLyricTypeButton);
        lyricToolsPanel.add(lyricStyleButton);
        playbackMoreButton.setForeground(ThemeManager.target().text);
        playbackMoreButton.setThemedIcon(ThemeIcon.load("player.more"));
        String playbackMoreTip = I18n.getText("playbackMore");
        playbackMoreButton.setToolTipText(playbackMoreTip);
        playbackMoreButton.getAccessibleContext().setAccessibleName(playbackMoreTip);
        lyricToolsPanel.add(playbackMoreButton);

        playbackToolsPanel.add(mvButton);
        playbackToolsPanel.add(downloadButton);
        playbackToolsPanel.add(commentButton);
        playbackToolsPanel.add(sheetButton);
        volumePanel.setLayout(new BorderLayout(ScaleUtil.scale(2), 0));
        volumePanel.add(muteButton, BorderLayout.WEST);
        volumePanel.add(volumeSlider, BorderLayout.CENTER);
        audioDeviceButton.setPreferredSize(new HDDimension(27, 27));
        audioDeviceButton.addActionListener(e -> showAudioDeviceMenu());
        updateAudioDeviceLabel();
        volumePanel.add(audioDeviceButton, BorderLayout.EAST);
        playbackToolsPanel.add(volumePanel);
        playbackToolsPanel.add(speedButton);
        playbackToolsPanel.add(switchSpectrumButton);
        playbackToolsPanel.add(backgroundEffectButton);
        playbackToolsPanel.add(goToPlayQueueButton);

        controlBox.setBorder(new HDEmptyBorder(4, 11, 4, 11));
        controlBox.add(playbackCardBox);
        controlBox.add(controlPanel);
        controlBox.add(progressBox);
        controlBox.add(lyricToolsPanel);
        controlBox.add(playbackVolumeSlot);
        controlBox.setSidebarSlot(playbackControlsSlot);
        controlBox.install(getLayeredPane());
        playbackToolsPanel.install(getLayeredPane(), playbackMoreButton, backgroundEffectPopupMenu, audioDeviceMenu);
    }

    // 普通播放页把收藏和更多放在曲目信息右下角，并在控制区显示音量
    private void updatePlaybackControlMode(boolean inPlayer, boolean animate) {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> updatePlaybackControlMode(inPlayer, animate));
            return;
        }
        playbackToolsPanel.closeTools();
        FloatingPlaybackBar.Mode mode = inPlayer ? FloatingPlaybackBar.Mode.SIDEBAR
                : currPaneType == CenterPaneType.LYRIC && lyricListStyle.isFolia()
                ? FloatingPlaybackBar.Mode.COMPACT : FloatingPlaybackBar.Mode.FULL;
        backgrounds.setScene(inPlayer ? BackgroundScene.PLAYBACK
                : mode == FloatingPlaybackBar.Mode.COMPACT ? BackgroundScene.FOLIA : BackgroundScene.MAIN);
        if (controlBox.isInSidebar() == inPlayer) {
            controlBox.setMode(mode, animate);
            return;
        }
        if (inPlayer) {
            playbackSidebar.add(collectButton);
            playbackSidebar.add(playbackMoreButton);
            playbackVolumeSlot.add(volumePanel, BorderLayout.CENTER);
            playbackSidebar.doLayout();
            updateLyricMetadata();
            updatePlaybackCoverSize();
        } else {
            playbackCardBox.add(collectButton);
            lyricToolsPanel.add(playbackMoreButton);
            playbackToolsPanel.add(volumePanel, playbackToolsPanel.getComponentZOrder(speedButton));
        }
        controlBox.setMode(mode, animate);
    }

    // 列表可以绘制到底栏下方，滚到底时保留操作最后一项的空间
    private void updatePlaybackClearance(int clearance) {
        CustomList<?>[] lists = {musicList, collectionList, netMusicList, netPlaylistList, netAlbumList, netArtistList,
                netRadioList, netMvList, netRankList, netUserList, itemRecommendList, downloadList, playQueue, netCommentList,
                netSheetList};
        for (CustomList<?> list : lists) list.setBottomClearance(clearance);

        EmptyBorder bottom = new EmptyBorder(0, 0, clearance, 0);
        // 详情页里的收藏按钮始终位于悬浮栏上方
        JComponent[] panels = {netMusicKeywordsPanel, netPlaylistKeywordsPanel, netAlbumKeywordsPanel, netArtistKeywordsPanel,
                netRadioKeywordsPanel, netMvKeywordsPanel, netUserKeywordsPanel};
        for (JComponent panel : panels) panel.setBorder(bottom);
        for (ResourcePage page : new ResourcePage[]{playlistListBox, albumListBox, artistListBox, radioListBox,
                rankListBox, userListBox, recommendItemListBox, collectionItemListBox})
            page.setBottomClearance(clearance);
    }

    // 卸载当前文件
    private void unload() {
        unload(false);
    }

    private void unload(boolean fade) {
        playRequest.incrementAndGet();
        outgoingSession = null;
        reconnectingSession = null;
        preloader.discard();
        closeFadingTrack();
        foliaLyrics.set(null);
        GstMediaSession outgoing = player.unload(fade);
        if (outgoing != null) {
            fadingTrack = outgoing;
            outgoing.fadeOutAndClose(240);
        }
        unloadUI();
        SwingUtilities.invokeLater(() -> {
            if (foliaLyrics.get() != null) return;
            clearLyric();
            refreshLyricListStyle();
        });
        currSong = -1;
    }

    private volatile String statusText = "";
    private static final String PLAYBACK_CARD_HAS_STATUS = "playbackCardHasStatus";

    // 在界面线程显示最新的播放状态
    private void updatePlaybackStatus(String status) {
        statusText = status;
        Runnable refresh = () -> {
            updatePlaybackCard();
            for (CustomList<?> list : new CustomList<?>[]{musicList, netMusicList, playQueue}) {
                if (!list.isShowing()) continue;
                int last = list.getLastVisibleIndex();
                for (int i = Math.max(0, list.getFirstVisibleIndex()); i <= last; i++) {
                    Object value = list.getModel().getElementAt(i);
                    if (value instanceof MusicResource && player.loadedMusicResource((MusicResource) value)) {
                        Rectangle bounds = list.getCellBounds(i, i);
                        if (bounds != null) list.repaint(bounds);
                    }
                }
            }
        };
        if (SwingUtilities.isEventDispatchThread()) refresh.run();
        else SwingUtilities.invokeLater(refresh);
    }

    // 在歌曲卡片显示曲目和状态，空闲时显示一言
    private void updatePlaybackCard() {
        NetMusicInfo musicInfo = player.getMusicInfo();
        AudioFile audioFile = player.getAudioFile();
        boolean hasTrack = musicInfo != null || audioFile != null;
        boolean hasMotto = StringUtil.notEmpty(motto);
        String summary = hasTrack ? (musicInfo != null ? musicInfo.toSimpleString() : audioFile.toString())
                : (hasMotto ? motto : I18n.getText("noLyricMsg"));
        if (!hasTrack) updateLyricMetadata();
        String status = statusText;
        setTitle(hasTrack ? I18n.getText("title") + "（" + status + summary + "）" : I18n.getText("title"));
        String singleLine = StringUtil.shortenBlank(summary).trim();
        boolean showStatus = hasTrack && !I18n.getText("ready").equals(status) && !I18n.getText("playing").equals(status) && !I18n.getText("pausing").equals(status) && !I18n.getText("stopped").equals(status);
        String detail = showStatus ? StringUtil.shortenBlank(status).trim().replaceFirst("[：:]$", "") : "";
        String title = !hasTrack ? summary : musicInfo != null ? musicInfo.getName()
                : audioFile.hasSongName() ? audioFile.getSongName() : audioFile.getPrefix();
        String artist = !hasTrack ? null : musicInfo != null ? musicInfo.getArtist() : audioFile.getArtist();
        title = StringUtil.isEmpty(title) ? singleLine : StringUtil.shortenBlank(title).trim();
        artist = artist == null ? "" : StringUtil.shortenBlank(artist).trim();
        changePaneButton.setTrackText(title, artist, detail);
        playbackStatusLabel.setText(detail);
        playbackStatusLabel.setVisible(!detail.isEmpty());
        copyMottoMenuItem.setEnabled(hasMotto);

        String tip = currPaneType == CenterPaneType.LYRIC ? I18n.getText("changeToTabViewTip") : I18n.getText("changeToLyricViewTip");
        if (hasTrack || hasMotto) {
            String tooltipTitle = SwingText.wrapLineByWidth(title, ScaleUtil.scale(340), Fonts.NORMAL_TINY.getSize());
            String tooltipArtist = SwingText.wrapLineByWidth(artist, ScaleUtil.scale(340), Fonts.NORMAL_TINY.getSize());
            tip = SwingText.renderFontFallback(tooltipTitle + (artist.isEmpty() ? "" : "\n" + tooltipArtist)
                    + (detail.isEmpty() ? "" : "\n" + detail) + "\n" + tip);
        }
        changePaneButton.setToolTipText(tip);
        if (miniDialog != null) {
            CustomLabel info = miniDialog.infoLabel;
            String shortened = StringUtil.shorten(singleLine, RendererConstants.STRING_MAX_LENGTH);
            String miniTitle = wrapPlaybackCardLine(info, info.getIconTextGap(), shortened, info.getPreferredSize().width);
            info.putClientProperty(PLAYBACK_CARD_HAS_STATUS, !detail.isEmpty());
            info.setText(playbackCardHtml(miniTitle, detail));
            info.setToolTipText(SwingText.renderFontFallback(SwingText.wrapLineByWidth(singleLine, ScaleUtil.scale(340))));
        }
    }

    // 使用界面字体，并对缺少的字形选择回退字体
    private String playbackCardHtml(String title, String detail) {
        return SwingText.renderFontFallback(detail.isEmpty() ? title : title + "\n" + detail);
    }

    // Swing 在文本、字号或主题色改变时重建 HTML 视图，需要重新应用状态样式
    private void initPlaybackCardStatusTheme(JComponent card) {
        card.addPropertyChangeListener(BasicHTML.propertyKey, e -> applyPlaybackCardStatusTheme(card));
        applyPlaybackCardStatusTheme(card);
    }

    // 只调整曲名之后的状态行，保留曲名和图标的样式
    private void applyPlaybackCardStatusTheme(JComponent card) {
        View view = (View) card.getClientProperty(BasicHTML.propertyKey);
        if (view == null || !Boolean.TRUE.equals(card.getClientProperty(PLAYBACK_CARD_HAS_STATUS))) return;
        HTMLDocument document = (HTMLDocument) view.getDocument();
        HTMLDocument.Iterator lineBreak = document.getIterator(HTML.Tag.BR);
        int statusStart = -1;
        for (; lineBreak.isValid(); lineBreak.next()) statusStart = lineBreak.getEndOffset();
        if (statusStart < 0) return;
        int start = statusStart;
        int length = document.getLength() - start;
        if (length <= 0) return;

        SimpleAttributeSet style = new SimpleAttributeSet();
        StyleConstants.setFontSize(style, Fonts.TINY_SIZE);
        StyleConstants.setForeground(style, ColorUtil.deriveAlpha(card.getForeground(), 0.5f));
        // BasicHTML 不会自行转发文档属性变化，手动将本次更新传给视图
        DocumentListener listener = new DocumentListener() {
            @Override
            public void insertUpdate(DocumentEvent e) {
            }

            @Override
            public void removeUpdate(DocumentEvent e) {
            }

            @Override
            public void changedUpdate(DocumentEvent e) {
                view.changedUpdate(e, null, view.getViewFactory());
            }
        };
        document.addDocumentListener(listener);
        try {
            document.setCharacterAttributes(start, length, style, false);
        } finally {
            document.removeDocumentListener(listener);
        }
    }

    // 预留封面的位置，按剩余的文字宽度折行
    private String wrapPlaybackCardLine(JComponent card, int iconTextGap, String text, int cardWidth) {
        Insets insets = card.getInsets();
        int width = cardWidth - changePaneImageWidth - iconTextGap
                - insets.left - insets.right - ScaleUtil.scale(4);
        return SwingText.wrapLineByWidth(text, Math.max(1, width), card.getFont().getSize());
    }

    // 界面加载新文件
    private void loadUI(AudioFile file, NetMusicInfo musicInfo) {
        // 显示曲目加载状态
        updatePlaybackStatus(I18n.getText("loadTrack"));
        // 重置当前播放时间
        progress.reset(player.getDurationSeconds());
        // 重置为“播放”
        playOrPauseButton.setIcon(ThemeIcon.dye(playIcon, ThemeManager.target().icon));
        playOrPauseButton.setToolTipText(I18n.getText("playTip"));
        if (miniDialog != null) {
            miniDialog.playOrPauseButton.setIcon(playOrPauseButton.getIcon());
            miniDialog.playOrPauseButton.setToolTipText(playOrPauseButton.getToolTipText());
        }
        // 初始化专辑封面为压缩状态
        albumImageLabel.forceCompress();
        // 重置桌面歌词
        desktopLyricDialog.updateLyric(noLyricStatement, 0);
        // 允许“关闭当前歌曲”
        closeSong.setEnabled(true);
        // 开启频谱动画
        if (showSpectrum) openSpectrum();
        // 开启歌词动画
        if (!lyricTimer.isRunning()) lyricTimer.start();

        boolean isNetMusic = musicInfo != null;

        // 设置 MV、收藏、下载、评论、乐谱按钮
        mvButton.setEnabled(isNetMusic && musicInfo.hasMv());
        collectButton.setEnabled(true);
        downloadButton.setEnabled(isNetMusic);
        commentButton.setEnabled(isNetMusic);
        sheetButton.setEnabled(isNetMusic);
        if (isNetMusic && hasBeenCollected(musicInfo) || hasBeenCollected(file)) {
            collectButton.setIcon(ThemeIcon.dye(hasCollectedIcon, ThemeManager.target().icon));
            collectButton.setToolTipText(I18n.getText("collectedTip"));
        } else {
            collectButton.setIcon(ThemeIcon.dye(collectIcon, ThemeManager.target().icon));
            collectButton.setToolTipText(I18n.getText("collectTip"));
        }

        updateLyricMetadata();
        artistLabel.setCursor(Cursor.getPredefinedCursor(isNetMusic ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
        albumLabel.setCursor(Cursor.getPredefinedCursor(isNetMusic ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
    }

    // 播放页的曲名、歌手和专辑使用当前封面栏的宽度重新折行
    private void updateLyricMetadata() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::updateLyricMetadata);
            return;
        }
        if (!player.loadedMusicResource()) {
            playbackMetadata.update(StringUtil.notEmpty(motto) ? motto : I18n.getText("noLyricMsg"), "", "");
            return;
        }
        MetaMusicInfo info = player.getMetaMusicInfo();
        playbackMetadata.update(info.getName(), info.getArtist(), info.getAlbumName());
    }

    // 界面关闭文件
    private void unloadUI() {
        // 恢复空闲时的歌曲卡片
        updatePlaybackStatus("");
        updateMotto();
        // 重置总时间
        progress.reset(0);
        // 重置为“播放”
        playOrPauseButton.setIcon(ThemeIcon.dye(playIcon, ThemeManager.target().icon));
        playOrPauseButton.setToolTipText(I18n.getText("playTip"));
        // 重置桌面歌词
        desktopLyricDialog.updateLyric(noLyricStatement, 0);
        // 禁止“关闭当前歌曲”
        closeSong.setEnabled(false);
        // 关闭频谱动画
        closeSpectrum();
        // 关闭歌词动画
        lyricTimer.stop();

        // 卸载专辑图片
        setPlaybackCover(ImageConstants.DEFAULT_IMG);
        albumImageLabel.forceCompress();
        changePaneButton.setIcon(new ImageIcon(ImageUtil.radius(ImageUtil.width(ImageConstants.DEFAULT_IMG, changePaneImageWidth), TINY_ARC)));
        if (miniDialog != null) {
            miniDialog.infoLabel.setIcon(changePaneButton.getIcon());
        }
        // 恢复背景
        ThemeManager.track(null);
        backgrounds.setAlbum(null);
        // 禁止 MV、收藏、下载、评论、乐谱
        mvButton.setEnabled(false);
        collectButton.setEnabled(false);
        collectButton.setIcon(ThemeIcon.dye(collectIcon, ThemeManager.target().icon));
        collectButton.setToolTipText(I18n.getText("collectTip"));
        downloadButton.setEnabled(false);
        commentButton.setEnabled(false);
        sheetButton.setEnabled(false);
        // 设置歌曲名称
        updateLyricMetadata();
        artistLabel.setCursor(Cursor.getPredefinedCursor(Cursor.DEFAULT_CURSOR));
        albumLabel.setCursor(Cursor.getPredefinedCursor(Cursor.DEFAULT_CURSOR));
    }

    // 显示专辑图片
    public void showAlbumImage() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::showAlbumImage);
            return;
        }
        MetaMusicInfo metaMusicInfo = player.getMetaMusicInfo();
        BufferedImage albumImage = metaMusicInfo.getAlbumImage();
        if (albumImage == null) albumImage = ImageConstants.DEFAULT_IMG;
        boolean isDefault = albumImage == ImageConstants.DEFAULT_IMG;
        ThemeManager.track(isDefault ? null : albumImage);
        saveAlbumImageMenuItem.setEnabled(!isDefault);
        setPlaybackCover(albumImage);
        // 切换面板专辑图片
        BufferedImage thumbnail = ImageUtil.width(ImageUtil.cropCenterSquare(albumImage), changePaneImageWidth);
        changePaneButton.setIcon(new ImageIcon(ImageUtil.radius(thumbnail, TINY_ARC)));
        if (miniDialog != null) miniDialog.infoLabel.setIcon(changePaneButton.getIcon());
        // 更新背景图片
        backgrounds.setAlbum(isDefault ? null : albumImage);
    }

    // 保存原封面，以封面区当前尺寸生成圆角图
    private void setPlaybackCover(BufferedImage cover) {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> setPlaybackCover(cover));
            return;
        }
        playbackCover = cover;
        updatePlaybackCoverSize();
    }

    // 封面或显示尺寸变化时才重新采样，不跟随底栏动画逐帧缩放
    private void updatePlaybackCoverSize() {
        int size = Math.min(albumImageLabel.getWidth(), albumImageLabel.getHeight());
        if (size <= ScaleUtil.scale(16) || playbackCover == displayedPlaybackCover && size == displayedPlaybackCoverSize)
            return;
        BufferedImage scaled = ImageUtil.width(ImageUtil.cropCenterSquare(playbackCover), size);
        int shadow = Math.min(ScaleUtil.scale(16), size / 5);
        albumImageLabel.setIcon(new ImageIcon(ImageUtil.borderShadow(ImageUtil.radius(scaled, Math.min(ScaleUtil.scale(38), size / 5)), shadow)));
        displayedPlaybackCover = playbackCover;
        displayedPlaybackCoverSize = size;
    }

    // 清空歌词
    private void clearLyric() {
        lyricNavigation.reset();
        lyricList.setModel(emptyLyricListModel);
        lyricListModel.clear();
        statements = null;
        nextLyric = NextLyric.NOT_EXISTS;
    }

    // 为本次加载发布独立请求，等待歌词期间保持所选 Folia 卡片
    private FoliaLyrics beginLyricLoad(boolean showLoadingText) {
        FoliaLyrics request = new FoliaLyrics(null, null);
        foliaLyrics.set(request);
        SwingUtilities.invokeLater(() -> {
            if (foliaLyrics.get() != request) return;
            if (showLoadingText) lyricLoading();
            else clearLyric();
            refreshLyricListStyle();
        });
        return request;
    }

    // 歌词加载中
    private void lyricLoading() {
        clearLyric();
        lyricListModel.addElement(new Statement(0, I18n.getText("lyricLoadingMsg")));

        row = 0;
        nextLyric = NextLyric.LOADING;
        originalRatio = 0;
        lyricScrollPane.setVBarValue(0);
        // 更新歌词面板渲染
        LyricListRenderer renderer = (LyricListRenderer) lyricList.getCellRenderer();
        renderer.setRow(row);
        lyricList.setModel(lyricListModel);
    }

    // 切换子歌词类型时，取消旧请求并重新读入当前歌曲的歌词
    private void loadLyric(AudioFile file, NetMusicInfo musicInfo, LyricType lyricType, boolean reload) {
        if (player.isEmpty()) return;
        FoliaLyrics pending = foliaLyrics.get();
        // 下载完成时会按最新的子歌词类型解析，让正在下载的请求继续。
        if (pending != null && pending.isLoading() && musicInfo != null && !musicInfo.hasLyric()) return;
        loadLyric(file, musicInfo, lyricType, reload, beginLyricLoad(false));
    }

    // 读取歌词并结束本次请求，解析失败时仍需退出加载态
    private void loadLyric(AudioFile file, NetMusicInfo musicInfo, LyricType lyricType, boolean reload, FoliaLyrics request) {
        if (foliaLyrics.get() != request || player.isEmpty()) return;
        LyricData lyricData;
        try {
            lyricData = readLyricData(file, musicInfo, lyricType);
        } catch (RuntimeException e) {
            applyLoadedLyrics(request, null, lyricType, reload);
            throw e;
        }
        applyLoadedLyrics(request, lyricData, lyricType, reload);
    }

    // 解析本地或在线歌词，结果在界面线程中统一发布
    private LyricData readLyricData(AudioFile file, NetMusicInfo musicInfo, LyricType lyricType) {
        // 本地音乐歌词
        if (musicInfo == null) {
            // 优先读取 LML 歌词
            File lyricFile = file.toLmlFile();
            if (!lyricFile.exists()) lyricFile = file.toLyricFile();
            boolean exists = lyricFile.exists();
            // 从歌词文件读取歌词，若不存在，读取内嵌歌词
            String lyric = exists ? FileUtil.readStr(lyricFile, FileUtil.getCharsetName(lyricFile)) : MediaUtil.getEmbeddedLyric(file);
            String subLyric = null;
            // 罗马音
            if (lyricType == LyricType.ROMA) subLyric = LangUtil.toRomaji(lyric);
                // 繁体
            else if (lyricType == LyricType.TRADITIONAL_CN) subLyric = LangUtil.toTraditionalChinese(lyric);

            return new LyricData(lyric, subLyric);
        }
        // 在线音乐歌词
        if (musicInfo.hasLyric()) {
            String lyric = musicInfo.getLyric();
            String subLyric = null;
            if (lyricType == LyricType.TRANSLATION) subLyric = musicInfo.getTrans();
                // 罗马音
            else if (lyricType == LyricType.ROMA)
                subLyric = musicInfo.hasRoma() ? musicInfo.getRoma() : LangUtil.toRomaji(lyric);
                // 繁体
            else if (lyricType == LyricType.TRADITIONAL_CN) subLyric = LangUtil.toTraditionalChinese(lyric);
            return new LyricData(lyric, subLyric);
        }
        return null;
    }

    // 仅让当前歌曲的歌词结果切换卡片和更新歌词列表
    private void applyLoadedLyrics(FoliaLyrics request, LyricData lyricData, LyricType type, boolean reload) {
        String lyricStr = lyricData == null ? "" : lyricData.getLyricStr();
        String cleaned = LyricUtil.cleanLyricStr(LyricUtil.getAppropriateLyricStr(lyricStr, verbatimTimeline));
        int lyricState = lyricData == null || StringUtil.isEmpty(cleaned) ? LyricState.NOT_EXISTS : lyricData.getLyricState();
        List<Statement> loaded = lyricData == null ? Collections.emptyList() : lyricData.getStatements();
        FoliaLyrics lyrics = lyricState == LyricState.OK && ListUtil.notEmpty(loaded) ? new FoliaLyrics(loaded, type) : null;
        SwingUtilities.invokeLater(() -> {
            if (!foliaLyrics.compareAndSet(request, lyrics)) return;
            showLoadedLyrics(loaded, lyricState, reload);
            refreshLyricListStyle();
        });
    }

    // 更新普通歌词列表、桌面歌词使用的时间轴和滚动位置
    private void showLoadedLyrics(List<Statement> loaded, int lyricState, boolean reload) {
        clearLyric();
        statements = loaded;
        if (lyricState == LyricState.BAD_FORMAT)
            lyricListModel.addElement(new Statement(0, I18n.getText("badFormatLyricMsg")));
        else if (lyricState == LyricState.NOT_EXISTS)
            lyricListModel.addElement(new Statement(0, I18n.getText("noLyricMsg")));
        if (ListUtil.notEmpty(statements)) {
            for (Statement statement : statements) lyricListModel.addElement(statement);
        }
        // 标记为无歌词 / 不支持滚动
        nextLyric = lyricState == LyricState.BAD_FORMAT ? NextLyric.BAD_FORMAT : lyricState == LyricState.NOT_EXISTS ? NextLyric.NOT_EXISTS : 0;
        row = lyricState == LyricState.BAD_FORMAT || lyricState == LyricState.NOT_EXISTS ? 0 : -1;

        originalRatio = 0;
        lyricScrollPane.setVBarValue(0);
        // 更新歌词面板渲染
        LyricListRenderer renderer = (LyricListRenderer) lyricList.getCellRenderer();
        renderer.setRow(row);
        lyricList.setModel(lyricListModel);
        lyricList.updateActiveIndex();
        if (reload) seekLyric(player.getCurrTimeSeconds());
    }

    // 播放会话出错后重置
    private void resetSession(GstMediaSession previous) {
        GstMediaSession replacement = player.reopenSession(previous);
        if (replacement == null) return;
        SwingUtilities.invokeLater(() -> {
            if (player.getSession() != replacement || !player.isPlaying()) return;
            playLoaded(false);
            seekLyric(0);
        });
    }

    // 返回音效面板编辑的共享参数
    public AudioEffectSettings getAudioEffects() {
        return audioEffects;
    }

    @Override
    public void postPlaybackEvent(Runnable event) {
        SwingUtilities.invokeLater(event);
    }

    public PlaybackPreferences getPlaybackPreferences() {
        return playbackPreferences;
    }

    public MediaNetworkSettings getMediaNetworkSettings() {
        return mediaNetworkSettings;
    }

    public GstMediaSession getSessionForDiagnostics() {
        VideoDialog video = videoDialog;
        GstMediaSession session = video == null || !video.isVisible() ? null : video.getSession();
        return session == null ? player.getSession() : session;
    }

    public void setMediaNetworkSettings(MediaNetworkSettings settings) {
        mediaNetworkSettings = settings;
        AudioQuality.preferLossless = settings.preferLossless;
        preloader.discard();
    }

    public void applyMediaCacheLimit() {
        long limit = maxCacheSize * 1024L * 1024L;
        globalExecutor.execute(() -> {
            try {
                PlaybackCache.trimMedia(limit);
            } catch (IOException failure) {
                LogUtil.error("调整媒体缓存容量失败", failure);
            }
        });
    }

    public AudioOutputSettings getAudioOutputSettings() {
        return audioOutputSettings;
    }

    public void setPlaybackPreferences(PlaybackPreferences settings) {
        if (playbackPreferences.equals(settings)) return;
        boolean outputChanged = (playbackPreferences.transition == PlaybackPreferences.Transition.CROSSFADE)
                != (settings.transition == PlaybackPreferences.Transition.CROSSFADE);
        playbackPreferences = settings;
        preloader.discard();
        if (outputChanged && audioOutputSettings.mode == AudioOutputSettings.Mode.EXCLUSIVE) refreshAudioOutput();
    }

    public void setAudioOutputSettings(AudioOutputSettings settings) {
        if (audioOutputSettings.equals(settings)) return;
        if (!audioOutputSettings.deviceId.equals(settings.deviceId)) forgetAudioDeviceRestore();
        audioOutputSettings = settings;
        updateAudioDeviceLabel();
        if (audioDeviceMenu.isVisible()) updateAudioDeviceSelection();
        refreshAudioOutput();
    }

    public AudioOutputSettings getMusicOutputSettings() {
        AudioOutputSettings output = audioOutputSettings;
        // 交叉淡化需要同时打开两个输出，共享端点允许系统混合
        if (output.mode == AudioOutputSettings.Mode.EXCLUSIVE && playbackPreferences.transition == PlaybackPreferences.Transition.CROSSFADE)
            return output.withMode(AudioOutputSettings.Mode.WASAPI);
        return output;
    }

    // 记住离开的活动端点，临时使用系统输出，原设备回来时切回同一个端点
    private void audioDevicesChanged() {
        String currentDefault = AudioDevices.getDefaultDevice();
        String oldDefault = knownDefaultAudioDevice;
        knownDefaultAudioDevice = currentDefault;
        List<AudioDevices.Device> devices = AudioDevices.getDevices();
        GstMediaSession session = player.getSession();
        AudioOutputSettings output = audioOutputSettings;
        boolean removed = !output.deviceId.isEmpty() && !hasAudioDevice(devices, output.deviceId);
        if (audioDeviceToRestore.isEmpty()) {
            String disconnected = session == null ? "" : session.getDisconnectedDeviceId();
            if (removed) audioDeviceToRestore = output.deviceId;
            else if (output.deviceId.isEmpty() && (session != null || videoDialog != null)) {
                if (!disconnected.isEmpty() && !hasAudioDevice(devices, disconnected))
                    audioDeviceToRestore = disconnected;
                else if (!oldDefault.isEmpty() && !hasAudioDevice(devices, oldDefault))
                    audioDeviceToRestore = oldDefault;
            }
        }
        if (removed) audioOutputSettings = output.withDevice("");
        String returning = audioDeviceToRestore;
        boolean restore = !returning.isEmpty() && hasAudioDevice(devices, returning);
        if (restore) {
            audioDeviceToRestore = "";
            audioOutputSettings = audioOutputSettings.withDevice(returning);
        }
        if (restore || removed || output.deviceId.isEmpty() && !oldDefault.isEmpty() && !oldDefault.equals(currentDefault)) {
            preloader.discard();
            closeFadingTrack();
        }
        if (restore) {
            if (session != null) session.restoreAudioDevice(returning);
            if (videoDialog != null) videoDialog.restoreAudioDevice(returning);
        } else {
            if (session != null) session.audioDevicesChanged();
            if (videoDialog != null) videoDialog.audioDevicesChanged();
        }
        updateAudioDeviceLabel();
        if (audioDeviceMenu.isVisible() && refreshAudioDeviceChoices()) {
            audioDeviceMenu.show(audioDeviceButton, 0, 0);
            audioDeviceMenu.pack();
        }
    }

    private boolean hasAudioDevice(List<AudioDevices.Device> devices, String id) {
        return devices.stream().anyMatch(device -> device.id.equals(id));
    }

    // 手动选中输出后，以用户的新选择为准
    private void forgetAudioDeviceRestore() {
        audioDeviceToRestore = "";
        GstMediaSession session = player.getSession();
        if (session != null) session.forgetDisconnectedDevice();
    }

    // 音量工具组的设备按钮只切换端点，高级参数由设置页管理
    private void showAudioDeviceMenu() {
        refreshAudioDeviceChoices();
        audioDeviceMenu.show(audioDeviceButton, 0, 0);
    }

    // 设备快照更新时保留仍可用的菜单项、悬停状态及文字位置
    private boolean refreshAudioDeviceChoices() {
        Map<String, String> names = new LinkedHashMap<>();
        names.put("", I18n.getText("settingsAudioDefault"));
        for (AudioDevices.Device device : AudioDevices.getDevices()) names.put(device.id, device.name);
        boolean layoutChanged = audioDeviceChoices.entrySet().removeIf(entry -> {
            if (names.containsKey(entry.getKey())) return false;
            CustomRadioButtonMenuItem item = entry.getValue();
            if (item.isArmed() && audioDeviceMenu.isVisible())
                MenuSelectionManager.defaultManager().setSelectedPath(new MenuElement[]{audioDeviceMenu});
            audioDeviceMenu.remove(item);
            return true;
        });
        boolean showSeparator = names.size() > 1;
        if (!showSeparator && audioDeviceSeparator.getParent() == audioDeviceMenu) {
            audioDeviceMenu.remove(audioDeviceSeparator);
            layoutChanged = true;
        }
        int index = 0;
        for (Map.Entry<String, String> entry : names.entrySet()) {
            String text = SwingText.renderFontFallback(entry.getValue());
            CustomRadioButtonMenuItem item = audioDeviceChoices.computeIfAbsent(entry.getKey(),
                    id -> createAudioDeviceChoice(id, text));
            if (!text.equals(item.getText())) {
                item.setText(text);
                layoutChanged = true;
            }
            layoutChanged |= placeAudioDeviceMenuComponent(item, index);
            if (++index == 1 && showSeparator) {
                audioDeviceSeparator.setForeground(ThemeManager.target().text);
                layoutChanged |= placeAudioDeviceMenuComponent(audioDeviceSeparator, index);
                index++;
            }
        }
        updateAudioDeviceSelection();
        return layoutChanged;
    }

    // 新项加入菜单，已有项仅在顺序改变时移动
    private boolean placeAudioDeviceMenuComponent(Component component, int index) {
        if (component.getParent() != audioDeviceMenu) audioDeviceMenu.add(component, index);
        else if (audioDeviceMenu.getComponentZOrder(component) != index)
            audioDeviceMenu.setComponentZOrder(component, index);
        else return false;
        return true;
    }

    // 只更新改变的选中项，保留其尺寸和鼠标当前所在的行
    private void updateAudioDeviceSelection() {
        audioDeviceChoices.forEach((id, item) -> {
            boolean selected = id.equals(audioOutputSettings.deviceId);
            if (item.isSelected() != selected) item.setSelected(selected);
        });
    }

    private CustomRadioButtonMenuItem createAudioDeviceChoice(String id, String text) {
        CustomRadioButtonMenuItem item = new CustomRadioButtonMenuItem(text, true);
        item.setForeground(ThemeManager.target().text);
        item.addActionListener(e -> {
            forgetAudioDeviceRestore();
            setAudioOutputSettings(audioOutputSettings.withDevice(id));
        });
        return item;
    }

    private void updateAudioDeviceLabel() {
        String id = audioOutputSettings.deviceId;
        String label = I18n.getText("settingsAudioDefault");
        for (AudioDevices.Device device : AudioDevices.getDevices()) {
            if (device.id.equals(id.isEmpty() ? knownDefaultAudioDevice : id)) {
                label = device.name;
                break;
            }
        }
        audioDeviceButton.setToolTipText(SwingText.renderFontFallback(label));
        audioDeviceButton.getAccessibleContext().setAccessibleName(I18n.getText("settingsAudioDevice") + " · " + label);
    }

    private void refreshAudioOutput() {
        preloader.discard();
        closeFadingTrack();
        if (player.getSession() != null) playExecutor.execute(() -> {
            GstMediaSession current = player.getSession();
            if (current == null) return;
            double position = current.getPositionSeconds();
            boolean playing = current.isPlayRequested();
            try {
                GstMediaSession replacement = player.reopenSession(current);
                if (replacement == null) return;
                replacement.seek(position);
                if (playing) replacement.play(playbackPreferences.smoothPause ? 150 : 0);
            } catch (RuntimeException failure) {
                SwingUtilities.invokeLater(() -> UiErrors.handlePlaybackException(failure, THIS));
            }
        });
        if (videoDialog != null) videoDialog.refreshAudioOutput();
    }

    // 将音效实时同步到音乐和已打开的 MV
    public void applyAudioEffects() {
        player.setAudioEffects(audioEffects);
        if (videoDialog != null) videoDialog.applyAudioEffects();
    }

    // 音效面板与底栏速度按钮共用音乐播放速度
    public void setPlaybackSpeed(double speed) {
        player.setSpeed(currSpeed = speed);
    }

    // 将两个播放器的播放速度恢复到 1.0 倍
    public void resetPlaybackSpeed() {
        setPlaybackSpeed(DEFAULT_SPEED);
        currVideoSpeed = DEFAULT_SPEED;
        if (videoDialog != null) videoDialog.setSpeed(DEFAULT_SPEED);
    }

    // 初始化播放器参数和事件，切歌后只处理当前会话的回调
    public void initPlayer() {
        GstMediaSession session = player.getSession();
        player.setMute(isMute);
        player.setVolume((float) volumeSlider.getValue() / MAX_VOLUME);
        player.setSpeed(currSpeed);
        player.setAudioEffects(audioEffects);
        PlaybackController.Binding binding = playback.bind(session);
        session.setListener(new GstMediaSession.Listener() {
            @Override
            public void stateChanged() {
                if (!binding.active(player.getSession()) || session.hasFailed()) return;
                String status = binding.state() == PlaybackController.State.LOADING ? I18n.getText("loadTrack") : player.isPlaying() ? I18n.getText("playing")
                        : player.isPaused() ? I18n.getText("pausing") : player.isLoaded() && session.isPrepared() ? I18n.getText("ready") : statusText;
                if (!status.equals(statusText)) updatePlaybackStatus(status);
            }

            @Override
            public void timeChanged(double position, double duration, double buffered) {
                if (!binding.active(player.getSession())) return;
                position = binding.position(position);
                updateMediaDuration(duration);
                progress.update(binding, position, duration);
                updatePlaybackLyrics(position);
                if (outgoingSession != session) considerNextTrack(session, position, duration);
            }

            @Override
            public void spectrum(float[] magnitudes, int sampleRate) {
                if (!binding.active(player.getSession())) return;
                if (spectrumTimer.isRunning())
                    player.processMagnitudes(magnitudes, SpectrumConstants.UPDATE_INTERVAL, spectrumPanel.getBarCount(), sampleRate);
                backgrounds.spectrum(magnitudes, sampleRate);
                foliaLyricPanel.updateAudio(magnitudes, SpectrumConstants.THRESHOLD);
            }

            @Override
            public void failed(GstMediaException failure) {
                if (!binding.active(player.getSession()) || outgoingSession == session) return;
                handleMediaFailure(session, failure);
            }

            @Override
            public void ended() {
                if (!binding.active(player.getSession()) || outgoingSession == session) return;
                if (playQueuedTrack(session, false)) return;
                preloader.discard();
                executePlayback(playback.ended(currPlayMode, currSong, playQueueModel.size()));
            }
        });
    }

    // 元数据缺失或本地头信息明显不准确时，采用管线报告的实际时长
    private void updateMediaDuration(double duration) {
        if (duration <= 0) return;
        MetaMusicInfo info = player.getMetaMusicInfo();
        if (info.hasDuration() && (player.loadedNetMusic() || Math.abs(duration - info.getDuration()) <= 2)) return;
        info.setDuration(duration);
        if (player.loadedNetMusic()) player.getMusicInfo().setDuration(duration);
        else if (player.loadedAudioFile()) player.getAudioFile().setDuration(duration);
        if (musicList.isShowing()) musicList.repaint();
        else if (netMusicList.isShowing()) netMusicList.repaint();
        else if (playQueue.isShowing()) playQueue.repaint();
        controlBox.reposition();
    }

    // 音源链接失效时只刷新当前曲目，切歌后丢弃旧任务
    private void handleMediaFailure(GstMediaSession session, GstMediaException failure) {
        NetMusicInfo info = player.getMusicInfo();
        LogUtil.error("GStreamer 音频播放失败", failure);
        if (info != null && (failure.getKind() == GstMediaException.Kind.NETWORK
                || failure.getKind() == GstMediaException.Kind.PLAYBACK && session.isCachedMedia())) {
            recoverNetwork(session, info, session.needsAdaptivePipeline(), session.isCachedMedia()
                    || failure.getMessage().matches("(?s).*\\b(?:401|403|404|410)\\b.*"));
            return;
        }
        player.countSessionError();
        if (player.sessionErrorExceeded() || failure.getKind() != GstMediaException.Kind.OUTPUT) {
            stopPlayback();
            updatePlaybackStatus(I18n.getText("loadTrackFailed"));
            return;
        }
        playExecutor.execute(() -> {
            if (session != player.getSession()) return;
            try {
                resetSession(session);
            } catch (RuntimeException error) {
                LogUtil.error("重新加载 GStreamer 音频失败", error);
                GstDiagnostics.recordFailure("Audio output recovery", error);
                SwingUtilities.invokeLater(() -> {
                    if (session == player.getSession()) {
                        stopPlayback();
                        updatePlaybackStatus(I18n.getText("loadTrackFailed"));
                    }
                });
            }
        });
    }

    // 先尝试续连原链接，失效链接再换源，每一步仅操作触发失败的会话
    private void recoverNetwork(GstMediaSession session, NetMusicInfo info, boolean adaptive, boolean refreshUrl) {
        if (session != player.getSession()) return;
        int attempt = adaptive ? 1 : player.tryNetworkRecovery(session);
        if (attempt == 0) {
            reconnectingSession = null;
            stopPlayback();
            updatePlaybackStatus(I18n.getText("loadTrackFailed"));
            return;
        }
        boolean refresh = !adaptive && (refreshUrl || attempt > 1);
        reconnectingSession = session;
        preloader.discard();
        updatePlaybackStatus(refresh ? I18n.getText("refreshUrl") : I18n.getText("loadTrack"));
        Timer delay = new Timer(adaptive ? 0 : 250 * attempt, event -> globalExecutor.execute(() -> {
            if (session != player.getSession()) return;
            try {
                NetMusicInfo refreshed = null;
                if (refresh) {
                    refreshed = info.copyForPlaybackUrl();
                    sources.fillMusicUrl(refreshed, false);
                    if (!refreshed.hasPlayUrl()) throw new InvalidResourceException("未找到可重连的音源");
                }
                GstMediaSession replacement = player.reopenSession(session, true,
                        adaptive || session.usesAdaptivePipeline(), session.isCachedMedia(), refreshed);
                SwingUtilities.invokeLater(() -> {
                    if (reconnectingSession == session) reconnectingSession = null;
                    if (replacement != null && replacement == player.getSession() && !replacement.hasFailed())
                        seekLyric(replacement.getPositionSeconds());
                });
            } catch (RuntimeException failure) {
                LogUtil.error("重新连接音源失败", failure);
                GstDiagnostics.recordFailure("Audio source recovery", failure);
                SwingUtilities.invokeLater(() -> recoverNetwork(session, info, false, true));
            }
        }));
        delay.setRepeats(false);
        delay.start();
    }

    // 用同一个 GStreamer 时钟推进普通歌词和逐字高亮
    private void updatePlaybackLyrics(double position) {
        List<Statement> activeLyrics = statements;
        if (nextLyric < 0 || activeLyrics == null || activeLyrics.isEmpty()) return;
        int next = LyricTimeline.next(activeLyrics, position, lyricOffset);
        if (nextLyric != next) {
            int distance = Math.abs(next - nextLyric);
            row = next - 1;
            nextLyric = next;
            originalRatio = 0;
            ((LyricListRenderer) lyricList.getCellRenderer()).setRow(row);
            desktopLyricDialog.updateLyric(activeLyrics.get(Math.max(0, row)), 0);
            if (distance > 4) seekLyric(position);
            else lyricNavigation.advance();
        }
        updateOriginalDrop(position);
        if (nextLyric > 0 && nextLyric < activeLyrics.size() && position + 0.15 > activeLyrics.get(nextLyric).getTime() - lyricOffset)
            originalRatio = 1;
        else updateOriginalRatio(position);
    }

    // 更新 OriginalDrop
    private void updateOriginalDrop(double t) {
        if (nextLyric <= 0 || ThemeManager.reduceMotion) return;
        boolean desktop = desktopLyricDialog.isShowing();
        if (!desktop && !lyricScrollPane.isShowing()) return;
        Statement ls = statements.get(nextLyric - 1);
        double lineStartTime = ls.getTime();
        HighlightLyric hl = desktopLyricDialog.getHighlightLyric();
        HighlightLyric rhl = ((LyricListRenderer) lyricList.getCellRenderer()).getHl();
        // 逐字歌词
        if (hl.isByWord()) {
            if (desktop) hl.updateWordEffects(t, lineStartTime - lyricOffset);
            if (rhl != null) rhl.updateWordEffects(t, lineStartTime - lyricOffset);
        }
        // 非逐字歌词
        else {
            Statement ns = nextLyric < statements.size() ? statements.get(nextLyric) : null;
            double lineEndTime = ls.hasEndTime() ? ls.getEndTime() - lyricOffset
                    : ns != null ? ns.getTime() - lyricOffset
                    : player.getDurationSeconds();
            if (desktop) hl.updateNormalWordEffects(t, lineStartTime - lyricOffset, lineEndTime);
            if (rhl != null) rhl.updateNormalWordEffects(t, lineStartTime - lyricOffset, lineEndTime);
        }
    }

    // 更新歌词比率
    private void updateOriginalRatio(double t) {
        HighlightLyric hl = desktopLyricDialog.getHighlightLyric();
        double tempRatio = 0;
        if (nextLyric > 0) {
            Statement ls = statements.get(nextLyric - 1);
            double lineStartTime = ls.getTime();
            if (hl.isByWord()) {
                tempRatio = hl.computeRatio(t, lineStartTime - lyricOffset);
            } else {
                Statement ns = nextLyric < statements.size() ? statements.get(nextLyric) : null;
                double lineEndTime = ls.hasEndTime() ? ls.getEndTime() - lyricOffset
                        : ns != null ? ns.getTime() - lyricOffset
                        : player.getDurationSeconds();
                tempRatio = (t - lineStartTime + lyricOffset) / (lineEndTime - lineStartTime + lyricOffset);
            }
        }
        originalRatio = Double.isFinite(tempRatio) ? Math.max(0, Math.min(1, tempRatio)) : 0;
    }

    // 播放载入的歌曲
    private void playLoaded(boolean replay) {
        GstMediaSession current = player.getSession();
        if (current != null && current.hasFailed()) {
            if (current == reconnectingSession) {
                if (player.play()) showPlayingControls();
                return;
            }
            player.resetNetworkRecovery();
            playExecutor.execute(() -> {
                if (current != player.getSession()) return;
                try {
                    GstMediaSession replacement = player.reopenSession(current);
                    if (replacement == null) return;
                    SwingUtilities.invokeLater(() -> {
                        if (player.getSession() != replacement) return;
                        playLoaded(true);
                        seekLyric(0);
                    });
                } catch (RuntimeException failure) {
                    SwingUtilities.invokeLater(() -> {
                        if (player.getSession() == current || player.getSession() == null && player.isStopped())
                            UiErrors.handlePlaybackException(failure, THIS);
                    });
                }
            });
            return;
        }
        if (current == null) return;
        // 播放器停止后重新播放需要手动同步状态
        if (player.isStopped()) updatePlaybackStatus(I18n.getText("playing"));
        if (replay) player.replay();
        else if (!player.play()) return;
        showPlayingControls();
    }

    private void showPlayingControls() {
        // 开始播放，若播放成功则更新 UI
        playOrPauseButton.setIcon(ThemeIcon.dye(pauseIcon, ThemeManager.target().icon));
        playOrPauseButton.setToolTipText(I18n.getText("pauseTip"));
        if (miniDialog != null) {
            miniDialog.playOrPauseButton.setIcon(playOrPauseButton.getIcon());
            miniDialog.playOrPauseButton.setToolTipText(playOrPauseButton.getToolTipText());
        }
        // 专辑封面回弹动画
        albumImageLabel.animateRebound();
        // 刷新播放中的图标
        if (musicList.isShowing()) musicList.repaint();
        else if (netMusicList.isShowing()) netMusicList.repaint();
        else if (playQueue.isShowing()) playQueue.repaint();
    }

    // 在全部解码完之前解析下一首；普通模式可选预滚，淡化模式必须准备好独立音源
    private void considerNextTrack(GstMediaSession session, double position, double duration) {
        PlaybackPreferences settings = playbackPreferences;
        if (!session.isPlayRequested() || !settings.preload && settings.transition == PlaybackPreferences.Transition.NORMAL)
            return;
        int index = nextAutomaticIndex();
        if (index < 0) return;
        MusicResource resource = playQueueModel.get(index);
        preloader.plan(session, resource, index, settings);
        if (settings.transition == PlaybackPreferences.Transition.CROSSFADE && duration > 0 && !timeBar.getValueIsAdjusting()
                && (duration - position) / currSpeed <= settings.fadeSeconds && position > 0)
            playQueuedTrack(session, true);
    }

    private int nextAutomaticIndex() {
        int count = playQueueModel.size();
        return count < 2 ? -1 : playback.queue.next(currPlayMode, currSong, count, true);
    }

    private boolean playQueuedTrack(GstMediaSession origin, boolean overlap) {
        QueuedTrack track = preloader.current();
        if (track == null || track.origin != origin || track.index != nextAutomaticIndex()
                || track.index >= playQueueModel.size() || playQueueModel.get(track.index) != track.resource)
            return false;
        GstMediaSession next = track.ready(overlap, currSpeed);
        return next != null && adoptQueuedTrack(track, next, overlap);
    }

    private boolean adoptQueuedTrack(QueuedTrack track, GstMediaSession next, boolean overlap) {
        GstMediaSession origin = track.origin;
        if (outgoingSession == origin || track.index >= playQueueModel.size()
                || playQueueModel.get(track.index) != track.resource || !preloader.adopt(track, next)) return false;
        closeFadingTrack();
        currSong = track.index;
        playQueue.setSelectedIndex(currSong);
        if (currPlayMode == PlayMode.SHUFFLE) playback.queue.accept(currSong);
        resetEffectsForTrack();
        initPlayer();
        if (origin != next) {
            if (overlap) {
                long fade = Math.max(1, Math.round(1000 * (origin.getDurationSeconds() - origin.getPositionSeconds()) / currSpeed));
                fadingTrack = origin;
                origin.fadeOutAndClose(fade);
                next.play(fade);
            } else {
                origin.close();
                next.play();
            }
        }
        loadUI(track.file(), track.info());
        updatePlaybackStatus(I18n.getText("playing"));
        showPlayingControls();
        historyModel.removeElement(track.resource);
        historyModel.add(0, track.resource);
        if (historyModel.size() > maxHistoryCount) historyModel.remove(historyModel.size() - 1);
        AudioFile file = track.file();
        NetMusicInfo info = track.info();
        FoliaLyrics lyrics = beginLyricLoad(info != null && !info.hasLyric());
        globalExecutor.execute(() -> {
            try {
                if (info != null) details.fillLyric(info);
                if (player.getSession() == next && player.loadedMusicResource(track.resource))
                    loadLyric(file, info, currLyricType, false, lyrics);
            } catch (Exception failure) {
                LogUtil.error("加载下一首歌词失败", failure);
            }
        });
        return true;
    }

    private void resetEffectsForTrack() {
        if (playbackPreferences.keepEffects || !player.loadedMusicResource()) return;
        int gain = audioEffects.get(AudioEffectSettings.Parameter.REPLAY_GAIN);
        int album = audioEffects.get(AudioEffectSettings.Parameter.ALBUM_GAIN);
        audioEffects.reset();
        audioEffects.set(AudioEffectSettings.Parameter.REPLAY_GAIN, gain);
        audioEffects.set(AudioEffectSettings.Parameter.ALBUM_GAIN, album);
    }

    private void closeFadingTrack() {
        GstMediaSession fading = fadingTrack;
        fadingTrack = null;
        if (fading != null) fading.close();
    }

    // 添加到下一首播放
    private void nextPlay(CustomList<?> list) {
        DefaultListModel<?> model = (DefaultListModel<?>) list.getModel();

        Object obj = list.getSelectedValue();

        // 下载列表先创建实例
        if (list == downloadList) {
            Task task = (Task) obj;
            AudioFile audioFile = new AudioFile(task.getDest());
            if (!audioFile.exists()) {
                new TipDialog(THIS, I18n.getText("fileNotFoundMsg")).showDialog();
                return;
            }
            MediaUtil.fillAudioFileInfo(audioFile);
            obj = audioFile;
        }

        // 判断歌曲是否正在播放
        if (player.loadedMusicResource((MusicResource) obj)) {
            new TipDialog(THIS, I18n.getText("alreadyPlayingMsg")).showDialog();
            return;
        }

        // 先判断歌曲在不在播放队列；若在，先删除
        for (int i = 0, size = playQueueModel.size(); i < size; i++) {
            if (playQueueModel.get(i).equals(obj)) {
                // 解决删除元素带来的性能问题
                playQueue.setModel(emptyListModel);
                playQueueModel.remove(i);
                if (i < currSong) currSong--;
                playQueue.setModel(playQueueModel);
                break;
            }
        }

        // 将单首歌曲加到当前播放歌曲之后(若不在播放队列)
        int in = Math.min(currSong + 1, playQueueModel.size());
        playQueueModel.add(in, (MusicResource) obj);
        new TipDialog(THIS, I18n.getText("nextPlaySuccessMsg")).showDialog();
    }

    private void requestPlayback(CustomList<?> list, boolean allowRetry) {
        requestPlayback(list, allowRetry, true, 0);
    }

    // 提交前固定队列项。快速切歌时，尚未开始或仍在等待网络的请求不得覆盖新选择。
    private void requestPlayback(CustomList<?> list, boolean allowRetry, boolean instantPlay, double position) {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> requestPlayback(list, allowRetry, instantPlay, position));
            return;
        }
        Object selected = list.getSelectedValue();
        if (selected == null) return;
        if (list == downloadList) {
            AudioFile downloaded = new AudioFile(((Task) selected).getDest());
            if (!downloaded.exists()) {
                new TipDialog(THIS, I18n.getText("fileNotFoundMsg")).showDialog();
                return;
            }
            selected = downloaded;
        }
        if (!(selected instanceof MusicResource)) return;
        QueueSelection selection = QueueSelection.select(playQueue, playQueueModel, list, (MusicResource) selected,
                list == downloadList || list.getModel() == netMusicListModel, currSong);
        if (selection == null) return;
        long request = playRequest.incrementAndGet();
        outgoingSession = player.getSession();
        preloader.discard();
        closeFadingTrack();
        currSong = selection.index;
        playExecutor.execute(() -> {
            try {
                playSelected(selection, request, allowRetry, instantPlay, position);
            } finally {
                SwingUtilities.invokeLater(() -> {
                    if (request == playRequest.get()) outgoingSession = null;
                });
            }
        });
    }

    private void playSelected(QueueSelection selection, long request, boolean allowRetry, boolean instantPlay, double position) {
        if (request != playRequest.get()) return;
        boolean isAudioFile = selection.resource instanceof AudioFile;
        AudioFile file = isAudioFile ? (AudioFile) selection.resource : null;
        NetMusicInfo musicInfo = isAudioFile ? null : (NetMusicInfo) selection.resource;
        if (isAudioFile) {
            if (!file.exists()) {
                SwingUtilities.invokeLater(() -> {
                    if (request != playRequest.get()) return;
                    if (allowRetry) {
                        retryPlay();
                        return;
                    }
                    ConfirmDialog confirmDialog = new ConfirmDialog(THIS, I18n.getText("askRemoveFileNotFoundMsg"), I18n.getText("yes"), I18n.getText("no"));
                    confirmDialog.showDialog();
                    if (request == playRequest.get() && confirmDialog.getResponse() == ConfirmDialogOptions.YES) {
                        selection.removeMissing(playQueueModel);
                        updateCurrSong();
                        new TipDialog(THIS, I18n.getText("removeSuccessMsg")).showDialog();
                    }
                });
                return;
            }
            // 如果歌曲信息不完整，获取歌曲文件的头信息
            if (!file.isIntegrated()) MediaUtil.fillAudioFileInfo(file);
        }
        // 在线音乐
        else {
            try {
                // 如果歌曲信息不完整，获取歌曲额外的信息(除了 url)
                if (!player.hasCachedMedia(musicInfo)) details.fillMusicInfo(musicInfo);
                SwingUtilities.invokeLater(() -> updateRenderer(netMusicList));
            } catch (Exception e) {
                if (request != playRequest.get()) return;
                UiErrors.handleResourceException(e, THIS);
                if (allowRetry) retryPlay();
                return;
            }
        }
        if (request != playRequest.get()) return;
        FoliaLyrics lyricRequest = beginLyricLoad(!isAudioFile && !musicInfo.hasLyric());
        try {
            resetEffectsForTrack();
            player.load(file, musicInfo);
            reconnectingSession = null;
            SwingUtilities.invokeLater(() -> {
                if (request == playRequest.get()) loadUI(file, musicInfo);
            });

            // 本地音乐直接加载歌词，在线音乐等待歌词缓冲完成再加载 url
            if (isAudioFile) {
                loadLyric(file, null, currLyricType, false, lyricRequest);
            } else {
                NetMusicInfo finalMusicInfo = musicInfo;
                Future<?> lyricTask = globalExecutor.submit(() -> {
                    try {
                        details.fillLyric(finalMusicInfo);
                    } catch (Exception e) {
                        LogUtil.error("获取在线歌词失败", e);
                    } finally {
                        if (request != playRequest.get() || finalMusicInfo != player.getMusicInfo()) return;
                        try {
                            loadLyric(null, finalMusicInfo, currLyricType, false, lyricRequest);
                        } catch (RuntimeException e) {
                            LogUtil.error("加载在线歌词失败", e);
                        }
                    }
                });

                // 加载在线音乐的 url
                if (!player.hasCachedMedia(musicInfo)) {
                    sources.fillMusicUrl(musicInfo, false);
                    if (request != playRequest.get()) return;
                    if (!musicInfo.hasPlayUrl()) throw new InvalidResourceException("歌曲资源获取失败");
                }
                // 加载 url 时可能拖动进度条导致歌词偏移，让歌词重头开始
                if (lyricTask.isDone() && nextLyric > 0) seekLyric(0);
            }

            // 初始化 GStreamer 播放管线
            if (request != playRequest.get()) return;
            player.initSession();
            if (position > 0) player.seek(position);

            SwingUtilities.invokeLater(() -> {
                if (request != playRequest.get()) return;
                if (instantPlay) playLoaded(false);
                if (selection.source != historyModel) {
                    historyModel.removeElement(selection.resource);
                    historyModel.add(0, selection.resource);
                    if (historyModel.size() > maxHistoryCount) historyModel.remove(historyModel.size() - 1);
                }
                retry = 0;
            });
            return;
        } catch (Exception e) {
            if (request != playRequest.get()) return;
            applyLoadedLyrics(lyricRequest, null, currLyricType, false);
            updatePlaybackStatus(I18n.getText("loadTrackFailed"));
            UiErrors.handlePlaybackException(e, THIS);
            if (e instanceof GstMediaException && ((GstMediaException) e).getKind() == GstMediaException.Kind.RUNTIME)
                return;
        }
        if (allowRetry) retryPlay();
    }

    // 重试播放
    private void retryPlay() {
        // 异常后允许重试的情况下自动播放下一首，超出最大重试次数停止，防止死循环
        if (currPlayMode == PlayMode.SINGLE) return;
        if (++retry <= MAX_RETRY) {
            // 顺序播放
            if (currPlayMode == PlayMode.SEQUENCE) {
                if (currSong < playQueueModel.size() - 1) playNext();
                    // 播放完后卸载文件
                else unload();
            }
            // 列表循环
            else if (currPlayMode == PlayMode.LIST_CYCLE) playNext();
                // 随机播放
            else if (currPlayMode == PlayMode.SHUFFLE) playNext();
        } else retry = 0;
    }

    // 所有传输入口在事件线程选择队列项，后台任务不得重复消费新的选区。
    private void playLast() {
        stepQueue(false);
    }

    private void playNext() {
        stepQueue(true);
    }

    private void stepQueue(boolean forward) {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> stepQueue(forward));
            return;
        }
        int size = playQueueModel.size();
        int index = forward ? playback.queue.next(currPlayMode, currSong, size, false)
                : playback.queue.previous(currSong, size);
        if (index < 0 || index >= size) return;
        if (forward && currPlayMode == PlayMode.SHUFFLE) playback.queue.accept(index);
        currSong = index;
        playQueue.setSelectedIndex(index);
        requestPlayback(playQueue, true);
    }

    // 更新 currSong 的值，在播放队列歌曲发生变化后调用
    private void updateCurrSong() {
        MusicResource actual = player.loadedAudioFile() ? player.getAudioFile() : player.getMusicInfo();
        if (actual != null && currSong >= 0 && currSong < playQueueModel.size() && playQueueModel.get(currSong) == actual)
            return;
        currSong = -1;
        if (actual == null) return;
        for (int i = 0; i < playQueueModel.size(); i++) {
            if (playQueueModel.get(i) == actual) {
                currSong = i;
                return;
            }
        }
        for (int i = 0, size = playQueueModel.size(); i < size; i++) {
            if (!player.loadedMusicResource(playQueueModel.get(i))) continue;
            currSong = i;
            return;
        }
    }

    // 改变到播完暂停
    private void changeToDisabled(boolean showDialog) {
        playModeButton.setIcon(ThemeIcon.dye(playModeDisabledIcon, ThemeManager.target().icon));
        playModeButton.setToolTipText(I18n.getText("playModeDisabledTip"));
        currPlayMode = PlayMode.DISABLED;
        if (showDialog) new TipDialog(THIS, I18n.getText("changeDisabledMsg")).showDialog();
    }

    // 改变到单曲循环
    private void changeToSingle(boolean showDialog) {
        playModeButton.setIcon(ThemeIcon.dye(singleIcon, ThemeManager.target().icon));
        playModeButton.setToolTipText(I18n.getText("singleTip"));
        currPlayMode = PlayMode.SINGLE;
        if (showDialog) new TipDialog(THIS, I18n.getText("changeSingleMsg")).showDialog();
    }

    // 改变到顺序播放
    private void changeToSequence(boolean showDialog) {
        playModeButton.setIcon(ThemeIcon.dye(sequenceIcon, ThemeManager.target().icon));
        playModeButton.setToolTipText(I18n.getText("sequenceTip"));
        currPlayMode = PlayMode.SEQUENCE;
        if (showDialog) new TipDialog(THIS, I18n.getText("changeSequenceMsg")).showDialog();
    }

    // 改变到列表循环
    private void changeToListCycle(boolean showDialog) {
        playModeButton.setIcon(ThemeIcon.dye(listCycleIcon, ThemeManager.target().icon));
        playModeButton.setToolTipText(I18n.getText("listCycleTip"));
        currPlayMode = PlayMode.LIST_CYCLE;
        if (showDialog) new TipDialog(THIS, I18n.getText("changeListCycleMsg")).showDialog();
    }

    // 变为随机播放
    private void changeToShuffle(boolean showDialog) {
        playModeButton.setIcon(ThemeIcon.dye(shuffleIcon, ThemeManager.target().icon));
        playModeButton.setToolTipText(I18n.getText("shuffleTip"));
        currPlayMode = PlayMode.SHUFFLE;
        if (showDialog) new TipDialog(THIS, I18n.getText("changeShuffleMsg")).showDialog();
    }

    // 音乐列表排序
    private void sortMusicList(SortMethod method, SortOrder order) {
        DefaultListModel<MusicResource> model = (DefaultListModel<MusicResource>) musicList.getModel();
        List<MusicResource> list = Collections.list(model.elements());
        if (method == SortMethod.BY_SONG_AND_FILE_NAME) {
            list.sort((o1, o2) -> {
                String s1 = null, s2 = null;
                if (o1 instanceof AudioFile) {
                    AudioFile f1 = (AudioFile) o1;
                    s1 = f1.toString();
                } else if (o1 instanceof NetMusicInfo) s1 = ((NetMusicInfo) o1).getName();
                if (o2 instanceof AudioFile) {
                    AudioFile f2 = (AudioFile) o2;
                    s2 = f2.toString();
                } else if (o2 instanceof NetMusicInfo) s2 = ((NetMusicInfo) o2).getName();
                return order == SortOrder.ASCENDING ? LangUtil.compareName(s1, s2) : LangUtil.compareName(s2, s1);
            });
        } else if (method == SortMethod.BY_SONG_NAME) {
            list.sort((o1, o2) -> {
                String s1 = null, s2 = null;
                if (o1 instanceof AudioFile) s1 = ((AudioFile) o1).getSongName();
                else if (o1 instanceof NetMusicInfo) s1 = ((NetMusicInfo) o1).getName();
                if (o2 instanceof AudioFile) s2 = ((AudioFile) o2).getSongName();
                else if (o2 instanceof NetMusicInfo) s2 = ((NetMusicInfo) o2).getName();
                return order == SortOrder.ASCENDING ? LangUtil.compareName(s1, s2) : LangUtil.compareName(s2, s1);
            });
        } else if (method == SortMethod.BY_ARTIST_NAME) {
            list.sort((o1, o2) -> {
                String s1 = null, s2 = null;
                if (o1 instanceof AudioFile) s1 = ((AudioFile) o1).getArtist();
                else if (o1 instanceof NetMusicInfo) s1 = ((NetMusicInfo) o1).getArtist();
                if (o2 instanceof AudioFile) s2 = ((AudioFile) o2).getArtist();
                else if (o2 instanceof NetMusicInfo) s2 = ((NetMusicInfo) o2).getArtist();
                return order == SortOrder.ASCENDING ? LangUtil.compareName(s1, s2) : LangUtil.compareName(s2, s1);
            });
        } else if (method == SortMethod.BY_ALBUM_NAME) {
            list.sort((o1, o2) -> {
                String s1 = null, s2 = null;
                if (o1 instanceof AudioFile) s1 = ((AudioFile) o1).getAlbum();
                else if (o1 instanceof NetMusicInfo) s1 = ((NetMusicInfo) o1).getAlbumName();
                if (o2 instanceof AudioFile) s2 = ((AudioFile) o2).getAlbum();
                else if (o2 instanceof NetMusicInfo) s2 = ((NetMusicInfo) o2).getAlbumName();
                return order == SortOrder.ASCENDING ? LangUtil.compareName(s1, s2) : LangUtil.compareName(s2, s1);
            });
        } else if (method == SortMethod.BY_FILE_NAME) {
            list.sort((o1, o2) -> {
                String s1 = "", s2 = "";
                if (o1 instanceof AudioFile) s1 = ((AudioFile) o1).getName();
                else if (o1 instanceof NetMusicInfo) s1 = o1.toString();
                if (o2 instanceof AudioFile) s2 = ((AudioFile) o2).getName();
                else if (o2 instanceof NetMusicInfo) s2 = o2.toString();
                return order == SortOrder.ASCENDING ? LangUtil.compareName(s1, s2) : LangUtil.compareName(s2, s1);
            });
        }
        // 按时长排序只支持本地音乐
        else if (method == SortMethod.BY_DURATION && model == musicListModel) {
            list.sort((o1, o2) -> {
                double d1 = ((AudioFile) o1).getDuration();
                double d2 = ((AudioFile) o2).getDuration();
                return order == SortOrder.ASCENDING ? Double.compare(d1, d2) : Double.compare(d2, d1);
            });
        }
        // 按修改时间排序只支持本地音乐
        else if (method == SortMethod.BY_LAST_MODIFIED_TIME && model == musicListModel) {
            list.sort((o1, o2) -> {
                long t1 = ((File) o1).lastModified();
                long t2 = ((File) o2).lastModified();
                return order == SortOrder.ASCENDING ? Long.compare(t1, t2) : Long.compare(t2, t1);
            });
        }
        // 按创建时间排序只支持本地音乐
        else if (method == SortMethod.BY_CREATION_TIME && model == musicListModel) {
            list.sort((o1, o2) -> {
                long t1 = FileUtil.getCreationTime((File) o1);
                long t2 = FileUtil.getCreationTime((File) o2);
                return order == SortOrder.ASCENDING ? Long.compare(t1, t2) : Long.compare(t2, t1);
            });
        }
        // 按访问时间排序只支持本地音乐
        else if (method == SortMethod.BY_LAST_ACCESS_TIME && model == musicListModel) {
            list.sort((o1, o2) -> {
                long t1 = FileUtil.getAccessTime((File) o1);
                long t2 = FileUtil.getAccessTime((File) o2);
                return order == SortOrder.ASCENDING ? Long.compare(t1, t2) : Long.compare(t2, t1);
            });
        }
        // 文件大小排序只支持本地音乐
        else if (method == SortMethod.BY_SIZE && model == musicListModel) {
            list.sort((o1, o2) -> {
                long l1 = ((File) o1).length();
                long l2 = ((File) o2).length();
                return order == SortOrder.ASCENDING ? Long.compare(l1, l2) : Long.compare(l2, l1);
            });
        }
        musicList.setModel(emptyListModel);
        model.clear();
        list.forEach(model::addElement);
        list.clear();
        musicList.setModel(model);
        countLabel.setFormattedText("totalMsg", model.size());
    }

    // 开启频谱
    public void openSpectrum() {
        updateSpectrumVisibility(true);
    }

    // 频谱只在普通歌词页的独立侧栏绘制
    private void updateSpectrumVisibility(boolean animate) {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> updateSpectrumVisibility(animate));
            return;
        }
        if (spectrumTimer == null) return;
        boolean detail = currPaneType == CenterPaneType.LYRIC && lyricViewPanel.getParent() == globalPanel
                && !lyricListStyle.isFolia();
        boolean visible = detail && showSpectrum && player.loadedMusicResource();
        if (visible) {
            if (!spectrumPanel.isDrawSpectrum()) spectrumPanel.setDrawSpectrum(true);
            if (!spectrumTimer.isRunning()) spectrumTimer.start();
        } else spectrumTimer.stop();
        spectrumPanel.setRevealed(visible, detail && animate);
    }

    // 关闭频谱
    private void closeSpectrum() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::closeSpectrum);
            return;
        }
        spectrumTimer.stop();
        spectrumPanel.setRevealed(false, false);
    }

    // 频谱只改变普通歌词页的侧栏留位，底栏尺寸不参与计算
    private void relayoutSpectrum() {
        playbackSidebar.revalidate();
        if (controlBox.isInSidebar()) playbackSidebar.doLayout();
        controlBox.reposition();
    }

    // 更新单选菜单项状态
    private void updateMenuItemStatus(List<CustomRadioButtonMenuItem> buttonGroup, CustomRadioButtonMenuItem menuItem) {
        buttonGroup.forEach(mi -> mi.setSelected(mi == menuItem));
    }

    // 同步个人音乐和推荐分类的选中状态及主题颜色
    private void updateTabButtonTheme() {
        Theme theme = ThemeManager.displayed();
        updateSecondaryNavigation(personalMusicToolBar, currPersonalMusicTab, theme);
        updateSecondaryNavigation(recommendToolBar, currRecommendTab, theme);
    }

    // 保留分类的原有顺序，仅改变每个导航按钮的选中状态
    private void updateSecondaryNavigation(WrappingToolBar toolBar, int selected, Theme theme) {
        NavigationButton target = null;
        for (int i = 0; i < toolBar.getComponentCount(); i++) {
            NavigationButton button = (NavigationButton) toolBar.getComponent(i);
            button.updateTheme(theme);
            button.setSelected(i == selected);
            if (i == selected) target = button;
        }
        toolBar.setUnderlineTarget(target);
    }

    // 更新菜单项样式
    private void updateMenuItemTheme(CustomPopupMenu popupMenu) {
        Color textColor = ThemeManager.target().text;
        for (Component c : popupMenu.getComponents()) {
            c.setForeground(textColor);
            if (c instanceof CustomRadioButtonMenuItem) ((CustomRadioButtonMenuItem) c).updateIconTheme();
            else if (c instanceof CustomCheckBoxMenuItem) ((CustomCheckBoxMenuItem) c).updateIconTheme();
        }
    }

    // 安装一次控件代理、图标和渲染器，切换配色不会重建列表或重置播放进度
    private void initThemeControls() {
        emptyHintLabel.setIcon(emptyHintIcon);
        emptyHintLabel.setIconTextGap(ScaleUtil.scale(10));
        emptyHintLabel.setOpacity(0.5f);
        copyMottoMenuItem.setIcon(copyNameMenuItemIcon);
        nextMottoMenuItem.setIcon(nextMottoIcon);
        openMainFrameMenuItem.setIcon(openMainFrameIcon);
        exitMenuItem.setIcon(exitIcon);
        manageThemeMenuItem.setIcon(themeIcon);
        addThemeMenuItem.setIcon(addCustomThemeIcon);
        closeSong.setIcon(closeSongIcon);
        clearCache.setIcon(clearCacheIcon);
        settingMenuItem.setIcon(settingsIcon);
        donateMenuItem.setIcon(donateIcon);
        releaseMenuItem.setIcon(releaseIcon);
        updateMenuItem.setIcon(updateIcon);
        helpMenuItem.setIcon(helpIcon);
        aboutMenuItem.setIcon(aboutIcon);
        createLocalPlaylistMenuItem.setIcon(createLocalPlaylistIcon);
        editLocalPlaylistMenuItem.setIcon(editLocalPlaylistIcon);
        removeLocalPlaylistMenuItem.setIcon(removeLocalPlaylistIcon);
        addFileMenuItem.setIcon(fileIcon);
        addDirMenuItem.setIcon(folderIcon);
        playModeDisabledMenuItem.setIcon(playModeDisabledIcon);
        singleMenuItem.setIcon(singleIcon);
        sequenceMenuItem.setIcon(sequenceIcon);
        listCycleMenuItem.setIcon(listCycleIcon);
        shuffleMenuItem.setIcon(shuffleIcon);
        translationMenuItem.setIcon(translationIcon);
        romaMenuItem.setIcon(romajiIcon);
        tradChineseMenuItem.setIcon(tradChineseIcon);
        saveDescCoverImgMenuItem.setIcon(saveAlbumImgMenuItemIcon);
        saveDescBgImgMenuItem.setIcon(saveAlbumImgMenuItemIcon);
        copyDescNameMenuItem.setIcon(copyNameMenuItemIcon);
        copyDescTagMenuItem.setIcon(copyNameMenuItemIcon);
        copyDescMenuItem.setIcon(copyNameMenuItemIcon);
        playMenuItem.setIcon(playMenuItemIcon);
        nextPlayMenuItem.setIcon(nextPlayMenuItemIcon);
        playMvMenuItem.setIcon(playMvMenuItemIcon);
        collectMenuItem.setIcon(collectMenuItemIcon);
        downloadMenuItem.setIcon(downloadMenuItemIcon);
        commentMenuItem.setIcon(commentMenuItemIcon);
        sheetMenuItem.setIcon(sheetMenuItemIcon);
        searchSongMenuItem.setIcon(searchSongItemIcon);
        similarSongMenuItem.setIcon(similarMenuItemIcon);
        relatedPlaylistMenuItem.setIcon(relatedPlaylistMenuItemIcon);
        authorMenuItem.setIcon(similarArtistMenuItemIcon);
        albumMenuItem.setIcon(browseAlbumMenuItemIcon);
        recRadioMenuItem.setIcon(radioMenuItemIcon);
        relatedMvMenuItem.setIcon(similarMvMenuItemIcon);
        copyNameMenuItem.setIcon(copyNameMenuItemIcon);
        locateFileMenuItem.setIcon(locateFileMenuItemIcon);
        editInfoMenuItem.setIcon(editInfoMenuItemIcon);
        removeMenuItem.setIcon(removeMenuItemIcon);
        netMusicPlayMenuItem.setIcon(playMenuItemIcon);
        netMusicNextPlayMenuItem.setIcon(nextPlayMenuItemIcon);
        netMusicPlayMvMenuItem.setIcon(playMvMenuItemIcon);
        netMusicCollectMenuItem.setIcon(collectMenuItemIcon);
        netMusicDownloadMenuItem.setIcon(downloadMenuItemIcon);
        netMusicCommentMenuItem.setIcon(commentMenuItemIcon);
        netMusicSheetMenuItem.setIcon(sheetMenuItemIcon);
        netMusicSearchSongMenuItem.setIcon(searchSongItemIcon);
        netMusicSimilarSongMenuItem.setIcon(similarMenuItemIcon);
        netMusicRelatedPlaylistMenuItem.setIcon(relatedPlaylistMenuItemIcon);
        netMusicAuthorMenuItem.setIcon(similarArtistMenuItemIcon);
        netMusicAlbumMenuItem.setIcon(browseAlbumMenuItemIcon);
        netMusicRecRadioMenuItem.setIcon(radioMenuItemIcon);
        netMusicRelatedMvMenuItem.setIcon(similarMvMenuItemIcon);
        netMusicCopyNameMenuItem.setIcon(copyNameMenuItemIcon);
        netPlaylistOpenMenuItem.setIcon(openMenuItemIcon);
        netPlaylistPlayAllMenuItem.setIcon(playMenuItemIcon);
        netPlaylistCollectMenuItem.setIcon(collectMenuItemIcon);
        netPlaylistCommentMenuItem.setIcon(commentMenuItemIcon);
        netPlaylistSimilarPlaylistMenuItem.setIcon(relatedPlaylistMenuItemIcon);
        netPlaylistCreatorMenuItem.setIcon(userMenuItemIcon);
        netPlaylistSubscriberMenuItem.setIcon(userFanMenuItemIcon);
        netPlaylistCopyNameMenuItem.setIcon(copyNameMenuItemIcon);
        netAlbumOpenMenuItem.setIcon(openMenuItemIcon);
        netAlbumPlayAllMenuItem.setIcon(playMenuItemIcon);
        netAlbumCollectMenuItem.setIcon(collectMenuItemIcon);
        netAlbumCommentMenuItem.setIcon(commentMenuItemIcon);
        netAlbumArtistMenuItem.setIcon(similarArtistMenuItemIcon);
        netAlbumSimilarMenuItem.setIcon(browseAlbumMenuItemIcon);
        netAlbumPhotosMenuItem.setIcon(saveAlbumImgMenuItemIcon);
        netAlbumCopyNameMenuItem.setIcon(copyNameMenuItemIcon);
        netArtistOpenMenuItem.setIcon(openMenuItemIcon);
        netArtistPlayAllMenuItem.setIcon(playMenuItemIcon);
        netArtistCollectMenuItem.setIcon(collectMenuItemIcon);
        netArtistBrowseAlbumMenuItem.setIcon(browseAlbumMenuItemIcon);
        netArtistBrowseMvMenuItem.setIcon(similarMvMenuItemIcon);
        netArtistSimilarArtistMenuItem.setIcon(similarArtistMenuItemIcon);
        netArtistFansMenuItem.setIcon(userFanMenuItemIcon);
        netArtistBuddyMenuItem.setIcon(buddyMenuItemIcon);
        netArtistRadiosMenuItem.setIcon(radioMenuItemIcon);
        netArtistPhotosMenuItem.setIcon(saveAlbumImgMenuItemIcon);
        netArtistCopyNameMenuItem.setIcon(copyNameMenuItemIcon);
        netRadioOpenMenuItem.setIcon(openMenuItemIcon);
        netRadioPlayAllMenuItem.setIcon(playMenuItemIcon);
        netRadioCollectMenuItem.setIcon(collectMenuItemIcon);
        netRadioCommentMenuItem.setIcon(commentMenuItemIcon);
        netRadioDjMenuItem.setIcon(userMenuItemIcon);
        netRadioSubscriberMenuItem.setIcon(userFanMenuItemIcon);
        netRadioSimilarMenuItem.setIcon(radioMenuItemIcon);
        netRadioArtistsMenuItem.setIcon(similarArtistMenuItemIcon);
        netRadioPhotosMenuItem.setIcon(saveAlbumImgMenuItemIcon);
        netRadioPostersMenuItem.setIcon(posterMenuItemIcon);
        netRadioCopyNameMenuItem.setIcon(copyNameMenuItemIcon);
        netMvPlayMenuItem.setIcon(playMenuItemIcon);
        netMvCollectMenuItem.setIcon(collectMenuItemIcon);
        netMvDownloadMenuItem.setIcon(downloadMenuItemIcon);
        netMvCommentMenuItem.setIcon(commentMenuItemIcon);
        netMvSimilarMvMenuItem.setIcon(similarMvMenuItemIcon);
        netMvVideoEpisodeMenuItem.setIcon(videoEpisodeMenuItemIcon);
        netMvCreatorMenuItem.setIcon(userMenuItemIcon);
        netMvCopyNameMenuItem.setIcon(copyNameMenuItemIcon);
        netRankOpenMenuItem.setIcon(openMenuItemIcon);
        netRankPlayAllMenuItem.setIcon(playMenuItemIcon);
        netRankCollectMenuItem.setIcon(collectMenuItemIcon);
        netRankCommentMenuItem.setIcon(commentMenuItemIcon);
        netRankCopyNameMenuItem.setIcon(copyNameMenuItemIcon);
        netUserOpenMenuItem.setIcon(openMenuItemIcon);
        netUserPlayAllMenuItem.setIcon(playMenuItemIcon);
        netUserCollectMenuItem.setIcon(collectMenuItemIcon);
        netUserPlaylistMenuItem.setIcon(relatedPlaylistMenuItemIcon);
        netUserAlbumMenuItem.setIcon(browseAlbumMenuItemIcon);
        netUserRadioMenuItem.setIcon(radioMenuItemIcon);
        netUserVideoMenuItem.setIcon(similarMvMenuItemIcon);
        netUserFollowMenuItem.setIcon(userFollowMenuItemIcon);
        netUserFanMenuItem.setIcon(userFanMenuItemIcon);
        netUserCopyNameMenuItem.setIcon(copyNameMenuItemIcon);
        netCommentCopyMenuItem.setIcon(copyNameMenuItemIcon);
        netCommentSaveProfileMenuItem.setIcon(saveAlbumImgMenuItemIcon);
        netCommentUserMenuItem.setIcon(userMenuItemIcon);
        netCommentPlaylistMenuItem.setIcon(relatedPlaylistMenuItemIcon);
        netCommentAlbumMenuItem.setIcon(browseAlbumMenuItemIcon);
        netSheetBrowseMenuItem.setIcon(browseSheetMenuItemIcon);
        netSheetCopyNameMenuItem.setIcon(copyNameMenuItemIcon);
        locateLyricMenuItem.setIcon(locateLyricMenuItemIcon);
        copyLyricMenuItem.setIcon(copyNameMenuItemIcon);
        browseLyricMenuItem.setIcon(browseLyricMenuItemIcon);
        downloadLyricMenuItem.setIcon(downloadIcon);
        spectrumOpacityMenuItem.setIcon(spectrumOpacityMenuItemIcon);
        for (CustomMenuItem mi : calcSpectrumOpacityMenuItems) mi.setIcon(spectrumOpacityMenuItemIcon);
        currLyricOffsetMenuItem.setIcon(lyricOffsetMenuItemIcon);
        for (CustomMenuItem mi : calcLyricOffsetMenuItems) mi.setIcon(lyricOffsetMenuItemIcon);
        saveAlbumImageMenuItem.setIcon(saveAlbumImgMenuItemIcon);
        copySongNameMenuItem.setIcon(copyNameMenuItemIcon);
        copyArtistMenuItem.setIcon(copyNameMenuItemIcon);
        copyAlbumMenuItem.setIcon(copyNameMenuItemIcon);
        audioDetailsMenuItem.setIcon(audioDetailsMenuItemIcon);
        downloadPlayMenuItem.setIcon(playMenuItemIcon);
        downloadNextPlayMenuItem.setIcon(nextPlayMenuItemIcon);
        downloadLocateFileMenuItem.setIcon(locateFileMenuItemIcon);
        downloadEditInfoMenuItem.setIcon(editInfoMenuItemIcon);
        cancelTaskMenuItem.setIcon(cancelTaskMenuItemIcon);
        restartTaskMenuItem.setIcon(restartTaskMenuItemIcon);
        removeTaskMenuItem.setIcon(removeMenuItemIcon);
        playQueuePlayMenuItem.setIcon(playMenuItemIcon);
        playQueueNextPlayMenuItem.setIcon(nextPlayMenuItemIcon);
        playQueuePlayMvMenuItem.setIcon(playMvMenuItemIcon);
        playQueueCollectMenuItem.setIcon(collectMenuItemIcon);
        playQueueDownloadMenuItem.setIcon(downloadMenuItemIcon);
        playQueueCommentMenuItem.setIcon(commentMenuItemIcon);
        playQueueSheetMenuItem.setIcon(sheetMenuItemIcon);
        playQueueSearchSongMenuItem.setIcon(searchSongItemIcon);
        playQueueSimilarSongMenuItem.setIcon(similarMenuItemIcon);
        playQueueRelatedPlaylistMenuItem.setIcon(relatedPlaylistMenuItemIcon);
        playQueueAuthorMenuItem.setIcon(similarArtistMenuItemIcon);
        playQueueAlbumMenuItem.setIcon(browseAlbumMenuItemIcon);
        playQueueRecRadioMenuItem.setIcon(radioMenuItemIcon);
        playQueueRelatedMvMenuItem.setIcon(similarMvMenuItemIcon);
        playQueueCopyNameMenuItem.setIcon(copyNameMenuItemIcon);
        playQueueLocateFileMenuItem.setIcon(locateFileMenuItemIcon);
        playQueueEditInfoMenuItem.setIcon(editInfoMenuItemIcon);
        playQueueRemoveMenuItem.setIcon(removeMenuItemIcon);
        updateMenuItemTheme(mottoPopupMenu);
        updateMenuItemTheme(trayPopupMenu);
        updateMenuItemTheme(themePopupMenu);
        updateMenuItemTheme(localPlaylistPopupMenu);
        updateMenuItemTheme(addPopupMenu);
        updateMenuItemTheme(sortPopupMenu);
        updateMenuItemTheme(descriptionPanelPopupMenu);
        updateMenuItemTheme(leftInfoPopupMenu);
        updateMenuItemTheme(lyricPopupMenu);
        updateMenuItemTheme(spectrumPopupMenu);
        updateMenuItemTheme(playModePopupMenu);
        updateMenuItemTheme(backgroundEffectPopupMenu);
        updateMenuItemTheme(audioDeviceMenu);
        updateMenuItemTheme(lyricTypePopupMenu);
        updateMenuItemTheme(lyricStylePopupMenu);
        updateMenuItemTheme(mainMenu);
        updateMenuItemTheme(musicPopupMenu);
        updateMenuItemTheme(netMusicPopupMenu);
        updateMenuItemTheme(netPlaylistPopupMenu);
        updateMenuItemTheme(netAlbumPopupMenu);
        updateMenuItemTheme(netArtistPopupMenu);
        updateMenuItemTheme(netRadioPopupMenu);
        updateMenuItemTheme(netRankPopupMenu);
        updateMenuItemTheme(netUserPopupMenu);
        updateMenuItemTheme(netCommentPopupMenu);
        updateMenuItemTheme(netSheetPopupMenu);
        updateMenuItemTheme(netMvPopupMenu);
        updateMenuItemTheme(downloadPopupMenu);
        updateMenuItemTheme(playQueuePopupMenu);
        tabbedPane.setUI(new CustomTabbedPaneUI());
        musicHallTabbedPane.setUI(new CustomTabbedPaneUI());
        collectionTabbedPane.setUI(new CustomTabbedPaneUI());
        taskFilter.setUI(new StringComboBoxUI(taskFilter, THIS));
        netMusicSourceComboBox.setUI(new StringComboBoxUI(netMusicSourceComboBox, THIS, SourceSupported.NET_MUSIC_SEARCH));
        netMusicSearchTypeComboBox.setUI(new StringComboBoxUI(netMusicSearchTypeComboBox, THIS));
        netMusicSearchSubTypeComboBox.setUI(new StringComboBoxUI(netMusicSearchSubTypeComboBox, THIS));
        netPlaylistSourceComboBox.setUI(new StringComboBoxUI(netPlaylistSourceComboBox, THIS, SourceSupported.NET_PLAYLIST_SEARCH));
        netAlbumSourceComboBox.setUI(new StringComboBoxUI(netAlbumSourceComboBox, THIS, SourceSupported.NET_ALBUM_SEARCH));
        netArtistSourceComboBox.setUI(new StringComboBoxUI(netArtistSourceComboBox, THIS, SourceSupported.NET_ARTIST_SEARCH));
        netRadioSourceComboBox.setUI(new StringComboBoxUI(netRadioSourceComboBox, THIS, SourceSupported.NET_RADIO_SEARCH));
        netMvSourceComboBox.setUI(new StringComboBoxUI(netMvSourceComboBox, THIS, SourceSupported.NET_MV_SEARCH));
        netRankSourceComboBox.setUI(new StringComboBoxUI(netRankSourceComboBox, THIS, SourceSupported.NET_RANK));
        netUserSourceComboBox.setUI(new StringComboBoxUI(netUserSourceComboBox, THIS, SourceSupported.NET_USER_SEARCH));
        netUserRecordTypeComboBox.setUI(new StringComboBoxUI(netUserRecordTypeComboBox, THIS));
        netCommentTypeComboBox.setUI(new StringComboBoxUI(netCommentTypeComboBox, THIS));
        int[] indicesSupported = recommendationPage.supportedSources();
        netRecommendSourceComboBox.setUI(new StringComboBoxUI(netRecommendSourceComboBox, THIS, indicesSupported));
        netRecommendSortTypeComboBox.setUI(new StringComboBoxUI(netRecommendSortTypeComboBox, THIS));
        netRecommendTagComboBox.setUI(new StringComboBoxUI(netRecommendTagComboBox, THIS, 240));
        collectionRecordTypeComboBox.setUI(new StringComboBoxUI(collectionRecordTypeComboBox, THIS));
        localPlaylistComboBox.setUI(new LocalPlaylistComboBoxUI(localPlaylistComboBox, THIS));
        netRadioSortTypeComboBox.setUI(new StringComboBoxUI(netRadioSortTypeComboBox, THIS));
        netMvSortTypeComboBox.setUI(new StringComboBoxUI(netMvSortTypeComboBox, THIS));
        installListView(musicList, new MusicListRenderer(player));
        installListView(netMusicList, new NetMusicListRenderer(player));
        installListView(netPlaylistList, new NetPlaylistListRenderer());
        installListView(netAlbumList, new NetAlbumListRenderer());
        installListView(netArtistList, new NetArtistListRenderer());
        installListView(netRadioList, new NetRadioListRenderer());
        installListView(netMvList, new NetMvListRenderer());
        installListView(netRankList, new NetRankListRenderer());
        installListView(netUserList, new NetUserListRenderer());
        installListView(netCommentList, new NetCommentListRenderer());
        installListView(netSheetList, new NetSheetListRenderer());
        installListView(itemRecommendList, new ItemRecommendListRenderer());
        installListView(collectionList, new ItemRecommendListRenderer());
        installListView(downloadList, new DownloadListRenderer());
        installListView(playQueue, new MusicListRenderer(player));
        LyricListRenderer lyricListRenderer = new LyricListRenderer();
        lyricListRenderer.setRow(row);
        lyricList.setCellRenderer(lyricListRenderer);
        lyricList.setUI(new LyricListUI());
        progress.measure();
        timeBar.setUI(TimeSliderUI.music(timeBar, THIS, player::getSession, this::getTimeLyric));      // 自定义进度条 UI
        changePaneButton.setUI(new ChangePaneButtonUI(changePaneButton));
        volumeSlider.setUI(TimeSliderUI.volume(volumeSlider, THIS, false));
        loading.setIcon(loadingIcon);
    }

    public void changeTheme(Theme theme) {
        ThemeManager.apply(theme);
    }

    // 在事件线程上应用一份完整调色板
    public void applyTheme(ThemeColors colors) {
        updateAlbumCoverEffects();
        Theme theme = ThemeManager.displayed();
        UIManager.put("MenuItem.disabledForeground", colors.disabled);
        UIManager.put("List.dropLineColor", colors.accent);
        UiAppearance.applyTheme(colors, this, tabbedPane, musicHallTabbedPane, collectionTabbedPane,
                desktopLyricDialog, miniDialog, loading);
        musicHeaderPanel.updateTheme();
        netMusicHeaderPanel.updateTheme();
        playQueueHeaderPanel.updateTheme();
        downloadHeaderPanel.updateTheme();
        LyricListRenderer renderer = (LyricListRenderer) lyricList.getCellRenderer();
        renderer.setBgColor(colors.lyric);
        renderer.setHighlightColor(colors.highlight);
        desktopLyricDialog.setBgColor(ThemeManager.desktopIndependent ? ThemeManager.desktopText : colors.lyric);
        desktopLyricDialog.setForeColor(ThemeManager.desktopIndependent ? ThemeManager.desktopAccent : colors.highlight);
        desktopLyricDialog.updateTheme();
        playbackStatusLabel.setForeground(colors.secondary);
        artistLabel.setForeground(colors.secondary);
        albumLabel.setForeground(colors.secondary);
        Image titleImg = ThemeIcon.dye(titleIcon, colors.icon).getImage();
        setIconImage(titleImg);
        desktopLyricDialog.setIconImage(titleImg);
        loading.setIcon(ThemeIcon.dye(loadingIcon, colors.icon));
        updateTabButtonTheme();
        updateTabUI(tabbedPane, theme);
        updateTabUI(musicHallTabbedPane, theme);
        updateTabUI(collectionTabbedPane, theme);
        updateBgImg();
        globalPanel.repaint();
    }

    // 打开编辑歌曲信息弹窗
    private void editInfo(AudioFile file) {
        EditInfoDialog editInfoDialog = new EditInfoDialog(THIS, file);
        editInfoDialog.showDialog();
    }

    // 打开自定义主题弹窗
    private void customTheme() {
        new CustomThemeDialog(this, ThemeManager.current(), false, theme -> {
            ThemeManager.replace(theme);
            changeTheme(theme);
        }).showDialog();
    }

    // 更新 Tab 的主题
    public void updateTabUI(CustomTabbedPane pane, Theme theme) {
        Color textColor = theme.getTextColor();

        int index = pane.getSelectedIndex();
        for (int i = 0, size = pane.getTabCount(); i < size; i++) {
            Component header = pane.getTabComponentAt(i);
            if (header instanceof NavigationButton) {
                NavigationButton button = (NavigationButton) header;
                button.updateTheme(theme);
                button.setSelected(i == index);
                continue;
            }
            CustomPanel panel = (CustomPanel) header;
            CustomLabel label = (CustomLabel) panel.getComponent(0);
            if (i == index) {
                panel.setForeground(ThemeManager.target().accent);
                panel.transitionDrawBg(true);
                label.transitionOpacity(0.5f);
            } else {
                // 淡出其他未选中的 Panel 背景
                panel.transitionDrawBg(false);
                label.transitionOpacity(1f);
            }
            label.updateIconTheme();
            label.setForeground(textColor);
        }
    }

    // 播放/暂停按钮执行
    private void playOrPause() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::playOrPause);
            return;
        }
        executePlayback(playback.toggle(player.getStatus()));
    }

    private void executePlayback(PlaybackController.Command command) {
        switch (command) {
            case STOP:
                stopPlayback();
                break;
            case NEXT:
                playNext();
                break;
            case UNLOAD:
                unload();
                break;
            // 空状态，载入选择的音乐并播放
            case LOAD:
                // 播放队列没有选中并且有歌曲在队列时自动选中第一首播放
                if (playQueue.getSelectedIndex() == -1 && !playQueueModel.isEmpty()) playQueue.setSelectedIndex(0);
                requestPlayback(playQueue, false);
                break;
            case RESUME:
                playLoaded(false);
                break;
            // 播放状态
            case PAUSE:
                closeFadingTrack();
                player.pause();
                playOrPauseButton.setIcon(ThemeIcon.dye(playIcon, ThemeManager.target().icon));
                playOrPauseButton.setToolTipText(I18n.getText("playTip"));
                if (miniDialog != null) {
                    miniDialog.playOrPauseButton.setIcon(playOrPauseButton.getIcon());
                    miniDialog.playOrPauseButton.setToolTipText(playOrPauseButton.getToolTipText());
                }
                // 专辑封面压缩动画
                albumImageLabel.animateCompress();
                break;
            // 停止状态
            case REPLAY:
                playLoaded(true);
                seekLyric(0);
                break;
        }
    }

    // 停止播放
    private void stopPlayback() {
        preloader.discard();
        closeFadingTrack();
        updatePlaybackStatus(I18n.getText("stopped"));
        player.stop();
        playOrPauseButton.setIcon(ThemeIcon.dye(playIcon, ThemeManager.target().icon));
        playOrPauseButton.setToolTipText(I18n.getText("playTip"));
        if (miniDialog != null) {
            miniDialog.playOrPauseButton.setIcon(playOrPauseButton.getIcon());
            miniDialog.playOrPauseButton.setToolTipText(playOrPauseButton.getToolTipText());
        }
        // 专辑封面压缩动画
        albumImageLabel.animateCompress();
    }

    // 导出图片
    private void saveImg(BufferedImage albumImage) {
        if (albumImage == null) return;
        File output = PathChooser.saveFile(THIS, I18n.getText("saveImg"), null, Format.WRITE_IMAGE_TYPE_SUPPORTED);
        if (output != null) globalExecutor.execute(() -> ImageUtil.toFile(albumImage, output));
    }

    // 下载歌词
    private void downloadLyric(NetMusicInfo musicInfo) {
        globalExecutor.execute(() -> {
            try {
                boolean verbatim = verbatimTimeline;
                String fileName = verbatim ? musicInfo.toDownloadLmlFileName() : musicInfo.toDownloadLyricFileName();
                File dest = new File(SimplePath.downloadMusicPath, fileName);
                FileUtil.mkDir(dest.getParentFile());
                String lyricStr = LyricUtil.getAppropriateLyricStr(musicInfo.getLyric(), verbatim);
                FileUtil.writeStr(lyricStr, dest);
                new TipDialog(THIS, I18n.getText("downloadCompletedMsg")).showDialog();
            } catch (Exception e) {
                UiErrors.handleResourceException(e, THIS);
            }
        });
    }

    // 写入歌曲标签并将歌词保存到下载任务实际使用的路径旁
    private Task createMusicDownloadTask(NetMusicInfo musicInfo) {
        Task task = new Task(downloadList, TaskType.MUSIC, musicInfo);
        task.setOnFinished(() -> {
            AudioFile file = new AudioFile(task.getDest());
            MediaUtil.writeAudioFileInfo(file.getPath(), musicInfo);
            if (!autoDownloadLyric) return;
            boolean verbatim = verbatimTimeline;
            String lyricStr = LyricUtil.getAppropriateLyricStr(musicInfo.getLyric(), verbatim);
            if (StringUtil.notEmpty(lyricStr))
                FileUtil.writeStr(lyricStr, verbatim ? file.toLmlFile() : file.toLyricFile());
        });
        return task;
    }

    // 下载歌曲(单首)
    private void singleDownload(NetMusicInfo musicInfo) {
        Task task = createMusicDownloadTask(musicInfo);
        startDownload(task);
        downloadListModel.add(0, task);
        new TipDialog(this, I18n.getText("taskAddedMsg")).showDialog();
    }

    // 下载歌曲(多首)
    private void multiDownload(List musicInfos) {
        List<Task> tasks = new ArrayList<>();
        // 避免造成性能问题
        downloadList.setModel(emptyListModel);
        for (int i = musicInfos.size() - 1; i >= 0; i--) {
            MusicResource resource = (MusicResource) musicInfos.get(i);
            if (!(resource instanceof NetMusicInfo)) continue;
            // 创建下载任务，并加入队列
            Task task = createMusicDownloadTask((NetMusicInfo) resource);
            tasks.add(task);
            downloadListModel.add(0, task);
        }
        downloadList.showTasks();
        for (int i = tasks.size() - 1; i >= 0; i--) startDownload(tasks.get(i));
        tasks.clear();
        new TipDialog(this, I18n.getText("taskAddedMsg")).showDialog();
    }

    // 下载多部 MV
    public void multiDownloadMv(List mvList, boolean msgOnTop) {
        List<Task> tasks = new ArrayList<>();
        // 避免造成性能问题
        downloadList.setModel(emptyListModel);
        for (int i = mvList.size() - 1; i >= 0; i--) {
            NetMvInfo mvInfo = (NetMvInfo) mvList.get(i);
            // 创建下载任务，并加入队列
            Task task = new Task(downloadList, TaskType.MV, mvInfo);
            tasks.add(task);
            downloadListModel.add(0, task);
        }
        downloadList.showTasks();
        for (int i = tasks.size() - 1; i >= 0; i--) startDownload(tasks.get(i));
        tasks.clear();
        new TipDialog(this, I18n.getText("taskAddedMsg"), msgOnTop).showDialog();
    }

    // 播放 MV
    private void playMv(MvCompSourceType mvType) {
        // 播放下载列表的 MV
        if (mvType == MvCompSourceType.DOWNLOAD_LIST) {
            Task task = downloadList.getSelectedValue();
            if (task == null) return;
            NetMvInfo mvInfo = (NetMvInfo) task.getResource();
            String dest = task.getDest();
            if (!new File(dest).exists()) {
                new TipDialog(THIS, I18n.getText("fileNotFoundMsg")).showDialog();
            } else {
                try {
                    showVideo(mvInfo, dest);
                } catch (RuntimeException failure) {
                    UiErrors.handlePlaybackException(failure, THIS);
                }
            }
            return;
        }

        // 右键歌曲播放其 MV
        if (mvType != MvCompSourceType.MV_LIST && mvType != MvCompSourceType.MV_RECOMMEND_LIST && mvType != MvCompSourceType.COLLECTION) {
            NetMusicInfo musicInfo = null;
            if (mvType == MvCompSourceType.NET_MUSIC_LIST) {
                musicInfo = netMusicList.getSelectedValue();
            } else if (mvType == MvCompSourceType.MUSIC_LIST) {
                musicInfo = (NetMusicInfo) musicList.getSelectedValue();
            } else if (mvType == MvCompSourceType.PLAY_QUEUE) {
                musicInfo = (NetMusicInfo) playQueue.getSelectedValue();
            } else if (mvType == MvCompSourceType.PLAYING) {
                musicInfo = player.getMusicInfo();
            }
            if (musicInfo == null) return;

            TipDialog dialog = new TipDialog(THIS, I18n.getText("loadingMvMsg"), 0);
            dialog.showDialog();

            NetMvInfo mvInfo = new NetMvInfo();
            mvInfo.setSource(musicInfo.getSource());
            mvInfo.setId(musicInfo.getMvId());
            mvInfo.setName(musicInfo.getName());
            mvInfo.setArtist(musicInfo.getArtist());

            // 加载 MV url
            try {
                details.fillMvInfo(mvInfo, false);
                String url = mvInfo.getPlayUrl();
                if (StringUtil.isEmpty(url)) throw new InvalidResourceException(" MV 资源获取失败");
                dialog.transitionClose();
                showVideo(mvInfo, null);
            } catch (Exception e) {
                if (e instanceof GstMediaException) UiErrors.handlePlaybackException(e, THIS);
                else UiErrors.handleResourceException(e, THIS);
            } finally {
                dialog.transitionClose();
                if (videoOnly) setVisible(true);
            }
        }
        // 播放搜索/下载/收藏列表的 MV
        else {
            NetMvInfo mvInfo;
            File file = null;
            if (mvType == MvCompSourceType.MV_LIST) mvInfo = netMvList.getSelectedValue();
            else if (mvType == MvCompSourceType.MV_RECOMMEND_LIST)
                mvInfo = (NetMvInfo) itemRecommendList.getSelectedValue();
            else mvInfo = (NetMvInfo) collectionList.getSelectedValue();
            if (mvInfo == null) return;

            TipDialog dialog = new TipDialog(THIS, I18n.getText("loadingMvMsg"), 0);
            dialog.showDialog();

            try {
                details.fillMvInfo(mvInfo, false);
                String url = mvInfo.getPlayUrl();
                if (StringUtil.isEmpty(url)) throw new InvalidResourceException(" MV 资源获取失败");

                dialog.transitionClose();
                showVideo(mvInfo, null);
            } catch (Exception e) {
                if (e instanceof GstMediaException) UiErrors.handlePlaybackException(e, THIS);
                else UiErrors.handleResourceException(e, THIS);
            } finally {
                dialog.transitionClose();
                if (videoOnly) setVisible(true);
            }
        }
    }

    // 播放窗口关闭或初始化失败后恢复主界面
    private void showVideo(NetMvInfo info, String localPath) {
        if (player.isPlaying()) playOrPause();
        if (videoOnly) setVisible(false);
        try {
            videoDialog = new VideoDialog(info, localPath, THIS, details);
            videoDialog.showDialog();
        } finally {
            videoDialog = null;
            setVisible(true);
        }
    }

    // 判断是否已经收藏
    public boolean hasBeenCollected(Resource resource) {
        if (resource == null) return false;
        // 歌曲从所有收藏夹中依次判断
        if (resource instanceof AudioFile || resource instanceof NetMusicInfo) {
            for (LocalPlaylist playlist : collectionPlaylists) {
                DefaultListModel<MusicResource> musicListModel = ModelList.bind(playlist);
                if (musicListModel.contains(resource)) return true;
            }
            return false;
        }
        DefaultListModel<NetResource> model = collectionModelFor(resource);
        return model != null && model.contains(resource);
    }

    // 详情页、列表和右键菜单共用实体与收藏夹的映射。
    private DefaultListModel<NetResource> collectionModelFor(Resource resource) {
        if (resource instanceof NetPlaylistInfo) return playlistCollectionModel;
        if (resource instanceof NetAlbumInfo) return albumCollectionModel;
        if (resource instanceof NetArtistInfo) return artistCollectionModel;
        if (resource instanceof NetRadioInfo) return radioCollectionModel;
        if (resource instanceof NetMvInfo) return mvCollectionModel;
        if (resource instanceof NetRankInfo) return rankCollectionModel;
        if (resource instanceof NetUserInfo) return userCollectionModel;
        return null;
    }

    // 更新收藏
    private void updateCollection(Resource resource) {
        if (resource == null) return;
        // 更新列表模型会同步通知 Swing 监听器，必须在事件线程执行。
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> updateCollection(resource));
            return;
        }
        DefaultListModel model = resource instanceof AudioFile || resource instanceof NetMusicInfo
                ? collectionModel : collectionModelFor(resource);
        if (model == null) return;
        for (int i = 0, len = model.size(); i < len; i++) {
            if (model.get(i).equals(resource)) {
                model.set(i, resource);
                return;
            }
        }
    }

    // 刷新界面文案和字体，不重建主窗口、媒体会话或列表模型
    public void applyAppearance(int language, int font, SettingDialog settings) {
        boolean languageChanged = language != I18n.getConfiguredLanguageIndex();
        boolean fontChanged = font != Fonts.currFont;
        if (!languageChanged && !fontChanged) return;
        Font previous = fontChanged ? Fonts.NORMAL : null;
        if (languageChanged) {
            I18n.setConfiguredLanguageIndex(language);
            statusText = I18n.localize(statusText);
            refreshLyricMessages();
            if (lyricListModel.size() == 1) {
                Statement line = lyricListModel.get(0);
                String text = I18n.localize(line.getLyric());
                if (text != line.getLyric()) lyricListModel.set(0, new Statement(line.getTime(), text));
            }
            trayIconImg.setToolTip(I18n.getText("title"));
            exitMenuItem.setText(I18n.getText("exit") + I18n.getText("title"));
            currLyricOffsetMenuItem.setText(String.format(I18n.getText("lyricOffsetMsg"), lyricOffset).replace(".0", ""));
            spectrumOpacityMenuItem.setText(String.format(I18n.getText("specOpacityMsg"), Math.round(specOpacity * 100)));
            updateQueueSummary();
            updateAudioDeviceLabel();
            if (videoDialog != null) videoDialog.refreshSeekLabels();
        }
        if (fontChanged) {
            Fonts.setCurrentFont(font);
            LyricTextLayout.clearFontCache();
            UIPreProcessor.initUIManagerConfig();
        }
        UiAppearance.refresh(previous, this, settings, tabbedPane, collectionTabbedPane, desktopLyricDialog,
                miniDialog, speedDialog, videoDialog, imageViewDialog);
        settings.refreshAppearance(languageChanged);
        updateTabSize();
        if (fontChanged) {
            changePaneButton.refreshFont();
            desktopLyricDialog.updateFontSize(desktopLyricFontSize);
            if (lyricList.getCellRenderer() instanceof LyricListRenderer) {
                LyricListRenderer old = (LyricListRenderer) lyricList.getCellRenderer();
                LyricListRenderer renderer = new LyricListRenderer();
                renderer.setBgColor(old.getBgColor());
                renderer.setHighlightColor(old.getHighlightColor());
                renderer.setRow(row);
                renderer.setRatio(old.getRatio());
                lyricList.setCellRenderer(renderer);
            }
            foliaLyricPanel.refreshFont();
        }
        updatePlaybackCard();
        if (player.loadedMusicResource()) updateLyricMetadata();
        revalidate();
        controlBox.reposition();
        repaint();
    }

    // 数据视图统一继承当前主题，播放队列使用索引区分重复曲目
    private void installListView(CustomList<?> list, ListCellView renderer) {
        Theme theme = ThemeManager.displayed();
        renderer.setForeColor(theme.getForeColor());
        renderer.setSelectedColor(theme.getSelectedColor());
        renderer.setIconColor(theme.getIconColor());
        renderer.setTextColor(theme.getTextColor());
        if (renderer instanceof MusicListRenderer) {
            MusicListRenderer songs = (MusicListRenderer) renderer;
            songs.setFavorite(this::hasBeenCollected);
            songs.setLoading(() -> I18n.getText("loadTrack").equals(statusText) || I18n.getText("refreshUrl").equals(statusText));
            if (list == playQueue) songs.setCurrentIndex(() -> currSong);
        } else if (renderer instanceof CoverListCellRenderer) {
            ((CoverListCellRenderer) renderer).setFavorite(this::hasBeenCollected);
        }
        list.setCellRenderer(renderer);
    }

    // 歌曲行播放按钮可以直接暂停或继续当前曲目
    private void playListRow(CustomList<? extends MusicResource> list) {
        if (player.loadedMusicResource(list.getSelectedValue()) && (list != playQueue || list.getSelectedIndex() == currSong)
                && (player.isPlaying() || player.isPaused())) playOrPause();
        else requestPlayback(list, false);
    }

    // 多选歌曲按列表顺序放到当前歌曲之后
    private void queueSelectionNext(CustomList<? extends MusicResource> list) {
        List<? extends MusicResource> values = list.getSelectedValuesList();
        if (list == playQueue && (currSong < 0 || !playQueue.isSelectedIndex(currSong))) {
            if (playQueue.moveSelectionTo(Math.max(0, currSong + 1)))
                new TipDialog(THIS, I18n.getText("nextPlaySuccessMsg")).showDialog();
            return;
        }
        if (values.size() <= 1) {
            nextPlay(list);
            return;
        }
        preloader.discard();
        List<MusicResource> next = new ArrayList<>();
        for (MusicResource value : values) {
            if (player.loadedMusicResource(value)) continue;
            int existing = playQueueModel.indexOf(value);
            if (existing >= 0) {
                playQueueModel.remove(existing);
                if (existing < currSong) currSong--;
            }
            next.add(value);
        }
        int at = Math.min(currSong + 1, playQueueModel.size());
        for (MusicResource value : next) playQueueModel.add(at++, value);
        playback.queue.clear();
    }

    // 混合列表按资源类型复用播放全部的原有菜单入口
    private void playCard(NetResource value) {
        if (value instanceof NetPlaylistInfo) netPlaylistPlayAllMenuItem.doClick(0);
        else if (value instanceof NetAlbumInfo) netAlbumPlayAllMenuItem.doClick(0);
        else if (value instanceof NetArtistInfo) netArtistPlayAllMenuItem.doClick(0);
        else if (value instanceof NetRadioInfo) netRadioPlayAllMenuItem.doClick(0);
        else if (value instanceof NetRankInfo) netRankPlayAllMenuItem.doClick(0);
        else if (value instanceof NetUserInfo) netUserPlayAllMenuItem.doClick(0);
    }

    // 卡片与详情页只操作当前实体，不依赖隐藏列表的选区或菜单文字。
    private void toggleCardFavorite(NetResource value) {
        if (value != null) toggleFavorites(java.util.Collections.singletonList(value));
    }

    // 批量操作与右键菜单一致，以首个选中项决定收藏或取消收藏。
    private void toggleFavorites(List<? extends NetResource> values) {
        if (values.isEmpty()) return;
        DefaultListModel<NetResource> model = collectionModelFor(values.get(0));
        if (model == null) return;
        boolean remove = model.contains(values.get(0));
        for (int i = values.size() - 1; i >= 0; i--) {
            NetResource item = values.get(i);
            if (collectionModelFor(item) != model) continue;
            if (remove) model.removeElement(item);
            else if (!model.contains(item)) model.add(0, item);
        }
        new TipDialog(THIS, I18n.getText(remove ? "cancelCollectionSuccessMsg" : "collectSuccessMsg")).showDialog();
    }

    private void toggleListDensity() {
        compactLists = !compactLists;
        applyListDensity();
    }

    private void applyListDensity() {
        musicList.setCompact(compactLists);
        netMusicList.setCompact(compactLists);
        playQueue.setCompact(compactLists);
    }

    // 缩略图更新不再通过反复卸载渲染器强制重新测量整个列表
    public void updateRenderer(CustomList list) {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(() -> updateRenderer(list));
            return;
        }
        if (list.getCellRenderer() instanceof MusicListRenderer)
            ((MusicListRenderer) list.getCellRenderer()).refreshCovers();
        list.refreshMetrics();
        list.repaint();
    }

    // 几种定位入口都以本次实际接受的媒体时间同步歌词和进度。
    private void seekPlayback(double seconds) {
        PlaybackController.Binding binding = playback.current();
        if (binding == null || !binding.active(player.getSession())) return;
        double target = binding.seek(seconds);
        if (!Double.isFinite(target)) return;
        if (player.isStopped()) player.pause();
        progress.update(binding, target, binding.duration());
        seekLyric(target);
    }

    // 移动歌词
    private void seekLyric(double t) {
        if (!SwingUtilities.isEventDispatchThread()) {
            GstMediaSession session = player.getSession();
            SwingUtilities.invokeLater(() -> {
                if (session == player.getSession()) seekLyric(t);
            });
            return;
        }
        if (nextLyric < 0 || statements == null || statements.isEmpty()) return;
        lyricNavigation.reset();
        nextLyric = LyricTimeline.next(statements, t, lyricOffset);
        row = nextLyric - 1;
        LyricListRenderer renderer = (LyricListRenderer) lyricList.getCellRenderer();
        renderer.setRow(row);
        lyricList.setActiveIndex(Math.max(0, row), false);
        Statement line = statements.get(Math.max(0, row));
        desktopLyricDialog.updateLyric(line, 0);
        updateOriginalRatio(t);
        renderer.setRatio(originalRatio);
        desktopLyricDialog.updateLyric(line, originalRatio);
        lyricList.repaint();
    }

    public String getTimeLyric(double t) {
        List<Statement> lines = statements;
        if (nextLyric < 0 || lines == null || lines.isEmpty()) return "";
        int index = LyricTimeline.next(lines, t, lyricOffset) - 1;
        return index < 0 ? "" : lines.get(index).getPlainLyric();
    }

    // 更新上层组件
    private void updateUpperComp() {
        controlBox.repaint();
        playbackToolsPanel.repaint();
        // 更新弹出菜单
        if (currPopup != null) currPopup.repaint();
        for (AbstractShadowDialog<?> d : new ArrayList<>(currDialogs)) d.updateBgImg();
        if (miniDialog != null) miniDialog.updateBgImg();
    }

    // 只在事件线程采集窗口尺寸，图像处理由背景管理器调度。
    public void updateBgImg() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::updateBgImg);
            return;
        }
        backgrounds.resize(globalPanel.getWidth() > 0 ? globalPanel.getWidth() : windowWidth,
                globalPanel.getHeight() > 0 ? globalPanel.getHeight() : windowHeight);
    }

    // 筛选个人音乐
    private void filterPersonalMusic() {
        filterModel.clear();
        String keyword = filterTextField.getText().toLowerCase().trim();
        int selectedIndex = collectionTabbedPane.getSelectedIndex();
        boolean useMusicList = currPersonalMusicTab != PersonalMusicTabIndex.COLLECTION || selectedIndex == CollectionTabIndex.MUSIC;
        if (keyword.isEmpty()) {
            if (currPersonalMusicTab == PersonalMusicTabIndex.LOCAL_MUSIC) musicList.setModel(musicListModel);
            else if (currPersonalMusicTab == PersonalMusicTabIndex.HISTORY) musicList.setModel(historyModel);
            else if (currPersonalMusicTab == PersonalMusicTabIndex.COLLECTION) {
                if (selectedIndex == CollectionTabIndex.MUSIC) musicList.setModel(collectionModel);
                else if (selectedIndex == CollectionTabIndex.PLAYLIST) collectionList.setModel(playlistCollectionModel);
                else if (selectedIndex == CollectionTabIndex.ALBUM) collectionList.setModel(albumCollectionModel);
                else if (selectedIndex == CollectionTabIndex.ARTIST) collectionList.setModel(artistCollectionModel);
                else if (selectedIndex == CollectionTabIndex.RADIO) collectionList.setModel(radioCollectionModel);
                else if (selectedIndex == CollectionTabIndex.MV) collectionList.setModel(mvCollectionModel);
                else if (selectedIndex == CollectionTabIndex.RANK) collectionList.setModel(rankCollectionModel);
                else if (selectedIndex == CollectionTabIndex.USER) collectionList.setModel(userCollectionModel);
            }
            if (useMusicList) {
                int size = musicList.getModel().getSize();
                countLabel.setFormattedText("totalMsg", size);
                if (size != 0) {
                    if (currPersonalMusicTab != PersonalMusicTabIndex.COLLECTION) {
                        leftBox.remove(emptyHintPanel);
                        leftBox.add(musicScrollPane);
                    } else {
                        musicCollectionLeftBox.remove(emptyHintPanel);
                        musicCollectionLeftBox.add(musicScrollPane);
                    }
                }
            } else {
                int size = collectionList.getModel().getSize();
                countLabel.setFormattedText("totalMsg", size);
                if (size != 0) {
                    CustomBox box = null;
                    if (selectedIndex == CollectionTabIndex.PLAYLIST) box = playlistCollectionLeftBox;
                    else if (selectedIndex == CollectionTabIndex.ALBUM) box = albumCollectionLeftBox;
                    else if (selectedIndex == CollectionTabIndex.ARTIST) box = artistCollectionLeftBox;
                    else if (selectedIndex == CollectionTabIndex.RADIO) box = radioCollectionLeftBox;
                    else if (selectedIndex == CollectionTabIndex.MV) box = mvCollectionLeftBox;
                    else if (selectedIndex == CollectionTabIndex.RANK) box = rankCollectionLeftBox;
                    else if (selectedIndex == CollectionTabIndex.USER) box = userCollectionLeftBox;
                    box.remove(emptyHintPanel);
                    box.add(collectionScrollPane);
                }
            }
            return;
        }
        DefaultListModel listModel = null;
        if (currPersonalMusicTab == PersonalMusicTabIndex.LOCAL_MUSIC) listModel = musicListModel;
        else if (currPersonalMusicTab == PersonalMusicTabIndex.HISTORY) listModel = historyModel;
        else if (currPersonalMusicTab == PersonalMusicTabIndex.COLLECTION) {
            if (selectedIndex == CollectionTabIndex.MUSIC) listModel = collectionModel;
            else if (selectedIndex == CollectionTabIndex.PLAYLIST) listModel = playlistCollectionModel;
            else if (selectedIndex == CollectionTabIndex.ALBUM) listModel = albumCollectionModel;
            else if (selectedIndex == CollectionTabIndex.ARTIST) listModel = artistCollectionModel;
            else if (selectedIndex == CollectionTabIndex.RADIO) listModel = radioCollectionModel;
            else if (selectedIndex == CollectionTabIndex.MV) listModel = mvCollectionModel;
            else if (selectedIndex == CollectionTabIndex.RANK) listModel = rankCollectionModel;
            else if (selectedIndex == CollectionTabIndex.USER) listModel = userCollectionModel;
        }
        if (useMusicList) musicList.setModel(emptyListModel);
        else collectionList.setModel(emptyListModel);
        for (int i = 0, size = listModel.size(); i < size; i++) {
            Resource resource = (Resource) listModel.get(i);
            if (resource.toString().toLowerCase().contains(keyword)) filterModel.addElement(resource);
        }
        if (useMusicList) {
            musicList.setModel(filterModel);
            countLabel.setFormattedText("totalMsg", musicList.getModel().getSize());
        } else {
            collectionList.setModel(filterModel);
            countLabel.setFormattedText("totalMsg", collectionList.getModel().getSize());
        }
    }

    // 从搜索历史删除关键词
    private void removeKeywordInHistorySearch(String keyword, HistorySearchType type) {
        CustomPanel p = null;
        if (type == HistorySearchType.NET_MUSIC) p = netMusicHistorySearchInnerPanel2;
        else if (type == HistorySearchType.NET_PLAYLIST) p = netPlaylistHistorySearchInnerPanel2;
        else if (type == HistorySearchType.NET_ALBUM) p = netAlbumHistorySearchInnerPanel2;
        else if (type == HistorySearchType.NET_ARTIST) p = netArtistHistorySearchInnerPanel2;
        else if (type == HistorySearchType.NET_RADIO) p = netRadioHistorySearchInnerPanel2;
        else if (type == HistorySearchType.NET_MV) p = netMvHistorySearchInnerPanel2;
        else if (type == HistorySearchType.NET_USER) p = netUserHistorySearchInnerPanel2;
        Component[] components = p.getComponents();
        for (Component c : components) {
            DialogButton b = (DialogButton) c;
            if (b.getPlainText().equals(keyword)) {
                p.remove(b);
                return;
            }
        }
    }

    private void scheduleSearchSuggestions() {
        if (searchSuggestionTimer == null || getSelectedTab() != TabIndex.NET_MUSIC) return;
        if (getMusicHallKeyword().isEmpty()) {
            searchSuggestionTimer.stop();
            netMusicSearchSuggestionPanel.setVisible(false);
        } else searchSuggestionTimer.restart();
    }

    // 歌曲建议只显示当前输入词对应的结果
    private void updateSearchSuggestion() {
        String part = getMusicHallKeyword();
        if (part.isEmpty() || getSelectedTab() != TabIndex.NET_MUSIC) return;
        globalExecutor.execute(() -> {
            try {
                Set<String> suggestions = searches.getSearchSuggestion(part);
                SwingUtilities.invokeLater(() -> {
                    if (getSelectedTab() != TabIndex.NET_MUSIC || !part.equals(getMusicHallKeyword())) return;
                    netMusicSearchSuggestionInnerPanel2.removeAll();
                    Color textColor = ThemeManager.target().text;
                    for (String keyword : suggestions) {
                        DialogButton b = new DialogButton(keyword, textColor, true);
                        b.addActionListener(event -> searchMusicHallKeyword(keyword));
                        netMusicSearchSuggestionInnerPanel2.add(b);
                    }
                    netMusicSearchSuggestionPanel.setVisible(!suggestions.isEmpty());
                    netMusicSearchSuggestionInnerPanel2.revalidate();
                    netMusicSearchSuggestionInnerPanel2.repaint();
                });
            } catch (Exception failure) {
                LogUtil.error("获取歌曲搜索建议失败", failure);
            }
        });
    }

    // 加载热搜词
    private void updateHotSearch() {
        try {
            Set<String> hotSearch = searches.getHotSearch();
            SwingUtilities.invokeLater(() -> {
                try {
                    netMusicHotSearchPanel.setVisible(!hotSearch.isEmpty());
                    netMusicHotSearchInnerPanel2.removeAll();
                    for (String keyword : hotSearch) {
                        DialogButton b = new DialogButton(keyword, ThemeManager.target().text, true);
                        b.addActionListener(event -> searchMusicHallKeyword(keyword));
                        netMusicHotSearchInnerPanel2.add(b);
                    }
                    netMusicHotSearchInnerPanel2.revalidate();
                    netMusicHotSearchInnerPanel2.repaint();
                } finally {
                    hotSearchProcessing = false;
                }
            });
        } catch (Exception exception) {
            hotSearchProcessing = false;
            UiErrors.handleResourceException(exception, THIS);
        }
    }

    // 清除歌单请求实例
    private void clearRequestForPlaylist() {
        currPlaylistMusicInfo = null;
        currPlaylistPlaylistInfo = null;
        currPlaylistCommentInfo = null;
        currPlaylistUserInfo = null;
    }

    // 清除专辑请求实例
    private void clearRequestForAlbum() {
        currAlbumMusicInfo = null;
        currAlbumArtistInfo = null;
        currAlbumAlbumInfo = null;
        currAlbumUserInfo = null;
        currAlbumCommentInfo = null;
    }

    // 清除歌手请求实例
    private void clearRequestForArtist() {
        currArtistMusicInfo = null;
        currArtistAlbumInfo = null;
        currArtistArtistInfo = null;
        currBuddyArtistInfo = null;
        currArtistMvInfo = null;
        currArtistRadioInfo = null;
        currCVRadioInfo = null;
    }

    // 清除电台请求实例
    private void clearRequestForRadio() {
        currRadioMusicInfo = null;
        currRecRadioMusicInfo = null;
        currRadioUserInfo = null;
        currRadioArtistInfo = null;
        currRadioRadioInfo = null;
    }

    // 清除 MV 请求实例
    private void clearRequestForMv() {
        currMvArtistInfo = null;
        currMvMusicInfo = null;
        currMvMvInfo = null;
        currEpisodesMvInfo = null;
        currMvUserInfo = null;
    }

    // 清除用户请求实例
    private void clearRequestForUser() {
        currFollowUserUserInfo = null;
        currFanUserUserInfo = null;
        currAuthorMusicInfo = null;
        currAuthorAlbumInfo = null;
        currUserPlaylistInfo = null;
        currUserArtistInfo = null;
        currUserMvInfo = null;
        currUserRadioInfo = null;
        currUserCommentInfo = null;
        currSubscriberPlaylistInfo = null;
        currSubscriberRadioInfo = null;
    }

    // 复制字符串到剪贴板
    private void copyToClipboard(String s) {
        StringSelection stringSelection = new StringSelection(s);
        Clipboard clipboard = Toolkit.getDefaultToolkit().getSystemClipboard();
        clipboard.setContents(stringSelection, null);
        new TipDialog(THIS, I18n.getText("copySuccessMsg")).showDialog();
    }

    // 隐藏界面
    private void hideWindow() {
        closeButton.transitionDrawBg(false);
        closeSpectrum();
        dispose();
    }

    // 退出应用
    private void exit() {
        playRequest.incrementAndGet();
        playExecutor.shutdown();
        resumePosition = player.getCurrTimeSeconds();
        preloader.close();
        hallSearch.invalidate();
        recommendationPage.cancel();
        closeFadingTrack();
        player.disposeSession();
        if (videoDialog != null) videoDialog.dispose();
        // 缓存超出最大值时清理
        try {
            Path directory = PlaybackCache.directory();
            if (FileUtil.size(directory.toFile()) > maxCacheSize * 1024 * 1024) PlaybackCache.clear(directory);
        } catch (IOException | RuntimeException e) {
            LogUtil.error("退出时检查缓存目录", e);
        }
        SystemTray.getSystemTray().remove(trayIconImg);
        for (int i = 0; i < downloadListModel.size(); i++) {
            Task task = downloadListModel.get(i);
            if (task.isProcessing()) task.stop();
        }
        saveConfig();
        spectrumExecutor.shutdownNow();
        globalExecutor.shutdownNow();
        Bootstrap.shutdown(animationTimerResolution::close);
    }

    // 菜单和设置页共用确认、后台清理和结果提示
    public boolean requestCacheClear(Runnable afterClear) {
        if (cacheClearing) return false;
        Path directory;
        try {
            directory = PlaybackCache.directory();
        } catch (IOException | RuntimeException e) {
            LogUtil.error("读取当前缓存目录", e);
            new TipDialog(THIS, I18n.getText("clearCacheUnavailableMsg"), true).showDialog();
            return false;
        }

        ConfirmDialog dialog = new ConfirmDialog(THIS,
                String.format(I18n.getText("confirmClearCacheDirectory"), directory), I18n.getText("yes"), I18n.getText("no"));
        dialog.showDialog();
        if (dialog.getResponse() != ConfirmDialogOptions.YES) return false;

        cacheClearing = true;
        clearCache.setEnabled(false);
        new SwingWorker<Boolean, Void>() {
            @Override
            protected Boolean doInBackground() throws IOException {
                return PlaybackCache.clear(directory);
            }

            @Override
            protected void done() {
                boolean success = false;
                try {
                    success = get();
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    LogUtil.error("清理缓存目录", e.getCause());
                } finally {
                    cacheClearing = false;
                    clearCache.setEnabled(true);
                    if (afterClear != null) afterClear.run();
                }
                String message = I18n.getText(success ? "clearCacheSuccessMsg" : "clearCacheFailedMsg");
                new TipDialog(THIS, message, true).showDialog();
            }
        }.execute();
        return true;
    }

    // 弹出加载面板并执行
    private void loadingAndRun(Runnable runnable) {
        startLoading();
        try {
            globalExecutor.execute(() -> {
                try {
                    runnable.run();
                } catch (Exception ex) {
                    LogUtil.error("执行加载任务失败", ex);
                } finally {
                    stopLoading();
                }
            });
        } catch (RejectedExecutionException ignored) {
            stopLoading();
        }
    }

    // 所有加载任务在 EDT 共用遮罩，最后一个任务结束才关闭
    private void startLoading() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::startLoading);
        } else if (loadingTasks++ == 0) {
            loading.setText(I18n.getText("loadingMsg"));
            loading.start();
        }
    }

    private void stopLoading() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::stopLoading);
        } else if (loadingTasks > 0 && --loadingTasks == 0) {
            loading.stop();
        }
    }
}
