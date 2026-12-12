package net.doge.infra.log;

import java.net.URI;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// 日志与引擎诊断使用相同的脱敏规则，只保留网络地址的协议和主机。
public final class LogRedactor {
    private static final Pattern URL = Pattern.compile("(?i)(?:https?|rtsp)://[^\\s\"'<>]+");
    private static final Pattern SECRET = Pattern.compile(
            "(?i)\\b((?:set-)?cookie|authorization|access_token|token|sign(?:ature)?)[\"']?\\s*[:=][^\\r\\n]*");
    private static final Pattern HOME = Pattern.compile(Pattern.quote(System.getProperty("user.home").replace('\\', '/'))
            .replace("/", "\\E[/\\\\]\\Q"), Pattern.CASE_INSENSITIVE);

    // 一次处理完整堆栈，避免嵌套异常或 suppressed 消息泄露请求参数。
    public static String sanitize(String text) {
        String safe = SECRET.matcher(text).replaceAll("$1=[redacted]");
        return HOME.matcher(redactUrls(safe)).replaceAll("~");
    }

    private static String redactUrls(String text) {
        Matcher matcher = URL.matcher(text);
        StringBuffer result = new StringBuffer();
        while (matcher.find()) {
            String server = "[media URL]";
            try {
                URI uri = URI.create(matcher.group());
                if (uri.getHost() != null) server = uri.getScheme() + "://" + uri.getHost() + "/…";
            } catch (IllegalArgumentException ignored) {
            }
            matcher.appendReplacement(result, Matcher.quoteReplacement(server));
        }
        return matcher.appendTail(result).toString();
    }
}
