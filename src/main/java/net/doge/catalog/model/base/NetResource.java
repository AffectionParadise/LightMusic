package net.doge.catalog.model.base;

/**
 * 网络资源
 */
public interface NetResource extends Resource {
    int getSource();

    String getId();

    // 注册图片就绪后的单次刷新回调。
    void setInvokeLater(Runnable refresh);
}
