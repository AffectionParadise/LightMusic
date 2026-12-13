package net.doge.download;

import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.model.NetMvInfo;
import net.doge.infra.io.FileUtil;
import net.doge.util.core.text.StringUtil;

import java.nio.charset.StandardCharsets;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// 只格式化下载文件，缓存键、显示标题和历史任务路径不受命名偏好影响。
public final class DownloadNaming {
    public static final String TITLE_FIRST = "{title} - {artist}";
    public static final String ARTIST_FIRST = "{artist} - {title}";
    public static final DownloadNaming DEFAULT = new DownloadNaming(TITLE_FIRST);
    private static final Pattern FIELD = Pattern.compile("\\{(title|artist|id)\\}");
    private static final Pattern RESERVED = Pattern.compile("(?i)^(con|prn|aux|nul|com[1-9]|lpt[1-9])(?:\\.|$)");
    public final String template;

    private DownloadNaming(String template) {
        this.template = template;
    }

    public static boolean valid(String template) {
        if (template == null || template.length() > 120 || !template.contains("{title}")) return false;
        String literal = FIELD.matcher(template).replaceAll("");
        return !literal.contains("{") && !literal.contains("}") && literal.equals(FileUtil.filterFileName(literal));
    }

    public static DownloadNaming from(String template) {
        return TITLE_FIRST.equals(template) || !valid(template) ? DEFAULT : new DownloadNaming(template);
    }

    public String music(NetMusicInfo music, String extension) {
        if (this == DEFAULT) return fileName(music.toDownloadFileBaseName(), extension);
        return format(music.getName(), music.getArtist(), music.getId(), extension);
    }

    public String video(NetMvInfo video) {
        if (this == DEFAULT) return fileName(video.toDownloadFileBaseName(), video.getDownFormat());
        return format(video.getName(), video.getArtist(), video.getId(), video.getDownFormat());
    }

    private String format(String title, String artist, String id, String extension) {
        String pattern = template;
        if (StringUtil.isEmpty(artist) && ARTIST_FIRST.equals(template))
            pattern = "{title}";
        Matcher fields = FIELD.matcher(pattern);
        StringBuffer name = new StringBuffer();
        while (fields.find()) {
            String key = fields.group(1);
            String value = "title".equals(key) ? title : "artist".equals(key) ? artist : id;
            fields.appendReplacement(name, Matcher.quoteReplacement(value == null ? "" : value));
        }
        fields.appendTail(name);
        return fileName(name.toString(), extension);
    }

    // 为扩展名和重名编号留出空间，避免多字节曲名超过文件系统的单段长度。
    private static String fileName(String value, String extension) {
        String name = FileUtil.filterFileName(value == null ? "" : value).trim();
        if (name.isEmpty() || name.equals(".") || name.equals("..") || RESERVED.matcher(name).find()) name = "_" + name;
        name = StringUtil.shorten(name, 230);
        if (name.getBytes(StandardCharsets.UTF_8).length > 230) {
            int length = 0, bytes = 0;
            while (length < name.length()) {
                int code = name.codePointAt(length);
                bytes += code < 128 ? 1 : code < 2048 ? 2 : code < 65536 ? 3 : 4;
                if (bytes > 230) break;
                length += Character.charCount(code);
            }
            name = name.substring(0, length);
        }
        return name + "." + FileUtil.filterFileName(String.valueOf(extension));
    }
}
