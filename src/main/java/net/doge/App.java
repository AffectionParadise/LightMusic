package net.doge;

import net.doge.app.Bootstrap;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * @author Doge
 * @description 启动类
 * @date 2020/12/12
 */
public class App {
    public static void main(String[] args) throws IOException {
        // 从快捷方式或其他目录启动便携版时，先切回安装目录，避免在错误位置读写配置。
        String launcher = System.getProperty("jpackage.app-path");
        if (launcher != null && System.getProperty("os.name").startsWith("Windows")) {
            Path executable = Path.of(launcher).toRealPath();
            Path home = executable.getParent();
            if (!Files.isSameFile(home, Path.of(""))) {
                var command = new ProcessBuilder(executable.toString()).directory(home.toFile());
                command.command().addAll(java.util.List.of(args));
                command.start();
                return;
            }
        }
        Bootstrap.launch();
    }
}
