package net.doge.ui.catalog.renderer;

import net.doge.catalog.model.NetSheetInfo;
import net.doge.i18n.I18n;
import net.doge.ui.widget.list.renderer.base.CoverListCellRenderer;

import static net.doge.ui.catalog.CatalogText.count;

// 仅绑定已有元数据，封面异步更新后复用相同布局

public class NetSheetListRenderer extends CoverListCellRenderer {
    @Override
    protected Card describe(Object value) {
        NetSheetInfo sheetInfo = (NetSheetInfo) value;
        String name = sheetInfo.hasName() ? sheetInfo.getName() : "";
        String difficulty = sheetInfo.hasDifficulty() && !"0".equals(sheetInfo.getDifficulty())
                ? String.format(I18n.getText("list.difficulty"), sheetInfo.getDifficulty()) : "";
        String key = sheetInfo.hasMusicKey() ? String.format(I18n.getText("list.musicalKey"), sheetInfo.getMusicKey()) : "";
        return new Card(sheetInfo.getCoverImg(), "media.sheet", name, sheetInfo.getPlayVersion(), sheetInfo.getChordName(),
                difficulty, key, count(sheetInfo.getBpm(), "list.unit.bpm"), count(sheetInfo.getPageSize(), "list.unit.pages"));
    }
}
