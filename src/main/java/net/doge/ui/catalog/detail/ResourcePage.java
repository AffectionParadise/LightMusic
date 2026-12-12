package net.doge.ui.catalog.detail;

import net.doge.ui.typography.SwingText;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.ui.widget.panel.RoundedCard;
import net.doge.app.GlobalExecutors;
import net.doge.i18n.I18n;
import net.doge.ui.typography.Fonts;
import net.doge.catalog.model.NetArtistInfo;
import net.doge.catalog.model.NetUserInfo;
import net.doge.catalog.model.base.NetResource;
import net.doge.ui.core.dimension.HDDimension;
import net.doge.ui.theme.ThemeAware;
import net.doge.ui.theme.ThemeColors;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.box.CustomBox;
import net.doge.ui.widget.button.CustomButton;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.scrollpane.CustomScrollPane;
import net.doge.infra.log.LogUtil;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.geom.Rectangle2D;
import java.awt.image.BufferedImage;
import java.util.concurrent.atomic.AtomicLong;
import java.util.function.BiConsumer;
import java.util.function.Consumer;
import java.util.function.Supplier;

import static net.doge.infra.image.ScaleUtil.scale;

// 收藏、推荐与音乐馆复用同一详情页。左栏独立滚动，右栏保留原列表模型及翻页工具。
public final class ResourcePage extends CustomPanel implements ThemeAware {
    private final CustomPanel sidebar = new CustomPanel(new BorderLayout());
    private final CustomBox body = CustomBox.createVerticalBox();
    private final CustomScrollPane scroll = new CustomScrollPane(body);
    private final CustomLabel type = label(Fonts.NORMAL_TINY), source = label(Fonts.NORMAL_TINY);
    private final CustomLabel title = label(Fonts.NORMAL_TITLE2.deriveFont(Font.BOLD));
    private final CustomLabel creator = label(Fonts.NORMAL), stats = label(Fonts.NORMAL_TINY);
    private final CustomLabel tags = label(Fonts.NORMAL_TINY), description = label(Fonts.NORMAL);
    private final CustomLabel about = label(Fonts.NORMAL_MEDIUM), status = label(Fonts.NORMAL_TINY);
    private final Artwork cover = new Artwork(), banner = new Artwork();
    private final CustomPanel footer = new CustomPanel(new BorderLayout());
    private final CustomPanel heading = new CustomPanel(new BorderLayout(scale(6), 0));
    private CustomBox results;
    private final AtomicLong generation = new AtomicLong();
    private ResourceDetails details;
    private BiConsumer<Integer, Boolean> loadTracks;
    private int textWidth = scale(192);
    private boolean pending, failed;

    public ResourcePage() {
        super(null);
        setPreferredSize(new HDDimension(300, 100));
        setMinimumSize(new Dimension());
        setMaximumSize(new Dimension(Integer.MAX_VALUE, Integer.MAX_VALUE));
        source.setHorizontalAlignment(SwingConstants.TRAILING);
        heading.add(type, BorderLayout.LINE_START);
        heading.add(source, BorderLayout.CENTER);
        heading.setMaximumSize(new Dimension(textWidth, scale(26)));
        heading.setAlignmentX(LEFT_ALIGNMENT);
        body.add(heading);
        body.add(cover);
        body.add(title);
        body.add(creator);
        body.add(stats);
        body.add(tags);
        body.add(about);
        body.add(description);
        body.add(banner);
        body.add(status);
        body.setBorder(new HDEmptyBorder(0, 0, 10, 0));
        scroll.getViewport().setOpaque(false);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setVerticalScrollBarPolicy(ScrollPaneConstants.VERTICAL_SCROLLBAR_AS_NEEDED);
        RoundedCard card = new RoundedCard(.075f, true, new BorderLayout());
        card.setBorder(new HDEmptyBorder(10, 14, 10, 10));
        card.add(scroll, BorderLayout.CENTER);
        footer.setBorder(new HDEmptyBorder(8, 0, 0, 4));
        card.add(footer, BorderLayout.SOUTH);
        sidebar.add(card, BorderLayout.CENTER);
        add(sidebar);
        applyTheme(ThemeManager.target());
    }

    // 仅安装一次，右侧内容由搜索、推荐或收藏页自行切换。
    public void install(CustomBox results, CustomButton favorite, JPopupMenu menu, Consumer<String> showImage) {
        this.results = results;
        favorite.setForeground(ThemeManager.target().text);
        footer.add(favorite, BorderLayout.CENTER);
        add(results);
        body.setComponentPopupMenu(menu);
        sidebar.setComponentPopupMenu(menu);
        scroll.setComponentPopupMenu(menu);
        for (Component child : body.getComponents()) ((JComponent) child).setInheritsPopupMenu(true);
        cover.open = () -> showImage.accept(details.imageUrl);
        banner.open = () -> showImage.accept(((NetUserInfo) details.resource).getBgImgUrl());
    }

    // 首次进入时才切换导航，之后的刷新和翻页只替换右侧内容。
    public void bindPagination(BiConsumer<Integer, Boolean> loadTracks) {
        this.loadTracks = loadTracks;
        loadTracks.accept(1, true);
    }

    public void goToPage(int number) {
        if (number > 0 && loadTracks != null && getParent() != null) loadTracks.accept(number, false);
    }

    // 每次打开只保留本页的分页栏和内容，避免重复挂载旧列表或空态。
    public void showResults(JComponent pagination, JComponent content) {
        results.removeAll();
        results.add(pagination);
        results.add(content);
        results.revalidate();
        results.repaint();
    }

    public void setBottomClearance(int pixels) {
        sidebar.setBorder(new javax.swing.border.EmptyBorder(0, 0, pixels, 0));
    }

    @Override
    public void doLayout() {
        int gap = scale(16);
        int width = Math.min(scale(266), Math.max(scale(192), Math.round(getWidth() * .28f)));
        width = Math.min(width, Math.max(1, getWidth() / 2));
        sidebar.setBounds(0, 0, width, getHeight());
        if (results != null)
            results.setBounds(width + gap, 0, Math.max(0, getWidth() - width - gap), getHeight());
        // 预留滚动条宽度，出现滚动条时简介不再反复折行。
        int available = Math.max(1, width - scale(32) - scroll.getThickness());
        if (available != textWidth && available > scale(64)) {
            textWidth = available;
            heading.setMaximumSize(new Dimension(textWidth, scale(26)));
            if (details != null) refreshText();
        }
    }

    // 优先展示现有摘要和缩略图，完整数据及图片分别到达时按代次提交。
    public void open(NetResource item, Runnable load, Runnable refreshList) {
        long ticket = generation.incrementAndGet();
        SwingUtilities.invokeLater(() -> {
            if (ticket != generation.get()) return;
            details = ResourceDetails.from(item);
            pending = true;
            failed = false;
            refreshText();
            refreshImages();
            scroll.scrollToTop();
            GlobalExecutors.requestExecutor.execute(() -> {
                boolean error = false;
                try {
                    load.run();
                } catch (Exception ex) {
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
                    watchImages(ticket, refreshList);
                    refreshImages();
                    refreshList.run();
                });
            });
        });
    }

    // 缩略图、原图共用一次性回调。缩略图先到时继续等待原图，并忽略已切走的实体。
    private void watchImages(long ticket, Runnable refreshList) {
        Runnable ready = () -> SwingUtilities.invokeLater(() -> {
            if (ticket != generation.get()) return;
            watchImages(ticket, refreshList);
            refreshImages();
            refreshList.run();
        });
        if (original() == null) details.onCover.accept(ready);
        if (resource() instanceof NetUserInfo && background() == null)
            ((NetUserInfo) resource()).setInvokeLater2(ready);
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
        cover.setImage(full != null ? full : details.thumb.get(), round, false);
        banner.setImage(background(), false, true);
        banner.setVisible(banner.image != null);
        body.revalidate();
        body.repaint();
    }

    // 原始文本与展示分开，窄窗口、语言和字体变化均重新排版。
    private void refreshText() {
        ResourceDetails data = details;
        type.setLocalizedText(() -> I18n.getText(data.type));
        source.setLocalizedText(data::source);
        bind(title, () -> data.name, 12);
        bind(creator, () -> data.byline, 5);
        bind(stats, data.statistics, 6);
        bind(tags, () -> data.tags, 12);
        about.setLocalizedText(() -> I18n.getText("resourceAbout"));
        about.setBorder(new HDEmptyBorder(18, 0, 0, 0));
        about.setVisible(!data.description.isEmpty());
        bind(description, () -> data.description, 6);
        status.setVisible(pending || failed);
        status.setLocalizedText(() -> I18n.getText(failed ? "loadFailed" : "loadingMsg"));
        status.setBorder(new HDEmptyBorder(10, 0, 0, 0));
        cover.updateSize();
        banner.updateSize();
        body.revalidate();
        body.repaint();
    }

    private void bind(CustomLabel label, Supplier<String> value, int top) {
        label.setVisible(!value.get().isEmpty());
        label.setBorder(new HDEmptyBorder(top, 0, 0, 0));
        label.setLocalizedText(() -> SwingText.renderFontFallback(
                SwingText.wrapLineByWidth(value.get(), textWidth, label.getFont().getSize(), label.getFont().getStyle())));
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
        type.setForeground(colors.accent);
        title.setForeground(colors.text);
        about.setForeground(colors.text);
        description.setForeground(colors.text);
        for (CustomLabel label : new CustomLabel[]{source, creator, stats, tags, status})
            label.setForeground(colors.secondary);
    }

    // 保留原始位图，在最终尺寸一次裁切和抗锯齿绘制，不预先烘焙阴影。
    private final class Artwork extends CustomPanel {
        private BufferedImage image;
        private boolean round, wide;
        private Runnable open;

        Artwork() {
            setAlignmentX(LEFT_ALIGNMENT);
            setCursor(Cursor.getPredefinedCursor(Cursor.HAND_CURSOR));
            addMouseListener(new MouseAdapter() {
                @Override
                public void mouseClicked(MouseEvent event) {
                    if (open != null && details != null && event.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(event))
                        open.run();
                }
            });
        }

        void setImage(BufferedImage image, boolean round, boolean wide) {
            this.image = image;
            this.round = round;
            this.wide = wide;
            updateSize();
        }

        void updateSize() {
            int height = wide ? textWidth * 9 / 16 : round ? textWidth * 4 / 5 : textWidth;
            setPreferredSize(new Dimension(textWidth, height + scale(10)));
            setMaximumSize(getPreferredSize());
            setMinimumSize(getPreferredSize());
        }

        @Override
        public void paintComponent(Graphics graphics) {
            int h = getHeight() - scale(10), w = round ? h : getWidth();
            if (w <= 0 || h <= 0) return;
            int x = (getWidth() - w) / 2, y = scale(10), arc = round ? w : scale(20);
            Graphics2D g = (Graphics2D) graphics.create();
            try {
                g.setRenderingHint(RenderingHints.KEY_ANTIALIASING, RenderingHints.VALUE_ANTIALIAS_ON);
                if (image == null) g.setColor(ThemeManager.colors().hover);
                else {
                    double k = Math.max(w / (double) image.getWidth(), h / (double) image.getHeight());
                    double iw = image.getWidth() * k, ih = image.getHeight() * k;
                    g.setRenderingHint(RenderingHints.KEY_INTERPOLATION, RenderingHints.VALUE_INTERPOLATION_BICUBIC);
                    g.setPaint(new TexturePaint(image, new Rectangle2D.Double(x + (w - iw) / 2, y + (h - ih) / 2, iw, ih)));
                }
                g.fillRoundRect(x, y, w, h, arc, arc);
            } finally {
                g.dispose();
            }
        }
    }
}
