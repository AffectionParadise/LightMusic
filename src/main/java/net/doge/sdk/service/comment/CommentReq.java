package net.doge.sdk.service.comment;

import net.doge.catalog.model.NetCommentInfo;
import net.doge.catalog.model.base.NetResource;
import net.doge.catalog.query.CommonResult;
import net.doge.catalog.source.NetResourceSource;
import net.doge.sdk.service.comment.impl.*;

public class CommentReq {
    private static final class Holder {
        static final CommentReq INSTANCE = new CommentReq();
    }

    private CommentReq() {
    }

    public static CommentReq getInstance() {
        return Holder.INSTANCE;
    }

    /**
     * 获取评论
     */
    public CommonResult<NetCommentInfo> getComments(NetResource resource, String type, int page, int limit, String cursor) {
        int source = resource.getSource();
        switch (source) {
            case NetResourceSource.NC:
                return NcCommentReq.getInstance().getComments(resource, type, page, limit, cursor);
            case NetResourceSource.KG:
                return KgCommentReq.getInstance().getComments(resource, type, page, limit);
            case NetResourceSource.QQ:
                return QqCommentReq.getInstance().getComments(resource, type, page, limit);
            case NetResourceSource.KW:
                return KwCommentReq.getInstance().getComments(resource, type, page, limit);
            case NetResourceSource.MG:
                return MgCommentReq.getInstance().getComments(resource, type, page, limit, cursor);
            case NetResourceSource.XM:
                return XmCommentReq.getInstance().getComments(resource, type, page, limit);
            case NetResourceSource.HF:
                return HfCommentReq.getInstance().getComments(resource, type, page, limit, cursor);
            case NetResourceSource.GG:
                return GgCommentReq.getInstance().getComments(resource, page, limit);
            case NetResourceSource.FS:
                return FsCommentReq.getInstance().getComments(resource, type, page, limit);
            case NetResourceSource.ME:
                return MeCommentReq.getInstance().getComments(resource, type, page, limit);
            case NetResourceSource.HK:
                return HkCommentReq.getInstance().getComments(resource, page, limit);
            case NetResourceSource.DB:
                return DbCommentReq.getInstance().getComments(resource, type, page, limit);
            case NetResourceSource.BI:
                return BiCommentReq.getInstance().getComments(resource, type, page, limit);
//            case NetMusicSource.YY:
//                return YyCommentReq.getInstance().getComments(resource, type, page, limit, cursor);
            case NetResourceSource.LZ:
                return LzCommentReq.getInstance().getComments(resource, page, limit, cursor);
            case NetResourceSource.QS:
                return QsCommentReq.getInstance().getComments(resource, type, page, limit);
            default:
                return CommonResult.create();
        }
    }
}
