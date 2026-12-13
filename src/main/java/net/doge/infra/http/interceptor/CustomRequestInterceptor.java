package net.doge.infra.http.interceptor;

import net.doge.util.core.text.StringUtil;
import okhttp3.Interceptor;
import okhttp3.Request;
import okhttp3.Response;
import org.jetbrains.annotations.NotNull;

import java.io.IOException;
import java.util.HashMap;
import java.util.Map;

/**
 * 自定义请求拦截器
 */
public class CustomRequestInterceptor implements Interceptor {
    // 只在不存在时才添加的 Header
    private final Map<String, String> conditionalHeaders;

    // 创建客户端时复制默认请求头，单次请求指定的值优先。
    public CustomRequestInterceptor(Map<String, String> defaults) {
        conditionalHeaders = new HashMap<>(defaults);
    }

    @NotNull
    @Override
    public Response intercept(@NotNull Chain chain) throws IOException {
        Request original = chain.request();
        Request.Builder builder = original.newBuilder();

        // 添加条件 Header (只在不存在时)
        for (Map.Entry<String, String> entry : conditionalHeaders.entrySet()) {
            String name = entry.getKey();
            if (StringUtil.notEmpty(original.header(name))) continue;
            String value = entry.getValue();
            builder.header(name, value);
        }

        return chain.proceed(builder.build());
    }
}
