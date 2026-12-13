package net.doge.catalog.query;

import net.doge.util.core.text.StringUtil;

import java.util.ArrayList;
import java.util.List;

/**
 * 分页请求数据封装
 *
 * @param <E>
 */
public class CommonResult<E> {
    public final List<E> data;
    public final Integer total;
    public final String cursor;

    public CommonResult(List<E> data, Integer total) {
        this(data, total, "");
    }

    public CommonResult(List<E> data, Integer total, String cursor) {
        this.data = data;
        this.total = total;
        this.cursor = cursor;
    }

    // 未知总数与明确的零条结果分开表示。
    public boolean hasTotal() {
        return total != null && total >= 0;
    }

    public boolean hasCursor() {
        return StringUtil.notEmpty(cursor);
    }

    // 构造空的请求数据
    public static <E> CommonResult<E> create() {
        return new CommonResult<>(new ArrayList<>(), 0);
    }
}
