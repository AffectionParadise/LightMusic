package net.doge.ui.widget.list.renderer.base;

import net.doge.catalog.model.NetArtistInfo;
import net.doge.catalog.model.NetUserInfo;
import net.doge.catalog.model.NetPlaylistInfo;
import net.doge.i18n.I18n;
import net.doge.ui.catalog.CatalogText;
import net.doge.ui.catalog.renderer.ItemRecommendListRenderer;
import net.doge.ui.catalog.renderer.NetArtistListRenderer;
import net.doge.ui.catalog.renderer.NetUserListRenderer;
import net.doge.ui.catalog.renderer.NetPlaylistListRenderer;
import net.doge.ui.theme.color.ColorContrast;
import net.doge.ui.widget.list.renderer.base.CoverListCellRenderer.Card;

import java.awt.*;
import java.awt.image.BufferedImage;
import java.util.Arrays;

// 验证卡片不保留空字段、播放量不挤占文字行，中英文均按实际宽度换行。
public final class CardMetadataChecks {
    public static void main(String[] args) {
        Graphics2D graphics = new BufferedImage(1, 1, BufferedImage.TYPE_INT_ARGB).createGraphics();
        int original = I18n.getConfiguredLanguageIndex();
        try {
            genderColors();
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
            CoverListCellRenderer users = new NetUserListRenderer();
            CoverListCellRenderer mixed = new ItemRecommendListRenderer();
            NetUserInfo user = new NetUserInfo();
            for (String gender : new String[]{"♂ 男", " 男 ", "Male", "♀ 女", "女", "female", "保密", "未知", null}) {
                user.setGender(gender);
                artist.setGender(gender);
                Card card = users.describe(user);
                String expected = Arrays.asList("♂ 男", " 男 ", "Male").contains(gender) ? "social.male"
                        : Arrays.asList("♀ 女", "女", "female").contains(gender) ? "social.female" : null;
                require(java.util.Objects.equals(expected, card.titleIcon), "User icon " + gender);
                require(java.util.Objects.equals(expected, artistRenderer.describe(artist).titleIcon), "Artist icon " + gender);
                require(java.util.Objects.equals(expected, mixed.describe(artist).titleIcon)
                        && java.util.Objects.equals(expected, mixed.describe(user).titleIcon), "Mixed list " + gender);
                require(card.rows(metrics, 120, 2)[0] == null, "Gender in text rows");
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

    // 深浅主题和选中背景上都保持可区分的色相，普通图标仍使用原文字色。
    private static void genderColors() {
        for (Color bg : new Color[]{Color.WHITE, Color.BLACK, new Color(0x777777), new Color(0x325780), new Color(0xF4DDED)}) {
            Color male = ListCellView.suffixColor("social.male", bg, Color.GRAY);
            Color female = ListCellView.suffixColor("social.female", bg, Color.GRAY);
            require(male.getBlue() > male.getRed() && female.getRed() > female.getBlue(), "Gender hues");
            require(ColorContrast.ratio(male, bg) >= 3 && ColorContrast.ratio(female, bg) >= 3, "Icon contrast");
            require(ListCellView.suffixColor("action.open", bg, Color.GRAY) == Color.GRAY, "Unrelated icon");
        }
    }

    private static void require(boolean valid, String message) {
        if (!valid) throw new AssertionError(message);
    }
}
