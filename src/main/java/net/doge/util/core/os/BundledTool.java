package net.doge.util.core.os;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.io.InputStream;
import java.io.UncheckedIOException;
import java.nio.file.Files;
import java.nio.file.Path;

/**
 * 管理程序内置的 Windows 命令行工具
 */
public enum BundledTool {
    FFMPEG("ffmpeg.exe"),
    CURL_IMPERSONATE("curl-impersonate.exe");

    private final String fileName;
    private Path executable;

    BundledTool(String fileName) {
        this.fileName = fileName;
    }

    // 首次使用时解包，同一进程中的后续调用复用完整的可执行文件
    public synchronized String getExecutablePath() {
        if (executable != null && Files.isRegularFile(executable)) return executable.toString();

        String resource = "/tools/windows/" + fileName;
        try (InputStream input = BundledTool.class.getResourceAsStream(resource)) {
            if (input == null) throw new FileNotFoundException(resource);
            Path directory = Files.createTempDirectory("lightmusic-tools-").toAbsolutePath();
            Path extracted = directory.resolve(fileName);
            directory.toFile().deleteOnExit();
            extracted.toFile().deleteOnExit();
            Files.copy(input, extracted);
            executable = extracted;
            return executable.toString();
        } catch (IOException e) {
            throw new UncheckedIOException("解包内置工具 " + fileName, e);
        }
    }
}
