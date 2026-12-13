package net.doge.i18n;

import net.doge.ui.background.*;

import java.io.InputStreamReader;
import java.nio.charset.StandardCharsets;
import java.util.Properties;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// 核对所有语言包的键、格式占位符与运行时拼接的词条。
public final class MessageCatalogChecks {
    private static final Pattern FORMAT = Pattern.compile("%(?:[0-9]+[$])?[0-9.]*[a-zA-Z%]");

    public static void main(String[] args) throws Exception {
        Properties reference = load("zh_CN");
        int original = I18n.getConfiguredLanguageIndex();
        try {
            String title = I18n.getText("app.title");
            for (int i = 0; i < I18n.getLanguageNames().length; i++) {
                I18n.setConfiguredLanguageIndex(i);
                Properties messages = load(I18n.getConfiguredLanguageTag().replace('-', '_'));
                require(reference.keySet().equals(messages.keySet()), "Different translation keys");
                for (String key : reference.stringPropertyNames()) {
                    String value = messages.getProperty(key);
                    require(key.contains(".") && !value.trim().isEmpty(), key);
                    require(placeholders(reference.getProperty(key)).equals(placeholders(value)), key);
                    require(value.equals(I18n.getText(key)), key);
                    if (key.startsWith("list.unit.") && !key.endsWith(".one"))
                        require(messages.containsKey(key + ".one"), key);
                }
                require(I18n.localize(title).equals(messages.getProperty("app.title")), "Language switch");
                checkNames(messages, "preset", BackgroundPreset.values());
                checkNames(messages, "source", BackgroundSource.values());
                checkNames(messages, "scene", BackgroundScene.values());
                checkNames(messages, "style", BackgroundStyle.values());
                checkNames(messages, "motion", BackgroundSettings.Motion.values());
                checkNames(messages, "param", BackgroundSettings.Param.values());
            }
        } finally {
            I18n.setConfiguredLanguageIndex(original);
        }
    }

    private static Properties load(String language) throws Exception {
        Properties messages = new Properties();
        String path = "/i18n/messages_" + language + ".properties";
        try (InputStreamReader reader = new InputStreamReader(I18n.class.getResourceAsStream(path), StandardCharsets.UTF_8)) {
            messages.load(reader);
        }
        return messages;
    }

    private static String placeholders(String value) {
        Matcher matcher = FORMAT.matcher(value);
        StringBuilder result = new StringBuilder();
        while (matcher.find()) result.append(matcher.group());
        return result.toString();
    }

    private static void checkNames(Properties messages, String group, Enum<?>[] values) {
        for (Enum<?> value : values) {
            String key = "background." + group + "." + value.name();
            require(messages.containsKey(key), key);
        }
    }

    private static void require(boolean valid, String message) {
        if (!valid) throw new AssertionError(message);
    }
}
