package net.doge.catalog.match;

import lombok.AllArgsConstructor;
import net.doge.catalog.model.NetMusicInfo;

@AllArgsConstructor
public class MusicCandidate {
    public final NetMusicInfo musicInfo;
    public final double weight;

    @Override
    public String toString() {
        return musicInfo + "：" + weight;
    }
}
