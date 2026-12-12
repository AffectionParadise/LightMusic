package net.doge.library.model;

import lombok.Getter;
import lombok.Setter;
import net.doge.catalog.model.base.MusicResource;

import java.util.ArrayList;
import java.util.List;

// 歌单按实例区分，即使名称和内容相同，也可独立修改。
@Getter
@Setter
public class LocalPlaylist {
    private final boolean isDefault;
    private String name;
    private List<MusicResource> tracks = new ArrayList<>();

    public LocalPlaylist(String name) {
        this(name, false);
    }

    public LocalPlaylist(String name, boolean isDefault) {
        this.name = name;
        this.isDefault = isDefault;
    }
}
