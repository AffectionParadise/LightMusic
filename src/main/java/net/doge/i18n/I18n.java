package net.doge.i18n;

import net.doge.config.keys.AppearanceKeys;
import net.doge.config.ConfigStore;

import com.alibaba.fastjson2.JSONException;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Objects;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.function.Supplier;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * 词条存放在 i18n 下的 UTF-8 资源文件中。保留词条身份，支持运行中刷新已有控件。
 */
public final class I18n {
    private enum Language {
        // 顺序对应配置文件中的 uiLanguage 索引，新增语言时追加到末尾
        SIMPLIFIED_CHINESE("zh-CN", "简体中文"),
        ENGLISH("en", "English");

        final String tag;
        final String displayName;

        Language(String tag, String displayName) {
            this.tag = tag;
            this.displayName = displayName;
        }
    }

    private static final Logger LOG = Logger.getLogger(I18n.class.getName());
    private static final Language[] LANGUAGES = Language.values();
    private static final Language DEFAULT_LANGUAGE = Language.SIMPLIFIED_CHINESE;
    private static final Set<String> REPORTED_MISSING_KEYS = ConcurrentHashMap.newKeySet();
    private static volatile Language configuredLanguage = readConfiguredLanguage();
    private static final Map<Language, Properties> PACKS = new EnumMap<>(Language.class);
    private static final Map<String, String> KEYS = new IdentityHashMap<>();
    private static final List<Runnable> OPTION_REFRESHERS = new ArrayList<>();

    static {
        for (Language language : LANGUAGES) {
            Properties messages = loadMessages(language);
            PACKS.put(language, messages);
            for (String key : messages.stringPropertyNames()) KEYS.put(messages.getProperty(key), key);
        }
    }

    public static String[] getLanguageNames() {
        String[] names = new String[LANGUAGES.length];
        for (int i = 0; i < LANGUAGES.length; i++) names[i] = LANGUAGES[i].displayName;
        return names;
    }

    public static int getConfiguredLanguageIndex() {
        return configuredLanguage.ordinal();
    }

    public static String getConfiguredLanguageTag() {
        return configuredLanguage.tag;
    }

    public static synchronized void setConfiguredLanguageIndex(int index) {
        Language language = languageAt(index);
        if (configuredLanguage == language) return;
        configuredLanguage = language;
        REPORTED_MISSING_KEYS.clear();
        for (Runnable refresh : OPTION_REFRESHERS) refresh.run();
    }

    // 只替换来自资源包的字符串，用户输入、文件名、歌曲名即使同名也不受影响
    public static String localize(String value) {
        String key = KEYS.get(value);
        return key == null ? value : getText(key);
    }

    // 仅供长期存在的静态选项表使用，切换后原数组及索引仍然有效
    public static synchronized String[] options(Supplier<String[]> source) {
        String[] values = source.get();
        OPTION_REFRESHERS.add(() -> System.arraycopy(source.get(), 0, values, 0, values.length));
        return values;
    }

    public static String getText(String key) {
        Objects.requireNonNull(key, "key");
        Language current = configuredLanguage;
        String value = PACKS.get(current).getProperty(key);
        if (value != null) return value;
        if (REPORTED_MISSING_KEYS.add(key))
            LOG.log(Level.WARNING, "Missing translation ({0}): {1}", new Object[]{current.tag, key});
        return PACKS.get(DEFAULT_LANGUAGE).getProperty(key, key);
    }

    private static Language readConfiguredLanguage() {
        try {
            int index = ConfigStore.application().startupInt(AppearanceKeys.UI_LANGUAGE, DEFAULT_LANGUAGE.ordinal());
            return languageAt(index);
        } catch (JSONException | NumberFormatException invalid) {
            LOG.log(Level.WARNING, "Invalid uiLanguage configuration", invalid);
            return DEFAULT_LANGUAGE;
        }
    }

    private static Language languageAt(int index) {
        return index >= 0 && index < LANGUAGES.length ? LANGUAGES[index] : DEFAULT_LANGUAGE;
    }

    // Java 8 的 InputStream 版本按 Latin-1 读取，这里用 Reader 保留 UTF-8 文案
    private static Properties loadMessages(Language language) {
        String resource = "/i18n/messages_" + language.tag.replace('-', '_') + ".properties";
        Properties messages = new Properties() {
            @Override
            public synchronized Object put(Object key, Object value) {
                if (containsKey(key)) throw new IllegalArgumentException("Duplicate translation key: " + key);
                return super.put(key, value);
            }
        };
        try (InputStream input = I18n.class.getResourceAsStream(resource)) {
            if (input == null) throw new IOException("Resource not found");
            messages.load(new InputStreamReader(input, StandardCharsets.UTF_8));
            return messages;
        } catch (IOException | IllegalArgumentException failure) {
            throw new IllegalStateException("Failed to load translations from " + resource, failure);
        }
    }
}
