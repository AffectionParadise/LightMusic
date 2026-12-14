package net.doge.ui;

import net.doge.ui.widget.list.ListLayoutMetrics;
import net.doge.ui.widget.scrollpane.CustomScrollPane;

import com.alibaba.fastjson2.JSONObject;
import net.doge.infra.image.ImageConstants;
import net.doge.catalog.model.NetArtistInfo;
import net.doge.catalog.model.NetPlaylistInfo;
import net.doge.sdk.util.SdkUtil;
import net.doge.ui.theme.ThemeColors;
import net.doge.ui.theme.ThemeIcon;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.shell.navigation.ChangePaneButton;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.menu.CustomMenuItem;
import net.doge.ui.widget.textfield.CustomTextField;
import net.doge.ui.widget.checkbox.CustomCheckBox;
import net.doge.ui.widget.button.DialogButton;
import net.doge.ui.widget.dialog.base.AbstractShadowDialog;
import net.doge.ui.widget.list.CustomList;
import net.doge.ui.widget.list.ListAction;
import net.doge.ui.catalog.renderer.ItemRecommendListRenderer;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.Collections;

import static net.doge.infra.image.ScaleUtil.scale;

// 离屏验证缩略图取样、封面交互、悬停时换肤和透明窗口的局部重绘。
public final class ResourceViewChecks {
    public static void main(String[] args) throws Exception {
        UIPreProcessor.process();
        SwingUtilities.invokeAndWait(() -> {
            checkSampling();
            checkGridStability();
            checkCard(false);
            checkCard(true);
            checkCoverOnly();
            checkHoverTheme();
            if (!GraphicsEnvironment.isHeadless() && GraphicsEnvironment.getLocalGraphicsEnvironment()
                    .getDefaultScreenDevice().isWindowTranslucencySupported(GraphicsDevice.WindowTranslucency.PERPIXEL_TRANSLUCENT))
                checkDialog();
        });
    }

    private static void require(boolean ok, String message) {
        if (!ok) throw new AssertionError(message);
    }

    private static BufferedImage solid(int w, int h, Color color) {
        BufferedImage image = new BufferedImage(w, h, BufferedImage.TYPE_INT_ARGB);
        Graphics2D g = image.createGraphics();
        g.setColor(color);
        g.fillRect(0, 0, w, h);
        g.dispose();
        return image;
    }

    // 缩略图保持矩形，成品尺寸足够悬停放大，小图不会被提前插值。
    // 反复排版跨过自动滚动条的临界高度，列宽、卡片高度和滚动条状态应当收敛。
    private static void checkGridStability() {
        DefaultListModel<Object> items = new DefaultListModel<>();
        for (int i = 0; i < 12; i++) items.addElement(new NetPlaylistInfo());
        CustomList<Object> grid = new CustomList<>(items);
        grid.setCellRenderer(new ItemRecommendListRenderer());
        grid.setHorizontalCardLayout();
        CustomScrollPane pane = new CustomScrollPane(grid);
        for (int width : new int[]{scale(448), scale(576), scale(710)}) {
            Dimension cell = ListLayoutMetrics.COVER.measure(width, false);
            int rows = (items.size() - 1) / (width / cell.width) + 1;
            for (int height = rows * cell.height - scale(26); height <= rows * cell.height + scale(4); height += 2) {
                pane.setSize(width, height);
                int stable = -1;
                for (int i = 0; i < 9; i++) {
                    pane.doLayout();
                    pane.getViewport().doLayout();
                    if (i >= 5) require(stable == grid.getWidth(), "Grid oscillation " + width + "x" + height);
                    stable = grid.getWidth();
                }
            }
        }
    }

    private static void checkSampling() {
        JSONObject item = new JSONObject();
        item.put("cover_url_small", "small");
        item.put("cover_url_big", "large");
        require("large".equals(SdkUtil.qqPlaylistCover(item)), "Large cover URL");
        item.clear();
        JSONObject cover = new JSONObject();
        item.put("cover", cover);
        cover.put("small_url", "small");
        require("small".equals(SdkUtil.qqPlaylistCover(item)), "Small fallback URL");
        cover.put("big_url", "large");
        require("large".equals(SdkUtil.qqPlaylistCover(item)), "Large nested cover URL");
        int n = ImageConstants.MV_COVER_WIDTH * 2;
        BufferedImage source = solid(n * 2, n, Color.RED);
        Graphics2D g = source.createGraphics();
        g.setColor(Color.BLUE);
        g.fillRect(n / 2, 0, n, n);
        g.dispose();
        BufferedImage square = SdkUtil.listCover(source, false);
        require(square.getWidth() >= scale(192) && square.getWidth() == square.getHeight(), "Square resolution");
        require(square.getRGB(0, 0) == Color.BLUE.getRGB(), "Centered, unmasked square");
        BufferedImage wide = SdkUtil.listCover(source, true);
        require(wide.getWidth() >= scale(266) && Math.abs(wide.getWidth() * 9 / 16 - wide.getHeight()) <= 1, "Video resolution");
        BufferedImage small = solid(40, 40, Color.RED);
        require(SdkUtil.listCover(small, false) == small, "No thumbnail upscaling");
    }

    // 用不同颜色模拟小缩略图和原图，检查按钮完整落在可见封面内。
    private static void checkCard(boolean round) {
        BufferedImage tiny = solid(40, 40, Color.GREEN);
        BufferedImage full = solid(scale(240), scale(240), Color.WHITE);
        NetArtistInfo artist = new NetArtistInfo();
        artist.setCoverImgThumb(tiny);
        artist.setCoverImg(full);
        NetPlaylistInfo playlist = new NetPlaylistInfo();
        playlist.setCoverImgThumb(tiny);
        playlist.setCoverImg(full);
        Object item = round ? artist : playlist;
        DefaultListModel<Object> model = new DefaultListModel<>();
        model.addElement(item);
        Point pointer = new Point();
        CustomList<Object> list = new CustomList<Object>(model) {
            @Override
            public float hover(int index) {
                return 1;
            }

            @Override
            public Point pointer(int index) {
                return pointer;
            }
        };
        list.on(ListAction.FAVORITE, () -> {
        });
        list.on(ListAction.PLAY, () -> {
        });
        ItemRecommendListRenderer view = new ItemRecommendListRenderer();
        list.setCellRenderer(view);
        int width = scale(200), height = scale(274);
        list.setFixedCellWidth(width);
        list.setFixedCellHeight(height);
        int size = Math.min(width - scale(16), scale(184));
        int cx = width / 2, cy = scale(8) + size / 2;
        for (ListAction action : new ListAction[]{ListAction.PLAY, ListAction.FAVORITE}) {
            Rectangle button = null;
            for (int y = 0; y < height; y += 2) {
                for (int x = cx; x < width; x += 2) {
                    pointer.setLocation(x, y);
                    if (view.actionAt(list, 0, item, pointer) != action) continue;
                    if (button == null) button = new Rectangle(pointer);
                    else button.add(pointer);
                }
            }
            require(button != null && button.width >= scale(28), "Button " + action);
            pointer.setLocation(button.getCenterX(), button.getCenterY());
            if (round) require(pointer.distance(cx, cy) + button.width / 2.0 <= size / 2.0, "Circle containment");
            view.getListCellRendererComponent(list, item, 0, false, false);
            view.setSize(width, height);
            BufferedImage result = solid(width, height, Color.BLACK);
            Graphics2D g = result.createGraphics();
            view.paint(g);
            g.dispose();
            Color center = new Color(result.getRGB(cx, cy));
            require(center.getRed() > 195 && center.getRed() < 230, "Full image and hover shade");
            int radius = button.width / 2 - 2;
            for (int step = 0; step < 8; step++) {
                double angle = Math.PI * step / 4;
                int x = pointer.x + (int) (radius * Math.cos(angle));
                int y = pointer.y + (int) (radius * Math.sin(angle));
                require(new Color(result.getRGB(x, y)).getRed() < 65, "Incomplete button mask");
            }
        }
    }

    // 鼠标进入、切换主题、鼠标离开，不能恢复旧主题的文字或悬停图标。
    // 收起歌曲卡片时只保留封面，展开时恢复最新曲目。
    private static void checkCoverOnly() {
        ChangePaneButton card = new ChangePaneButton();
        card.setBorder(BorderFactory.createEmptyBorder(3, 4, 3, 4));
        card.setIcon(new ImageIcon(solid(42, 42, Color.BLUE)));
        card.setTrackText("Title", "Artist", "");
        card.setCoverOnly(true);
        card.setTrackText("New title", "Artist", "Loading");
        require(card.getPreferredSize().width == 50 && card.getMinimumSize().width == 50, "Cover width");
        for (Component child : card.getComponents()) require(!child.isVisible(), "Compact card text");
        require(card.getAccessibleContext().getAccessibleName().contains("New title"), "Track name");
        card.setCoverOnly(false);
        require(card.getPreferredSize().width > 50, "Expanded card width");
        for (Component child : card.getComponents()) require(child.isVisible(), "Expanded card text");
    }

    private static void checkHoverTheme() {
        CustomLabel detail = new CustomLabel("detail");
        detail.setForeground(ThemeManager.target().secondary);
        CustomList<String> list = new CustomList<>();
        CustomMenuItem item = new CustomMenuItem("item");
        CustomCheckBox check = new CustomCheckBox("check");
        CustomTextField field = new CustomTextField(8);
        field.setText("track");
        DialogButton button = new DialogButton("搜索关键词", Color.RED, true);
        button.setSize(140, 40);
        ThemeIcon icon = new ThemeIcon(solid(4, 4, Color.WHITE));
        button.setIcon(icon);
        button.setRolloverIcon(icon);
        ThemeColors light = new ThemeColors(Color.WHITE, true, Collections.emptyMap());
        button.dispatchEvent(new MouseEvent(button, MouseEvent.MOUSE_ENTERED, 0, 0, 3, 5, 0, false));
        UiAppearance.applyTheme(light);
        require(detail.getForeground().equals(light.secondary), "Detached secondary text");
        for (JComponent widget : new JComponent[]{list, item, check, field})
            require(widget.getForeground().equals(light.text), "Detached " + widget.getClass().getSimpleName());
        require(list.getSelectionBackground().equals(light.selection), "Detached list selection");
        button.dispatchEvent(new MouseEvent(button, MouseEvent.MOUSE_EXITED, 0, 0, -1, 5, 0, false));
        button.setHighlightBg(false);
        require(button.getForeground().equals(light.text), "Detached button restored old color");
        require(((ThemeIcon) button.getRolloverIcon()).getImage() == icon.tint(light.hoverAccent).getImage(), "Hover tint");
    }

    // 在有旧像素的缓冲区模拟透明弹窗首帧和只重绘左侧阴影的脏区。
    private static void checkDialog() {
        AbstractShadowDialog<Window> dialog = new AbstractShadowDialog<>(null) {
        };
        try {
            JRootPane root = dialog.getRootPane();
            root.setSize(scale(300), scale(160));
            root.doLayout();
            BufferedImage image = solid(root.getWidth(), root.getHeight(), Color.BLACK);
            Graphics2D g = image.createGraphics();
            root.printAll(g);
            int y = root.getHeight() / 2, x = scale(7);
            int shadow = image.getRGB(x, y);
            require((shadow >>> 24) > 0 && (shadow >>> 24) < 255, "Shadow opacity");
            g.setClip(0, 0, scale(10), root.getHeight());
            root.printAll(g);
            g.dispose();
            require(image.getRGB(0, 0) == 0 && image.getRGB(x, y) == shadow, "Transparent repaint");
        } finally {
            dialog.dispose();
        }
    }
}
