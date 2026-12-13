package net.doge.ui.playback;

import net.doge.infra.image.ScaleUtil;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.typography.Fonts;
import net.doge.ui.typography.SwingText;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.box.CustomBox;
import net.doge.ui.widget.dialog.base.AbstractTitledDialog;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.ui.widget.panel.RoundedCard;
import net.doge.ui.widget.scrollpane.CustomScrollPane;
import net.doge.util.core.text.StringUtil;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntConsumer;

import static net.doge.i18n.I18n.getText;

// 音视频详情共用标题、分组卡片、参数列、滚动区及关闭快捷键。
public abstract class MediaDetailsDialog<W extends Window> extends AbstractTitledDialog<W> {
    private final List<IntConsumer> groups = new ArrayList<>();
    private final DetailLabel track = new DetailLabel(SwingConstants.LEADING);
    private final CustomBox content = new CustomBox(BoxLayout.Y_AXIS) {
        // 资料区只允许纵向滚动，媒体名和参数的原始宽度不能撑开整个视图。
        @Override
        public Dimension getPreferredSize() {
            Dimension size = super.getPreferredSize();
            if (getParent() instanceof JViewport && getParent().getWidth() > 0)
                size.width = getParent().getWidth();
            return size;
        }
    };

    protected MediaDetailsDialog(W owner, String title) {
        super(owner, getText(title));
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
    }

    protected final void prepare() {
        Rectangle screen = f.getGraphicsConfiguration().getBounds();
        setSize(Math.min(ScaleUtil.scale(620), screen.width - ScaleUtil.scale(32)),
                Math.min(ScaleUtil.scale(740), screen.height - ScaleUtil.scale(60)));
        initTitleBar();
        getRootPane().registerKeyboardAction(event -> close(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        content.setBorder(new HDEmptyBorder(8, 20, 12, 16));
        track.setFont(Fonts.NORMAL_TITLE2);
        track.setAlignmentX(Component.LEFT_ALIGNMENT);
        track.setBorder(new HDEmptyBorder(1, 0, 12, 0));
        content.add(track);
        CustomScrollPane scroll = new CustomScrollPane(content) {
            // 先按可见宽度计算行数再测量滚动区，预留滚动条位置以免临界高度反复折行。
            @Override
            public void doLayout() {
                Insets padding = content.getInsets();
                int width = getWidth() - getThickness() - padding.left - padding.right;
                if (width > 0) {
                    track.fitWidth(width);
                    for (IntConsumer group : groups) group.accept(width);
                }
                super.doLayout();
            }
        };
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        globalPanel.add(scroll, BorderLayout.CENTER);
    }

    protected final void title(String name) {
        track.display(StringUtil.shorten(name, 68));
    }

    protected final void showDetails() {
        setLocationRelativeTo(f);
        updateBgImg();
        trackVisibility(true);
        setVisible(true);
    }

    protected final void card(String key, Row... rows) {
        RoundedCard card = new RoundedCard(.10f, true, new BorderLayout(0, ScaleUtil.scale(8)));
        card.setBorder(new HDEmptyBorder(12, 15, 12, 15));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        DetailLabel heading = new DetailLabel(SwingConstants.LEADING);
        heading.setFont(Fonts.NORMAL_TITLE2);
        heading.display(getText(key));
        card.add(heading, BorderLayout.NORTH);
        CustomBox values = CustomBox.createVerticalBox();
        for (Row field : rows) values.add(field.line);
        groups.add(width -> {
            Insets padding = card.getInsets();
            int innerWidth = width - padding.left - padding.right;
            heading.fitWidth(innerWidth);
            for (Row field : rows) field.fitWidth(innerWidth);
        });
        card.add(values, BorderLayout.CENTER);
        content.add(card);
        content.add(CustomBox.createVerticalStrut(ScaleUtil.scale(10)));
    }

    public static class Row {
        private static final int GAP = ScaleUtil.scale(12);
        public final String key;
        private final CustomPanel line = new CustomPanel(new BorderLayout(GAP, 0));
        private final CustomLabel name;
        private final DetailLabel value = new DetailLabel(SwingConstants.TRAILING);
        private boolean stacked;

        public Row(String key) {
            this.key = key;
            name = new CustomLabel(getText(key));
            name.setHorizontalAlignment(SwingConstants.LEADING);
            name.setVerticalAlignment(SwingConstants.TOP);
            name.setForeground(ThemeManager.target().text);
            line.setBorder(new HDEmptyBorder(2, 0, 2, 0));
            line.add(name, BorderLayout.LINE_START);
            line.add(value, BorderLayout.CENTER);
            display(null);
        }

        // 每行独立分配空间，长字段名不会压缩同一张卡片内其他参数的显示宽度。
        private void fitWidth(int width) {
            int available = width - name.getPreferredSize().width - GAP;
            boolean below = available < ScaleUtil.scale(112);
            if (below != stacked) {
                stacked = below;
                line.remove(name);
                line.add(name, stacked ? BorderLayout.NORTH : BorderLayout.LINE_START);
                value.setHorizontalAlignment(stacked ? SwingConstants.LEADING : SwingConstants.TRAILING);
            }
            value.fitWidth(stacked ? width : available);
        }

        public final void display(String text) {
            value.display(StringUtil.isEmpty(text) ? getText("common.unknown") : text);
        }
    }

    // 按布局分配的列宽重新断行，保留原文用于窗口缩放和刷新后的重新排版。
    private static final class DetailLabel extends CustomLabel {
        private String original;
        private int lineWidth;

        DetailLabel(int alignment) {
            setHorizontalAlignment(alignment);
            setVerticalAlignment(SwingConstants.TOP);
            setForeground(ThemeManager.target().text);
            addPropertyChangeListener("font", event -> wrap());
        }

        void display(String text) {
            if (text == null) text = "";
            if (text.equals(original)) return;
            original = text;
            wrap();
        }

        void fitWidth(int width) {
            if (width <= 0 || width == lineWidth) return;
            lineWidth = width;
            wrap();
        }

        private void wrap() {
            if (original == null || getFont() == null) return;
            String lines = lineWidth == 0 ? original : SwingText.wrapLineByWidth(original,
                    Math.max(1, lineWidth - ScaleUtil.scale(5)), getFont().getSize(), getFont().getStyle());
            String html = SwingText.renderFontFallback(lines, false, true);
            if (!html.equals(getText())) setText(html);
        }
    }
}
