package net.doge.sdk.provider.fs;

import net.doge.infra.http.constant.Method;

import java.util.HashMap;
import java.util.Map;

public class FsReqOptsBuilder {
    // GET 请求
    public static Map<FsReqOptEnum, Object> get(String url) {
        Map<FsReqOptEnum, Object> opts = new HashMap<>();
        opts.put(FsReqOptEnum.METHOD, Method.GET);
        opts.put(FsReqOptEnum.URL, url);
        return opts;
    }
}
