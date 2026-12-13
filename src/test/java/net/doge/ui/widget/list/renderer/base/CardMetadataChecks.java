package net.doge.ui.widget.list.renderer.base;

import net.doge.catalog.model.NetArtistInfo;
import net.doge.catalog.model.NetPlaylistInfo;
import net.doge.i18n.I18n;
import net.doge.ui.catalog.CatalogText;
import net.doge.ui.catalog.renderer.NetArtistListRenderer;
import net.doge.ui.catalog.renderer.NetPlaylistListRenderer;
import net.doge.ui.widget.list.renderer.base.CoverListCellRenderer.Card;

import java.awt.*;
import java.awt.image.BufferedImage;

// 验证卡片不保留空字段、播放量不挤占文字行，中英文均按实际宽度换行。
public final class CardMetadataChecks {
    public static void main(String[] args) {
        Graphics2D graphics = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB).createGraphics();
        int original = I18n.getConfiguredLanguageIndex();
        try {
            FontMetrics metrics = graphics.getFontMetrics(new Font(Font.DIALOG, Font.PLAIN, 12));
            CoverListCellRenderer artistRenderer = new NetArtistListRenderer();
            CoverListCellRenderer playlistRenderer = new NetPlaylistListRenderer();
            NetArtistInfo artist = new NetArtistInfo();
            artist.setSongNum(0);
            artist.setAlbumNum(4);
            artist.setMvNum(1);
            NetPlaylistInfo playlist = new NetPlaylistInfo();
            playlist.setTrackCount(0);
            playlist.setPlayCount(12500L);
            for (int i = 0; i < 2; i++) {
                I18n.setConfiguredLanguageIndex(i);
                Card card = artistRenderer.describe(artist);
                String combined = i == 0 ? "4 专辑  ·  1 MV" : "4 albums  ·  1 MV";
                int width = metrics.stringWidth(combined);
                String[] rows = card.rows(metrics, width, 2);
                require(combined.equals(rows[0]) && rows[1] == null, "Compact counts");
                rows = card.rows(metrics, width - 1, 2);
                require(rows[0].startsWith("4 ") && "1 MV".equals(rows[1]), "Narrow cell");
                Card list = playlistRenderer.describe(playlist);
                require(list.rows(metrics, width, 2)[0] == null, "Empty metadata");
                require((i == 0 ? "1.3万" : "12.5K").equals(list.plays), "Play count badge");
            }
            playlist.setPlayCount(0L);
            require(playlistRenderer.describe(playlist).plays.isEmpty(), "Zero plays");
            require(CatalogText.count(null, "list.unit.tracks").isEmpty(), "Missing count");
            require(CatalogText.count(-1, "list.unit.tracks").isEmpty(), "Unknown count");
        } finally {
            I18n.setConfiguredLanguageIndex(original);
            graphics.dispose();
        }
    }

    private static void require(boolean valid, String message) {
        if (!valid) throw new AssertionError(message);
    }
}
