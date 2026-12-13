package net.doge.app.update;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.app.SoftInfo;
import net.doge.util.core.VersionUtil;

import java.util.regex.Matcher;
import java.util.regex.Pattern;

// 从固定发布标签提取版本、可读说明和与安装包对应的校验值。
public final class ReleaseInfo {
    private static final Pattern VERSION = Pattern.compile("(?i)(?<![\\d.])v?(\\d{1,8}(?:\\.\\d{1,8}){1,3})(?![\\d.])");
    private static final Pattern HASH = Pattern.compile("(?i)\\b([a-f0-9]{64}|[a-f0-9]{32})\\b");
    public final String version;
    public final String notes;
    public final long size;
    final String checksum;

    private ReleaseInfo(String version, String notes, long size, String checksum) {
        this.version = version;
        this.notes = notes;
        this.size = size;
        this.checksum = checksum;
    }

    public boolean isNewer() {
        return VersionUtil.isGreaterVersion(version, SoftInfo.VERSION);
    }

    // 本地开发版可能领先公开版本，界面需单独说明，禁止降级。
    public boolean isOlder() {
        return VersionUtil.isGreaterVersion(SoftInfo.VERSION, version);
    }

    public boolean canDownload() {
        return isNewer() && checksum != null;
    }

    // 忽略源码包和其它构件，缺少安装包或校验值时仍可阅读发布说明。
    static ReleaseInfo parse(String json) {
        JSONObject release = JSON.parseObject(json);
        if (release == null || !"application".equals(release.getString("tag_name"))
                || release.getBooleanValue("draft") || release.getBooleanValue("prerelease"))
            throw new IllegalArgumentException("Invalid application release");
        Matcher version = VERSION.matcher(String.valueOf(release.getString("name")));
        if (!version.find()) throw new IllegalArgumentException("Missing release version");
        String body = release.getString("body");
        String[] lines = body == null ? new String[0] : body.split("\\r?\\n");
        JSONArray assets = release.getJSONArray("assets");
        if (assets != null) for (int i = 0; i < assets.size(); i++) {
            JSONObject asset = assets.getJSONObject(i);
            if (!SoftInfo.PACKAGE_FILE_NAME.equals(asset.getString("name"))) continue;
            String digest = asset.getString("digest");
            String checksum = digest == null || digest.isEmpty() ? legacyChecksum(lines)
                    : digest.matches("(?i)sha256:[a-f0-9]{64}") ? digest.substring(7) : null;
            return new ReleaseInfo(version.group(1), notes(lines), asset.getLongValue("size"), checksum);
        }
        return new ReleaseInfo(version.group(1), notes(lines), 0, null);
    }

    // 兼容旧版发布说明中的校验表，仅接受明确对应主包或独立标注的摘要。
    private static String legacyChecksum(String[] lines) {
        String fallback = null;
        for (String line : lines) {
            if (!line.contains(SoftInfo.PACKAGE_FILE_NAME)
                    && !line.matches("(?i)^[\\s|*`#-]*(?:md5|sha-?256)[\\s:：|*`=]+[a-f0-9]{32,64}[\\s|*`]*$")) continue;
            Matcher hash = HASH.matcher(line);
            while (hash.find()) {
                if (hash.group().length() == 64) return hash.group();
                fallback = hash.group();
            }
        }
        return fallback;
    }

    // 只展示普通文本，不加载发布说明内嵌的图片、样式或远程链接。
    private static String notes(String[] lines) {
        StringBuilder result = new StringBuilder();
        for (String raw : lines) {
            String line = raw.trim();
            if (line.isEmpty() || line.startsWith("|") || line.startsWith("![") || line.matches("[-=_*]{3,}")
                    || HASH.matcher(line).find()) continue;
            line = line.replaceFirst("^#{1,6}\\s*", "").replaceFirst("^[-*+]\\s+", "• ")
                    .replaceAll("\\[([^]]+)]\\([^)]*\\)", "$1").replace("**", "").replace("`", "");
            if (result.length() > 0) result.append('\n');
            result.append(line);
        }
        return result.toString();
    }
}
