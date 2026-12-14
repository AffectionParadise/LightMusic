package net.doge.library.metadata;

import net.doge.catalog.model.MediaInfo;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.infra.image.ImageConstants;
import net.doge.infra.image.ImageFiles;
import net.doge.infra.io.FileUtil;
import net.doge.infra.log.LogUtil;
import net.doge.library.model.AudioFile;
import net.doge.util.core.text.StringUtil;
import org.jaudiotagger.audio.AudioFileIO;
import org.jaudiotagger.audio.AudioHeader;
import org.jaudiotagger.audio.flac.metadatablock.MetadataBlockDataPicture;
import org.jaudiotagger.tag.FieldDataInvalidException;
import org.jaudiotagger.tag.FieldKey;
import org.jaudiotagger.tag.Tag;
import org.jaudiotagger.tag.id3.valuepair.ImageFormats;
import org.jaudiotagger.tag.images.Artwork;
import org.jaudiotagger.tag.images.StandardArtwork;
import org.jaudiotagger.tag.reference.PictureTypes;

import java.awt.image.BufferedImage;
import java.io.File;
import java.util.logging.Level;
import java.util.logging.Logger;

/**
 * @author Doge
 * @description 音乐工具类
 * @date 2020/12/11
 */
public class MediaUtil {

    static {
        // 关闭 jaudiotagger 日志
        Logger.getLogger("org.jaudiotagger").setLevel(Level.OFF);
    }

    /**
     * 获取音频文件时长
     *
     * @param file
     */
    public static double getDuration(AudioFile file) {
        if (file == null || !file.exists()) return 0;
        try {
            org.jaudiotagger.audio.AudioFile af = AudioFileIO.read(file);
            AudioHeader audioHeader = af.getAudioHeader();
            return getDuration(audioHeader);
        } catch (Exception e) {
            LogUtil.error(e);
            return 0;
        }
    }

    // 从头信息获取音频文件时长
    private static double getDuration(AudioHeader audioHeader) {
        return audioHeader.getPreciseTrackLength();
    }

    /**
     * 为音频文件写入信息(包含曲名、艺术家、专辑、封面图片)
     *
     * @param sourcePath
     * @param musicInfo
     */
    public static void writeAudioFileInfo(String sourcePath, NetMusicInfo musicInfo) {
        musicInfo.afterCoverLoad(() -> doWrite(sourcePath, musicInfo));
    }

    private static void doWrite(String sourcePath, NetMusicInfo musicInfo) {
        String name = musicInfo.getName();
        String artist = musicInfo.getArtist();
        String albumName = musicInfo.getAlbumName();
        BufferedImage albumImg = musicInfo.hasAlbumImage() ? musicInfo.getAlbumImage() : null;

        File source = new File(sourcePath);
        try {
            org.jaudiotagger.audio.AudioFile af = AudioFileIO.read(source);
            Tag tag = af.getTagAndConvertOrCreateAndSetDefault();

            // 下载补全信息时，缺图不覆盖音源文件已有的内嵌封面。
            if (albumImg != null) setAlbumImageToTag(albumImg, tag);
            setFieldToTag(tag, FieldKey.TITLE, name);
            setFieldToTag(tag, FieldKey.ARTIST, artist);
            setFieldToTag(tag, FieldKey.ALBUM, albumName);

            af.commit();
        } catch (Exception e) {
            LogUtil.error(e);
        }
    }

    /**
     * 为音频文件写入信息(通过 MediaInfo)
     *
     * @param audioFile
     * @param mediaInfo
     */
    public static void writeAudioFileInfo(AudioFile audioFile, MediaInfo mediaInfo) {
        updateTags(audioFile, null, mediaInfo);
    }

    // 编辑时只写有变化的字段，避免重新编码未替换的封面或合并原文件中的多值标签。
    public static boolean updateTags(AudioFile audioFile, MediaInfo original, MediaInfo edited) {
        try {
            org.jaudiotagger.audio.AudioFile af = AudioFileIO.read(audioFile);
            Tag tag = af.getTagAndConvertOrCreateAndSetDefault();
            if (original == null || edited.getAlbumImage() != original.getAlbumImage())
                setAlbumImageToTag(edited.getAlbumImage(), tag);
            for (MetadataField field : MetadataField.values()) {
                String value = field.read(edited);
                if (original != null && field.read(original).equals(value)) continue;
                if (field == MetadataField.BPM && !StringUtil.isEmpty(value) && !StringUtil.isNumber(value)) {
                    if (original == null) continue;
                    return false;
                }
                setFieldToTag(tag, field.key, value);
            }
            af.commit();
            return true;
        } catch (Exception e) {
            LogUtil.error(e);
            return false;
        }
    }

    // 为 Tag 写入封面图片
    private static void setAlbumImageToTag(BufferedImage albumImg, Tag tag) throws FieldDataInvalidException {
        if (albumImg == ImageConstants.DEFAULT_IMG) return;
        // 设置封面之前必须先清除原有的字段！
        tag.deleteArtworkField();
        if (albumImg == null) return;
        MetadataBlockDataPicture picture = new MetadataBlockDataPicture(ImageFiles.toBytes(albumImg), PictureTypes.DEFAULT_ID, ImageFormats.MIME_TYPE_PNG, "",
                albumImg.getWidth(), albumImg.getHeight(), 24, 0);
        StandardArtwork artwork = StandardArtwork.createArtworkFromMetadataBlockDataPicture(picture);
        tag.setField(artwork);
    }

    // 为 Tag 设置 Field
    private static void setFieldToTag(Tag tag, FieldKey key, String str) throws FieldDataInvalidException {
        if (StringUtil.isEmpty(str)) tag.deleteField(key);
        else tag.setField(key, str);
    }

    /**
     * 补全 AudioFile 信息(格式、曲名、艺术家、专辑、时长)
     *
     * @param file
     * @return
     */
    public static void fillAudioFileInfo(AudioFile file) {
        if (file == null || !file.exists()) return;
        try {
            file.setFormat(FileUtil.getSuffix(file).toLowerCase());

            org.jaudiotagger.audio.AudioFile af = AudioFileIO.read(file);
            Tag tag = af.getTagAndConvertOrCreateAndSetDefault();

            String title = StringUtil.fixEncoding(tag.getFirst(FieldKey.TITLE));
            String artist = StringUtil.fixEncoding(tag.getFirst(FieldKey.ARTIST));
            String album = StringUtil.fixEncoding(tag.getFirst(FieldKey.ALBUM));

            file.setSongName(title);
            file.setArtist(artist);
            file.setAlbum(album);
            // 从头信息获取时长
            file.setDuration(getDuration(af.getAudioHeader()));
        } catch (Exception e) {
            LogUtil.error(e);
        }
    }

    /**
     * 从文件获取封面图片，若没有，返回 null
     *
     * @param source
     * @return
     */
    public static BufferedImage getAlbumImage(AudioFile source) {
        try {
            BufferedImage albumImage = null;
            org.jaudiotagger.audio.AudioFile af = AudioFileIO.read(source);
            Tag tag = af.getTagAndConvertOrCreateAndSetDefault();
            Artwork artwork = tag.getFirstArtwork();
            if (artwork != null) albumImage = (BufferedImage) artwork.getImage();
            return albumImage;
        } catch (Exception e) {
            LogUtil.error(e);
            return null;
        }
    }

    /**
     * 获取额外的音频元信息
     *
     * @param source
     * @return
     */
    public static MediaInfo getExtraMediaInfo(AudioFile source) {
        MediaInfo result = readTags(source, false);
        return result == null ? new MediaInfo() : result;
    }

    // 编辑器读取同一次文件快照；读取失败不能用空表单覆盖源文件。
    public static MediaInfo readTags(AudioFile source, boolean withArtwork) {
        try {
            org.jaudiotagger.audio.AudioFile af = AudioFileIO.read(source);
            Tag tag = af.getTagAndConvertOrCreateAndSetDefault();
            MediaInfo info = new MediaInfo();
            for (MetadataField field : MetadataField.values())
                field.write(info, StringUtil.fixEncoding(tag.getFirst(field.key)));
            if (withArtwork) {
                Artwork artwork = tag.getFirstArtwork();
                if (artwork != null) info.setAlbumImage((BufferedImage) artwork.getImage());
            }
            return info;
        } catch (Exception e) {
            LogUtil.error(e);
            return null;
        }
    }

    /**
     * 读取音频文件内嵌歌词
     *
     * @param source
     * @return
     */
    public static String getEmbeddedLyric(AudioFile source) {
        try {
            org.jaudiotagger.audio.AudioFile af = AudioFileIO.read(source);
            Tag tag = af.getTagAndConvertOrCreateAndSetDefault();

            return StringUtil.fixEncoding(tag.getFirst(FieldKey.LYRICS));
        } catch (Exception e) {
            LogUtil.error(e);
            return "";
        }
    }
}
