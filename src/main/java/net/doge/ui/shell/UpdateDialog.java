package net.doge.ui.shell;

import net.doge.app.SoftInfo;
import net.doge.app.update.ReleaseInfo;
import net.doge.app.update.UpdateService;
import net.doge.exception.core.InvalidPackageFileException;
import net.doge.infra.io.FileUtil;
import net.doge.infra.log.LogUtil;
import net.doge.platform.DesktopUtil;
import net.doge.platform.TerminalUtil;
import net.doge.ui.core.SwingUtil;
import net.doge.ui.core.layout.HDFlowLayout;
import net.doge.ui.theme.ThemeIcon;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.typography.Fonts;
import net.doge.ui.typography.SwingText;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.button.DialogButton;
import net.doge.ui.widget.checkbox.CustomCheckBox;
import net.doge.ui.widget.dialog.base.AbstractTitledDialog;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.ui.widget.panel.RoundedCard;
import net.doge.ui.widget.scrollpane.CustomScrollPane;
import net.doge.ui.widget.slider.CustomSlider;
import net.doge.ui.widget.slider.ui.MuteSliderUI;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.awt.event.WindowAdapter;
import java.awt.event.WindowEvent;
import java.io.File;
import java.net.UnknownHostException;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.function.Consumer;

import static net.doge.i18n.I18n.getText;
import static net.doge.infra.image.ScaleUtil.scale;

// 一个窗口完成版本检查、查看更新说明、下载和重启确认。
final class UpdateDialog extends AbstractTitledDialog<MainFrame> {
    private final UpdateService service = new UpdateService();
    private final Runnable onDispose, exit;
    private final CustomLabel status = label(""), versions = label(""), heading = label(""), notes = label(""), amount = label("");
    private final CustomSlider progress = new CustomSlider();
    private final CustomPanel transfer = new CustomPanel(new BorderLayout(scale(12), 0));
    private final DialogButton primary = new DialogButton(null, ThemeManager.target().accent);
    private final DialogButton dismiss = new DialogButton();
    private final CustomCheckBox automatic = new CustomCheckBox(getText("settings.autoUpdate"));
    private final RoundedCard details = new RoundedCard(.08f, false, new BorderLayout(0, scale(8)));
    private final CustomScrollPane scroll = new CustomScrollPane();
    private final Rectangle screen;
    private SwingWorker<?, ?> worker;
    private ReleaseInfo release;
    private Runnable action;
    private boolean closed;

    UpdateDialog(MainFrame owner, Runnable onDispose, Runnable exit) {
        super(owner, getText("app.menu.update"));
        this.onDispose = onDispose;
        this.exit = exit;
        screen = SwingUtil.usableBounds(owner.getGraphicsConfiguration());
        initTitleBar();
        titleLabel.setPreferredSize(null);
        setDefaultCloseOperation(DO_NOTHING_ON_CLOSE);
        addWindowListener(new WindowAdapter() {
            @Override
            public void windowClosing(WindowEvent e) {
                close();
            }
        });
        getRootPane().registerKeyboardAction(e -> close(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        CustomPanel content = new CustomPanel(new BorderLayout(0, scale(12)));
        content.setBorder(new HDEmptyBorder(10, 20, 18, 20));
        content.add(summary(), BorderLayout.NORTH);
        details.setBorder(new HDEmptyBorder(14, 18, 14, 12));
        heading.setFont(Fonts.NORMAL.deriveFont(Font.BOLD));
        details.add(heading, BorderLayout.NORTH);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        scroll.setBorder(null);
        notes.setVerticalAlignment(SwingConstants.TOP);
        notes.setFont(Fonts.NORMAL);
        notes.setBorder(new HDEmptyBorder(2, 0, 6, 8));
        scroll.setViewportView(notes);
        details.add(scroll, BorderLayout.CENTER);
        details.setVisible(false);
        content.add(details, BorderLayout.CENTER);
        content.add(controls(), BorderLayout.SOUTH);
        globalPanel.add(content);
    }

    private CustomLabel label(String text) {
        CustomLabel label = new CustomLabel(text);
        label.setHorizontalAlignment(SwingConstants.LEADING);
        label.setForeground(ThemeManager.target().text);
        return label;
    }

    // 版本和主状态保持固定位置，下载时再显示进度。
    private RoundedCard summary() {
        RoundedCard summary = new RoundedCard(.08f, false, new BorderLayout(0, scale(7)));
        summary.setBorder(new HDEmptyBorder(14, 18, 14, 18));
        status.setFont(Fonts.NORMAL_TITLE2);
        summary.add(status, BorderLayout.NORTH);
        summary.add(versions);
        progress.setUI(new MuteSliderUI(progress));
        progress.setEnabled(false);
        progress.setValue(0);
        progress.setMaximum(1000);
        progress.setCursor(Cursor.getDefaultCursor());
        transfer.add(progress);
        transfer.add(amount, BorderLayout.EAST);
        transfer.setVisible(false);
        summary.add(transfer, BorderLayout.SOUTH);
        return summary;
    }

    // 统一保留发布页入口，自动检查开关和设置页共享状态。
    private CustomPanel controls() {
        CustomPanel footer = new CustomPanel(new BorderLayout(0, scale(6)));
        automatic.setForeground(ThemeManager.target().text);
        automatic.addActionListener(e -> f.autoUpdate = automatic.isSelected());
        footer.add(automatic, BorderLayout.NORTH);
        DialogButton releasePage = new DialogButton(getText("action.toRelease"), null);
        releasePage.setThemedIcon(ThemeIcon.load("action.external", 15));
        releasePage.addActionListener(e -> DesktopUtil.browse(SoftInfo.RELEASE));
        footer.add(releasePage, BorderLayout.WEST);
        CustomPanel actions = new CustomPanel(new HDFlowLayout(FlowLayout.RIGHT, 6, 0));
        dismiss.addActionListener(e -> close());
        primary.addActionListener(e -> {
            if (action != null) action.run();
        });
        actions.add(dismiss);
        actions.add(primary);
        footer.add(actions, BorderLayout.EAST);
        return footer;
    }

    // 换行和布局都使用展开后的宽度，检查阶段仍保持紧凑。
    private static int contentWidth(Rectangle screen, boolean expanded) {
        return Math.min(scale(expanded ? 808 : 592), Math.max(1, screen.width - scale(32)));
    }

    // 短说明按内容收紧，长说明在可用屏幕内滚动。
    static Dimension contentSize(Rectangle screen, int preferredHeight, int detailHeight) {
        int height = preferredHeight - Math.max(0, detailHeight - scale(500));
        return new Dimension(contentWidth(screen, detailHeight > 0),
                Math.min(height, Math.max(1, screen.height - scale(32))));
    }

    // 切换检查、阅读与下载状态时保持窗口中心，并将窗口限制在当前屏幕内。
    private void resizeContent() {
        Dimension size = contentSize(screen, globalPanel.getPreferredSize().height,
                details.isVisible() ? details.getPreferredSize().height : 0);
        if (!size.equals(getSize())) {
            int x = getX() + (getWidth() - size.width) / 2;
            int y = getY() + (getHeight() - size.height) / 2;
            setSize(size);
            if (isVisible()) setLocation(Math.max(screen.x, Math.min(x, screen.x + screen.width - size.width)),
                    Math.max(screen.y, Math.min(y, screen.y + screen.height - size.height)));
        }
        globalPanel.revalidate();
        globalPanel.repaint();
    }

    private void state(String message, String button, Runnable next) {
        status.setText(getText(message));
        transfer.setVisible("update.downloading".equals(message));
        action = next;
        primary.setVisible(next != null);
        if (next != null) {
            primary.setText(getText(button));
            String icon = "action.restartNow".equals(button) ? "action.restart"
                    : "update.download".equals(button) ? "action.download" : "action.refresh";
            primary.setIcon(ThemeIcon.load(icon, 15).tint(primary.getForeground()));
        }
        boolean done = "update.upToDate".equals(message) || "update.ahead".equals(message) || "update.manual".equals(message);
        dismiss.setText(getText(done ? "action.ok" : next == null ? "action.cancel" : "action.later"));
        resizeContent();
    }

    // 后台检查仅在有新版本时弹窗，手动检查可直接接管进行中的请求。
    void present() {
        if (closed || isVisible()) return;
        automatic.setSelected(f.autoUpdate);
        updateBgImg();
        setLocationRelativeTo(f);
        trackVisibility(true);
        setVisible(true);
    }

    void check(boolean silent) {
        versions.setText(String.format(getText("update.current"), SoftInfo.VERSION));
        state("update.checking", null, null);
        runTask(service::check, this::showRelease, "update.checkFailed", () -> check(false));
        if (!silent) present();
    }

    // 已是最新版时也提供本版说明，缺少校验依据时只开放手动更新。
    private void showRelease(ReleaseInfo info) {
        if (!isVisible() && (!info.isNewer() || !f.autoUpdate)) {
            dispose();
            return;
        }
        release = info;
        versions.setText(String.format(getText("update.versions"), SoftInfo.VERSION, info.version)
                + (info.size > 0 ? "     ·     " + FileUtil.getUnitString(info.size) : ""));
        heading.setText(getText("update.info") + "  ·  " + info.version);
        String text = info.notes.isEmpty() ? getText("update.noNotes") : info.notes;
        details.setVisible(true);
        int width = contentWidth(screen, true) - pixels * 2 - scale(80)
                - scroll.getVerticalScrollBar().getPreferredSize().width;
        notes.setText(SwingText.renderFontFallback(SwingText.wrapLineByWidth(text, Math.max(1, width), notes.getFont().getSize())));
        scroll.scrollToTop();
        if (info.isOlder()) state("update.ahead", null, null);
        else if (!info.isNewer()) state("update.upToDate", null, null);
        else if (!info.canDownload()) state("update.manual", null, null);
        else {
            state("update.validating", null, null);
            runTask(() -> service.cached(info), key -> {
                if (key == null) state("update.available", "update.download", this::download);
                else ready(key);
            }, "update.validationFailed", this::download);
        }
        present();
    }

    // 下载回调只在事件线程更新组件，未知长度时不显示虚假的百分比。
    private void download() {
        progress.setValue(0);
        progress.setVisible(release.size > 0);
        amount.setText(FileUtil.getUnitString(0));
        state("update.downloading", null, null);
        runTask(() -> service.download(release,
                        (bytes, total) -> post(() -> showProgress(bytes, total)),
                        () -> post(() -> state("update.validating", null, null))),
                this::ready, "update.downloadFailed", this::download);
    }

    private void showProgress(long bytes, long total) {
        progress.setVisible(total > 0);
        String text = FileUtil.getUnitString(bytes);
        if (total > 0) {
            progress.setValue((int) (bytes * 1000d / total));
            text += " / " + FileUtil.getUnitString(total) + "   " + progress.getValue() / 10 + "%";
        }
        amount.setText(text);
    }

    // 用户明确选择重启，且系统成功启动更新器后才退出播放器。
    private void ready(String key) {
        state("update.ready", "action.restartNow", () -> restart(key));
    }

    // 只运行程序目录中的独立更新器，重启前再次检查临时目录中留存的包。
    private void restart(String key) {
        File executable = new File(SoftInfo.UPDATER_FILE_NAME + ".exe");
        File updater = executable.isFile() ? executable : new File(SoftInfo.UPDATER_FILE_NAME);
        if (!updater.isFile()) {
            state("update.launchFailed", "update.retry", () -> restart(key));
            return;
        }
        state("update.validating", null, null);
        runTask(() -> service.cached(release), actual -> {
            if (!key.equals(actual)) state("update.validationFailed", "update.retry", this::download);
            else if (!TerminalUtil.launch(updater.getAbsolutePath(), key))
                state("update.launchFailed", "update.retry", () -> restart(key));
            else {
                close();
                exit.run();
            }
        }, "update.validationFailed", this::download);
    }

    private void post(Runnable update) {
        SwingUtilities.invokeLater(() -> {
            if (!closed) update.run();
        });
    }

    // 网络和文件读取在后台执行，完成时根据用户是否已打开更新窗口决定反馈方式。
    private <T> void runTask(Callable<T> task, Consumer<T> success, String error, Runnable retry) {
        worker = new SwingWorker<T, Void>() {
            @Override
            protected T doInBackground() throws Exception {
                return task.call();
            }

            @Override
            protected void done() {
                if (closed || isCancelled()) return;
                try {
                    success.accept(get());
                } catch (ExecutionException ex) {
                    Throwable cause = ex.getCause();
                    // 离线启动或 DNS 暂不可用时跳过本次检查，保留手动重试和其他故障的诊断日志。
                    boolean unresolved = cause instanceof UnknownHostException;
                    if (!unresolved) LogUtil.error(getText(error), cause);
                    if (!isVisible()) {
                        dispose();
                        return;
                    }
                    String message = unresolved ? "update.dnsFailed"
                            : cause instanceof InvalidPackageFileException ? "update.validationFailed" : error;
                    state(message, "update.retry", retry);
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    close();
                }
            }
        };
        worker.execute();
    }

    @Override
    public void dispose() {
        if (closed) return;
        closed = true;
        service.cancel();
        if (worker != null) worker.cancel(true);
        onDispose.run();
        super.dispose();
    }
}
