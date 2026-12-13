// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (C) 2026 furry-maimai-fork
// mods/letterpress/client.mjs
import {mountLetterpress} from './stage.mjs';

const settings = [
    {
        key: 'fontScale',
        type: 'number',
        label: {'zh-CN': '字号', en: 'Size'},
        description: {'zh-CN': '纸页主字的缩放倍数。', en: 'Scale of the paper text.'},
        min: 0.7,
        max: 1.6,
        step: 0.05,
        defaultValue: 1,
    },
    {
        key: 'showTranslation',
        type: 'boolean',
        label: {'zh-CN': '显示翻译', en: 'Show translation'},
        description: {'zh-CN': '在正文下方显示翻译行。', en: 'Show the translation under the main lyric.'},
        defaultValue: true,
    },
    {
        key: 'accumulate',
        type: 'boolean',
        label: {'zh-CN': '累积字模', en: 'Keep printed type'},
        description: {
            'zh-CN': '换句时不清空上一句的字模，新的字模继续叠加上去。',
            en: 'Keep the previous line\'s printed type on the paper and keep stacking the next line on top.',
        },
        defaultValue: false,
    },
    {
        key: 'scatter',
        type: 'boolean',
        label: {'zh-CN': '字模散列', en: 'Scatter type'},
        description: {
            'zh-CN': '打开后字模散在纸面字盘格里；关闭时严格落在对应字符上。',
            en: 'When on, the type is scattered across the paper tray; when off, each block lands exactly on its character.',
        },
        defaultValue: false,
    },
];

/** @param {import('../../mods/folium').FoliumClientApi} folium */
export default function activate(folium) {
    folium.registries.visualizers.register({
        id: 'letterpress',
        label: {'zh-CN': '活字印刷', en: 'Letterpress'},
        order: 62,
        mount: (container, ctx) => mountLetterpress(container, ctx, folium),
        settings,
    });
}
