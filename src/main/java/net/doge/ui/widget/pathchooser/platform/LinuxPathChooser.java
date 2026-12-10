package net.doge.ui.widget.pathchooser.platform;

import net.doge.ui.widget.pathchooser.PathChooser;

import java.io.ByteArrayOutputStream;
import java.io.File;
import java.io.IOException;
import java.io.InputStream;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.regex.Pattern;

/**
 * 使用 Linux 桌面环境的 KDE 或 GTK 文件选择器
 */
public final class LinuxPathChooser {
    private static final String ZENITY_SEPARATOR = "\u001f";

    // 按桌面环境优先选择对应的对话框，启动失败时尝试另一种
    public static List<File> show(String title, PathChooser.Mode mode, File directory,
                                  String description, String[] extensions) throws IOException {
        String desktop = System.getenv("XDG_CURRENT_DESKTOP");
        boolean preferKde = desktop != null && (desktop.toLowerCase(Locale.ROOT).contains("kde")
                || desktop.toLowerCase(Locale.ROOT).contains("plasma"));
        List<String> kde = kdeCommand(title, mode, directory, description, extensions);
        List<String> gtk = gtkCommand(title, mode, directory, description, extensions);
        try {
            return preferKde ? run(kde, mode, "\n") : run(gtk, mode, ZENITY_SEPARATOR);
        } catch (IOException failure) {
            try {
                return preferKde ? run(gtk, mode, ZENITY_SEPARATOR) : run(kde, mode, "\n");
            } catch (IOException fallback) {
                failure.addSuppressed(fallback);
                throw failure;
            }
        }
    }

    private static List<String> kdeCommand(String title, PathChooser.Mode mode, File directory,
                                           String description, String[] extensions) {
        List<String> command = new ArrayList<>();
        command.add("kdialog");
        command.add("--title");
        command.add(title);
        switch (mode) {
            case DIRECTORY:
                command.add("--getexistingdirectory");
                break;
            case SAVE:
                command.add("--getsavefilename");
                break;
            case MULTI:
                command.add("--multiple");
                command.add("--separate-output");
                command.add("--getopenfilename");
                break;
            default:
                command.add("--getopenfilename");
                break;
        }
        command.add(directory == null ? System.getProperty("user.home") : directory.getAbsolutePath());
        if (extensions.length > 0) {
            List<String> filters = new ArrayList<>();
            if (description != null && mode != PathChooser.Mode.SAVE)
                filters.add(description + " (*." + String.join(" *.", extensions) + ")");
            for (String extension : extensions)
                filters.add(extension.toUpperCase(Locale.ROOT) + " (*." + extension + ")");
            command.add(String.join(";;", filters));
        }
        return command;
    }

    private static List<String> gtkCommand(String title, PathChooser.Mode mode, File directory,
                                           String description, String[] extensions) {
        List<String> command = new ArrayList<>();
        command.add("zenity");
        command.add("--file-selection");
        command.add("--title=" + title);
        switch (mode) {
            case DIRECTORY:
                command.add("--directory");
                break;
            case SAVE:
                command.add("--save");
                command.add("--confirm-overwrite");
                break;
            case MULTI:
                command.add("--multiple");
                command.add("--separator=" + ZENITY_SEPARATOR);
                break;
            default:
                break;
        }
        if (directory != null) command.add("--filename=" + directory.getAbsolutePath() + File.separator);
        if (extensions.length > 0) {
            String name = description == null ? String.join(", ", extensions).toUpperCase(Locale.ROOT) : description;
            command.add("--file-filter=" + name + " | *." + String.join(" *.", extensions));
        }
        return command;
    }

    // 读取桌面对话框返回的路径，保留路径中的空格与 Unicode 字符
    private static List<File> run(List<String> command, PathChooser.Mode mode, String separator) throws IOException {
        Process process = new ProcessBuilder(command).redirectError(ProcessBuilder.Redirect.INHERIT).start();
        try (InputStream input = process.getInputStream(); ByteArrayOutputStream output = new ByteArrayOutputStream()) {
            byte[] buffer = new byte[4096];
            int read;
            while ((read = input.read(buffer)) != -1) output.write(buffer, 0, read);
            int status = process.waitFor();
            if (status == 1) return Collections.emptyList();
            if (status != 0) throw new IOException(command.get(0) + " exited with status " + status);

            String paths = new String(output.toByteArray(), StandardCharsets.UTF_8);
            if (paths.endsWith("\n")) paths = paths.substring(0, paths.length() - 1);
            if (paths.isEmpty()) return Collections.emptyList();
            if (mode != PathChooser.Mode.MULTI) return Collections.singletonList(new File(paths));
            List<File> files = new ArrayList<>();
            for (String path : paths.split(Pattern.quote(separator))) files.add(new File(path));
            return files;
        } catch (InterruptedException failure) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted while waiting for " + command.get(0), failure);
        } finally {
            process.destroy();
        }
    }
}
