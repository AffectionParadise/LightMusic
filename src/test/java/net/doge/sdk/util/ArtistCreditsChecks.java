package net.doge.sdk.util;

import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.ArtistCredits;
import net.doge.catalog.model.NetMusicInfo;

// 检查歌手与 ID 的逐项配对、缺项、历史记录以及各平台的字段别名。
public final class ArtistCreditsChecks {
    public static void main(String[] args) {
        verify("{'artists':[{'name':'甲','id':12},{'name':'乙','id':34}]}", "甲、乙", "12、34");
        verify("{'artist':'旧值','ar':[{'name':'甲','id':1},{'name':'乙','id':2}]}", "甲、乙", "1、2");
        verify("{'artists':[],'singers':[{'base':{'author_name':'A','author_id':17}},null,"
                + "{'singer_name':'B','singer_mid':'m2','id':2},{'name':'C','mid':'','id':3}]}", "A、B、C", "17、m2、3");
        verify("{'singer':[{'name':'A','mid':'aa','id':1},{'name':'B','mid':'bb','id':2}]}", "A、B", "aa、bb");
        verify("{'singer':'甲|乙','singerId':'101|202'}", "甲、乙", "101、202");
        verify("{'ARTIST':'甲&乙','ARTISTID':'101,202'}", "甲、乙", "101、202");
        verify("{'artists':['甲','乙'],'artistId':'6,7'}", "甲、乙", "6、7");
        verify("{'artists':[{'name':'A','id':0},{'name':'B','id':2},{'name':'C'}]}", "A、B、C", "、2、");
        verify("{'author_info':[{'base':{'author_name':'甲'},'author_id':'7'}]}", "甲", "7");
        verify("{'artist':'AC/DC','artistid':'4'}", "AC/DC", "4");
        verify("{'id':'track','name':'Song','mid':'song'}", "", "");
        verify("{'ar':[{'name':'A'},{'name':'B'}]}", "A、B", "");
        verify("{'artists':['A','B','C'],'artistIds':[1,null,3]}", "A、B、C", "1、、3");
        verify("{'artist':{'name':'B','id':2},'ar':[{'name':'A','id':1},{'name':'B'}]}", "A、B", "1、2");
        verify("{'artists':[{'name':'A','id':1},{'name':'B'}],'singerInfo':[{'name':'B','id':2}]}",
                "A、B", "1、2");
        verify("{'artists':[{'name':'A'},{'name':'B','id':2}],'artistId':2}", "A、B", "、2");
        verify("{'artists':[{'name':'A','id':1},{'name':'B','id':2}],'creator':{'name':'Publisher','id':3}}",
                "A、B", "1、2");
        verify("{'artists':['A','A'],'singer':{'name':'A','id':1}}", "A、A", "");
        verify("{}", "", "");
        if (!SdkUtil.parseArtist(null).isEmpty() || !SdkUtil.parseArtistId(null).isEmpty())
            throw new AssertionError("null");
        NetMusicInfo track = new NetMusicInfo();
        track.setArtist("A、B");
        track.setArtistId("11");
        track.mergeArtistCredits(new ArtistCredits("B", "22"));
        if (!"11、22".equals(track.getArtistId())) throw new AssertionError("partial details");
        track.mergeArtistCredits(new ArtistCredits("A、B", "11、22"));
        track.mergeArtistCredits(new ArtistCredits("A", "11"));
        if (!"11、22".equals(track.getArtistId()) || !"A、B".equals(track.getArtist())) throw new AssertionError("merge");
        if (!"22".equals(new ArtistCredits("A、B", "、22").firstId())) throw new AssertionError("cover fallback");
    }

    private static void verify(String json, String names, String ids) {
        JSONObject data = JSONObject.parseObject(json);
        if (!names.equals(SdkUtil.parseArtist(data)) || !ids.equals(SdkUtil.parseArtistId(data)))
            throw new AssertionError(json + " -> " + SdkUtil.parseArtist(data) + " / " + SdkUtil.parseArtistId(data));
    }
}
