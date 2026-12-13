package net.doge.ui.playback;

import net.doge.ui.widget.dialog.base.BaseDialog;
import net.doge.ui.background.BackgroundTransition;
import net.doge.ui.theme.resource.ThemeRepository;
import net.doge.ui.background.BackgroundScene;
import net.doge.ui.theme.ThemeManager;
import net.doge.ui.shell.MainFrame;
import net.doge.ui.widget.panel.GlobalPanel;

import javax.swing.*;
import java.awt.*;
import java.awt.image.BufferedImage;

/**
 * @author Doge
 * @description 抽象迷你对话框
 * @date 2021/1/5
 */
public abstract class AbstractMiniDialog extends BaseDialog {
    private final BackgroundTransition transition = new BackgroundTransition();
    private final java.util.concurrent.atomic.AtomicLong revision = new java.util.concurrent.atomic.AtomicLong();
    private final Timer globalPanelTimer;

    protected final GlobalPanel globalPanel = new GlobalPanel();
    protected final MainFrame f;

    public AbstractMiniDialog(MainFrame f) {
        super(f);
        this.f = f;
        init();

        globalPanelTimer = new Timer(16, e -> {
            float opacity = transition.opacity(System.nanoTime());
            globalPanel.setImgOpacity(opacity);
            if (opacity >= 1) ((Timer) e.getSource()).stop();
        });
    }

    // 迷你窗口共享场景过渡时长，隐藏时直接切换到最新画面。
    private void transitionTo(Runnable commit) {
        commit.run();
        int duration = f.backgrounds.fadeMillis(BackgroundScene.MINI);
        if (!isShowing() || ThemeManager.reduceMotion || duration == 0 || globalPanel.getImgOpacity() == 1f) {
            globalPanelTimer.stop();
            globalPanel.setImgOpacity(1f);
        } else {
            transition.begin(System.nanoTime(), duration);
            globalPanelTimer.restart();
        }
    }

    private void init() {
        globalPanel.setLayout(new BorderLayout());
        setContentPane(globalPanel);
    }

    @Override
    public void dispose() {
        revision.incrementAndGet();
        globalPanelTimer.stop();
        super.dispose();
    }

    public void updateBgImg() {
        if (!SwingUtilities.isEventDispatchThread()) {
            SwingUtilities.invokeLater(this::updateBgImg);
            return;
        }
        int dw = getWidth(), dh = getHeight();
        if (dw <= 0 || dh <= 0) return;
        long ticket = revision.incrementAndGet();
        ThemeRepository.WORKER.execute(() -> {
            if (ticket != revision.get()) return;
            BufferedImage image = f.backgrounds.windowImage(BackgroundScene.MINI, dw, dh);
            Runnable commit = globalPanel.prepareBackground(image);
            SwingUtilities.invokeLater(() -> {
                if (ticket == revision.get()) transitionTo(commit);
            });
        });
    }
}
