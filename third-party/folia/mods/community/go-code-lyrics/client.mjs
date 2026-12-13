// src/timing/timeline.ts
var graphemes = new Intl.Segmenter(void 0, {granularity: "grapheme"});
var lexical = new Intl.Segmenter(void 0, {granularity: "word"});
var splitGlyphs = (text) => Array.from(graphemes.segment(text), (item) => item.segment);

function upperBound(array, value, key) {
    let lo = 0, hi = array.length;
    while (lo < hi) {
        const mid = Math.floor((lo + hi) / 2);
        if (key(array[mid]) <= value)
            lo = mid + 1;
        else
            hi = mid;
    }
    return lo;
}

var validTime = (n) => Number.isFinite(n);

function buildLine(source, index, next, duration, smooth, segment) {
    const text = source.fullText;
    const glyphs = splitGlyphs(text);
    const offsets = [0];
    for (const glyph of glyphs)
        offsets.push(offsets[offsets.length - 1] + glyph.length);
    const boundary = new Map(offsets.map((offset, i) => [offset, i]));
    const words = source.words || [];
    const firstWord = words.find((w) => validTime(w.startTime));
    const untimed = !validTime(source.startTime) && !firstWord;
    const start = validTime(source.startTime) ? source.startTime : firstWord?.startTime ?? 0;
    let end = [source.endTime, next, duration].find((t) => validTime(t) && t > start) ?? start + 2.5;
    for (const word of words)
        if (validTime(word.endTime))
            end = Math.max(end, word.endTime);
    const parts = segment?.(source) ?? Array.from(lexical.segment(text));
    const multipleWords = parts.filter((p) => p.isWordLike).length > 1;
    const anchors = [];
    let search = 0;

    function match(word, limit) {
        if (!word.text || !validTime(word.startTime) || !validTime(word.endTime) || word.endTime < word.startTime)
            return false;
        const pos = text.indexOf(word.text, search);
        if (pos < 0 || pos + word.text.length > limit)
            return false;
        const from = boundary.get(pos), to = boundary.get(pos + word.text.length);
        if (from === void 0 || to === void 0 || anchors.length && word.startTime < anchors[anchors.length - 1].start)
            return false;
        anchors.push({from, to, start: word.startTime, end: word.endTime});
        search = pos + word.text.length;
        return true;
    }

    for (const word of words) {
        const pos = text.indexOf(word.text, search);
        const limit = pos < 0 ? text.length : pos + word.text.length;
        const before = search;
        for (const syllable of word.syllables || [])
            match(syllable, limit);
        if (before === search && !(words.length === 1 && multipleWords && word.text.trim() === text.trim()))
            match(word, text.length);
    }
    const times = [], exact = [];

    function spread(from, to, begin, stop, precise) {
        const count = to - from;
        for (let i = 0; i < count; i++) {
            const progress = precise && stop - begin <= 1 / 60 ? 0 : i / count;
            const eased = progress + (smooth / 100 - 0.5) * 0.48 * Math.sin(progress * Math.PI * 2) / (Math.PI * 2);
            times.push(begin + Math.max(0, stop - begin) * eased);
            exact.push(precise);
        }
    }

    const partEnds = parts.map((p) => boundary.get(p.index + p.segment.length)).filter((v) => v !== void 0);

    function estimate(from, to, begin, stop) {
        if (to <= from)
            return;
        let a = from;
        const at = (i) => begin + (stop - begin) * (i - from) / (to - from);
        for (let j = upperBound(partEnds, from, (n) => n); j < partEnds.length && partEnds[j] < to; j++) {
            const b = partEnds[j];
            spread(a, b, at(a), at(b), false);
            a = b;
        }
        spread(a, to, at(a), stop, false);
    }

    let previous = start, cursor = 0;
    anchors.forEach((a, i) => {
        estimate(cursor, a.from, Math.min(previous, a.start), a.start);
        previous = Math.min(a.end, anchors[i + 1]?.start ?? end);
        spread(a.from, a.to, a.start, previous, true);
        cursor = a.to;
    });
    estimate(cursor, glyphs.length, previous, Math.max(previous, end));
    return {source, index, start: Math.min(start, times[0] ?? start), end, glyphs, times, exact, untimed};
}

function timeline(lines, duration, smooth, segment) {
    let next = NaN;
    const result = new Array(lines.length);
    for (let i = lines.length - 1; i >= 0; i--) {
        result[i] = buildLine(lines[i], i, next, duration, smooth, segment);
        if (validTime(lines[i].startTime))
            next = lines[i].startTime;
    }
    return result;
}

function revealed(line, t) {
    return line.untimed ? line.glyphs.length : upperBound(line.times, t, (n) => n);
}

// src/folium/credits.ts
var creditLabel = /^(?:作[词詞曲]|编曲|編曲|編詞|演唱|歌手|制作人|製作人|混音|母带|母帶|翻译|翻譯|翻訳|歌詞(?:提供|制作|校對|來源|翻訳)|歌词(?:贡献者|提供|制作|校对|来源|来自)|翻译贡献者|lyrics(?:\s+by)?|composed\s+by|arranged\s+by|lrc\s+by|перевод|слова|музыка)\s*[:：]\s*\S/iu;
var rights = /^(?:版权所有|版權所有|未经许可|未经授权|未經授權|未经许可不得翻唱|all rights reserved)(?:[\s:：,.，。]|$)/iu;

function isCredit(line) {
    const text = line.fullText.trimStart();
    return creditLabel.test(text) || rights.test(text);
}

function alternateValues(line) {
    return [
        line.translation,
        line.romanization,
        ...(line.alternateTexts ?? []).filter((alternate) => alternate.role === "translation" || alternate.role === "romanization").map((alternate) => alternate.text)
    ].filter((value) => !!value);
}

function duplicateAlternates(lines) {
    const alternateCues = new Map();
    const canonical = (value) => value.normalize("NFC").trim().replace(/\s+/gu, " ");
    for (const line of lines) {
        if (!Number.isFinite(line.startTime))
            continue;
        const original = canonical(line.fullText);
        for (const text of new Set(alternateValues(line).map(canonical))) {
            if (!text || text === original)
                continue;
            const cues = alternateCues.get(text) ?? [];
            cues.push(line);
            alternateCues.set(text, cues);
        }
    }
    for (const cues of alternateCues.values())
        cues.sort((a, b) => a.startTime - b.startTime);
    const hidden = new Set();
    lines.forEach((line, index) => {
        const cues = alternateCues.get(canonical(line.fullText));
        if (!cues || !Number.isFinite(line.startTime))
            return;
        const start = line.startTime;
        for (let i = upperBound(cues, start - 0.4, (cue) => cue.startTime); i < cues.length && cues[i].startTime <= start + 0.4; i++) {
            const other = cues[i];
            if (line.agentId && other.agentId && line.agentId !== other.agentId)
                continue;
            if (Math.abs(other.startTime - start) <= 0.045 || Math.min(other.endTime, line.endTime) > Math.max(other.startTime, start)) {
                hidden.add(index);
                break;
            }
        }
    });
    return hidden;
}

// src/folium/lyricLanguage.ts
var eastAsian = /[\p{Script=Han}\p{Script=Hiragana}\p{Script=Katakana}\p{Script=Hangul}\p{Script=Bopomofo}]/u;
var letter = /\p{Letter}/u;

function lineScript(text) {
    let east = 0, other = 0;
    for (const char of text) {
        if (eastAsian.test(char))
            east++;
        else if (letter.test(char))
            other++;
    }
    if (east && east >= other * 3)
        return "east";
    if (other && other >= east * 3)
        return "other";
    return "neutral";
}

function hasWordCues(line) {
    const times = new Set();
    for (const word of line.words ?? []) {
        if (word.text.trim() && Number.isFinite(word.startTime))
            times.add(word.startTime);
        for (const syllable of word.syllables ?? []) {
            if (syllable.text.trim() && Number.isFinite(syllable.startTime))
                times.add(syllable.startTime);
        }
        if (times.size > 1)
            return true;
    }
    return false;
}

function distinctSinger(a, b) {
    return !!a.agentId && !!b.agentId && a.agentId !== b.agentId;
}

function attachedTranslations(lines, scripts, eastCount) {
    const comparable = (text) => text.normalize("NFKC").replace(/[\p{P}\s]/gu, "");
    const borders = [];
    let previousOther;
    lines.forEach((line, index) => {
        if (!line.fullText.trim())
            return;
        if (scripts[index] === "other") {
            previousOther = line;
            return;
        }
        const original = previousOther;
        previousOther = void 0;
        if (scripts[index] !== "east" || !original || distinctSinger(line, original))
            return;
        if (!Number.isFinite(line.startTime) || !Number.isFinite(original.endTime) || Math.abs(line.startTime - original.endTime) > 0.075)
            return;
        const tagged = alternateValues(original).filter((value) => lineScript(value) === "east");
        const text = comparable(line.fullText);
        const exact = !!text && tagged.some((value) => comparable(value) === text);
        borders.push({
            index,
            explicit: tagged.length > 0,
            exact,
            shortLead: original.endTime - original.startTime < 0.24
        });
    });
    const labelled = borders.filter((border) => border.explicit);
    const exactCount = labelled.filter((border) => border.exact).length;
    if (exactCount < 2 || labelled.length < 3 || labelled.length < eastCount * 0.6)
        return [];
    return borders.filter((border, i) => {
        if (border.explicit)
            return true;
        const before = borders[i - 1], after = borders[i + 1];
        const maxDistance = border.shortLead ? 5 : 3;
        return before?.explicit && after?.explicit && border.index - before.index <= maxDistance && after.index - border.index <= maxDistance;
    }).map((border) => border.index);
}

function unmarkedTranslations(lines, mode) {
    const hidden = new Set();
    if (mode === "all")
        return hidden;
    const scripts = lines.map((line) => lineScript(line.fullText));
    if (mode === "nonCjk") {
        scripts.forEach((script, index) => {
            if (script === "east")
                hidden.add(index);
        });
        return hidden;
    }
    const otherCount = scripts.filter((script) => script === "other").length;
    const eastCount = scripts.filter((script) => script === "east").length;
    if (otherCount < 2 || eastCount === 0 || otherCount < eastCount)
        return hidden;
    for (const index of attachedTranslations(lines, scripts, eastCount))
        hidden.add(index);
    const pairs = [];
    let previousOther = -1;
    for (let index = 0; index < lines.length; index++) {
        if (scripts[index] === "neutral" && !lines[index].fullText.trim())
            continue;
        if (scripts[index] === "other") {
            previousOther = index;
            continue;
        }
        if (scripts[index] !== "east" || hidden.has(index) || previousOther < 0) {
            previousOther = -1;
            continue;
        }
        const candidate = lines[index];
        const original = lines[previousOther];
        previousOther = -1;
        if (distinctSinger(candidate, original) || hasWordCues(candidate))
            continue;
        const delay = candidate.startTime - original.startTime;
        if (!Number.isFinite(delay) || delay < -0.16 || delay > 7)
            continue;
        const overlap = Math.min(candidate.endTime, original.endTime) - Math.max(candidate.startTime, original.startTime);
        const tight = delay <= 0.55 && (overlap > 0.1 || delay <= 0.08);
        let next = index + 1;
        while (next < lines.length && !lines[next].fullText.trim())
            next++;
        const gap = scripts[next] === "other" ? lines[next].startTime - candidate.startTime : NaN;
        const pattern = tight || gap > 0.1 && delay + gap <= 12 && (delay <= gap * 0.8 || hasWordCues(original) && overlap > 0.25);
        pairs.push({index, delay, tight, pattern});
    }
    const dominant = otherCount >= eastCount * 1.65;
    const cadence = pairs.filter((pair) => pair.pattern).length;
    const repeated = cadence >= 2 && cadence >= Math.ceil(eastCount * 0.65);
    for (const pair of pairs) {
        if (dominant && pair.tight || repeated && pair.pattern)
            hidden.add(pair.index);
    }
    if (repeated && hidden.size >= 2) {
        const last = pairs[pairs.length - 1];
        if (last.index === lines.length - 1 && !last.pattern) {
            const latestPair = pairs.reduce((latest, pair) => pair.pattern ? Math.max(latest, pair.delay) : latest, 0);
            if (last.delay <= latestPair + 0.4)
                hidden.add(last.index);
        }
    }
    return hidden;
}

// src/settings.ts
var defaults = {
    theme: "olive",
    font: "jetbrains",
    size: 32,
    lineHeight: 1.5,
    opacity: 94,
    transparentBg: false,
    numbers: true,
    tabs: true,
    breadcrumbs: false,
    minimap: false,
    status: false,
    smooth: 50,
    cursor: "bar",
    blink: true,
    scroll: 60,
    zoom: 68,
    highlight: true,
    intensity: 80,
    mode: "creative",
    density: "medium",
    fillPortrait: true,
    template: "auto",
    maxLines: 14,
    boilerplate: true,
    glow: false,
    brackets: false,
    visualFx: "cinema",
    sway: 75,
    filter: 66,
    letterFx: 90,
    glitch: false,
    autocomplete: false,
    errors: false,
    backgroundFx: false,
    terminal: false,
    hideCredits: true,
    lyricLanguage: "auto"
};
var labels = (en, ru) => ({en, ru});
var appearance = labels("Appearance", "\u041E\u0444\u043E\u0440\u043C\u043B\u0435\u043D\u0438\u0435");
var animation = labels("Animation", "\u0410\u043D\u0438\u043C\u0430\u0446\u0438\u044F");
var composition = labels("Code generation", "\u041A\u043E\u043C\u043F\u043E\u0437\u0438\u0446\u0438\u044F Go");
var effects = labels("Effects", "\u042D\u0444\u0444\u0435\u043A\u0442\u044B");

function field(key, en, ru, group, detail = {}) {
    return {
        key,
        label: labels(en, ru),
        group,
        type: typeof defaults[key] === "boolean" ? "boolean" : "number",
        defaultValue: defaults[key],
        ...detail
    };
}

var range = (min, max, step = 1) => ({min, max, step});
var choices = (items) => ({
    type: "select",
    options: Object.entries(items).map(([value, name]) => ({value, label: {en: name}}))
});
var languageOptions = [
    {
        value: "auto",
        label: labels("Auto \xB7 hide likely translation lines", "\u0410\u0432\u0442\u043E \xB7 \u0441\u043A\u0440\u044B\u0432\u0430\u0442\u044C \u0432\u0435\u0440\u043E\u044F\u0442\u043D\u044B\u0439 \u043F\u0435\u0440\u0435\u0432\u043E\u0434")
    },
    {
        value: "all",
        label: labels("Keep unmarked lines", "\u041E\u0441\u0442\u0430\u0432\u043B\u044F\u0442\u044C \u0441\u0442\u0440\u043E\u043A\u0438 \u0431\u0435\u0437 \u043F\u043E\u043C\u0435\u0442\u043A\u0438")
    },
    {
        value: "nonCjk",
        label: labels("Hide Chinese, Japanese and Korean lines", "\u0421\u043A\u0440\u044B\u0432\u0430\u0442\u044C \u043A\u0438\u0442\u0430\u0439\u0441\u043A\u0438\u0435, \u044F\u043F\u043E\u043D\u0441\u043A\u0438\u0435 \u0438 \u043A\u043E\u0440\u0435\u0439\u0441\u043A\u0438\u0435 \u0441\u0442\u0440\u043E\u043A\u0438")
    }
];
var languageSetting = field("lyricLanguage", "Lyric language filter", "\u0424\u0438\u043B\u044C\u0442\u0440 \u044F\u0437\u044B\u043A\u0430 \u0442\u0435\u043A\u0441\u0442\u0430", composition, {
    type: "select",
    options: languageOptions
});
var languageOverride = {
    key: "languageOverride",
    type: "select",
    defaultValue: "inherit",
    label: languageSetting.label,
    options: [{
        value: "inherit",
        label: labels("Use the visualizer setting", "\u041A\u0430\u043A \u0432 \u043D\u0430\u0441\u0442\u0440\u043E\u0439\u043A\u0430\u0445 \u0432\u0438\u0437\u0443\u0430\u043B\u0438\u0437\u0430\u0442\u043E\u0440\u0430")
    }, ...languageOptions]
};
var schema = [
    field("theme", "Editor theme", "\u0422\u0435\u043C\u0430 \u0440\u0435\u0434\u0430\u043A\u0442\u043E\u0440\u0430", appearance, choices({
        dark: "Code Dark",
        olive: "Reference Olive",
        night: "Tokyo Night"
    })),
    field("transparentBg", "Transparent background", "\u041F\u0440\u043E\u0437\u0440\u0430\u0447\u043D\u044B\u0439 \u0444\u043E\u043D", appearance),
    field("font", "Font family", "\u0428\u0440\u0438\u0444\u0442", appearance, choices({
        jetbrains: "JetBrains Mono",
        system: "System monospace"
    })),
    field("size", "Font size", "\u0420\u0430\u0437\u043C\u0435\u0440 \u0448\u0440\u0438\u0444\u0442\u0430", appearance, range(16, 54)),
    field("lineHeight", "Line height", "\u0418\u043D\u0442\u0435\u0440\u043B\u0438\u043D\u044C\u044F\u0436", appearance, range(1.15, 2, 0.05)),
    field("opacity", "Editor opacity", "\u041D\u0435\u043F\u0440\u043E\u0437\u0440\u0430\u0447\u043D\u043E\u0441\u0442\u044C \u0444\u043E\u043D\u0430", appearance, range(0, 100)),
    field("numbers", "Line numbers", "\u041D\u043E\u043C\u0435\u0440\u0430 \u0441\u0442\u0440\u043E\u043A", appearance),
    field("tabs", "File tabs", "\u0412\u043A\u043B\u0430\u0434\u043A\u0438", appearance),
    field("breadcrumbs", "Breadcrumbs", "\u041F\u0443\u0442\u044C \u0444\u0430\u0439\u043B\u0430", appearance),
    field("minimap", "Minimap", "\u041C\u0438\u043D\u0438-\u043A\u0430\u0440\u0442\u0430", appearance),
    field("status", "Status bar", "\u0421\u0442\u0440\u043E\u043A\u0430 \u0441\u043E\u0441\u0442\u043E\u044F\u043D\u0438\u044F", appearance),
    field("smooth", "Typing smoothness", "\u041F\u043B\u0430\u0432\u043D\u043E\u0441\u0442\u044C \u043F\u0435\u0447\u0430\u0442\u0438", animation, range(0, 100)),
    field("cursor", "Cursor style", "\u0424\u043E\u0440\u043C\u0430 \u043A\u0443\u0440\u0441\u043E\u0440\u0430", animation, choices({
        bar: "Bar",
        block: "Block",
        underline: "Underline"
    })),
    field("blink", "Cursor blinking", "\u041C\u0438\u0433\u0430\u043D\u0438\u0435 \u043A\u0443\u0440\u0441\u043E\u0440\u0430", animation),
    field("scroll", "Scroll smoothing", "\u0421\u0433\u043B\u0430\u0436\u0438\u0432\u0430\u043D\u0438\u0435 \u043F\u0440\u043E\u043A\u0440\u0443\u0442\u043A\u0438", animation, range(0, 100)),
    field("zoom", "Camera zoom", "\u041F\u0440\u0438\u0431\u043B\u0438\u0436\u0435\u043D\u0438\u0435 \u043A\u0430\u043C\u0435\u0440\u044B", animation, range(0, 100)),
    field("highlight", "Active line", "\u0410\u043A\u0442\u0438\u0432\u043D\u0430\u044F \u0441\u0442\u0440\u043E\u043A\u0430", animation),
    field("intensity", "Animation intensity", "\u0418\u043D\u0442\u0435\u043D\u0441\u0438\u0432\u043D\u043E\u0441\u0442\u044C \u0434\u0432\u0438\u0436\u0435\u043D\u0438\u044F", animation, range(0, 100)),
    field("mode", "Composition", "\u0420\u0435\u0436\u0438\u043C", composition, choices({
        creative: "Creative",
        literal: "Literal"
    })),
    languageSetting,
    field("hideCredits", "Hide lyric credits", "\u0421\u043A\u0440\u044B\u0432\u0430\u0442\u044C \u0441\u043B\u0443\u0436\u0435\u0431\u043D\u044B\u0435 \u043F\u043E\u0434\u043F\u0438\u0441\u0438", composition),
    field("density", "Code density", "\u041F\u043B\u043E\u0442\u043D\u043E\u0441\u0442\u044C \u043A\u043E\u0434\u0430", composition, choices({
        compact: "Compact",
        medium: "Medium",
        spacious: "Spacious"
    })),
    field("template", "Template", "\u0428\u0430\u0431\u043B\u043E\u043D", composition, choices({
        auto: "Auto",
        slice: "State and collections",
        calls: "Selectors and calls",
        struct: "Control flow",
        dispatch: "Switch and channels",
        table: "Map entries"
    })),
    field("fillPortrait", "Fill height in portrait", "\u0417\u0430\u043F\u043E\u043B\u043D\u044F\u0442\u044C \u0432\u044B\u0441\u043E\u0442\u0443 \u0432 \u043F\u043E\u0440\u0442\u0440\u0435\u0442\u043D\u043E\u043C \u0440\u0435\u0436\u0438\u043C\u0435", composition, {
        description: labels("Uses the full height of tall surfaces. Turn off to apply Maximum visible rows in portrait.", "\u0418\u0441\u043F\u043E\u043B\u044C\u0437\u0443\u0435\u0442 \u0432\u0441\u044E \u0432\u044B\u0441\u043E\u0442\u0443 \u0432\u0435\u0440\u0442\u0438\u043A\u0430\u043B\u044C\u043D\u043E\u0433\u043E \u043E\u043A\u043D\u0430. \u0412\u044B\u043A\u043B\u044E\u0447\u0438, \u0447\u0442\u043E\u0431\u044B \u043F\u0440\u0438\u043C\u0435\u043D\u0438\u0442\u044C \u043B\u0438\u043C\u0438\u0442 \u0441\u0442\u0440\u043E\u043A \u0438 \u0432 \u043F\u043E\u0440\u0442\u0440\u0435\u0442\u043D\u043E\u043C \u0440\u0435\u0436\u0438\u043C\u0435.")
    }),
    field("maxLines", "Maximum visible rows", "\u041C\u0430\u043A\u0441\u0438\u043C\u0443\u043C \u0432\u0438\u0434\u0438\u043C\u044B\u0445 \u0440\u044F\u0434\u043E\u0432", composition, range(4, 32)),
    field("boilerplate", "Surrounding Go boilerplate", "\u041E\u0431\u0440\u0430\u043C\u043B\u0435\u043D\u0438\u0435 Go", composition),
    field("glow", "Cursor glow", "\u0421\u0432\u0435\u0447\u0435\u043D\u0438\u0435 \u043A\u0443\u0440\u0441\u043E\u0440\u0430", effects),
    field("visualFx", "Visual effects preset", "\u041F\u0440\u0435\u0441\u0435\u0442 \u044D\u0444\u0444\u0435\u043A\u0442\u043E\u0432", effects, choices({
        cinema: "Cinematic",
        impact: "Impact",
        off: "Off"
    })),
    field("sway", "Camera sway", "\u041F\u043E\u043A\u0430\u0447\u0438\u0432\u0430\u043D\u0438\u0435 \u043A\u0430\u043C\u0435\u0440\u044B", effects, range(0, 100)),
    field("filter", "Lens and color grade", "\u0424\u0438\u043B\u044C\u0442\u0440\u044B \u0438 \u0446\u0432\u0435\u0442\u043E\u043A\u043E\u0440\u0440\u0435\u043A\u0446\u0438\u044F", effects, range(0, 100)),
    field("letterFx", "Letter reveal effects", "\u042D\u0444\u0444\u0435\u043A\u0442 \u043F\u043E\u044F\u0432\u043B\u0435\u043D\u0438\u044F \u0431\u0443\u043A\u0432", effects, range(0, 100)),
    field("brackets", "Matching brackets", "\u041F\u0430\u0440\u043D\u044B\u0435 \u0441\u043A\u043E\u0431\u043A\u0438", effects),
    field("glitch", "Glitch transitions", "Glitch-\u043F\u0435\u0440\u0435\u0445\u043E\u0434\u044B", effects),
    field("autocomplete", "Autocomplete suggestions", "\u041F\u043E\u0434\u0441\u043A\u0430\u0437\u043A\u0438", effects),
    field("errors", "Decorative diagnostics", "\u0414\u0435\u043A\u043E\u0440\u0430\u0442\u0438\u0432\u043D\u0430\u044F \u0434\u0438\u0430\u0433\u043D\u043E\u0441\u0442\u0438\u043A\u0430", effects),
    field("backgroundFx", "Background lighting", "\u0424\u043E\u043D\u043E\u0432\u043E\u0435 \u043E\u0441\u0432\u0435\u0449\u0435\u043D\u0438\u0435", effects),
    field("terminal", "Terminal on wide shots", "\u0422\u0435\u0440\u043C\u0438\u043D\u0430\u043B \u043D\u0430 \u043E\u0431\u0449\u0435\u043C \u043F\u043B\u0430\u043D\u0435", effects)
];

function readSettings(values) {
    return Object.fromEntries(schema.map((f) => {
        const v = values[f.key], d = f.defaultValue;
        if (f.type === "number" && typeof v === "number" && Number.isFinite(v))
            return [f.key, Math.min(f.max, Math.max(f.min, v))];
        if (f.type === "boolean" && typeof v === "boolean" || f.type === "select" && f.options?.some((o) => o.value === v))
            return [f.key, v];
        return [f.key, d];
    }));
}

// src/go/creative.ts
var mark = (text, role = "punctuation") => ({text, role});

function styleLyric(glyphs, pattern, escape) {
    const parts = glyphs.map((text) => ({before: [], text, role: "variable", after: []}));
    const words = [];
    for (let i = 0; i < glyphs.length; i++) {
        if (!/^[\p{L}\p{M}\p{N}_]+$/u.test(glyphs[i]))
            continue;
        const last = words[words.length - 1];
        if (last?.end === i)
            last.end++;
        else
            words.push({start: i, end: i + 1});
    }
    const first = words[0], second = words[1], third = words[2];
    const cleanLead = first?.start === 0;
    const joined = (a, b) => !!a && !!b && glyphs.slice(a.end, b.start).every((glyph) => /^ +$/.test(glyph));
    const color = (from, to, role) => {
        for (let i = from; i < to; i++) {
            parts[i].role = role;
            if (role === "string")
                parts[i].text = escape(parts[i].text);
        }
    };
    const open = (at, text) => parts[at].before.push(mark(text));
    const end = (at, text) => parts[at - 1].after.push(mark(text));
    const collapseGap = (from, to) => {
        for (let i = from; i < to; i++)
            parts[i].text = "";
    };
    const quote = (at) => {
        parts[at].before.push(mark('"', "string"));
        color(at, parts.length, "string");
        parts[parts.length - 1].after.push(mark('"', "string"));
    };
    if (pattern === "case" && parts.length) {
        quote(0);
        return {prefix: "        case ", suffix: ":", parts};
    }
    if (cleanLead && first.end === parts.length) {
        color(0, parts.length, "function");
        return {prefix: pattern === "return" ? "        return " : "        go ", suffix: "()", parts};
    }
    if (!cleanLead || !joined(first, second)) {
        if (parts.length && pattern === "return") {
            quote(0);
            return {prefix: "        return ", suffix: "", parts};
        }
        color(0, parts.length, "comment");
        for (const part of parts)
            part.text = escape(part.text);
        return {prefix: "        // ", suffix: "", parts};
    }
    const inside = (separator) => {
        collapseGap(first.end, second.start);
        open(second.start, separator);
        quote(second.start);
    };
    if (pattern === "channel") {
        inside(" <- ");
        return {prefix: "        ", suffix: "", parts};
    }
    if (pattern === "array") {
        inside(" := []string{");
        return {prefix: "        ", suffix: "}", parts};
    }
    if (pattern === "raise") {
        inside(" := errors.New(");
        return {prefix: "        ", suffix: ")", parts};
    }
    if (pattern === "field" || pattern === "entry") {
        inside(pattern === "field" ? " = " : ": ");
        return {
            prefix: pattern === "field" ? "        scene." : "        ",
            suffix: pattern === "entry" ? "," : "",
            parts
        };
    }
    if (pattern === "loop") {
        inside(" := range ");
        return {prefix: "        for ", suffix: " {", parts};
    }
    if (pattern === "guard") {
        inside(" == ");
        return {prefix: "        if ", suffix: " {", parts};
    }
    if (pattern === "bind") {
        color(second.start, second.end, "function");
        open(second.start, ":= ");
        end(second.end, "(");
        if (third && joined(second, third)) {
            collapseGap(second.end, third.start);
            quote(third.start);
        } else if (second.end < parts.length)
            quote(second.end);
        return {prefix: "        ", suffix: ")", parts};
    }
    if ((pattern === "call" || pattern === "defer") && third && joined(second, third)) {
        color(second.start, second.end, "function");
        collapseGap(first.end, second.start);
        collapseGap(second.end, third.start);
        open(second.start, ".");
        end(second.end, "(");
        quote(third.start);
    } else {
        color(first.start, first.end, "function");
        end(first.end, "(");
        collapseGap(first.end, second.start);
        quote(second.start);
    }
    switch (pattern) {
        case "branch":
            return {prefix: "        if ", suffix: ") {", parts};
        case "return":
            return {prefix: "        return ", suffix: ")", parts};
        case "defer":
            return {prefix: "        defer ", suffix: ")", parts};
        case "plain":
            return {prefix: "        ", suffix: ")", parts};
        default:
            return {prefix: "        go ", suffix: ")", parts};
    }
}

// src/go/document.ts
var keywords = new Set("package import func type struct var const range for return if else go defer select case chan switch default map break continue nil".split(" "));
var types = new Set(["string", "Section", "bool"]);

function highlight(code) {
    return Array.from(code.matchAll(/\/\/.*|"(?:\\.|[^"\\])*"|[a-zA-Z_]\w*|\d+|:=|\s+|./gu), (match) => {
        const text = match[0];
        let role = "punctuation";
        if (text.startsWith("//"))
            role = "comment";
        else if (text.startsWith('"'))
            role = "string";
        else if (keywords.has(text))
            role = "keyword";
        else if (types.has(text))
            role = "type";
        else if (/^\d/.test(text))
            role = "number";
        else if (/^\w/.test(text))
            role = code.slice(match.index + text.length).trimStart().startsWith("(") ? "function" : "variable";
        return {text, role};
    });
}

function escapeGo(glyph) {
    return glyph.replace(/["\\\x00-\x1f\x7f-\x9f\u2028\u2029\ufeff]/gu, (c) => {
        const common = {'"': '\\"', "\\": "\\\\", "\n": "\\n", "\r": "\\r", "	": "\\t"};
        return common[c] ?? "\\u" + c.charCodeAt(0).toString(16).padStart(4, "0");
    });
}

function hash(text) {
    let n = 2166136261;
    for (const c of text)
        n = Math.imul(n ^ c.codePointAt(0), 16777619);
    return n >>> 0;
}

function sections(lines, density) {
    const groups = [];
    const max = density === "compact" ? 9 : density === "spacious" ? 4 : 6;
    for (const line of lines) {
        const group = groups[groups.length - 1], prev = group?.[group.length - 1];
        if (!prev || group.length >= max || line.start - prev.end >= 1.2 || ["songPart", "blockIndex", "isChorus"].some((k) => line.source[k] !== prev.source[k]))
            groups.push([]);
        groups[groups.length - 1].push(line);
    }
    return groups;
}

function compose(lines, options, seed) {
    const rows = [];
    const groups = sections(lines, options.density);
    const sectionTimes = groups.map((g) => g[0].start);
    let at = -Infinity;

    function code(text, scaffold = false) {
        rows.push({tokens: highlight(text), at, prefix: text, suffix: "", parts: [], scaffold});
    }

    let previousEnd = -Infinity;

    function lyric(line, prefix, suffix, parts) {
        const onset = Math.min(line.start, Math.max(at, previousEnd, line.start - 0.18));
        rows.push({tokens: [], line, prefix, suffix, parts, at: onset, scaffold: false});
        previousEnd = line.end;
    }

    const creative = options.mode === "creative" && lines.length > 0;
    code("package main", true);
    code("", true);
    if (!lines.length) {
        code("func main() {");
        code("    // No lyrics available");
        code("}");
    } else if (creative) {
        code("func main() {", true);
        const screens = ["Routine", "Control", "State", "Dispatch", "Table"];
        const offset = hash(seed ?? lines[0].source.fullText) % screens.length;
        const templates = {
            Routine: ["call", "defer", "channel", "return"],
            Control: ["loop", "return", "guard", "plain", "branch"],
            State: ["bind", "array", "field", "raise"],
            Dispatch: ["case", "plain", "case", "channel"],
            Table: ["entry"]
        };
        const forced = {calls: "Routine", struct: "Control", slice: "State", dispatch: "Dispatch", table: "Table"};
        groups.forEach((group, i) => {
            const scene = forced[options.template] ?? screens[(i + offset) % screens.length];
            const route = options.template === "calls" ? ["call", "plain", "return", "defer", "channel"] : options.template === "struct" ? ["branch", "bind", "loop", "guard", "return"] : templates[scene];
            at = i === 0 ? -Infinity : group[0].start;
            if (i)
                code("");
            const heading = scene === "Routine" ? "    go func() {" : scene === "Control" ? "    func() {" : scene === "State" ? "    {" : scene === "Table" ? "    memories := map[string]string{" : "    switch {";
            code(heading);
            let nesting = false;
            group.forEach((line, j) => {
                let pattern = route[j % route.length];
                if (nesting && ["branch", "loop", "guard", "case"].includes(pattern))
                    pattern = "plain";
                const styled = styleLyric(line.glyphs, pattern, escapeGo);
                const indent = nesting ? "    " : "";
                lyric(line, indent + styled.prefix, styled.suffix, styled.parts);
                if (nesting) {
                    at = line.end;
                    code("        }");
                    nesting = false;
                } else if (styled.suffix.endsWith("{")) {
                    if (j + 1 < group.length)
                        nesting = true;
                    else {
                        at = line.end;
                        code("        }");
                    }
                }
            });
            at = Math.max(...group.map((line) => line.end));
            code(scene === "Routine" || scene === "Control" ? "    }()" : "    }");
        });
        code("}", true);
    } else {
        code('import "fmt"', true);
        code("", true);
        code("func main() {");
        groups.forEach((group, i) => {
            const identifier = "verse" + (i + 1);
            at = i === 0 ? -Infinity : group[0].start;
            if (i)
                code("");
            code("    " + identifier + " := []string{");
            for (const line of group) {
                const parts = line.glyphs.map((text) => ({
                    before: [],
                    after: [],
                    text: escapeGo(text),
                    role: "string"
                }));
                lyric(line, '        "', '",', parts);
            }
            at = Math.max(...group.map((line) => line.end));
            code("    }");
            code("    for _, line := range " + identifier + " {", true);
            code("        fmt.Println(line)", true);
            code("    }", true);
        });
        code("}");
    }
    const fullSource = rows.map((row) => row.prefix + row.parts.map((part) => part.before.map((token) => token.text).join("") + part.text + part.after.map((token) => token.text).join("")).join("") + row.suffix).join("\n") + "\n";
    return {rows: options.boilerplate ? rows : rows.filter((row) => !row.scaffold), sectionTimes, fullSource};
}

// src/editor/layout.ts
function layout(program, width, measure) {
    const rows = [], byLine = new Map();
    const cues = [];
    let lastEnd = -Infinity;
    const brackets = [];
    let pairId = 0;
    program.rows.forEach((row, logical) => {
        const atoms = [];

        function append(text, role, count) {
            for (const glyph of splitGlyphs(text))
                atoms.push({text: glyph, role, count});
        }

        const line = row.line;
        if (line) {
            const prefix = row.prefix.endsWith('"') ? row.prefix.slice(0, -1) : row.prefix;
            for (const token of highlight(prefix))
                append(token.text, token.role, 0);
            if (prefix !== row.prefix)
                append('"', "string", 0);
            const prefixLength = atoms.length;
            atoms.forEach((atom, i) => {
                atom.count = i - prefixLength + 1;
            });
            row.parts.forEach((part, i) => {
                for (const token of part.before)
                    append(token.text, token.role, i + 1);
                if (part.text)
                    atoms.push({text: part.text, role: part.role, count: i + 1, glyph: true});
                for (const token of part.after)
                    append(token.text, token.role, i + 1);
            });
            const suffix = row.suffix.startsWith('"') ? row.suffix.slice(1) : row.suffix;
            if (suffix !== row.suffix)
                append('"', "string", line.glyphs.length + 1);
            for (const token of highlight(suffix))
                append(token.text, token.role, line.glyphs.length + 1);
            lastEnd = Math.max(lastEnd, line.end);
        } else
            for (const t of row.tokens)
                append(t.text, t.role, 0);
        for (const atom of atoms) {
            if (atom.role !== "punctuation")
                continue;
            if ("([{".includes(atom.text))
                brackets.push(atom);
            const closingIndex = ")]}".indexOf(atom.text);
            const opening = brackets[brackets.length - 1];
            if (closingIndex >= 0 && opening?.text === "([{"[closingIndex]) {
                brackets.pop();
                opening.pair = atom.pair = ++pairId;
            }
        }
        const indices = [];
        let chunk = [], used = 0, lastBreak = 0;

        function flush(length = chunk.length) {
            const current = chunk.slice(0, length);
            const firstCount = current[0]?.count ?? 0;
            const onset = line && firstCount > 0 ? line.times[firstCount - 1] ?? line.end : row.at;
            const pos = rows.length;
            rows.push({atoms: current, row, logical, first: !indices.length, firstCount, onset});
            indices.push(pos);
            if (line)
                cues.push({time: onset, pos});
            chunk = chunk.slice(length);
            used = chunk.reduce((sum, atom) => sum + measure(atom.text), 0);
            lastBreak = 0;
        }

        for (const atom of atoms) {
            const advance = measure(atom.text);
            if (chunk.length && used + advance > width) {
                flush(lastBreak || chunk.length);
                if (chunk.length && used + advance > width)
                    flush();
            }
            chunk.push(atom);
            used += advance;
            if (/^[ ,]$/.test(atom.text) && used > width * 0.48)
                lastBreak = chunk.length;
        }
        flush();
        if (line)
            byLine.set(line.index, indices);
    });
    let closing;
    for (let i = rows.length - 1; i >= 0; i--) {
        const row = rows[i];
        if (/^ *}+(?:\(\)|[),])?$/.test(row.row.prefix))
            closing = row.row.prefix;
        if (row.row.line)
            row.closing = closing;
    }
    cues.sort((a, b) => a.time - b.time || a.pos - b.pos);
    return {rows, byLine, cues, lastEnd};
}

// src/editor/editor.css
var editor_default = ":host { all:initial; display:block; position:absolute; inset:0; pointer-events:none; overflow:hidden; }\n* { box-sizing:border-box }\n[hidden] { display:none !important }\n.stage { --base:17 21 28;--text:#d4d8df;--dim:#727e8b;--edge:#6b79832e;--accent:#8fa873;--band:#9ba95716;--keyword:#c586c0;--type:#4ec9b0;--fn:#dcdcaa;--var:#9cdcfe;--str:#ce9178;--comment:#809a72;--num:#b5cea8;\n  position:absolute;inset:0;overflow:hidden;color:var(--text);background:rgb(var(--base) / var(--alpha));font-family:var(--font);font-variant-ligatures:none;user-select:none; }\n.stage[data-theme=olive] { --base:26 28 22;--text:#e3ddbd;--dim:#858878;--edge:#a9ae712c;--band:#a4b64d24;--accent:#bac968;--keyword:#f0779a;--fn:#edbd71;--str:#cfda87;--var:#9dcfcc;--type:#a7d2ab }\n.stage[data-theme=night] { --base:22 24 39;--text:#c0caf5;--dim:#828caf;--band:#798ccc1f;--accent:#7aa2f7;--keyword:#bb9af7;--fn:#7aa2f7;--str:#9ece6a;--var:#c0caf5;--type:#7dcfff }\n.stage[data-fx=true] { background-image:radial-gradient(ellipse at 18% 5%,#8c975d12,transparent 58%),linear-gradient(130deg,transparent 52%,#0002) }\n.stage[data-transparent=true] { background:transparent }\n.tabs { display:flex;height:var(--tab-height);align-items:stretch;border-bottom:1px solid var(--edge);background:#06090d31;font:500 clamp(11px,1.05vw,16px)/1.2 var(--font);color:var(--text) }\n.tab { display:flex;align-items:center;gap:.8em;padding:0 1.6em;border-right:1px solid var(--edge);box-shadow:inset 0 2px var(--accent);background:#ffffff04 }\n.go { font:bold italic 1em/1 system-ui;color:#79cad7;letter-spacing:-.08em }\n.close { color:var(--dim);font-size:1.15em }\n.crumb,.status,.terminal,.suggest { font:12px/1.5 var(--font); }\n.crumb { color:var(--dim);padding:5px 2.2%;white-space:pre }\n.viewport { position:absolute;overflow:hidden;left:0;right:0; }\n.world { position:absolute;top:0;left:0;right:0;transform-origin:0 0;will-change:transform }\n.row { position:absolute;width:100%;display:flex;align-items:center;height:var(--lh);line-height:var(--lh);font-size:var(--size);white-space:pre; }\n.active-band { position:absolute; inset:0 0 auto; z-index:-1; background:var(--band);box-shadow:inset 0 1px var(--edge),inset 0 -1px var(--edge),inset 2px 0 var(--accent); }\n.gutter { display:inline-block;flex:0 0 var(--gutter);padding-right:.9em;text-align:right;font-size:.57em;color:var(--dim);font-variant-numeric:tabular-nums }\n.current .gutter { color:var(--text) }\n.source { white-space:pre;direction:ltr;unicode-bidi:isolate; }\n.str-run { unicode-bidi:isolate }\n.keyword { color:var(--keyword) }.type {color:var(--type)}.function {color:var(--fn)}.variable {color:var(--var)}.string {color:var(--str)}.comment {color:var(--comment);font-style:italic}.number {color:var(--num)}\n.caret { display:inline-block;width:0;height:1em;position:relative;vertical-align:-.12em }\n.caret::after {content:'';position:absolute;left:0;bottom:0;height:1em;width:2px;background:#f2f4dc}\n.caret[data-style=block]::after { width:.55em;opacity:.72 }.caret[data-style=underline]::after { width:.55em;height:2px }\n.stage[data-glow=true] .caret::after { box-shadow:0 0 .36em #d9e8a7 }\n.matching {color:var(--accent);outline:1px solid var(--edge)}\n.diagnostic {text-decoration:underline wavy #ef7888;text-underline-offset:.2em}\n.ghost { opacity:.63 }\n.suggest,.terminal { position:absolute;background:rgb(var(--base) / .96);border:1px solid var(--edge);color:var(--text); }\n.suggest { left:var(--gutter);padding:.45em 1em;color:var(--fn) }\n.terminal {left:0;bottom:0;width:100%;padding:10px 4%;height:64px;color:var(--dim)}\n.terminal b {color:var(--text);font-weight:500;display:block;font-size:10px;letter-spacing:.06em;margin-bottom:4px}\n.status {position:absolute;bottom:0;left:0;right:0;display:flex;justify-content:space-between;color:var(--dim);padding:3px 2%;border-top:1px solid var(--edge)}\n.map {position:absolute;right:1%;top:12%;width:4%;height:66%;opacity:.48}\n\n.lens {position:absolute;inset:0;isolation:isolate;transform-origin:50% 56%;will-change:transform}\n.lens-fx {\n  position:absolute;inset:0;pointer-events:none;\n  background:\n    radial-gradient(ellipse at 48% 49%,transparent 34%,rgb(4 7 11 / .63) 100%),\n    linear-gradient(120deg,#c1a65615,transparent 55%,#6a8abb23),\n    repeating-linear-gradient(180deg,transparent 0 3px,#08080617 3px 4px);\n  opacity:calc(.72 * var(--grade));\n}\n.lens-fx::after {\n  content:'';position:absolute;inset:0;\n  background:radial-gradient(ellipse at 56% 51%,transparent 40%,#e0c36538 100%);\n  opacity:var(--pulse);\n}\n.stage[data-transparent=true] .lens-fx {display:none}\n.row:not(.current) .source {opacity:calc(1 - .36 * var(--depth,0));filter:blur(calc(.88px * var(--depth,0)))}\n.current .source {\n  text-shadow:\n    calc(-2.2px * var(--chromatic,0)) 0 rgb(233 124 145 / var(--chromatic,0)),\n    calc(2.2px * var(--chromatic,0)) 0 rgb(99 200 243 / var(--chromatic,0));\n}\n.fresh {\n  display:inline-block;transform-origin:50% 70%;unicode-bidi:isolate;\n  text-shadow:0 0 calc(.72em * var(--spark)) rgb(235 221 159 / calc(var(--spark) * .86));\n}\n";

// src/motion/effects.ts
var glyphLifetime = 0.24;

function glyphPose(age, intensity, style) {
    const life = Math.min(1, Math.max(0, age / glyphLifetime));
    const energy = (1 - life) ** 2 * intensity;
    return {
        opacity: 1 - 0.38 * energy,
        translate: (style === "impact" ? 8 : 5) * energy,
        scale: 1 + (style === "impact" ? 0.42 : 0.22) * energy,
        glow: energy
    };
}

function editPose(t, sinceSection, sinceGlyph, settings, reduced) {
    const allowed = settings.visualFx !== "off" && !reduced;
    const intensity = allowed ? settings.intensity / 100 : 0;
    const profile = settings.visualFx === "impact" ? 1.45 : 1;
    const sway = settings.sway / 100 * intensity * profile;
    const accent = sinceSection >= 0 ? Math.min(1, sinceSection / 0.09) * Math.exp(-sinceSection * 6) * intensity : 0;
    const hit = sinceGlyph >= 0 ? Math.exp(-sinceGlyph * 14) * intensity : 0;
    return {
        x: (Math.sin(t * 1.07) * 9 + Math.sin(t * 2.3) * 3) * sway,
        y: (Math.cos(t * 0.81) * 5 + Math.sin(t * 1.9) * 2) * sway,
        roll: (Math.sin(t * 0.92) * 1.6 + Math.sin(t * 2.15) * 0.32) * sway + accent * sway,
        pulse: accent * profile,
        hit,
        depth: settings.filter / 100 * intensity,
        grade: allowed ? settings.filter / 100 * profile : 0,
        letters: reduced || settings.visualFx === "off" ? 0 : settings.letterFx / 100 * intensity
    };
}

// src/editor/view.ts
function el(tag, cls, parent, text = "") {
    const node = document.createElement(tag);
    node.className = cls;
    if (text)
        node.textContent = text;
    parent.appendChild(node);
    return node;
}

var Editor = class {
    constructor(container, title) {
        this.host = document.createElement("div");
        this.shadow = this.host.attachShadow({mode: "open"});
        this.stage = el("div", "stage", this.shadow);
        this.tabs = el("div", "tabs", this.stage);
        this.crumb = el("div", "crumb", this.stage);
        this.viewport = el("div", "viewport", this.stage);
        this.lens = el("div", "lens", this.viewport);
        this.world = el("div", "world", this.lens);
        this.band = el("div", "active-band", this.lens);
        this.fx = el("div", "lens-fx", this.stage);
        this.map = document.createElement("canvas");
        this.terminal = el("div", "terminal", this.stage);
        this.status = el("div", "status", this.stage);
        this.position = el("span", "", this.status);
        this.suggest = el("div", "suggest", this.viewport);
        this.caret = document.createElement("i");
        this.nodes = new Map();
        const style = document.createElement("style");
        style.textContent = editor_default;
        this.shadow.prepend(style);
        const tab = el("div", "tab", this.tabs);
        el("i", "go", tab, "GO");
        el("span", "", tab, "main.go");
        el("span", "close", tab, "\xD7");
        this.crumb.textContent = (title || "song") + "  \u203A  src  \u203A  main.go";
        el("b", "", this.terminal, "TERMINAL");
        el("span", "", this.terminal, "\u203A go run main.go");
        el("span", "", this.status, "UTF-8     Go");
        this.map.className = "map";
        this.stage.appendChild(this.map);
        this.caret.className = "caret";
        this.caret.setAttribute("aria-hidden", "true");
        this.suggest.hidden = this.terminal.hidden = true;
        container.appendChild(this.host);
    }

    configure(s, size, lh, gutter, top, height, transparent, font2) {
        const st = this.stage.style;
        st.setProperty("--size", size + "px");
        st.setProperty("--lh", lh + "px");
        st.setProperty("--gutter", gutter + "px");
        st.setProperty("--font", font2);
        st.setProperty("--alpha", String(s.opacity / 100));
        st.setProperty("--tab-height", Math.round(size * 1.35) + "px");
        Object.assign(this.stage.dataset, {
            theme: s.theme,
            transparent: String(transparent),
            glow: String(s.glow),
            fx: String(s.backgroundFx)
        });
        this.tabs.hidden = !s.tabs;
        this.crumb.hidden = !s.breadcrumbs;
        this.status.hidden = !s.status;
        this.map.hidden = !s.minimap;
        this.terminal.style.bottom = s.status ? "26px" : "0";
        this.viewport.style.top = top + "px";
        this.viewport.style.height = height + "px";
        this.caret.dataset.style = s.cursor;
    }

    clear() {
        this.world.replaceChildren();
        this.nodes.clear();
    }

    updateMap(l) {
        if (this.map.hidden)
            return;
        this.map.width = 64;
        this.map.height = 256;
        const c = this.map.getContext("2d");
        if (!c)
            return;
        c.clearRect(0, 0, 64, 256);
        c.fillStyle = "#98aaa6";
        for (let y = 0; y < 256; y += 3) {
            const row = l.rows[Math.floor(y * l.rows.length / 256)];
            if (row)
                c.fillRect(4, y, Math.min(56, row.atoms.length), 1);
        }
    }

    drawRow(pos, row, count, active, ghost, pair, s, lh, time, strength) {
        let n = this.nodes.get(pos);
        if (!n) {
            const root = el("div", "row", this.world), number = el("span", "gutter", root),
                source = el("span", "source", root);
            let following = Infinity;
            for (const existing of this.nodes.keys())
                if (existing > pos && existing < following)
                    following = existing;
            if (Number.isFinite(following))
                this.world.insertBefore(root, this.nodes.get(following).root);
            n = {root, number, source, signature: "", glyphs: []};
            this.nodes.set(pos, n);
            root.style.top = pos * lh + "px";
        }
        const line = row.row.line;
        const animated = strength > 0 && line && !line.untimed;
        const firstFresh = animated ? upperBound(line.times, time - glyphLifetime, (onset) => onset) + 1 : Infinity;
        const signature = [count, active, ghost, pair, animated ? Math.min(firstFresh, count + 1) : 0].join("/");
        const animate = () => {
            for (const {node, onset} of n.glyphs) {
                const pose = glyphPose(time - onset, strength, s.visualFx);
                node.style.opacity = String(pose.opacity);
                node.style.transform = "translateY(" + pose.translate + "px) scale(" + pose.scale + ")";
                node.style.setProperty("--spark", String(pose.glow));
            }
        };
        if (signature === n.signature) {
            animate();
            return;
        }
        n.glyphs = [];
        n.signature = signature;
        n.root.className = "row" + (active ? " current" : "") + (s.highlight ? " on" : "") + (ghost ? " ghost" : "");
        n.number.textContent = s.numbers && row.first && !ghost ? String(row.logical + 1).padStart(2, "0") : "";
        const fragment = document.createDocumentFragment();
        let role = "", run = null, text = "";

        function finish() {
            if (run && text)
                run.appendChild(document.createTextNode(text));
        }

        const atoms = ghost ? [{role: "punctuation", text: ghost, count: 0}] : row.atoms;
        for (const atom of atoms) {
            if (!ghost && atom.count > count)
                break;
            const nextRole = pair !== void 0 && atom.pair === pair ? "matching" : atom.role;
            if (nextRole !== role) {
                finish();
                role = nextRole;
                text = "";
                run = el("span", role + (role === "string" ? " str-run" : ""), fragment);
            }
            if (animated && run && atom.glyph && atom.count >= firstFresh && /\S/u.test(atom.text)) {
                if (text)
                    run.appendChild(document.createTextNode(text));
                text = "";
                const node = el("span", "fresh", run, atom.text);
                n.glyphs.push({node, onset: line.times[atom.count - 1]});
            } else
                text += atom.text;
        }
        finish();
        if (active) {
            if (run)
                run.appendChild(this.caret);
            else
                fragment.appendChild(this.caret);
        }
        n.source.replaceChildren(fragment);
        animate();
    }

    paint(l, frame, t, s, lh, visible, still, show, reduced = false) {
        this.viewport.hidden = !show;
        this.map.hidden = !show || !s.minimap;
        this.terminal.hidden = !show || !(s.terminal && frame.final > 0.65);
        this.suggest.hidden = true;
        if (!show) {
            this.fx.hidden = true;
            return;
        }
        const start = Math.max(0, Math.floor(frame.top) - 2),
            end = Math.min(l.rows.length, Math.ceil(frame.top + visible / frame.zoom) + 2);
        const live = new Set();
        const focused = l.rows[frame.active];
        const focusedLine = focused?.row.line;
        const lastGlyph = focusedLine?.times[frame.count - 1];
        const pose = editPose(t, frame.sinceSection, lastGlyph === void 0 ? Infinity : t - lastGlyph, s, reduced);
        this.lens.style.transform = "translate(" + pose.x + "px," + pose.y + "px) rotate(" + pose.roll + "deg)";
        this.fx.hidden = pose.grade === 0;
        this.fx.style.setProperty("--grade", String(pose.grade));
        this.fx.style.setProperty("--pulse", String(pose.pulse * pose.grade));
        this.stage.style.setProperty("--depth", String(pose.depth));
        this.stage.style.setProperty("--chromatic", String(pose.grade * (pose.pulse + pose.hit * 0.55)));
        const complete = !focusedLine || focusedLine.untimed || t >= focusedLine.end;
        const pair = s.brackets ? focused?.atoms.findLast((atom) => atom.pair && (complete || atom.count <= frame.count))?.pair : void 0;
        for (let pos = start; pos < end; pos++) {
            const row = l.rows[pos], line = row.row.line;
            const hidden = t < row.onset && !line?.untimed;
            const active2 = l.rows[frame.active];
            const ghost = hidden && pos === frame.active + 1 && active2?.logical !== row.logical ? active2?.closing : void 0;
            if (hidden && !ghost)
                continue;
            let count = line && !line.untimed && t < line.end ? revealed(line, t) : Infinity;
            if (line && t < line.start && !line.untimed && row.row.at < line.start) {
                const progress = Math.max(0, (t - row.row.at) / (line.start - row.row.at));
                count = Math.floor(row.row.prefix.length * progress) - row.row.prefix.length + 1;
            }
            this.drawRow(pos, row, count, pos === frame.active, ghost, pair, s, lh, t, pose.letters);
            live.add(pos);
        }
        for (const [pos, n] of this.nodes)
            if (!live.has(pos)) {
                n.root.remove();
                this.nodes.delete(pos);
            }
        const active = l.rows[frame.active], lyric = active?.row.line;
        this.world.style.transform = "translateX(0px) scale(" + frame.zoom + ") translateY(" + -frame.top * lh + "px)";
        this.band.hidden = !s.highlight || !lyric;
        this.band.style.height = lh * frame.zoom + "px";
        this.band.style.transform = "translateY(" + (frame.band - frame.top) * lh * frame.zoom + "px)";
        const typing = lyric && t >= lyric.start && t < lyric.end && frame.count > 0 && t - lyric.times[frame.count - 1] < 0.32;
        this.caret.style.opacity = String(still || !s.blink || typing ? 1 : 0.15 + 0.85 * (0.5 + 0.5 * Math.cos(t * 2 * Math.PI)));
        this.suggest.hidden = !(s.autocomplete && lyric && frame.sinceSection >= 0 && frame.sinceSection < 0.55 && !still);
        if (!this.suggest.hidden) {
            this.suggest.textContent = "\u0192  " + (lyric && active.row.prefix.includes("emit") ? "emit(line)" : "verse()");
            this.suggest.style.top = Math.min(visible - 1, (frame.active - frame.top + 1) * frame.zoom) * lh + "px";
        }
        const current = this.nodes.get(frame.active);
        current?.source.classList.toggle("diagnostic", s.errors && !!lyric && lyric.index % 7 === 4 && t >= lyric.end);
        if (s.glitch && !reduced && frame.sinceSection >= 0 && frame.sinceSection < 0.12)
            this.world.style.filter = "drop-shadow(2px 0 #e46e9c)";
        else
            this.world.style.filter = "";
        if (s.status && active)
            this.position.textContent = "Ln " + (active.logical + 1) + "   Col " + (frame.count + 1);
    }

    destroy() {
        this.clear();
        this.host.remove();
    }
};

// src/motion/frame.ts
var clamp = (n) => Math.min(1, Math.max(0, n));
var ease = (n) => {
    const x = clamp(n);
    return x * x * (3 - 2 * x);
};

function sample(keys, t, initial) {
    const i = upperBound(keys, t, (key2) => key2.time) - 1;
    if (i < 0)
        return initial;
    const key = keys[i];
    return key.duration ? key.from + (key.to - key.from) * ease((t - key.time) / key.duration) : key.to;
}

function cameraKeys(layout2, visible, duration) {
    const keys = [];
    let target = 0;
    let previousCue = -Infinity;
    for (const [index, {time, pos}] of layout2.cues.entries()) {
        const next = Math.max(0, pos - (visible - 1) * 0.56);
        if (next > target) {
            const lead = Math.min(duration, Math.max(0.075, (time - previousCue) * 0.72));
            const start = time - lead;
            const untilNext = (layout2.cues[index + 1]?.time ?? Infinity) - time;
            const travel = Math.min(duration, Math.max(0.13, lead * 1.4, untilNext * 1.25));
            keys.push({time: start, from: sample(keys, start, 0), to: next, duration: travel});
            target = next;
        }
        previousCue = Math.max(previousCue, time);
    }
    return keys;
}

function focusKeys(layout2, duration) {
    const keys = [];
    const first = layout2.cues[0]?.pos ?? 0;
    for (const {time, pos} of layout2.cues) {
        keys.push({time, from: sample(keys, time, first), to: pos, duration});
    }
    return keys;
}

function frameAt(layout2, lines, keys, sections2, time, hostLine, visible, motion, focus = []) {
    const cue = layout2.cues[upperBound(layout2.cues, time, (c) => c.time) - 1];
    let active = cue?.pos ?? 0;
    const line = lines[hostLine];
    const positions = line && layout2.byLine.get(hostLine);
    if (positions && time >= line.start && time <= line.end) {
        const hostRow = positions[Math.max(0, upperBound(positions, time, (p) => layout2.rows[p].onset) - 1)];
        active = Math.max(active, hostRow);
    }
    const sectionIdx = upperBound(sections2, time, (n) => n) - 1;
    const sinceSection = sectionIdx < 0 ? -1 : time - sections2[sectionIdx];
    const untilSection = (sections2[sectionIdx + 1] ?? Infinity) - time;
    const end = layout2.lastEnd;
    const final = Number.isFinite(end) ? ease((time - end) / 1.1) : 0;
    const approach = ease(untilSection / 0.65);
    const settle = ease(sinceSection / 1.1);
    const wide = Math.max(0.55, Math.min(1, visible * (1 + 0.65 * motion) / Math.max(1, layout2.rows.length)));
    const zoom = 1 + 0.65 * motion * settle * approach * (1 - final) - final * (1 - wide) * Math.min(1, 4 * motion);
    let top = sample(keys, time, 0);
    const lastPage = Math.max(0, layout2.rows.length - visible * (1 + 0.65 * motion) / zoom);
    top += (Math.min(top, lastPage) - top) * final;
    const activeLine = layout2.rows[active]?.row.line;
    return {
        active,
        top,
        zoom,
        final,
        sinceSection,
        band: sample(focus, time, focus[0]?.from ?? active),
        count: activeLine ? revealed(activeLine, time) : 0
    };
}

// src/folium/mount.ts
var family = "FoliaGoCodeJetBrains";
var font;
var owners = 0;

function acquireFont() {
    if (!font) {
        const url = new URL("./assets/fonts/JetBrainsMono-Regular.woff2", import.meta.url);
        font = new FontFace(family, 'url("' + url.href + '") format("woff2")');
        document.fonts.add(font);
    }
    owners++;
    const ready = font.load();
    return {
        ready, release() {
            if (--owners === 0 && font) {
                document.fonts.delete(font);
                font = void 0;
            }
        }
    };
}

function mount(container, ctx, folium, language) {
    const view = new Editor(container, ctx.song?.title ?? "");
    const motion = matchMedia("(prefers-reduced-motion: reduce)");
    const pen = document.createElement("canvas").getContext("2d");
    const fontRef = acquireFont();
    const alternates = duplicateAlternates(ctx.lines);
    const content = ctx.lines.flatMap((line, index) => isCredit(line) || alternates.has(index) ? [] : [{line, index}]);
    const languageLines = content.map((entry) => entry.line);
    let alive = true;

    function getSettings() {
        const values = ctx.getSettings();
        const override = language.get().languageOverride;
        return readSettings(typeof override === "string" && override !== "inherit" ? {
            ...values,
            lyricLanguage: override
        } : values);
    }

    let settings = getSettings();
    let lines = [], program, geometry;
    let keys = [], focus = [];
    let visible = 10, lh = 32, strength = 0, lastDuration = NaN;
    let width = -1, height = -1, lastScale = -1, wasTransparent = false;

    function paint(time = ctx.lyricTime.get()) {
        if (!alive || !geometry)
            return;
        let hostLine = ctx.getLineIndex();
        if (ctx.staticMode) {
            hostLine = ctx.staticLineIndex ?? -1;
            const selected = lines[hostLine];
            if (selected)
                time = selected.times[selected.times.length - 1] ?? selected.end;
        }
        const f = frameAt(geometry, lines, keys, program.sectionTimes, time, hostLine, visible, strength, focus);
        view.paint(geometry, f, time, settings, lh, visible * (1 + 0.65 * strength), ctx.staticMode || ctx.isPaused() || motion.matches, ctx.getDisplay().showText, motion.matches || ctx.staticMode);
    }

    function refresh(force = false) {
        if (!alive)
            return;
        const previous = settings, next = getSettings();
        const changed = (fields) => fields.some((k) => previous[k] !== next[k]);
        const duration = ctx.getDuration();
        const timingChanged = !program || lastDuration !== duration || changed(["smooth"]);
        settings = next;
        if (timingChanged)
            lines = timeline(ctx.lines, duration, next.smooth, (line) => folium.lyrics.segmentWords(line));
        const docChanged = timingChanged || changed(["mode", "density", "template", "boilerplate", "hideCredits", "lyricLanguage"]);
        if (docChanged) {
            const unmarked = unmarkedTranslations(languageLines, next.lyricLanguage);
            const excluded = new Set(alternates);
            for (const index of unmarked)
                excluded.add(content[index].index);
            const primary = lines.filter((line) => !excluded.has(line.index) && (!next.hideCredits || !isCredit(line.source)));
            program = compose(primary, next, ctx.seed);
        }
        const display = ctx.getDisplay(), transparent = next.transparentBg || ctx.getSurface().transparent;
        const w = container.clientWidth || 1, h = container.clientHeight || 1;
        if (force || docChanged || w !== width || h !== height || lastScale !== display.lyricsFontScale || wasTransparent !== transparent || Object.keys(next).some((k) => previous[k] !== next[k])) {
            const fontSize = Math.min(h * 0.14, Math.max(10, Math.min(1.7, Math.max(0.5, Math.min(w / 1040, h / 670))) * next.size * display.lyricsFontScale));
            const fontStack = (next.font === "jetbrains" ? family + ", " : "") + "ui-monospace, Menlo, Consolas, monospace";
            pen.font = fontSize + "px " + fontStack;
            const gutter = next.numbers ? fontSize * (1.9 + Math.max(2, String(program.rows.length).length) * 0.35) : fontSize * 0.85;
            lh = fontSize * next.lineHeight;
            const top = (next.tabs ? Math.round(fontSize * 1.35) : 0) + (next.breadcrumbs ? 29 : 0);
            const safeBottom = Math.max(h * 0.09, next.terminal ? 70 : 0) + (next.status ? 26 : 0);
            const available = Math.max(lh, h - top - safeBottom);
            const fillPortrait = next.fillPortrait && h > w;
            const viewport = fillPortrait ? available : Math.min(available, lh * next.maxLines);
            strength = motion.matches ? 0 : next.zoom * next.intensity / 1e4;
            const maxZoom = 1 + 0.65 * strength;
            visible = Math.max(1, viewport / lh / maxZoom);
            const measures = new Map();
            const reflow = force || docChanged || w !== width || h !== height || lastScale !== display.lyricsFontScale || changed(["font", "size", "lineHeight", "numbers", "minimap", "zoom", "intensity", "tabs", "breadcrumbs", "fillPortrait", "maxLines", "status", "terminal"]);
            if (reflow)
                geometry = layout(program, Math.max(fontSize * 2, w * (next.minimap ? 0.92 : 0.98) / maxZoom - gutter - fontSize), (text) => {
                    let n = measures.get(text);
                    if (n === void 0) {
                        n = pen.measureText(text).width;
                        measures.set(text, n);
                    }
                    return n;
                });
            if (reflow || changed(["scroll"])) {
                const duration2 = motion.matches || next.scroll === 0 ? 0 : 0.24 + 0.44 * next.scroll / 100;
                keys = cameraKeys(geometry, visible, duration2);
                focus = focusKeys(geometry, duration2 === 0 ? 0 : 0.12);
            }
            view.configure(next, fontSize, lh, gutter, top + (available - viewport) / 2, viewport, transparent, fontStack);
            if (reflow || changed(["glow", "highlight", "numbers", "brackets", "cursor", "errors", "visualFx", "letterFx", "intensity"]))
                view.clear();
            if (reflow)
                view.updateMap(geometry);
            width = w;
            height = h;
            lastScale = display.lyricsFontScale;
            wasTransparent = transparent;
        }
        lastDuration = duration;
        paint();
    }

    refresh();
    fontRef.ready.then(() => refresh(true), () => refresh(true));
    const observer = new ResizeObserver(() => refresh());
    observer.observe(container);
    const preferenceChanged = () => refresh(true);
    motion.addEventListener("change", preferenceChanged);
    const stopClock = ctx.staticMode ? void 0 : ctx.onLyricTime(paint);
    const stopChanges = ctx.onChange(() => refresh());
    const stopLanguage = language.onChange(() => refresh());
    return () => {
        alive = false;
        stopClock?.();
        stopChanges();
        stopLanguage();
        observer.disconnect();
        motion.removeEventListener("change", preferenceChanged);
        fontRef.release();
        view.destroy();
    };
}

// src/client.ts
function activate(folium) {
    const {settings} = folium.registries.settingsSections.register({
        id: "lyrics",
        label: {en: "Lyrics language", ru: "\u042F\u0437\u044B\u043A \u0442\u0435\u043A\u0441\u0442\u0430"},
        settings: [languageOverride]
    });
    folium.registries.visualizers.register({
        id: "editor",
        label: {en: "Go Code", ru: "Go Code"},
        order: 425,
        settings: schema,
        hostLayers: {background: true, subtitles: false},
        mount: (container, ctx) => mount(container, ctx, folium, settings)
    });
}

export {
    activate as default
};
