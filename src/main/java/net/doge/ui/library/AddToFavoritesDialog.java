package net.doge.ui.library;

import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.model.base.MusicResource;
import net.doge.i18n.I18n;
import net.doge.infra.image.ScaleUtil;
import net.doge.library.model.AudioFile;
import net.doge.library.model.LocalPlaylist;
import net.doge.ui.core.SwingUtil;
import net.doge.ui.core.dimension.HDDimension;
import net.doge.ui.shell.MainFrame;
import net.doge.ui.shell.PersonalMusicTabIndex;
import net.doge.ui.theme.Theme;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.box.CustomBox;
import net.doge.ui.widget.button.DialogButton;
import net.doge.ui.widget.dialog.base.AbstractTitledDialog;
import net.doge.ui.widget.textarea.CustomTextArea;
import net.doge.ui.widget.list.CustomList;
import net.doge.ui.widget.list.ListAction;
import net.doge.ui.widget.list.entity.ChoosableListItem;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.ui.widget.scrollpane.CustomScrollPane;
import net.doge.ui.widget.scrollpane.viewport.CustomViewport;
import net.doge.ui.widget.textfield.CustomTextField;
import net.doge.util.core.collection.ListUtil;

import javax.swing.*;
import javax.swing.event.DocumentEvent;
import javax.swing.event.DocumentListener;
import java.awt.*;
import java.awt.event.MouseAdapter;
import java.awt.event.MouseEvent;
import java.util.List;

/**
 * @author Doge
 * @description 收藏歌曲的对话框
 * @date 2020/12/15
 */
public class AddToFavoritesDialog extends AbstractTitledDialog<MainFrame> {
    private final int WIDTH = ScaleUtil.scale(600);
    private final int HEIGHT = ScaleUtil.scale(500);
    private final String TIP_MSG = I18n.getText("favorites.addOne");
    private final String MULTI_TIP_MSG = I18n.getText("favorites.addMultiple");

    private final CustomPanel centerPanel = new CustomPanel();
    private final CustomPanel bottomPanel = new CustomPanel();

    private final CustomTextArea tipLabel = new CustomTextArea(0, 0);
    private final CustomList<ChoosableListItem<LocalPlaylist>> localPlaylistList = new CustomList<>();
    private final DefaultListModel<ChoosableListItem<LocalPlaylist>> localPlaylistListModel = new DefaultListModel<>();
    private final CustomTextField search = new CustomTextField(18, true);
    private final DefaultListModel<ChoosableListItem<LocalPlaylist>> visiblePlaylists = new DefaultListModel<>();
    private final DialogButton newButton;
    private final DialogButton allSelectButton;
    private final DialogButton nonSelectButton;
    private final DialogButton addButton;

    // 底部盒子
    private final CustomBox bottomBox = new CustomBox(BoxLayout.X_AXIS);
    // 右部按钮盒子
    private final CustomBox rightBox = new CustomBox(BoxLayout.Y_AXIS);

    private final List<LocalPlaylist> playlists;
    private final List<MusicResource> resources;
    private final MusicResource firstResource;

    public AddToFavoritesDialog(MainFrame f, MusicResource resource) {
        this(f, ListUtil.of(resource));
    }

    public AddToFavoritesDialog(MainFrame f, List<MusicResource> resources) {
        super(f.miniDialog != null && f.miniDialog.isShowing() ? f.miniDialog : f, f, I18n.getText("favorites.title"));
        this.playlists = f.collectionPlaylists;
        this.resources = resources;
        firstResource = resources.get(0);

        Color textColor = ThemeManager.target().text;
        newButton = new DialogButton(I18n.getText("action.new"), textColor);
        allSelectButton = new DialogButton(I18n.getText("action.all"), textColor);
        nonSelectButton = new DialogButton(I18n.getText("action.invert"), textColor);
        addButton = new DialogButton(I18n.getText("action.add"), textColor).role(DialogButton.Role.PRIMARY);
    }

    public void showDialog() {
        setSize(WIDTH, HEIGHT);

        initTitleBar();
        // 组装界面
        initView();
        // 初始化数据
        initLocalPlaylists();
        filterPlaylists();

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
        tipLabel.setEditable(false);
        tipLabel.setBorder(new HDEmptyBorder(0, 10, 0, 10));
        tipLabel.setForeground(textColor);
        String name = null;
        if (firstResource instanceof AudioFile) {
            AudioFile audioFile = (AudioFile) firstResource;
            name = audioFile.toString();
        } else if (firstResource instanceof NetMusicInfo) {
            NetMusicInfo musicInfo = (NetMusicInfo) firstResource;
            name = musicInfo.toSimpleString();
        }
        int size = resources.size();
        if (size <= 1) tipLabel.setText(String.format(TIP_MSG, name));
        else tipLabel.setText(String.format(MULTI_TIP_MSG, name, size));
        CustomPanel top = new CustomPanel(new BorderLayout());
        tipLabel.setCaretPosition(0);
        // 固定宽度内按实际行高展示最多四行，超长歌名只滚动说明区。
        CustomScrollPane summary = new CustomScrollPane(tipLabel);
        int width = WIDTH - ScaleUtil.scale(20);
        int lineHeight = tipLabel.getFontMetrics(tipLabel.getFont()).getHeight();
        tipLabel.setSize(width, Short.MAX_VALUE);
        int contentHeight = tipLabel.getPreferredSize().height;
        int height = Math.min(lineHeight * 4, contentHeight);
        if (contentHeight <= height) {
            tipLabel.setBorder(new HDEmptyBorder(5, 10, 5, 10));
            height += tipLabel.getInsets().top + tipLabel.getInsets().bottom;
        }
        summary.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        summary.setBorder(new HDEmptyBorder(7, 0, 5, 0));
        Insets padding = summary.getInsets();
        summary.setPreferredSize(new Dimension(width, height + padding.top + padding.bottom));
        CustomViewport viewport = (CustomViewport) summary.getViewport();
        viewport.setReadableArea(viewport::getViewRect);
        top.add(summary, BorderLayout.NORTH);

        search.setHintText(I18n.getText("list.searchFavorites"));
        search.addDocumentListener(new DocumentListener() {
            public void insertUpdate(DocumentEvent e) {
                filterPlaylists();
            }

            public void removeUpdate(DocumentEvent e) {
                filterPlaylists();
            }

            public void changedUpdate(DocumentEvent e) {
                filterPlaylists();
            }
        });
        CustomPanel searchRow = new CustomPanel(new FlowLayout(FlowLayout.LEFT, ScaleUtil.scale(10), ScaleUtil.scale(4)));
        searchRow.add(search);
        top.add(searchRow, BorderLayout.SOUTH);
        centerPanel.add(top, BorderLayout.NORTH);
        // 新建
        newButton.addActionListener(e -> {
            CreateLocalPlaylistDialog d = new CreateLocalPlaylistDialog(f);
            d.showDialog();
            if (!d.isConfirmed()) return;
            String playlistName = d.getResult();
            LocalPlaylist playlist = new LocalPlaylist(playlistName);
            // 为新的 ListModel 添加监听器
            DefaultListModel<MusicResource> newModel = ModelList.bind(playlist);
            newModel.addListDataListener(f.countListener);
            f.collectionPlaylists.add(playlist);
            localPlaylistListModel.addElement(new ChoosableListItem<>(playlist));
            search.setText("");
            filterPlaylists();
            if (f.currPersonalMusicTab == PersonalMusicTabIndex.COLLECTION) f.localPlaylistComboBox.addItem(playlist);
        });
        // 批量操作仅影响筛选后可见的目标，提交时仍保留隐藏的选择
        allSelectButton.addActionListener(e -> selectVisible(true));
        nonSelectButton.addActionListener(e -> selectVisible(false));
        // 添加事件
        addButton.addActionListener(e -> {
            for (int i = 0, len = localPlaylistListModel.size(); i < len; i++) {
                ChoosableListItem<LocalPlaylist> item = localPlaylistListModel.get(i);
                LocalPlaylist playlist = item.getItem();
                DefaultListModel<MusicResource> musicListModel = ModelList.bind(playlist);
                // 收藏
                if (item.isSelected()) {
                    for (MusicResource resource : resources) {
                        if (musicListModel.contains(resource)) continue;
                        musicListModel.add(0, resource);
                    }
                }
                // 取消收藏
                else {
                    for (MusicResource resource : resources) musicListModel.removeElement(resource);
                }
            }
            close();
        });
        Component[] minimumSizeComponents = {newButton, allSelectButton, nonSelectButton};
        SwingUtil.ensureAppropriateSize(minimumSizeComponents);
        // 添加右部按钮
        rightBox.setBorder(new HDEmptyBorder(0, 10, 10, 10));
        HDDimension area = new HDDimension(1, 10);
        rightBox.add(CustomBox.createVerticalGlue());
        rightBox.add(newButton);
        rightBox.add(CustomBox.createRigidArea(area));
        rightBox.add(allSelectButton);
        rightBox.add(CustomBox.createRigidArea(area));
        rightBox.add(nonSelectButton);
        rightBox.add(CustomBox.createVerticalGlue());
        // 添加列表和右部按钮整体
        LocalPlaylistListRenderer r = new LocalPlaylistListRenderer();
        r.setForeColor(foreColor);
        r.setSelectedColor(selectedColor);
        r.setTextColor(textColor);
        localPlaylistList.setCellRenderer(r);
        localPlaylistList.setModel(visiblePlaylists);
        localPlaylistList.setSelectionMode(ListSelectionModel.SINGLE_SELECTION);
        localPlaylistList.on(ListAction.PLAY, () -> switchLocalPlaylistSelection(localPlaylistList.getSelectedValue()));
        localPlaylistList.getInputMap().put(KeyStroke.getKeyStroke("SPACE"), "togglePlaylist");
        localPlaylistList.getActionMap().put("togglePlaylist", new AbstractAction() {
            public void actionPerformed(java.awt.event.ActionEvent e) {
                localPlaylistList.runAction(ListAction.PLAY);
            }
        });
        localPlaylistList.addMouseListener(new MouseAdapter() {
            @Override
            public void mouseReleased(MouseEvent e) {
                // 左键进行复选
                if (SwingUtilities.isLeftMouseButton(e)) {
                    switchLocalPlaylistSelection(localPlaylistList.getSelectedValue());
                }
            }

        });
        // 注意：将 JList 加到 JScrollPane 时必须使用构造器，而不是 add ！！！
        CustomScrollPane sp = new CustomScrollPane(localPlaylistList);
        sp.setBorder(new HDEmptyBorder(0, 10, 10, 0));
        sp.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        bottomBox.add(sp);
        bottomBox.add(rightBox);
        centerPanel.add(bottomBox, BorderLayout.CENTER);

        bottomPanel.add(addButton);
        bottomPanel.setBorder(new HDEmptyBorder(10, 0, 10, 0));
        globalPanel.add(bottomPanel, BorderLayout.SOUTH);
    }

    // 筛选复用原始条目，使反复搜索不丢失已勾选状态
    private void filterPlaylists() {
        String keyword = search.isHintHolding() ? "" : search.getText().trim().toLowerCase(java.util.Locale.ROOT);
        visiblePlaylists.clear();
        for (int i = 0; i < localPlaylistListModel.size(); i++) {
            ChoosableListItem<LocalPlaylist> entry = localPlaylistListModel.get(i);
            if (entry.getItem().getName().toLowerCase(java.util.Locale.ROOT).contains(keyword))
                visiblePlaylists.addElement(entry);
        }
        updateSelectionCount();
    }

    private void selectVisible(boolean selected) {
        for (int i = 0; i < visiblePlaylists.size(); i++) {
            ChoosableListItem<LocalPlaylist> entry = visiblePlaylists.get(i);
            if (entry.isSelected() == selected) continue;
            entry.setSelected(selected);
            localPlaylistList.animateToggle(i, selected);
        }
        localPlaylistList.repaint();
        updateSelectionCount();
    }

    private void updateSelectionCount() {
        int count = 0;
        for (int i = 0; i < localPlaylistListModel.size(); i++) if (localPlaylistListModel.get(i).isSelected()) count++;
        addButton.setText(I18n.getText("action.add") + " (" + count + ")");
    }

    // 复选
    private void switchLocalPlaylistSelection(ChoosableListItem<LocalPlaylist> item) {
        if (item == null) return;
        item.setSelected(!item.isSelected());
        int index = visiblePlaylists.indexOf(item);
        if (index >= 0) {
            localPlaylistList.animateToggle(index, item.isSelected());
            localPlaylistList.repaint(localPlaylistList.getCellBounds(index, index));
        }
        updateSelectionCount();
    }

    // 初始化数据
    private void initLocalPlaylists() {
        boolean noOneContains = true;
        for (LocalPlaylist playlist : playlists) {
            boolean contains = playlist.getTracks().contains(firstResource);
            if (contains) noOneContains = false;
            localPlaylistListModel.addElement(new ChoosableListItem<>(playlist, contains));
        }
        // 没有收藏过的资源，默认选中第一个收藏夹
        if (noOneContains && !playlists.isEmpty()) {
            switchLocalPlaylistSelection(localPlaylistListModel.get(0));
        }
    }
}
