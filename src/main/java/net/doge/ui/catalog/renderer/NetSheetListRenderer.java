package net.doge.ui.catalog.renderer;

import net.doge.i18n.I18n;
import net.doge.catalog.model.NetSheetInfo;
import net.doge.ui.widget.list.renderer.base.CoverListCellRenderer;

// 仅绑定已有元数据，封面异步更新后复用相同布局
public class NetSheetListRenderer extends CoverListCellRenderer {
    @Override
    protected Card describe(Object value) {
        NetSheetInfo sheetInfo = (NetSheetInfo) value;
        String name = sheetInfo.hasName() ? sheetInfo.getName() : "";
        String difficulty = sheetInfo.hasDifficulty() ? sheetInfo.getDifficulty() + " " + I18n.getText("listDifficulty") : "";
        String musicKey = sheetInfo.hasMusicKey() ? sheetInfo.getMusicKey() + " " + I18n.getText("listKey") : "";
        String playVersion = sheetInfo.hasPlayVersion() ? sheetInfo.getPlayVersion() : "";
        String chordName = sheetInfo.hasChordName() ? sheetInfo.getChordName() : "";
        String bpm = sheetInfo.hasBpm() ? sheetInfo.getBpm() + " " + I18n.getText("listBpm") : "";
        String pageSize = sheetInfo.hasPageSize() ? sheetInfo.getPageSize() + " " + I18n.getText("listPages") : "";
        return new Card(sheetInfo.getCoverImg(), "media.sheet", name, details(playVersion, chordName), details(difficulty, musicKey), details(bpm, pageSize));
    }
}
