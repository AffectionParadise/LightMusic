package net.doge.tools;

import java.io.*;
import java.util.ArrayList;
import java.util.List;

/**
 * @author Doge
 * @description 计算项目代码行数
 * @date 2020/12/15
 */
public class CodeCounter {

    private static int countLine = 0;
    private static final List<File> fileList = new ArrayList<>();
    private static final File root = new File(System.getProperty("user.dir"), "src");

    public static void main(String[] args) throws IOException {
        getFile(root);
        for (File file : fileList) {
            System.out.println(file.getPath());
            readLine(file);
        }
        System.out.println("readLineSum:" + countLine);
    }

    private static void readLine(File file) throws IOException {
        try (var lines = java.nio.file.Files.lines(file.toPath(), java.nio.charset.StandardCharsets.UTF_8)) {
            countLine += (int) lines.filter(line -> !line.isEmpty()).count();
        }
    }

    private static void getFile(File targetFile) {
        File[] files = targetFile.listFiles(new FileFilter() {
            @Override
            public boolean accept(File pathname) {
                if (pathname.isDirectory() || pathname.getPath().endsWith(".java") || pathname.getPath().endsWith(".fxml") || pathname.getPath().endsWith(".css")) {
                    return true;
                } else {
                    return false;
                }
            }
        });
        for (File file : files) {
            if (file.isDirectory()) {
                getFile(file);
            } else {
                fileList.add(file);
            }
        }
    }
}
