package net.doge.catalog.tag;

import net.doge.i18n.I18n;

import java.util.*;

// 一个展示名可映射到多个平台和请求模块，空字符串键专用于本地化默认项。
public final class TagTable {
    final Tags group;
    private final Map<String, Entry> rows = new LinkedHashMap<>();

    private TagTable(Builder builder) {
        group = builder.group;
        builder.rows.forEach((label, values) -> rows.put(label, new Entry(values)));
    }

    public static String defaultName() {
        return I18n.getText("filter.defaultTag");
    }

    // 默认项只在展示时翻译，语言切换不重建服务端标签和请求参数。
    public List<String> names(int source) {
        List<String> labels = new ArrayList<>();
        String first = defaultName();
        labels.add(first);
        rows.forEach((name, entry) -> {
            if (!name.isEmpty() && !first.equals(name) && entry.supports(source)) labels.add(name);
        });
        return Collections.unmodifiableList(labels);
    }

    // 支持切换语言前已经提交的默认选项，平台的原始标签不参加翻译。
    public static boolean isDefault(String name) {
        return name == null || defaultName().equals(I18n.localize(name));
    }

    public Entry find(String name) {
        String key = isDefault(name) ? "" : name;
        return rows.getOrDefault(key, Entry.EMPTY);
    }

    // 参数保留接口约定的空格，例如单个空格表示支持该模块且请求使用默认参数。
    public static final class Entry {
        static final Entry EMPTY = new Entry(new EnumMap<>(TagModule.class));
        private final EnumMap<TagModule, String> values;

        private Entry(EnumMap<TagModule, String> values) {
            this.values = new EnumMap<>(values);
        }

        public String value(TagModule module) {
            return values.getOrDefault(module, "");
        }

        private boolean supports(int source) {
            for (TagModule module : values.keySet()) if (module.source == source) return true;
            return false;
        }
    }

    // 每个加载任务独享一个构建器，按注册顺序合并同名标签。
    public static final class Builder {
        private final Tags group;
        private final Map<String, EnumMap<TagModule, String>> rows = new LinkedHashMap<>();

        public Builder(Tags group) {
            this.group = group;
        }

        public void put(String name, TagModule module, String value) {
            if (module.group != group) throw new IllegalArgumentException(module + " / " + group);
            if (name == null || value == null || value.isEmpty()) return;
            rows.computeIfAbsent(name, ignored -> new EnumMap<>(TagModule.class)).put(module, value);
        }

        public boolean isEmpty() {
            return rows.isEmpty();
        }

        public void merge(Builder other) {
            if (other.group != group) throw new IllegalArgumentException(other.group.name());
            other.rows.forEach((label, values) -> values.forEach((module, value) -> put(label, module, value)));
        }

        public TagTable build() {
            return new TagTable(this);
        }
    }
}
