package net.doge.config;

import com.alibaba.fastjson2.JSONArray;
import com.alibaba.fastjson2.JSONObject;
import net.doge.catalog.model.NetMusicInfo;
import net.doge.catalog.model.NetMvInfo;
import net.doge.download.DownloadRecord;
import net.doge.download.Task;
import net.doge.download.TaskType;

import java.util.List;
import java.util.function.Function;

import static net.doge.config.keys.DownloadKeys.*;

// 仅映射任务记录，任务的创建、暂停和完成回调由下载模块负责。
public final class DownloadConfig {
    public static void load(JSONObject data, List<Task> tasks, Function<NetMusicInfo, Task> music,
                            Function<NetMvInfo, Task> video) {
        JSONArray records = ConfigValues.array(data, TASKS);
        for (int i = 0; i < records.size(); i++) {
            int index = i;
            Task task = ConfigValues.read(TASKS + "[" + i + "]", () -> {
                JSONObject row = records.getJSONObject(index);
                Task item;
                switch (row.getIntValue(TASK_TYPE, -1)) {
                    case TaskType.MUSIC:
                        item = music.apply(LibraryConfig.readMusic(row.getJSONObject(TASK_MUSIC_INFO)));
                        break;
                    case TaskType.MV:
                        item = video.apply(LibraryConfig.readMv(row.getJSONObject(TASK_MV_INFO)));
                        break;
                    default:
                        return null;
                }
                item.setDest(row.getString(TASK_DEST));
                item.setFormat(row.getString(TASK_FORMAT));
                item.setLyricFormat(row.getString(TASK_LYRIC_FORMAT));
                item.setName(row.getString(TASK_NAME));
                item.restoreStatus(row.getIntValue(TASK_STATUS));
                item.setFinished(row.getLongValue(TASK_FINISHED));
                item.setTotal(row.getLongValue(TASK_TOTAL));
                return item;
            }, () -> null);
            if (task != null) tasks.add(task);
        }
    }

    public static void save(JSONObject data, List<Task> tasks) {
        JSONArray records = new JSONArray(tasks.size());
        for (int i = 0; i < tasks.size(); i++) {
            DownloadRecord task = tasks.get(i).snapshot();
            JSONObject row = new JSONObject();
            row.put(TASK_DEST, task.destination);
            row.put(TASK_FORMAT, task.format);
            if (task.lyricFormat != null) row.put(TASK_LYRIC_FORMAT, task.lyricFormat);
            row.put(TASK_TYPE, task.type);
            row.put(TASK_NAME, task.name);
            row.put(TASK_STATUS, task.status);
            row.put(TASK_FINISHED, task.bytes);
            row.put(TASK_TOTAL, task.total);
            if (task.type == TaskType.MUSIC)
                row.put(TASK_MUSIC_INFO, LibraryConfig.writeMusic((NetMusicInfo) task.resource));
            else if (task.type == TaskType.MV) row.put(TASK_MV_INFO, LibraryConfig.writeMv((NetMvInfo) task.resource));
            records.add(row);
        }
        data.put(TASKS, records);
    }
}
