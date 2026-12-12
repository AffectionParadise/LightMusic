package net.doge.sdk.common;

import net.doge.sdk.provider.bi.BiReqBuilder;
import net.doge.sdk.provider.fs.FsReqBuilder;
import net.doge.sdk.provider.kg.KgReqBuilder;
import net.doge.sdk.provider.kw.KwReqBuilder;
import net.doge.sdk.provider.mg.MgReqBuilder;
import net.doge.sdk.provider.nc.NcReqBuilder;
import net.doge.sdk.provider.qi.QiReqBuilder;
import net.doge.sdk.provider.qq.QqReqBuilder;
import net.doge.sdk.provider.qs.QsReqBuilder;
import net.doge.sdk.provider.mg.MgSearchType;
import net.doge.sdk.provider.qq.QqSearchDevice;
import net.doge.sdk.provider.qq.QqSearchType;
import net.doge.sdk.provider.fs.FsReqOptEnum;
import net.doge.sdk.provider.kg.KgReqOptEnum;
import net.doge.sdk.provider.nc.NcReqOptEnum;
import net.doge.infra.http.HttpRequest;
import net.doge.infra.http.constant.Method;

import java.util.Map;

public class SdkCommon {
    // Cookie
    public static final String KG_COOKIE = "kg_mid=eb822d765480e1e3e6b8c6f2322019c8; kg_dfid=11TWHr0cp8jq4YKe9P3fosEo; kg_dfid_collect=d41d8cd98f00b204e9800998ecf8427e; musicwo17=kugou";
    public static final String HK_COOKIE = "BIDUPSID=BE696A0D51D343798228BD61F26D5647; PSTM=1658997928; BAIDUID=41719925BFDA6FB8DAD817BC8CA07B28:SL=0:NR=10:FG=1; Hm_lvt_4aadd610dfd2f5972f1efee2653a2bc5=1659086001; BAIDUID_BFESS=41719925BFDA6FB8DAD817BC8CA07B28:SL=0:NR=10:FG=1; delPer=0; PSINO=1; BA_HECTOR=20ag2g0ha42galagaga7ko601hgorth16; ZFY=gy2NQKWk6ZhA6AuDxoMpPQs6Og5GSSS7oA7XUkOHKeg:C; PC_TAB_LOG=video_details_page; COMMON_LID=2c19ef6811cbc39c8bbfaafcfcaeba64; BDRCVFR[fb3VbsUruOn]=I67x6TjHwwYf0; hkpcSearch=%u7FDF%u8000%24%24%24hello; H_PS_PSSID=36561_36461_36979_36885_37267_37135_26350_37205; ariaDefaultTheme=undefined; RT=\"z=1&dm=baidu.com&si=fxuvi7wxq45&ss=l7egnei6&sl=17&tt=19ph&bcn=https%3A%2F%2Ffclog.baidu.com%2Flog%2Fweirwood%3Ftype%3Dperf&ld=1xs54&cl=1xt27&ul=1xt6x&hd=1xtb4\"";
    public static final String HF_COOKIE = "bbs_sid=8njuj0o2l21meohocgqj3s1lsk; c04498263b2624f231048f8aea520744=7715e2ac312b8351036f8633cd15e584";
    public static final String BI_COOKIE = "_uuid=9538DF8D-CA4D-28F5-C692-C5B4B312E44E14370infoc; buvid3=DF3C6017-C78A-23EC-7EE8-41090853ED2A14442infoc; b_nut=1695097614; home_feed_column=5; DedeUserID=381984701; DedeUserID__ckMd5=62c28371e08c50b3; CURRENT_FNVAL=4048; rpdid=|(um~Rkm|Jll0J'uYml|m~YJ); buvid_fp_plain=undefined; LIVE_BUVID=AUTO7816953009976873; buvid4=83DE81EC-A37B-1F1D-C096-DA73D7F3529D14442-023091912-wTMxKM%2BXYt%2BXSTf2UGduUA%3D%3D; hit-dyn-v2=1; enable_web_push=DISABLE; header_theme_version=CLOSE; FEED_LIVE_VERSION=V8; fingerprint=6dbfa8e3b4e9f3a86e469c16e7fc1f67; buvid_fp=6dbfa8e3b4e9f3a86e469c16e7fc1f67; browser_resolution=1920-967; SESSDATA=a3d3fad6%2C1739965348%2C5f35b%2A81CjCiSAZFqZeFEjmF3NhqbaYJ9Hh3mlf8g8Bo4TzTVmGNgw-yTwFq3eKlCw9OYESgEJYSVl9WM0l6YTFXM3paRW9RSF9tcGRvbGRpWDhkUmNHbzBLNnM5WnpDWjYwVzR3OG1QRTdWelRmWnpWUTJJTjVqWDhzbzBkaGRycUNQMS1JcEw2bUhhcGx3IIEC; bili_jct=a959bf174a665dd973733e8b41c52dbc";
    // 小丘
    public static final String MAIN_QQ_API = "https://u.y.qq.com/cgi-bin/musicu.fcg";
    // 歌曲封面信息 API (QQ)
    public static final String SONG_IMG_QQ_API = "https://y.gtimg.cn/music/photo_new/T002R500x500M000%s.jpg";
    // 歌手图片 API (QQ)
    public static final String ARTIST_IMG_QQ_API = "https://y.gtimg.cn/music/photo_new/T001R500x500M000%s.jpg";
    // 发姐
    public static final String FA_RADIO_API = "https://www.chatcyf.com/radio/";

    // 构造网易云音乐请求
    public static HttpRequest ncRequest(Method method, String url, String data, Map<NcReqOptEnum, String> options) {
        return NcReqBuilder.getInstance().buildRequest(method, url, data, options);
    }

    // 构造酷狗音乐请求
    public static HttpRequest kgRequest(Map<String, Object> params, String data, Map<KgReqOptEnum, Object> options) {
        return KgReqBuilder.getInstance().buildRequest(params, data, options);
    }

    // 构造 QQ 音乐搜索请求
    public static HttpRequest qqSearchRequest(QqSearchDevice device, QqSearchType type, String keyword, int page, int limit) {
        return QqReqBuilder.getInstance().buildSearchRequest(device, type, keyword, page, limit);
    }

    // 构造 QQ 音乐歌单请求
    public static HttpRequest qqPlaylistRequest(String data) {
        return QqReqBuilder.getInstance().buildPlaylistRequest(data);
    }

    // 构造酷我音乐请求
    public static HttpRequest kwRequest(String url) {
        return KwReqBuilder.getInstance().buildRequest(url);
    }

    // 构造咪咕音乐搜索请求
    public static HttpRequest mgSearchRequest(MgSearchType type, String keyword, int page, int limit) {
        return MgReqBuilder.getInstance().buildSearchRequest(type, keyword, page, limit);
    }

    // 构造千千音乐请求
    public static HttpRequest qiRequest(String baseUrl, Map<String, Object> params) {
        return QiReqBuilder.getInstance().buildRequest(baseUrl, params);
    }

    // 构造哔哩哔哩请求
    public static HttpRequest biRequest(String baseUrl, Map<String, Object> params) {
        return BiReqBuilder.getInstance().buildRequest(baseUrl, params);
    }

    // 构造 5sing 请求
    public static HttpRequest fsRequest(Map<String, Object> params, String data, Map<FsReqOptEnum, Object> options) {
        return FsReqBuilder.getInstance().buildRequest(params, data, options);
    }

    // 构造汽水音乐请求
    public static HttpRequest qsRequest(String baseUrl, Map<String, Object> params) {
        return QsReqBuilder.getInstance().buildRequest(baseUrl, params);
    }
}
