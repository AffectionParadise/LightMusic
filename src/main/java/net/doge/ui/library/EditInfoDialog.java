package net.doge.ui.library;

import net.doge.app.GlobalExecutors;
import net.doge.catalog.model.MediaInfo;
import net.doge.i18n.I18n;
import net.doge.infra.image.ImageFiles;
import net.doge.ui.widget.label.PreviewIcon;
import net.doge.infra.image.ScaleUtil;
import net.doge.infra.io.FileUtil;
import net.doge.infra.log.LogUtil;
import net.doge.catalog.model.ArtworkUpdates;
import net.doge.library.metadata.MediaUtil;
import net.doge.library.model.AudioFile;
import net.doge.platform.Format;
import net.doge.platform.chooser.PathChooser;
import net.doge.ui.shell.MainFrame;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.button.DialogButton;
import net.doge.ui.widget.dialog.base.AbstractTitledDialog;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.util.core.text.StringUtil;
import net.doge.util.core.time.TimeUtil;
import net.doge.util.media.DurationUtil;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.LinkedHashMap;
import java.util.Map;

// 读写标签和处理原图均在后台进行，关闭窗口不会写入未保存的内容。
public class EditInfoDialog extends AbstractTitledDialog<MainFrame> {
    private final AudioFile file;
    private final DialogButton save = new DialogButton(I18n.getText("action.save"), null).role(DialogButton.Role.PRIMARY);
    private final DialogButton cancel = new DialogButton(I18n.getText("action.cancel"), ThemeManager.target().text);
    private final CustomLabel status = new CustomLabel(I18n.getText("common.loading"));
    private MetadataEditor editor;
    private MediaInfo original;
    private boolean saving;

    public EditInfoDialog(MainFrame owner, AudioFile file) {
        super(owner, I18n.getText("metadata.dialogTitle"));
        this.file = file;
    }

    public void showDialog() {
        Rectangle screen = f.getGraphicsConfiguration().getBounds();
        setSize(Math.min(ScaleUtil.scale(860), screen.width - ScaleUtil.scale(32)),
                Math.min(ScaleUtil.scale(650), screen.height - ScaleUtil.scale(60)));
        initTitleBar();
        setDefaultCloseOperation(WindowConstants.DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent event) {
                close();
            }
        });
        CustomPanel footer = new CustomPanel(new BorderLayout());
        footer.setBorder(new HDEmptyBorder(12, 20, 14, 18));
        CustomPanel buttons = new CustomPanel(new GridLayout(1, 2, ScaleUtil.scale(8), 0));
        buttons.add(cancel);
        buttons.add(save);
        footer.add(status, BorderLayout.CENTER);
        footer.add(buttons, BorderLayout.EAST);
        globalPanel.add(footer, BorderLayout.SOUTH);
        cancel.addActionListener(event -> close());
        save.addActionListener(event -> saveChanges());
        save.setEnabled(false);
        getRootPane().registerKeyboardAction(event -> close(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        getRootPane().registerKeyboardAction(event -> save.doClick(0),
                KeyStroke.getKeyStroke(KeyEvent.VK_S, Toolkit.getDefaultToolkit().getMenuShortcutKeyMaskEx()),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        setLocationRelativeTo(f);
        updateBgImg();
        trackVisibility(true);
        GlobalExecutors.requestExecutor.execute(this::readFile);
        setVisible(true);
    }

    // 文件属性与可编辑标签分开展示，读取失败时始终禁用保存。
    private void readFile() {
        try {
            Map<String, String> properties = new LinkedHashMap<>();
            properties.put("name", file.getName());
            properties.put("path", file.getAbsolutePath());
            properties.put("size", FileUtil.getUnitString(FileUtil.size(file)));
            properties.put("duration", DurationUtil.format(file.hasDuration() ? file.getDuration() : MediaUtil.getDuration(file)));
            properties.put("creationTime", TimeUtil.msToDatetime(FileUtil.getCreationTime(file)));
            properties.put("modificationTime", TimeUtil.msToDatetime(file.lastModified()));
            properties.put("accessTime", TimeUtil.msToDatetime(FileUtil.getAccessTime(file)));
            MediaInfo info = MediaUtil.readTags(file, true);
            if (info == null) {
                SwingUtilities.invokeLater(() -> message("common.loadFailed", true));
                return;
            }
            Icon preview = preview(info.getAlbumImage());
            SwingUtilities.invokeLater(() -> {
                if (!isDisplayable()) return;
                original = info;
                editor = new MetadataEditor(info, preview, properties);
                editor.browse.addActionListener(event -> chooseCover());
                globalPanel.add(editor, BorderLayout.CENTER);
                globalPanel.revalidate();
                globalPanel.repaint();
                editor.onChange(() -> save.setEnabled(!saving && editor.modified(original)));
                save.setEnabled(false);
                message(null, false);
            });
        } catch (RuntimeException failure) {
            LogUtil.error(failure);
            SwingUtilities.invokeLater(() -> message("common.loadFailed", true));
        }
    }

    // 预览只缩放副本，写入时使用用户选择的原始图片。
    private static Icon preview(BufferedImage image) {
        if (image == null) return null;
        int edge = ScaleUtil.scale(182);
        return PreviewIcon.fit(image, (double) edge / Math.max(image.getWidth(), image.getHeight()));
    }

    private void chooseCover() {
        File cover = PathChooser.openFile(this, I18n.getText("theme.chooseImage"), I18n.getText("theme.imageFiles"), Format.READ_IMAGE_TYPE_SUPPORTED);
        if (cover == null) return;
        busy(true);
        message("common.loading", false);
        GlobalExecutors.requestExecutor.execute(() -> {
            BufferedImage image = ImageFiles.read(cover);
            Icon preview = preview(image);
            SwingUtilities.invokeLater(() -> {
                if (!isDisplayable()) return;
                if (image != null) editor.setCover(image, preview);
                busy(false);
                message(image == null ? "theme.invalidImage" : null, image == null);
            });
        });
    }

    private void saveChanges() {
        if (saving || !save.isEnabled()) return;
        if (f.player.loadedAudioFile(file)) {
            message("metadata.fileInUse", true);
            return;
        }
        MediaInfo edited = editor.snapshot();
        if (!StringUtil.isEmpty(edited.getBpm()) && !StringUtil.isNumber(edited.getBpm())
                && !edited.getBpm().equals(original.getBpm())) {
            editor.focusBpm();
            message("metadata.invalidBpm", true);
            return;
        }
        Component focus = getFocusOwner();
        saving = true;
        busy(true);
        message("metadata.saving", false);
        GlobalExecutors.requestExecutor.execute(() -> {
            boolean saved = writeMetadata(edited);
            SwingUtilities.invokeLater(() -> {
                saving = false;
                if (saved) {
                    ArtworkUpdates.publish(file);
                    close();
                } else {
                    busy(false);
                    message("metadata.saveFailed", true);
                    if (focus == null || !focus.requestFocusInWindow()) save.requestFocusInWindow();
                }
            });
        });
    }

    // 写入失败时返回编辑界面，保留用户尚未保存的修改。
    private boolean writeMetadata(MediaInfo edited) {
        try {
            if (!MediaUtil.updateTags(file, original, edited)) return false;
            MediaUtil.fillAudioFileInfo(file);
            return true;
        } catch (RuntimeException failure) {
            LogUtil.error(failure);
            return false;
        }
    }

    private void busy(boolean value) {
        save.setEnabled(!value && editor.modified(original));
        cancel.setEnabled(!saving);
        closeButton.setEnabled(!saving);
        editor.setBusy(value);
    }

    private void message(String key, boolean error) {
        status.setForeground(error ? ThemeManager.target().error : ThemeManager.target().secondary);
        status.setText(key == null ? "" : I18n.getText(key));
    }

    @Override
    protected void close() {
        if (!saving) super.close();
    }
}
