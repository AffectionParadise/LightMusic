package net.doge.playback.engine.gstreamer;

import com.sun.jna.*;
import com.sun.jna.win32.StdCallLibrary;
import net.doge.platform.BundledRuntime;
import org.freedesktop.gstreamer.ElementFactory;
import org.freedesktop.gstreamer.PluginFeature;
import org.freedesktop.gstreamer.lowlevel.GNative;

import java.io.File;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.stream.Collectors;

/**
 * 在 Java 绑定加载前定位 Windows 的 GStreamer 原生库及其依赖。
 */
final class GstNativeRuntime {
    private static final String CORE_LIBRARY = "gstreamer-1.0";
    private static final String[] WINDOWS_CORE_NAMES = {
            "gstreamer-1.0-0.dll", "libgstreamer-1.0-0.dll", "gstreamer-1.0.dll", "libgstreamer-1.0.dll"
    };
    private static Pointer dllDirectory;
    private static final Map<String, String> originalEnvironment = new LinkedHashMap<>();

    private GstNativeRuntime() {
    }

    // 先检查核心库，避免加载失败后 Java 绑定类留在无法重新初始化的状态
    static synchronized void prepare() {
        if (Platform.isWindows()) {
            Path library = findWindowsLibrary();
            if (library == null) throw new UnsatisfiedLinkError("No GStreamer installation for " + Platform.ARCH);
            if (originalEnvironment.isEmpty()) prepareWindows(library);
        }
        GNative.getNativeLibrary(CORE_LIBRARY);
    }

    // 在 Windows 上优先使用当前 JVM 已验证的 WASAPI 输出插件
    static void configureAudioOutput() {
        if (!Platform.isWindows()) return;
        if (!AudioFilter.isAvailable("wasapisink")) return;
        ElementFactory wasapi = ElementFactory.find("wasapisink");
        ElementFactory wasapi2 = AudioFilter.isAvailable("wasapi2sink") ? ElementFactory.find("wasapi2sink") : null;
        try {
            wasapi.setRank(PluginFeature.Rank.PRIMARY);
            if (wasapi2 != null) wasapi2.setRank(PluginFeature.Rank.NONE);
        } finally {
            wasapi.dispose();
            if (wasapi2 != null) wasapi2.dispose();
        }
    }

    private static Path findWindowsLibrary() {
        String override = System.getProperty("lightmusic.gstreamer.home");
        if (override != null && !override.trim().isEmpty()) {
            Path root = Paths.get(override.trim());
            requireAbsolute(root);
            Path library = findCore(root);
            if (library != null) return library;
            throw new UnsatisfiedLinkError("No GStreamer core DLL in " + root.resolve("bin").toAbsolutePath());
        }

        // 优先使用带校验清单的资源，不搜索进程工作目录或下载目录。
        if (Platform.isIntel() && Platform.is64Bit()) {
            Path bundled = BundledRuntime.locate("gstreamer");
            if (bundled != null) {
                Path dll = findCore(bundled);
                if (dll == null) throw new UnsatisfiedLinkError("Missing GStreamer core in " + bundled);
                return dll;
            }
        }
        String arch = Platform.isARM() ? "ARM64" : Platform.is64Bit() ? "X86_64" : "X86";
        for (String toolchain : new String[]{"MSVC", "MINGW"}) {
            String value = System.getenv("GSTREAMER_1_0_ROOT_" + toolchain + "_" + arch);
            if (value == null || value.isBlank()) continue;
            Path root = Path.of(value);
            requireAbsolute(root);
            Path dll = findCore(root);
            if (dll != null) return dll;
        }
        return null;
    }

    // 相对路径会让 DLL 来源随启动方式变化。
    static void requireAbsolute(Path root) {
        if (!root.isAbsolute() || root.normalize().equals(Path.of("").toAbsolutePath()))
            throw new IllegalArgumentException("Use an absolute GStreamer installation directory: " + root);
    }

    // 保留绝对系统路径。PATH 中的空段、相对路径和当前工作目录都不能参与插件依赖搜索。
    private static boolean validSearchPath(String entry) {
        try {
            Path path = Path.of(entry);
            return path.isAbsolute() && !path.normalize().equals(Path.of("").toAbsolutePath());
        } catch (java.nio.file.InvalidPathException ignored) {
            return false;
        }
    }

    private static Path findCore(Path root) {
        Path bin = root.toAbsolutePath().normalize().resolve("bin");
        for (String name : WINDOWS_CORE_NAMES) {
            Path library = bin.resolve(name);
            if (Files.isRegularFile(library)) return library;
        }
        return null;
    }

    // 扫描器继承 PATH，当前进程延迟加载插件及 TLS 模块时还需要显式的 DLL 搜索目录。
    private static void prepareWindows(Path library) {
        String bin = library.getParent().toString();
        Path home = library.getParent().getParent();
        Path scanner = home.resolve("libexec/gstreamer-1.0/gst-plugin-scanner.exe");
        Path plugins = home.resolve("lib/gstreamer-1.0");
        if (!Files.isRegularFile(scanner) || !Files.isDirectory(plugins))
            throw new UnsatisfiedLinkError("Incomplete GStreamer installation: " + home);
        String path = Arrays.stream(System.getenv().getOrDefault("PATH", "").split(File.pathSeparator))
                .filter(entry -> validSearchPath(entry) && !entry.equalsIgnoreCase(bin))
                .collect(Collectors.joining(File.pathSeparator));
        try {
            setEnvironment("PATH", path.isEmpty() ? bin : bin + File.pathSeparator + path);
            setEnvironment("GST_PLUGIN_SCANNER_1_0", scanner.toString());
            setEnvironment("GST_PLUGIN_SYSTEM_PATH_1_0", plugins.toString());
            setEnvironment("GST_PLUGIN_PATH_1_0", "");
            Path registry = Path.of(System.getProperty("user.home"), ".lightmusic", "runtime", "gstreamer",
                    "registry-25-" + home.getFileName() + "-" + Integer.toHexString(home.hashCode()) + ".bin");
            Files.createDirectories(registry.getParent());
            setEnvironment("GST_REGISTRY_1_0", registry.toString());
            dllDirectory = registerDllDirectory(bin);
            NativeLibrary.getInstance(library.toString());
        } catch (java.io.IOException failure) {
            releaseDllDirectory();
            throw new java.io.UncheckedIOException(failure);
        } catch (RuntimeException | LinkageError failure) {
            releaseDllDirectory();
            throw failure;
        }
    }

    // 只变更当前进程的原生环境，关闭时恢复，避免重复注册。
    private static void setEnvironment(String name, String value) {
        originalEnvironment.put(name, System.getenv(name));
        if (!Kernel32.INSTANCE.SetEnvironmentVariableW(new WString(name), new WString(value)))
            throw new LastErrorException(Native.getLastError());
    }

    // 未提供 AddDllDirectory 的旧版 Windows 继续使用 PATH。
    private static Pointer registerDllDirectory(String bin) {
        try {
            Pointer cookie = Kernel32.INSTANCE.AddDllDirectory(new WString(bin));
            if (cookie == null) throw new LastErrorException(Native.getLastError());
            return cookie;
        } catch (UnsatisfiedLinkError unavailable) {
            return null;
        }
    }

    // 所有会话共享同一个原生运行库，待管线全部退出后再撤销目录。
    static synchronized void releaseDllDirectory() {
        if (dllDirectory != null && !Kernel32.INSTANCE.RemoveDllDirectory(dllDirectory))
            net.doge.infra.log.LogUtil.error("撤销 GStreamer DLL 目录失败", new LastErrorException(Native.getLastError()));
        dllDirectory = null;
        originalEnvironment.forEach((name, value) -> Kernel32.INSTANCE.SetEnvironmentVariableW(
                new WString(name), value == null ? null : new WString(value)));
        originalEnvironment.clear();
    }

    private interface Kernel32 extends StdCallLibrary {
        Kernel32 INSTANCE = Native.load("kernel32", Kernel32.class);

        Pointer AddDllDirectory(WString directory);

        boolean RemoveDllDirectory(Pointer cookie);

        boolean SetEnvironmentVariableW(WString name, WString value);
    }
}
