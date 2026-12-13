package net.doge.util.core.collection;

import java.util.*;

/**
 * @author Doge
 * @description
 * @date 2020/12/15
 */
public class ListUtil {
    /**
     * 创建带多个元素的 list
     *
     * @param elements
     * @param <T>
     * @return
     */
    public static <T> List<T> of(T... elements) {
        List<T> list = new ArrayList<>(elements.length);
        Collections.addAll(list, elements);
        return list;
    }

    /**
     * 判断 list 是否不为空
     *
     * @param list
     * @return
     */
    public static <T> boolean notEmpty(List<T> list) {
        return list != null && !list.isEmpty();
    }

    /**
     * 删除最后一个与 value 相等的元素
     *
     * @param list
     * @param value
     */
    public static void removeLastOccurrence(List<?> list, Object value) {
        int index = list.lastIndexOf(value);
        if (index >= 0) list.remove(index);
    }

    /**
     * 查找元素位置，找不到返回 -1
     *
     * @param list
     * @param obj
     * @return
     */
    public static <T> int indexOf(List<T> list, Object obj) {
        return list == null ? -1 : list.indexOf(obj);
    }

    /**
     * 判断两个 list 忽略顺序后是否相等
     *
     * @param list1
     * @param list2
     * @return
     */
    public static <T> boolean equalsIgnoreOrder(List<T> list1, List<T> list2) {
        if (list1 == list2) return true;
        if (list1 == null || list2 == null) return false;
        if (list1.size() != list2.size()) return false;
        Map<T, Integer> countMap = new HashMap<>();
        for (T e : list1) countMap.merge(e, 1, Integer::sum);
        for (T e : list2) {
            Integer c = countMap.get(e);
            if (c == null || c == 0) return false;
            countMap.put(e, c - 1);
        }
        return true;
    }

    /**
     * 将 list 中的所有 l 交错合并
     *
     * @param list
     * @param <T>
     * @return
     */
    public static <T> List<T> joinAll(List<List<T>> list) {
        if (!notEmpty(list)) return new ArrayList<>();
        Deque<Iterator<T>> remaining = new ArrayDeque<>();
        for (List<T> items : list)
            if (notEmpty(items)) remaining.addLast(items.iterator());
        Set<T> unique = new LinkedHashSet<>();
        while (!remaining.isEmpty()) {
            Iterator<T> items = remaining.removeFirst();
            unique.add(items.next());
            if (items.hasNext()) remaining.addLast(items);
        }
        return new ArrayList<>(unique);
    }

    /**
     * list 原地去重
     *
     * @param list
     */
    public static <T> void distinct(List<T> list) {
        Set<T> set = new LinkedHashSet<>(list);
        list.clear();
        list.addAll(set);
    }
}
