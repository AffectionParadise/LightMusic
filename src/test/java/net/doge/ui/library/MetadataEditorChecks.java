package net.doge.ui.library;

import net.doge.catalog.model.MediaInfo;
import net.doge.library.metadata.MetadataField;
import net.doge.ui.UIPreProcessor;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.LinkedHashMap;
import java.util.Map;

// 在离屏表单中核对全部标签映射、切页、移除封面和写入期间的禁用状态。
public final class MetadataEditorChecks {
    public static void main(String[] args) throws Exception {
        UIPreProcessor.process();
        SwingUtilities.invokeAndWait(() -> {
            MediaInfo info = new MediaInfo();
            for (MetadataField field : MetadataField.values()) field.write(info, field.name() + " & <test>");
            info.setLyrics("line 1\nline 2");
            info.setAlbumImage(new BufferedImage(10, 10, BufferedImage.TYPE_INT_RGB));
            Map<String, String> properties = new LinkedHashMap<>();
            properties.put("size", "4.2 MB");
            properties.put("duration", "03:55");
            properties.put("path", "C:/music/<a>&b/track.wav");
            MetadataEditor editor = new MetadataEditor(info, new ImageIcon(info.getAlbumImage()), properties);
            editor.setSize(800, 500);
            for (int tab = 0; tab < 4; tab++) {
                editor.tabs.setSelectedIndex(tab);
                layout(editor);
                BufferedImage image = new BufferedImage(800, 500, BufferedImage.TYPE_INT_RGB);
                Graphics g = image.getGraphics();
                editor.paint(g);
                g.dispose();
                if (!info.equals(editor.snapshot())) throw new AssertionError("Tab " + tab);
            }
            editor.setBusy(true);
            if (editor.browse.isEnabled() || editor.remove.isEnabled()) throw new AssertionError("busy");
            editor.setBusy(false);
            editor.remove.doClick(0);
            if (editor.snapshot().getAlbumImage() != null || editor.remove.isEnabled()) throw new AssertionError("remove");
        });
    }

    private static void layout(Container parent) {
        parent.doLayout();
        for (Component child : parent.getComponents())
            if (child instanceof Container && child.isVisible()) layout((Container) child);
    }
}
