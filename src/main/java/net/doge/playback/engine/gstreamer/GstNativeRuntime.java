package net.doge.playback.engine.gstreamer;

import com.sun.jna.*;
import com.sun.jna.win32.StdCallLibrary;
import net.doge.platform.BundledRuntime;
import net.doge.util.core.text.StringUtil;
import org.freedesktop.gstreamer.ElementFactory;
import org.freedesktop.gstreamer.PluginFeature;
import org.freedesktop.gstreamer.lowlevel.GNative;

import java.io.File;
import java.net.URISyntaxException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.security.CodeSource;
import java.util.LinkedHashSet;
import java.util.Locale;
import java.util.Set;

/**
 * 在 Java 绑定加载前定位 Windows 的 GStreamer 原生库及其依赖。
 */
final class GstNativeRuntime {
    private static final String CORE_LIBRARY = "gstreamer-1.0";
    private static final String[] WINDOWS_CORE_NAMES = {
            "gstreamer-1.0-0.dll", "libgstreamer-1.0-0.dll", "gstreamer-1.0.dll", "libgstreamer-1.0.dll"
    };
    private static Pointer dllDirectory;

    private GstNativeRuntime() {
    }

    // 先检查核心库，避免加载失败后 Java 绑定类留在无法重新初始化的状态
    static void prepare() {
        if (Platform.isWindows()) {
            Path library = findWindowsLibrary();
            if (library != null) prepareWindows(library);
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
        Set<Path> roots = new LinkedHashSet<>();
        String override = System.getProperty("lightmusic.gstreamer.home");
        if (override != null && !override.trim().isEmpty()) {
            Path root = Paths.get(override.trim());
            Path library = findCore(root);
            if (library != null) return library;
            throw new UnsatisfiedLinkError("No GStreamer core DLL in " + root.resolve("bin").toAbsolutePath());
        }

        CodeSource source = GstNativeRuntime.class.getProtectionDomain().getCodeSource();
        if (source != null && "file".equals(source.getLocation().getProtocol())) {
            try {
                Path location = Paths.get(source.getLocation().toURI());
                Path directory = Files.isDirectory(location) ? null : location.getParent();
                if (directory != null) roots.add(directory.resolve("gstreamer"));
            } catch (URISyntaxException failure) {
                throw new IllegalStateException("Could not resolve the application's GStreamer directory", failure);
            }
        }
        roots.add(Paths.get("gstreamer"));

        // 便携版的显式覆盖目录优先，JAR 和 IDE 资源共用同一套插件。
        if (Platform.isIntel() && Platform.is64Bit()) {
            for (Path root : roots) {
                Path library = findCore(root);
                if (library != null) return library;
            }
            Path bundled = BundledRuntime.locate("gstreamer");
            if (bundled != null) roots.add(bundled);
        }

        String arch = Platform.isARM() ? "arm64" : Platform.is64Bit() ? "x86_64" : "x86";
        String msvc = "msvc_" + arch, mingw = "mingw_" + arch;
        addRoot(roots, "GSTREAMER_1_0_ROOT_MSVC_" + arch.toUpperCase(Locale.ROOT));
        addRoot(roots, "GSTREAMER_1_0_ROOT_MINGW_" + arch.toUpperCase(Locale.ROOT));
        for (String base : new String[]{"LOCALAPPDATA", "ProgramFiles", "ProgramW6432", "ProgramFiles(x86)", "SystemDrive"}) {
            String value = System.getenv(base);
            if (value == null || value.isEmpty()) continue;
            Path directory = "SystemDrive".equals(base) ? Paths.get(value + File.separator) : Paths.get(value);
            if ("LOCALAPPDATA".equals(base)) directory = directory.resolve("Programs");
            Path prefix = directory.resolve("gstreamer").resolve("1.0");
            roots.add(prefix.resolve(msvc));
            roots.add(prefix.resolve(mingw));
        }
        for (Path root : roots) {
            Path library = findCore(root);
            if (library != null) return library;
        }
        return null;
    }

    private static void addRoot(Set<Path> roots, String variable) {
        String value = System.getenv(variable);
        if (StringUtil.notEmpty(value)) roots.add(Paths.get(value));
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
        String path = System.getenv("PATH");
        String libraryPath = (path == null || path.isEmpty()) ? bin : bin + File.pathSeparator + path;
        if (!Kernel32.INSTANCE.SetEnvironmentVariableW(new WString("PATH"), new WString(libraryPath)))
            throw new LastErrorException(Native.getLastError());
        try {
            if (dllDirectory == null) dllDirectory = registerDllDirectory(bin);
            NativeLibrary.getInstance(library.toString());
        } catch (RuntimeException | LinkageError failure) {
            releaseDllDirectory();
            Kernel32.INSTANCE.SetEnvironmentVariableW(new WString("PATH"), path == null ? null : new WString(path));
            throw failure;
        }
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
    static void releaseDllDirectory() {
        if (dllDirectory == null) return;
        Kernel32.INSTANCE.RemoveDllDirectory(dllDirectory);
        dllDirectory = null;
    }

    private interface Kernel32 extends StdCallLibrary {
        Kernel32 INSTANCE = Native.load("kernel32", Kernel32.class);

        Pointer AddDllDirectory(WString directory);

        boolean RemoveDllDirectory(Pointer cookie);

        boolean SetEnvironmentVariableW(WString name, WString value);
    }
}
