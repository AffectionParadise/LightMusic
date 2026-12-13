package net.doge.sdk.service.user.search.impl;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetUserInfo;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.infra.http.HttpRequest;
import net.doge.sdk.common.concurrent.SdkTasks;
import net.doge.sdk.util.SdkUtil;
import net.doge.util.core.PageUtil;
import net.doge.util.core.text.RegexUtil;
import net.doge.util.core.json.JsonUtil;
import org.jsoup.Jsoup;
import org.jsoup.nodes.Document;
import org.jsoup.select.Elements;

import java.awt.image.BufferedImage;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;

public class DbUserSearchReq {
    private static final class Holder {
        static final DbUserSearchReq INSTANCE = new DbUserSearchReq();
    }

    private DbUserSearchReq() {
    }

    public static DbUserSearchReq getInstance() {
        return Holder.INSTANCE;
    }

    // 关键词搜索用户 API (豆瓣)
    private final String SEARCH_USER_DB_API = "https://www.douban.com/j/search";

    /**
     * 根据关键词获取用户
     */
    public CommonResult<NetUserInfo> searchUsers(String keyword, int page, int limit) {
        List<NetUserInfo> r = new ArrayList<>();
        int t = 0;

        final int lim = Math.min(20, limit);
        Map<String, Object> params = new HashMap<>();
        params.put("q", keyword);
        params.put("start", (page - 1) * lim);
        params.put("cat", 1005);
        String userInfoBody = HttpRequest.get(SEARCH_USER_DB_API)
                .queryParams(params)
                .executeAsStr();
        if (userInfoBody == null || !userInfoBody.trim().startsWith("{"))
            throw new IllegalStateException("豆瓣用户搜索未返回 JSON");
        JSONObject userInfoJson = JSONObject.parseObject(userInfoBody);
        JSONArray userArray = userInfoJson.getJSONArray("items");
        if (JsonUtil.notEmpty(userArray)) {
            int to = userInfoJson.getIntValue("total");
            t = PageUtil.totalPage(to, lim) * limit;
            for (int i = 0, len = userArray.size(); i < len; i++) {
                Document doc = Jsoup.parse(userArray.getString(i));
                Elements result = doc.select(".result");
                Elements a = result.select("h3 a");
                Elements info = result.select(".title .info");
                Elements img = result.select(".pic img");

                String userId = RegexUtil.getGroup1("sid: (\\d+)", a.attr("onclick"));
                String userName = a.text().trim();
                String gender = "保密";
                String sr = img.attr("src");
                String avatarThumbUrl = sr.contains("/user") ? sr.replaceFirst("normal", "large") : sr.replaceFirst("/up", "/ul");
                Integer fan = Integer.parseInt(RegexUtil.getGroup1("(\\d+)人关注", info.text()));

                NetUserInfo userInfo = new NetUserInfo();
                userInfo.setSource(NetResourceSource.DB);
                userInfo.setId(userId);
                userInfo.setName(userName);
                userInfo.setGender(gender);
                userInfo.setAvatarThumbUrl(avatarThumbUrl);
                userInfo.setFan(fan);
                SdkTasks.loadImage(userInfo, () -> {
                    BufferedImage coverImgThumb = SdkUtil.extractCover(avatarThumbUrl);
                    userInfo.setAvatarThumb(coverImgThumb);
                });

                r.add(userInfo);
            }
        }
        return new CommonResult<>(r, t);
    }
}
