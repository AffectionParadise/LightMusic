package net.doge.sdk.service.music.info;

import java.util.ArrayList;
import java.util.List;

import net.doge.i18n.I18n;
import net.doge.playback.AudioQuality;
import net.doge.platform.Format;
import net.doge.catalog.search.MusicSearchType;
import net.doge.catalog.source.NetResourceSource;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.match.MusicCandidate;
import net.doge.catalog.match.MusicSourceMatcher;
import net.doge.sdk.service.music.info.impl.musicurl.*;
import net.doge.sdk.service.music.search.MusicSearchReq;
import net.doge.util.core.StringUtil;

import java.util.HashSet;
import java.util.Set;

public class MusicUrlReq {
    private static MusicUrlReq instance;

    private MusicUrlReq() {
    }

    public static MusicUrlReq getInstance() {
        if (instance == null) instance = new MusicUrlReq();
        return instance;
    }

    /**
     * 补充 NetMusicInfo 的 url
     */
    public void fillMusicUrl(NetMusicInfo musicInfo, boolean forDownload) {
        if (forDownload) {
            // 歌曲信息是完整的且音质与设置的音质相同
            if (musicInfo.hasDownUrl() && musicInfo.isDownQualityMatch()) return;
            // 若无链接，直接换源
            String url = fetchMusicUrl(musicInfo, true);
            if (StringUtil.notEmpty(url)) musicInfo.setDownUrl(url);
            else fillAvailableMusicUrl(musicInfo, true);
            String realUrl = musicInfo.getDownUrl();
            // 未找到任何链接，跳出
            if (StringUtil.isEmpty(realUrl)) return;
            if (realUrl.contains(".mp3") || realUrl.contains(".wav")) musicInfo.setDownFormat(Format.MP3);
            else if (realUrl.contains(".flac")) musicInfo.setDownFormat(Format.FLAC);
            else if (realUrl.contains(".m4a")) musicInfo.setDownFormat(Format.M4A);
            // 更新音质
            musicInfo.setDownQuality(AudioQuality.downQuality);
        } else {
            // 歌曲信息是完整的且音质与设置的音质相同
            if (musicInfo.hasPlayUrl() && musicInfo.isPlayQualityMatch()) return;
            musicInfo.setPlayUrl(null);
            // 若无链接，直接换源
            String url = fetchMusicUrl(musicInfo, false);
            if (StringUtil.notEmpty(url)) musicInfo.setPlayUrl(url);
            else fillAvailableMusicUrl(musicInfo, false);
            String realUrl = musicInfo.getPlayUrl();
            // 未找到任何链接，跳出
            if (StringUtil.isEmpty(realUrl)) return;
            if (realUrl.contains(".mp3") || realUrl.contains(".wav")) musicInfo.setPlayFormat(Format.MP3);
            else if (realUrl.contains(".flac")) musicInfo.setPlayFormat(Format.FLAC);
            else if (realUrl.contains(".m4a")) musicInfo.setPlayFormat(Format.M4A);
            // 更新音质
            musicInfo.setPlayQuality(AudioQuality.preferredPlaybackQuality());
        }
    }

    /**
     * 根据歌曲 id 获取歌曲地址
     */
    public String fetchMusicUrl(NetMusicInfo musicInfo, boolean forDownload) {
        if (forDownload) return fetchMusicUrl(musicInfo, AudioQuality.downQuality);
        int preferred = AudioQuality.preferredPlaybackQuality();
        String url = fetchMusicUrl(musicInfo, preferred);
        if (StringUtil.isEmpty(url) && preferred != AudioQuality.playQuality)
            url = fetchMusicUrl(musicInfo, AudioQuality.playQuality);
        return url;
    }

    private String fetchMusicUrl(NetMusicInfo musicInfo, int quality) {
        int source = musicInfo.getSource();
        switch (source) {
            case NetResourceSource.NC:
                return NcMusicUrlReq.getInstance().fetchMusicUrl(musicInfo, quality);
            case NetResourceSource.KG:
                return KgMusicUrlReq.getInstance().fetchMusicUrl(musicInfo, quality);
            case NetResourceSource.QQ:
                return QqMusicUrlReq.getInstance().fetchMusicUrl(musicInfo, quality);
            case NetResourceSource.KW:
                return KwMusicUrlReq.getInstance().fetchMusicUrl(musicInfo, quality);
            case NetResourceSource.MG:
                return MgMusicUrlReq.getInstance().fetchMusicUrl(musicInfo, quality);
            case NetResourceSource.QI:
                return QiMusicUrlReq.getInstance().fetchMusicUrl(musicInfo);
            case NetResourceSource.HF:
                return HfMusicUrlReq.getInstance().fetchMusicUrl(musicInfo);
            case NetResourceSource.GG:
                return GgMusicUrlReq.getInstance().fetchMusicUrl(musicInfo);
            case NetResourceSource.FS:
                return FsMusicUrlReq.getInstance().fetchMusicUrl(musicInfo, quality);
            case NetResourceSource.XM:
                return XmMusicUrlReq.getInstance().fetchMusicUrl(musicInfo);
            case NetResourceSource.ME:
                return MeMusicUrlReq.getInstance().fetchMusicUrl(musicInfo, quality);
            case NetResourceSource.BI:
                return BiMusicUrlReq.getInstance().fetchMusicUrl(musicInfo);
            case NetResourceSource.FA:
                return FaMusicUrlReq.getInstance().fetchMusicUrl(musicInfo);
            case NetResourceSource.LZ:
                return LzMusicUrlReq.getInstance().fetchMusicUrl(musicInfo, quality);
            case NetResourceSource.QS:
                return QsMusicUrlReq.getInstance().fetchMusicUrl(musicInfo, quality);
            default:
                return "";
        }
    }

    /**
     * 从匹配的歌曲中查找可用音源
     */
    private void fillAvailableMusicUrl(NetMusicInfo musicInfo, boolean forDownload) {
        MusicSourceMatcher matcher = new MusicSourceMatcher(musicInfo);
        Set<String> attemptedTracks = new HashSet<>();
        String keywords = musicInfo.toKeywords();
        if (tryFillAvailableMusicUrl(musicInfo, forDownload, matcher, keywords, attemptedTracks)) return;
        String alternative = matcher.getAlternativeSearchKeywords();
        if (!keywords.equals(alternative))
            tryFillAvailableMusicUrl(musicInfo, forDownload, matcher, alternative, attemptedTracks);
    }

    // 按匹配顺序取链，补搜时跳过已经尝试过的音源
    private boolean tryFillAvailableMusicUrl(NetMusicInfo musicInfo, boolean forDownload, MusicSourceMatcher matcher,
                                             String keywords, Set<String> attemptedTracks) {
        CommonResult<NetMusicInfo> result = MusicSearchReq.getInstance().searchMusic(NetResourceSource.ALL, MusicSearchType.NORMAL,
                I18n.getText("defaultTag"), keywords, 1, 20);
        for (MusicCandidate candidate : rankCandidates(matcher, result.data, musicInfo.hasDuration())) {
            NetMusicInfo info = candidate.musicInfo;
            if (!attemptedTracks.add(info.getSource() + ":" + info.getId())) continue;
            String url = fetchMusicUrl(info, forDownload);
            if (StringUtil.isEmpty(url)) continue;
            if (forDownload) musicInfo.setDownUrl(url);
            else musicInfo.setPlayUrl(url);
            if (!musicInfo.hasDuration()) {
                if (!info.hasDuration()) tryLoadCandidateDuration(info);
                if (info.hasDuration()) musicInfo.setDuration(info.getDuration());
            }
            return true;
        }
        return false;
    }

    // 仅补查通过初筛且缺时长的高分候选，保留初筛次序作为同分时的顺序。
    private List<MusicCandidate> rankCandidates(MusicSourceMatcher matcher, List<NetMusicInfo> tracks, boolean hasDuration) {
        if (!hasDuration) return matcher.findCandidates(tracks, false);
        List<NetMusicInfo> shortlist = new ArrayList<>();
        int remaining = 3;
        for (MusicCandidate candidate : matcher.findCandidates(tracks, true)) {
            NetMusicInfo track = candidate.musicInfo;
            if (remaining > 0 && !track.hasDuration() && tryLoadCandidateDuration(track)) remaining--;
            shortlist.add(track);
        }
        return matcher.findCandidates(shortlist, false);
    }

    private boolean tryLoadCandidateDuration(NetMusicInfo musicInfo) {
        // 当前只有咪咕支持用歌曲详情补查时长
        if (musicInfo.getSource() != NetResourceSource.MG || musicInfo.hasDuration()) return false;
        MusicInfoReq.getInstance().fillDuration(musicInfo);
        return true;
    }
}
