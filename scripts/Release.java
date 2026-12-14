import java.io.*;
import java.net.URI;
import java.net.http.*;
import java.nio.file.*;
import java.security.*;
import java.time.*;
import java.time.format.DateTimeFormatter;
import java.util.*;
import java.util.jar.JarFile;
import java.util.regex.Pattern;
import java.util.zip.*;

// 只构建本地 Windows x64 便携包。每次用新目录，失败不会覆盖上一次可用的发行包。
class Release {
    static final String ARCHIVE = "LightMusic-windows-x64-jdk25.zip";
    static final String JRE = "OpenJDK25U-jre_x64_windows_hotspot_25.0.5.1_2.zip";
    static final String SHA = "3260a1b9899f30ac80d737daafc053042c525249f52d066101fbf81d78d73f25";
    static final Path java = Path.of(System.getProperty("java.home"), "bin");
    static final Path root = Path.of("out/release").toAbsolutePath();

    public static void main(String[] args) throws Exception {
        if (Runtime.version().feature() != 25 || Runtime.version().pre().isPresent()
                || !System.getProperty("os.name").startsWith("Windows") || !"amd64".equals(System.getProperty("os.arch")))
            throw new IllegalStateException("Use a Windows x64 JDK 25 GA build");
        int keep = ReleaseRetention.limit(System.getenv("LIGHTMUSIC_KEEP_RELEASES"));
        String id = LocalDateTime.now().format(DateTimeFormatter.ofPattern("yyyyMMdd-HHmmss-SSS"));
        Files.createDirectories(root);
        Path staging = Files.createTempDirectory(root, ".building-");
        try {
            build(staging);
            ReleaseRetention.finish(staging, id, keep);
            System.out.println("Verified local release: " + root.resolve(id).resolve(ARCHIVE));
        } finally {
            if (Files.exists(staging, LinkOption.NOFOLLOW_LINKS)) removeStaging(staging);
        }
    }

    // 在私有临时目录中完成组装、签名摘要和验证，避免半成品占用正式构建编号。
    static void build(Path output) throws Exception {
        Path input = Files.createDirectory(output.resolve("input"));
        Path libs = Files.createDirectory(input.resolve("lib"));
        Path build = Path.of(Boolean.getBoolean("lightmusic.release") ? "target/desktop-release" : "target");
        Path player = copyJar(build, input.resolve("LightMusic.jar"));
        for (Path lib : files(build.resolve("runtime-lib"))) {
            if (!lib.toString().endsWith(".jar") || lib.getFileName().toString().startsWith("lombok-"))
                throw new IOException("Unexpected dependency: " + lib);
            Files.copy(lib, libs.resolve(lib.getFileName()));
        }
        try (JarFile jar = new JarFile(player.toFile())) {
            for (String name : List.of("lmdata/font.lmd", "lmdata/icon.lmd", "lmdata/themes.lmd", "lmdata/theme-images.lmd",
                    "gstreamer/runtime.sha256", "curl-impersonate/runtime.sha256", "folia/app.asar"))
                if (jar.getEntry(name) == null) throw new IOException("Missing resource: " + name);
            var attributes = jar.getManifest().getMainAttributes();
            if (!"ALL-UNNAMED".equals(attributes.getValue("Enable-Native-Access")))
                throw new IOException("Missing native access declaration in the application manifest");
            for (String file : attributes.getValue("Class-Path").split(" "))
                if (!Files.isRegularFile(input.resolve(file))) throw new IOException("Missing dependency: " + file);
        }
        Files.copy(Path.of("LICENSE"), input.resolve("LICENSE"));
        for (String doc : List.of("README.md", "README.en.md"))
            Files.copy(Path.of(doc), input.resolve(doc));
        String metadata = Files.readString(Path.of("src/main/java/net/doge/app/SoftInfo.java"));
        var version = Pattern.compile("public static final String VERSION = \"([0-9.]+)\";").matcher(metadata);
        if (!version.find()) throw new IOException("Missing application version");
        Path runtime = runtime(output);
        List<String> command = new ArrayList<>(List.of(java.resolve("jpackage.exe").toString(), "-J-Djava.io.tmpdir=" + output, "--type", "app-image",
                "--name", "LightMusic", "--app-version", version.group(1), "--dest", output.toString(), "--input", input.toString(),
                "--runtime-image", runtime.toString(), "--main-jar", "LightMusic.jar", "--main-class", "net.doge.App",
                "--java-options", "--enable-native-access=ALL-UNNAMED",
                // 桌面进程中 Fastjson2 首次加载会触发 JDK 25 的 Unsafe 迁移提示，检查进程仍保留默认警告。
                "--java-options", "--sun-misc-unsafe-memory-access=allow"));
        if (!Files.isRegularFile(Path.of("favicon.ico"))) throw new IOException("Missing launcher icon: favicon.ico");
        command.addAll(List.of("--icon", Path.of("favicon.ico").toAbsolutePath().toString()));
        run(command);
        Path image = output.resolve("LightMusic");
        Path updater = copyJar(Path.of("LightMusic-Updater").resolve(build), image.resolve("Updater.jar"));
        StringBuilder manifest = new StringBuilder();
        for (Path file : files(image))
            manifest.append(hash(file)).append("  ").append(relative(image, file)).append('\n');
        Files.writeString(image.resolve("files.sha256"), manifest);
        String bundled = image.resolve("runtime/bin/java.exe").toString();
        run(List.of(bundled, "-jar", updater.toString(), "--verify", image.toString()));
        Path zip = output.resolve(ARCHIVE);
        try (var out = new ZipOutputStream(new BufferedOutputStream(Files.newOutputStream(zip, StandardOpenOption.CREATE_NEW)))) {
            for (Path file : files(image)) {
                var entry = new ZipEntry(relative(image, file));
                entry.setTime(0);
                out.putNextEntry(entry);
                Files.copy(file, out);
                out.closeEntry();
            }
        }
        String digest = hash(zip);
        run(List.of(bundled, "-jar", updater.toString(), "--check-archive", zip.toString(), digest));
        Files.writeString(output.resolve(ARCHIVE + ".sha256"), digest + "  " + ARCHIVE + "\n");
        removeStaging(input);
        if (runtime.startsWith(output.resolve("jre"))) removeStaging(output.resolve("jre"));
    }

    // 只清理本次打包创建的临时目录。
    static void removeStaging(Path dir) throws IOException {
        try (var paths = Files.walk(dir)) {
            for (Path path : paths.sorted(Comparator.reverseOrder()).toList()) Files.delete(path);
        }
    }

    // 本地可显式指定完整 Temurin 25 JRE。自动下载使用固定的官方资产及其 SHA-256。
    static Path runtime(Path output) throws Exception {
        String configured = System.getenv("LIGHTMUSIC_JRE");
        Path home;
        if (configured != null && !configured.isBlank()) home = Path.of(configured).toAbsolutePath();
        else {
            Path cache = Files.createDirectories(Path.of("out/toolchains")).toAbsolutePath();
            Path zip = cache.resolve(JRE);
            if (!Files.isRegularFile(zip) || !SHA.equals(hash(zip))) {
                Path part = Files.createTempFile(cache, "jre-", ".part");
                try (var client = HttpClient.newBuilder().followRedirects(HttpClient.Redirect.NORMAL).build()) {
                    var url = URI.create("https://github.com/adoptium/temurin25-binaries/releases/download/jdk-25.0.5.1%2B2/" + JRE);
                    var request = HttpRequest.newBuilder(url).timeout(Duration.ofMinutes(8)).build();
                    var response = client.send(request, HttpResponse.BodyHandlers.ofFile(part));
                    if (response.statusCode() != 200 || !SHA.equals(hash(part))) throw new IOException("Invalid Temurin archive");
                    Files.move(part, zip, StandardCopyOption.REPLACE_EXISTING);
                } finally {
                    Files.deleteIfExists(part);
                }
            }
            Path unpack = Files.createDirectory(output.resolve("jre"));
            try (var stream = new ZipInputStream(new BufferedInputStream(Files.newInputStream(zip)))) {
                for (var entry = stream.getNextEntry(); entry != null; entry = stream.getNextEntry()) {
                    Path target = unpack.resolve(entry.getName()).normalize();
                    if (!target.startsWith(unpack)) throw new IOException("Invalid runtime path");
                    if (entry.isDirectory()) Files.createDirectories(target);
                    else {
                        Files.createDirectories(target.getParent());
                        Files.copy(stream, target);
                    }
                }
            }
            try (var folders = Files.list(unpack)) { home = folders.filter(Files::isDirectory).findFirst().orElseThrow(); }
        }
        String release = Files.readString(home.resolve("release"));
        if (!release.contains("IMPLEMENTOR=\"Eclipse Adoptium\"") || !release.contains("OS_ARCH=\"x86_64\"")
                || !release.contains("OS_NAME=\"Windows\"") || !release.matches("(?s).*\\bJAVA_VERSION=\"25(?:\\.\\d+)*\".*")
                || !Files.isRegularFile(home.resolve("bin/java.exe")) || Files.exists(home.resolve("bin/javac.exe")))
            throw new IOException("LIGHTMUSIC_JRE must point to a GA Temurin 25 Windows x64 JRE");
        return home;
    }

    // 两个 App 同名，分别验证入口字节码并复制到不同的加载范围。
    static Path copyJar(Path dir, Path target) throws IOException {
        try (var stream = Files.list(dir)) {
            var jars = stream.filter(p -> p.toString().endsWith(".jar")).toList();
            if (jars.size() != 1) throw new IOException("Expected one application jar in " + dir);
            try (var jar = new JarFile(jars.getFirst().toFile());
                 var data = new DataInputStream(jar.getInputStream(jar.getJarEntry("net/doge/App.class")))) {
                if (data.readInt() != 0xcafebabe || data.readUnsignedShort() != 0 || data.readUnsignedShort() != 69)
                    throw new IOException("Expected Java 25 class files");
            }
            return Files.copy(jars.getFirst(), target);
        }
    }

    static void run(List<String> command) throws Exception {
        if (new ProcessBuilder(command).inheritIO().start().waitFor() != 0) throw new IOException("Failed: " + command.getFirst());
    }

    static String relative(Path root, Path file) {
        return root.relativize(file).toString().replace('\\', '/');
    }

    static List<Path> files(Path root) throws IOException {
        try (var paths = Files.walk(root)) { return paths.filter(Files::isRegularFile).sorted().toList(); }
    }

    static String hash(Path file) throws Exception {
        var digest = MessageDigest.getInstance("SHA-256");
        try (InputStream input = Files.newInputStream(file)) {
            input.transferTo(new DigestOutputStream(OutputStream.nullOutputStream(), digest));
        }
        return HexFormat.of().formatHex(digest.digest());
    }
}
