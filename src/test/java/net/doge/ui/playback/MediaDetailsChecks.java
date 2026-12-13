package net.doge.ui.playback;

import net.doge.i18n.I18n;
import net.doge.ui.UIPreProcessor;

import javax.swing.*;
import java.awt.*;
import java.util.Collections;

import static net.doge.infra.image.ScaleUtil.scale;

// 在真实 Swing 布局中验证标题、参数和滚动条，不打开窗口或访问媒体设备。
public final class MediaDetailsChecks extends MediaDetailsDialog<JFrame> {
    private final Row decoder = new Row("video.decoder");
    private final Row output = new Row("audio.info.submitted");

    private MediaDetailsChecks(JFrame owner) {
        super(owner, "video.diagnostics");
        prepare();
        card("video.rendering", decoder, new Row("video.renderedFps"));
        card("audio.info.engine", new Row("audio.info.engineName"), output);
        addNotify();
    }

    public static void main(String[] args) throws Exception {
        if (GraphicsEnvironment.isHeadless()) return;
        UIPreProcessor.process();
        SwingUtilities.invokeAndWait(() -> {
            JFrame owner = new JFrame();
            try {
                for (int language : new int[]{0, 1}) {
                    I18n.setConfiguredLanguageIndex(language);
                    MediaDetailsChecks dialog = new MediaDetailsChecks(owner);
                    try {
                        dialog.checkLayout();
                    } finally {
                        dialog.dispose();
                    }
                }
            } finally {
                owner.dispose();
            }
        });
    }

    // 逐次改变名称、解码器及宽度，确保动态刷新后第一轮布局也能完整显示。
    private void checkLayout() {
        title(String.join("", Collections.nCopies(9, "现场演唱会特别纪念专辑")));
        decoder.display("avdec_h264");
        output.display("S32LE · 48000 Hz · 32 bit · 2 ch");
        checkWidth(620);
        decoder.display(String.join("", Collections.nCopies(8, "decoder_HD1080p_h264")));
        output.display(String.join("", Collections.nCopies(6, "输出设备 <USB> & PCM  ")));
        for (int width : new int[]{620, 432, 336, 620}) checkWidth(width);
        title("Preview");
        decoder.display("aac");
        output.display(null);
        checkWidth(432);
    }

    private void checkWidth(int width) {
        setSize(scale(width), scale(425));
        validate();
        inspect(getContentPane());
    }

    private void inspect(Container parent) {
        if (parent instanceof JViewport) {
            JViewport view = (JViewport) parent;
            if (view.getView().getWidth() > view.getWidth())
                throw new AssertionError("Details exceed viewport width");
        }
        if (parent instanceof JLabel && parent != titleLabel) {
            JLabel label = (JLabel) parent;
            Dimension required = label.getUI().getPreferredSize(label);
            if (required.width > label.getWidth() || required.height > label.getHeight())
                throw new AssertionError("Clipped details " + required + " in " + label.getSize());
        }
        for (Component child : parent.getComponents())
            if (child instanceof Container && child.isVisible()) inspect((Container) child);
    }
}
