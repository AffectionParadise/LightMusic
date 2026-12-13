package net.doge.ui.catalog.renderer;

import net.doge.catalog.model.NetCommentInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.ui.UIPreProcessor;
import net.doge.ui.typography.Fonts;
import net.doge.ui.widget.list.CustomList;
import net.doge.ui.widget.list.ListAction;

import javax.swing.*;
import java.awt.*;
import java.awt.font.FontRenderContext;
import java.util.Arrays;
import java.util.Collections;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicBoolean;

import static net.doge.infra.image.ScaleUtil.scale;
import static net.doge.ui.catalog.renderer.CommentListModel.Body.STEP;

// 检查评论的折叠预览、快速缩放、展开及换页期间的异步结果归属。
public final class CommentListChecks {
    private static CustomList<NetCommentInfo> list;
    private static FontRenderContext context;

    public static void main(String[] args) throws Exception {
        UIPreProcessor.process();
        SwingUtilities.invokeAndWait(() -> {
            list = new CustomList<NetCommentInfo>() {
                @Override
                public boolean isShowing() {
                    return true;
                }
            };
            list.setCellRenderer(new NetCommentListRenderer());
            list.setSize(800, 500);
            context = list.getFontMetrics(Fonts.NAVIGATION).getFontRenderContext();
        });
        NetCommentInfo shortText = new NetCommentInfo();
        shortText.setContent("一\r\n二\n三\r四\n五");
        NetCommentInfo longText = new NetCommentInfo();
        longText.setSub(true);
        longText.setContent(String.join("\n", Collections.nCopies(80, "评论 🙂 comment")));
        CommentListModel page = new CommentListModel(new CommonResult<>(Arrays.asList(shortText, longText), 2),
                800, Fonts.NAVIGATION, context);
        AtomicBoolean opening = new AtomicBoolean(), closing = new AtomicBoolean();
        CountDownLatch reduced = new CountDownLatch(1);
        CountDownLatch expanded = new CountDownLatch(1);
        CountDownLatch collapsed = new CountDownLatch(1);
        SwingUtilities.invokeAndWait(() -> {
            list.setModel(page);
            check(!page.body(list, 0).longText() && page.body(list, 0).count() == 5, "five explicit lines");
            check(page.body(list, 1).count() == 5 && page.body(list, 1).lines.size() == 6, "preview limit");
            page.addListDataListener(new javax.swing.event.ListDataListener() {
                public void intervalAdded(javax.swing.event.ListDataEvent e) {
                }

                public void intervalRemoved(javax.swing.event.ListDataEvent e) {
                }

                public void contentsChanged(javax.swing.event.ListDataEvent e) {
                    check(SwingUtilities.isEventDispatchThread(), "layout delivered off EDT");
                    CommentListModel.Body body = page.body(list, 1);
                    if (CustomList.isReduceMotion()) {
                        check(body.expanded && body.height == 80 * STEP, "reduced motion must skip intermediate frames");
                        reduced.countDown();
                    } else if (body.height > 5 * STEP && body.height < 80 * STEP) {
                        (body.expanded ? opening : closing).set(true);
                        check(body.line((body.height - 1) / STEP) != null, "missing partially visible line");
                        NetCommentListRenderer renderer = (NetCommentListRenderer) list.getCellRenderer();
                        Point control = new Point(CommentListModel.start(longText) + 1, scale(36) + body.height + 1);
                        check(renderer.actionAt(list, 1, longText, control) == ListAction.EXPAND, "moving expand target");
                    } else if (body.expanded && body.height == 80 * STEP) expanded.countDown();
                    else if (expanded.getCount() == 0 && !body.expanded && body.height == 5 * STEP)
                        collapsed.countDown();
                }
            });
            list.setSize(1, 500);
            list.getPreferredSize();
            list.setSize(500, 500);
            list.getPreferredSize();
            list.setSize(800, 500);
            list.getPreferredSize();
            page.toggle(list, 1);
        });
        check(expanded.await(5, TimeUnit.SECONDS) && opening.get(), "missing expand transition");
        SwingUtilities.invokeAndWait(() -> {
            check(page.body(list, 1).count() == 80, "wrong width or incomplete text");
            page.toggle(list, 1);
        });
        check(collapsed.await(5, TimeUnit.SECONDS) && closing.get(), "missing collapse transition");
        SwingUtilities.invokeAndWait(() -> {
            check(page.body(list, 1).count() == 5 && page.body(list, 1).lines.size() == 6, "collapsed height");
            CustomList.setReduceMotion(true);
            page.toggle(list, 1);
        });
        check(reduced.await(5, TimeUnit.SECONDS), "reduced motion timeout");
        SwingUtilities.invokeAndWait(() -> {
            CustomList.setReduceMotion(false);
            page.toggle(list, 1);
            page.clear();
            check(page.getSize() == 0, "page not cleared");
        });
    }

    private static void check(boolean result, String message) {
        if (!result) throw new AssertionError(message);
    }
}
