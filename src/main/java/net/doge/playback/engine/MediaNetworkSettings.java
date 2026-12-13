package net.doge.playback.engine;

import com.alibaba.fastjson2.JSONObject;
import net.doge.util.core.math.MathUtil;

import java.net.URI;

/**
 * 媒体管线使用的网络参数。
 */
@lombok.EqualsAndHashCode
public final class MediaNetworkSettings {
    public final int retries, timeout, bufferMiB, bufferSeconds;
    public final String proxy;
    public final boolean diskCache, preferLossless;

    public MediaNetworkSettings() {
        this(2, 15, 4, "", true, false);
    }

    public MediaNetworkSettings(int retries, int timeout, int bufferMiB, String proxy, boolean diskCache, boolean preferLossless) {
        this(retries, timeout, bufferMiB, 0, proxy, diskCache, preferLossless);
    }

    public MediaNetworkSettings(int retries, int timeout, int bufferMiB, int bufferSeconds, String proxy,
                                boolean diskCache, boolean preferLossless) {
        this.retries = MathUtil.clamp(retries, 0, 5);
        this.timeout = MathUtil.clamp(timeout, 3, 120);
        this.bufferMiB = MathUtil.clamp(bufferMiB, 1, 64);
        this.bufferSeconds = MathUtil.clamp(bufferSeconds, 0, 30);
        this.proxy = validProxy(proxy) && proxy != null ? proxy.trim() : "";
        this.diskCache = diskCache;
        this.preferLossless = preferLossless;
    }

    // 空白使用插件原有代理配置，自定义地址仅接受支持的 HTTP 代理 URI
    public static boolean validProxy(String proxy) {
        if (proxy == null || proxy.trim().isEmpty()) return true;
        try {
            URI uri = URI.create(proxy.trim());
            String scheme = uri.getScheme(), path = uri.getRawPath();
            return ("http".equalsIgnoreCase(scheme) || "https".equalsIgnoreCase(scheme)) && uri.getHost() != null
                    && uri.getPort() != 0 && uri.getPort() <= 65535 && uri.getRawUserInfo() == null
                    && (path.isEmpty() || "/".equals(path)) && uri.getRawQuery() == null && uri.getRawFragment() == null;
        } catch (IllegalArgumentException invalid) {
            return false;
        }
    }

    public JSONObject toJson() {
        return JSONObject.of("retries", retries, "timeout", timeout, "bufferMiB", bufferMiB, "bufferSeconds", bufferSeconds, "proxy", proxy,
                "diskCache", diskCache, "preferLossless", preferLossless);
    }

    public static MediaNetworkSettings fromJson(JSONObject data) {
        if (data == null) return new MediaNetworkSettings();
        return new MediaNetworkSettings(data.getIntValue("retries", 2), data.getIntValue("timeout", 15),
                data.getIntValue("bufferMiB", 4), data.getIntValue("bufferSeconds"), data.getString("proxy"), data.getBooleanValue("diskCache", true),
                data.getBooleanValue("preferLossless"));
    }
}
