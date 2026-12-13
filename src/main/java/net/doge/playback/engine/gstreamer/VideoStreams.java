package net.doge.playback.engine.gstreamer;

import org.freedesktop.gstreamer.*;
import org.freedesktop.gstreamer.elements.PlayBin;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;

// 原生对象只在媒体线程上读取，菜单和布局使用不可变的协商结果。
public final class VideoStreams {
    public final int width, height, audioIndex, textIndex;
    public final String frameRate, container, codec, decoder;
    public final List<String> audio, subtitles;

    private VideoStreams(int width, int height, String frameRate, Pipeline pipeline) {
        PlayBin player = pipeline instanceof PlayBin ? (PlayBin) pipeline : null;
        this.width = width;
        this.height = height;
        this.frameRate = frameRate;
        String container = "", codec = "", decoder = "";
        List<Element> elements = pipeline.getElementsRecursive();
        for (Element element : elements) {
            ElementFactory factory = element.getFactory();
            if (factory == null || element instanceof Bin) continue;
            String type = factory.getKlass();
            if (type.contains("Demuxer") && container.isEmpty()) container = inputFormat(element);
            if (type.contains("Decoder") && type.contains("Video")) {
                String format = inputFormat(element);
                if (!format.isEmpty()) {
                    decoder = factory.getName();
                    codec = format;
                }
            }
        }
        this.container = container.isEmpty() ? GstAudioDetails.detectedContainer(elements) : container;
        this.codec = codec;
        this.decoder = decoder;
        audioIndex = player == null ? -1 : player.getCurrentAudio();
        textIndex = player == null ? -1 : player.getCurrentText();
        audio = tracks(player, true);
        subtitles = tracks(player, false);
    }

    // 只报告当前管线协商成功的输入格式，不从扩展名推断。
    private static String inputFormat(Element element) {
        Pad input = element.getStaticPad("sink");
        if (input == null) return "";
        try {
            Caps caps = input.getCurrentCaps();
            if (caps == null) return "";
            try {
                return caps.isFixed() && caps.size() == 1 ? caps.getStructure(0).getName() : "";
            } finally {
                caps.dispose();
            }
        } finally {
            input.dispose();
        }
    }

    private static List<String> tracks(PlayBin player, boolean audio) {
        if (player == null) return Collections.emptyList();
        List<String> result = new ArrayList<>();
        int count = audio ? player.getNAudio() : player.getNText();
        for (int i = 0; i < count; i++) {
            String label = "#" + (i + 1);
            TagList tags = audio ? player.getAudioTags(i) : player.getTextTags(i);
            if (tags != null) {
                try {
                    String language = tags.getValueCount("language-code") > 0 ? tags.getString("language-code", 0) : null;
                    if (language != null) label += "  " + language;
                } finally {
                    tags.dispose();
                }
            }
            result.add(label);
        }
        return Collections.unmodifiableList(result);
    }

    static VideoStreams read(Pipeline pipeline, Element sink) {
        int width = 0, height = 0;
        String rate = "";
        Pad pad = sink.getStaticPad("sink");
        if (pad != null) try {
            Caps caps = pad.getCurrentCaps();
            if (caps != null) try {
                if (caps.isFixed() && caps.size() == 1) {
                    Structure s = caps.getStructure(0);
                    if (s.hasField("width")) width = s.getInteger("width");
                    if (s.hasField("height")) height = s.getInteger("height");
                    if (s.hasField("framerate")) {
                        Fraction fps = s.getFraction("framerate");
                        if (fps != null && fps.numerator > 0 && fps.denominator > 0)
                            rate = fps.denominator == 1 ? String.valueOf(fps.numerator) : fps.numerator + "/" + fps.denominator;
                    }
                }
            } finally {
                caps.dispose();
            }
        } finally {
            pad.dispose();
        }
        return new VideoStreams(width, height, rate, pipeline);
    }
}
