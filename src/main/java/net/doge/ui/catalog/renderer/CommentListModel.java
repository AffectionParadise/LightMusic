package net.doge.ui.catalog.renderer;

import net.doge.catalog.model.NetCommentInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.infra.log.LogUtil;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.typography.Fonts;
import net.doge.ui.typography.SwingText;
import net.doge.ui.widget.list.CustomList;

import javax.swing.*;
import java.awt.*;
import java.awt.font.FontRenderContext;
import java.awt.font.LineBreakMeasurer;
import java.awt.font.TextLayout;
import java.util.ArrayList;
import java.util.BitSet;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CancellationException;
import java.util.concurrent.ExecutionException;

import static net.doge.infra.image.ScaleUtil.scale;

// 每页评论同时持有排版结果，Swing 测量行高时只读取已完成的行。
public final class CommentListModel extends AbstractListModel<NetCommentInfo> {
    private final BitSet expanded = new BitSet();
    private List<NetCommentInfo> items;
    private List<Body> bodies;
    private int width;
    private Font font;
    private SwingWorker<List<Body>, Void> pending;
    private Timer animation;
    public final Integer total;
    public final String cursor;

    // 随评论请求在工作线程完成首轮排版，字体上下文和可用宽度由界面线程提供。
    public CommentListModel(CommonResult<NetCommentInfo> result, int width, Font font, FontRenderContext context) {
        items = result.data;
        total = result.total;
        cursor = result.cursor;
        this.width = width;
        this.font = font;
        bodies = layout(items, width, font, context, expanded, Collections.emptyList());
    }

    @Override
    public int getSize() {
        return items.size();
    }

    @Override
    public NetCommentInfo getElementAt(int index) {
        return items.get(index);
    }

    // 退出页面后丢弃未交付的换行结果。
    public void clear() {
        if (pending != null) pending.cancel(true);
        pending = null;
        stopAnimation();
        int count = getSize();
        items = Collections.emptyList();
        bodies = Collections.emptyList();
        expanded.clear();
        if (count > 0) fireIntervalRemoved(this, 0, count - 1);
    }

    // 布局尚未取得真实宽度时沿用预排版结果，避免按单字宽度重排整页。
    Body body(CustomList<?> list, int index) {
        int current = list.getFixedCellWidth();
        if (current > 1 && (current != width || font != Fonts.NAVIGATION)) reflow(list);
        return bodies.get(index);
    }

    // 只为用户展开的长评论补排剩余正文。
    void toggle(CustomList<?> list, int index) {
        expanded.flip(index);
        reflow(list);
    }

    // 连续缩放或点击时只接收最后一次排版，完成前保留上一帧的正文和行高。
    private void reflow(CustomList<?> list) {
        if (pending != null) pending.cancel(true);
        int target = width = Math.max(1, list.getFixedCellWidth());
        Font face = font = Fonts.NAVIGATION;
        FontRenderContext context = list.getFontMetrics(face).getFontRenderContext();
        BitSet open = (BitSet) expanded.clone();
        List<NetCommentInfo> rows = items;
        List<Body> previous = bodies;
        pending = new SwingWorker<List<Body>, Void>() {
            @Override
            protected List<Body> doInBackground() {
                return layout(rows, target, face, context, open, previous);
            }

            @Override
            protected void done() {
                if (pending != this || isCancelled() || list.getModel() != CommentListModel.this) return;
                pending = null;
                try {
                    applyLayout(list, get());
                } catch (InterruptedException e) {
                    Thread.currentThread().interrupt();
                } catch (ExecutionException e) {
                    LogUtil.error("评论排版失败", e.getCause());
                }
            }
        };
        pending.execute();
    }

    // 后台只测量换行。切换展开状态或滚动条出现导致重排时，从当前可见高度继续。
    private void applyLayout(CustomList<?> list, List<Body> next) {
        boolean animate = list.isShowing() && !ThemeManager.reduceMotion && !CustomList.isReduceMotion();
        long now = System.nanoTime();
        int first = next.size(), last = -1;
        for (int i = 0; i < next.size(); i++) {
            Body old = bodies.get(i), body = next.get(i);
            if (old == body) continue;
            if (animate && (old.expanded != body.expanded || old.moving())) body.start(old, now);
            if (body.moving() && animation == null) {
                animation = new Timer(15, e -> step(list));
                animation.start();
            }
            first = Math.min(first, i);
            last = i;
        }
        bodies = next;
        if (last >= 0) fireContentsChanged(this, first, last);
    }

    // 一页共用一个时钟，同一帧只更新一次变动的行区间。
    private void step(CustomList<?> list) {
        boolean finish = list.getModel() != this || !list.isShowing()
                || ThemeManager.reduceMotion || CustomList.isReduceMotion();
        long now = System.nanoTime();
        int first = bodies.size(), last = -1;
        boolean moving = false;
        for (int i = 0; i < bodies.size(); i++) {
            Body body = bodies.get(i);
            if (!body.moving()) continue;
            int height = body.height;
            body.step(now, finish);
            moving |= body.moving();
            if (height == body.height) continue;
            first = Math.min(first, i);
            last = i;
        }
        if (!moving) stopAnimation();
        if (last >= 0 && list.getModel() == this) fireContentsChanged(this, first, last);
    }

    private void stopAnimation() {
        if (animation != null) animation.stop();
        animation = null;
    }

    // 按行复用内容、字体、宽度和展开状态一致的结果。
    private static List<Body> layout(List<NetCommentInfo> rows, int width, Font font, FontRenderContext context,
                                     BitSet expanded, List<Body> previous) {
        List<Body> result = new ArrayList<>(rows.size());
        for (int i = 0; i < rows.size(); i++) {
            if (Thread.currentThread().isInterrupted()) throw new CancellationException();
            NetCommentInfo info = rows.get(i);
            int available = Math.max(scale(24), width - start(info) - scale(18));
            Body old = previous.isEmpty() ? null : previous.get(i);
            boolean open = expanded.get(i);
            if (old != null && old.width == available && old.font == font && (!open || old.expanded))
                result.add(old.expanded == open ? old : new Body(old));
            else result.add(new Body(info.getContent(), available, font, context, open));
        }
        return result;
    }

    // 回复的缩进同时用于头像定位和正文宽度计算。
    static int start(NetCommentInfo info) {
        return scale(info.isSub() ? 98 : 64);
    }

    // 折叠时第六行仅用于判断是否显示展开入口。
    static final class Body {
        private static final int PREVIEW = 5;
        static final int STEP = scale(23);
        final List<TextLayout> lines = new ArrayList<>();
        private List<TextLayout> visible = lines;
        private int from;
        private long started;
        int height;
        final int width;
        final Font font;
        final boolean expanded;

        // 收起时复用原有前五行和判长行，动画结束后即可释放全文。
        private Body(Body full) {
            width = full.width;
            font = full.font;
            expanded = false;
            lines.addAll(full.lines.subList(0, Math.min(PREVIEW + 1, full.lines.size())));
            height = count() * STEP;
        }

        Body(String content, int width, Font font, FontRenderContext context, boolean expanded) {
            this.width = width;
            this.font = font;
            this.expanded = expanded;
            String source = content == null ? "" : content;
            paragraphs:
            for (String paragraph : source.split("\\r\\n|[\\r\\n]", expanded ? -1 : PREVIEW + 2)) {
                if (paragraph.isEmpty()) paragraph = " ";
                LineBreakMeasurer measurer = new LineBreakMeasurer(SwingText.attributed(paragraph, font).getIterator(), context);
                while (measurer.getPosition() < paragraph.length()) {
                    if (Thread.currentThread().isInterrupted()) throw new CancellationException();
                    int before = measurer.getPosition();
                    TextLayout line = measurer.nextLayout(width);
                    if (line == null || measurer.getPosition() <= before) break;
                    lines.add(line);
                    if (!expanded && longText()) break paragraphs;
                }
            }
            height = count() * STEP;
        }

        private void start(Body old, long now) {
            if (old.height == height) return;
            if (!expanded) visible = old.visible;
            if (old.moving() && expanded == old.expanded && count() == old.count()) {
                started = old.started;
                from = old.from;
                height = old.height;
            } else {
                started = now;
                from = height = Math.min(old.height, visible.size() * STEP);
            }
        }

        private boolean moving() {
            return started != 0;
        }

        private void step(long now, boolean finish) {
            double t = (now - started) / 220_000_000d;
            int target = count() * STEP;
            if (finish || t >= 1) {
                started = 0;
                height = target;
                visible = lines;
            } else height = from + (int) Math.round((target - from) * t * t * (3 - 2 * t));
        }

        TextLayout line(int index) {
            return visible.get(index);
        }

        int count() {
            return expanded ? lines.size() : Math.min(PREVIEW, lines.size());
        }

        boolean longText() {
            return lines.size() > PREVIEW;
        }
    }
}
