package net.doge.ui.catalog.detail;

import net.doge.catalog.model.NetUserInfo;
import net.doge.i18n.I18n;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.ui.widget.panel.SegmentedControl;

import java.awt.*;

// 资源详情按来源切换排序选项，每组独立记住选择，切换来源时不触发查询。
public final class ResourceOrderControl extends CustomPanel {
    private final SegmentedControl period = choices("recentWeek", "allTime");
    private final SegmentedControl order = choices("latest", "mostPlayed");
    private final SegmentedControl direction = choices("ascend", "descend");
    private SegmentedControl current = period;

    public ResourceOrderControl() {
        super(new BorderLayout());
        add(current);
    }

    // 构建支持语言热切换的二选一控件。
    private static SegmentedControl choices(String first, String second) {
        return new SegmentedControl(I18n.getText("filter." + first), I18n.getText("filter." + second));
    }

    // 用户主动更改排序后才刷新数据。
    public void onChange(Runnable refresh) {
        for (SegmentedControl control : new SegmentedControl[]{period, order, direction})
            control.addChangeListener(e -> refresh.run());
    }

    public int getSelectedIndex() {
        return current.getSelectedIndex();
    }

    // 电台使用正序和倒序。
    public void forRadio() {
        showOptions(direction);
    }

    // 用户详情按平台展示周期、热度或正倒序。
    public void forUser(NetUserInfo user) {
        showOptions(user.fromXM() ? direction : user.fromME() || user.fromBI() ? order : period);
    }

    private void showOptions(SegmentedControl options) {
        if (current == options) return;
        remove(current);
        current = options;
        add(options);
        revalidate();
        repaint();
    }
}
