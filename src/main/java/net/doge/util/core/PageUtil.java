package net.doge.util.core;

/**
 * @author Doge
 * @description 分页工具类
 * @date 2020/12/15
 */
public class PageUtil {
    /**
     * 获取总页数
     *
     * @param total
     * @param limit
     * @return
     */
    public static int totalPage(int total, int limit) {
        if (limit <= 0) return 0;
        int pageIntPart = total / limit;
        return total % limit == 0 ? pageIntPart : pageIntPart + 1;
    }

    /**
     * 获取总页数(至少返回一页)
     *
     * @param total
     * @param limit
     * @return
     */
    public static int totalPageAtLeastOne(int total, int limit) {
        return Math.max(totalPage(total, limit), 1);
    }

    // 平台未提供总数时仍允许显示已返回的第一页。
    public static int totalPageAtLeastOne(Integer total, int limit) {
        return total == null ? 1 : totalPageAtLeastOne(total.intValue(), limit);
    }
}
