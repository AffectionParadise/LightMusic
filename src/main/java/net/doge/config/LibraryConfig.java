package net.doge.config;

import net.doge.catalog.model.NetAlbumInfo;
import net.doge.catalog.model.NetArtistInfo;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.model.NetMvInfo;
import net.doge.catalog.model.NetPlaylistInfo;
import net.doge.catalog.model.NetRadioInfo;
import net.doge.catalog.model.NetRankInfo;
import net.doge.catalog.model.NetUserInfo;
import net.doge.library.model.AudioFile;
import net.doge.library.model.LocalPlaylist;
import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.playback.AudioQuality;
import net.doge.catalog.model.base.MusicResource;
import net.doge.catalog.model.base.NetResource;

import java.util.ArrayList;
import java.util.List;
import java.util.function.Consumer;
import java.util.function.Function;

import static net.doge.config.keys.LibraryKeys.*;
import static net.doge.config.keys.ResourceKeys.*;

// 音乐库备份、应用配置、播放历史与队列共用编解码逻辑，只保存还原实体所需字段。
public final class LibraryConfig {
    // 允许只包含部分收藏类型的旧备份，避免把无关 JSON 当成恢复成功。
    public static boolean containsLists(JSONObject data) {
        if (data == null) return false;
        for (String key : new String[]{LOCAL_PLAYLISTS, COLLECTION_PLAYLISTS, PLAYLIST_COLLECTION,
                ALBUM_COLLECTION, ARTIST_COLLECTION, RADIO_COLLECTION, MV_COLLECTION, RANK_COLLECTION, USER_COLLECTION})
            if (data.get(key) instanceof List) return true;
        return false;
    }

    public static final class Favorites<T extends NetResource> {
        private final String key;
        private final Class<T> type;
        private final Function<JSONObject, T> decode;
        private final Function<T, JSONObject> encode;

        private Favorites(String key, Class<T> type, Function<JSONObject, T> decode, Function<T, JSONObject> encode) {
            this.key = key;
            this.type = type;
            this.decode = decode;
            this.encode = encode;
        }

        public void load(JSONObject data, List<NetResource> model) {
            JSONArray items = ConfigValues.array(data, key);
            for (int i = 0; i < items.size(); i++) {
                int index = i;
                T item = ConfigValues.read(key + "[" + i + "]", () -> decode.apply(items.getJSONObject(index)), () -> null);
                if (item != null) model.add(item);
            }
        }

        public void save(JSONObject data, List<NetResource> model) {
            JSONArray items = new JSONArray(model.size());
            for (int i = 0; i < model.size(); i++) items.add(encode.apply(type.cast(model.get(i))));
            data.put(key, items);
        }
    }

    public static final Favorites<NetPlaylistInfo> PLAYLIST = new Favorites<>(
            PLAYLIST_COLLECTION, NetPlaylistInfo.class, LibraryConfig::readPlaylist, LibraryConfig::writePlaylist);
    public static final Favorites<NetAlbumInfo> ALBUM = new Favorites<>(
            ALBUM_COLLECTION, NetAlbumInfo.class, LibraryConfig::readAlbum, LibraryConfig::writeAlbum);
    public static final Favorites<NetArtistInfo> ARTIST = new Favorites<>(
            ARTIST_COLLECTION, NetArtistInfo.class, LibraryConfig::readArtist, LibraryConfig::writeArtist);
    public static final Favorites<NetRadioInfo> RADIO = new Favorites<>(
            RADIO_COLLECTION, NetRadioInfo.class, LibraryConfig::readRadio, LibraryConfig::writeRadio);
    public static final Favorites<NetMvInfo> MV = new Favorites<>(
            MV_COLLECTION, NetMvInfo.class, LibraryConfig::readMv, LibraryConfig::writeMv);
    public static final Favorites<NetRankInfo> RANK = new Favorites<>(
            RANK_COLLECTION, NetRankInfo.class, LibraryConfig::readRank, LibraryConfig::writeRank);
    public static final Favorites<NetUserInfo> USER = new Favorites<>(
            USER_COLLECTION, NetUserInfo.class, LibraryConfig::readUser, LibraryConfig::writeUser);

    // 旧版列表既有文件路径，也有 JSONObject 或编码为字符串的在线歌曲。
    public static void loadTracks(JSONArray tracks, List<MusicResource> model, Consumer<AudioFile> onLocal) {
        for (int i = 0; i < tracks.size(); i++) {
            Object raw = tracks.get(i);
            MusicResource item = ConfigValues.read("track[" + i + "]", () -> {
                if (raw instanceof JSONObject) return readMusic((JSONObject) raw);
                if (!(raw instanceof String)) return null;
                String path = (String) raw;
                if (path.isEmpty()) return null;
                if (path.trim().startsWith("{") && com.alibaba.fastjson2.JSON.isValidObject(path))
                    return readMusic(JSONObject.parseObject(path));
                return new AudioFile(path);
            }, () -> null);
            if (item == null) continue;
            model.add(item);
            if (item instanceof AudioFile) onLocal.accept((AudioFile) item);
        }
    }

    public static JSONArray tracks(List<MusicResource> model) {
        JSONArray items = new JSONArray(model.size());
        for (int i = 0; i < model.size(); i++) {
            MusicResource item = model.get(i);
            if (item instanceof AudioFile) items.add(((AudioFile) item).getPath());
            else if (item instanceof NetMusicInfo) items.add(writeMusic((NetMusicInfo) item));
        }
        return items;
    }

    // 默认歌单沿用已有模型，避免丢失视图、监听器和当前选区的引用。
    public static List<LocalPlaylist> playlists(JSONObject data, boolean local, Consumer<AudioFile> onLocal) {
        String key = local ? LOCAL_PLAYLISTS : COLLECTION_PLAYLISTS;
        JSONArray values = ConfigValues.array(data, key);
        List<LocalPlaylist> result = new ArrayList<>();
        for (int i = 0; i < values.size(); i++) {
            int index = i;
            LocalPlaylist list = ConfigValues.read(key + "[" + i + "]", () -> {
                JSONObject row = values.getJSONObject(index);
                LocalPlaylist playlist = new LocalPlaylist(row.getString(local ? LOCAL_PLAYLIST_NAME : COLLECTION_PLAYLIST_NAME),
                        row.getBooleanValue(local ? LOCAL_PLAYLIST_IS_DEFAULT : COLLECTION_PLAYLIST_IS_DEFAULT, false));
                loadTracks(ConfigValues.array(row, local ? LOCAL_PLAYLIST_MUSIC_LIST : COLLECTION_PLAYLIST_MUSIC_LIST),
                        playlist.getTracks(), onLocal);
                return playlist;
            }, () -> null);
            if (list != null) result.add(list);
        }
        return result;
    }

    public static void savePlaylists(JSONObject data, boolean local, List<LocalPlaylist> lists) {
        JSONArray values = new JSONArray(lists.size());
        for (LocalPlaylist list : lists) {
            JSONObject row = new JSONObject();
            row.put(local ? LOCAL_PLAYLIST_NAME : COLLECTION_PLAYLIST_NAME, list.getName());
            row.put(local ? LOCAL_PLAYLIST_IS_DEFAULT : COLLECTION_PLAYLIST_IS_DEFAULT, list.isDefault());
            row.put(local ? LOCAL_PLAYLIST_MUSIC_LIST : COLLECTION_PLAYLIST_MUSIC_LIST, tracks(list.getTracks()));
            values.add(row);
        }
        data.put(local ? LOCAL_PLAYLISTS : COLLECTION_PLAYLISTS, values);
    }

    static NetMusicInfo readMusic(JSONObject data) {
        int source = data.getIntValue(NET_MUSIC_SOURCE);
        String hash = data.getString(NET_MUSIC_HASH);
        String id = data.getString(NET_MUSIC_ID);
        String programId = data.getString(NET_MUSIC_PROGRAM_ID);
        String name = data.getString(NET_MUSIC_NAME);
        String artist = data.getString(NET_MUSIC_ARTIST);
        String artistId = data.getString(NET_MUSIC_ARTIST_ID);
        String albumName = data.getString(NET_MUSIC_ALBUM_NAME);
        String albumId = data.getString(NET_MUSIC_ALBUM_ID);
        String albumThumbUrl = data.getString(NET_MUSIC_ALBUM_THUMB_URL);
        double duration = data.getDoubleValue(NET_MUSIC_DURATION);
        String mvId = data.getString(NET_MUSIC_MV_ID);
        int qualityType = data.getIntValue(NET_MUSIC_QUALITY_TYPE, AudioQuality.UNKNOWN);

        NetMusicInfo item = new NetMusicInfo();
        item.setSource(source);
        item.setHash(hash);
        item.setId(id);
        item.setProgramId(programId);
        item.setName(name);
        item.setArtist(artist);
        item.setArtistId(artistId);
        item.setAlbumName(albumName);
        item.setAlbumId(albumId);
        item.setAlbumThumbUrl(albumThumbUrl);
        item.setDuration(duration);
        item.setMvId(mvId);
        item.setQualityType(qualityType);
        return item;
    }

    static JSONObject writeMusic(NetMusicInfo item) {
        JSONObject data = new JSONObject();
        data.put(NET_MUSIC_SOURCE, item.getSource());
        data.put(NET_MUSIC_HASH, item.getHash());
        data.put(NET_MUSIC_ID, item.getId());
        data.put(NET_MUSIC_PROGRAM_ID, item.getProgramId());
        data.put(NET_MUSIC_NAME, item.getName());
        data.put(NET_MUSIC_ARTIST, item.getArtist());
        data.put(NET_MUSIC_ARTIST_ID, item.getArtistId());
        data.put(NET_MUSIC_ALBUM_NAME, item.getAlbumName());
        data.put(NET_MUSIC_ALBUM_ID, item.getAlbumId());
        if (item.getAlbumThumbUrl() != null) data.put(NET_MUSIC_ALBUM_THUMB_URL, item.getAlbumThumbUrl());
        data.put(NET_MUSIC_DURATION, item.getDuration());
        data.put(NET_MUSIC_MV_ID, item.getMvId());
        data.put(NET_MUSIC_QUALITY_TYPE, item.getQualityType());
        return data;
    }

    static NetPlaylistInfo readPlaylist(JSONObject data) {
        NetPlaylistInfo item = new NetPlaylistInfo();
        item.setSource(data.getIntValue(NET_PLAYLIST_SOURCE));
        item.setId(data.getString(NET_PLAYLIST_ID));
        item.setName(data.getString(NET_PLAYLIST_NAME));
        item.setCreator(data.getString(NET_PLAYLIST_CREATOR));
        item.setCreatorId(data.getString(NET_PLAYLIST_CREATOR_ID));
        item.setCoverImgThumbUrl(data.getString(NET_PLAYLIST_COVER_IMG_THUMB_URL));
        item.setTrackCount(data.getIntValue(NET_PLAYLIST_TRACK_COUNT, -1));
        item.setPlayCount(data.getLongValue(NET_PLAYLIST_PLAY_COUNT, -1));
        return item;
    }

    static JSONObject writePlaylist(NetPlaylistInfo item) {
        JSONObject data = new JSONObject();
        data.put(NET_PLAYLIST_SOURCE, item.getSource());
        data.put(NET_PLAYLIST_ID, item.getId());
        data.put(NET_PLAYLIST_NAME, item.getName());
        data.put(NET_PLAYLIST_CREATOR, item.getCreator());
        data.put(NET_PLAYLIST_CREATOR_ID, item.getCreatorId());
        data.put(NET_PLAYLIST_COVER_IMG_THUMB_URL, item.getCoverImgThumbUrl());
        data.put(NET_PLAYLIST_TRACK_COUNT, item.getTrackCount());
        data.put(NET_PLAYLIST_PLAY_COUNT, item.getPlayCount());
        return data;
    }

    static NetAlbumInfo readAlbum(JSONObject data) {
        NetAlbumInfo item = new NetAlbumInfo();
        item.setSource(data.getIntValue(NET_ALBUM_SOURCE));
        item.setId(data.getString(NET_ALBUM_ID));
        item.setName(data.getString(NET_ALBUM_NAME));
        item.setArtist(data.getString(NET_ALBUM_ARTIST));
        item.setArtistId(data.getString(NET_ALBUM_ARTIST_ID));
        item.setCoverImgThumbUrl(data.getString(NET_ALBUM_COVER_IMG_THUMB_URL));
        item.setSongNum(data.getIntValue(NET_ALBUM_SONG_NUM, -1));
        item.setPublishTime(data.getString(NET_ALBUM_PUBLISH_TIME));
        return item;
    }

    static JSONObject writeAlbum(NetAlbumInfo item) {
        JSONObject data = new JSONObject();
        data.put(NET_ALBUM_SOURCE, item.getSource());
        data.put(NET_ALBUM_ID, item.getId());
        data.put(NET_ALBUM_NAME, item.getName());
        data.put(NET_ALBUM_ARTIST, item.getArtist());
        data.put(NET_ALBUM_ARTIST_ID, item.getArtistId());
        data.put(NET_ALBUM_COVER_IMG_THUMB_URL, item.getCoverImgThumbUrl());
        data.put(NET_ALBUM_SONG_NUM, item.getSongNum());
        data.put(NET_ALBUM_PUBLISH_TIME, item.getPublishTime());
        return data;
    }

    static NetArtistInfo readArtist(JSONObject data) {
        NetArtistInfo item = new NetArtistInfo();
        item.setSource(data.getIntValue(NET_ARTIST_SOURCE));
        item.setOrganization(data.getBooleanValue(NET_ARTIST_IS_ORGANIZATION));
        item.setId(data.getString(NET_ARTIST_ID));
        item.setName(data.getString(NET_ARTIST_NAME));
        item.setCoverImgUrl(data.getString(NET_ARTIST_COVER_IMG_URL));
        item.setCoverImgThumbUrl(data.getString(NET_ARTIST_COVER_IMG_THUMB_URL));
        item.setSongNum(data.getIntValue(NET_ARTIST_SONG_NUM, -1));
        item.setAlbumNum(data.getIntValue(NET_ARTIST_ALBUM_NUM, -1));
        item.setMvNum(data.getIntValue(NET_ARTIST_MV_NUM, -1));
        return item;
    }

    static JSONObject writeArtist(NetArtistInfo item) {
        JSONObject data = new JSONObject();
        data.put(NET_ARTIST_SOURCE, item.getSource());
        data.put(NET_ARTIST_IS_ORGANIZATION, item.isOrganization());
        data.put(NET_ARTIST_ID, item.getId());
        data.put(NET_ARTIST_NAME, item.getName());
        data.put(NET_ARTIST_COVER_IMG_URL, item.getCoverImgUrl());
        data.put(NET_ARTIST_COVER_IMG_THUMB_URL, item.getCoverImgThumbUrl());
        data.put(NET_ARTIST_SONG_NUM, item.getSongNum());
        data.put(NET_ARTIST_ALBUM_NUM, item.getAlbumNum());
        data.put(NET_ARTIST_MV_NUM, item.getMvNum());
        return data;
    }

    static NetRadioInfo readRadio(JSONObject data) {
        NetRadioInfo item = new NetRadioInfo();
        item.setSource(data.getIntValue(NET_RADIO_SOURCE));
        item.setId(data.getString(NET_RADIO_ID));
        item.setName(data.getString(NET_RADIO_NAME));
        item.setDj(data.getString(NET_RADIO_DJ));
        item.setDjId(data.getString(NET_RADIO_DJ_ID));
        item.setCoverImgUrl(data.getString(NET_RADIO_COVER_IMG_URL));
        item.setCoverImgThumbUrl(data.getString(NET_RADIO_COVER_IMG_THUMB_URL));
        item.setCategory(data.getString(NET_RADIO_CATEGORY));
        item.setTrackCount(data.getIntValue(NET_RADIO_TRACK_COUNT, -1));
        item.setPlayCount(data.getLongValue(NET_RADIO_PLAY_COUNT, -1));
        return item;
    }

    static JSONObject writeRadio(NetRadioInfo item) {
        JSONObject data = new JSONObject();
        data.put(NET_RADIO_SOURCE, item.getSource());
        data.put(NET_RADIO_ID, item.getId());
        data.put(NET_RADIO_NAME, item.getName());
        data.put(NET_RADIO_DJ, item.getDj());
        data.put(NET_RADIO_DJ_ID, item.getDjId());
        data.put(NET_RADIO_COVER_IMG_URL, item.getCoverImgUrl());
        data.put(NET_RADIO_COVER_IMG_THUMB_URL, item.getCoverImgThumbUrl());
        data.put(NET_RADIO_CATEGORY, item.getCategory());
        data.put(NET_RADIO_TRACK_COUNT, item.getTrackCount());
        data.put(NET_RADIO_PLAY_COUNT, item.getPlayCount());
        return data;
    }

    static NetMvInfo readMv(JSONObject data) {
        NetMvInfo item = new NetMvInfo();
        item.setSource(data.getIntValue(NET_MV_SOURCE));
        item.setType(data.getIntValue(NET_MV_TYPE));
        item.setId(data.getString(NET_MV_ID));
        item.setBvId(data.getString(NET_MV_BVID));
        item.setName(data.getString(NET_MV_NAME));
        item.setArtist(data.getString(NET_MV_ARTIST));
        item.setCreatorId(data.getString(NET_MV_CREATOR_ID));
        item.setDuration(data.getDoubleValue(NET_MV_DURATION));
        item.setPubTime(data.getString(NET_MV_PUB_TIME));
        item.setCoverImgUrl(data.getString(NET_MV_COVER_IMG_URL));
        item.setPlayCount(data.getLongValue(NET_MV_PLAY_COUNT, -1));
        return item;
    }

    static JSONObject writeMv(NetMvInfo item) {
        JSONObject data = new JSONObject();
        data.put(NET_MV_SOURCE, item.getSource());
        data.put(NET_MV_TYPE, item.getType());
        data.put(NET_MV_ID, item.getId());
        data.put(NET_MV_BVID, item.getBvId());
        data.put(NET_MV_NAME, item.getName());
        data.put(NET_MV_ARTIST, item.getArtist());
        data.put(NET_MV_CREATOR_ID, item.getCreatorId());
        data.put(NET_MV_DURATION, item.getDuration());
        data.put(NET_MV_PUB_TIME, item.getPubTime());
        data.put(NET_MV_COVER_IMG_URL, item.getCoverImgUrl());
        data.put(NET_MV_PLAY_COUNT, item.getPlayCount());
        return data;
    }

    static NetRankInfo readRank(JSONObject data) {
        NetRankInfo item = new NetRankInfo();
        item.setSource(data.getIntValue(NET_RANK_SOURCE));
        item.setId(data.getString(NET_RANK_ID));
        item.setName(data.getString(NET_RANK_NAME));
        item.setPlayCount(data.getLongValue(NET_RANK_PLAY_COUNT, -1));
        item.setDescription(data.getString(NET_RANK_DESCRIPTION));
        item.setUpdateFre(data.getString(NET_RANK_UPDATE_FRE));
        item.setUpdateTime(data.getString(NET_RANK_UPDATE_TIME));
        item.setCoverImgUrl(data.getString(NET_RANK_COVER_IMG_URL));
        return item;
    }

    static JSONObject writeRank(NetRankInfo item) {
        JSONObject data = new JSONObject();
        data.put(NET_RANK_SOURCE, item.getSource());
        data.put(NET_RANK_ID, item.getId());
        data.put(NET_RANK_NAME, item.getName());
        data.put(NET_RANK_DESCRIPTION, item.getDescription());
        data.put(NET_RANK_PLAY_COUNT, item.getPlayCount());
        data.put(NET_RANK_UPDATE_FRE, item.getUpdateFre());
        data.put(NET_RANK_UPDATE_TIME, item.getUpdateTime());
        data.put(NET_RANK_COVER_IMG_URL, item.getCoverImgUrl());
        return data;
    }

    static NetUserInfo readUser(JSONObject data) {
        NetUserInfo item = new NetUserInfo();
        item.setSource(data.getIntValue(NET_USER_SOURCE));
        item.setId(data.getString(NET_USER_ID));
        item.setName(data.getString(NET_USER_NAME));
        item.setGender(data.getString(NET_USER_GENDER));
        item.setAvatarUrl(data.getString(NET_USER_AVATAR_URL));
        item.setAvatarThumbUrl(data.getString(NET_USER_AVATAR_THUMB_URL));
        item.setFollow(data.getIntValue(NET_USER_FOLLOW, -1));
        item.setFan(data.getIntValue(NET_USER_FAN, -1));
        item.setPlaylistCount(data.getIntValue(NET_USER_PLAYLIST_COUNT, -1));
        item.setRadioCount(data.getIntValue(NET_USER_RADIO_COUNT, -1));
        item.setProgramCount(data.getIntValue(NET_USER_PROGRAM_COUNT, -1));
        return item;
    }

    static JSONObject writeUser(NetUserInfo item) {
        JSONObject data = new JSONObject();
        data.put(NET_USER_SOURCE, item.getSource());
        data.put(NET_USER_ID, item.getId());
        data.put(NET_USER_NAME, item.getName());
        data.put(NET_USER_GENDER, item.getGender());
        data.put(NET_USER_AVATAR_URL, item.getAvatarUrl());
        data.put(NET_USER_AVATAR_THUMB_URL, item.getAvatarThumbUrl());
        data.put(NET_USER_FOLLOW, item.getFollow());
        data.put(NET_USER_FAN, item.getFan());
        data.put(NET_USER_PLAYLIST_COUNT, item.getPlaylistCount());
        data.put(NET_USER_RADIO_COUNT, item.getRadioCount());
        data.put(NET_USER_PROGRAM_COUNT, item.getProgramCount());
        return data;
    }
}
