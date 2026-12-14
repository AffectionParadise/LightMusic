package net.doge.ui.widget.dialog;

import net.doge.app.GlobalExecutors;
import net.doge.catalog.query.CommonResult;
import net.doge.i18n.I18n;
import net.doge.infra.image.ImageFiles;
import net.doge.infra.image.ImageUtil;
import net.doge.ui.widget.label.PreviewIcon;
import net.doge.infra.image.ScaleUtil;
import net.doge.platform.Format;
import net.doge.platform.chooser.PathChooser;
import net.doge.ui.core.layout.HDFlowLayout;
import net.doge.ui.theme.Theme;
import net.doge.ui.theme.ThemeIcon;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.widget.base.TextSelectionTheme;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.box.CustomBox;
import net.doge.ui.widget.button.CustomButton;
import net.doge.ui.widget.dialog.base.AbstractTitledDialog;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.ui.widget.textfield.CustomTextField;
import net.doge.ui.widget.textfield.filter.LimitedDocumentFilter;
import net.doge.util.core.PageUtil;
import net.doge.util.core.text.StringUtil;
import net.doge.util.core.collection.ListUtil;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyAdapter;
import java.awt.event.KeyEvent;
import java.awt.image.BufferedImage;
import java.io.File;
import java.util.ArrayList;
import java.util.List;

/**
 * @author Doge
 * @description 图片浏览的对话框
 * @date 2020/12/15
 */
public abstract class ImageViewDialog extends AbstractTitledDialog<Window> {
    private final int WIDTH = ScaleUtil.scale(1000);
    private final int HEIGHT = ScaleUtil.scale(850);
    private final int IMG_MAX_WIDTH = WIDTH - ScaleUtil.scale(100);
    private final int IMG_MAX_HEIGHT = HEIGHT - ScaleUtil.scale(150);
    // 加载图片提示
    // 已经是第一张提示
    // 已经是最后一张提示
    // 非法页码提示

    // 适应图标
    private final ImageIcon adaptIcon = ThemeIcon.load("view.fit");
    // 放大图标
    private final ImageIcon zoomInIcon = ThemeIcon.load("view.zoomIn");
    // 缩小图标
    private final ImageIcon zoomOutIcon = ThemeIcon.load("view.zoomOut");
    // 逆时针旋转图标
    private final ImageIcon leftRotateIcon = ThemeIcon.load("view.rotateLeft");
    // 顺时针旋转图标
    private final ImageIcon rightRotateIcon = ThemeIcon.load("view.rotateRight");
    // 上一张图标
    private final ImageIcon lastImgIcon = ThemeIcon.load("page.previous");
    // 下一张图标
    private final ImageIcon nextImgIcon = ThemeIcon.load("page.next");
    // 第一张图标
    private final ImageIcon firstImgIcon = ThemeIcon.load("page.first");
    // 最后一张图标
    private final ImageIcon lstImgIcon = ThemeIcon.load("page.last");
    // 保存图片图标
    private final ImageIcon saveImgIcon = ThemeIcon.load("view.save");
    // 跳页图标
    private final ImageIcon goIcon = ThemeIcon.load("page.jump");

    private final CustomPanel centerPanel = new CustomPanel();
    private final CustomPanel bottomPanel = new CustomPanel();

    private final CustomLabel imgLabel = new CustomLabel();
    private final CustomLabel scaleLabel = new CustomLabel();
    public final CustomButton adaptButton = new CustomButton(adaptIcon);
    public final CustomButton zoomInButton = new CustomButton(zoomInIcon);
    public final CustomButton zoomOutButton = new CustomButton(zoomOutIcon);
    public final CustomButton leftRotateButton = new CustomButton(leftRotateIcon);
    public final CustomButton rightRotateButton = new CustomButton(rightRotateIcon);
    public final CustomButton firstImgButton = new CustomButton(firstImgIcon);
    public final CustomButton lastImgButton = new CustomButton(lastImgIcon);
    private final CustomLabel pageLabel = new CustomLabel();
    // 页数框
    public final CustomTextField pageTextField = new CustomTextField(3);
    // 跳页按钮
    private final CustomButton goButton = new CustomButton(goIcon);
    public final CustomButton nextImgButton = new CustomButton(nextImgIcon);
    private final CustomButton lstImgButton = new CustomButton(lstImgIcon);
    private final CustomButton saveImgButton = new CustomButton(saveImgIcon);

    // 底部盒子
    private final CustomBox bottomBox = new CustomBox(BoxLayout.Y_AXIS);

    private CommonResult<String> results;
    private final List<String> cursors = new ArrayList<>();
    // 分页
    private int p = 1;
    private int pn = 1;
    private final int limit;
    // 当前图片
    private BufferedImage img;
    // 大小比例
    private float scale;

    public ImageViewDialog(Window f, int limit) {
        super(f, I18n.getText("image.title"));
        this.limit = limit;
    }

    public void showDialog() {
        setSize(WIDTH, HEIGHT);

        initTitleBar();
        TipDialog dialog = new TipDialog(f, I18n.getText("files.saveImg"), 0);
        dialog.showDialog();
        // 组装界面
        initView();
        dialog.transitionClose();

        setLocationRelativeTo(null);
        updateBgImg();

        trackVisibility(true);
        setVisible(true);
    }

    // 组装界面
    private void initView() {
        centerPanel.setLayout(new BorderLayout());
        centerPanel.setBorder(new HDEmptyBorder(20, 0, 20, 0));
        globalPanel.add(centerPanel, BorderLayout.CENTER);
        globalPanel.add(bottomBox, BorderLayout.SOUTH);

        Theme theme = ThemeManager.displayed();
        Color textColor = theme.getTextColor();
        Color iconColor = theme.getIconColor();

        // 标签
        imgLabel.setForeground(textColor);
        scaleLabel.setForeground(textColor);
        pageLabel.setForeground(textColor);

        // 适应
        adaptButton.setToolTipText(I18n.getText("image.fit"));
        adaptButton.updateIconTheme();
        adaptButton.addActionListener(e -> showImg(img));
        // 放大/缩小
        zoomInButton.setToolTipText(I18n.getText("image.zoomIn"));
        zoomInButton.updateIconTheme();
        zoomInButton.addActionListener(e -> showScaledImg(scale = Math.min(20f, scale + 0.1f)));
        zoomOutButton.setToolTipText(I18n.getText("image.zoomOut"));
        zoomOutButton.updateIconTheme();
        zoomOutButton.addActionListener(e -> showScaledImg(scale = Math.max(0.1f, scale - 0.1f)));
        // 逆时针/顺时针旋转
        leftRotateButton.setToolTipText(I18n.getText("image.leftRotate"));
        leftRotateButton.updateIconTheme();
        leftRotateButton.addActionListener(e -> showRotatedImg(-90));
        rightRotateButton.setToolTipText(I18n.getText("image.rightRotate"));
        rightRotateButton.updateIconTheme();
        rightRotateButton.addActionListener(e -> showRotatedImg(90));
        // 上/下一张按钮
        lastImgButton.setToolTipText(I18n.getText("image.previous"));
        lastImgButton.updateIconTheme();
        lastImgButton.addActionListener(e -> {
            if (p == 1) {
                new TipDialog(f, I18n.getText("image.firstReached"), true).showDialog();
                return;
            }
            showImg(--p);
        });
        nextImgButton.setToolTipText(I18n.getText("image.next"));
        nextImgButton.updateIconTheme();
        nextImgButton.addActionListener(e -> {
            if (results == null) return;
            if (p >= results.total) {
                new TipDialog(f, I18n.getText("image.lastReached"), true).showDialog();
                return;
            }
            showImg(++p);
        });
        // 第一张/最后一张按钮
        firstImgButton.setToolTipText(I18n.getText("image.first"));
        firstImgButton.updateIconTheme();
        firstImgButton.addActionListener(e -> {
            if (p == 1) {
                new TipDialog(f, I18n.getText("image.firstReached"), true).showDialog();
                return;
            }
            showImg(p = 1);
        });
        lstImgButton.setToolTipText(I18n.getText("image.last"));
        lstImgButton.updateIconTheme();
        lstImgButton.addActionListener(e -> {
            if (results == null) return;
            if (p >= results.total) {
                new TipDialog(f, I18n.getText("image.lastReached"), true).showDialog();
                return;
            }
            showImg(p = results.total);
        });
        // 页数框
        pageTextField.setDocumentFilter(new LimitedDocumentFilter(0, Integer.MAX_VALUE));
        pageTextField.addKeyListener(new KeyAdapter() {
            @Override
            public void keyReleased(KeyEvent e) {
                if (e.getKeyCode() != KeyEvent.VK_ENTER) return;
                goButton.doClick();
            }
        });
        pageTextField.setForeground(textColor);
        pageTextField.setCaretColor(textColor);
        TextSelectionTheme.apply(pageTextField);
        // 跳页按钮
        goButton.setToolTipText(I18n.getText("toolbar.goToPage"));
        goButton.updateIconTheme();
        goButton.addActionListener(e -> {
            if (results == null) return;
            String text = pageTextField.getText();
            pageTextField.setText("");
            if (StringUtil.isEmpty(text)) return;
            int destPage = Integer.parseInt(text);
            if (destPage < 1 || destPage > results.total) {
                new TipDialog(f, I18n.getText("image.invalidPage"), true).showDialog();
                return;
            }
            showImg(p = destPage);
        });

        // 保存图片
        saveImgButton.setToolTipText(I18n.getText("files.saveImg"));
        saveImgButton.updateIconTheme();
        saveImgButton.addActionListener(e -> saveImg());

        centerPanel.add(imgLabel, BorderLayout.CENTER);
        HDFlowLayout fl = new HDFlowLayout();
        fl.setHgap(ScaleUtil.scale(5));
        bottomPanel.setLayout(fl);
        bottomPanel.add(scaleLabel);
        bottomPanel.add(adaptButton);
        bottomPanel.add(zoomInButton);
        bottomPanel.add(zoomOutButton);
        bottomPanel.add(leftRotateButton);
        bottomPanel.add(rightRotateButton);
        bottomPanel.add(firstImgButton);
        bottomPanel.add(lastImgButton);
        bottomPanel.add(pageLabel);
        bottomPanel.add(nextImgButton);
        bottomPanel.add(lstImgButton);
        bottomPanel.add(pageTextField);
        bottomPanel.add(goButton);
        bottomPanel.add(saveImgButton);
        bottomBox.add(bottomPanel);
        bottomBox.setBorder(new HDEmptyBorder(0, 0, 10, 0));

        cursors.add("");
        // 默认显示第一张
        GlobalExecutors.requestExecutor.execute(() -> {
            if (showImg(p)) return;
            requestFailed();
            close();
        });
    }

    // 显示第 i 张图片
    private boolean showImg(int i) {
        img = getImg(i);
        pageLabel.setText(String.format("%s / %s", i, results.total));
        return showImg(img);
    }

    // 显示旋转后的图片
    private boolean showRotatedImg(double angle) {
        img = ImageUtil.rotate(img, angle);
        return showScaledImg(scale);
    }

    // 显示放大/缩小的图片
    private boolean showScaledImg(float scale) {
        return display(img, scale);
    }

    // 显示图片
    private boolean showImg(BufferedImage img) {
        return display(img, 1);
    }

    // 先根据窗口计算布局，再从原图一次生成预览，避免放大整张照片后再次压缩。
    private boolean display(BufferedImage img, double requested) {
        if (img == null) {
            imgLabel.setIcon(null);
            imgLabel.setText(I18n.getText("image.unavailable"));
            scaleLabel.setText("");
            return false;
        }
        double fit = Math.min((double) IMG_MAX_WIDTH / img.getWidth(), (double) IMG_MAX_HEIGHT / img.getHeight());
        scale = (float) Math.min(requested, fit);
        scaleLabel.setText(String.format("%d%%", Math.round(scale * 100)));
        imgLabel.setIcon(PreviewIcon.fit(img, scale));
        imgLabel.setText("");
        return true;
    }

    // 请求图片
    public abstract CommonResult<String> requestImgUrls(int pn, int limit, String cursor);

    // 第一次请求图片失败时调用
    public abstract void requestFailed();

    // 获取第 i 张图片
    private BufferedImage getImg(int i) {
        // 请求指定页数的图片
        int dp = PageUtil.totalPage(i, limit), di = (i - 1) % limit;
        if (results == null || pn != dp) {
            String cursor = results == null || cursors.size() == 1 ? "" : cursors.get(dp - 1);
            results = requestImgUrls(pn = dp, limit, cursor);
            String next = results.cursor;
            if (ListUtil.indexOf(cursors, next) < 0) cursors.add(next);
        }
        String url = results.data.size() > di ? results.data.get(di) : "";
        BufferedImage img = ImageFiles.readFromUrl(url);
        // 单独处理 Webp 类型图片
//            if (img == null) img = ImageUtils.readWebp(url);
        return img;
    }

    // 导出第 i 张图片
    private void saveImg() {
        BufferedImage image = img;
        if (image == null) return;
        File output = PathChooser.saveFile(this, I18n.getText("files.saveImg"), null, Format.WRITE_IMAGE_TYPE_SUPPORTED);
        if (output != null) GlobalExecutors.requestExecutor.execute(() -> ImageFiles.toFile(image, output));
    }
}
