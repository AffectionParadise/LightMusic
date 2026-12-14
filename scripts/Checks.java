import java.io.File;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

// 用开发 JDK 运行此脚本。每个检查单独启动进程，避免静态缓存、EDT 和原生引擎相互影响。
class Checks {
    static final Path root = Path.of("").toAbsolutePath();
    static final String build = Boolean.getBoolean("lightmusic.release") ? "target/desktop-release" : "target";
    static final Path javaHome = Path.of(System.getProperty("checks.java", System.getProperty("java.home")));
    static final Pattern main = Pattern.compile("public\\s+static\\s+void\\s+main\\s*\\(");
    static int passed, failed, skipped;

    public static void main(String[] args) throws Exception {
        Set<String> groups = new HashSet<>(List.of(args));
        if (groups.isEmpty()) groups.addAll(List.of("offline", "swing", "updater"));
        Path work = Files.createTempDirectory(Files.createDirectories(root.resolve(build + "/checks")), "run-");
        System.out.println(work);
        for (String project : List.of("", "LightMusic-Updater")) {
            Path dir = root.resolve(project);
            Path tests = dir.resolve("src/test/java");
            if (!Files.isDirectory(tests)) continue;
            try (var files = Files.walk(tests)) {
                for (Path file : files.filter(f -> f.toString().endsWith("Checks.java")).sorted().toList()) {
                    if (!main.matcher(Files.readString(file)).find()) continue;
                    String name = tests.relativize(file).toString().replace(File.separatorChar, '.').replaceFirst("\\.java$", "");
                    String simple = name.substring(name.lastIndexOf('.') + 1);
                    String group = switch (simple) {
                        case "GstPlaybackChecks", "MediaPipelineChecks" -> "media";
                        case "BundledRuntimeChecks" -> "native";
                        case "LzVideoPlaybackChecks" -> "network";
                        case "ControlInteractionChecks" -> "window";
                        case "ChromiumChecks" -> "chromium";
                        default -> !project.isEmpty() ? "updater" : name.contains(".ui.") ? "swing" : "offline";
                    };
                    List<String> params = new ArrayList<>();
                    if (group.equals("network")) {
                        String video = System.getenv("LIGHTMUSIC_TEST_VIDEO");
                        if (video != null && !video.isBlank()) params.add(video);
                    }
                    if ((simple.equals("ComboPopupChecks") || simple.equals("MenuChecks")) && groups.contains("window")) {
                        group = "window";
                        params.add("--window");
                    }
                    if (simple.equals("MediaPipelineChecks") && System.getenv("LIGHTMUSIC_TEST_MEDIA") == null) {
                        System.out.println("SKIP " + name + " (missing LIGHTMUSIC_TEST_MEDIA)");
                        skipped++;
                        continue;
                    }
                    if (!groups.contains(group) || group.equals("network") && params.isEmpty()) {
                        System.out.println("SKIP " + name + " (" + (groups.contains(group) ? "missing LIGHTMUSIC_TEST_VIDEO" : group) + ")");
                        skipped++;
                        continue;
                    }
                    run(dir, work, name, group, params);
                }
            }
        }
        System.out.printf("PASS=%d FAIL=%d SKIP=%d%n", passed, failed, skipped);
        if (failed > 0 || passed == 0) System.exit(1);
    }

    // 类路径保持绝对路径，允许以临时目录为工作目录启动嵌套测试。
    static void run(Path dir, Path work, String name, String group, List<String> params) throws Exception {
        Path cwd = Files.createDirectory(work.resolve(name));
        Path tmp = Files.createDirectory(cwd.resolve("tmp"));
        Path log = cwd.resolve("output.log");
        String cp = String.join(File.pathSeparator, dir.resolve(build + "/test-classes").toString(),
                dir.resolve(build + "/classes").toString(), dir.resolve(build + "/runtime-lib") + File.separator + "*");
        var command = new ArrayList<>(List.of(javaHome.resolve("bin/java").toString(),
                "-Djava.io.tmpdir=" + tmp, "-Duser.home=" + cwd, "-Dlightmusic.root=" + root, "-Dfile.encoding=UTF-8", "-ea"));
        if (System.getProperty("checks.java") == null && !group.equals("updater")) command.add("--enable-native-access=ALL-UNNAMED");
        command.addAll(List.of("-cp", cp, name));
        command.addAll(params);
        Process process = new ProcessBuilder(command).directory(cwd.toFile()).redirectErrorStream(true)
                .redirectOutput(log.toFile()).start();
        boolean done = process.waitFor(group.equals("network") ? 150 : 75, TimeUnit.SECONDS);
        if (!done) {
            process.descendants().forEach(ProcessHandle::destroyForcibly);
            process.destroyForcibly().waitFor();
        }
        if (done && process.exitValue() == 0) {
            passed++;
            System.out.println("PASS " + name);
        } else {
            failed++;
            System.out.println((done ? "FAIL " : "TIMEOUT ") + name + " " + log);
        }
    }
}
