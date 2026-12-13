package net.doge.ui.playback.video;

import net.doge.ui.playback.MediaDetailsDialog;
import net.doge.ui.theme.ThemeIcon;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.button.DialogButton;
import net.doge.ui.widget.panel.CustomPanel;

import javax.swing.*;
import java.awt.*;
import java.awt.datatransfer.StringSelection;
import java.util.ArrayList;
import java.util.List;
import java.util.function.Supplier;

import static net.doge.i18n.I18n.getText;

// 诊断窗口只读取当前播放会话的快照，复制时使用屏幕上同一批参数。
final class VideoDetailsDialog extends MediaDetailsDialog<VideoDialog> {
    private final List<Parameter> fields = new ArrayList<>();
    private final Timer refresh = new Timer(900, e -> refresh());
    private final StringBuilder summary = new StringBuilder();

    VideoDetailsDialog(VideoDialog owner, String name) {
        super(owner, "video.diagnostics");
        prepare();
        title(name);
        DialogButton copy = new DialogButton(getText("video.copy"), null);
        copy.setThemedIcon(ThemeIcon.load("action.copy", 16));
        copy.addActionListener(e -> Toolkit.getDefaultToolkit().getSystemClipboard()
                .setContents(new StringSelection(summary.toString()), null));
        CustomPanel footer = new CustomPanel(new FlowLayout(FlowLayout.TRAILING, 0, 0));
        footer.setBorder(new HDEmptyBorder(8, 20, 12, 20));
        footer.add(copy);
        globalPanel.add(footer, BorderLayout.SOUTH);
    }

    Parameter value(String key, Supplier<String> reader) {
        Parameter parameter = new Parameter(key, reader);
        fields.add(parameter);
        return parameter;
    }

    void group(String key, Parameter... parameters) {
        card(key, parameters);
    }

    void showDialog() {
        refresh();
        refresh.start();
        showDetails();
    }

    private void refresh() {
        summary.setLength(0);
        for (Parameter field : fields) {
            String text = field.reader.get();
            if (text == null || text.isEmpty()) text = getText("common.unknown");
            field.display(text);
            summary.append(getText(field.key)).append("  ").append(text).append('\n');
        }
    }

    @Override
    public void dispose() {
        refresh.stop();
        super.dispose();
    }

    static final class Parameter extends Row {
        final Supplier<String> reader;

        Parameter(String key, Supplier<String> reader) {
            super(key);
            this.reader = reader;
        }
    }
}
