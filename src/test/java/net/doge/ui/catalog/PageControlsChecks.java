package net.doge.ui.catalog;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;

import static net.doge.ui.catalog.PageControls.Move.*;

// 覆盖列表、详情共用的分页边界，尤其是平台没有提供总页数的情形。
public final class PageControlsChecks {
    public static void main(String[] args) {
        List<Integer> requests = new ArrayList<>();
        PageControls.Page middle = new PageControls.Page(3, 8, requests::add);
        middle.move(FIRST, "");
        middle.move(PREVIOUS, "");
        middle.move(NEXT, "");
        middle.move(LAST, "");
        middle.move(JUMP, "6");
        middle.move(JUMP, "");
        for (String input : new String[]{"0", "9", "-1", "x", "9999999999"})
            if (!"illegalPageMsg".equals(middle.move(JUMP, input))) throw new AssertionError(input);
        PageControls.Page only = new PageControls.Page(1, 1, requests::add);
        if (!"firstPageMsg".equals(only.move(PREVIOUS, ""))) throw new AssertionError("first");
        if (!"lastPageMsg".equals(only.move(NEXT, ""))) throw new AssertionError("last");
        PageControls.Page unknown = new PageControls.Page(5, -1, requests::add);
        unknown.move(NEXT, "");
        if (!"unknownPageCount".equals(unknown.move(LAST, ""))) throw new AssertionError("unknown");
        if (!requests.equals(Arrays.asList(1, 2, 4, 8, 6, 6))) throw new AssertionError(requests);
    }
}
