package net.doge.ui.lyrics.folia;

import com.alibaba.fastjson2.JSON;
import com.alibaba.fastjson2.JSONObject;
import net.doge.ui.lyrics.LyricListStyle;

import java.io.ByteArrayOutputStream;
import java.nio.file.Files;
import java.nio.file.Paths;

// 对照社区模组清单，检查打包后的样式 ID、版本和许可。
public final class BundledVisualizerChecks {
    public static void main(String[] args) throws Exception {
        FoliaArchive archive = FoliaArchive.loadEmbedded();
        String prefix = "licenses/folium/";
        ByteArrayOutputStream data = new ByteArrayOutputStream();
        archive.write(archive.find(prefix + "sources.json"), data);
        JSONObject bundled = JSON.parseObject(data.toByteArray());
        JSONObject sources = JSON.parseObject(Files.readAllBytes(Paths.get(System.getProperty("lightmusic.root", "."),
                "third-party/folia/mods/community/sources.json")));
        if (sources.isEmpty() || !sources.equals(bundled)) throw new AssertionError("Rebuild folia/app.asar");
        data.reset();
        archive.write(archive.find(prefix + "catalog.json"), data);
        JSONObject catalog = JSON.parseObject(data.toByteArray());
        if (!catalog.keySet().containsAll(sources.keySet())) throw new AssertionError("Missing community styles");
        for (String mod : catalog.keySet()) {
            JSONObject entry = catalog.getJSONObject(mod);
            String id = "mod:" + mod + ":" + entry.getString("stage");
            if (!id.equals(LyricListStyle.fromId(id).getId())) throw new AssertionError(id);
            JSONObject license = archive.find("licenses/" + entry.getString("license"));
            if (license == null || license.getLongValue("size") == 0)
                throw new AssertionError("Missing license: " + mod);
            if (sources.containsKey(mod) && !sources.getJSONObject(mod).getString("version").equals(entry.getString("version")))
                throw new AssertionError("Mismatched version: " + mod);
        }
        for (LyricListStyle style : LyricListStyle.values()) {
            String id = style.getId();
            if (id.startsWith("mod:") && !catalog.containsKey(id.split(":")[1])) throw new AssertionError(id);
        }
    }
}
