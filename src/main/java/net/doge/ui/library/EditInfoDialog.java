package net.doge.ui.library;

import net.doge.app.GlobalExecutors;
import net.doge.catalog.model.MediaInfo;
import net.doge.i18n.I18n;
import net.doge.infra.image.ImageFiles;
import net.doge.infra.image.ImageUtil;
import net.doge.infra.image.ScaleUtil;
import net.doge.infra.io.FileUtil;
import net.doge.catalog.model.ArtworkUpdates;
import net.doge.library.metadata.MediaUtil;
import net.doge.library.model.AudioFile;
import net.doge.platform.Format;
import net.doge.platform.chooser.PathChooser;
import net.doge.ui.core.layout.HDFlowLayout;
import net.doge.ui.shell.MainFrame;
import net.doge.ui.theme.Theme;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.typography.SwingText;
import net.doge.ui.widget.base.TextSelectionTheme;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.box.CustomBox;
import net.doge.ui.widget.button.DialogButton;
import net.doge.ui.widget.dialog.TipDialog;
import net.doge.ui.widget.dialog.base.AbstractTitledDialog;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.ui.widget.scrollpane.CustomScrollPane;
import net.doge.ui.widget.textarea.CustomTextArea;
import net.doge.ui.widget.textfield.CustomTextField;
import net.doge.util.core.text.StringUtil;
import net.doge.util.core.time.TimeUtil;
import net.doge.util.media.DurationUtil;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.io.File;

/**
 * @author Doge
 * @description 编辑歌曲信息的对话框
 * @date 2020/12/15
 */
public class EditInfoDialog extends AbstractTitledDialog<MainFrame> {
    private final int WIDTH = ScaleUtil.scale(960);
    private final int HEIGHT = ScaleUtil.scale(750);
    private final int imgWidth = ScaleUtil.scale(120);
    private final int imgHeight = ScaleUtil.scale(120);

    // 文件正在使用提示
    private final String FILE_USED_MSG = I18n.getText("metadata.fileInUse");

    private final CustomPanel centerPanel = new CustomPanel();
    private final CustomScrollPane centerScrollPane = new CustomScrollPane(centerPanel);
    private final CustomPanel buttonPanel = new CustomPanel();

    private final CustomLabel[] labels = {
            new CustomLabel(I18n.getText("metadata.name")),
            new CustomLabel(I18n.getText("metadata.path")),
            new CustomLabel(I18n.getText("metadata.size")),
            new CustomLabel(I18n.getText("metadata.creationTime")),
            new CustomLabel(I18n.getText("metadata.modificationTime")),
            new CustomLabel(I18n.getText("metadata.accessTime")),
            new CustomLabel(I18n.getText("metadata.duration")),
            new CustomLabel(I18n.getText("metadata.title")),
            new CustomLabel(I18n.getText("metadata.artist")),
            new CustomLabel(I18n.getText("metadata.album")),
            new CustomLabel(I18n.getText("metadata.cover")),
            new CustomLabel(I18n.getText("metadata.genre")),
            new CustomLabel(I18n.getText("metadata.lyrics")),
            new CustomLabel(I18n.getText("metadata.lyricist")),
            new CustomLabel(I18n.getText("metadata.year")),
            new CustomLabel(I18n.getText("metadata.rating")),
            new CustomLabel(I18n.getText("metadata.bpm")),
            new CustomLabel(I18n.getText("metadata.key")),
            new CustomLabel(I18n.getText("metadata.comment")),
            new CustomLabel(I18n.getText("metadata.recordLabel")),
            new CustomLabel(I18n.getText("metadata.mood")),
            new CustomLabel(I18n.getText("metadata.occasion")),
            new CustomLabel(I18n.getText("metadata.language")),
            new CustomLabel(I18n.getText("metadata.country")),
            new CustomLabel(I18n.getText("metadata.version")),
            new CustomLabel(I18n.getText("metadata.copyright")),
    };

    //    private CustomComboBox<String> comboBox = new CustomComboBox<>();
    private final int rows = 5, columns = 20;
    private final Component[] components = {
            new CustomLabel(),
            new CustomLabel(),
            new CustomLabel(),
            new CustomLabel(),
            new CustomLabel(),
            new CustomLabel(),
            new CustomLabel(),
            new CustomTextField(columns),
            new CustomTextField(columns),
            new CustomTextField(columns),
            new DialogButton(I18n.getText("theme.browseImage"), ThemeManager.target().text),
//            comboBox,
            new CustomTextField(columns),
            new CustomScrollPane(new CustomTextArea(rows, columns)),
            new CustomTextField(columns),
            new CustomTextField(columns),
            new CustomTextField(columns),
            new CustomTextField(columns),
            new CustomTextField(columns),
            new CustomTextField(columns),
            new CustomTextField(columns),
            new CustomTextField(columns),
            new CustomTextField(columns),
            new CustomTextField(columns),
            new CustomTextField(columns),
            new CustomTextField(columns),
            new CustomTextField(columns)
    };

    private final DialogButton okButton;
    private final DialogButton cancelButton;

    // 面板展示的文件
    private final AudioFile file;

    private final Object[] results = new Object[components.length];

    // 父窗口，传入要展示的文件
    public EditInfoDialog(MainFrame f, AudioFile file) {
        super(f, I18n.getText("metadata.dialogTitle"));
        this.file = file;

        Color textColor = ThemeManager.target().text;
        okButton = new DialogButton(I18n.getText("action.save"), textColor);
        cancelButton = new DialogButton(I18n.getText("action.cancel"), textColor);

//        comboBox.addItem("");
//        for (String genre : ID3v1Genres.GENRES) comboBox.addItem(genre);
    }

    public void showDialog() {
        setSize(WIDTH, HEIGHT);

        initTitleBar();
        initView();

        setLocationRelativeTo(null);
        updateBgImg();

        trackVisibility(true);
        setVisible(true);
    }

    private void initView() {
        centerPanel.setLayout(new GridLayout(13, 2));

        // 获得传入的歌曲信息
        String fileName = file.getName();
        String filePath = file.getParent();
        String fileSize = FileUtil.getUnitString(FileUtil.size(file));
        String creationTime = TimeUtil.msToDatetime(FileUtil.getCreationTime(file));
        String lastModifiedTime = TimeUtil.msToDatetime(file.lastModified());
        String lastAccessTime = TimeUtil.msToDatetime(FileUtil.getAccessTime(file));
        String duration = DurationUtil.format(file.getDuration());
        String title = file.getSongName();
        String artist = file.getArtist();
        String album = file.getAlbum();
        BufferedImage albumImage = MediaUtil.getAlbumImage(file);
        MediaInfo extraMediaInfo = MediaUtil.getExtraMediaInfo(file);
        String genre = extraMediaInfo.getGenre();
        String lyrics = extraMediaInfo.getLyrics();
        String lyricist = extraMediaInfo.getLyricist();
        String year = extraMediaInfo.getYear();
        String rating = extraMediaInfo.getRating();
        String bpm = extraMediaInfo.getBpm();
        String key = extraMediaInfo.getKey();
        String comment = extraMediaInfo.getComment();
        String recordLabel = extraMediaInfo.getRecordLabel();
        String mood = extraMediaInfo.getMood();
        String occasion = extraMediaInfo.getOccasion();
        String language = extraMediaInfo.getLanguage();
        String country = extraMediaInfo.getCountry();
        String version = extraMediaInfo.getVersion();
        String copyright = extraMediaInfo.getCopyright();

        results[0] = fileName;
        results[1] = filePath;
        results[2] = fileSize;
        results[3] = creationTime;
        results[4] = lastModifiedTime;
        results[5] = lastAccessTime;
        results[6] = duration;
        results[7] = title;
        results[8] = artist;
        results[9] = album;
        results[10] = albumImage;
        results[11] = genre;
        results[12] = lyrics;
        results[13] = lyricist;
        results[14] = year;
        results[15] = rating;
        results[16] = bpm;
        results[17] = key;
        results[18] = comment;
        results[19] = recordLabel;
        results[20] = mood;
        results[21] = occasion;
        results[22] = language;
        results[23] = country;
        results[24] = version;
        results[25] = copyright;

        HDEmptyBorder b = new HDEmptyBorder(0, 20, 0, 20);

        Theme theme = ThemeManager.displayed();
        Color textColor = theme.getTextColor();
        for (int i = 0, size = labels.length; i < size; i++) {
            // 左对齐容器
            CustomPanel panel = new CustomPanel(new HDFlowLayout(HDFlowLayout.LEFT));
            panel.setBorder(b);
            // 添加标签
            labels[i].setForeground(textColor);
            panel.add(labels[i]);
            // 组件配置
            if (components[i] instanceof CustomLabel) {
                CustomLabel label = (CustomLabel) components[i];
                label.setForeground(textColor);
                String value = (String) results[i];
                if (i == 0 || i == 1) {
                    String shortened = StringUtil.shorten(value, 100);
                    label.setText(SwingText.renderFontFallback(SwingText.wrapLineByWidth(shortened, ScaleUtil.scale(300))));
                    if (value != null && !value.equals(shortened))
                        label.setToolTipText(SwingText.renderFontFallback(value));
                } else label.setText(SwingText.renderFontFallback(value));
            } else if (components[i] instanceof CustomTextField) {
                CustomTextField textField = (CustomTextField) components[i];
                textField.setForeground(textColor);
                textField.setCaretColor(textColor);
                TextSelectionTheme.apply(textField);
                textField.setText((String) results[i]);
            } else if (components[i] instanceof CustomScrollPane) {
                CustomScrollPane sp = (CustomScrollPane) components[i];
                sp.setBorder(new HDEmptyBorder(10, 0, 10, 0));

                CustomTextArea textArea = (CustomTextArea) sp.getViewportView();
                textArea.setForeground(textColor);
                textArea.setCaretColor(textColor);
                TextSelectionTheme.apply(textArea);
                textArea.setText((String) results[i]);
            }
//            else if (components[i] instanceof CustomComboBox) {
//                CustomComboBox comboBox = (CustomComboBox) components[i];
//                // 下拉框 UI
//                comboBox.setUI(new StringComboBoxUI(comboBox, f));
//
//                int finalI = i;
//                comboBox.addItemListener(e -> {
//                    results[finalI] = e.getItem().toString();
//                });
//                comboBox.setSelectedItem(results[i]);
//            }
            else if (components[i] instanceof DialogButton) {
                CustomLabel label = labels[i];
                label.setHorizontalTextPosition(SwingConstants.LEFT);
                boolean hasAlbumImg = results[i] != null;
                int finalI = i;
                // 右键清除封面图片
                label.addMouseListener(new MouseAdapter() {
                    @Override
                    public void mouseReleased(MouseEvent e) {
                        if (SwingUtilities.isRightMouseButton(e)) {
                            if (!hasAlbumImg) return;
                            results[finalI] = null;
                            label.setIcon(null);
                        }
                    }
                });
                // 加载封面图片(显示一个缩略图)
                if (hasAlbumImg) {
                    BufferedImage image = (BufferedImage) results[i];
                    if (image.getWidth() >= image.getHeight())
                        label.setIcon(new ImageIcon(ImageUtil.width(image, imgWidth)));
                    else label.setIcon(new ImageIcon(ImageUtil.height(image, imgHeight)));
                }
                DialogButton dialogButton = (DialogButton) components[i];
                // 图片文件选择
                dialogButton.addActionListener(e -> {
                    File cover = PathChooser.openFile(this, I18n.getText("theme.chooseImage"), I18n.getText("theme.imageFiles"), Format.READ_IMAGE_TYPE_SUPPORTED);
                    if (cover == null) return;
                    dialogButton.setEnabled(false);
                    okButton.setEnabled(false);
                    GlobalExecutors.requestExecutor.execute(() -> {
                        BufferedImage image = ImageFiles.read(cover);
                        SwingUtilities.invokeLater(() -> {
                            if (!isDisplayable()) return;
                            dialogButton.setEnabled(true);
                            okButton.setEnabled(true);
                            if (image == null) {
                                new TipDialog(f, I18n.getText("theme.invalidImage"), true).showDialog();
                                return;
                            }
                            results[finalI] = image;
                            if (image.getWidth() >= image.getHeight())
                                labels[finalI].setIcon(new ImageIcon(ImageUtil.width(image, imgWidth)));
                            else labels[finalI].setIcon(new ImageIcon(ImageUtil.height(image, imgHeight)));
                            setLocationRelativeTo(null);
                        });
                    });
                });
            }
            panel.add(components[i]);

            CustomPanel outer = new CustomPanel();
            outer.setLayout(new BoxLayout(outer, BoxLayout.Y_AXIS));
            outer.add(CustomBox.createVerticalGlue());
            outer.add(panel);
            outer.add(CustomBox.createVerticalGlue());

            centerPanel.add(outer);
        }
        centerScrollPane.setBorder(new HDEmptyBorder(10, 0, 10, 0));
        globalPanel.add(centerScrollPane, BorderLayout.CENTER);

        okButton.addActionListener(e -> {
            if (f.player.loadedAudioFile(file)) {
                new TipDialog(f, FILE_USED_MSG, true).showDialog();
                return;
            } else {
                for (int i = 0, size = labels.length; i < size; i++) {
                    if (components[i] instanceof CustomTextField) {
                        results[i] = ((CustomTextField) components[i]).getText();
                    } else if (components[i] instanceof CustomScrollPane) {
                        CustomScrollPane sp = (CustomScrollPane) components[i];
                        CustomTextArea textArea = (CustomTextArea) sp.getViewportView();
                        results[i] = textArea.getText();
                    }
                }
                MediaInfo mediaInfo = new MediaInfo();
                mediaInfo.setTitle((String) results[7]);
                mediaInfo.setArtist((String) results[8]);
                mediaInfo.setAlbum((String) results[9]);
                mediaInfo.setAlbumImage((BufferedImage) results[10]);
                mediaInfo.setGenre((String) results[11]);
                mediaInfo.setLyrics((String) results[12]);
                mediaInfo.setLyricist((String) results[13]);
                mediaInfo.setYear((String) results[14]);
                mediaInfo.setRating((String) results[15]);
                mediaInfo.setBpm((String) results[16]);
                mediaInfo.setKey((String) results[17]);
                mediaInfo.setComment((String) results[18]);
                mediaInfo.setRecordLabel((String) results[19]);
                mediaInfo.setMood((String) results[20]);
                mediaInfo.setOccasion((String) results[21]);
                mediaInfo.setLanguage((String) results[22]);
                mediaInfo.setCountry((String) results[23]);
                mediaInfo.setVersion((String) results[24]);
                mediaInfo.setCopyright((String) results[25]);
                mediaInfo.setFormat(file.getFormat());
                MediaUtil.writeAudioFileInfo(file, mediaInfo);
                // 歌曲信息更改后重新填充
                MediaUtil.fillAudioFileInfo(file);
                ArtworkUpdates.publish(file);
            }
            close();
        });
        cancelButton.addActionListener(e -> close());
        buttonPanel.add(okButton);
        buttonPanel.add(cancelButton);
        buttonPanel.setBorder(new HDEmptyBorder(10, 0, 10, 0));
        globalPanel.add(buttonPanel, BorderLayout.SOUTH);
    }
}
