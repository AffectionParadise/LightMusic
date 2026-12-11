package net.doge.ui.widget.dialog;

import net.doge.constant.core.ui.Fonts;
import net.doge.constant.core.ui.style.UIStyleStorage;
import net.doge.entity.core.player.gstreamer.GstAudioDetails;
import net.doge.entity.core.player.gstreamer.GstMediaSession;
import net.doge.entity.service.base.MusicResource;
import net.doge.ui.MainFrame;
import net.doge.ui.widget.border.HDEmptyBorder;
import net.doge.ui.widget.box.CustomBox;
import net.doge.ui.widget.dialog.base.AbstractTitledDialog;
import net.doge.ui.widget.label.CustomLabel;
import net.doge.ui.widget.panel.CustomPanel;
import net.doge.ui.widget.panel.RoundedCard;
import net.doge.ui.widget.scrollpane.CustomScrollPane;
import net.doge.util.core.StringUtil;
import net.doge.util.core.text.HtmlUtil;
import net.doge.util.media.DurationUtil;
import net.doge.util.ui.ScaleUtil;

import javax.swing.*;
import java.awt.*;
import java.awt.event.KeyEvent;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Supplier;

import static net.doge.constant.core.lang.I18n.getText;

/**
 * 展示当前音轨从音源到输出端点各阶段的实测参数。
 */
public final class AudioDetailsDialog extends AbstractTitledDialog {
    private final CustomLabel track = new CustomLabel();
    private final CustomBox content = CustomBox.createVerticalBox();
    private final List<Field> fields = new ArrayList<>();
    private final Timer refresh = new Timer(900, event -> requestDetails());
    private boolean reading;
    private String trackName;
    private GstMediaSession lastSession;
    private MusicResource lastResource;

    public AudioDetailsDialog(MainFrame owner) {
        super(owner, getText("audioDetailsTitle"));
        setModal(false);
        setDefaultCloseOperation(WindowConstants.DISPOSE_ON_CLOSE);
    }

    // 面板独立于播放控制，打开时及播放管线变化后按需读取参数
    public void showDialog() {
        Rectangle screen = f.getGraphicsConfiguration().getBounds();
        setSize(Math.min(ScaleUtil.scale(620), screen.width - ScaleUtil.scale(32)),
                Math.min(ScaleUtil.scale(740), screen.height - ScaleUtil.scale(60)));
        initTitleBar();
        build();
        getRootPane().registerKeyboardAction(event -> close(), KeyStroke.getKeyStroke(KeyEvent.VK_ESCAPE, 0),
                JComponent.WHEN_IN_FOCUSED_WINDOW);
        setLocationRelativeTo(f);
        updateBgImg();
        f.currDialogs.add(this);
        setVisible(true);
        requestDetails();
        refresh.start();
    }

    private void build() {
        content.setBorder(new HDEmptyBorder(8, 20, 12, 16));
        track.setFont(Fonts.NORMAL_TITLE2);
        track.setForeground(UIStyleStorage.currUIStyle.getTextColor());
        track.setHorizontalAlignment(SwingConstants.LEADING);
        track.setAlignmentX(Component.LEFT_ALIGNMENT);
        track.setBorder(new HDEmptyBorder(1, 0, 12, 0));
        content.add(track);
        addCard("audioDetailsSource",
                new Field("audioDetailsSourceType", d -> getText(d.network ? "audioDetailsOnline" : "audioDetailsLocal"), this::sourceType),
                new Field("audioDetailsContainer", d -> d.container), new Field("audioDetailsCodec", d -> d.codec),
                new Field("settingsAudioRate", d -> units(d.source.rate, " Hz")),
                new Field("settingsAudioDepth", d -> units(d.source.depth, " bit")),
                new Field("audioDetailsBitrate", d -> units(d.bitrate, " bit/s")),
                new Field("audioDetailsChannels", d -> units(d.source.channels, "")),
                new Field("audioDetailsDuration", d -> duration(d.duration),
                        () -> lastSession == null ? "" : duration(lastSession.getDurationSeconds())));
        addCard("audioDetailsDecoded", new Field("audioDetailsPcmFormat", d -> pcm(d.decoded)));
        addCard("audioDetailsOutput", new Field("audioDetailsDevice", d -> d.device),
                new Field("audioDetailsSubmitted", d -> pcm(d.submitted)), new Field("audioDetailsEndpoint", d -> pcm(d.endpoint)));
        addCard("audioDetailsEngine", new Field("audioDetailsEngineName", d -> d.engine,
                        () -> lastSession == null ? "" : lastSession.getEngineVersion()),
                new Field("audioDetailsBackend", d -> d.sink), new Field("settingsAudioMode", AudioDetailsDialog::mode));

        CustomScrollPane scroll = new CustomScrollPane(content);
        scroll.setHorizontalScrollBarPolicy(ScrollPaneConstants.HORIZONTAL_SCROLLBAR_NEVER);
        globalPanel.add(scroll, BorderLayout.CENTER);
    }

    // 每组以两列显示标签和值，窄窗口仍对齐两边
    private void addCard(String key, Field... rows) {
        RoundedCard card = new RoundedCard(.10f, true, new BorderLayout(0, ScaleUtil.scale(8)));
        card.setBorder(new HDEmptyBorder(12, 15, 12, 15));
        card.setAlignmentX(Component.LEFT_ALIGNMENT);
        CustomLabel heading = label(getText(key), SwingConstants.LEADING);
        heading.setFont(Fonts.NORMAL_TITLE2);
        card.add(heading, BorderLayout.NORTH);
        JPanel values = new CustomPanel(new GridBagLayout());
        GridBagConstraints cell = new GridBagConstraints();
        cell.gridy = 0;
        cell.insets = new Insets(ScaleUtil.scale(2), 0, ScaleUtil.scale(2), 0);
        cell.fill = GridBagConstraints.HORIZONTAL;
        for (Field field : rows) {
            fields.add(field);
            cell.gridx = 0;
            cell.weightx = 0;
            cell.insets.right = ScaleUtil.scale(12);
            values.add(label(getText(field.key), SwingConstants.LEADING), cell);
            cell.gridx = 1;
            cell.weightx = 1;
            cell.insets.right = 0;
            values.add(field.value, cell);
            cell.gridy++;
        }
        card.add(values, BorderLayout.CENTER);
        content.add(card);
        content.add(CustomBox.createVerticalStrut(ScaleUtil.scale(10)));
    }

    private CustomLabel label(String text, int alignment) {
        CustomLabel result = new CustomLabel(text);
        result.setForeground(UIStyleStorage.currUIStyle.getTextColor());
        result.setHorizontalAlignment(alignment);
        return result;
    }

    private void requestDetails() {
        String name = f.player.getMetaMusicInfo().getName();
        GstMediaSession session = f.player.getSession();
        MusicResource resource = currentResource();
        boolean trackChanged = !Objects.equals(trackName, name);
        if (trackChanged || track.getText() == null) {
            trackName = name;
            track.setText(HtmlUtil.renderFontFallback(StringUtil.shorten(name, 68), false, true));
        }
        if (trackChanged || lastSession != session || lastResource != resource) {
            lastSession = session;
            lastResource = resource;
            display(null);
        }
        if (session == null || reading) return;
        reading = true;
        session.readAudioDetails(snapshot -> {
            reading = false;
            if (snapshot != null && isDisplayable() && session == f.player.getSession() && resource == currentResource())
                display(snapshot);
        });
    }

    private MusicResource currentResource() {
        MusicResource online = f.player.getMusicInfo();
        return online == null ? f.player.getAudioFile() : online;
    }

    private String sourceType() {
        if (f.player.loadedNetMusic()) return getText("audioDetailsOnline");
        return f.player.loadedAudioFile() ? getText("audioDetailsLocal") : "";
    }

    private void display(GstAudioDetails details) {
        for (Field field : fields) {
            String text = details == null ? field.beforePreroll.get() : field.reader.apply(details);
            String html = HtmlUtil.renderFontFallback(StringUtil.isEmpty(text) ? getText("unknown") : text, false, true);
            if (!html.equals(field.value.getText())) field.value.setText(html);
        }
    }

    private static String duration(double seconds) {
        return seconds > 0 ? DurationUtil.format(seconds) : "";
    }

    private static String pcm(GstAudioDetails.Format format) {
        if (format.pcm.isEmpty()) return "";
        return String.format(Locale.ROOT, "%s  ·  %s  ·  %s  ·  %s %s", format.pcm,
                known(units(format.rate, " Hz")), known(units(format.depth, " bit")),
                known(units(format.channels, "")), getText("audioDetailsChannelUnit"));
    }

    private static String mode(GstAudioDetails details) {
        switch (details.mode) {
            case WASAPI_EXCLUSIVE:
                return getText("settingsAudioExclusive");
            case WASAPI_SHARED:
                return getText("settingsAudioWasapi");
            default:
                return "";
        }
    }

    private static String units(long count, String unit) {
        return count > 0 ? count + unit : "";
    }

    private static String known(String value) {
        return value.isEmpty() ? getText("unknown") : value;
    }

    @Override
    public void dispose() {
        refresh.stop();
        f.currDialogs.remove(this);
        super.dispose();
    }

    private final class Field {
        final String key;
        final Function<GstAudioDetails, String> reader;
        final Supplier<String> beforePreroll;
        final CustomLabel value = label(getText("unknown"), SwingConstants.TRAILING);

        Field(String key, Function<GstAudioDetails, String> reader) {
            this(key, reader, () -> "");
        }

        Field(String key, Function<GstAudioDetails, String> reader, Supplier<String> beforePreroll) {
            this.key = key;
            this.reader = reader;
            this.beforePreroll = beforePreroll;
        }
    }
}
