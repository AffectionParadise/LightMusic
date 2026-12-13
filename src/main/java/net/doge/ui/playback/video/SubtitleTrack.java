package net.doge.ui.playback.video;

import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// 本地 UTF-8 SRT / WebVTT，时间以媒体毫秒为准，跳转时按起点二分定位。
final class SubtitleTrack {
    private static final int LIMIT = 4 * 1024 * 1024;
    private static final Pattern TIME = Pattern.compile("(?:(\\d{1,3}):)?([0-5]?\\d):([0-5]\\d)[,.](\\d{3})");
    private final List<Cue> cues = new ArrayList<>();

    private static final class Cue {
        final long start, end;
        final String text;

        Cue(long start, long end, String text) {
            this.start = start;
            this.end = end;
            this.text = text;
        }
    }

    static SubtitleTrack read(Path path) throws IOException {
        if (!Files.isRegularFile(path) || Files.size(path) > LIMIT) throw new IOException("Subtitle size");
        SubtitleTrack track = new SubtitleTrack();
        long start = -1, end = -1;
        StringBuilder text = new StringBuilder();
        int length = 0;
        try (java.io.BufferedReader reader = Files.newBufferedReader(path, StandardCharsets.UTF_8)) {
            while (true) {
                String line = reader.readLine();
                if (line == null || line.trim().isEmpty()) {
                    if (start >= 0 && text.length() > 0) track.cues.add(new Cue(start, end, text.toString()));
                    text.setLength(0);
                    start = -1;
                    if (line == null) break;
                    continue;
                }
                if ((length += line.length() + 1) > LIMIT || line.length() > 2048)
                    throw new IOException("Subtitle size");
                line = line.replace("\uFEFF", "").trim();
                if (line.contains("-->")) {
                    String[] times = line.split("\\s*-->\\s*", 2);
                    start = time(times[0]);
                    end = time(times[1].split("\\s+", 2)[0]);
                    if (end <= start) throw new IOException("Subtitle interval");
                } else if (start >= 0) {
                    if (text.length() > 0) text.append('\n');
                    text.append(line);
                    if (text.length() > 4096) throw new IOException("Subtitle cue size");
                }
            }
        }
        if (track.cues.isEmpty()) throw new IOException("No subtitles");
        track.cues.sort(Comparator.comparingLong(c -> c.start));
        return track;
    }

    private static long time(String value) throws IOException {
        Matcher m = TIME.matcher(value);
        if (!m.matches()) throw new IOException("Subtitle time");
        long hours = m.group(1) == null ? 0 : Long.parseLong(m.group(1));
        return ((hours * 60 + Long.parseLong(m.group(2))) * 60 + Long.parseLong(m.group(3))) * 1000
                + Long.parseLong(m.group(4));
    }

    String at(long millis) {
        int lo = 0, hi = cues.size();
        while (lo < hi) {
            int mid = (lo + hi) >>> 1;
            if (cues.get(mid).start <= millis) lo = mid + 1;
            else hi = mid;
        }
        if (lo == 0) return "";
        Cue cue = cues.get(lo - 1);
        return millis < cue.end ? cue.text : "";
    }
}
