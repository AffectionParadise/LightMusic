package net.doge.library.metadata;

import net.doge.catalog.model.MediaInfo;
import org.jaudiotagger.tag.FieldKey;

import java.util.function.BiConsumer;
import java.util.function.Function;

// 显式绑定标签和实体属性，调整表单顺序不会改变读写目标。
public enum MetadataField {
    TITLE(FieldKey.TITLE, MediaInfo::getTitle, MediaInfo::setTitle),
    ARTIST(FieldKey.ARTIST, MediaInfo::getArtist, MediaInfo::setArtist),
    ALBUM(FieldKey.ALBUM, MediaInfo::getAlbum, MediaInfo::setAlbum),
    GENRE(FieldKey.GENRE, MediaInfo::getGenre, MediaInfo::setGenre),
    LYRICS(FieldKey.LYRICS, MediaInfo::getLyrics, MediaInfo::setLyrics),
    LYRICIST(FieldKey.LYRICIST, MediaInfo::getLyricist, MediaInfo::setLyricist),
    YEAR(FieldKey.YEAR, MediaInfo::getYear, MediaInfo::setYear),
    RATING(FieldKey.RATING, MediaInfo::getRating, MediaInfo::setRating),
    BPM(FieldKey.BPM, MediaInfo::getBpm, MediaInfo::setBpm),
    KEY(FieldKey.KEY, MediaInfo::getKey, MediaInfo::setKey),
    COMMENT(FieldKey.COMMENT, MediaInfo::getComment, MediaInfo::setComment),
    RECORD_LABEL(FieldKey.RECORD_LABEL, MediaInfo::getRecordLabel, MediaInfo::setRecordLabel),
    MOOD(FieldKey.MOOD, MediaInfo::getMood, MediaInfo::setMood),
    OCCASION(FieldKey.OCCASION, MediaInfo::getOccasion, MediaInfo::setOccasion),
    LANGUAGE(FieldKey.LANGUAGE, MediaInfo::getLanguage, MediaInfo::setLanguage),
    COUNTRY(FieldKey.COUNTRY, MediaInfo::getCountry, MediaInfo::setCountry),
    VERSION(FieldKey.VERSION, MediaInfo::getVersion, MediaInfo::setVersion),
    COPYRIGHT(FieldKey.COPYRIGHT, MediaInfo::getCopyright, MediaInfo::setCopyright);

    final FieldKey key;
    private final Function<MediaInfo, String> getter;
    private final BiConsumer<MediaInfo, String> setter;

    MetadataField(FieldKey key, Function<MediaInfo, String> getter, BiConsumer<MediaInfo, String> setter) {
        this.key = key;
        this.getter = getter;
        this.setter = setter;
    }

    public String read(MediaInfo info) {
        String value = getter.apply(info);
        return value == null ? "" : value;
    }

    public void write(MediaInfo info, String value) {
        setter.accept(info, value);
    }
}
