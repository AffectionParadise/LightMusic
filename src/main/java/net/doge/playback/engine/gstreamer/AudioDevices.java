package net.doge.playback.engine.gstreamer;

import net.doge.playback.engine.AudioOutputSettings;

import com.sun.jna.Library;
import com.sun.jna.Native;
import com.sun.jna.Platform;
import com.sun.jna.Pointer;
import net.doge.infra.log.LogUtil;
import org.freedesktop.gstreamer.*;
import org.freedesktop.gstreamer.lowlevel.GNative;
import org.freedesktop.gstreamer.lowlevel.GstNative;
import org.freedesktop.gstreamer.lowlevel.annotations.CallerOwnsReturn;

import java.util.*;
import java.util.concurrent.Executors;
import java.util.concurrent.ScheduledExecutorService;
import java.util.concurrent.TimeUnit;

/**
 * 读取热插拔设备、协商输出格式，并为每个会话创建独立的音频端点。
 */
public final class AudioDevices {
    private static final String[] DEVICE_KEYS = {"device.id", "device.strid", "device.path", "object.path", "node.name",
            "device.string", "device.name", "alsa.card", "alsa.device"};
    private static final ScheduledExecutorService MONITOR_THREAD = Executors.newSingleThreadScheduledExecutor(task -> {
        Thread thread = new Thread(task, "LightMusic audio devices");
        thread.setDaemon(true);
        return thread;
    });
    private static volatile List<Device> devices = Collections.emptyList();
    private static Pointer monitor;
    private static Pointer windowsProvider;
    private static volatile boolean wasapiSupported;
    private static volatile String defaultDevice = "";
    private static boolean watching;
    private static boolean closed;

    private AudioDevices() {
    }

    public static final class Device {
        public final String id, name;
        private final String caps;
        private final boolean systemDefault;

        private Device(String id, String name, String caps, boolean systemDefault) {
            this.id = id;
            this.name = name;
            this.caps = caps;
            this.systemDefault = systemDefault;
        }

        // 检查请求格式是否在设备通告的能力内
        public boolean supports(AudioOutputSettings settings) {
            if (settings.bits == 0 && settings.rate == 0 || caps.isEmpty()) return true;
            Caps advertised = Caps.fromString(caps), requested = Caps.fromString(settings.caps());
            try {
                Caps result = advertised.intersect(requested);
                try {
                    return !result.isEmpty();
                } finally {
                    result.dispose();
                }
            } finally {
                advertised.dispose();
                requested.dispose();
            }
        }
    }

    public interface DeviceApi extends Library {
        DeviceApi INSTANCE = GstNative.load(DeviceApi.class);

        Pointer gst_device_monitor_new();

        int gst_device_monitor_add_filter(Pointer monitor, String classes, Caps caps);

        boolean gst_device_monitor_start(Pointer monitor);

        void gst_device_monitor_stop(Pointer monitor);

        Pointer gst_device_monitor_get_devices(Pointer monitor);

        @CallerOwnsReturn
        Bus gst_device_monitor_get_bus(Pointer monitor);

        Pointer gst_device_provider_factory_get_by_name(String name);

        boolean gst_device_provider_start(Pointer provider);

        void gst_device_provider_stop(Pointer provider);

        @CallerOwnsReturn
        Bus gst_device_provider_get_bus(Pointer provider);

        Pointer gst_device_provider_get_devices(Pointer provider);

        boolean gst_device_has_classes(Pointer device, String classes);

        Pointer gst_device_get_display_name(Pointer device);

        @CallerOwnsReturn
        Structure gst_device_get_properties(Pointer device);

        @CallerOwnsReturn
        Caps gst_device_get_caps(Pointer device);

        @CallerOwnsReturn
        Element gst_device_create_element(Pointer device, String name);

        void gst_object_unref(Pointer object);
    }

    public interface Glib extends Library {
        Glib INSTANCE = GNative.loadLibrary("glib-2.0", Glib.class, Collections.emptyMap());

        void g_list_free(Pointer list);

        void g_free(Pointer memory);
    }

    public static List<Device> getDevices() {
        return devices;
    }

    public static boolean supportsWasapi() {
        return wasapiSupported;
    }

    public static String getDefaultDevice() {
        return defaultDevice;
    }

    // 恢复失效端点时直接确认设备是否已经重新连接，覆盖两次轮询之间的快速拔插
    static boolean isConnected(String id) {
        return Boolean.TRUE.equals(visitDevices((handle, device) -> device.id.equals(id) ? Boolean.TRUE : null));
    }

    public static boolean supportsFormat(AudioOutputSettings settings) {
        String id = settings.deviceId.isEmpty() ? defaultDevice : settings.deviceId;
        for (Device device : devices) if (device.id.equals(id)) return device.supports(settings);
        return true;
    }

    // 共享模式检查设备通告格式，独占模式先向独占端点查询能力再接入播放管线
    static AudioOutputSettings negotiate(AudioOutputSettings settings) {
        if (settings.mode == AudioOutputSettings.Mode.EXCLUSIVE && Platform.isWindows()
                && AudioFilter.isAvailable("wasapisink")) {
            if (supportsExclusive(settings)) return settings;
            settings = settings.shared();
        }
        return supportsFormat(settings) ? settings : settings.withAutomaticFormat();
    }

    private static boolean supportsExclusive(AudioOutputSettings settings) {
        Element sink = createWasapiSink(settings);
        try {
            if (sink.setState(State.READY) == StateChangeReturn.FAILURE) return false;
            Pad input = sink.getStaticPad("sink");
            Caps requested = Caps.fromString(settings.caps());
            try {
                Caps supported = input.queryCaps(null);
                try {
                    // 设备探测失败时基类会返回插件模板，只有具体格式才代表端点接受
                    if (supported == null || !supported.isFixed()) return false;
                    Caps compatible = supported.intersect(requested);
                    try {
                        return !compatible.isEmpty();
                    } finally {
                        compatible.dispose();
                    }
                } finally {
                    if (supported != null) supported.dispose();
                }
            } finally {
                requested.dispose();
                input.dispose();
            }
        } finally {
            sink.setState(State.NULL);
            sink.dispose();
        }
    }

    private static Element createWasapiSink(AudioOutputSettings settings) {
        Element sink = ElementFactory.make("wasapisink", "lightmusic-wasapi");
        if (!settings.deviceId.isEmpty()) sink.set("device", settings.deviceId);
        sink.set("exclusive", settings.mode == AudioOutputSettings.Mode.EXCLUSIVE);
        if (settings.lowLatency) sink.set("low-latency", true);
        return sink;
    }

    // WASAPI 共享输出保留多个设备周期，缩短暂停和恢复前已经进入设备的音频队列
    static void configureSharedPlaybackSink(Element element) {
        ElementFactory factory = element.getFactory();
        if (factory == null || !"wasapisink".equals(factory.getName())) return;
        if (Boolean.TRUE.equals(element.get("exclusive")) || Boolean.TRUE.equals(element.get("low-latency"))) return;
        element.set("buffer-time", 35_000L);
    }

    public static synchronized void watch(Runnable changed) {
        if (watching || closed) return;
        watching = true;
        MONITOR_THREAD.scheduleWithFixedDelay(() -> refresh(changed), 0, 2, TimeUnit.SECONDS);
    }

    // 退出时注销设备通知并释放 GStreamer 的设备提供者
    public static synchronized void shutdown() {
        closed = true;
        MONITOR_THREAD.shutdown();
        if (windowsProvider != null) {
            DeviceApi.INSTANCE.gst_device_provider_stop(windowsProvider);
            DeviceApi.INSTANCE.gst_object_unref(windowsProvider);
            windowsProvider = null;
        }
        if (monitor != null) {
            DeviceApi.INSTANCE.gst_device_monitor_stop(monitor);
            DeviceApi.INSTANCE.gst_object_unref(monitor);
            monitor = null;
        }
    }

    private static void refresh(Runnable changed) {
        try {
            List<Device> snapshot = new ArrayList<>();
            visitDevices((handle, device) -> {
                snapshot.add(device);
                return null;
            });
            String systemDefault = Platform.isWindows() ? WindowsAudioEndpoint.defaultId() : "";
            snapshot.sort(Comparator.comparing((Device device) -> device.name).thenComparing(device -> device.id));
            for (Device device : snapshot)
                if (systemDefault.isEmpty() && device.systemDefault) {
                    systemDefault = device.id;
                    break;
                }
            List<Device> previous = devices;
            boolean differs = !defaultDevice.equals(systemDefault) || previous.size() != snapshot.size();
            for (int i = 0; !differs && i < snapshot.size(); i++) {
                Device a = previous.get(i), b = snapshot.get(i);
                differs = !a.id.equals(b.id) || !a.name.equals(b.name) || !a.caps.equals(b.caps);
            }
            if (!differs) return;
            defaultDevice = systemDefault;
            devices = Collections.unmodifiableList(snapshot);
            changed.run();
        } catch (RuntimeException | LinkageError failure) {
            LogUtil.error("读取 GStreamer 音频设备失败", failure);
        }
    }

    private interface DeviceVisitor<T> {
        T visit(Pointer handle, Device info);
    }

    private static synchronized <T> T visitDevices(DeviceVisitor<T> visitor) {
        if (closed) return null;
        GstMediaSession.initialize();
        Pointer list = getNativeDevices();
        T result = null;
        try {
            for (Pointer node = list; node != null; node = node.getPointer(Native.POINTER_SIZE)) {
                Pointer handle = node.getPointer(0);
                try {
                    if (result == null && (!Platform.isWindows()
                            || DeviceApi.INSTANCE.gst_device_has_classes(handle, "Audio/Sink")))
                        result = visitor.visit(handle, describe(handle));
                } finally {
                    DeviceApi.INSTANCE.gst_object_unref(handle);
                }
            }
        } finally {
            if (list != null) Glib.INSTANCE.g_list_free(list);
        }
        return result;
    }

    // Windows 直接使用 WASAPI 设备提供者，使枚举和实际输出使用同一套端点
    private static Pointer getNativeDevices() {
        DeviceApi api = DeviceApi.INSTANCE;
        if (Platform.isWindows()) {
            wasapiSupported = AudioFilter.isAvailable("wasapisink");
            if (windowsProvider == null) {
                Pointer provider = api.gst_device_provider_factory_get_by_name("wasapideviceprovider");
                if (provider == null) return null;
                if (!api.gst_device_provider_start(provider)) {
                    api.gst_object_unref(provider);
                    return null;
                }
                discardBusMessages(api.gst_device_provider_get_bus(provider));
                windowsProvider = provider;
            }
            return api.gst_device_provider_get_devices(windowsProvider);
        }
        if (monitor == null) {
            Pointer candidate = api.gst_device_monitor_new();
            api.gst_device_monitor_add_filter(candidate, "Audio/Sink", null);
            if (!api.gst_device_monitor_start(candidate)) {
                api.gst_object_unref(candidate);
                return null;
            }
            discardBusMessages(api.gst_device_monitor_get_bus(candidate));
            monitor = candidate;
        }
        return api.gst_device_monitor_get_devices(monitor);
    }

    // 后台读取设备快照，无须累积热插拔总线消息
    private static void discardBusMessages(Bus bus) {
        bus.setFlushing(true);
        bus.dispose();
    }

    private static Device describe(Pointer device) {
        Pointer name = DeviceApi.INSTANCE.gst_device_get_display_name(device);
        String label = name.getString(0, "UTF-8");
        Glib.INSTANCE.g_free(name);
        Structure properties = DeviceApi.INSTANCE.gst_device_get_properties(device);
        StringJoiner key = new StringJoiner("|");
        String endpoint = "";
        boolean isDefault = false;
        if (properties != null) {
            for (String field : DEVICE_KEYS)
                if (properties.hasField(field)) {
                    String value = String.valueOf(properties.getValue(field));
                    key.add(field + "=" + value);
                    if (field.equals("device.id") || field.equals("device.strid")) endpoint = value;
                }
            if (properties.hasField("is-default")) isDefault = Boolean.TRUE.equals(properties.getValue("is-default"));
            properties.dispose();
        }
        Caps capabilities = DeviceApi.INSTANCE.gst_device_get_caps(device);
        String caps = capabilities == null ? "" : capabilities.toString();
        if (capabilities != null) capabilities.dispose();
        if (key.length() == 0) key.add(label);
        return new Device(endpoint.isEmpty() ? key.toString() : endpoint, label, caps, isDefault);
    }

    // 创建带可选格式约束的端点，设备不可用时由系统自动选择
    static Element createSink(AudioOutputSettings settings) {
        if (settings.deviceId.isEmpty() && settings.mode == AudioOutputSettings.Mode.AUTO && settings.rate == 0
                && settings.bits == 0 && settings.resampleQuality == 4 && !settings.lowLatency) return null;
        Element sink = null;
        if (settings.mode != AudioOutputSettings.Mode.AUTO && Platform.isWindows() && AudioFilter.isAvailable("wasapisink")) {
            sink = createWasapiSink(settings);
        } else if (!settings.deviceId.isEmpty()) {
            sink = visitDevices((handle, info) -> info.id.equals(settings.deviceId)
                    ? DeviceApi.INSTANCE.gst_device_create_element(handle, "lightmusic-device") : null);
        }
        if (sink == null && Platform.isWindows() && settings.lowLatency && AudioFilter.isAvailable("wasapisink"))
            sink = ElementFactory.make("wasapisink", "lightmusic-low-latency");
        if (sink == null) sink = ElementFactory.make("autoaudiosink", "lightmusic-output");
        if (settings.lowLatency) {
            List<String> properties = sink.listPropertyNames();
            if (properties.contains("low-latency")) sink.set("low-latency", true);
            else if (properties.contains("latency-time")) {
                sink.set("latency-time", 10_000L);
                sink.set("buffer-time", 45_000L);
            }
        }
        if (settings.rate == 0 && settings.bits == 0 && settings.resampleQuality == 4) return sink;
        Bin output = new Bin("lightmusic-audio-output");
        Element converter = ElementFactory.make("audioconvert", "output-converter");
        Element resample = ElementFactory.make("audioresample", "output-resampler");
        Element filter = ElementFactory.make("capsfilter", "output-format");
        resample.set("quality", settings.resampleQuality);
        Caps caps = Caps.fromString(settings.caps());
        filter.set("caps", caps);
        caps.dispose();
        output.addMany(converter, resample, filter, sink);
        if (!Element.linkMany(converter, resample, filter, sink)) {
            output.dispose();
            throw new IllegalStateException("Audio output format cannot be linked");
        }
        Pad target = converter.getStaticPad("sink");
        output.addPad(new GhostPad("sink", target));
        target.dispose();
        return output;
    }
}
