package net.doge.sdk.service.rank.fetch.impl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetRankInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.infra.http.HttpRequest;
import net.doge.infra.http.HttpResponse;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.util.SdkUtil;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class KwRankFetchReq {
    private static final class Holder {
        static final KwRankFetchReq INSTANCE = new KwRankFetchReq();
    }

    private KwRankFetchReq() {
    }

    public static KwRankFetchReq getInstance() {
        return Holder.INSTANCE;
    }

    // 获取榜单 API (酷我)
    private final String GET_RANK_KW_API = "https://kuwo.cn/api/www/bang/bang/bangMenu";
    private final String GET_RANK_KW_API_V2 = "http://qukudata.kuwo.cn/q.k";
    // 获取推荐榜单 API (酷我)
//    private final String GET_REC_RANK_KW_API = "https://kuwo.cn/api/www/bang/index/bangList?&httpsStatus=1";

    /**
     * 获取所有榜单
     */
    public CommonResult<NetRankInfo> getRanks() {
        List<NetRankInfo> r = new ArrayList<>();
        int t = 0;

        Map<String, Object> params = new HashMap<>();
        params.put("httpsStatus", 1);
        HttpResponse resp = SdkCommon.kwRequest(GET_RANK_KW_API)
                .queryParams(params)
                .execute();
        if (resp.isSuccessful()) {
            String rankInfoBody = resp.body();
            JSONObject rankInfoJson = JSONObject.parseObject(rankInfoBody);
            JSONArray data = rankInfoJson.getJSONArray("data");
            for (int i = 0, len = data.size(); i < len; i++) {
                JSONArray rankArray = data.getJSONObject(i).getJSONArray("list");
                for (int j = 0, s = rankArray.size(); j < s; j++) {
                    JSONObject rankJson = rankArray.getJSONObject(j);

                    String rankId = rankJson.getString("sourceid");
                    String rankName = rankJson.getString("name");
                    String coverImgUrl = rankJson.getString("pic");
                    String description = rankJson.getString("intro");
                    String updateFre = rankJson.getString("pub");

                    NetRankInfo rankInfo = new NetRankInfo();
                    rankInfo.setSource(NetResourceSource.KW);
                    rankInfo.setId(rankId);
                    rankInfo.setName(rankName);
                    rankInfo.setCoverImgUrl(coverImgUrl);
                    rankInfo.setUpdateFre(updateFre);
                    rankInfo.setDescription(description);
                    SdkTasks.loadImage(() -> {
                        BufferedImage coverImgThumb = SdkUtil.extractCover(coverImgUrl);
                        rankInfo.setCoverImgThumb(coverImgThumb);
                    });

                    r.add(rankInfo);
                }
            }
        }
        return new CommonResult<>(r, t);
    }

    /**
     * 获取所有榜单
     */
    public CommonResult<NetRankInfo> getRanksV2() {
        List<NetRankInfo> r = new ArrayList<>();
        int t = 0;

        Map<String, Object> params = new HashMap<>();
        params.put("op", "query");
        params.put("cont", "tree");
        params.put("node", 2);
        params.put("pn", 0);
        params.put("rn", 1000);
        params.put("fmt", "json");
        params.put("level", 2);
        HttpResponse resp = HttpRequest.get(GET_RANK_KW_API_V2)
                .queryParams(params)
                .execute();
        if (resp.isSuccessful()) {
            String rankInfoBody = resp.body();
            JSONObject rankInfoJson = JSONObject.parseObject(rankInfoBody);
            JSONArray data = rankInfoJson.getJSONArray("child");
            for (int i = 0, len = data.size(); i < len; i++) {
                JSONObject rankJson = data.getJSONObject(i);

                String rankId = rankJson.getString("sourceid");
                String rankName = rankJson.getString("name");
                String coverImgUrl = rankJson.getString("pic");
                String updateTime = rankJson.getString("info").replaceFirst("更新于", "");

                NetRankInfo rankInfo = new NetRankInfo();
                rankInfo.setSource(NetResourceSource.KW);
                rankInfo.setId(rankId);
                rankInfo.setName(rankName);
                rankInfo.setCoverImgUrl(coverImgUrl);
                rankInfo.setUpdateTime(updateTime);
                rankInfo.setDescription("");
                SdkTasks.loadImage(() -> {
                    BufferedImage coverImgThumb = SdkUtil.extractCover(coverImgUrl);
                    rankInfo.setCoverImgThumb(coverImgThumb);
                });

                r.add(rankInfo);
            }
        }
        return new CommonResult<>(r, t);
    }

//    /**
//     * 获取所有榜单
//     */
//    public CommonResult<NetRankInfo> getRecRanks() {
//        List<NetRankInfo> r = new LinkedList<>();
//        int t = 0;
//
    //            HttpResponse resp = kwRequest(GET_REC_RANK_KW_API)
//                    .referer("https://kuwo.cn/rankList")
//                    .executeAsync();
//            if (resp.isSuccessful()) {
//                String rankInfoBody = resp.body();
//                JSONObject rankInfoJson = JSONObject.parseObject(rankInfoBody);
//                JSONArray data = rankInfoJson.getJSONArray("data");
//                for (int i = 0, len = data.size(); i < len; i++) {
//                    JSONObject rankJson = data.getJSONObject(i);
//
//                    String rankId = rankJson.getString("id");
//                    String rankName = rankJson.getString("name");
//                    String coverImgUrl = rankJson.getString("pic");
//                    String updateTime = rankJson.getString("pub");
//                    String desc = "";
//
//                    NetRankInfo rankInfo = new NetRankInfo();
//                    rankInfo.setSource(NetMusicSource.KW);
//                    rankInfo.setId(rankId);
//                    rankInfo.setName(rankName);
//                    rankInfo.setCoverImgUrl(coverImgUrl);
//                    rankInfo.setUpdateTime(updateTime);
//                    rankInfo.setDescription(desc);
//                    SdkTasks.loadImage(() -> {
//                        BufferedImage coverImgThumb = SdkUtil.extractCover(coverImgUrl);
//                        rankInfo.setCoverImgThumb(coverImgThumb);
//                    });
//
//                    r.add(rankInfo);
//                }
//            }
//            return new CommonResult<>(r, t);
//    }
}
