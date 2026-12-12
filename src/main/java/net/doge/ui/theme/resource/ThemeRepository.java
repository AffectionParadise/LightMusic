package net.doge.ui.theme.resource;

import com.alibaba.fastjson2.*;
import net.doge.infra.resources.LMDataConstants;
import net.doge.platform.SimplePath;
import net.doge.ui.theme.Theme;
import net.doge.util.core.img.ImageUtil;
import net.doge.infra.log.LogUtil;
import net.doge.infra.resources.LMDataUtil;
import net.doge.util.core.crypto.CryptoUtil;

import javax.imageio.*;
import javax.imageio.stream.ImageInputStream;
import java.awt.image.BufferedImage;
import java.io.*;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.*;
import java.util.concurrent.*;
import java.util.zip.*;

import static java.nio.file.StandardCopyOption.*;
import static java.nio.file.StandardOpenOption.CREATE_NEW;

public final class ThemeRepository {
    private static final Path ROOT = Paths.get(SimplePath.RESOURCE_PATH, "themes").toAbsolutePath().normalize();
    private static final int MAX_IMAGE = 32 * 1024 * 1024;
    public static final ExecutorService WORKER = Executors.newFixedThreadPool(2, task -> {
        Thread thread = new Thread(task, "LightMusic-theme");
        thread.setDaemon(true);
        return thread;
    });

    // 同一张背景在预览尚未完成时被确认，继续使用在途的解码任务
    private static final ConcurrentMap<Theme, CompletableFuture<BufferedImage>> pending = new ConcurrentHashMap<>();

    public static Theme[] presets() {
        List<Theme> result = new ArrayList<>();
        try {
            Set<String> ids = new HashSet<>();
            for (Object item : LMDataUtil.readResource(LMDataConstants.THEME_DATA_FILE_NAME).getJSONArray("presets")) {
                JSONObject entry = (JSONObject) item;
                String id = entry.getString("id");
                if (id == null || id.startsWith("custom-") || !ids.add(id))
                    throw new IllegalArgumentException("Invalid preset");
                result.add(ThemeSerializer.decode(entry, id, entry.getString("image")));
            }
        } catch (RuntimeException error) {
            LogUtil.error("内置主题清单异常", error);
        }
        if (result.isEmpty() || !"default".equals(result.get(0).id))
            result.add(0, new Theme("default", "default", "", net.doge.ui.theme.ThemeMode.DARK,
                    new java.awt.Color(0x151A23), Collections.emptyMap(), .42));
        return result.toArray(new Theme[0]);
    }

    public static String newId() {
        return "custom-" + UUID.randomUUID();
    }

    private static Path directory(String id) throws IOException {
        if (!id.matches("custom-[0-9a-f-]{36}")) throw new IOException("Invalid theme id");
        Path dir = ROOT.resolve(id);
        if (Files.isSymbolicLink(ROOT) || Files.isSymbolicLink(dir)) throw new IOException("Linked theme directory");
        return dir;
    }

    public static List<Theme> load() {
        List<Theme> themes = new ArrayList<>();
        if (!Files.isDirectory(ROOT)) return themes;
        try (DirectoryStream<Path> entries = Files.newDirectoryStream(ROOT, "custom-*")) {
            for (Path path : entries) {
                try {
                    String id = path.getFileName().toString();
                    Path file = directory(id).resolve("theme.json");
                    if (!Files.isRegularFile(file, LinkOption.NOFOLLOW_LINKS) || Files.size(file) > 65536) continue;
                    JSONObject json = JSON.parseObject(Files.readAllBytes(file));
                    if (json.getIntValue("version") != 2) throw new IOException("Unsupported theme version");
                    String image = json.getString("image");
                    if (image != null && !image.isEmpty()) {
                        if (!image.matches("cover-[0-9a-f-]{36}[.]png")) throw new IOException("Invalid image path");
                        image = path.resolve(image).toString();
                    }
                    themes.add(ThemeSerializer.decode(json, id, image));
                } catch (Exception ex) {
                    LogUtil.error("读取自定义主题失败", ex);
                }
            }
        } catch (IOException ex) {
            LogUtil.error("读取主题库失败", ex);
        }
        themes.sort(Comparator.comparing(Theme::getName));
        return themes;
    }

    // 限制解码尺寸及文件大小，缩略图与原图分开加载
    public static BufferedImage readImage(InputStream input, boolean thumbnail) throws IOException {
        return readImage(input, thumbnail ? 440 : Integer.MAX_VALUE);
    }

    // 在解码阶段限制独立背景素材的尺寸，避免保留多张超大原图。
    public static BufferedImage readImage(InputStream input, int limit) throws IOException {
        try (ImageInputStream stream = new javax.imageio.stream.MemoryCacheImageInputStream(input)) {
            Iterator<ImageReader> readers = ImageIO.getImageReaders(stream);
            if (!readers.hasNext()) throw new IOException("Invalid image");
            ImageReader reader = readers.next();
            try {
                reader.setInput(stream, true, true);
                int w = reader.getWidth(0), h = reader.getHeight(0);
                if ((long) w * h > 36000000L || Math.max(w, h) > 16384) throw new IOException("Image too large");
                ImageReadParam params = reader.getDefaultReadParam();
                int step = Math.max(1, Math.max(w, h) / limit);
                params.setSourceSubsampling(step, step, 0, 0);
                return reader.read(0, params);
            } finally {
                reader.dispose();
            }
        }
    }

    // 仅在首次读取预设背景时加载图片包，启动时只解析较小的主题清单。
    private static final class PresetImages {
        static final JSONObject images = LMDataUtil.readResource(LMDataConstants.THEME_IMAGES_FILE_NAME);
    }

    public static BufferedImage read(Theme theme, boolean thumbnail) throws IOException {
        if (theme.image.isEmpty()) return theme.getImg();
        if (theme.hasImg()) return theme.getImg();
        if (theme.isPreDefined()) {
            String encoded = PresetImages.images.getString(theme.image);
            if (encoded == null) throw new IOException("缺少主题背景 " + theme.image);
            return readImage(new ByteArrayInputStream(CryptoUtil.base64Decode(encoded)), thumbnail);
        }
        Path path = Paths.get(theme.image);
        if (!Files.isRegularFile(path, LinkOption.NOFOLLOW_LINKS) || Files.size(path) > MAX_IMAGE)
            throw new IOException("Background missing or too large");
        try (InputStream input = Files.newInputStream(path)) {
            return readImage(input, thumbnail);
        }
    }

    public static CompletableFuture<BufferedImage> loadImage(Theme theme, boolean thumb) {
        if (thumb) return decode(theme, true);
        CompletableFuture<BufferedImage> result = pending.computeIfAbsent(theme, key -> decode(key, false));
        result.whenComplete((image, error) -> pending.remove(theme, result));
        return result;
    }

    private static CompletableFuture<BufferedImage> decode(Theme theme, boolean thumb) {
        return CompletableFuture.supplyAsync(() -> {
            try {
                BufferedImage image = read(theme, thumb);
                if (image == null) throw new IOException("Invalid background");
                return thumb ? ImageUtil.coverCenter(image, 360, 225) : image;
            } catch (Exception e) {
                throw new CompletionException(e);
            }
        }, WORKER);
    }

    // 在私有目录写完图片和清单后再原子替换清单，绝不删除用户选择的源文件
    public static synchronized Theme save(Theme definition, BufferedImage image) throws IOException {
        Path dir = directory(definition.id);
        Files.createDirectories(dir);
        Path target = dir.resolve("theme.json");
        String oldFile = null;
        if (Files.isRegularFile(target, LinkOption.NOFOLLOW_LINKS)) {
            if (Files.size(target) > 65536) throw new IOException("Invalid manifest");
            JSONObject old = JSON.parseObject(Files.readAllBytes(target));
            if (!definition.id.equals(old.getString("id")) || old.getIntValue("version") != 2)
                throw new IOException("Invalid theme manifest");
            oldFile = old.getString("image");
        }
        String file = image == null ? "" : "cover-" + UUID.randomUUID() + ".png";
        JSONObject json = ThemeSerializer.encode(definition);
        json.put("image", file);
        Theme theme = ThemeSerializer.decode(json, definition.id, file.isEmpty() ? "" : dir.resolve(file).toString());
        Path temp = Files.createTempFile(dir, "theme-", ".tmp");
        boolean committed = false, created = false;
        try {
            if (image != null) {
                try (OutputStream output = Files.newOutputStream(dir.resolve(file), CREATE_NEW)) {
                    created = true;
                    if (!ImageIO.write(image, "png", output)) throw new IOException("PNG");
                }
                if (Files.size(dir.resolve(file)) > MAX_IMAGE) throw new IOException("Image too large");
                theme.setThumbnail(ImageUtil.coverCenter(image, 360, 225));
            }
            Files.write(temp, json.toJSONString().getBytes(StandardCharsets.UTF_8));
            move(temp, target);
            committed = true;
        } finally {
            if (!committed && created) Files.deleteIfExists(dir.resolve(file));
            Files.deleteIfExists(temp);
        }
        // 只回收上一份清单明确引用的私有图片
        if (oldFile != null && oldFile.matches("cover-[0-9a-f-]{36}[.]png") && !file.equals(oldFile)) {
            try {
                Files.deleteIfExists(dir.resolve(oldFile));
            } catch (IOException ex) {
                LogUtil.error("清理主题旧背景失败", ex);
            }
        }
        return theme;
    }

    private static void move(Path temp, Path target) throws IOException {
        try {
            Files.move(temp, target, ATOMIC_MOVE, REPLACE_EXISTING);
        } catch (AtomicMoveNotSupportedException ex) {
            Files.move(temp, target, REPLACE_EXISTING);
        }
    }

    // 移入可恢复的归档目录，旧版外部图片不参与清理
    public static void archive(Theme theme) throws IOException {
        Path dir = directory(theme.id);
        if (!Files.isDirectory(dir)) save(theme, theme.image.isEmpty() ? null : read(theme, false));
        Files.move(dir, ROOT.resolve("archived-" + UUID.randomUUID()));
    }

    public static void exportTheme(Theme theme, Path path) throws IOException {
        BufferedImage img = theme.image.isEmpty() ? null : read(theme, false);
        JSONObject json = ThemeSerializer.encode(theme);
        json.put("nameKey", theme.getName());
        json.put("image", img == null ? "" : "background.png");
        Path temp = Files.createTempFile(path.toAbsolutePath().getParent(), "lightmusic-", ".tmp");
        try {
            writeArchive(temp, json, img);
            move(temp, path);
        } finally {
            Files.deleteIfExists(temp);
        }
    }

    private static void writeArchive(Path temp, JSONObject json, BufferedImage img) throws IOException {
        try (ZipOutputStream out = new ZipOutputStream(Files.newOutputStream(temp))) {
            out.putNextEntry(new ZipEntry("theme.json"));
            out.write(json.toJSONString().getBytes(StandardCharsets.UTF_8));
            out.closeEntry();
            if (img != null) {
                out.putNextEntry(new ZipEntry("background.png"));
                ImageIO.write(img, "png", out);
                out.closeEntry();
            }
        }
    }

    // 仅接受固定的两个条目，忽略清单提供的文件路径和主题 ID
    public static Theme importTheme(Path path) throws IOException {
        byte[] manifest = null, cover = null;
        try (ZipInputStream zip = new ZipInputStream(Files.newInputStream(path))) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                boolean config = "theme.json".equals(entry.getName());
                if (config ? manifest != null : cover != null || !"background.png".equals(entry.getName()))
                    throw new IOException("Unexpected entry");
                int limit = config ? 65536 : MAX_IMAGE;
                ByteArrayOutputStream bytes = new ByteArrayOutputStream();
                byte[] buffer = new byte[8192];
                for (int n; (n = zip.read(buffer)) != -1; ) {
                    if (bytes.size() + n > limit) throw new IOException("Theme too large");
                    bytes.write(buffer, 0, n);
                }
                if (config) manifest = bytes.toByteArray();
                else cover = bytes.toByteArray();
            }
        }
        if (manifest == null) throw new IOException("Missing manifest");
        JSONObject json = JSON.parseObject(manifest);
        if (json.getIntValue("version") != 2) throw new IOException("Unsupported theme version");
        if (!(cover == null ? "" : "background.png").equals(json.getString("image")))
            throw new IOException("Invalid image reference");
        Theme definition = ThemeSerializer.decode(json, newId(), "");
        return save(definition, cover == null ? null : readImage(new ByteArrayInputStream(cover), false));
    }
}
