package net.doge.ui;

import net.doge.ui.theme.ThemeManager;
import net.doge.ui.widget.list.CustomList;
import net.doge.ui.widget.list.MusicColumnLayout;
import net.doge.ui.widget.list.ListLayoutMetrics;
import net.doge.ui.widget.list.renderer.base.ListCellView;
import net.doge.ui.widget.menu.CustomMenuItem;
import net.doge.ui.widget.menu.ui.CustomMenuItemUI;

import javax.swing.*;
import java.awt.*;
import java.awt.event.MouseEvent;
import java.awt.image.BufferedImage;
import java.util.Arrays;
import java.util.concurrent.CompletableFuture;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

import static net.doge.infra.image.ScaleUtil.scale;

// 使用真实 Swing 选区事件和离屏绘制验证动画，测试期间无需打开窗口。
public final class SelectionMotionChecks {
    private static final class Rows extends CustomList<String> {
        boolean visible;

        @Override
        public boolean isShowing() {
            return visible;
        }

        @Override
        public boolean hasFocus() {
            return visible;
        }

        float opacity(int i) {
            return selection(i, isSelectedIndex(i));
        }

        // 直接读取行背景中心像素，排除只推进计时却没有绘制过渡的情况。
        int alpha(int i) {
            Component row = getCellRenderer().getListCellRendererComponent(this, getModel().getElementAt(i),
                    i, isSelectedIndex(i), false);
            row.setSize(160, 48);
            BufferedImage image = new BufferedImage(160, 48, BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = image.createGraphics();
            row.paint(g);
            g.dispose();
            return image.getRGB(80, 24) >>> 24;
        }

        void mouse(int id, int index) {
            Rectangle r = getCellBounds(index, index);
            int x = r.width / 2, y = r.y + r.height / 2;
            boolean released = id == MouseEvent.MOUSE_RELEASED;
            dispatchEvent(new MouseEvent(this, id, System.currentTimeMillis(),
                    released ? 0 : MouseEvent.BUTTON1_DOWN_MASK, x, y, x, y, 1, false,
                    id == MouseEvent.MOUSE_DRAGGED ? MouseEvent.NOBUTTON : MouseEvent.BUTTON1));
        }
    }

    private static final class Item extends CustomMenuItem {
        @Override
        public boolean isShowing() {
            return true;
        }

        // 关闭文字抗锯齿，明确区分文字像素与半透明悬停背景。
        int[] pixels() {
            BufferedImage image = new BufferedImage(getWidth(), getHeight(), BufferedImage.TYPE_INT_ARGB);
            Graphics2D g = image.createGraphics();
            g.setRenderingHint(RenderingHints.KEY_TEXT_ANTIALIASING, RenderingHints.VALUE_TEXT_ANTIALIAS_OFF);
            paint(g);
            g.dispose();
            return image.getRGB(0, 0, getWidth(), getHeight(), null, 0, getWidth());
        }
    }

    private static void require(boolean condition, String detail) {
        if (!condition) throw new AssertionError(detail);
    }

    public static void main(String[] args) throws Exception {
        UIPreProcessor.process();
        new SelectionMotionChecks().run();
    }

    private Rows list;
    private Item item;
    private int[] normal;
    private int selectedAlpha;

    // 在大列表中途反向切换，刷新缩略图也不能打断动画或丢失锚点。
    private void density() throws Exception {
        JViewport port = new JViewport();
        int standard = scale(56), compact = scale(42), row = 701;
        CountDownLatch complete = new CountDownLatch(1);
        CompletableFuture<Boolean> reverse = new CompletableFuture<>();
        SwingUtilities.invokeAndWait(() -> {
            list.visible = false;
            list.setListData(new String[2000]);
            port.setSize(scale(900), scale(270));
            list.setSize(port.getSize());
            port.setView(list);
            port.doLayout();
            list.setSelectedIndices(new int[]{row + 1, row + 3});
            port.setViewPosition(new Point(0, row * standard + 5));
            list.addPropertyChangeListener("fixedCellHeight", e -> {
                int h = (int) e.getNewValue();
                if (h > compact && h < standard && !reverse.isDone()) {
                    SwingUtilities.invokeLater(() -> {
                        if (reverse.isDone()) return;
                        int current = list.getFixedCellHeight();
                        list.refreshMetrics();
                        boolean stable = list.getFixedCellHeight() == current && port.getViewPosition().y == row * current + 5;
                        list.setCompact(false);
                        reverse.complete(stable && list.getFixedCellHeight() == current);
                    });
                } else if (h == standard) complete.countDown();
            });
            list.visible = true;
            list.setCompact(true);
            require(list.getFixedCellHeight() == standard, "density snapped");
        });
        require(reverse.get(2, TimeUnit.SECONDS) && complete.await(2, TimeUnit.SECONDS), "density reversal or anchor jumped");
        SwingUtilities.invokeAndWait(() -> {
            require(port.getViewPosition().y == row * standard + 5, "lost position on reversal");
            require(Arrays.equals(list.getSelectedIndices(), new int[]{row + 1, row + 3}), "density changed selection");
            boolean global = ThemeManager.reduceMotion;
            try {
                ThemeManager.reduceMotion = true;
                list.setCompact(true);
                require(!CustomList.isReduceMotion() && list.getFixedCellHeight() == compact, "global override");
                require(port.getViewPosition().y == row * compact + 5, "compact anchor");
                ThemeManager.reduceMotion = false;
                CustomList.setReduceMotion(true);
                list.setCompact(false);
                require(list.getFixedCellHeight() == standard && port.getViewPosition().y == row * standard + 5, "standard anchor");
                int narrow = scale(520);
                port.setSize(narrow, port.getHeight());
                port.doLayout();
                list.setCompact(true);
                MusicColumnLayout columns = new MusicColumnLayout(narrow, list.getFixedCellHeight());
                require(columns.stacked && columns.cover.width == 0 && columns.title.height == scale(56), "narrow compact");
                list.visible = false;
                CustomList.setReduceMotion(false);
                list.setCompact(false);
                require(list.getFixedCellHeight() == scale(64), "hidden transition");
            } finally {
                ThemeManager.reduceMotion = global;
                CustomList.setReduceMotion(false);
            }
        });
    }

    private void run() throws Exception {
        SwingUtilities.invokeAndWait(() -> {
            list = new Rows();
            list.setListData(new String[]{"A", "B", "C", "D"});
            list.setSize(400, 500);
            list.setCellRenderer(new ListCellView() {
                @Override
                public ListLayoutMetrics metrics(CustomList<?> list) {
                    return ListLayoutMetrics.MUSIC;
                }

                @Override
                protected void paintContent(Graphics2D g) {
                }
            });
            // 首次绘制菜单会加载字体，须在选区动画计时之前完成。
            item = new Item();
            item.setText("背景效果   Playback settings 123");
            item.setSize(480, 48);
            item.setForeground(Color.WHITE);
            require(item.getUI() instanceof CustomMenuItemUI, "menu UI");
            normal = item.pixels();
            list.setSelectedIndex(0);
            selectedAlpha = list.alpha(0);
            require(selectedAlpha > 0 && list.alpha(1) == 0, "selection background");
            list.visible = true;
            list.mouse(MouseEvent.MOUSE_PRESSED, 1);
            require(list.getValueIsAdjusting() && list.isSelectedIndex(1), "mouse press");
            require(list.opacity(0) > .5f && list.opacity(1) < .5f, "selection jumped on press");
            require(list.focus(0, false) > .5f && list.focus(1, true) < .5f, "focus jumped on press");

            item.setArmed(true);
            require(Arrays.equals(normal, item.pixels()), "text changed at hover start");
        });

        Thread.sleep(85);
        SwingUtilities.invokeAndWait(() -> {
            float leaving = list.opacity(0), entering = list.opacity(1);
            require(leaving > 0 && leaving < 1 && entering > 0 && entering < 1, "missing simultaneous fades");
            int oldAlpha = list.alpha(0), newAlpha = list.alpha(1);
            require(oldAlpha > 0 && oldAlpha < selectedAlpha && newAlpha > 0 && newAlpha < selectedAlpha,
                    "missing selection background transition");
        });
        Thread.sleep(215);
        SwingUtilities.invokeAndWait(() -> {
            require(list.opacity(1) == 1, "held selection did not settle");
            list.mouse(MouseEvent.MOUSE_RELEASED, 1);
            require(!list.getValueIsAdjusting() && list.opacity(1) == 1 && list.opacity(0) == 0, "release restarted selection");
            list.mouse(MouseEvent.MOUSE_PRESSED, 2);
            list.mouse(MouseEvent.MOUSE_DRAGGED, 3);
            require(list.isSelectedIndex(3) && list.opacity(3) < .5f, "drag jumped");
            list.mouse(MouseEvent.MOUSE_RELEASED, 3);
            list.setSelectedIndex(1);
            require(list.opacity(1) > .5f && list.opacity(3) < .5f, "rapid reversal jumped");

            int[] active = item.pixels();
            int letters = 0, background = 0;
            for (int i = 0; i < active.length; i++) {
                boolean glyph = (normal[i] >>> 24) == 255;
                if (glyph) letters++;
                if (active[i] != normal[i]) background++;
                require(glyph == ((active[i] >>> 24) == 255), "glyph moved at " + i);
            }
            require(letters > 0 && background > 0, "missing text or hover");
            item.setArmed(false);
            require(Arrays.equals(active, item.pixels()), "hover snapped on exit");
        });

        Thread.sleep(300);
        SwingUtilities.invokeAndWait(() -> {
            require(Arrays.equals(normal, item.pixels()), "menu did not return to idle");
            item.setEnabled(false);
            int[] disabled = item.pixels();
            item.setArmed(true);
            require(Arrays.equals(disabled, item.pixels()), "disabled hover");
            require(list.opacity(1) == 1 && list.opacity(3) == 0, "selection did not settle");
            list.setValueIsAdjusting(true);
            list.addSelectionInterval(2, 3);
            list.removeSelectionInterval(2, 2);
            list.setValueIsAdjusting(false);
            require(Arrays.equals(list.getSelectedIndices(), new int[]{1, 3}), "multi-selection");
            list.setListData(new String[]{"new A", "new B"});
            require(list.opacity(1) == 0 && list.isSelectionEmpty(), "stale selection after setModel");
            CustomList.setReduceMotion(true);
            try {
                list.setSelectedIndex(1);
                require(list.opacity(1) == 1, "reduced motion");
            } finally {
                CustomList.setReduceMotion(false);
            }
        });
        density();
        System.out.println("Selection, density and menu animation checks passed");
    }
}
