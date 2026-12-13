package net.doge.sdk.service.playlist.tag.impl.recplaylisttag;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.tag.TagModule;
import net.doge.catalog.tag.TagTable;
import net.doge.infra.http.constant.Method;
import net.doge.sdk.common.SdkCommon;
import net.doge.sdk.provider.nc.NcReqOptEnum;
import net.doge.sdk.provider.nc.NcReqOptsBuilder;
import net.doge.util.core.json.JsonUtil;

import java.util.Map;

public class NcRecPlaylistTagReq {
    private static final class Holder {
        static final NcRecPlaylistTagReq INSTANCE = new NcRecPlaylistTagReq();
    }

    private NcRecPlaylistTagReq() {
    }

    public static NcRecPlaylistTagReq getInstance() {
        return Holder.INSTANCE;
    }

    // 曲风 API (网易云)
    private final String STYLE_NC_API = "https://music.163.com/api/tag/list/get";

    /**
     * 网易云曲风
     *
     * @return
     */
    public void initRecPlaylistTag(TagTable.Builder entries) {
        Map<NcReqOptEnum, String> options = NcReqOptsBuilder.weapi();
        String tagBody = SdkCommon.ncRequest(Method.POST, STYLE_NC_API, "{}", options)
                .executeAsStr();
        JSONObject tagJson = JSONObject.parseObject(tagBody);
        JSONArray tags = tagJson.getJSONArray("data");
        for (int i = 0, len = tags.size(); i < len; i++) {
            JSONObject tag = tags.getJSONObject(i);

            String name = tag.getString("tagName");
            String id = tag.getString("tagId");

            entries.put(name, TagModule.STYLE_PLAYLIST_NC, id);
            // 子标签
            JSONArray subTags = tag.getJSONArray("childrenTags");
            if (JsonUtil.isEmpty(subTags)) continue;
            for (int j = 0, s = subTags.size(); j < s; j++) {
                JSONObject subTag = subTags.getJSONObject(j);

                String subName = subTag.getString("tagName");
                String subId = subTag.getString("tagId");

                entries.put(subName, TagModule.STYLE_PLAYLIST_NC, subId);
                // 孙子标签
                JSONArray ssTags = subTag.getJSONArray("childrenTags");
                if (JsonUtil.isEmpty(ssTags)) continue;
                for (int k = 0, l = ssTags.size(); k < l; k++) {
                    JSONObject ssTag = ssTags.getJSONObject(k);

                    String ssName = ssTag.getString("tagName");
                    String ssId = ssTag.getString("tagId");

                    entries.put(ssName, TagModule.STYLE_PLAYLIST_NC, ssId);
                }
            }
        }
    }
}
