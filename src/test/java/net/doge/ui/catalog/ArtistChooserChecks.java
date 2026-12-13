package net.doge.ui.catalog;

import net.doge.catalog.model.ArtistCredits;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.ui.UIPreProcessor;
import net.doge.ui.catalog.renderer.MusicListRenderer;
import net.doge.ui.widget.list.CustomList;
import net.doge.ui.widget.list.ListAction;
import net.doge.ui.widget.list.MusicColumnLayout;
import net.doge.ui.widget.menu.CustomPopupMenu;

import javax.swing.*;
import java.awt.*;
import java.util.concurrent.atomic.AtomicReference;

import static net.doge.infra.image.ScaleUtil.scale;

// 检查选择器、旧歌单中的首个 ID、宽窄两种列表的歌手点击区域。
public final class ArtistChooserChecks {
    public static void main(String[] args) throws Exception {
        UIPreProcessor.process();
        SwingUtilities.invokeAndWait(() -> {
            AtomicReference<ArtistCredits> chosen = new AtomicReference<>();
            ArtistChooser.choose(new JPanel(), "AC/DC", "13", false, chosen::set);
            if (!"13".equals(chosen.get().ids)) throw new AssertionError("single");
            ArtistCredits group = new ArtistCredits("A、B、C", "11、、33");
            CustomPopupMenu menu = ArtistChooser.menu(null, group.entries(), false, chosen::set);
            if (menu.getComponentCount() != 3) throw new AssertionError("missing entries");
            ((JMenuItem) menu.getComponent(1)).doClick(0);
            if (!chosen.get().ids.isEmpty() || !"B".equals(chosen.get().names)) throw new AssertionError("no ID");
            ((JMenuItem) menu.getComponent(2)).doClick(0);
            if (!"33".equals(chosen.get().ids) || !"C".equals(chosen.get().names)) throw new AssertionError("third");
            menu = ArtistChooser.menu(null, new ArtistCredits("A、B", "11").entries(), true, chosen::set);
            ((JMenuItem) menu.getComponent(1)).doClick(0);
            if (!chosen.get().ids.isEmpty() || !"B".equals(chosen.get().names)) throw new AssertionError("legacy");
            menu = ArtistChooser.menu(null, new ArtistCredits("A、B", "11、22").entries(), false, chosen::set);
            ((JMenuItem) menu.getComponent(1)).doClick(0);
            if (!"22".equals(chosen.get().ids) || !"B".equals(chosen.get().names)) throw new AssertionError("second");
            NetMusicInfo song = new NetMusicInfo();
            song.setArtist("Artist A、Artist B");
            song.setArtistId("1、2");
            MusicListRenderer renderer = new MusicListRenderer(null);
            CustomList<NetMusicInfo> list = new CustomList<>();
            for (int width : new int[]{500, 950}) {
                int height = scale(64);
                list.setFixedCellHeight(height);
                list.setFixedCellWidth(scale(width));
                MusicColumnLayout columns = new MusicColumnLayout(scale(width), height);
                int y = height / 2 + scale(11);
                Rectangle box = columns.stacked ? columns.title : columns.artist;
                boolean found = false;
                for (int x = box.x; x < box.x + box.width && !found; x++)
                    found = renderer.actionAt(list, 0, song, new Point(x, y)) == ListAction.ARTIST;
                if (!found) throw new AssertionError("Artist hit " + width);
            }
        });
    }
}
