package net.doge.sdk.service.music.tag;

import net.doge.catalog.tag.Tags;
import net.doge.sdk.service.music.tag.impl.programtag.MeProgramTagReq;
import net.doge.sdk.service.tag.TagLoader;

public class ProgramTagReq {
    private static final class Holder {
        static final ProgramTagReq INSTANCE = new ProgramTagReq();
    }

    private ProgramTagReq() {
    }

    public static ProgramTagReq getInstance() {
        return Holder.INSTANCE;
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
