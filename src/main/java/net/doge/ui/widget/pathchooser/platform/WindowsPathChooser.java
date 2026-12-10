package net.doge.ui.widget.pathchooser.platform;

import com.sun.jna.*;
import com.sun.jna.ptr.IntByReference;
import com.sun.jna.ptr.PointerByReference;
import com.sun.jna.win32.StdCallLibrary;
import net.doge.ui.widget.pathchooser.PathChooser;

import java.io.File;
import java.io.IOException;
import java.util.*;

/**
 * 通过 Windows Shell 打开现代文件和文件夹对话框。
 */
public final class WindowsPathChooser {
    private static final Guid CLSID_OPEN = new Guid("DC1C5A9C-E88A-4DDE-A5A1-60F82A20AEF7");
    private static final Guid IID_OPEN = new Guid("D57C7288-D4AD-4768-BE02-9D969532D960");
    private static final Guid CLSID_SAVE = new Guid("C0B4E2F3-BA21-4773-8DBA-335EC946EB8B");
    private static final Guid IID_SAVE = new Guid("84BCCD23-5FDE-4CDB-AEA4-AF64B83D78AB");
    private static final Guid IID_SHELL_ITEM = new Guid("43826D1E-E718-42EE-BC55-A1E261C37BFE");
    private static final int CLSCTX_INPROC_SERVER = 1;
    private static final int COINIT_APARTMENTTHREADED = 2;
    private static final int COINIT_DISABLE_OLE1DDE = 4;
    private static final int FOS_PICKFOLDERS = 0x20;
    private static final int FOS_FORCEFILESYSTEM = 0x40;
    private static final int FOS_ALLOWMULTISELECT = 0x200;
    private static final int SIGDN_FILESYSPATH = 0x80058000;
    private static final int CANCELLED = 0x800704C7;

    // 按 Windows SDK 声明顺序定位 COM 虚表方法
    private static final int RELEASE = 2;
    private static final int SHOW = 3;
    private static final int SET_FILE_TYPES = 4;
    private static final int SET_OPTIONS = 9;
    private static final int GET_OPTIONS = 10;
    private static final int SET_FOLDER = 12;
    private static final int SET_TITLE = 17;
    private static final int GET_RESULT = 20;
    private static final int SET_DEFAULT_EXTENSION = 22;
    private static final int GET_RESULTS = 27;
    private static final int GET_DISPLAY_NAME = 5;
    private static final int GET_COUNT = 7;
    private static final int GET_ITEM_AT = 8;

    // 每次调用在同一个 STA 线程中创建、显示并释放 Shell 对话框
    public static List<File> show(Pointer owner, String title, PathChooser.Mode mode, File directory,
                                  String description, String[] extensions) throws IOException {
        Ole32 ole = Ole32.INSTANCE;
        check(ole.CoInitializeEx(null, COINIT_APARTMENTTHREADED | COINIT_DISABLE_OLE1DDE), "CoInitializeEx");
        try {
            boolean save = mode == PathChooser.Mode.SAVE;
            PointerByReference reference = new PointerByReference();
            check(ole.CoCreateInstance(save ? CLSID_SAVE : CLSID_OPEN, null, CLSCTX_INPROC_SERVER,
                    save ? IID_SAVE : IID_OPEN, reference), "CoCreateInstance");
            Pointer dialog = reference.getValue();
            try {
                configure(dialog, title, mode, directory, description, extensions);
                int result = invoke(dialog, SHOW, owner);
                if (result == CANCELLED) return Collections.emptyList();
                check(result, "IFileDialog.Show");
                if (mode == PathChooser.Mode.MULTI) return readFiles(dialog);
                check(invoke(dialog, GET_RESULT, reference), "IFileDialog.GetResult");
                return Collections.singletonList(readFile(reference.getValue()));
            } finally {
                invoke(dialog, RELEASE);
            }
        } finally {
            ole.CoUninitialize();
        }
    }

    private static void configure(Pointer dialog, String title, PathChooser.Mode mode, File directory,
                                  String description, String[] extensions) throws IOException {
        IntByReference current = new IntByReference();
        check(invoke(dialog, GET_OPTIONS, current), "IFileDialog.GetOptions");
        int options = current.getValue() | FOS_FORCEFILESYSTEM;
        if (mode == PathChooser.Mode.DIRECTORY) options |= FOS_PICKFOLDERS;
        if (mode == PathChooser.Mode.MULTI) options |= FOS_ALLOWMULTISELECT;
        check(invoke(dialog, SET_OPTIONS, options), "IFileDialog.SetOptions");
        check(invoke(dialog, SET_TITLE, new WString(title)), "IFileDialog.SetTitle");
        if (directory != null) setFolder(dialog, directory);
        if (extensions.length == 0) return;

        boolean save = mode == PathChooser.Mode.SAVE;
        setFilters(dialog, !save || extensions.length == 1 ? description : null, extensions);
        if (save)
            check(invoke(dialog, SET_DEFAULT_EXTENSION, new WString(extensions[0])), "IFileDialog.SetDefaultExtension");
    }

    // 用 Shell Item 设置调用方提供的起始文件夹
    private static void setFolder(Pointer dialog, File directory) throws IOException {
        PointerByReference reference = new PointerByReference();
        check(Shell32.INSTANCE.SHCreateItemFromParsingName(new WString(directory.getAbsolutePath()), null,
                IID_SHELL_ITEM, reference), "SHCreateItemFromParsingName");
        Pointer item = reference.getValue();
        try {
            check(invoke(dialog, SET_FOLDER, item), "IFileDialog.SetFolder");
        } finally {
            invoke(item, RELEASE);
        }
    }

    // 为打开窗口提供分组过滤，并为保存窗口提供具体格式选项
    private static void setFilters(Pointer dialog, String description, String[] extensions) throws IOException {
        int group = description == null ? 0 : 1;
        int individual = group == 1 && extensions.length == 1 ? 0 : extensions.length;
        FilterSpec[] filters = (FilterSpec[]) new FilterSpec().toArray(group + individual);
        if (group == 1) {
            filters[0].name = new WString(description);
            filters[0].pattern = new WString("*." + String.join(";*.", extensions));
        }
        for (int i = 0; i < individual; i++) {
            FilterSpec filter = filters[i + group];
            filter.name = new WString(extensions[i].toUpperCase(Locale.ROOT));
            filter.pattern = new WString("*." + extensions[i]);
        }
        check(invoke(dialog, SET_FILE_TYPES, filters.length, filters), "IFileDialog.SetFileTypes");
    }

    private static List<File> readFiles(Pointer dialog) throws IOException {
        PointerByReference reference = new PointerByReference();
        check(invoke(dialog, GET_RESULTS, reference), "IFileOpenDialog.GetResults");
        Pointer items = reference.getValue();
        try {
            IntByReference count = new IntByReference();
            check(invoke(items, GET_COUNT, count), "IShellItemArray.GetCount");
            List<File> files = new ArrayList<>(count.getValue());
            for (int i = 0; i < count.getValue(); i++) {
                check(invoke(items, GET_ITEM_AT, i, reference), "IShellItemArray.GetItemAt");
                files.add(readFile(reference.getValue()));
            }
            return files;
        } finally {
            invoke(items, RELEASE);
        }
    }

    // 读取文件系统路径，并释放 Shell 分配的字符串和对象
    private static File readFile(Pointer item) throws IOException {
        try {
            PointerByReference reference = new PointerByReference();
            check(invoke(item, GET_DISPLAY_NAME, SIGDN_FILESYSPATH, reference), "IShellItem.GetDisplayName");
            Pointer path = reference.getValue();
            try {
                return new File(path.getWideString(0));
            } finally {
                Ole32.INSTANCE.CoTaskMemFree(path);
            }
        } finally {
            invoke(item, RELEASE);
        }
    }

    private static int invoke(Pointer self, int slot, Object... parameters) {
        Pointer method = self.getPointer(0).getPointer((long) slot * Native.POINTER_SIZE);
        Object[] arguments = new Object[parameters.length + 1];
        arguments[0] = self;
        System.arraycopy(parameters, 0, arguments, 1, parameters.length);
        return Function.getFunction(method, Function.ALT_CONVENTION).invokeInt(arguments);
    }

    private static void check(int result, String operation) throws IOException {
        if (result < 0) throw new IOException(String.format("%s failed (HRESULT 0x%08X)", operation, result));
    }

    private interface Ole32 extends StdCallLibrary {
        Ole32 INSTANCE = Native.load("ole32", Ole32.class);

        int CoInitializeEx(Pointer reserved, int options);

        int CoCreateInstance(Guid classId, Pointer outer, int context, Guid interfaceId, PointerByReference object);

        void CoTaskMemFree(Pointer memory);

        void CoUninitialize();
    }

    private interface Shell32 extends StdCallLibrary {
        Shell32 INSTANCE = Native.load("shell32", Shell32.class);

        int SHCreateItemFromParsingName(WString path, Pointer context, Guid interfaceId, PointerByReference item);
    }

    @Structure.FieldOrder({"data1", "data2", "data3", "data4"})
    public static class Guid extends Structure {
        public int data1;
        public short data2;
        public short data3;
        public byte[] data4 = new byte[8];

        Guid(String value) {
            UUID uuid = UUID.fromString(value);
            long msb = uuid.getMostSignificantBits();
            long lsb = uuid.getLeastSignificantBits();
            data1 = (int) (msb >>> 32);
            data2 = (short) (msb >>> 16);
            data3 = (short) msb;
            for (int i = 0; i < data4.length; i++) data4[i] = (byte) (lsb >>> (56 - 8 * i));
        }
    }

    @Structure.FieldOrder({"name", "pattern"})
    public static class FilterSpec extends Structure {
        public WString name;
        public WString pattern;
    }
}
