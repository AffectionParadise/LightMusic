package net.doge.ui.settings;

import net.doge.util.core.math.MathUtil;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.ui.widget.panel.SegmentedControl;
import net.doge.infra.image.ScaleUtil;

import javax.swing.*;
import javax.swing.event.ListDataEvent;
import javax.swing.event.ListDataListener;
import java.awt.*;
import java.util.ArrayList;
import java.util.List;
import java.util.function.IntSupplier;

/**
 * 让同类设置控件共用自然宽度，并随窗口和选项内容变化。
 */
public final class SettingControlColumn {
    private final int inset;
    private final List<CustomPanel> cells = new ArrayList<>();
    private final List<JComponent> controls = new ArrayList<>();
    private boolean refreshQueued;
    private final ListDataListener modelChanges = new ListDataListener() {
        @Override
        public void contentsChanged(ListDataEvent event) {
            if (event.getIndex0() >= 0) refresh();
        }

        @Override
        public void intervalAdded(ListDataEvent event) {
            refresh();
        }

        @Override
        public void intervalRemoved(ListDataEvent event) {
            refresh();
        }
    };

    public SettingControlColumn() {
        this(8);
    }

    public SettingControlColumn(int padding) {
        inset = ScaleUtil.scale(padding);
    }

    // 控件使用列宽布局，保留自身 UI 的自然宽度供后续重新测量
    public CustomPanel add(JComponent control, IntSupplier rowWidth) {
        CustomPanel cell = cell(control, rowWidth, this::naturalWidth, inset);
        controls.add(control);
        cells.add(cell);
        if (control instanceof JComboBox) {
            JComboBox<?> combo = (JComboBox<?>) control;
            combo.getModel().addListDataListener(modelChanges);
            combo.addPropertyChangeListener("model", event -> {
                ((ComboBoxModel<?>) event.getOldValue()).removeListDataListener(modelChanges);
                combo.getModel().addListDataListener(modelChanges);
                refresh();
            });
        }
        control.addPropertyChangeListener("font", event -> refresh());
        control.addPropertyChangeListener("renderer", event -> refresh());
        refresh();
        return cell;
    }

    // 分段控件按自身内容定宽，沿用其他设置控件的右侧边线
    public static CustomPanel fitSegmented(SegmentedControl control, IntSupplier rowWidth) {
        return cell(control, rowWidth, () -> control.getPreferredSize().width, ScaleUtil.scale(8));
    }

    private static CustomPanel cell(JComponent control, IntSupplier rowWidth, IntSupplier naturalWidth, int inset) {
        CustomPanel cell = new CustomPanel(null) {
            @Override
            public Dimension getPreferredSize() {
                int maximum = Math.max(1, rowWidth.getAsInt());
                int width = Math.min(maximum, naturalWidth.getAsInt() + 2 * inset);
                return new Dimension(width, heightForWidth(width - 2 * inset));
            }

            @Override
            public void doLayout() {
                int width = MathUtil.clamp(getWidth() - 2 * inset, 0, naturalWidth.getAsInt());
                int height = Math.min(heightForWidth(width), getHeight());
                control.setBounds(Math.max(0, getWidth() - inset - width), (getHeight() - height) / 2, width, height);
            }

            private int heightForWidth(int width) {
                return control instanceof SegmentedControl ? ((SegmentedControl) control).heightForWidth(width)
                        : control.getPreferredSize().height;
            }
        };
        cell.add(control);
        return cell;
    }

    private int naturalWidth() {
        int width = 0;
        for (JComponent control : controls) width = Math.max(width, control.getPreferredSize().width);
        return width;
    }

    // 等下拉框 UI 完成测量缓存更新后，再刷新所有受影响的行
    private void refresh() {
        if (refreshQueued) return;
        refreshQueued = true;
        SwingUtilities.invokeLater(() -> {
            refreshQueued = false;
            for (CustomPanel cell : cells) {
                cell.revalidate();
                cell.repaint();
            }
        });
    }
}
