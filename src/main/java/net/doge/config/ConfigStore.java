package net.doge.config;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import net.doge.util.core.crypto.CryptoUtil;
import net.doge.infra.log.LogUtil;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.*;
import java.util.zip.InflaterInputStream;

import static java.nio.file.StandardCopyOption.*;

// 配置文件的唯一读写入口。保持原有 UTF-8 JSON 和 zlib 格式，启动阶段只读取一次。
public final class ConfigStore {
    private final Path path, backup;
    private JSONObject loaded;
    private boolean recovered;

    private static final class Application {
        private static final ConfigStore INSTANCE = new ConfigStore(Paths.get(ConfigConstants.CONFIG_FILE_NAME));
    }

    public static ConfigStore application() {
        return Application.INSTANCE;
    }

    public ConfigStore(Path file) {
        path = file.toAbsolutePath().normalize();
        backup = path.resolveSibling(path.getFileName() + ".bak");
    }

    // 字体和语言在窗口创建前初始化，不能依赖已构造的界面或播放器。
    public synchronized int startupInt(String key, int fallback) {
        return ConfigValues.integer(data(), key, fallback);
    }

    // 调用方获得独立快照，修改嵌套列表不会污染下一次读取。
    public synchronized JSONObject snapshot() {
        return JSONObject.parseObject(data().toJSONString());
    }

    private JSONObject data() {
        if (loaded == null) {
            loaded = read(path);
            // 用户移走主配置时按首次启动处理，只有损坏的主文件才触发恢复。
            if (loaded == null && Files.exists(path)) {
                recovered = true;
                loaded = read(backup);
            }
            if (loaded == null) loaded = new JSONObject();
            ConfigValues.migrate(loaded);
        }
        return loaded;
    }

    private static JSONObject read(Path source) {
        if (Files.notExists(source)) return null;
        try (InflaterInputStream stream = new InflaterInputStream(Files.newInputStream(source))) {
            JSONObject data = JSON.parseObject(stream, StandardCharsets.UTF_8);
            if (data == null) throw new IOException("配置内容为空");
            return data;
        } catch (IOException | RuntimeException ex) {
            LogUtil.error("无法读取配置 " + source.getFileName(), ex);
            return null;
        }
    }

    // 先在同一目录写完临时文件。原文件损坏时保留原件，不覆盖可用的备份。
    public synchronized void save(JSONObject values) throws IOException {
        JSONObject next = new JSONObject(data());
        next.putAll(values);
        ConfigValues.migrate(next);
        String json = next.toJSONString();
        byte[] bytes = CryptoUtil.compress(json.getBytes(StandardCharsets.UTF_8));
        Path parent = Files.createDirectories(path.getParent());
        Path pending = Files.createTempFile(parent, "lightmusic-", ".tmp");
        try {
            Files.write(pending, bytes, StandardOpenOption.SYNC);
            if (Files.exists(path)) {
                if (recovered)
                    Files.copy(path, Files.createTempFile(parent, "config-damaged-", ".lmd"), REPLACE_EXISTING);
                else Files.copy(path, backup, REPLACE_EXISTING);
            }
            try {
                Files.move(pending, path, ATOMIC_MOVE, REPLACE_EXISTING);
            } catch (AtomicMoveNotSupportedException unsupported) {
                Files.move(pending, path, REPLACE_EXISTING);
            }
            loaded = JSONObject.parseObject(json);
            recovered = false;
        } finally {
            Files.deleteIfExists(pending);
        }
    }
}
