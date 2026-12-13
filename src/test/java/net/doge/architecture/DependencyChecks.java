package net.doge.architecture;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.Paths;
import java.util.List;
import java.util.stream.Stream;

// 检查源码目录与显式依赖，只有历史注释的接口文件不参与依赖检查。
public final class DependencyChecks {
    public static void main(String[] args) throws IOException {
        Path root = Paths.get(System.getProperty("lightmusic.root", "."), "src/main/java/net/doge");
        try (Stream<Path> paths = Files.walk(root)) {
            for (Path file : (Iterable<Path>) paths.filter(p -> p.toString().endsWith(".java"))::iterator) {
                String path = root.relativize(file).toString().replace('\\', '/');
                String pkg = path.contains("/") ? "." + path.substring(0, path.lastIndexOf('/')).replace('/', '.') : "";
                List<String> lines = Files.readAllLines(file);
                if (lines.stream().noneMatch(line -> line.startsWith("package "))) continue;
                if (!lines.contains("package net.doge" + pkg + ";")) throw new AssertionError(path);
                for (String line : lines) {
                    if (!line.startsWith("import ")) continue;
                    String type = line.replace("import ", "").replace("static ", "");
                    if ((path.startsWith("ui/widget/") || path.equals("ui/playback/video/VideoController.java")
                            || path.matches("ui/settings/(Download|Playback|Storage|Engine)SettingsPage[.]java"))
                            && type.startsWith("net.doge.ui.shell.MainFrame")
                            || path.startsWith("playback/engine/") && type.startsWith("javax.swing.")
                            || path.startsWith("sdk/") && type.matches("net[.]doge[.](app|ui)[.].*")
                            || path.startsWith("catalog/") && type.startsWith("net.doge.playback.")
                            || path.startsWith("i18n/") && type.startsWith("net.doge.config.")
                            || path.startsWith("platform/chooser/") && type.startsWith("net.doge.i18n.")
                            || path.startsWith("util/core/") && type.startsWith("net.doge.lyrics.")
                            || path.startsWith("ui/") && type.startsWith("net.doge.sdk.")
                            || path.matches("(infra|catalog|download|library|platform|config|playback|lyrics|util)/.*")
                            && type.matches("net[.]doge[.](app|ui|sdk)[.].*"))
                        throw new AssertionError(path + " -> " + type);
                }
            }
        }
    }
}
