package net.doge.ui.widget.list;

import java.awt.*;

import static net.doge.infra.image.ScaleUtil.scale;

// 所有尺寸均按视口内宽计算，避免绘制单元格时触发列表重新布局
public enum ListLayoutMetrics {
    MUSIC, DOWNLOAD, COVER, VIDEO, RANK, SHEET, THEME, COMMENT, PLAYLIST, CATALOG;

    public Dimension measure(int width, boolean compact) {
        switch (this) {
            case MUSIC:
                return new Dimension(width, MusicColumnLayout.rowHeight(width < scale(620), compact));
            case DOWNLOAD:
                return new Dimension(width, scale(width < scale(740) ? 72 : 56));
            case COMMENT:
                return new Dimension(width, -1);
            case CATALOG:
                return new Dimension(width, scale(64));
            case PLAYLIST:
                return new Dimension(width, scale(52));
            case VIDEO:
            case THEME:
                return grid(width, 200, 232, 256);
            case RANK:
            case SHEET:
                return grid(width, 300, 390, 520);
            default:
                return grid(width, 128, 156, 184);
        }
    }

    // 余量平摊给各列，图片限制最大尺寸，小视口允许退化成单列
    private Dimension grid(int width, int min, int ideal, int max) {
        int columns = Math.max(1, Math.min(width / scale(min + 16), Math.round((float) width / scale(ideal + 16))));
        int cell = width / columns;
        int art = Math.max(1, Math.min(cell - scale(16), scale(max)));
        int height;
        if (this == RANK || this == SHEET) height = scale(120);
        else if (this == VIDEO || this == THEME) height = art * 9 / 16 + scale(this == THEME ? 68 : 90);
        else height = art + scale(90);
        return new Dimension(cell, height);
    }
}
