package net.doge.ui.catalog.detail;

import net.doge.app.GlobalExecutors;
import net.doge.catalog.model.ArtworkQueue;
import net.doge.catalog.model.ArtworkUpdates;
import net.doge.catalog.model.ArtistCredits;
import net.doge.catalog.model.NetAlbumInfo;
import net.doge.catalog.model.NetArtistInfo;
import net.doge.catalog.model.NetPlaylistInfo;
import net.doge.catalog.model.NetRadioInfo;
import net.doge.catalog.model.NetUserInfo;
import net.doge.catalog.model.base.NetResource;
import net.doge.i18n.I18n;
import net.doge.infra.log.LogUtil;
import net.doge.ui.catalog.renderer.TrackBadges;
import net.doge.ui.core.animation.CoverMotion;
import net.doge.ui.core.dimension.HDDimension;
import net.doge.ui.theme.ThemeAware;
import net.doge.ui.theme.ThemeColors;
import net.doge.ui.theme.ThemeIcon;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.typography.Fonts;
import net.doge.ui.typography.SwingText;
import net.doge.ui.widget.base.OpacityTransition;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.box.CustomBox;
import net.doge.ui.widget.button.CustomButton;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.list.CustomList;
import net.doge.ui.widget.list.renderer.base.CoverListCellRenderer;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.ui.widget.panel.RoundedCard;
import net.doge.util.core.text.StringUtil;

import javax.swing.*;
import java.awt.*;
import java.awt.event.HierarchyEvent;
import java.awt.event.KeyEvent;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import net.doge.infra.image.ScaleUtil;
import java.awt.image.BufferedImage;
import java.util.concurrent.Future;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.Consumer;

import static net.doge.infra.image.ScaleUtil.scale;

// 八个资源入口共用顶部资料区，滚动和分页由当前浏览器统一管理。
public final class ResourcePage extends CustomPanel implements ThemeAware {
    private final RoundedCard summary = new RoundedCard(.065f, false, new BorderLayout(scale(16), 0), 18);
    private final CustomBox body = CustomBox.createVerticalBox();
    private final CustomBox tools = CustomBox.createVerticalBox();
    private final CustomLabel type = label(Fonts.NORMAL_TINY), source = label(Fonts.NORMAL_TINY);
    private final CustomLabel stats = label(Fonts.NORMAL_TINY), status = label(Fonts.NORMAL_TINY);
    private final RevealLabel title = new RevealLabel(Fonts.NORMAL_TITLE2.deriveFont(Font.BOLD));
    private final RevealLabel creator = new RevealLabel(Fonts.NORMAL), tags = new RevealLabel(Fonts.NORMAL_TINY);
    private final RevealLabel description = new RevealLabel(Fonts.NORMAL);
    private final OpacityTransition reveal = new OpacityTransition(summary, this::updateReveal);
    private final Artwork cover = new Artwork(), banner = new Artwork();
    private final AtomicLong generation = new AtomicLong();
    private final Timer coverTimer = new Timer(15, e -> stepCover());
    private Rectangle coverStart, coverFrame;
    private long coverStarted;
    private ResourceBrowser browser;
    private CustomList<?> coverSource;
    private ResourceDetails details;
    private final Consumer<Object> artwork = item -> SwingUtilities.invokeLater(() -> {
        if (browser != null && item == resource()) refreshImages();
    });
    private final CustomButton more = new CustomButton(), retry = new CustomButton(I18n.getText("update.retry"));
    private CustomButton favorite;
    private Future<?> metadata;
    private Runnable backAction, reload;
    private boolean descriptionExpanded;
    private int clearance;
    private int textWidth = scale(460);
    private boolean pending, failed;

    public ResourcePage() {
        super(new BorderLayout());
        setPreferredSize(new HDDimension(300, 100));
        setMinimumSize(new Dimension());
        setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        summary.setBorder(new HDEmptyBorder(10, 14, 10, 14));
        CustomPanel heading = new CustomPanel(new FlowLayout(FlowLayout.LEADING, 0, 0));
        heading.setAlignmentX(LEFT_ALIGNMENT);
        type.setBorder(new HDEmptyBorder(0, 0, 0, 8));
        heading.add(type);
        heading.add(source);
        heading.setMaximumSize(new Dimension(Integer.MAX_VALUE, scale(24)));
        body.add(heading);
        body.add(title);
        body.add(creator);
        body.add(stats);
        body.add(tags);
        body.add(description);
        body.add(status);
        body.add(retry);
        CustomPanel image = new CustomPanel(new BorderLayout());
        image.add(cover, BorderLayout.NORTH);
        summary.add(image, BorderLayout.WEST);
        summary.add(body, BorderLayout.CENTER);
        summary.add(tools, BorderLayout.EAST);
        tools.add(more);
        tools.add(banner);
        tools.add(Box.createVerticalGlue());
        for (CustomButton button : new CustomButton[]{more, retry}) {
            button.setAlignmentX(LEFT_ALIGNMENT);
            button.setBorder(new HDEmptyBorder(4, 6, 4, 6));
        }
        cover.setPreferredSize(new HDDimension(108, 108));
        banner.setPreferredSize(new HDDimension(74, 42));
        banner.setMaximumSize(banner.getPreferredSize());
        more.addActionListener(e -> toggleDescription());
        retry.addActionListener(e -> {
            if (reload != null) reload.run();
        });
        creator.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseClicked(MouseEvent e) {
                if (browser != null && SwingUtilities.isLeftMouseButton(e)) browser.creator();
            }
        });
        addHierarchyListener(e -> {
            if (browser == null) return;
            if ((e.getChangeFlags() & HierarchyEvent.PARENT_CHANGED) != 0 && getParent() == null) finish();
            else if ((e.getChangeFlags() & HierarchyEvent.SHOWING_CHANGED) != 0) {
                if (isShowing()) activate();
                else {
                    stopCover();
                    browser.deactivate();
                }
            }
        });
        registerKeyboardAction(e -> {
                    if (backAction != null) backAction.run();
                },
                KeyStroke.getKeyStroke(KeyEvent.VK_LEFT, KeyEvent.ALT_DOWN_MASK), WHEN_ANCESTOR_OF_FOCUSED_COMPONENT);
        registerKeyboardAction(e -> {
                    if (browser != null) browser.escape();
                },
                KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0), WHEN_ANCESTOR_OF_FOCUSED_COMPONENT);
        registerKeyboardAction(e -> {
                    if (browser != null) browser.find();
                },
                KeyStroke.getKeyStroke(KeyEvent.VK_F, KeyEvent.CTRL_DOWN_MASK), WHEN_IN_FOCUSED_WINDOW);
        applyTheme(ThemeManager.target());
    }

    // 复用各入口的收藏动作和资料菜单。
    public void install(CustomButton favorite, JPopupMenu menu, Consumer<String> showImage) {
        this.favorite = favorite;
        favorite.setForeground(ThemeManager.target().text);
        favorite.setAlignmentX(LEFT_ALIGNMENT);
        favorite.setBorder(new HDEmptyBorder(5, 6, 5, 6));
        tools.add(favorite, 0);
        summary.setComponentPopupMenu(menu);
        cover.setComponentPopupMenu(menu);
        banner.setComponentPopupMenu(menu);
        body.setComponentPopupMenu(menu);
        for (Component child : body.getComponents()) ((JComponent) child).setInheritsPopupMenu(true);
        cover.open = () -> showImage.accept(details.imageUrl);
        banner.open = () -> showImage.accept(((NetUserInfo) details.resource).getBgImgUrl());
    }

    public void start(ResourceBrowser next, NetResource item, Runnable back) {
        finish();
        browser = next;
        ArtworkUpdates.subscribe(artwork);
        backAction = back;
        browser.setBottomClearance(clearance);
        browser.open(item);
        firePropertyChange("open", false, true);
    }

    public void activate() {
        if (browser != null) browser.activate();
    }

    // 已有详情时复用它的历史栈，返回时保留分类、筛选和选区。
    public void openChild(NetResource item) {
        if (browser != null) browser.deeper(item);
    }

    public boolean isOpen() {
        return browser != null && getParent() != null;
    }

    public boolean related(net.doge.catalog.model.NetMusicInfo track, boolean artist) {
        return browser != null && browser.related(track, artist);
    }

    public void selectionChanged() {
        if (browser != null) browser.updateButtons();
    }

    public boolean back() {
        if (browser == null) return false;
        if (browser.back()) return true;
        returnCover(coverSource);
        finish();
        return false;
    }

    public void finish() {
        reveal.jumpTo(descriptionExpanded);
        stopCover();
        generation.incrementAndGet();
        if (metadata != null) metadata.cancel(true);
        metadata = null;
        if (browser != null) {
            browser.close();
            browser = null;
            firePropertyChange("open", true, false);
        }
        ArtworkUpdates.unsubscribe(artwork);
        coverSource = null;
        backAction = reload = null;
        removeAll();
    }

    public void goToPage(int number) {
        if (number > 0 && isOpen()) browser.load(number);
    }

    void showResults(JComponent content) {
        if (content.getParent() != this) add(content, BorderLayout.CENTER);
        revalidate();
        repaint();
    }

    JComponent summary() {
        return summary;
    }

    // 为右侧收藏和展开预留实际宽度，只有可用行宽变化时才重新排版简介。
    void prepareSummary(int width) {
        if (width <= 0 || details == null) return;
        int size = Math.min(scale(108), Math.max(scale(72), width / 6));
        if (size != cover.getPreferredSize().width) cover.setPreferredSize(new Dimension(size, size));
        int available = Math.max(scale(60), width - size - scale(64) - Math.max(scale(82), tools.getPreferredSize().width));
        if (available != textWidth) {
            textWidth = available;
            refreshText();
        }
    }

    public void setBottomClearance(int pixels) {
        clearance = pixels;
        if (browser != null) browser.setBottomClearance(pixels);
    }

    public JComponent loadingArea() {
        return browser == null ? this : browser.viewport();
    }

    public boolean editing() {
        return browser != null && browser.editing();
    }

    void display(NetResource item, Runnable load, Runnable changed, boolean expanded) {
        long ticket = generation.incrementAndGet();
        if (metadata != null) metadata.cancel(true);
        metadata = null;
        descriptionExpanded = expanded;
        reveal.jumpTo(expanded);
        reload = null;
        stopCover();
        ArtworkQueue.prioritize(item);
        details = ResourceDetails.from(item);
        pending = load != null;
        failed = false;
        refreshText();
        refreshImages();
        if (load == null) return;
        reload = () -> display(item, load, changed, descriptionExpanded);
        metadata = GlobalExecutors.requestExecutor.submit(() -> {
            boolean error = false;
            try {
                load.run();
            } catch (RuntimeException ex) {
                if (Thread.currentThread().isInterrupted() || ticket != generation.get()) return;
                error = true;
                LogUtil.error("加载资源详情失败", ex);
            }
            boolean failure = error;
            SwingUtilities.invokeLater(() -> {
                if (ticket != generation.get()) return;
                pending = false;
                failed = failure;
                details = ResourceDetails.from(item);
                refreshText();
                refreshImages();
                changed.run();
            });
        });
    }

    boolean isDescriptionExpanded() {
        return descriptionExpanded;
    }

    public CustomButton favoriteButton() {
        return favorite;
    }

    public NetResource resource() {
        return details == null ? null : details.resource;
    }

    public String name() {
        return details == null ? "" : details.name;
    }

    public String tags() {
        return details == null ? "" : details.tags;
    }

    public String description() {
        return details == null ? "" : details.description;
    }

    public BufferedImage original() {
        return details == null ? null : details.cover.get();
    }

    public BufferedImage background() {
        return resource() instanceof NetUserInfo ? ((NetUserInfo) resource()).getBgImg() : null;
    }

    private void refreshImages() {
        BufferedImage full = original();
        boolean round = resource() instanceof NetUserInfo || resource() instanceof NetArtistInfo;
        if (full == null && details.thumb.get() == null) {
            cover.placeholder = ThemeIcon.load(details.icon, 34).tint(ThemeManager.target().secondary);
        }
        cover.setImage(full != null ? full : details.thumb.get(), round);
        banner.setImage(background(), false);
        banner.setVisible(banner.image != null);
        summary.revalidate();
        summary.repaint();
    }

    void toggleDescription() {
        descriptionExpanded = !descriptionExpanded;
        if (descriptionExpanded && reveal.getProgress() == 0) refreshText();
        else updateMoreButton();
        if (CustomList.skipAnimations()) reveal.jumpTo(descriptionExpanded);
        else reveal.transitionTo(descriptionExpanded);
    }

    private void updateMoreButton() {
        more.setThemedIcon(ThemeIcon.load(descriptionExpanded ? "form.up" : "form.down", 14));
        more.setText(I18n.getText(descriptionExpanded ? "detail.collapse" : "detail.expand"));
    }

    private void updateReveal() {
        float progress = reveal.getProgress();
        title.reveal(progress, descriptionExpanded);
        creator.reveal(progress, descriptionExpanded);
        tags.reveal(progress, descriptionExpanded);
        description.reveal(progress, descriptionExpanded);
        // BoxLayout 缓存了各行的首选尺寸，必须从持有标签的容器开始刷新。
        body.revalidate();
        summary.revalidate();
        summary.repaint();
    }

    // 默认只显示两行简介，展开后原样保留段落。长标签与简介共用展开入口。
    private void refreshText() {
        ResourceDetails data = details;
        type.setLocalizedText(() -> I18n.getText(data.type));
        ThemeIcon badge = TrackBadges.sourceIcon(data.resource, ThemeManager.target().light);
        source.setIcon(badge);
        source.setVisible(badge != null);
        source.setToolTipText(data.source());
        source.getAccessibleContext().setAccessibleName(data.source());
        boolean clickable = data.resource instanceof NetAlbumInfo
                || data.resource instanceof NetPlaylistInfo && ((NetPlaylistInfo) data.resource).hasCreatorId()
                || data.resource instanceof NetRadioInfo && ArtistCredits.validId(((NetRadioInfo) data.resource).getDjId());
        creator.setCursor(Cursor.getPredefinedCursor(clickable ? Cursor.HAND_CURSOR : Cursor.DEFAULT_CURSOR));
        boolean clipped = bind(title, data.name, 2, 4);
        clipped |= bind(creator, data.byline, 1, 3);
        stats.setVisible(!data.statistics.get().isEmpty());
        stats.setBorder(new HDEmptyBorder(4, 0, 0, 0));
        stats.setLocalizedText(() -> wrap(stats, data.statistics.get()));
        clipped |= bind(tags, data.tags, 1, 4);
        clipped |= bind(description, data.description, 2, 6);
        more.setVisible(clipped || descriptionExpanded);
        updateMoreButton();
        retry.setVisible(failed);
        status.setVisible(pending || failed);
        status.setLocalizedText(() -> I18n.getText(failed ? "common.loadFailed" : "common.loading"));
        status.setBorder(new HDEmptyBorder(5, 0, 0, 0));
        summary.revalidate();
        summary.repaint();
    }

    private String wrap(CustomLabel label, String value) {
        Font font = label.getFont();
        return SwingText.renderFontFallback(SwingText.wrapLineByWidth(value, textWidth, font.getSize(), font.getStyle()));
    }

    private boolean bind(RevealLabel label, String value, int lines, int top) {
        label.setVisible(!value.isEmpty());
        if (value.isEmpty()) return false;
        label.setBorder(new HDEmptyBorder(top, 0, 0, 0));
        Font font = label.getFont();
        String text = StringUtil.shorten(StringUtil.shortenBlank(value), 600);
        String wrapped = SwingText.wrapLineByWidth(text, textWidth, font.getSize(), font.getStyle());
        String[] rows = wrapped.split("\n", lines + 1);
        boolean clipped = rows.length > lines;
        if (clipped) {
            String last = rows[lines - 1];
            rows[lines - 1] = StringUtil.shorten(last, Math.max(3, last.length() - 2));
            wrapped = String.join("\n", java.util.Arrays.copyOf(rows, lines));
        }
        String preview = SwingText.renderFontFallback(wrapped);
        String full = descriptionExpanded || reveal.getProgress() > 0 ? wrap(label, value) : preview;
        label.prepare(preview, full);
        label.reveal(reveal.getProgress(), descriptionExpanded);
        return clipped || value.length() > 600;
    }

    // 只在内容或行宽变化时排版。动画期间保持全文顶端固定，收起结束再换回省略文本。
    private static final class RevealLabel extends CustomLabel {
        private String preview;
        private int collapsedHeight;
        private Dimension fullSize;

        RevealLabel(Font font) {
            setFont(font);
            setAlignmentX(LEFT_ALIGNMENT);
            setHorizontalAlignment(LEADING);
            setVerticalAlignment(TOP);
        }

        void prepare(String preview, String full) {
            setPreferredSize(null);
            setText(preview);
            this.preview = preview;
            fullSize = null;
            if (preview.equals(full)) return;
            collapsedHeight = getPreferredSize().height;
            setText(full);
            fullSize = getPreferredSize();
        }

        void reveal(float progress, boolean expanded) {
            if (fullSize == null || !isVisible()) return;
            if (progress == 0 && !expanded) {
                setPreferredSize(null);
                setText(preview);
                fullSize = null;
            } else if (progress == 1) setPreferredSize(null);
            else {
                int height = collapsedHeight + Math.round((fullSize.height - collapsedHeight) * progress);
                setPreferredSize(new Dimension(fullSize.width, height));
            }
        }
    }

    private static CustomLabel label(Font font) {
        CustomLabel label = new CustomLabel();
        label.setHorizontalAlignment(SwingConstants.LEADING);
        label.setAlignmentX(LEFT_ALIGNMENT);
        label.setFont(font);
        return label;
    }

    @Override
    public void applyTheme(ThemeColors colors) {
        more.setForeground(colors.accent);
        retry.setForeground(colors.accent);
        retry.setThemedIcon(ThemeIcon.load("action.refresh", 16));
        more.updateIconColor(colors.accent);
        if (browser != null) browser.applyTheme();
        type.setForeground(colors.accent);
        title.setForeground(colors.text);
        description.setForeground(colors.secondary);
        if (details != null) refreshText();
        if (cover.placeholder != null) cover.placeholder = cover.placeholder.tint(colors.secondary);
        for (CustomLabel label : new CustomLabel[]{source, creator, stats, tags, status})
            label.setForeground(colors.secondary);
    }

    // 保留原始位图，在最终尺寸一次裁切和抗锯齿绘制，不预先烘焙阴影。
    // 记录切换前的实际封面位置，原列表移除后仍可从根面板坐标还原。
    public static Rectangle coverOrigin(CustomList<?> list, NetResource item) {
        int index = list.getSelectedIndex();
        if (!list.isShowing() || index < 0 || list.getSelectedValue() != item
                || !(list.getCellRenderer() instanceof CoverListCellRenderer)) return null;
        Rectangle cell = list.getCellBounds(index, index);
        if (cell == null) return null;
        Rectangle art = ((CoverListCellRenderer) list.getCellRenderer()).artworkBounds(list, cell);
        return art.intersects(list.getVisibleRect()) && list.getRootPane() != null
                ? SwingUtilities.convertRectangle(list, art, list.getRootPane()) : null;
    }

    // 保留来源列表，返回时从已恢复的布局重新取得卡片位置。
    public void setCoverSource(CustomList<?> source) {
        coverSource = source;
    }

    // 先快照当前封面，后续帧从窗口分层绘制，允许详情页立即释放内容。
    void returnCover(CustomList<?> list) {
        NetResource item = resource();
        if (list == null || !isShowing() || item == null || getRootPane() == null
                || CustomList.skipAnimations()) return;
        JLayeredPane layer = getRootPane().getLayeredPane();
        CoverMotion.cancel(layer);
        Rectangle area = coverFrame == null ? coverTarget() : new Rectangle(coverFrame);
        if (area.isEmpty()) return;
        area.y = Math.max(0, area.y);
        Rectangle start = SwingUtilities.convertRectangle(this, area, layer);
        BufferedImage artwork = cover.image;
        if (artwork == null) {
            // 快速返回时图片可能仍在下载，保留当前占位图的形状和内容。
            artwork = new BufferedImage(area.width, area.height, BufferedImage.TYPE_INT_ARGB_PRE);
            Graphics2D graphics = artwork.createGraphics();
            try {
                graphics.scale(area.width / (double) cover.getWidth(), area.height / (double) cover.getHeight());
                cover.paintArtwork(graphics);
            } finally {
                graphics.dispose();
            }
        }
        CoverMotion.hide(list, item);
        CoverMotion.move(layer, start, () -> {
            Rectangle target = coverOrigin(list, item);
            return target == null ? null : SwingUtilities.convertRectangle(list.getRootPane(), target, layer);
        }, artwork, cover.round, () -> CoverMotion.hide(list, null));
    }

    // 布局完成后再读取终点，非卡片入口从摘要下方轻移进入。
    public void animateCover(Rectangle origin) {
        if (CustomList.skipAnimations()) return;
        if (getRootPane() != null) CoverMotion.cancel(getRootPane().getLayeredPane());
        coverStart = origin;
        coverStarted = System.nanoTime();
        coverTimer.restart();
    }

    // 首次装入标签页时根容器可能尚未布局，等待有效尺寸再开始计时。
    private boolean beginCover() {
        if (!cover.isShowing() || getRootPane() == null || cover.getWidth() <= 0 || cover.getHeight() <= 0)
            return false;
        Rectangle target = coverTarget();
        if (!target.intersects(getVisibleRect())) return false;
        if (coverStart == null) {
            coverStart = new Rectangle(target);
            coverStart.translate(0, scale(28));
        } else coverStart = SwingUtilities.convertRectangle(getRootPane(), coverStart, this);
        coverStarted = System.nanoTime();
        coverFrame = coverStart;
        CoverMotion.repaintPath(this, target, coverFrame);
        return true;
    }

    // 以当前滚动位置计算目标，窗口调整后仍准确落回摘要封面。
    private Rectangle coverTarget() {
        return SwingUtilities.convertRectangle(cover.getParent(), cover.getBounds(), this);
    }

    // 同步插值位置和大小，只刷新动画前后覆盖的区域。
    private void stepCover() {
        if (coverFrame == null) {
            if (!beginCover() && System.nanoTime() - coverStarted > 500_000_000L) stopCover();
            return;
        }
        if (!cover.isShowing() || CustomList.skipAnimations()) {
            stopCover();
            return;
        }
        Rectangle to = coverTarget();
        double time = (System.nanoTime() - coverStarted) / 320_000_000d;
        if (time >= 1 || !getVisibleRect().intersects(to)) {
            stopCover();
            return;
        }
        double left = Math.pow(1 - time, 3);
        Rectangle before = coverFrame;
        coverFrame = new Rectangle(to.x + (int) Math.round((coverStart.x - to.x) * left),
                to.y + (int) Math.round((coverStart.y - to.y) * left),
                to.width + (int) Math.round((coverStart.width - to.width) * left),
                to.height + (int) Math.round((coverStart.height - to.height) * left));
        CoverMotion.repaintPath(this, before, coverFrame);
    }

    // 导航、隐藏或滚出视口时立即交还给正常布局绘制。
    private void stopCover() {
        if (!coverTimer.isRunning()) return;
        coverTimer.stop();
        if (coverFrame != null) CoverMotion.repaintPath(this, coverFrame, coverTarget());
        coverStart = coverFrame = null;
        cover.repaint();
    }

    @Override
    protected boolean isPaintingOrigin() {
        return coverTimer != null && coverTimer.isRunning() || super.isPaintingOrigin();
    }

    @Override
    protected void paintChildren(Graphics graphics) {
        super.paintChildren(graphics);
        if (coverFrame == null || cover.getWidth() <= 0 || cover.getHeight() <= 0) return;
        Graphics2D g = (Graphics2D) graphics.create();
        try {
            g.clip(coverFrame);
            g.translate(coverFrame.x, coverFrame.y);
            g.scale(coverFrame.width / (double) cover.getWidth(), coverFrame.height / (double) cover.getHeight());
            cover.paintArtwork(g);
        } finally {
            g.dispose();
        }
    }

    private final class Artwork extends CustomPanel {
        private BufferedImage image;
        private final DetailArtwork artwork = new DetailArtwork();
        private boolean round;
        private ThemeIcon placeholder;
        private Runnable open;

        Artwork() {
            setAlignmentX(LEFT_ALIGNMENT);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent event) {
                    if (open != null && details != null && event.getClickCount() == 1 && SwingUtilities.isLeftMouseButton(event))
                        open.run();
                }
            });
        }

        void setImage(BufferedImage image, boolean round) {
            if (this.image != image) artwork.clear();
            this.image = image;
            this.round = round;
            repaint();
        }

        @Override
        public void paintComponent(Graphics graphics) {
            if (this != cover || !coverTimer.isRunning()) paintArtwork(graphics);
        }

        // 动画与静止帧共用裁剪、圆角和占位图。
        private void paintArtwork(Graphics graphics) {
            int h = getHeight(), w = round ? h : getWidth();
            if (w <= 0 || h <= 0) return;
            int x = (getWidth() - w) / 2, y = 0, arc = round ? w : scale(20);
            Graphics2D g = (Graphics2D) graphics.create();
            try {
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (image == null) g.setColor(ThemeManager.colors().hover);
                else {
                    artwork.fill(g, image, x, y, w, h, arc, ScaleUtil.deviceScale(this));
                    return;
                }
                g.fillRoundRect(x, y, w, h, arc, arc);
                if (image == null && placeholder != null)
                    placeholder.paintIcon(this, g, (w - placeholder.getIconWidth()) / 2, (h - placeholder.getIconHeight()) / 2);
            } finally {
                g.dispose();
            }
        }
    }
}
