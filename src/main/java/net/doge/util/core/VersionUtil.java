package net.doge.util.core;

import java.math.BigInteger;
import java.util.regex.Pattern;

/**
 * @author Doge
 * @description 版本工具类
 * @date 2020/12/15
 */
public class VersionUtil {
    private static final Pattern VERSION = Pattern.compile("\\d+(?:\\.\\d+)*");

    /**
     * 判断 v1 版本号是否大于 v2
     *
     * @param v1
     * @param v2
     * @return
     */
    public static boolean isGreaterVersion(String v1, String v2) {
        if (v1 == null || v2 == null || !VERSION.matcher(v1).matches() || !VERSION.matcher(v2).matches())
            return false;
        String[] first = v1.split("\\."), second = v2.split("\\.");
        for (int i = 0; i < Math.max(first.length, second.length); i++) {
            BigInteger a = i < first.length ? new BigInteger(first[i]) : BigInteger.ZERO;
            BigInteger b = i < second.length ? new BigInteger(second[i]) : BigInteger.ZERO;
            int order = a.compareTo(b);
            if (order != 0) return order > 0;
        }
        return false;
    }

//    public static void main(String[] args) {
//        System.out.println(isGreaterVersion("1.18", "1.17.19"));
//    }
}
