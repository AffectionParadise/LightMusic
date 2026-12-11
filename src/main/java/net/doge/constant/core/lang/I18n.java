package net.doge.constant.core.lang;

import com.alibaba.fastjson2.JSONException;
import net.doge.constant.core.config.ConfigConstants;

import java.io.IOException;
import java.io.InputStream;
import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Objects;
import java.util.Properties;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * 词条存放在 i18n 下的 UTF-8 资源文件中。常规界面在启动时确定语言。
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
    private static final Language LAUNCH_LANGUAGE = configuredLanguage;
    private static final Properties DEFAULT_MESSAGES = loadMessages(DEFAULT_LANGUAGE);
    private static final Properties MESSAGES = LAUNCH_LANGUAGE == DEFAULT_LANGUAGE ? DEFAULT_MESSAGES : loadMessages(LAUNCH_LANGUAGE);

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

    public static void setConfiguredLanguageIndex(int index) {
        configuredLanguage = languageAt(index);
    }

    public static String getText(String key) {
        Objects.requireNonNull(key, "key");
        String value = MESSAGES.getProperty(key);
        if (value != null) return value;
        if (REPORTED_MISSING_KEYS.add(key))
            LOG.log(Level.WARNING, "Missing translation ({0}): {1}", new Object[]{LAUNCH_LANGUAGE.tag, key});
        return DEFAULT_MESSAGES.getProperty(key, key);
    }

    private static Language readConfiguredLanguage() {
        try {
            int index = ConfigConstants.CONFIG_DATA.getIntValue(ConfigConstants.UI_LANGUAGE, DEFAULT_LANGUAGE.ordinal());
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
