package net.doge.ui.playback;

import net.doge.infra.image.ScaleUtil;

import java.awt.*;

/**
 * 为同一组播放控件计算悬浮底栏和左侧播放区的布局。
 */
public final class PlaybackBarLayout {
    private static final int CARD = 0;
    private static final int TRANSPORT = 1;
    private static final int PROGRESS = 2;
    private static final int LYRICS = 3;
    private static final int VOLUME = 4;
    private final int gap = ScaleUtil.scale(7);
    private final int detailGap = ScaleUtil.scale(5);

    // Folia 底栏收至仍能单行显示标题、进度及全部按钮的宽度
    public int compactWidth(Container bar) {
        Insets insets = bar.getInsets();
        int side = Math.max(bar.getComponent(CARD).getMinimumSize().width, preferred(bar, LYRICS).width);
        int middle = Math.max(centerMinimum(bar), ScaleUtil.scale(226));
        return insets.left + insets.right + 2 * (side + gap) + middle;
    }

    // 为窄窗口预留分行所需的底栏高度
    public int dockHeight(Container bar, int width) {
        Insets insets = bar.getInsets();
        Dimension card = preferred(bar, CARD), lyrics = preferred(bar, LYRICS);
        Dimension transport = preferred(bar, TRANSPORT), progress = preferred(bar, PROGRESS);
        int sideHeight = Math.max(card.height, lyrics.height);
        int centerHeight = transport.height + ScaleUtil.scale(2) + progress.height;
        boolean wrapped = dockWraps(bar, width - insets.left - insets.right, lyrics);
        int rowHeight = wrapped ? sideHeight + gap + centerHeight : Math.max(sideHeight, centerHeight);
        return rowHeight + insets.top + insets.bottom;
    }

    // 左侧控制区按进度、主控制、歌词和音量辅助工具的顺序排列
    public int sidebarHeight(Container bar) {
        return preferred(bar, PROGRESS).height + preferred(bar, TRANSPORT).height
                + preferred(bar, LYRICS).height + 2 * detailGap + 2 * ScaleUtil.scale(7);
    }

    // 返回每个控件组在底栏内的局部位置
    public Rectangle[] dockBounds(Container bar, int width, int height) {
        Insets insets = bar.getInsets();
        int innerWidth = Math.max(0, width - insets.left - insets.right);
        int innerHeight = Math.max(0, height - insets.top - insets.bottom);
        Dimension card = preferred(bar, CARD), lyrics = preferred(bar, LYRICS);
        Dimension transport = preferred(bar, TRANSPORT), progress = preferred(bar, PROGRESS);
        boolean wrapped = dockWraps(bar, innerWidth, lyrics);
        int sideWidth = Math.min(Math.max(card.width, lyrics.width), (innerWidth - centerMinimum(bar)) / 2 - gap);
        int centerWidth = Math.min(Math.max(transport.width, progress.width),
                wrapped ? innerWidth : innerWidth - 2 * (sideWidth + gap));
        int centerHeight = transport.height + ScaleUtil.scale(2) + progress.height;
        int sidesHeight = wrapped ? Math.max(card.height, lyrics.height) : innerHeight;
        int centerX = insets.left + (innerWidth - centerWidth) / 2;
        int centerY = insets.top + (wrapped ? sidesHeight + gap : (innerHeight - centerHeight) / 2);
        int lyricsWidth = Math.min(lyrics.width, innerWidth);
        int cardWidth = Math.min(card.width, wrapped ? Math.max(0, innerWidth - lyricsWidth - gap) : sideWidth);
        return new Rectangle[]{
                new Rectangle(insets.left, insets.top + (sidesHeight - card.height) / 2, cardWidth, card.height),
                new Rectangle(centerX, centerY, centerWidth, transport.height),
                new Rectangle(centerX, centerY + transport.height + ScaleUtil.scale(2), centerWidth, progress.height),
                new Rectangle(insets.left + innerWidth - lyricsWidth, insets.top + (sidesHeight - lyrics.height) / 2,
                        lyricsWidth, lyrics.height),
                new Rectangle(centerX + centerWidth / 2, centerY + centerHeight, 0, 0)
        };
    }

    // 返回每个控件组在封面下方的位置，曲目信息交给封面区展示
    public Rectangle[] sidebarBounds(Container bar, int width) {
        int padding = ScaleUtil.scale(8);
        int innerWidth = Math.max(0, width - 2 * padding);
        Dimension transport = preferred(bar, TRANSPORT), progress = preferred(bar, PROGRESS);
        Dimension lyrics = preferred(bar, LYRICS), volume = preferred(bar, VOLUME);
        int progressY = ScaleUtil.scale(7);
        int transportY = progressY + progress.height + detailGap;
        int toolsY = transportY + transport.height + detailGap;
        int toolPadding = Math.min(padding, Math.max(0, (width - lyrics.width - volume.width - detailGap) / 2));
        int toolWidth = Math.max(0, width - 2 * toolPadding);
        int lyricsWidth = Math.min(lyrics.width, toolWidth);
        int volumeWidth = Math.min(volume.width, Math.max(0, toolWidth - lyricsWidth - detailGap));
        return new Rectangle[]{
                new Rectangle(padding, progressY, 0, 0),
                new Rectangle(0, transportY, width, transport.height),
                new Rectangle(padding, progressY, innerWidth, progress.height),
                new Rectangle(toolPadding, toolsY, lyricsWidth, lyrics.height),
                new Rectangle(toolPadding + toolWidth - volumeWidth, toolsY, volumeWidth, lyrics.height)
        };
    }

    // 进度条和播放按钮交换上下顺序时，沿左右两侧错开
    public void separateCrossingGroups(Rectangle[] groups, int width, int offset) {
        Rectangle progress = groups[PROGRESS];
        Rectangle transport = groups[TRANSPORT];
        progress.x = Math.max(0, progress.x - offset);
        transport.x = Math.min(width - transport.width, transport.x + offset);
    }

    private Dimension preferred(Container bar, int group) {
        return bar.getComponent(group).getPreferredSize();
    }

    private int centerMinimum(Container bar) {
        return Math.max(bar.getComponent(TRANSPORT).getMinimumSize().width,
                bar.getComponent(PROGRESS).getMinimumSize().width);
    }

    // 标题与状态在侧栏可用宽度内截断，只在各组的最小宽度也排不下时分行
    private boolean dockWraps(Container bar, int width, Dimension lyrics) {
        int minimumSide = Math.max(bar.getComponent(CARD).getMinimumSize().width, lyrics.width);
        return width < 2 * (minimumSide + gap) + centerMinimum(bar);
    }
}
