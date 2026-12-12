package net.doge.sdk.service.music.tag;

import net.doge.catalog.tag.Tags;
import net.doge.sdk.service.tag.TagLoader;
import net.doge.sdk.service.music.tag.impl.programtag.MeProgramTagReq;

public class ProgramTagReq {
    private static ProgramTagReq instance;

    private ProgramTagReq() {
    }

    public static ProgramTagReq getInstance() {
        if (instance == null) instance = new ProgramTagReq();
        return instance;
    }

    /**
     * 加载节目标签
     *
     * @return
     */
    public void initProgramTag() {
        TagLoader.load(Tags.PROGRAM,
                MeProgramTagReq.getInstance()::initExpProgramTag,
                MeProgramTagReq.getInstance()::initProgramIndexTag);
    }
}
