package net.doge.platform;

/**
 * @author Doge
 * @description 文件格式
 * @date 2020/12/7
 */
public class Format {
    // 音视频文件格式
    public static final String AIF = "aif";
    public static final String AIFF = "aiff";
    public static final String M3U8 = "m3u8";
    public static final String M4A = "m4a";
    public static final String M4V = "m4v";
    public static final String MP3 = "mp3";
    public static final String MP4 = "mp4";
    public static final String WAV = "wav";
    public static final String FLAC = "flac";
    public static final String FLV = "flv";
    public static final String OGG = "ogg";
    public static final String OPUS = "opus";
    public static final String AAC = "aac";

    public static final String[] AUDIO_TYPE_SUPPORTED = {AIF, AIFF, M3U8, M4A, M4V, MP3, MP4, WAV, FLAC, OGG, OPUS, AAC};

    // 只识别路径末尾的真实扩展名，签名参数和片段中的文件名不参与判断。
    public static String audioSuffix(String address) {
        if (address == null) return null;
        int query = address.indexOf('?'), hash = address.indexOf('#');
        int end = query < 0 ? address.length() : query;
        if (hash >= 0) end = Math.min(end, hash);
        int dot = address.lastIndexOf('.', end - 1);
        if (dot < 0 || end - dot > 5) return null;
        int scheme = address.indexOf("://");
        int host = address.startsWith("//") ? 2 : scheme >= 0 && scheme < dot ? scheme + 3 : -1;
        if (host >= 0 && address.lastIndexOf('/', dot) < host) return null;
        for (String type : AUDIO_TYPE_SUPPORTED)
            if (end - dot == type.length() + 1 && address.regionMatches(true, dot + 1, type, 0, type.length()))
                return type;
        return null;
    }

    // 歌词文件格式
    public static final String LRC = "lrc";
    public static final String LML = "lml";

    // 图片文件格式
    public static final String JPG = "jpg";
    public static final String JPEG = "jpeg";
    public static final String PNG = "png";
    public static final String GIF = "gif";
    public static final String BMP = "bmp";
    public static final String WBMP = "wbmp";
    public static final String JFIF = "jfif";
    public static final String WEBP = "webp";

    public static final String[] READ_IMAGE_TYPE_SUPPORTED = {JPG, JPEG, PNG, GIF, BMP, WBMP, JFIF};
    public static final String[] WRITE_IMAGE_TYPE_SUPPORTED = {JPG, JPEG, PNG, GIF, BMP};
}
