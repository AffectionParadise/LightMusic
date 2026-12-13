package net.doge.ui.settings;

import net.doge.catalog.source.NetResourceSource;
import net.doge.config.BehaviorConfig;
import net.doge.i18n.I18n;
import net.doge.library.SortMethod;
import net.doge.library.SortOrder;
import net.doge.platform.window.WindowEffects;
import net.doge.ui.shell.MainFrame;
import net.doge.ui.widget.box.CustomBox;
import net.doge.ui.widget.checkbox.CustomCheckBox;
import net.doge.ui.widget.combobox.CustomComboBox;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.ui.widget.panel.SegmentedControl;
import net.doge.ui.widget.spinner.CustomSpinner;

import java.text.ParseException;

import static net.doge.ui.settings.SettingDialog.choices;

// 控件持有本次编辑的草稿，全部页面校验通过后才更新主窗口。
final class PreferenceSettings {
    private static final int[] TINT = {0, 50, 125, 200, 300, 500, 800};
    private static final String[] SORT = {"settings.chooseSort", "library.sort.songNameAndFileName", "library.sort.songName",
            "library.sort.artist", "library.sort.albumName", "library.sort.fileName", "library.sort.time",
            "library.sort.creationTime", "library.sort.lastModifiedTime", "library.sort.lastAccessTime", "library.sort.size"};
    private final CustomCheckBox shadow = check("settings.shadow");
    private final SegmentedControl corners = choices("settings.smallCorner", "settings.normalCorner", "settings.largeCorner");
    private final CustomComboBox<String> tint = new CustomComboBox<>();
    private final CustomSpinner wheel = new CustomSpinner(200, 40, 600, 20);
    private final CustomSpinner follow = new CustomSpinner(5, 0, 30, 1);
    private final SegmentedControl volume = choices("settings.lastVolume", "settings.fixedVolume", "settings.muteStartup");
    private final CustomSpinner fixed = new CustomSpinner(90, 0, 100, 5);
    private final CustomCheckBox separate = check("settings.separateVolume");
    private final CustomSpinner controls = new CustomSpinner(2400, 0, 15000, 200);
    private final CustomCheckBox hot = check("settings.autoTrending");
    private final CustomCheckBox remember = check("settings.rememberSources");
    private final CustomComboBox<String> source = new CustomComboBox<>();
    private final CustomSpinner results = new CustomSpinner(50, 10, 50, 5);
    private final CustomSpinner comments = new CustomSpinner(30, 10, 50, 5);
    private final CustomSpinner minimum = new CustomSpinner(0, 0, 600, 5);
    private final CustomCheckBox rememberSort = check("settings.rememberSort");
    private final CustomComboBox<String> sort = new CustomComboBox<>();
    private final SegmentedControl direction = choices("library.sort.ascending", "library.sort.descending");
    private final SegmentedControl conflict = choices("settings.renameFile", "settings.skipFile", "settings.askFile");
    private final SegmentedControl cleanup = choices("settings.clearAllCache", "settings.trimCache", "settings.manualCache");

    private static CustomCheckBox check(String key) {
        return new CustomCheckBox(I18n.getText(key));
    }

    private static CustomLabel label(String key) {
        return new CustomLabel(I18n.getText(key));
    }

    void appearance(SettingDialog dialog, CustomBox window, CustomBox lyricList) {
        dialog.addSettingRow(window, new CustomPanel(), shadow);
        dialog.addDescribedSettingRow(window, new CustomPanel(), "settings.corners.help", label("settings.corners"), corners);
        boolean large = WindowEffects.mac() || WindowEffects.linux();
        corners.setOptionEnabled(BehaviorConfig.LARGE, large, I18n.getText("settings.corners.help"));
        dialog.addSettingRow(window, new CustomPanel(), label("settings.wheelStep"), wheel);
        dialog.addDescribedSettingRow(lyricList, new CustomPanel(), "settings.followDelay.help",
                label("settings.followDelay"), follow);
    }

    void glass(SettingDialog dialog, CustomBox background, CustomCheckBox glass) {
        dialog.addDescribedComboRow(background, new CustomPanel(), "settings.tint.help", label("settings.tint"), tint,
                "0%", "5%", "12.5%", "20%", "30%", "50%", "80%");
        tint.setEnabled(glass.isSelected());
        glass.addItemListener(e -> tint.setEnabled(glass.isSelected()));
    }

    void playback(SettingDialog dialog, SettingsPage page) {
        CustomBox sound = dialog.addCard(page, "settings.volumeBehavior").rows;
        dialog.addSettingRow(sound, new CustomPanel(), label("settings.startVolume"), volume);
        dialog.addSettingRow(sound, new CustomPanel(), label("settings.volumePercent"), fixed);
        volume.addChangeListener(e -> updateEnabled());
        dialog.addSettingRow(sound, new CustomPanel(), separate);
        dialog.addDescribedSettingRow(sound, new CustomPanel(), "settings.videoDelay.help",
                label("settings.videoDelay"), controls);
    }

    void library(SettingDialog dialog, CustomBox folders) {
        dialog.addDescribedSettingRow(folders, new CustomPanel(), "settings.minimumSeconds.help",
                label("settings.minimumSeconds"), minimum);
        dialog.addDescribedSettingRow(folders, new CustomPanel(), "settings.rememberSort.help", rememberSort);
        dialog.addComboRow(folders, new CustomPanel(), label("settings.sortBy"), sort, sortChoices());
        dialog.addSettingRow(folders, new CustomPanel(), label("settings.sortDirection"), direction);
        rememberSort.addItemListener(e -> updateEnabled());
    }

    void search(SettingDialog dialog, SettingsPage page, CustomBox keywords) {
        dialog.addSettingRow(keywords, new CustomPanel(), hot);
        dialog.addDescribedComboRow(keywords, new CustomPanel(), "settings.defaultSource.help",
                label("settings.defaultSource"), source, NetResourceSource.NAMES);
        dialog.addSettingRow(keywords, new CustomPanel(), remember);
        remember.addItemListener(e -> updateEnabled());
        CustomBox pages = dialog.addCard(page, "settings.pageSizes").rows;
        dialog.addDescribedSettingRow(pages, new CustomPanel(), "settings.pageSizes.help",
                label("settings.resultCount"), results);
        dialog.addSettingRow(pages, new CustomPanel(), label("settings.commentCount"), comments);
    }

    void downloads(SettingDialog dialog, CustomBox files) {
        dialog.addDescribedSettingRow(files, new CustomPanel(), "settings.fileConflict.help",
                label("settings.fileConflict"), conflict);
    }

    void cache(SettingDialog dialog, CustomBox cache) {
        dialog.addDescribedSettingRow(cache, new CustomPanel(), "settings.cachePolicy.help",
                label("settings.cachePolicy"), cleanup);
    }

    private void updateEnabled() {
        fixed.setEnabled(volume.getSelectedIndex() == BehaviorConfig.FIXED_VOLUME);
        source.setEnabled(!remember.isSelected());
        sort.setEnabled(rememberSort.isSelected());
        direction.setOptionEnabled(0, rememberSort.isSelected(), I18n.getText("settings.rememberSort"));
        direction.setOptionEnabled(1, rememberSort.isSelected(), I18n.getText("settings.rememberSort"));
    }

    private String[] sortChoices() {
        String[] labels = new String[SORT.length];
        for (int i = 0; i < labels.length; i++) labels[i] = I18n.getText(SORT[i]);
        return labels;
    }

    void refresh(SettingDialog dialog) {
        dialog.refreshChoices(source, NetResourceSource.NAMES);
        dialog.refreshChoices(sort, sortChoices());
    }

    void load(MainFrame frame) {
        BehaviorConfig data = frame.behavior();
        shadow.setSelected(data.shadow);
        corners.setSelectedIndex(data.corners == BehaviorConfig.LARGE && !WindowEffects.mac() && !WindowEffects.linux()
                ? BehaviorConfig.NORMAL : data.corners);
        tint.setSelectedIndex(2);
        for (int i = 0; i < TINT.length; i++) if (TINT[i] == data.glassTint) tint.setSelectedIndex(i);
        wheel.setValue(data.wheelStep);
        follow.setValue(data.followSeconds);
        volume.setSelectedIndex(data.volumeMode);
        fixed.setValue(data.fixedVolume);
        separate.setSelected(data.separateVideoVolume);
        controls.setValue(data.videoHideMs);
        hot.setSelected(data.hotSearch);
        remember.setSelected(data.rememberSources);
        source.setSelectedIndex(data.defaultSource);
        results.setValue(data.pageSize);
        comments.setValue(data.comments);
        minimum.setValue(data.minimumSeconds);
        rememberSort.setSelected(data.rememberSort);
        sort.setSelectedIndex(frame.currentSortMethod() == null ? 0 : frame.currentSortMethod().ordinal() + 1);
        direction.setSelectedIndex(frame.currentSortOrder() == SortOrder.DESCENDING ? 1 : 0);
        conflict.setSelectedIndex(data.conflict);
        cleanup.setSelectedIndex(data.cleanup);
        updateEnabled();
    }

    void commit() throws ParseException {
        for (CustomSpinner field : new CustomSpinner[]{wheel, follow, fixed, controls, results, comments, minimum})
            if (field.isEnabled()) field.commitEdit();
    }

    void apply(MainFrame frame) {
        BehaviorConfig data = frame.behavior();
        boolean outlineChanged = data.shadow != shadow.isSelected() || data.corners != corners.getSelectedIndex();
        data.shadow = shadow.isSelected();
        data.corners = corners.getSelectedIndex();
        data.glassTint = TINT[tint.getSelectedIndex()];
        data.wheelStep = wheel.intValue();
        data.followSeconds = follow.intValue();
        data.volumeMode = volume.getSelectedIndex();
        data.fixedVolume = fixed.intValue();
        data.separateVideoVolume = separate.isSelected();
        data.videoHideMs = controls.intValue();
        frame.setAutomaticHotSearch(hot.isSelected());
        data.rememberSources = remember.isSelected();
        data.defaultSource = source.getSelectedIndex();
        data.pageSize = results.intValue();
        data.comments = comments.intValue();
        data.minimumSeconds = minimum.intValue();
        int method = sort.getSelectedIndex();
        frame.setImportSort(rememberSort.isSelected(), method == 0 ? null : SortMethod.values()[method - 1],
                SortOrder.fromIndex(direction.getSelectedIndex()));
        data.conflict = conflict.getSelectedIndex();
        data.cleanup = cleanup.getSelectedIndex();
        frame.applyInterfacePreferences(outlineChanged);
    }
}
