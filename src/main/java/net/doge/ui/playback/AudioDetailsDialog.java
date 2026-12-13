package net.doge.ui.playback;

import net.doge.catalog.model.base.MusicResource;
import net.doge.playback.engine.gstreamer.GstAudioDetails;
import net.doge.playback.engine.gstreamer.GstMediaSession;
import net.doge.ui.shell.MainFrame;
import net.doge.util.media.DurationUtil;

import javax.swing.*;
import java.util.ArrayList;
import java.util.List;
import java.util.Locale;
import java.util.Objects;
import java.util.function.Function;
import java.util.function.Supplier;

import static net.doge.i18n.I18n.getText;

/**
 * 展示当前音轨从音源到输出端点各阶段的实测参数。
 */
public final class AudioDetailsDialog extends MediaDetailsDialog<MainFrame> {
    private final List<Field> fields = new ArrayList<>();
    private final Timer refresh = new Timer(900, event -> requestDetails());
    private boolean reading;
    private String trackName;
    private GstMediaSession lastSession;
    private MusicResource lastResource;

    public AudioDetailsDialog(MainFrame owner) {
        super(owner, "audio.info.title");
        setModal(false);
    }

    // 面板独立于播放控制，打开时及播放管线变化后按需读取参数
    public void showDialog() {
        prepare();
        addCard("audio.info.source",
                new Field("audio.info.sourceType", d -> getText(d.network ? "audio.info.online" : "audio.info.local"), this::sourceType),
                new Field("audio.info.container", d -> d.container), new Field("audio.info.codec", d -> d.codec),
                new Field("settings.audioRate", d -> units(d.source.rate, " Hz")),
                new Field("settings.audioDepth", d -> units(d.source.depth, " bit")),
                new Field("audio.info.bitrate", d -> units(d.bitrate, " bit/s")),
                new Field("audio.info.channels", d -> units(d.source.channels, "")),
                new Field("audio.info.duration", d -> duration(d.duration),
                        () -> lastSession == null ? "" : duration(lastSession.getDurationSeconds())));
        addCard("audio.info.decoded", new Field("audio.info.pcmFormat", d -> pcm(d.decoded)));
        addCard("audio.info.output", new Field("audio.info.device", d -> d.device),
                new Field("audio.info.submitted", d -> pcm(d.submitted)), new Field("audio.info.endpoint", d -> pcm(d.endpoint)));
        addCard("audio.info.engine", new Field("audio.info.engineName", d -> d.engine,
                        () -> lastSession == null ? "" : lastSession.getEngineVersion()),
                new Field("audio.info.backend", d -> d.sink), new Field("settings.audioMode", AudioDetailsDialog::mode));

        showDetails();
        requestDetails();
        refresh.start();
    }

    private void addCard(String key, Field... rows) {
        java.util.Collections.addAll(fields, rows);
        card(key, rows);
    }

    private void requestDetails() {
        String name = f.player.getMetaMusicInfo().getName();
        GstMediaSession session = f.player.getSession();
        MusicResource resource = currentResource();
        boolean trackChanged = !Objects.equals(trackName, name);
        if (trackChanged) {
            trackName = name;
            title(name);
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
        if (f.player.loadedNetMusic()) return getText("audio.info.online");
        return f.player.loadedAudioFile() ? getText("audio.info.local") : "";
    }

    private void display(GstAudioDetails details) {
        for (Field field : fields) {
            String text = details == null ? field.beforePreroll.get() : field.reader.apply(details);
            field.display(text);
        }
    }

    private static String duration(double seconds) {
        return seconds > 0 ? DurationUtil.format(seconds) : "";
    }

    private static String pcm(GstAudioDetails.Format format) {
        if (format.pcm.isEmpty()) return "";
        return String.format(Locale.ROOT, "%s  ·  %s  ·  %s  ·  %s %s", format.pcm,
                known(units(format.rate, " Hz")), known(units(format.depth, " bit")),
                known(units(format.channels, "")), getText("audio.info.channelUnit"));
    }

    private static String mode(GstAudioDetails details) {
        switch (details.mode) {
            case WASAPI_EXCLUSIVE:
                return getText("settings.audioExclusive");
            case WASAPI_SHARED:
                return getText("settings.audioWasapi");
            default:
                return "";
        }
    }

    private static String units(long count, String unit) {
        return count > 0 ? count + unit : "";
    }

    private static String known(String value) {
        return value.isEmpty() ? getText("common.unknown") : value;
    }

    @Override
    public void dispose() {
        refresh.stop();
        trackVisibility(false);
        super.dispose();
    }

    private static final class Field extends Row {
        final Function<GstAudioDetails, String> reader;
        final Supplier<String> beforePreroll;

        Field(String key, Function<GstAudioDetails, String> reader) {
            this(key, reader, () -> "");
        }

        Field(String key, Function<GstAudioDetails, String> reader, Supplier<String> beforePreroll) {
            super(key);
            this.reader = reader;
            this.beforePreroll = beforePreroll;
        }
    }
}
