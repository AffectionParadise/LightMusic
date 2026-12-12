package net.doge.ui.widget.combobox;

import net.doge.i18n.I18n;

import javax.swing.*;

// 保留原模型、选项顺序和选中值，读取时按当前语言解析词条，避免触发选择事件
public class LocalizedComboBoxModel<T> extends DefaultComboBoxModel<T> {
    @Override
    public T getElementAt(int index) {
        return localize(super.getElementAt(index));
    }

    @Override
    public Object getSelectedItem() {
        return localize(super.getSelectedItem());
    }

    @SuppressWarnings("unchecked")
    private static <E> E localize(E value) {
        return value instanceof String ? (E) I18n.localize((String) value) : value;
    }

    @Override
    public int getIndexOf(Object value) {
        if (!(value instanceof String)) return super.getIndexOf(value);
        for (int i = 0; i < getSize(); i++) if (value.equals(getElementAt(i))) return i;
        return -1;
    }
}
