package net.doge.platform;

import java.nio.file.Paths;

// 子进程写满错误流时，标准输出仍能读完，且两条流互不混淆。
public final class TerminalChecks {
    public static void main(String[] args) {
        if (args.length > 0) {
            byte[] block = new byte[8192];
            for (int i = 0; i < 128; i++) System.err.write(block, 0, block.length);
            System.out.print("OK");
            return;
        }
        try {
            String java = Paths.get(System.getProperty("java.home"), "bin", "java").toString();
            String result = TerminalUtil.run(true, 10, java, "-cp", System.getProperty("java.class.path"),
                    TerminalChecks.class.getName(), "child");
            if (!"OK".equals(result)) throw new AssertionError("unexpected child output");
        } finally {
            TerminalUtil.shutdown();
        }
    }
}
