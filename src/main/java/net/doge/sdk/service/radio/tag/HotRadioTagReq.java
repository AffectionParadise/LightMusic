package net.doge.sdk.service.radio.tag;

import net.doge.catalog.tag.Tags;
import net.doge.sdk.service.tag.TagLoader;
import net.doge.sdk.service.radio.tag.impl.*;

public class HotRadioTagReq {
    private static HotRadioTagReq instance;

    private HotRadioTagReq() {
    }

    public static HotRadioTagReq getInstance() {
        if (instance == null) instance = new HotRadioTagReq();
        return instance;
    }

    /**
     * 加载电台标签
     *
     * @return
     */
    public void initRadioTag() {
        TagLoader.load(Tags.RADIO,
                NcHotRadioTagReq.getInstance()::initHotRadioTag,
                NcHotRadioTagReq.getInstance()::initRecRadioTag,
                MgHotRadioTagReq.getInstance()::initHotRadioTag,
                XmHotRadioTagReq.getInstance()::initRadioTag,
                XmHotRadioTagReq.getInstance()::initRankTag,
                MeHotRadioTagReq.getInstance()::initRadioTag,
                DbHotRadioTagReq.getInstance()::initRadioTag,
                DbHotRadioTagReq.getInstance()::initGameRadioTag);
    }
}
