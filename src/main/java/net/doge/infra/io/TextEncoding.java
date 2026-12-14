package net.doge.infra.io;

import com.ibm.icu.text.CharsetDetector;
import com.ibm.icu.text.CharsetMatch;

import java.io.IOException;
import java.nio.ByteBuffer;
import java.nio.CharBuffer;
import java.nio.charset.Charset;
import java.nio.file.Files;
import java.nio.file.Path;

import static java.nio.charset.StandardCharsets.*;

// 仅探测文本，不修改文件。优先 BOM 和严格 UTF-8，旧编码使用项目已有的 ICU 统计模型。
final class TextEncoding {
    private static final int LIMIT = 64 * 1024;

    // 限制采样大小，采样边界截断的多字节字符不算编码错误。
    static Charset detect(Path path) throws IOException {
        try (var input = Files.newInputStream(path)) {
            byte[] bytes = input.readNBytes(LIMIT + 1);
            int length = Math.min(bytes.length, LIMIT);
            ByteBuffer sample = ByteBuffer.wrap(bytes, 0, length);
            if (length >= 4) {
                if (sample.getInt(0) == 0x0000feff) return UTF_32BE;
                if (sample.getInt(0) == 0xfffe0000) return UTF_32LE;
            }
            if (length >= 2) {
                if (sample.getChar(0) == 0xfeff) return UTF_16BE;
                if (sample.getChar(0) == 0xfffe) return UTF_16LE;
            }
            if (length >= 3 && sample.getChar(0) == 0xefbb && bytes[2] == (byte) 0xbf) return UTF_8;
            // 无 BOM 的 UTF-16 时间戳包含规律的零字节，也能通过 UTF-8 解码。
            int even = 0, odd = 0;
            for (int i = 0; i + 1 < length; i += 2) {
                if (bytes[i] == 0) even++;
                if (bytes[i + 1] == 0) odd++;
            }
            if (even >= 3 && even > odd * 4 && even > length / 10) return UTF_16BE;
            if (odd >= 3 && odd > even * 4 && odd > length / 10) return UTF_16LE;
            CharBuffer output = CharBuffer.allocate(length);
            if (!UTF_8.newDecoder().decode(sample, output, length == bytes.length).isError())
                return UTF_8;
            for (CharsetMatch match : new CharsetDetector().setText(bytes).detectAll()) {
                String name = match.getName();
                if (!Charset.isSupported(name) || name.startsWith("UTF-")) continue;
                Charset candidate = Charset.forName(name);
                if (!candidate.newDecoder().decode(sample.rewind(), output.clear(), length == bytes.length).isError())
                    return candidate;
            }
            return UTF_8;
        }
    }
}
