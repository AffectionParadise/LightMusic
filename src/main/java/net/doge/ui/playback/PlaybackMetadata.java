package net.doge.ui.playback;

import com.ibm.icu.text.BreakIterator;
import net.doge.ui.typography.Fonts;
import net.doge.ui.typography.SwingText;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.util.core.text.StringUtil;

import javax.swing.*;
import java.awt.*;
import java.util.Locale;

import static net.doge.infra.image.ScaleUtil.scale;

// 标题最多两行，艺术家和专辑共享次行并保留各自的点击区域。
public final class PlaybackMetadata extends CustomPanel {
    private final CustomLabel title, artist, album, separator = new CustomLabel("·");
    private String name = "", performer = "", record = "";
    private int measured = -1, titleHeight, detailHeight;

    public PlaybackMetadata(CustomLabel title, CustomLabel artist, CustomLabel album) {
        super(null);
        this.title = title;
        this.artist = artist;
        this.album = album;
        for (CustomLabel label : new CustomLabel[]{title, artist, separator, album}) {
            label.setHorizontalAlignment(label == separator ? SwingConstants.CENTER : SwingConstants.LEADING);
            label.setAlignmentX(LEFT_ALIGNMENT);
            add(label);
        }
    }

    public void update(String name, String performer, String record) {
        this.name = clean(name);
        this.performer = clean(performer);
        this.record = clean(record);
        measured = -1;
        revalidate();
        repaint();
    }

    private String clean(String text) {
        return text == null ? "" : StringUtil.shortenBlank(text).trim();
    }

    // 按实际字宽和字素簇断行，省略号也计入末行宽度。
    static String fit(String text, FontMetrics metrics, int width, int lines) {
        if (width <= 0 || text.isEmpty()) return "";
        if (metrics.stringWidth(text) <= width) return text;
        BreakIterator it = BreakIterator.getCharacterInstance(Locale.ROOT);
        it.setText(text);
        String suffix = lines == 1 ? "..." : "";
        int available = width - metrics.stringWidth(suffix);
        int last = 0, space = -1;
        for (int i = it.next(); i != BreakIterator.DONE; i = it.next()) {
            if (metrics.stringWidth(text.substring(0, i)) > available) break;
            last = i;
            if (Character.isWhitespace(text.codePointBefore(i))) space = i;
        }
        if (lines == 1 || last == 0) return text.substring(0, last).trim() + "...";
        int end = space > last * .65 ? space : last;
        return text.substring(0, end).trim() + "\n" + fit(text.substring(end).trim(), metrics, width, lines - 1);
    }

    private void display(CustomLabel label, String text, int width, int lines) {
        label.setVisible(!text.isEmpty());
        label.getAccessibleContext().setAccessibleName(text);
        String visible = fit(text, label.getFontMetrics(label.getFont()), Math.max(1, width - scale(6)), lines);
        label.setText(SwingText.renderFontFallback(visible, false, true));
    }

    int reservedHeight() {
        Font heading = Fonts.NORMAL.deriveFont(Font.BOLD, (float) scale(24));
        Font detail = Fonts.NORMAL.deriveFont((float) scale(16));
        return 2 * title.getFontMetrics(heading).getHeight() + artist.getFontMetrics(detail).getHeight() + scale(5);
    }

    // 一次测量同时决定点击区、文字截断和父容器需要的高度。
    int heightFor(int width) {
        if (measured == width) return titleHeight + detailHeight;
        measured = width;
        title.setFont(Fonts.NORMAL.deriveFont(Font.BOLD, (float) scale(width < scale(350) ? 22 : 24)));
        artist.setFont(Fonts.NORMAL.deriveFont((float) scale(16)));
        album.setFont(Fonts.NORMAL.deriveFont((float) scale(14)));
        separator.setFont(Fonts.NORMAL);
        separator.setForeground(album.getForeground());
        display(title, name, width, 2);
        boolean both = !performer.isEmpty() && !record.isEmpty();
        separator.setVisible(both);
        int gap = both ? scale(20) : 0;
        int left = performer.isEmpty() ? 0 : artist.getFontMetrics(artist.getFont()).stringWidth(performer) + scale(8);
        int right = record.isEmpty() ? 0 : album.getFontMetrics(album.getFont()).stringWidth(record) + scale(8);
        int available = Math.max(0, width - gap);
        left = Math.min(left, Math.max(available - right, Math.round(available * .58f)));
        right = Math.min(right, available - left);
        display(artist, performer, left, 1);
        display(album, record, right, 1);
        titleHeight = name.isEmpty() ? 0 : title.getPreferredSize().height;
        int line = left + right == 0 ? 0 : Math.max(artist.getPreferredSize().height, album.getPreferredSize().height);
        detailHeight = line == 0 ? 0 : line + scale(5);
        int y = titleHeight + scale(5);
        title.setBounds(0, 0, width, titleHeight);
        artist.setBounds(0, y, left, line);
        separator.setBounds(left, y, gap, line);
        album.setBounds(left + gap, y, right, line);
        return titleHeight + detailHeight;
    }

    @Override
    public void doLayout() {
        heightFor(getWidth());
    }
}
