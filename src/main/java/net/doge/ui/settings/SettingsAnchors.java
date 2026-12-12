package net.doge.ui.settings;

import net.doge.ui.widget.base.SlidingUnderline;
import net.doge.ui.widget.scrollpane.CustomScrollPane;

import java.awt.*;
import java.util.function.BiConsumer;
import javax.swing.*;

// 锚点滚动、选中跟随和卡片强调共享同一套生命周期。
final class SettingsAnchors {
    private static final long ANCHOR_SCROLL_DURATION_NANOS = 300_000_000L;
    private static final long CARD_EMPHASIS_RISE_NANOS = 90_000_000L;
    private static final long CARD_EMPHASIS_HOLD_NANOS = 180_000_000L;
    private static final long CARD_EMPHASIS_FADE_NANOS = 530_000_000L;
    private final Timer anchorScrollTimer = new Timer(15, e -> updateAnchorScroll());
    private final Timer cardEmphasisTimer = new Timer(15, e -> updateCardEmphasis());
    private SettingsCard scrollTarget;
    private long anchorScrollStart;
    private int anchorStartY;
    private int anchorScrollY;
    private SettingsCard emphasizedCard;
    private long cardEmphasisStart;

    private final CustomScrollPane settingsScrollPane;
    private final SlidingUnderline anchorUnderline;
    private final Runnable validateLayout;
    private final BiConsumer<SettingsPage, Rectangle> onVisible;
    private SettingsPage currentPage;

    SettingsAnchors(CustomScrollPane scroll, SlidingUnderline underline, Runnable validateLayout,
                    BiConsumer<SettingsPage, Rectangle> onVisible) {
        settingsScrollPane = scroll;
        anchorUnderline = underline;
        this.validateLayout = validateLayout;
        this.onVisible = onVisible;
        settingsScrollPane.getViewport().addChangeListener(e -> updateActiveAnchor());
        settingsScrollPane.addMouseWheelListener(e -> {
            if (scrollTarget == null) return;
            stopAnchorScroll();
            updateActiveAnchor();
        });
        settingsScrollPane.getVerticalScrollBar().addAdjustmentListener(e -> {
            if (scrollTarget == null || e.getValue() == anchorScrollY) return;
            stopAnchorScroll();
            SwingUtilities.invokeLater(this::updateActiveAnchor);
        });
    }

    void activate(SettingsPage page) {
        stop();
        currentPage = page;
    }

    void stop() {
        stopAnchorScroll();
        stopCardEmphasis();
    }

    // 从当前滚动位置开始定位，连续点击时可直接切换目标
    void jumpToCard(SettingsCard card) {
        if (!card.isVisible() || card.getParent() != settingsScrollPane.getViewportView()) return;
        validateLayout.run();
        settingsScrollPane.stopWheelScrolling();
        stopCardEmphasis();
        anchorStartY = anchorScrollY = settingsScrollPane.getVBarValue();
        if (anchorStartY == getAnchorPosition(card)) {
            stopAnchorScroll();
            updateActiveAnchor();
            startCardEmphasis(card);
            return;
        }
        scrollTarget = card;
        selectAnchor(card);
        anchorScrollStart = System.nanoTime();
        anchorScrollTimer.restart();
    }

    // 每帧按真实耗时缓入缓出，到达时对齐卡片顶部
    private void updateAnchorScroll() {
        SettingsCard card = scrollTarget;
        if (card == null) return;
        double progress = Math.min(1.0, (double) (System.nanoTime() - anchorScrollStart) / ANCHOR_SCROLL_DURATION_NANOS);
        double eased = progress * progress * (3.0 - 2.0 * progress);
        int destination = getAnchorPosition(card);
        anchorScrollY = anchorStartY + (int) Math.round((destination - anchorStartY) * eased);
        settingsScrollPane.setVBarValue(anchorScrollY);
        if (progress == 1.0 && scrollTarget == card) {
            stopAnchorScroll();
            updateActiveAnchor();
            startCardEmphasis(card);
        }
    }

    // 限制锚点位置，避免布局变化后超出滚动范围
    int getAnchorPosition(SettingsCard card) {
        JScrollBar bar = settingsScrollPane.getVerticalScrollBar();
        int position = card.getY() - currentPage.content.getInsets().top;
        return Math.max(bar.getMinimum(), Math.min(position, bar.getMaximum() - bar.getVisibleAmount()));
    }

    // 清除滚动目标，由调用方在视口就绪后同步选中项
    private void stopAnchorScroll() {
        if (scrollTarget == null) return;
        anchorScrollTimer.stop();
        scrollTarget = null;
    }

    // 到达锚点后单独强调目标卡片的边缘
    private void startCardEmphasis(SettingsCard card) {
        emphasizedCard = card;
        cardEmphasisStart = System.nanoTime();
        cardEmphasisTimer.restart();
    }

    // 边框亮起后停留片刻，再平滑渐隐
    private void updateCardEmphasis() {
        if (emphasizedCard == null) return;
        long elapsed = System.nanoTime() - cardEmphasisStart;
        long fadeElapsed = Math.max(0L, elapsed - CARD_EMPHASIS_RISE_NANOS - CARD_EMPHASIS_HOLD_NANOS);
        if (fadeElapsed >= CARD_EMPHASIS_FADE_NANOS) {
            stopCardEmphasis();
            return;
        }
        float intensity = elapsed < CARD_EMPHASIS_RISE_NANOS
                ? (float) elapsed / CARD_EMPHASIS_RISE_NANOS
                : 1f - (float) fadeElapsed / CARD_EMPHASIS_FADE_NANOS;
        emphasizedCard.surface.setEmphasis(intensity * intensity * (3f - 2f * intensity));
    }

    // 清除上一次定位的边框状态
    private void stopCardEmphasis() {
        if (emphasizedCard == null) return;
        cardEmphasisTimer.stop();
        emphasizedCard.surface.setEmphasis(0f);
        emphasizedCard = null;
    }

    // 随视口位置更新指示线，并在缓存详情进入视口时读取统计
    void updateActiveAnchor() {
        if (currentPage == null || settingsScrollPane.getViewportView() != currentPage.content) return;
        Rectangle visible = settingsScrollPane.getViewport().getViewRect();
        onVisible.accept(currentPage, visible);
        // 自动跳转期间保持目标选中，避免经过的锚点抢占指示线
        if (scrollTarget != null) return;
        int top = visible.y + currentPage.content.getInsets().top;
        SettingsCard active = null;
        for (SettingsCard card : currentPage.cards) {
            if (!card.isVisible()) continue;
            if (active != null && (card.getHeight() == 0 || card.getY() > top)) break;
            active = card;
        }
        selectAnchor(active);
    }

    // 锚点文字状态独立过渡，底部指示线在组内移动
    private void selectAnchor(SettingsCard active) {
        for (SettingsCard card : currentPage.cards) card.anchor.setSelected(card == active);
        anchorUnderline.select(active == null ? null : active.anchor);
    }
}
