package net.doge.sdk.service.tag;

import net.doge.catalog.source.NetResourceSource;
import net.doge.catalog.tag.TagModule;
import net.doge.catalog.tag.TagTable;
import net.doge.catalog.tag.Tags;
import net.doge.i18n.I18n;
import net.doge.sdk.common.concurrent.SdkTasks;

import java.util.Arrays;
import java.util.Collections;
import java.util.concurrent.CancellationException;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

// 使用打包后的真实预设和离线平台任务验证标签合并，不依赖网络。
public final class TagLoaderChecks {
    public static void main(String[] args) {
        for (Tags group : Tags.values()) {
            TagTable preset = TagLoader.presets(group).build();
            for (int source = 0; source < NetResourceSource.NAMES.length; source++)
                check(preset.names(source).get(0).equals(TagTable.defaultName()), group.name());
        }
        checkRadio();
        checkMerge();
        checkLanguage();
    }

    // 同名电台的频道、分类和排行榜分别使用数字、拼音和排行编号。
    private static void checkRadio() {
        TagTable.Builder rows = TagLoader.presets(Tags.RADIO);
        rows.put("小说", TagModule.CAT_RADIO_XM, "xiaoshuo ");
        rows.put("小说", TagModule.RANK_RADIO_XM, "1 28");
        TagTable snapshot = rows.build();
        rows.put("小说", TagModule.CAT_RADIO_XM, "changed");
        TagTable.Entry entry = snapshot.find("小说");
        check("7".equals(entry.value(TagModule.CHANNEL_RADIO_XM)), "channel");
        check("xiaoshuo ".equals(entry.value(TagModule.CAT_RADIO_XM)), "category");
        check("1 28".equals(entry.value(TagModule.RANK_RADIO_XM)), "rank");
        check(" ".equals(snapshot.find(null).value(TagModule.CAT_GAME_RADIO_DB)), "default space");
        check(snapshot.find("missing").value(TagModule.CAT_RADIO_ME).isEmpty(), "missing");
        try {
            rows.put("x", TagModule.PROGRAM_SEARCH_ME, "1");
            throw new AssertionError("cross-category write");
        } catch (IllegalArgumentException expected) {
            check(expected.getMessage().contains("RADIO"), "wrong category");
        }
    }

    // 后注册的任务先完成，结果顺序仍以注册次序为准。
    private static void checkMerge() {
        ExecutorService pool = Executors.newFixedThreadPool(2);
        CountDownLatch second = new CountDownLatch(1);
        try {
            SdkTasks.configure(pool, Runnable::run);
            TagLoader.load(Tags.REC_PLAYLIST, a -> {
                try {
                    if (!second.await(3, TimeUnit.SECONDS)) throw new AssertionError("parallel providers");
                } catch (InterruptedException ex) {
                    Thread.currentThread().interrupt();
                    throw new CancellationException();
                }
                a.put("A", TagModule.STYLE_PLAYLIST_NC, "1");
                a.put("B", TagModule.STYLE_PLAYLIST_NC, "2");
            }, b -> {
                b.put("B", TagModule.NEW_PLAYLIST_QQ, "3");
                b.put("A", TagModule.STYLE_PLAYLIST_NC, "4");
                second.countDown();
            });
            Tags group = Tags.REC_PLAYLIST;
            String first = TagTable.defaultName();
            check(group.names(NetResourceSource.NC).equals(Arrays.asList(first, "A", "B")), "order");
            check(group.names(NetResourceSource.QQ).equals(Arrays.asList(first, "B")), "source");
            check("4".equals(group.find("A").value(TagModule.STYLE_PLAYLIST_NC)), "override");
            check("2".equals(group.find("B").value(TagModule.STYLE_PLAYLIST_NC)), "retained");
            check("3".equals(group.find("B").value(TagModule.NEW_PLAYLIST_QQ)), "merged");
            group.initialize(() -> {
                throw new AssertionError("duplicate initialization");
            });
        } finally {
            pool.shutdownNow();
            SdkTasks.configure(Runnable::run, Runnable::run);
        }
    }

    // 取消初始化后允许重试，旧语言的默认项仍能定位同一参数。
    private static void checkLanguage() {
        Tags group = Tags.PROGRAM_SEARCH;
        try {
            group.initialize(() -> {
                throw new CancellationException();
            });
        } catch (CancellationException expected) {
            check(!group.ready(), "cancelled");
        }
        TagLoader.load(group);
        int original = I18n.getConfiguredLanguageIndex();
        String first = TagTable.defaultName();
        try {
            I18n.setConfiguredLanguageIndex(1 - original);
            check(!first.equals(TagTable.defaultName()), "translation");
            check(group.names(NetResourceSource.ME).equals(Collections.singletonList(TagTable.defaultName())), "unique");
            check(" ".equals(group.find(first).value(TagModule.PROGRAM_SEARCH_ME)), "previous language");
        } finally {
            I18n.setConfiguredLanguageIndex(original);
        }
    }

    private static void check(boolean valid, String message) {
        if (!valid) throw new AssertionError(message);
    }
}
