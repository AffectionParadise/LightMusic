package net.doge.sdk.service.motto;

import com.alibaba.fastjson2.JSONObject;
import net.doge.infra.http.HttpRequest;
import net.doge.util.core.text.StringUtil;

import java.util.Arrays;
import java.util.HashMap;
import java.util.Map;

public class MottoReq {
    private static final class Holder {
        static final MottoReq INSTANCE = new MottoReq();
    }

    private MottoReq() {
    }

    public static MottoReq getInstance() {
        return Holder.INSTANCE;
    }

    // 格言 API
    private final String MOTTO_API = "https://v1.hitokoto.cn/";

    /**
     * 获取格言
     *
     * @return
     */
    public String getMotto() {
        Map<String, Object> params = new HashMap<>();
        params.put("encode", "json");
        params.put("lang", "cn");
        params.put("c", Arrays.asList("d", "i"));
        String mottoBody = HttpRequest.get(MOTTO_API)
                .queryParams(params)
                .executeAsStr();
        JSONObject mottoJson = JSONObject.parseObject(mottoBody);
        String content = mottoJson.getString("hitokoto");
        String from = mottoJson.getString("from");
        String fromWho = mottoJson.getString("from_who");
        return "「" + content + "」    —— " + (StringUtil.isEmpty(fromWho) ? "" : fromWho)
                + (StringUtil.isEmpty(from) || from.equals(fromWho) ? "" : String.format("《%s》", from.replaceAll("[《》]", "")));
    }
}
