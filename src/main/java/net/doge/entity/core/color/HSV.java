package net.doge.entity.core.color;

import lombok.AllArgsConstructor;
import lombok.ToString;

@AllArgsConstructor
@ToString
public class HSV {
    // 0 - 360
    public final float h;
    // 0 - 100
    public final float s;
    // 0 - 100
    public final float v;
}
