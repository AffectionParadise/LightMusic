package net.doge.sdk.service.mv.tag;

import net.doge.catalog.tag.Tags;
import net.doge.sdk.service.mv.tag.impl.*;
import net.doge.sdk.service.tag.TagLoader;

public class MvTagReq {
    private static final class Holder {
        static final MvTagReq INSTANCE = new MvTagReq();
    }

    private MvTagReq() {
    }

    public static MvTagReq getInstance() {
        return Holder.INSTANCE;
    }

    /**
     * 加载 MV 标签
     *
     * @return
     */
    public void initMvTag() {
//        Tags.mvTag.put("原生", new String[]{"", "原生", "", "", "", "", "","", "", "", "", "", ""});
//        Tags.mvTag.put("欧美", new String[]{"", "", "", "", "", "", "", "236682735", "", "", "", "", ""});
//        Tags.mvTag.put("音乐", new String[]{"", "", "", "", "", "", "", "", "", "3", "", "", ""});
//        Tags.mvTag.put("电音 (已下线)", new String[]{"", "", "", "", "", "", "", "", "", "194", "", "",""});
//        Tags.mvTag.put("游戏", new String[]{"", "", "", "", "", "", "", "", "", "4", "", "", ""});
//        Tags.mvTag.put("演讲·公开课 (已下线)", new String[]{"", "", "", "", "", "", "", "", "", "39", "", "", ""});
//        Tags.mvTag.put("星海 (已下线)", new String[]{"", "", "", "", "", "", "", "", "", "96", "", "", ""});
//        Tags.mvTag.put("机械 (已下线)", new String[]{"", "", "", "", "", "", "", "", "", "98", "", "", ""});
//        Tags.mvTag.put("科技", new String[]{"", "", "", "", "", "", "", "", "", "188", "", "", ""});
//        Tags.mvTag.put("电脑装机 (已下线)", new String[]{"", "", "", "", "", "", "", "", "", "189", "", "", ""});
//        Tags.mvTag.put("摄影摄像 (已下线)", new String[]{"", "", "", "", "", "", "", "", "", "190", "", "", ""});
//        Tags.mvTag.put("影音智能 (已下线)", new String[]{"", "", "", "", "", "", "", "", "", "191", "", "", ""});
//        Tags.mvTag.put("汽车", new String[]{"", "", "", "", "", "", "", "", "", "223", "", "", ""});
//        Tags.mvTag.put("汽车文化 (已下线)", new String[]{"", "", "", "", "", "", "", "", "", "224", "", "", ""});
//        Tags.mvTag.put("汽车极客 (已下线)", new String[]{"", "", "", "", "", "", "", "", "", "225", "", "", ""});
//        Tags.mvTag.put("智能出行 (已下线)", new String[]{"", "", "", "", "", "", "", "", "", "226", "", "", ""});
//        Tags.mvTag.put("生活", new String[]{"", "", "", "", "", "", "", "", "", "160", "", "", ""});
//        Tags.mvTag.put("搞笑", new String[]{"", "", "", "", "", "", "", "", "", "138", "", "", ""});
//        Tags.mvTag.put("三农", new String[]{"", "", "", "", "", "", "", "", "", "251", "", "", ""});
//        Tags.mvTag.put("美食圈 (重定向)", new String[]{"", "", "", "", "", "", "", "", "", "76", "", "", ""});
//        Tags.mvTag.put("动物圈 (重定向)", new String[]{"", "", "", "", "", "", "", "", "", "75", "", "", ""});
//        Tags.mvTag.put("运动 (重定向)", new String[]{"", "", "", "", "", "", "", "", "", "163", "", "", ""});
//        Tags.mvTag.put("汽车 (重定向)", new String[]{"", "", "", "", "", "", "", "", "", "176", "", "", ""});
//        Tags.mvTag.put("其他 (已下线)", new String[]{"", "", "", "", "", "", "", "", "", "174", "", "", ""});
//        Tags.mvTag.put("美食", new String[]{"", "", "", "", "", "", "", "", "", "211", "", "", ""});
//        Tags.mvTag.put("时尚", new String[]{"", "", "", "", "", "", "", "", "", "155", "", "", ""});
//        Tags.mvTag.put("健身 (重定向)", new String[]{"", "", "", "", "", "", "", "", "", "164", "", "", ""});
//        Tags.mvTag.put("风尚标 (已下线)", new String[]{"", "", "", "", "", "", "", "", "", "192", "", "", ""});
//        Tags.mvTag.put("社会", new String[]{"", "", "", "", "", "", "", "", "", "205", "", "", ""});
//        Tags.mvTag.put("广告", new String[]{"", "", "", "", "", "", "", "", "", "165", "", "", ""});
//        Tags.mvTag.put("广告 (已下线)", new String[]{"", "", "", "", "", "", "", "", "", "166", "", "", ""});
//        Tags.mvTag.put("娱乐", new String[]{"", "", "", "", "", "", "", "", "", "5", "", "", ""});
//        Tags.mvTag.put("综艺", new String[]{"", "", "", "", "", "", "", "", "", "71", "", "", ""});
//        Tags.mvTag.put("Korea相关 (已下线)", new String[]{"", "", "", "", "", "", "", "", "", "131", "", "", ""});
//        Tags.mvTag.put("影视", new String[]{"", "", "", "", "", "", "", "", "", "181", "", "", ""});
//        Tags.mvTag.put("军事", new String[]{"", "", "", "", "", "", "", "", "", "179", "", "", ""});
        TagLoader.load(Tags.MV,
                KgMvTagReq.getInstance()::initMvTag,
                KgMvTagReq.getInstance()::initIpTag,
                QqMvTagReq.getInstance()::initMvTag,
                BiMvTagReq.getInstance()::initPopSeriesVideoTag,
                FaMvTagReq.getInstance()::initVideoTag,
                FaMvTagReq.getInstance()::initLiveTag,
                LzMvTagReq.getInstance()::initVideoTag);
    }
}
