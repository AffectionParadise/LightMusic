package net.doge.platform.chooser;

import com.sun.jna.Native;
import com.sun.jna.Platform;
import com.sun.jna.Pointer;
import net.doge.infra.log.LogUtil;

import javax.swing.*;
import java.awt.*;
import java.io.File;
import java.io.IOException;
import java.util.Arrays;
import java.util.Collections;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.Callable;
import java.util.concurrent.ExecutionException;
import java.util.concurrent.FutureTask;
import java.util.function.Function;

/**
 * 为界面提供统一的系统文件和目录选择入口
 */
public final class PathChooser {
    private static final String MAC_DIRECTORY_PROPERTY = "apple.awt.fileDialogForDirectories";
    private static boolean dialogOpen;
    private static volatile Function<String, String> messages = Function.identity();

    // 在显示原生选择器时按当前语言读取提示。
    public static void setMessages(Function<String, String> provider) {
        messages = provider;
    }

    public enum Mode {OPEN, MULTI, DIRECTORY, SAVE}

    private PathChooser() {
    }

    // 返回选中的单个文件，取消时返回空值
    public static File openFile(Component owner, String title, String description, String... extensions) {
        return first(choose(owner, title, Mode.OPEN, null, description, extensions));
    }

    // 按系统返回的顺序读取选中的文件，取消时返回空列表
    public static List<File> openFiles(Component owner, String title, String description, String... extensions) {
        return choose(owner, title, Mode.MULTI, null, description, extensions);
    }

    // 优先从调用方当前的目录开始浏览
    public static File openDirectory(Component owner, String title, File directory) {
        File initial = directory != null && directory.isDirectory() ? directory.getAbsoluteFile() : null;
        return first(choose(owner, title, Mode.DIRECTORY, initial, null, new String[0]));
    }

    // 返回系统保存对话框确认的输出文件
    public static File saveFile(Component owner, String title, String description, String... extensions) {
        return first(choose(owner, title, Mode.SAVE, null, description, extensions));
    }

    // 系统对话框打开时暂停主窗口的播放快捷键
    public static boolean isDialogOpen() {
        return dialogOpen;
    }

    private static File first(List<File> files) {
        return files.isEmpty() ? null : files.get(0);
    }

    // 在界面线程管理窗口状态并统一校验系统返回的路径
    private static List<File> choose(Component owner, String title, Mode mode, File directory, String description, String[] extensions) {
        if (dialogOpen) return Collections.emptyList();
        dialogOpen = true;
        try {
            Window window = owner instanceof Window ? (Window) owner : owner == null ? null : SwingUtilities.getWindowAncestor(owner);
            while (true) {
                List<File> selected = show(window, title, mode, directory, description, extensions);
                if (selected.isEmpty()) return selected;
                if (mode == Mode.SAVE) {
                    File output = validateSave(owner, title, selected.get(0), extensions);
                    if (output != null) return Collections.singletonList(output);
                } else if (selected.stream().allMatch(file -> mode == Mode.DIRECTORY
                        ? file.isDirectory() : file.isFile() && matches(file.getName(), extensions))) {
                    return selected;
                } else {
                    showInvalidSelection(owner, title);
                }
            }
        } catch (IOException | LinkageError failure) {
            LogUtil.error("打开系统文件选择器失败", failure);
            String key = Platform.isLinux() ? "files.unavailableLinux" : "files.unavailable";
            JOptionPane.showMessageDialog(owner, messages.apply(key), title, JOptionPane.WARNING_MESSAGE);
            return Collections.emptyList();
        } finally {
            dialogOpen = false;
        }
    }

    // Windows 和 Linux 在后台打开对话框，避免占用 Swing 事件线程
    private static List<File> show(Window window, String title, Mode mode, File directory,
                                   String description, String[] extensions) throws IOException {
        if (Platform.isWindows()) {
            Pointer handle = window != null && window.isDisplayable() ? Native.getWindowPointer(window) : null;
            return waitForNativeDialog(() -> WindowsPathChooser.show(handle, title, mode, directory, description, extensions));
        }
        if (Platform.isMac()) return showMacDialog(window, title, mode, directory, extensions);
        if (Platform.isLinux()) {
            boolean disableOwner = window != null && window.isEnabled();
            if (disableOwner) window.setEnabled(false);
            try {
                return waitForNativeDialog(() -> LinuxPathChooser.show(title, mode, directory, description, extensions));
            } finally {
                if (disableOwner) window.setEnabled(true);
            }
        }
        throw new IOException("No system file dialog for " + System.getProperty("os.name"));
    }

    // 歌词刷新等界面事件继续运行，直到系统对话框返回
    private static List<File> waitForNativeDialog(Callable<List<File>> action) throws IOException {
        SecondaryLoop loop = Toolkit.getDefaultToolkit().getSystemEventQueue().createSecondaryLoop();
        FutureTask<List<File>> task = new FutureTask<List<File>>(action) {
            @Override
            protected void done() {
                EventQueue.invokeLater(loop::exit);
            }
        };
        Thread thread = new Thread(task, "LightMusic File Dialog");
        thread.setDaemon(true);
        thread.start();
        loop.enter();
        try {
            return task.get();
        } catch (InterruptedException failure) {
            Thread.currentThread().interrupt();
            throw new IOException("Interrupted while waiting for the file dialog", failure);
        } catch (ExecutionException failure) {
            throw new IOException("System file dialog failed", failure.getCause());
        }
    }

    // macOS 通过 AWT 打开 AppKit 的文件选择面板
    private static List<File> showMacDialog(Window owner, String title, Mode mode, File directory, String[] extensions) {
        int type = mode == Mode.SAVE ? FileDialog.SAVE : FileDialog.LOAD;
        FileDialog dialog = owner instanceof Dialog ? new FileDialog((Dialog) owner, title, type)
                : new FileDialog(owner instanceof Frame ? (Frame) owner : null, title, type);
        String previous = System.getProperty(MAC_DIRECTORY_PROPERTY);
        try {
            System.setProperty(MAC_DIRECTORY_PROPERTY, Boolean.toString(mode == Mode.DIRECTORY));
            dialog.setMultipleMode(mode == Mode.MULTI);
            if (directory != null) dialog.setDirectory(directory.getAbsolutePath());
            if (extensions.length > 0 && mode != Mode.SAVE) {
                dialog.setFilenameFilter((parent, name) -> new File(parent, name).isDirectory() || matches(name, extensions));
            }
            dialog.setVisible(true);
            return Arrays.asList(dialog.getFiles());
        } finally {
            dialog.dispose();
            if (previous == null) System.clearProperty(MAC_DIRECTORY_PROPERTY);
            else System.setProperty(MAC_DIRECTORY_PROPERTY, previous);
        }
    }

    // 若系统没有添加扩展名，补全后对实际输出路径再次确认覆盖
    private static File validateSave(Component owner, String title, File file, String[] extensions) {
        File output = file;
        if (!matches(file.getName(), extensions)) {
            String name = file.getName();
            output = new File(file.getParentFile(), (name.endsWith(".") ? name : name + ".") + extensions[0]);
        }
        File parent = output.getAbsoluteFile().getParentFile();
        if (output.isDirectory() || parent == null || !parent.isDirectory()) {
            showInvalidSelection(owner, title);
            return null;
        }
        if (!output.equals(file) && output.exists()) {
            String message = String.format(messages.apply("files.replaceFile"), output.getName());
            Object[] options = {messages.apply("action.yes"), messages.apply("action.no")};
            if (JOptionPane.showOptionDialog(owner, message, title, JOptionPane.YES_NO_OPTION,
                    JOptionPane.WARNING_MESSAGE, null, options, options[1]) != JOptionPane.YES_OPTION)
                return null;
        }
        return output;
    }

    private static void showInvalidSelection(Component owner, String title) {
        JOptionPane.showMessageDialog(owner, messages.apply("files.invalidSelection"), title, JOptionPane.WARNING_MESSAGE);
    }

    private static boolean matches(String name, String[] extensions) {
        if (extensions.length == 0) return true;
        String lowerName = name.toLowerCase(Locale.ROOT);
        for (String extension : extensions) {
            if (lowerName.endsWith("." + extension.toLowerCase(Locale.ROOT))) return true;
        }
        return false;
    }
}
