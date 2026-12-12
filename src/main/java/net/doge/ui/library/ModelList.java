package net.doge.ui.library;

import net.doge.catalog.model.base.MusicResource;
import net.doge.library.model.LocalPlaylist;

import javax.swing.*;
import java.util.AbstractList;
import java.util.List;
import java.util.RandomAccess;

// 在 UI 边界暴露同一份有序数据，拖动、导入和保存无需复制或双向同步。
public final class ModelList<E> extends AbstractList<E> implements RandomAccess {
    private final DefaultListModel<E> model;

    public ModelList(DefaultListModel<E> model) {
        this.model = model;
    }

    // 第一次显示从配置加载的歌单时创建视图模型，以后沿用原模型及其监听器。
    public static DefaultListModel<MusicResource> bind(LocalPlaylist playlist) {
        List<MusicResource> tracks = playlist.getTracks();
        if (tracks instanceof ModelList) return ((ModelList<MusicResource>) tracks).model;
        DefaultListModel<MusicResource> model = new DefaultListModel<>();
        for (MusicResource track : tracks) model.addElement(track);
        playlist.setTracks(new ModelList<>(model));
        return model;
    }

    @Override
    public int size() {
        return model.size();
    }

    @Override
    public E get(int index) {
        return model.get(index);
    }

    @Override
    public E set(int index, E item) {
        return model.set(index, item);
    }

    @Override
    public void add(int index, E item) {
        model.add(index, item);
    }

    @Override
    public E remove(int index) {
        return model.remove(index);
    }

    @Override
    public void clear() {
        model.clear();
    }
}
