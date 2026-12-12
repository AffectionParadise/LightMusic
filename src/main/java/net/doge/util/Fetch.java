//package net.doge.util;
//
//import net.doge.entity.core.lyric.LyricData;
//import net.doge.entity.core.lyric.Statement;
//import net.doge.util.core.http.HttpRequest;
//import net.doge.util.core.http.constant.Header;
//
//import java.io.File;
//import java.util.List;
//
//public class Fetch {
//    public static void main(String[] args) {
//        String url = "https://www.missevan.com/sound/senddm";
//        int soundId = 11988218;
//        double offset = 0;
//        LyricData lyricData = new LyricData(new File(args[0]));
//        List<Statement> statements = lyricData.getStatements();
//        Statement stmt = statements.get(0);
//        if ("···".equals(stmt.getPlainLyric())) statements.remove(0);
//        for (Statement st : statements) {
//            HttpRequest request = HttpRequest.post(url)
//                    .form("sound_id", soundId)
//                    .form("border", "true")
//                    .form("color", "#ffffff")
//                    .form("date", System.currentTimeMillis() / 1000)
//                    .form("dbid", args[1])
//                    .form("hash", args[2])
//                    .form("mode", "4")
//                    .form("pool", "0")
//                    .form("position", "absolute")
//                    .form("size", "25")
//                    .form("stime", st.getTime() + offset)
//                    .form("text", st.getPlainLyric())
//                    .cookie(System.getenv("MISSEVAN_COOKIE"))
//                    .referer(String.format("https://www.missevan.com/sound/player?id=%s", soundId))
//                    .userAgent("Mozilla/5.0 (Windows NT 10.0; Win64; x64) AppleWebKit/537.36 " +
//                            "(KHTML, like Gecko) Chrome/107.0.0.0 Safari/537.36 Edg/107.0.1418.35")
//                    .header(Header.ORIGIN, "https://www.missevan.com");
//            String body = request.executeAsStr();
//            System.out.println(body);
//        }
//
/// /        String str = FileUtil.readStr(new File(args[0]));
/// /        List<String> gs = RegexUtil.findAllGroup0("[A-Z_]+_TIP", str);
/// /        List<String> gs2 = RegexUtil.findAllGroup0("\".*?\"", str);
/// /        for (int i = 0, s = gs.size(); i < s; i++) {
/// /            String s1 = gs.get(i);
/// /            String s2 = gs2.get(i);
/// /            String[] words = s1.split("_");
/// /            StringBuilder sb = new StringBuilder();
/// /            for (String w : words) {
/// /                sb.append(w.substring(0, 1).toUpperCase() + w.substring(1).toLowerCase());
/// /            }
/// /            System.out.println(String.format("langJson.put(\"%s\", new String[]{%s, \"\"});", sb.substring(0, 1).toLowerCase()+sb.substring(1), s2));
/// /        }
/// /        System.out.println();
/// /        for (int i = 0, s = gs.size(); i < s; i++) {
/// /            String s1 = gs.get(i);
/// /            String[] words = s1.split("_");
/// /            StringBuilder sb = new StringBuilder();
/// /            for (String w : words) {
/// /                sb.append(w.substring(0, 1).toUpperCase() + w.substring(1).toLowerCase());
/// /            }
/// /            System.out.println(String.format("private final String %s = I18n.getText(\"%s\");", s1, sb.substring(0, 1).toLowerCase()+sb.substring(1)));
/// /        }
//    }
//}
