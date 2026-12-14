package net.doge.playback.engine.gstreamer;

import net.doge.playback.engine.MediaNetworkSettings;
import org.freedesktop.gstreamer.Element;
import org.freedesktop.gstreamer.ElementFactory;
import org.freedesktop.gstreamer.Structure;

import java.net.URI;
import java.util.List;
import java.util.concurrent.TimeUnit;

// 统一管理网络源属性、请求头和自适应流的能力检测。
final class NetworkSource {
    // 媒体域名变化时需要重新设置来源有关的请求头。
    static boolean lizhiMedia(URI uri) {
        return uri != null && "media.tinglizhi.com".equalsIgnoreCase(uri.getHost());
    }

    // soup 与 curl 的 timeout 都以秒计，重试预算由应用统一控制。
    static void configureSource(Element source, MediaNetworkSettings networkSettings, URI currentUri, boolean bilibili) {
        ElementFactory factory = source.getFactory();
        if (factory == null) return;
        String name = factory.getName();
        if ("souphttpsrc".equals(name) || "curlhttpsrc".equals(name)) {
            List<String> properties = source.listPropertyNames();
            if (properties.contains("timeout")) source.set("timeout", networkSettings.timeout);
            if (properties.contains("retries")) source.set("retries", 0);
            if (!networkSettings.proxy.isEmpty() && properties.contains("proxy"))
                source.set("proxy", networkSettings.proxy);
        }
        if (!source.listPropertyNames().contains("extra-headers")) return;
        String fields;
        if (bilibili) fields = "Referer=(string)\"https://www.bilibili.com/\"";
        else if (lizhiMedia(currentUri))
            fields = "Referer=(string)\"https://www.lizhinb.com/\", Origin=(string)\"https://www.lizhinb.com\"";
        else return;
        Structure headers = Structure.fromString("headers, " + fields + ";");
        try {
            source.set("extra-headers", headers);
        } finally {
            headers.dispose();
        }
    }

    static void configureNetworkElement(Element element, MediaNetworkSettings networkSettings, boolean adaptive, Runnable onHls) {
        ElementFactory factory = element.getFactory();
        if (factory == null) return;
        String name = factory.getName();
        if ("hlsdemux2".equals(name)) {
            List<String> properties = element.listPropertyNames();
            if (properties.contains("max-retries")) element.set("max-retries", networkSettings.retries);
            if (networkSettings.bufferSeconds > 0 && properties.contains("max-buffering-time"))
                element.set("max-buffering-time", TimeUnit.SECONDS.toNanos(networkSettings.bufferSeconds));
        }
        if (!adaptive && "typefind".equals(name)) {
            GstMediaSession.HaveType find = (source, probability, caps) -> {
                if (caps.size() > 0 && "application/x-hls".equals(caps.getStructure(0).getName())) onHls.run();
            };
            element.connect("have-type", GstMediaSession.HaveType.class, find, find);
        }
    }
}
