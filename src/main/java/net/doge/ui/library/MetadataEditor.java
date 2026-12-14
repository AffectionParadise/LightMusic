package net.doge.ui.library;

import net.doge.catalog.model.MediaInfo;
import net.doge.infra.image.ScaleUtil;
import net.doge.library.metadata.MetadataField;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.typography.Fonts;
import net.doge.ui.typography.SwingText;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.button.DialogButton;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.ui.widget.panel.RoundedCard;
import net.doge.ui.widget.panel.SegmentedControl;
import net.doge.ui.widget.scrollpane.CustomScrollPane;
import net.doge.ui.widget.textarea.CustomTextArea;
import net.doge.ui.widget.textfield.CustomTextField;

import javax.swing.*;
import javax.swing.text.JTextComponent;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.EnumMap;
import java.util.Map;

import static net.doge.i18n.I18n.getText;
import static net.doge.library.metadata.MetadataField.*;

// 封面与文件摘要固定在左侧，各组保留各自的输入状态与滚动位置。
final class MetadataEditor extends CustomPanel {
    final DialogButton browse = new DialogButton(getText("theme.browseImage"), null);
    final DialogButton remove = new DialogButton(getText("action.remove"), ThemeManager.target().text);
    final SegmentedControl tabs = new SegmentedControl(getText("metadata.basic"), getText("metadata.credits"),
            getText("metadata.words"), getText("metadata.file"));
    private final CustomLabel cover = new CustomLabel();
    private final EnumMap<MetadataField, JTextComponent> fields = new EnumMap<>(MetadataField.class);
    private final CardLayout layout = new CardLayout();
    private final CustomPanel pages = new CustomPanel(layout);
    private BufferedImage image;
    private Runnable changed = () -> {};

    // 文本与封面共用一次变更通知，撤回原值时保存按钮同步禁用。
    void onChange(Runnable listener) {
        changed = listener;
        var observer = new javax.swing.event.DocumentListener() {
            public void insertUpdate(javax.swing.event.DocumentEvent e) { changed.run(); }
            public void removeUpdate(javax.swing.event.DocumentEvent e) { changed.run(); }
            public void changedUpdate(javax.swing.event.DocumentEvent e) { changed.run(); }
        };
        fields.values().forEach(input -> input.getDocument().addDocumentListener(observer));
    }

    boolean modified(MediaInfo original) {
        if (image != original.getAlbumImage()) return true;
        for (var entry : fields.entrySet())
            if (!entry.getKey().read(original).equals(entry.getValue().getText())) return true;
        return false;
    }

    MetadataEditor(MediaInfo info, Icon preview, Map<String, String> fileInfo) {
        super(new BorderLayout(ScaleUtil.scale(14), 0));
        setBorder(new HDEmptyBorder(6, 18, 2, 18));
        RoundedCard summary = new RoundedCard(.10f, true, new BorderLayout());
        summary.setBorder(new HDEmptyBorder(16, 12, 16, 12));
        summary.setPreferredSize(new Dimension(ScaleUtil.scale(218), 0));
        CustomPanel stack = new CustomPanel(new GridBagLayout());
        cover.setHorizontalAlignment(SwingConstants.CENTER);
        cover.setPreferredSize(new Dimension(ScaleUtil.scale(182), ScaleUtil.scale(182)));
        cover.getAccessibleContext().setAccessibleName(getText("metadata.cover"));
        setCover(info.getAlbumImage(), preview);
        remove.addActionListener(event -> setCover(null, null));
        GridBagConstraints pos = new GridBagConstraints();
        pos.gridx = 0;
        pos.fill = GridBagConstraints.HORIZONTAL;
        pos.insets = new Insets(0, 0, ScaleUtil.scale(8), 0);
        stack.add(cover, pos);
        stack.add(browse, pos);
        stack.add(remove, pos);
        CustomLabel duration = new CustomLabel(fileInfo.get("size") + "  ·  " + fileInfo.get("duration"));
        duration.setFont(Fonts.NORMAL_TINY);
        duration.setForeground(ThemeManager.target().secondary);
        duration.setHorizontalAlignment(SwingConstants.CENTER);
        stack.add(duration, pos);
        summary.add(stack, BorderLayout.NORTH);
        add(summary, BorderLayout.WEST);

        CustomPanel right = new CustomPanel(new BorderLayout(0, ScaleUtil.scale(10)));
        right.add(tabs, BorderLayout.NORTH);
        right.add(pages, BorderLayout.CENTER);
        add(right, BorderLayout.CENTER);
        CustomPanel basic = form();
        field(basic, TITLE, "title", 1);
        field(basic, ARTIST, "artist", 1);
        field(basic, ALBUM, "album", 1);
        field(basic, VERSION, "version", 1);
        field(basic, GENRE, "genre", 1);
        field(basic, YEAR, "year", 1);
        field(basic, RATING, "rating", 1);
        field(basic, BPM, "bpm", 1);
        field(basic, KEY, "key", 1);
        CustomPanel credits = form();
        field(credits, LYRICIST, "lyricist", 1);
        field(credits, RECORD_LABEL, "recordLabel", 1);
        field(credits, COPYRIGHT, "copyright", 1);
        field(credits, LANGUAGE, "language", 1);
        field(credits, COUNTRY, "country", 1);
        field(credits, MOOD, "mood", 1);
        field(credits, OCCASION, "occasion", 1);
        CustomPanel words = form();
        field(words, LYRICS, "lyrics", 10);
        field(words, COMMENT, "comment", 4);
        CustomPanel file = form();
        fileInfo.forEach((key, value) -> {
            CustomLabel label = new CustomLabel(SwingText.renderFontFallback(
                    SwingText.wrapLineByWidth(value, ScaleUtil.scale(280))));
            label.setHorizontalAlignment(SwingConstants.LEADING);
            row(file, key, label);
        });
        tabs.addChangeListener(event -> layout.show(pages, Integer.toString(tabs.getSelectedIndex())));
        fields.forEach((field, input) -> {
            input.setText(field.read(info));
            input.setCaretPosition(0);
        });
    }

    // 按内容高度排版，短字段不随歌词文本框一起拉高。
    private CustomPanel form() {
        CustomPanel rows = new CustomPanel(new GridBagLayout());
        RoundedCard card = new RoundedCard(.10f, true, new BorderLayout());
        card.setBorder(new HDEmptyBorder(10, 16, 10, 12));
        CustomScrollPane scroll = new CustomScrollPane(rows);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        card.add(scroll, BorderLayout.CENTER);
        pages.add(card, Integer.toString(pages.getComponentCount()));
        return rows;
    }

    private void field(CustomPanel form, MetadataField field, String key, int lines) {
        JTextComponent text = lines > 1 ? new CustomTextArea(lines, 12) : new CustomTextField(12);
        if (text instanceof JTextField) ((JTextField) text).setHorizontalAlignment(SwingConstants.LEADING);
        text.getAccessibleContext().setAccessibleName(getText("metadata." + key));
        fields.put(field, text);
        row(form, key, lines > 1 ? new CustomScrollPane(text) : text);
    }

    private void row(CustomPanel form, String key, JComponent value) {
        GridBagConstraints pos = new GridBagConstraints();
        pos.gridy = form.getComponentCount() / 2;
        pos.gridx = 0;
        pos.anchor = GridBagConstraints.LINE_START;
        int gap = ScaleUtil.scale(5);
        pos.insets = new Insets(gap, 0, gap, 2 * gap);
        CustomLabel name = new CustomLabel(getText("metadata." + key));
        if (value instanceof JScrollPane) pos.anchor = GridBagConstraints.FIRST_LINE_START;
        name.setForeground(ThemeManager.target().secondary);
        form.add(name, pos);
        pos.gridx = 1;
        pos.weightx = 1;
        pos.fill = GridBagConstraints.HORIZONTAL;
        form.add(value, pos);
    }

    void setCover(BufferedImage image, Icon preview) {
        this.image = image;
        cover.setIcon(preview);
        cover.setText(image == null ? getText("metadata.noCover") : "");
        remove.setEnabled(image != null);
        changed.run();
    }

    void setBusy(boolean busy) {
        browse.setEnabled(!busy);
        remove.setEnabled(!busy && image != null);
        fields.values().forEach(text -> text.setEditable(!busy));
    }

    // 在事件线程冻结编辑内容，文件写入任务不接触 Swing 组件。
    MediaInfo snapshot() {
        MediaInfo info = new MediaInfo();
        fields.forEach((field, input) -> field.write(info, input.getText()));
        info.setAlbumImage(image);
        return info;
    }

    void focusBpm() {
        tabs.setSelectedIndex(0);
        fields.get(BPM).requestFocus();
    }
}
