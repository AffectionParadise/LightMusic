package net.doge.ui.library;

import net.doge.i18n.I18n;
import net.doge.infra.image.ScaleUtil;
import net.doge.platform.DesktopUtil;
import net.doge.platform.chooser.PathChooser;
import net.doge.ui.core.SwingUtil;
import net.doge.ui.core.dimension.HDDimension;
import net.doge.ui.shell.MainFrame;
import net.doge.ui.theme.Theme;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.box.CustomBox;
import net.doge.ui.widget.button.DialogButton;
import net.doge.ui.widget.dialog.ConfirmDialog;
import net.doge.ui.widget.dialog.ConfirmDialogOptions;
import net.doge.ui.widget.dialog.TipDialog;
import net.doge.ui.widget.dialog.base.AbstractTitledDialog;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.list.CustomList;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.ui.widget.scrollpane.CustomScrollPane;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.io.File;
import java.util.List;

/**
 * @author Doge
 * @description 管理歌曲目录的对话框
 * @date 2020/12/15
 */
public class ManageCatalogDialog extends AbstractTitledDialog<MainFrame> {
    private final int WIDTH = ScaleUtil.scale(600);
    private final int HEIGHT = ScaleUtil.scale(500);
    private final String ASK_REMOVE_MSG = I18n.getText("library.folder.confirmRemove");
    private final String CATALOG_EXISTS_MSG = I18n.getText("library.folder.duplicate");
    private final String CATALOG_NOT_FOUND_MSG = I18n.getText("library.folder.notFound");

    private final CustomPanel centerPanel = new CustomPanel();

    private final CustomLabel tipLabel = new CustomLabel(I18n.getText("library.folder.description"));
    private final CustomList<File> catalogList = new CustomList<>();
    private final DefaultListModel<File> catalogListModel = new DefaultListModel<>();
    private final DialogButton allSelectButton;
    private final DialogButton nonSelectButton;
    private final DialogButton locateButton;
    private final DialogButton addButton;
    private final DialogButton removeButton;

    // 底部盒子
    private final CustomBox bottomBox = new CustomBox(BoxLayout.X_AXIS);
    // 右部按钮盒子
    private final CustomBox rightBox = new CustomBox(BoxLayout.Y_AXIS);

    private final List<File> catalogs;

    public ManageCatalogDialog(MainFrame f) {
        super(f, I18n.getText("library.folder.title"));
        this.catalogs = f.catalogs;

        Color textColor = ThemeManager.target().text;
        allSelectButton = new DialogButton(I18n.getText("action.all"), textColor);
        nonSelectButton = new DialogButton(I18n.getText("action.invert"), textColor);
        locateButton = new DialogButton(I18n.getText("action.open"), textColor);
        addButton = new DialogButton(I18n.getText("action.add"), textColor).role(DialogButton.Role.PRIMARY);
        removeButton = new DialogButton(I18n.getText("action.remove"), textColor);
    }

    public void showDialog() {
        setSize(WIDTH, HEIGHT);

        initTitleBar();
        // 组装界面
        initView();
        // 初始化数据
        initCatalogs();

        setLocationRelativeTo(null);
        updateBgImg();

        trackVisibility(true);
        setVisible(true);
    }

    // 组装界面
    private void initView() {
        centerPanel.setLayout(new BorderLayout());
        centerPanel.setBorder(new HDEmptyBorder(0, 10, 0, 10));
        globalPanel.add(centerPanel, BorderLayout.CENTER);

        Theme theme = ThemeManager.displayed();
        Color textColor = theme.getTextColor();
        Color foreColor = theme.getForeColor();
        Color selectedColor = theme.getSelectedColor();

        // 添加标签
        tipLabel.setBorder(new HDEmptyBorder(10, 10, 10, 10));
        tipLabel.setForeground(textColor);
        centerPanel.add(tipLabel, BorderLayout.NORTH);
        // 全选事件
        allSelectButton.addActionListener(e -> {
            // 选择开始到结束(包含)的节点！
            catalogList.setSelectionInterval(0, catalogListModel.size() - 1);
        });
        // 取消全选事件
        nonSelectButton.addActionListener(e -> catalogList.clearSelection());
        // 打开文件夹事件
        locateButton.addActionListener(e -> {
            File dir = catalogList.getSelectedValue();
            if (dir == null) return;
            if (!dir.exists()) {
                new TipDialog(f, CATALOG_NOT_FOUND_MSG, true).showDialog();
                return;
            }
            DesktopUtil.open(dir);
        });
        // 添加事件
        addButton.addActionListener(e -> {
            File dir = PathChooser.openDirectory(this, I18n.getText("files.chooseTrackFolder"), catalogList.getSelectedValue());
            if (dir == null) return;
            for (int i = 0, size = catalogListModel.size(); i < size; i++) {
                if (catalogListModel.get(i).getAbsolutePath().equals(dir.getAbsolutePath())) {
                    new TipDialog(f, CATALOG_EXISTS_MSG, true).showDialog();
                    return;
                }
            }
            catalogListModel.addElement(dir);
            catalogs.add(dir);
        });
        // 删除事件
        removeButton.addActionListener(e -> {
            List<File> cs = catalogList.getSelectedValuesList();
            if (cs.isEmpty()) return;
            ConfirmDialog d = new ConfirmDialog(this, new ConfirmDialog.Options(ASK_REMOVE_MSG, I18n.getText("confirm.remove"))
                    .message(I18n.getText("confirm.keepFiles")).items(cs).preferCancel());
            d.showDialog();
            if (d.getResponse() != ConfirmDialogOptions.YES) return;
            for (File dir : cs) {
                catalogListModel.removeElement(dir);
                catalogs.remove(dir);
            }
        });
        Component[] minimumSizeComponents = {allSelectButton, nonSelectButton, locateButton, addButton, removeButton};
        SwingUtil.ensureAppropriateSize(minimumSizeComponents);
        // 添加右部按钮
        rightBox.setBorder(new HDEmptyBorder(0, 10, 10, 10));
        HDDimension area = new HDDimension(1, 10);
        rightBox.add(CustomBox.createVerticalGlue());
        rightBox.add(allSelectButton);
        rightBox.add(CustomBox.createRigidArea(area));
        rightBox.add(nonSelectButton);
        rightBox.add(CustomBox.createRigidArea(area));
        rightBox.add(locateButton);
        rightBox.add(CustomBox.createRigidArea(area));
        rightBox.add(addButton);
        rightBox.add(CustomBox.createRigidArea(area));
        rightBox.add(removeButton);
        rightBox.add(CustomBox.createVerticalGlue());
        // 添加列表和右部按钮整体
        CatalogListRenderer r = new CatalogListRenderer();
        r.setForeColor(foreColor);
        r.setSelectedColor(selectedColor);
        r.setTextColor(textColor);
        catalogList.setCellRenderer(r);
        catalogList.setModel(catalogListModel);
        catalogList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseReleased(MouseEvent e) {
                // 鼠标左键双击打开资源管理器
                if (e.getClickCount() == 2 && SwingUtilities.isLeftMouseButton(e)) {
                    locateButton.doClick();
                }
            }

        });
        // 注意：将 JList 加到 JScrollPane 时必须使用构造器，而不是 add ！！！
        CustomScrollPane sp = new CustomScrollPane(catalogList);
        sp.setBorder(new HDEmptyBorder(0, 10, 10, 0));
        bottomBox.add(sp);
        bottomBox.add(rightBox);
        centerPanel.add(bottomBox, BorderLayout.CENTER);
    }

    // 初始化数据
    private void initCatalogs() {
        for (File dir : catalogs) catalogListModel.addElement(dir);
    }
}
