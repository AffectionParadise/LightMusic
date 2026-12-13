// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (C) 2026 furry-maimai-fork
// mods/zichao/skin.mjs
// 取自 Muci `BundledSkins/zichao/manifest.json`（AGPL-3.0）的参数表、`let` 表达式与场景状态初值。

export const SKIN = {
    "version": "4.4.1",
    "author": "kmg",
    "fonts": [
        "fonts/youyou-yisong.ttf"
    ],
    "parameters": [
        {
            "id": "font",
            "title": "字体",
            "defaultValue": "yisong",
            "control": {
                "type": "choice",
                "choices": [
                    {
                        "id": "yisong",
                        "title": "意宋"
                    },
                    {
                        "id": "songti",
                        "title": "宋体"
                    },
                    {
                        "id": "pingfang",
                        "title": "苹方"
                    },
                    {
                        "id": "app",
                        "title": "自定义"
                    }
                ]
            },
            "isUserVisible": true,
            "applies": "nextLine"
        },
        {
            "id": "lyricsLead",
            "title": "歌词提前",
            "defaultValue": 0.2,
            "control": {
                "type": "range",
                "min": 0,
                "max": 1,
                "step": 0.05
            },
            "isUserVisible": true
        },
        {
            "id": "tempo",
            "title": "节奏",
            "defaultValue": 0.5,
            "control": {
                "type": "range",
                "min": 0,
                "max": 1,
                "step": 0.05
            },
            "isUserVisible": true,
            "applies": "nextLine"
        },
        {
            "id": "texture",
            "title": "质感",
            "defaultValue": 0.5,
            "control": {
                "type": "range",
                "min": 0,
                "max": 1,
                "step": 0.05
            },
            "isUserVisible": true
        },
        {
            "id": "lut",
            "title": "色彩",
            "defaultValue": "luts/F-8840-LOG.cube",
            "control": {
                "type": "choice",
                "choices": [
                    {
                        "id": "",
                        "title": "无"
                    },
                    {
                        "id": "luts/F-8840-LOG.cube",
                        "title": "中性"
                    },
                    {
                        "id": "luts/F-9300-LOG.cube",
                        "title": "电影"
                    },
                    {
                        "id": "luts/DELUTS_CLOG3_Look_29.cube",
                        "title": "复古"
                    },
                    {
                        "id": "luts/C-8020-LOG.cube",
                        "title": "绚烂"
                    }
                ]
            },
            "isUserVisible": true
        },
        {
            "id": "lutAmount",
            "title": "色彩强度",
            "defaultValue": 0.5,
            "control": {
                "type": "range",
                "min": 0,
                "max": 1,
                "step": 0.05
            },
            "isUserVisible": true,
            "visibleWhen": "params.lut != ''"
        },
        {
            "id": "cinema",
            "title": "电影模式",
            "defaultValue": false,
            "control": {
                "type": "toggle"
            },
            "isUserVisible": true
        },
        {
            "id": "cinemaAspect",
            "title": "画幅",
            "defaultValue": "scope",
            "control": {
                "type": "choice",
                "choices": [
                    {
                        "id": "none",
                        "title": "无"
                    },
                    {
                        "id": "academy",
                        "title": "学院"
                    },
                    {
                        "id": "imax",
                        "title": "IMAX"
                    },
                    {
                        "id": "flat",
                        "title": "标准"
                    },
                    {
                        "id": "scope",
                        "title": "宽银幕"
                    }
                ]
            },
            "isUserVisible": true,
            "visibleWhen": "params.cinema"
        },
        {
            "id": "cinemaStyle",
            "title": "风格",
            "defaultValue": "none",
            "control": {
                "type": "choice",
                "choices": [
                    {
                        "id": "none",
                        "title": "无"
                    },
                    {
                        "id": "detached",
                        "title": "抽离"
                    },
                    {
                        "id": "linger",
                        "title": "滞留"
                    },
                    {
                        "id": "classic",
                        "title": "经典"
                    },
                    {
                        "id": "pure",
                        "title": "纯净"
                    }
                ]
            },
            "isUserVisible": true,
            "visibleWhen": "params.cinema"
        },
        {
            "id": "heatDistortion",
            "title": "扭曲幅度",
            "defaultValue": 1.5,
            "control": {
                "type": "range",
                "min": 0,
                "max": 40,
                "step": 0.5
            }
        },
        {
            "id": "heatSize",
            "title": "湍流大小",
            "defaultValue": 100,
            "control": {
                "type": "range",
                "min": 60,
                "max": 800,
                "step": 10
            }
        },
        {
            "id": "heatDetail",
            "title": "湍流细节",
            "defaultValue": 1,
            "control": {
                "type": "range",
                "min": 0,
                "max": 1,
                "step": 0.05
            }
        },
        {
            "id": "heatBoil",
            "title": "翻涌速度",
            "defaultValue": 1,
            "control": {
                "type": "range",
                "min": 0,
                "max": 2,
                "step": 0.05
            }
        },
        {
            "id": "heatRise",
            "title": "扭曲上升速度",
            "defaultValue": 80,
            "control": {
                "type": "range",
                "min": 0,
                "max": 1000,
                "step": 10
            }
        },
        {
            "id": "heatBlur",
            "title": "模糊半径",
            "defaultValue": 10,
            "control": {
                "type": "range",
                "min": 0,
                "max": 48,
                "step": 1
            }
        },
        {
            "id": "heatPatch",
            "title": "模糊区大小",
            "defaultValue": 160,
            "control": {
                "type": "range",
                "min": 40,
                "max": 900,
                "step": 10
            }
        },
        {
            "id": "heatCoverage",
            "title": "模糊区多少",
            "defaultValue": 0.1,
            "control": {
                "type": "range",
                "min": 0,
                "max": 1,
                "step": 0.05
            }
        },
        {
            "id": "heatSoft",
            "title": "边缘过渡",
            "defaultValue": 1,
            "control": {
                "type": "range",
                "min": 0,
                "max": 1,
                "step": 0.05
            }
        },
        {
            "id": "heatBlurRise",
            "title": "模糊上升速度",
            "defaultValue": 680,
            "control": {
                "type": "range",
                "min": 0,
                "max": 2000,
                "step": 20
            }
        },
        {
            "id": "heatPace",
            "title": "模糊变形",
            "defaultValue": 1.8,
            "control": {
                "type": "range",
                "min": 0,
                "max": 3,
                "step": 0.1
            }
        },
        {
            "id": "heatFront",
            "title": "模糊起势",
            "defaultValue": 0.7,
            "control": {
                "type": "range",
                "min": 0,
                "max": 1,
                "step": 0.05
            }
        },
        {
            "id": "bgBrightness",
            "title": "背景亮度",
            "defaultValue": 1.2,
            "control": {
                "type": "range",
                "min": 0.2,
                "max": 3,
                "step": 0.05
            }
        },
        {
            "id": "bgLUTAmount",
            "title": "背景调色强度",
            "defaultValue": 0.8,
            "control": {
                "type": "range",
                "min": 0,
                "max": 1,
                "step": 0.05
            }
        },
        {
            "id": "vignette",
            "title": "暗角",
            "defaultValue": 1,
            "control": {
                "type": "range",
                "min": 0,
                "max": 1,
                "step": 0.05
            }
        },
        {
            "id": "emphasis",
            "title": "重音",
            "defaultValue": 0.75,
            "control": {
                "type": "range",
                "min": 0,
                "max": 1,
                "step": 0.05
            }
        },
        {
            "id": "particles",
            "title": "微尘",
            "defaultValue": 0.5,
            "control": {
                "type": "range",
                "min": 0,
                "max": 3,
                "step": 0.1
            }
        },
        {
            "id": "camera",
            "title": "镜头摆动",
            "defaultValue": 1.6,
            "control": {
                "type": "range",
                "min": 0,
                "max": 3,
                "step": 0.1
            }
        },
        {
            "id": "grab",
            "title": "拖动偏移",
            "defaultValue": 2,
            "control": {
                "type": "range",
                "min": 0,
                "max": 2,
                "step": 0.05
            }
        },
        {
            "id": "cometSize",
            "title": "彗星大小",
            "defaultValue": 1,
            "control": {
                "type": "range",
                "min": 0.4,
                "max": 3,
                "step": 0.05
            }
        },
        {
            "id": "layout",
            "title": "排版",
            "defaultValue": "rich",
            "control": {
                "type": "choice",
                "choices": [
                    {
                        "id": "simple",
                        "title": "简单"
                    },
                    {
                        "id": "rich",
                        "title": "丰富"
                    }
                ]
            }
        },
        {
            "id": "glowSaturation",
            "title": "辉光饱和度",
            "defaultValue": 0.2,
            "control": {
                "type": "range",
                "min": 0,
                "max": 2,
                "step": 0.05
            }
        },
        {
            "id": "bounce",
            "title": "弹性",
            "defaultValue": 0.35,
            "control": {
                "type": "range",
                "min": 0,
                "max": 0.6,
                "step": 0.05
            }
        },
        {
            "id": "drift",
            "title": "漂移",
            "defaultValue": 1,
            "control": {
                "type": "range",
                "min": 0,
                "max": 3,
                "step": 0.1
            }
        },
        {
            "id": "zoomMove",
            "title": "缩放运镜",
            "defaultValue": 2,
            "control": {
                "type": "range",
                "min": 0,
                "max": 3,
                "step": 0.1
            }
        },
        {
            "id": "zoomPush",
            "title": "缓推",
            "defaultValue": 1,
            "control": {
                "type": "range",
                "min": 0,
                "max": 3,
                "step": 0.1
            }
        },
        {
            "id": "roll",
            "title": "倾斜",
            "defaultValue": 1,
            "control": {
                "type": "range",
                "min": 0,
                "max": 3,
                "step": 0.1
            }
        },
        {
            "id": "tilt",
            "title": "俯仰",
            "defaultValue": 1.3,
            "control": {
                "type": "range",
                "min": 0,
                "max": 3,
                "step": 0.1
            }
        },
        {
            "id": "perspective",
            "title": "透视",
            "defaultValue": 1,
            "control": {
                "type": "range",
                "min": 0.1,
                "max": 1.5,
                "step": 0.05
            }
        },
        {
            "id": "spinChance",
            "title": "斜拍机会",
            "defaultValue": 0.1,
            "control": {
                "type": "range",
                "min": 0,
                "max": 0.5,
                "step": 0.01
            }
        },
        {
            "id": "spinAngle",
            "title": "斜拍角度",
            "defaultValue": 1.35,
            "control": {
                "type": "range",
                "min": 0,
                "max": 2,
                "step": 0.05
            }
        },
        {
            "id": "spinTime",
            "title": "斜拍转速",
            "defaultValue": 1.6,
            "control": {
                "type": "range",
                "min": 0.4,
                "max": 3,
                "step": 0.1
            }
        },
        {
            "id": "grabTilt",
            "title": "拖动偏转",
            "defaultValue": 0.4,
            "control": {
                "type": "range",
                "min": -2,
                "max": 2,
                "step": 0.1
            }
        },
        {
            "id": "grabReturn",
            "title": "松手回位",
            "defaultValue": 1,
            "control": {
                "type": "range",
                "min": 0.4,
                "max": 3,
                "step": 0.1
            }
        },
        {
            "id": "leaveDist",
            "title": "退场距离",
            "defaultValue": 0.4,
            "control": {
                "type": "range",
                "min": 0,
                "max": 1,
                "step": 0.05
            }
        },
        {
            "id": "leaveLead",
            "title": "退场提前",
            "defaultValue": 0.4,
            "control": {
                "type": "range",
                "min": 0,
                "max": 1.5,
                "step": 0.05
            }
        },
        {
            "id": "holdFloat",
            "title": "停顿漂浮",
            "defaultValue": 1,
            "control": {
                "type": "range",
                "min": 0,
                "max": 3,
                "step": 0.1
            }
        },
        {
            "id": "breath",
            "title": "间奏呼吸",
            "defaultValue": 1,
            "control": {
                "type": "range",
                "min": 0,
                "max": 3,
                "step": 0.1
            }
        },
        {
            "id": "backDepth",
            "title": "和声景深",
            "defaultValue": 1.2,
            "control": {
                "type": "range",
                "min": 0,
                "max": 3,
                "step": 0.05
            }
        },
        {
            "id": "backBlur",
            "title": "和声虚化",
            "defaultValue": 0.05,
            "control": {
                "type": "range",
                "min": 0,
                "max": 0.15,
                "step": 0.005
            }
        },
        {
            "id": "backGlide",
            "title": "和声移位时长",
            "defaultValue": 1,
            "control": {
                "type": "range",
                "min": 0.3,
                "max": 3,
                "step": 0.1
            }
        },
        {
            "id": "backLeave",
            "title": "和声退场时长",
            "defaultValue": 0.55,
            "control": {
                "type": "range",
                "min": 0.1,
                "max": 1,
                "step": 0.05
            }
        },
        {
            "id": "motionBlur",
            "title": "运动模糊",
            "defaultValue": 0.6,
            "control": {
                "type": "range",
                "min": 0,
                "max": 2,
                "step": 0.05
            }
        },
        {
            "id": "defocus",
            "title": "虚焦机会",
            "defaultValue": 0.05,
            "control": {
                "type": "range",
                "min": 0,
                "max": 1,
                "step": 0.01
            }
        },
        {
            "id": "defocusRadius",
            "title": "虚焦半径",
            "defaultValue": 22,
            "control": {
                "type": "range",
                "min": 6,
                "max": 64,
                "step": 1
            }
        },
        {
            "id": "defocusWave",
            "title": "对焦方式",
            "defaultValue": "random",
            "control": {
                "type": "choice",
                "choices": [
                    {
                        "id": "random",
                        "title": "随机"
                    },
                    {
                        "id": "hunt",
                        "title": "搜焦"
                    },
                    {
                        "id": "flutter",
                        "title": "颤动"
                    },
                    {
                        "id": "drift",
                        "title": "恍惚"
                    },
                    {
                        "id": "snap",
                        "title": "抽动"
                    }
                ]
            }
        },
        {
            "id": "defocusSpeed",
            "title": "对焦速度",
            "defaultValue": 1.15,
            "control": {
                "type": "range",
                "min": 0.3,
                "max": 1.5,
                "step": 0.05
            }
        },
        {
            "id": "defocusGlow",
            "title": "光斑亮度",
            "defaultValue": 0.2,
            "control": {
                "type": "range",
                "min": 0,
                "max": 1,
                "step": 0.05
            }
        },
        {
            "id": "defocusThreshold",
            "title": "光斑门槛",
            "defaultValue": 0.6,
            "control": {
                "type": "range",
                "min": 0,
                "max": 1,
                "step": 0.05
            }
        },
        {
            "id": "defocusSwirl",
            "title": "旋焦",
            "defaultValue": 1,
            "control": {
                "type": "range",
                "min": 0,
                "max": 1,
                "step": 0.05
            }
        },
        {
            "id": "defocusBreathing",
            "title": "对焦呼吸",
            "defaultValue": 1.9,
            "control": {
                "type": "range",
                "min": 0,
                "max": 3,
                "step": 0.1
            }
        },
        {
            "id": "defocusDetail",
            "title": "虚焦精细度",
            "defaultValue": 1.2,
            "control": {
                "type": "range",
                "min": 0.4,
                "max": 2,
                "step": 0.1
            }
        },
        {
            "id": "grainRate",
            "title": "颗粒帧率",
            "defaultValue": 6,
            "control": {
                "type": "range",
                "min": 1,
                "max": 24,
                "step": 1
            }
        },
        {
            "id": "bgColors",
            "title": "背景用色",
            "defaultValue": 6,
            "control": {
                "type": "range",
                "min": 1,
                "max": 6,
                "step": 1
            }
        },
        {
            "id": "bgZoneSize",
            "title": "色斑大小",
            "defaultValue": 0.75,
            "control": {
                "type": "range",
                "min": 0.3,
                "max": 2,
                "step": 0.05
            }
        },
        {
            "id": "bgZoneShare",
            "title": "色斑多少",
            "defaultValue": 0.5,
            "control": {
                "type": "range",
                "min": 0,
                "max": 1,
                "step": 0.05
            }
        },
        {
            "id": "comets",
            "title": "彗星",
            "defaultValue": true,
            "control": {
                "type": "toggle"
            }
        },
        {
            "id": "brush",
            "title": "笔触",
            "defaultValue": 0.55,
            "control": {
                "type": "range",
                "min": 0,
                "max": 1,
                "step": 0.05
            }
        },
        {
            "id": "brushDry",
            "title": "飞白",
            "defaultValue": 0.5,
            "control": {
                "type": "range",
                "min": 0,
                "max": 1,
                "step": 0.05
            }
        },
        {
            "id": "brushWidth",
            "title": "笔宽",
            "defaultValue": 2.1,
            "control": {
                "type": "range",
                "min": 1,
                "max": 6,
                "step": 0.1
            }
        },
        {
            "id": "brushWobble",
            "title": "手绘起伏",
            "defaultValue": 0.8,
            "control": {
                "type": "range",
                "min": 0,
                "max": 1,
                "step": 0.05
            }
        }
    ],
    "let": {
        "fontLatin": "=params.font == 'app' ? (lyrics.prefs.fontFamily ?? '') : (params.font == 'yisong' ? 'youyou-yisong' : (params.font == 'songti' ? 'STSongti-SC-Light' : ''))",
        "fontCJK": "=params.font == 'app' ? (lyrics.prefs.fontFamilyCJK ?? '') : (params.font == 'yisong' ? 'youyou-yisong' : (params.font == 'songti' ? 'STSongti-SC-Light' : 'PingFangSC-Semibold'))",
        "fontWeight": "=params.font == 'app' ? (lyrics.prefs.fontWeight ?? 'bold') : (params.font == 'songti' ? 'light' : 'heavy')",
        "fontCaption": "=params.font == 'app' ? (lyrics.prefs.translationFontFamily ?? lyrics.prefs.fontFamilyCJK ?? '') : (params.font == 'pingfang' ? 'PingFangSC-Medium' : let.fontCJK)",
        "fontCaptionWeight": "=params.font == 'app' ? (lyrics.prefs.translationFontWeight ?? 'medium') : 'medium'",
        "fontScaleApp": "=lyrics.prefs.fontScale ?? (lyrics.prefs.fontSize ?? 53) / (53 * min(viewport.width / 1470, viewport.height / 923))",
        "captionK": "=params.font == 'app' ? clamp((lyrics.prefs.translationFontScale ?? 1) / max(0.1, lyrics.prefs.fontScale ?? 1), 0.3, 3) : 1",
        "defocusWave": "=params.defocusWave == 'hunt' ? 0 : (params.defocusWave == 'flutter' ? 1 : (params.defocusWave == 'drift' ? 2 : (params.defocusWave == 'snap' ? 3 : -1)))",
        "size": "=1.85 * (params.font == 'app' ? clamp(let.fontScaleApp, 0.3, 2.5) : 1)",
        "tempoK": "=clamp(params.tempo, 0, 1)",
        "entryTime": "=let.tempoK < 0.5 ? mix(2, 1.4, 2 * let.tempoK) : mix(1.4, 0.8, 2 * let.tempoK - 1)",
        "entryMin": "=let.tempoK < 0.5 ? mix(0.95, 0.65, 2 * let.tempoK) : mix(0.65, 0.35, 2 * let.tempoK - 1)",
        "lineCut": "=let.tempoK < 0.5 ? mix(0, 0.5, 2 * let.tempoK) : mix(0.5, 1.5, 2 * let.tempoK - 1)",
        "leaveTime": "=let.tempoK < 0.5 ? mix(1, 0.7, 2 * let.tempoK) : mix(0.7, 0.5, 2 * let.tempoK - 1)",
        "emphK": "=clamp(params.emphasis, 0, 1)",
        "accentEnergy": "=let.emphK < 0.5 ? mix(0.6, 2, 2 * let.emphK) : mix(2, 2.8, 2 * let.emphK - 1)",
        "glowStrength": "=let.emphK < 0.5 ? mix(1.2, 4.3, 2 * let.emphK) : mix(4.3, 6, 2 * let.emphK - 1)",
        "glowHaze": "=let.emphK < 0.5 ? mix(0.6, 2.7, 2 * let.emphK) : mix(2.7, 3.6, 2 * let.emphK - 1)",
        "accentPush": "=let.emphK < 0.5 ? mix(0, 1.8, 2 * let.emphK) : mix(1.8, 3, 2 * let.emphK - 1)",
        "textureK": "=clamp(params.texture, 0, 1)",
        "grain": "=let.textureK < 0.5 ? mix(0, 0.05, 2 * let.textureK) : mix(0.05, 0.1, 2 * let.textureK - 1)",
        "vignette": "=clamp(params.vignette, 0, 1)",
        "bgK": "=clamp(params.bgBrightness, 0.1, 4)",
        "edgeBlur": "=let.textureK < 0.5 ? mix(0, 36, 2 * let.textureK) : mix(36, 56, 2 * let.textureK - 1)",
        "edgeStart": "=let.textureK < 0.5 ? mix(0.5, 0.32, 2 * let.textureK) : mix(0.32, 0.22, 2 * let.textureK - 1)",
        "aberration": "=let.textureK < 0.5 ? mix(0, 12, 2 * let.textureK) : mix(12, 20, 2 * let.textureK - 1)",
        "distortion": "=let.textureK < 0.5 ? mix(0, 0.5, 2 * let.textureK) : mix(0.5, 0.6, 2 * let.textureK - 1)",
        "heat": "=let.textureK > 0.65 ? mix(0.6, 1.4, (let.textureK - 0.65) / 0.35) : 0",
        "heatUnit": "=let.stageMin / 900",
        "cinemaTargetAspect": "=params.cinema ? (params.cinemaAspect == 'academy' ? 1.37 : (params.cinemaAspect == 'imax' ? 1.43 : (params.cinemaAspect == 'flat' ? 1.85 : (params.cinemaAspect == 'scope' ? 2.39 : 0)))) : 0",
        "cinemaFrameOn": "=let.cinemaTargetAspect > 0",
        "cinemaTargetWFrac": "=let.cinemaFrameOn ? min(1, viewport.height * let.cinemaTargetAspect / max(1, viewport.width)) : 1",
        "cinemaTargetHFrac": "=let.cinemaFrameOn ? min(1, viewport.width / (max(1, viewport.height) * let.cinemaTargetAspect)) : 1",
        "stageTargetW": "=viewport.width * let.cinemaTargetWFrac",
        "stageTargetH": "=viewport.height * let.cinemaTargetHFrac",
        "stageTargetMin": "=min(let.stageTargetW, let.stageTargetH)",
        "stageWFrac": "=followShared('cinemaW', let.cinemaTargetWFrac, 'cinemaFrame')",
        "stageHFrac": "=followShared('cinemaH', let.cinemaTargetHFrac, 'cinemaFrame')",
        "cinemaActiveK": "=followShared('cinemaOn', let.cinemaFrameOn ? 1 : 0, 'cinemaFrame')",
        "stageW": "=viewport.width * let.stageWFrac",
        "stageH": "=viewport.height * let.stageHFrac",
        "stageMin": "=min(let.stageW, let.stageH)",
        "stageMax": "=max(let.stageW, let.stageH)",
        "cinemaBarW": "=max(0, (viewport.width - let.stageW) / 2)",
        "cinemaBarH": "=max(0, (viewport.height - let.stageH) / 2)",
        "cinemaBaseOn": "=let.cinemaFrameOn || let.cinemaActiveK > 0.001 || let.cinemaBarW > 0.05 || let.cinemaBarH > 0.05",
        "cinemaBarsXOn": "=let.cinemaBarW > 0.25",
        "cinemaBarsYOn": "=let.cinemaBarH > 0.25",
        "cinemaBarsOn": "=let.cinemaBarsXOn || let.cinemaBarsYOn",
        "backdropApertureH": "=let.stageH + (host.layout.window.height - viewport.height) * (1 - let.cinemaActiveK)",
        "backdropApertureY": "=viewport.height / 2 + (host.layout.window.height - viewport.height) * (1 - let.cinemaActiveK) / 2",
        "stepFps": "=params.cinema ? (params.cinemaStyle == 'detached' ? 6 : (params.cinemaStyle == 'linger' ? 15 : (params.cinemaStyle == 'classic' ? 24 : 0))) : 0",
        "sceneMotionBlur": "=params.cinema ? (params.cinemaStyle == 'detached' ? 0.75 : (params.cinemaStyle == 'linger' ? 1 : (params.cinemaStyle == 'classic' ? 0.75 : (params.cinemaStyle == 'pure' ? 0 : params.motionBlur)))) : params.motionBlur",
        "uiS": "=clamp(viewport.min / 900, 0.85, 1.4)",
        "uiPad": "=max(28, viewport.width * 0.03)",
        "uiCover": "=84 * let.uiS",
        "uiBarY": "=viewport.height - max(18, viewport.height * 0.024) - 12 * let.uiS",
        "uiRowY": "=let.uiBarY - 38 * let.uiS",
        "uiTextX": "=let.uiPad + let.uiCover + 18 * let.uiS",
        "uiRight": "=viewport.width - let.uiPad",
        "uiFg": "=mix(theme.accent, #FFFFFF, 0.94)",
        "uiInfoWidth": "=max(120, let.uiRight - 280 * let.uiS - let.uiTextX)",
        "uiZoneTop": "=let.uiRowY - 110 * let.uiS",
        "uiShown": "=!host.quickPanelVisible && (prefs.miniPlayerAutoHide == 0 || !playback.isPlaying || host.queueVisible || (host.pointerInside && ((host.pointerY ?? 0) >= let.uiZoneTop || host.popoutOpen == true)))",
        "infoW": "=min(let.stageW * 0.62, max(320, let.stageMin * 0.92))",
        "infoTop": "=let.stageH * 0.26",
        "infoTitleSize": "=max(let.stageMin * 0.042, min(let.stageMin * 0.075, let.infoW * 100 / max(1, measureText(state.infoDoc.title ?? '', 100, let.fontWeight, let.fontCJK))))",
        "infoTextSize": "=let.stageMin * 0.024 * (params.font == 'app' ? clamp(let.fontScaleApp, 0.6, 1.6) : 1)",
        "infoX0": "=(let.stageW - let.infoW) / 2",
        "infoGap": "=let.stageMin * 0.022",
        "infoArtistText": "=(state.infoDoc.artist ?? '') + ((state.infoDoc.album ?? '') != '' ? '  ' + state.infoDoc.album : '')",
        "infoArtistSize": "=let.stageMin * 0.026",
        "infoNoteSize": "=let.stageMin * 0.016",
        "infoTitleH": "=textHeight(state.infoDoc.title ?? '', let.infoTitleSize, let.infoW, let.fontWeight, let.fontCJK, 0, 2)",
        "infoArtistH": "=textHeight(let.infoArtistText, let.infoArtistSize, let.infoW, 'medium', let.fontCaption, 0, 2)",
        "infoTextH": "=textHeight(state.infoDoc.text ?? '', let.infoTextSize, let.infoW, let.fontCaptionWeight, let.fontCaption, let.infoTextSize * 0.7)",
        "infoNoteH": "=(state.infoDoc.note ?? '') != '' ? textHeight(state.infoDoc.note, let.infoNoteSize, let.infoW, 'regular', let.fontCaption) : 0",
        "infoArtistY": "=let.infoTop + let.infoTitleH + let.infoGap",
        "infoRuleY": "=let.infoArtistY + let.infoArtistH + let.infoGap",
        "infoTextY": "=let.infoRuleY + 1.5 + let.infoGap",
        "infoNoteY": "=let.infoTextY + let.infoTextH + let.infoGap",
        "infoCloseH": "=max(30, let.stageMin * 0.04)",
        "infoCloseW": "=measureText('关闭', let.stageMin * 0.018, 'medium', let.fontCaption) + 2.4 * let.infoCloseH",
        "infoCloseY": "=let.infoNoteY + let.infoNoteH + let.stageMin * 0.05 + let.infoCloseH / 2",
        "infoZ": "=clamp(state.infoZoom ?? 1, 0.75, 2.5)",
        "infoZF": "=follow(let.infoZ, {token: 'layout', duration: 0.35, bounce: 0})",
        "infoCy": "=let.stageH / 2",
        "infoRest": "=min(let.stageH * 0.8, let.uiZoneTop - let.cinemaBarH - let.stageMin * 0.04)",
        "infoMin": "=min(0, let.infoTop - let.infoCy - (let.stageH * 0.14 - let.infoCy) / let.infoZ)",
        "infoMax": "=max(let.infoMin, let.infoCloseY + let.infoCloseH / 2 - let.infoCy - (let.infoRest - let.infoCy) / let.infoZ)",
        "infoPanMax": "=max(0, (let.infoW * let.infoZ - let.stageW * 0.9) / (2 * let.infoZ))",
        "infoCloseYLocal": "=let.infoCy + let.infoZF * (let.infoCloseY - let.infoCy - let.infoCamY - let.infoSwayY)",
        "infoCurve": "={token: 'layout', duration: 0.7, bounce: 0}",
        "infoTurn": "={token: 'layout', duration: 1.1, bounce: 0}",
        "infoCamY": "=follow(clamp(state.infoScroll ?? 0, let.infoMin, let.infoMax), let.infoCurve)",
        "infoCamX": "=follow(clamp(state.infoScrollX ?? 0, -let.infoPanMax, let.infoPanMax), let.infoCurve)",
        "infoK": "=follow(host.detailVisible ? 1 : 0, let.infoTurn)",
        "infoSwayX": "=0.6 * let.camSwayX",
        "infoSwayY": "=0.6 * let.camSwayY",
        "viewX": "=mix(let.camX, let.infoCamX + let.infoSwayX, let.infoK)",
        "viewY": "=mix(let.camY, let.infoCamY + let.infoSwayY, let.infoK)",
        "viewZoom": "=mix(let.camZoom, let.infoZF * (1 + 0.006 * sin(time * motion.speed * 0.05)), let.infoK)",
        "viewRoll": "=(1 - let.infoK) * let.camRoll",
        "viewTiltX": "=(1 - let.infoK) * let.camTiltX",
        "viewTiltY": "=(1 - let.infoK) * let.camTiltY",
        "unit": "=let.stageMin * 0.00066 * state.line.k",
        "lineAge": "=clock.lyrics - state.line.t0",
        "accentAge": "=clock.lyrics - state.line.accent.start",
        "inGap": "=state.line.index >= 0 && ((lyrics.isInterlude && clock.lyrics < (lyrics.next.start ?? 100000) - 0.6) || (isNull(lyrics.next) && (clock.lyrics > (lyrics.current.end ?? 100000) + 3 || let.endCard)))",
        "stageFade": "=state.gap.on == 1 ? 1 - smoothstep(1.1, 1.9, clock.lyrics - state.gap.t0) : 1",
        "stageHidden": "=state.gap.on == 1 && clock.lyrics - state.gap.t0 > 2",
        "lyricsDone": "=state.line.index >= 0 && isNull(lyrics.next) && clock.lyrics > (lyrics.current.end ?? 100000)",
        "lyricsShown": "=host.lyricsVisible || state.lyricsDone == 1",
        "endCard": "=let.lyricsDone && (track.duration ?? 0) > 0 && clock.remaining < 12",
        "gapTurn": "=state.gap.on == 1 && clock.lyrics >= (state.gap.next ?? 100000)",
        "ownCount": "=state.line.n ?? count(state.line.items)",
        "wordIndex": "=clamp(state.line.spread == 1 ? floor(lyricProgress(state.line.index) * let.ownCount) : lyrics.wordIndex, 0, max(0, let.ownCount - 1))",
        "titleSpan": "=min(0.62, 0.055 * measureText(track.title, 100, let.fontWeight, let.fontCJK) / 100) / 2 + 0.07",
        "orbitPhase": "=time * motion.speed * 0.55 * min(1, 0.3 / let.titleSpan) + index * 2 * pi / state.gap.dots",
        "pulse": "=0.5 + 0.5 * sin(let.orbitPhase)",
        "camSway": "=params.drift * follow(params.camera, 'camDrift', let.camEase)",
        "camEase": "=0.5 * (1 - smoothstep(0.8, 2.8, params.camera)) + 0.3 * max(0, 1 - 2 * let.tempoK)",
        "wordFollow": "=let.tempoK < 0.5 ? mix(0.25, 0.6, 2 * let.tempoK) : mix(0.6, 0.85, 2 * let.tempoK - 1)",
        "wordTime": "=let.tempoK < 0.5 ? mix(1.8, 1, 2 * let.tempoK) : mix(1, 0.7, 2 * let.tempoK - 1)",
        "camHit": "=smoothstep(1.2, 3, params.camera)",
        "lineEase": "=0.5 * (1 - smoothstep(0.4, 1.9, let.lineCut))",
        "lineHit": "=smoothstep(0.6, 1.9, let.lineCut)",
        "camFree": "=clamp(1 - 0.5 * min(2.5, params.camera) + 0.35 * max(0, 1 - 2 * let.tempoK), 0, 1)",
        "camLead": "=let.tempoK < 0.5 ? mix(0.8, 0.5, 2 * let.tempoK) : mix(0.5, 0.3, 2 * let.tempoK - 1)",
        "camWordCurve": "={token: 'layout', duration: let.wordTime, bounce: 0}",
        "camLineBase": "=let.camPreT > 0 ? (state.line.camNext.curve ?? state.line.cam.curve) : state.line.cam.curve",
        "camLineCurve": "=let.camLineBase",
        "camDriftCurve": "='camDrift'",
        "camTiltCurve": "='camTilt'",
        "camHitCurve": "='camSnap'",
        "camViewX": "=let.stageW / (let.unit * state.line.cam.zoom * (1 + 0.07 * params.camera))",
        "camViewY": "=let.stageH / (let.unit * state.line.cam.zoom * (1 + 0.07 * params.camera))",
        "camFreeX": "=let.camFree * max(0, 0.42 * let.camViewX - state.word.w / 2)",
        "camFreeY": "=let.camFree * max(0, 0.38 * let.camViewY - state.word.h / 2)",
        "camLift": "=state.line.cam.lift ?? 0",
        "camCapOn": "=(state.line.cap.text ?? '') != '' && lyrics.prefs.showTranslation",
        "camCapX": "=let.camCapOn ? max(0, 0.44 * let.camViewX - (state.line.cap.w ?? 0) / 2) : 100000",
        "camCapLo": "=let.camCapOn ? min(0, (state.line.cap.y ?? 0) + (state.line.cap.h ?? 0) / 2 - let.camLift - 0.42 * let.camViewY) : -100000",
        "camCapHi": "=let.camCapOn ? max(0, (state.line.cap.y ?? 0) - (state.line.cap.h ?? 0) / 2 - let.camLift + 0.42 * let.camViewY) : 100000",
        "camNudge": "=0.12 * min(1.5, params.camera)",
        "camFollowGain": "=let.wordFollow + (1 - let.wordFollow) * smoothstep(1.6, 3, params.camera)",
        "camKeepX": "=max(0, 0.46 * let.camViewX - state.word.w / 2)",
        "camKeepY": "=max(0, 0.44 * let.camViewY - state.word.h / 2)",
        "camFollowX": "=clamp(clamp(let.camFollowGain * (let.camFocusX - (1 - let.camNudge) * clamp(let.camFocusX, -let.camFreeX, let.camFreeX)), let.camFocusX - let.camKeepX, let.camFocusX + let.camKeepX), -let.camCapX, let.camCapX)",
        "camFollowY": "=clamp(clamp(let.camFollowGain * (let.camFocusY - (1 - let.camNudge) * clamp(let.camFocusY, -let.camFreeY, let.camFreeY)), let.camFocusY - let.camKeepY, let.camFocusY + let.camKeepY), let.camCapLo, let.camCapHi)",
        "camWordA": "=state.line.items[let.wordIndex] ?? state.word",
        "camWordB": "=state.line.items[min(let.wordIndex + 1, max(0, let.ownCount - 1))] ?? state.word",
        "camWordGap": "=max(0.001, (let.camWordB.start ?? clock.lyrics) - (let.camWordA.start ?? clock.lyrics))",
        "camLeadUse": "=min(let.camLead, 0.5 * let.camWordGap)",
        "camLeadEnd": "=(let.camWordB.start ?? clock.lyrics) - 0.25 * let.camLeadUse",
        "camLeadTLin": "=clamp((clock.lyrics - (let.camLeadEnd - let.camLeadUse)) / max(0.001, let.camLeadUse), 0, 1)",
        "camLeadT": "=mix(smoothstep(let.camLeadEnd - let.camLeadUse, let.camLeadEnd, clock.lyrics), 1 - pow(1 - let.camLeadTLin, 2), 0.85 * let.camHit)",
        "camFocusX": "=mix(let.camWordA.x, let.camWordB.x, let.camLeadT)",
        "camFocusY": "=mix(let.camWordA.y, let.camWordB.y, let.camLeadT) - let.camLift",
        "camNextAt": "=state.line.camNext.at ?? 100000",
        "camNextLead": "=let.camNextAt - 0.25 * let.camLead",
        "camPreTLin": "=clamp((clock.lyrics - (let.camNextLead - let.camLead)) / max(0.001, let.camLead), 0, 1)",
        "camPreT": "=let.lyricsShown ? mix(smoothstep(let.camNextLead - let.camLead, let.camNextLead, clock.lyrics), 1 - pow(1 - let.camPreTLin, 2), 0.85 * let.lineHit) : 0",
        "titleGo": "=!let.endCard && (host.lyricsVisible || host.queueVisible || let.lyricsDone) && lyrics.available && lyrics.lineCount > 0 && (state.line.index >= 0 || clock.lyrics >= (lyrics.lines[0].start ?? 0) - 1.2) ? 1 : 0",
        "titleSize": "=min(let.stageMin * 0.13 * let.size, let.stageW * 0.8 * 100 / max(1, measureText(track.title, 100, let.fontWeight, let.fontCJK)))",
        "titleH": "=textHeight(track.title, let.titleSize, 0, let.fontWeight, let.fontCJK, 0, 1)",
        "titleBox": "=max(let.titleH, let.titleSize * 1.24)",
        "titleArtistH": "=textHeight(track.artist ?? '', let.stageMin * 0.026, 0, 'medium', let.fontCJK, 0, 1)",
        "titleGap": "=let.stageMin * 0.038",
        "titleSpecH": "=let.stageMin * 0.075",
        "titleInstr": "=!lyrics.available || lyrics.lineCount == 0",
        "titleGroupH": "=let.titleBox + 2 * let.titleGap + 1.5 + let.titleArtistH + (let.titleInstr ? 1.2 * let.titleGap + let.titleSpecH : 0)",
        "titleY": "=let.stageH * 0.5 - let.titleGroupH / 2 + let.titleBox / 2",
        "titleRuleY": "=let.titleY + let.titleBox / 2 + let.titleGap",
        "titleArtistY": "=let.titleRuleY + 1.5 + let.titleGap + let.titleArtistH / 2",
        "titleSpecY": "=let.titleArtistY + let.titleArtistH / 2 + 1.2 * let.titleGap + let.titleSpecH / 2",
        "capsuleScale": "=min(1.15, let.stageMin / 500)",
        "capsuleRowW": "=(9 * 6 + 8 * 4) * let.capsuleScale + 4",
        "gapBars": "=state.gap.bars ?? 9",
        "gapBarsRowW": "=(let.gapBars * 6 + (let.gapBars - 1) * 4) * let.capsuleScale + 4",
        "gapBarsH": "=let.stageMin * (0.07 + 0.05 * (let.gapBars - 9) / 6)",
        "titleOut": "=follow(let.titleGo, 'titleExit')",
        "queueOut": "=follow(host.queueVisible ? 1 : 0, 'queueFade')",
        "titlePan": "=let.stageH * 0.75 * let.titleOut",
        "introPan": "=let.stageH * 0.75 * (1 - let.titleOut)",
        "camLineXRaw": "=mix(state.line.k * state.line.cam.x, (state.line.camNext.k ?? state.line.k) * (state.line.camNext.x ?? state.line.cam.x), let.camPreT)",
        "camLineYRaw": "=mix(state.line.k * (state.line.cam.ay ?? state.line.cam.y), (state.line.camNext.k ?? state.line.k) * (state.line.camNext.y ?? state.line.cam.ay ?? state.line.cam.y), let.camPreT)",
        "camLineZoom": "=mix(state.line.cam.zoom, state.line.camNext.zoom ?? state.line.cam.zoom, let.camPreT)",
        "camScrollXRaw": "=mix(state.line.cam.scrollX, (state.line.camNext.scrollX ?? state.line.cam.scrollX), let.camPreT)",
        "camScrollYRaw": "=mix(state.line.cam.scrollY, (state.line.camNext.scrollY ?? state.line.cam.scrollY), let.camPreT)",
        "camWordX": "=let.stageMin * 0.00066 * follow(state.line.k * let.camFollowX, let.camWordCurve, let.camEase)",
        "camWordY": "=let.stageMin * 0.00066 * follow(state.line.k * let.camFollowY, let.camWordCurve, let.camEase)",
        "camSwayX": "=(sin(time * motion.speed * 0.19) * 0.008 + sin(time * motion.speed * 0.071 + 2.1) * 0.006) * let.stageW * let.camSway",
        "camSwayY": "=(sin(time * motion.speed * 0.23 + 1.3) * 0.01 + sin(time * motion.speed * 0.083 + 0.4) * 0.006) * let.stageH * let.camSway",
        "camLineFX": "=let.stageMin * 0.00066 * follow(let.camLineXRaw, let.camLineCurve, let.lineEase)",
        "camLineFY": "=let.stageMin * 0.00066 * follow(let.camLineYRaw, let.camLineCurve, let.lineEase)",
        "grabCurve": "={token: 'layout', duration: state.grab.on == 1 ? 0.55 : params.grabReturn, bounce: 0}",
        "grabEase": "=state.grab.on == 1 ? 0.12 : 0.3",
        "grabX": "=follow(3 * params.grab * (state.grab.x ?? 0), let.grabCurve, let.grabEase)",
        "grabY": "=follow(3 * params.grab * (state.grab.y ?? 0), let.grabCurve, let.grabEase)",
        "grabPanX": "=-0.16 * let.stageMin * let.grabX",
        "grabPanY": "=-0.16 * let.stageMin * let.grabY",
        "holdMid": "=let.wordIndex < let.ownCount - 1",
        "holdNextAt": "=let.holdMid ? (let.camWordB.start ?? 100000) : let.camNextAt",
        "holdLead": "=1.25 * (let.holdMid ? let.camLeadUse : let.camLead)",
        "holdAge": "=clock.lyrics - (let.camWordA.end ?? 100000)",
        "holdLeft": "=let.holdNextAt - clock.lyrics",
        "holdOn": "=follow(state.gap.on != 1 && state.line.index >= 0 ? smoothstep(0.25, 1.6, let.holdAge) * smoothstep(let.holdLead, let.holdLead + 0.9, let.holdLeft) : 0, {token: 'layout', duration: 1.2, bounce: 0})",
        "holdK": "=let.holdOn * params.holdFloat * min(1, params.camera)",
        "holdX": "=let.stageMin * let.holdK * (sin(time * motion.speed * 0.47 + 0.9) * 0.012 + sin(time * motion.speed * 0.21 + 2.6) * 0.008)",
        "holdY": "=let.stageMin * let.holdK * (sin(time * motion.speed * 0.83 + 0.3) * 0.007 + sin(time * motion.speed * 0.31 + 1.4) * 0.009)",
        "holdZoom": "=let.holdK * (0.014 * sin(time * motion.speed * 0.83 + 1.9) + 0.006 * sin(time * motion.speed * 0.37))",
        "holdRoll": "=let.holdK * sin(time * motion.speed * 0.39 + 0.5) * 0.5 * params.roll",
        "holdTiltX": "=let.holdK * sin(time * motion.speed * 0.57 + 2.2) * 0.9 * params.tilt",
        "holdTiltY": "=let.holdK * sin(time * motion.speed * 0.43 + 1.1) * 1.2 * params.tilt",
        "camX": "=let.camLineFX + let.camWordX + let.camSwayX + let.holdX + let.grabPanX",
        "camY": "=let.camLineFY + let.camWordY + let.camSwayY + let.holdY - let.introPan + let.grabPanY",
        "gapBreath": "=follow(state.gap.on == 1 && !host.detailVisible ? min(1.5, params.camera) * params.breath : 0, 'camDrift', let.camEase)",
        "gapBreathX": "=let.stageMin * let.gapBreath * (sin(time * motion.speed * 0.17 + 0.6) * 0.022 + sin(time * motion.speed * 0.067 + 2.3) * 0.014)",
        "gapBreathY": "=let.stageMin * let.gapBreath * (sin(time * motion.speed * 0.13 + 1.9) * 0.016 + sin(time * motion.speed * 0.053 + 0.2) * 0.012)",
        "gapBreathZoom": "=1 + let.gapBreath * (0.03 * sin(time * motion.speed * 0.11 + 0.8) + 0.012 * sin(time * motion.speed * 0.047))",
        "gapBreathRoll": "=let.gapBreath * (sin(time * motion.speed * 0.09 + 1.1) * 0.9 + sin(time * motion.speed * 0.041) * 0.5)",
        "camLineZoomK": "=let.camLineZoom > 1 ? 1 + (let.camLineZoom - 1) * params.zoomMove : let.camLineZoom",
        "camZoomCurve": "=let.camLineBase == 'camLineLong' ? 'camLineSlow' : let.camLineCurve",
        "camZoom": "=follow(let.camLineZoomK, let.camLineCurve, let.lineEase) * follow(1 + (random(state.line.index * 2.3 + 0.1) - 0.5) * 0.1 * params.zoomMove + 0.045 * params.zoomPush * clamp(let.lineAge / state.line.dur, 0, 1.2), let.camZoomCurve, let.lineEase) + follow(state.line.accent.on == 1 && let.accentAge >= 0 && let.accentAge < state.line.accent.dur ? 0.022 * let.accentPush : 0, let.camHitCurve, let.lineEase) + 0.015 * let.camSway * sin(time * motion.speed * 0.17) + let.holdZoom",
        "camRoll": "=follow((random(state.line.index * 1.9 + 0.5) - 0.5) * 3.2 * params.camera * params.roll, let.camDriftCurve, let.lineEase) + follow(mix(state.line.cam.roll ?? 0, state.line.camNext.roll ?? (state.line.cam.roll ?? 0), let.camPreT) * min(1.5, params.camera) * params.roll, let.camTiltCurve, let.lineEase) + sin(time * motion.speed * 0.11) * 0.6 * let.camSway * params.roll + follow(mix(state.line.cam.spin ?? 0, state.line.camNext.spin ?? (state.line.cam.spin ?? 0), let.camPreT), {token: 'layout', duration: params.spinTime, bounce: 0}, 0.25) + let.holdRoll",
        "camTiltX": "=follow((random(state.line.index * 2.7 + 0.8) - 0.5) * 5 * params.camera * params.tilt, let.camDriftCurve, let.lineEase) + sin(time * motion.speed * 0.083 + 0.7) * 1.6 * let.camSway * params.tilt + let.holdTiltX + 10 * params.grabTilt * let.grabY",
        "camTiltY": "=follow((random(state.line.index * 3.1 + 0.6) - 0.5) * 9 * params.camera * params.tilt, let.camDriftCurve, let.lineEase) + sin(time * motion.speed * 0.061) * 2.4 * let.camSway * params.tilt + let.holdTiltY - 14 * params.grabTilt * let.grabX",
        "scrollX": "=let.stageMin * 0.00066 * follow(host.detailVisible ? (state.infoBg.x ?? let.camScrollXRaw) : let.camScrollXRaw, let.camLineCurve) + let.grabPanX",
        "scrollY": "=let.stageMin * 0.00066 * follow(host.detailVisible ? (state.infoBg.y ?? let.camScrollYRaw) : let.camScrollYRaw, let.camLineCurve) + let.grabPanY + 0.12 * let.infoCamY",
        "bgScrollY": "=let.scrollY - 0.4 * let.introPan",
        "bgZoom": "=1 + (follow(host.detailVisible ? (state.infoBg.zoom ?? 1) : (let.lyricsShown ? let.camLineZoom : 1), let.camLineCurve) - 1) * 0.3",
        "bgZoneColors": "=slice(theme.artSwatches, 0, params.bgColors)",
        "bgZoneSize": "=let.stageMax * params.bgZoneSize",
        "scrollSpeedX": "=let.stageMin * 0.00066 * followVelocity(let.camScrollXRaw, let.camLineCurve)",
        "scrollSpeedY": "=let.stageMin * 0.00066 * followVelocity(let.camScrollYRaw, let.camLineCurve)",
        "slotUnit": "=let.stageMin * 0.00066 * props.line.k",
        "slotLive": "=props.line.index == state.line.index",
        "slotNext": "=props.line.index == state.line.index + 1 && props.line.track == state.line.track",
        "slotHere": "=let.slotLive || let.slotNext",
        "slotStay": "=let.slotHere || (props.line.index == (state.line.partner ?? -1) && props.line.track == state.line.track)",
        "slotOut": "=max(0.2, (let.slotLive ? (state.line.upcoming.out ?? state.line.out) : state.line.out) * let.leaveTime)",
        "slotEarly": "=let.slotLive && !isNull(state.line.upcoming) && (state.line.upcoming.partner ?? -1) != props.line.index",
        "slotLeaveAt": "=let.slotLive ? (let.slotEarly ? (state.line.camNext.at ?? 100000) - params.leaveLead : 100000) : (state.line.leaveAt ?? state.line.t0) - (props.line.index == state.line.index - 1 && (state.line.early ?? 0) == 1 ? params.leaveLead : 0)",
        "slotLeave": "=clamp((clock.lyrics - let.slotLeaveAt) / let.slotOut, 0, 1)",
        "slotLeaveEase": "=0.5 * let.slotLeave + 0.5 * easeInOut(let.slotLeave)",
        "slotGo": "=let.slotStay ? let.slotLive && let.slotLeave > 0 : true",
        "slotResting": "=state.gap.t0 <= clock.lyrics && (props.line.t0 <= state.gap.t0 || (state.gap.on == 1 && props.line.index <= state.line.index && props.line.track == state.line.track))",
        "slotShown": "=let.slotStay ?!(let.slotResting && clock.lyrics - state.gap.t0 > props.line.fade + 0.5) : clock.lyrics - (state.line.leaveAt ?? state.line.t0) < let.slotOut + params.leaveLead && state.line.t0 - clock.lyrics < let.slotOut + params.leaveLead &&!(props.line.t0 <= state.gap.t0 && state.gap.t0 <= state.line.t0 && clock.lyrics - state.gap.t0 > props.line.fade + 0.5)",
        "slotFade": "=let.slotGo ? 1 - easeIn(let.slotLeave) : 1",
        "slotLeaveDir": "=props.line.index == state.line.index - 1 && (state.line.leave.on ?? 0) == 1",
        "slotDirX": "=let.slotLive ? (state.line.upcoming.leave.x ?? 0) : (let.slotLeaveDir ? state.line.leave.x : (abs(props.line.cam.x - state.line.cam.x) < abs(props.line.cam.y - state.line.cam.y) ? 0 : (props.line.cam.x >= state.line.cam.x ? 1 : -1)))",
        "slotDirY": "=let.slotLive ? (state.line.upcoming.leave.y ?? 0) : (let.slotLeaveDir ? state.line.leave.y : (abs(props.line.cam.y - state.line.cam.y) <= abs(props.line.cam.x - state.line.cam.x) ? 0 : (props.line.cam.y >= state.line.cam.y ? 1 : -1)))",
        "slotDX": "=let.slotGo ? let.slotDirX * params.leaveDist * let.stageW * let.slotLeaveEase : 0",
        "slotDY": "=let.slotGo ? let.slotDirY * params.leaveDist * let.stageH * let.slotLeaveEase : 0",
        "dLine": "=(props.line.index ?? -9) >= 0 && !let.slotNext",
        "dX": "=let.stageW / 2 + let.slotUnit * props.line.cam.x + let.slotDX",
        "dY": "=let.stageH / 2 + let.slotUnit * props.line.cam.y + let.slotDY",
        "dHeroX": "=let.dX + let.slotUnit * (props.line.heroBox.x ?? 0)",
        "dHeroY": "=let.dY + let.slotUnit * (props.line.heroBox.y ?? 0)",
        "dHeroSpan": "=max(props.line.heroBox.w ?? 0, props.line.heroBox.h ?? 0)",
        "dAge": "=clock.lyrics - props.line.t0",
        "dAccentAge": "=clock.lyrics - (props.line.accent.start ?? -100000)",
        "dShow": "=let.slotShown ? let.slotFade : 0",
        "dFade": "=let.dShow * (let.slotResting ? 1 - smoothstep(0, 0.6, clock.lyrics - state.gap.t0) : 1)",
        "dDraw": "=easeInOut(clamp(let.dAge / max(0.8, props.line.dur * 0.7), 0, 1))",
        "dEchoAge": "=let.dAccentAge - 0.05 - 1.3 * random(index * 5.3 + props.line.index * 0.77)",
        "dEchoAngle": "=(index / 10 + 0.05 * random(index * 7.3 + props.line.index * 2.1) + random(props.line.index * 3.3 + 0.4)) * 2 * pi",
        "dDiskSpan": "=clamp(0.45 + 0.3 * (props.line.accent.dur ?? 1), 0.6, 1.1)",
        "dDiskT": "=clamp(let.dAccentAge / let.dDiskSpan, 0, 1)",
        "dDiskGrow": "=let.slotUnit * (let.dHeroSpan / 2 + 20) * 3.6 * (0.55 * let.dDiskT + 0.45 * (1 - pow(1 - let.dDiskT, 3)))",
        "fBaseX": "=let.stageW / 2 + let.slotUnit * props.line.cam.x",
        "fBaseY": "=let.stageH / 2 + let.slotUnit * props.line.cam.y",
        "fGone": "=let.slotGo ? easeInOut(clamp((let.slotLeave - 0.55) / 0.45, 0, 1)) : 0",
        "fLead": "=random(props.line.index * 2.2 + index * 6.4) < 0.2 ? 0 : 1 + 0.6 * random(props.line.index * 7.3 + index * 1.1)",
        "fGrow": "=easeInOut(clamp((let.dAge + let.fLead - 0.12 * index) / 2, 0, 1))",
        "fWidth": "=let.stageMin * (0.004 + 0.01 * random(props.line.index * 9.7 + index * 4.9)) * (0.7 + 1.5 * let.fSize)",
        "fShow": "=(let.slotShown ? 1 : 0) * (let.slotResting ? 1 - smoothstep(0, 0.6, clock.lyrics - state.gap.t0) : 1)",
        "fKind": "=random(props.line.index * 3.3 + index * 7.1)",
        "fRSize": "=random(props.line.index * 6.7 + index * 2.1)",
        "fRDepth": "=random(props.line.index * 5.9 + index * 3.7)",
        "fRReach": "=random(props.line.index * 1.7 + index * 3.1 + 0.4)",
        "fRAngle": "=random(props.line.index * 8.3 + index * 2.9 + 0.2)",
        "fRole": "=index + floor(4 * random(props.line.index * 4.4 + 0.15)) - 4 * floor((index + floor(4 * random(props.line.index * 4.4 + 0.15))) / 4)",
        "fDepth": "=let.fRole == 0 ? -0.55 + 0.2 * let.fRDepth : (let.fRole == 1 ? 0.1 * let.fRDepth - 0.05 : (let.fRole == 2 ? 1.1 + 1.1 * let.fRDepth : 0.25 + 2.3 * pow(let.fRDepth, 1.4)))",
        "fCamDepth": "=let.fDepth * 0.2",
        "fFollow": "=1 / (1 + let.fCamDepth)",
        "fSize": "=let.fRole == 0 ? 0.17 + 0.13 * pow(let.fRSize, 2) : (let.fRole == 1 ? 0.09 + 0.05 * let.fRSize : (let.fRole == 2 ? 0.1 + 0.05 * let.fRSize : (0.06 + 0.06 * pow(let.fRSize, 1.6)) / (1 + 0.25 * let.fDepth)))",
        "fSide": "=let.stageMin * let.fSize",
        "fAngle": "=((let.fRole == 2 ? 1.2 : let.fRole) + 0.5 * (let.fRAngle - 0.5)) / 3.5 * 2 * pi + random(props.line.index * 3.3 + 0.4) * 2 * pi",
        "fReach": "=let.fRole == 0 ? 0.8 + 0.3 * let.fRReach : 0.36 + 0.5 * let.fRReach",
        "fX": "=let.stageW / 2 + (let.fBaseX - let.stageW / 2) * let.fFollow + cos(let.fAngle) * max(let.slotUnit * (props.line.size[0] ?? 0) / 2 + let.fSide * 0.35, let.stageW * 0.5 * let.fReach) + let.stageMin * 0.012 * sin(time * motion.speed * (0.2 + 0.25 * let.fRAngle) + 6.3 * let.fRReach)",
        "fY": "=let.stageH / 2 + (let.fBaseY - let.stageH / 2) * let.fFollow + sin(let.fAngle) * max(let.slotUnit * (props.line.size[1] ?? 0) / 2 + let.fSide * 0.35, let.stageH * 0.5 * let.fReach) + let.stageMin * 0.016 * cos(time * motion.speed * (0.17 + 0.2 * let.fRSize) + 6.3 * let.fRAngle)",
        "fTone": "=let.fDepth < 0 ? 0.66 : clamp(0.6 - 0.09 * let.fDepth, 0.38, 0.6)",
        "fChroma": "=let.fDepth < 0 ? 1.5 : clamp(1.4 - 0.25 * let.fDepth, 0.8, 1.4)",
        "fGiantOn": "=random(props.line.index * 2.71 + 0.3) < 0.12",
        "fGiantKind": "=random(props.line.index * 4.33 + 0.7)",
        "fGiantSide": "=let.stageMin * (1.1 + 0.5 * random(props.line.index * 7.7 + 0.2))",
        "fGiantAngle": "=random(props.line.index * 6.1 + 0.9) * 2 * pi",
        "fGiantDepth": "=0.07 + 0.1 * random(props.line.index * 3.9 + 0.5)",
        "fGiantFollow": "=1 / (1 + let.fGiantDepth)",
        "fGiantGrow": "=easeInOut(clamp((let.dAge + (random(props.line.index * 3.1 + 0.2) < 0.25 ? 0 : 1.6)) / 3, 0, 1))",
        "fGiantReach": "=1 + 0.015 * sin(time * motion.speed * 0.23 + 6.3 * random(props.line.index * 1.1 + 0.6))",
        "fGiantX": "=let.stageW / 2 + (let.fBaseX - let.stageW / 2) * let.fGiantFollow + cos(let.fGiantAngle) * (let.stageW / 2 + let.fGiantSide * 0.24) * let.fGiantReach",
        "fGiantY": "=let.stageH / 2 + (let.fBaseY - let.stageH / 2) * let.fGiantFollow + sin(let.fGiantAngle) * (let.stageH / 2 + let.fGiantSide * 0.24) * let.fGiantReach",
        "capSince": "=clock.lyrics - (props.line.cap.start ?? 0) + 0.1",
        "capIn": "=easeOut(clamp(let.capSince / 0.9, 0, 1))",
        "gSince": "=clock.lyrics - item.start - glyph.index * (item.k == 1 ? (item.end - item.start) / glyph.count : min(0.035, (item.end - item.start) / glyph.count))",
        "gEntry": "=clamp((item.k == 1 ? (item.end - item.start) / glyph.count : item.end - item.start) * 1.2, props.line.entry.min, max(props.line.entry.min, props.line.entry.time))",
        "gIn": "=springTo(let.gSince + 0.25, let.gEntry, (item.eb ?? props.line.entry.bounce) * (item.k == 1 ? 0.35 : 1))",
        "gSharp": "=item.role > 0 && random((item.ln ?? props.line.index) * 3.71 + (item.q ?? index) * 0.53 + 0.17) < (item.role == 2 ? 0.4 : 0.2)",
        "gOwn": "=(item.ln ?? props.line.index) == props.line.index",
        "gShown": "=let.gOwn ? (let.slotHere || props.line.index != (state.line.partner ?? -1)) : !let.slotNext",
        "bkG": "=(props.group ?? 0) == 0 ? (props.line.backs[0] ?? {}) : (props.line.backs[1] ?? {})",
        "bkT1": "=smoothstep((let.bkG.p1b ?? 1) - ((let.bkG.p1b ?? 1) - (let.bkG.p1a ?? 0)) * params.backGlide, let.bkG.p1b ?? 1, clock.lyrics)",
        "bkT2": "=smoothstep((let.bkG.p2b ?? 1) - ((let.bkG.p2b ?? 1) - (let.bkG.p2a ?? 0)) * params.backGlide, let.bkG.p2b ?? 1, clock.lyrics)",
        "bkT3": "=smoothstep((let.bkG.p3b ?? 1) - ((let.bkG.p3b ?? 1) - (let.bkG.p3a ?? 0)) * params.backGlide, let.bkG.p3b ?? 1, clock.lyrics)",
        "bkSlideX": "=(let.bkG.p1x ?? 0) * let.bkT1 + (let.bkG.p2x ?? 0) * let.bkT2 + (let.bkG.p3x ?? 0) * let.bkT3",
        "bkSlideY": "=(let.bkG.p1y ?? 0) * let.bkT1 + (let.bkG.p2y ?? 0) * let.bkT2 + (let.bkG.p3y ?? 0) * let.bkT3",
        "bkDepth": "=isNull(let.bkG.z) ? 0 : params.backDepth",
        "bkOut": "=let.slotGo ? easeInOut(clamp(let.slotLeave / params.backLeave, 0, 1)) : 0",
        "bkPull": "=let.bkDepth / (1 + let.bkDepth)",
        "bkParX": "=-let.bkPull * let.slotUnit * (let.bkG.cx ?? props.line.cam.x)",
        "bkParY": "=-let.bkPull * let.slotUnit * (let.bkG.cy ?? props.line.cam.ay ?? props.line.cam.y)",
        "gTintA": "=item.role == 2 ? withLightness(saturate(theme.accent, 1.25), 0.88) : mix(theme.accent, #FFFFFF, item.role == 1 ? 0.76 : 0.93)",
        "gTintH": "=item.role == 2 ? withLightness(saturate(theme.lyricHarmony, 1.25), 0.86) : mix(theme.lyricHarmony, #FFFFFF, item.role == 1 ? 0.62 : 0.8)",
        "gBack": "=mix(mix(theme.accent, #FFFFFF, 0.62), mix(theme.lyricHarmony, #FFFFFF, 0.62), item.c ?? 0)",
        "gColor": "=(item.b ?? 0) == 1 ? withLightness(let.gBack, lightness(let.gBack) * 0.72) : ((item.c ?? 0) <= 0 ? let.gTintA : ((item.c ?? 0) >= 1 ? let.gTintH : mix(let.gTintA, let.gTintH, item.c)))",
        "handoffP": "=(clock.lyrics - (props.line.handoff.at ?? -100)) / ((props.line.handoff.span ?? 1) / 0.36) + 0.7",
        "gTravel": "=(item.k == 1 ? 0.16 : 0.28) * (item.m == 4 ? 1.8 : (item.m == 1 ? 0.25 : (item.m == 3 ? 1.1 : 1))) * glyph.fontSize",
        "gRest": "=let.slotResting ? smoothstep(0, props.line.fade, clock.lyrics - state.gap.t0 - glyph.index * 0.03 * props.line.fade) : 0",
        "gAccent": "=item.ak ?? (let.gOwn ? props.line.accent.kind : -1)",
        "gAccentAge": "=clock.lyrics - (item.as ?? props.line.accent.start ?? -100000)",
        "gAccentDur": "=item.ad ?? props.line.accent.dur ?? 1",
        "glitch": "=let.gAccent == 3 && item.role == 2 && clock.lyrics >= item.start && clock.lyrics < item.end + 0.25",
        "glitchBurst": "=random(floor(clock.lyrics * 12) * 1.37 + props.line.index * 0.53) < 0.3"
    },
    "scenes": {
        "fullscreen": {
            "motion": {
                "tokens": {
                    "camSnap": {
                        "token": "layout",
                        "duration": 0.9,
                        "bounce": 0
                    },
                    "camLine": {
                        "token": "layout",
                        "duration": 1.3,
                        "bounce": 0
                    },
                    "camLineSlow": {
                        "token": "layout",
                        "duration": 1.8,
                        "bounce": 0
                    },
                    "camLineLong": {
                        "token": "layout",
                        "duration": 2.4,
                        "bounce": 0
                    },
                    "camWord": {
                        "token": "layout",
                        "duration": 1,
                        "bounce": 0
                    },
                    "camDrift": {
                        "token": "layout",
                        "duration": 3,
                        "bounce": 0
                    },
                    "camTilt": {
                        "token": "layout",
                        "duration": 2.6,
                        "bounce": 0
                    },
                    "titleExit": {
                        "token": "layout",
                        "duration": 1.7,
                        "bounce": 0
                    },
                    "queueFade": {
                        "token": "control",
                        "duration": 0.45,
                        "bounce": 0
                    },
                    "cinemaFrame": {
                        "token": "layout",
                        "duration": 0.55,
                        "bounce": 0
                    }
                }
            },
            "state": {
                "line": {
                    "index": -2,
                    "k": 1,
                    "t0": 0,
                    "dur": 4,
                    "out": 0.45,
                    "items": [],
                    "font": {},
                    "heroBox": {},
                    "accent": {
                        "kind": -1
                    },
                    "comet": {},
                    "ghost": {},
                    "cam": {
                        "x": 0,
                        "y": 0,
                        "ay": 0,
                        "lift": 0,
                        "zoom": 1,
                        "curve": "camLine",
                        "scrollX": 0,
                        "scrollY": 0
                    }
                },
                "slots": [],
                "word": {
                    "x": 0,
                    "y": 0,
                    "w": 0,
                    "h": 0
                },
                "gap": {
                    "on": 0,
                    "t0": -100000,
                    "count": 0,
                    "kind": 0,
                    "dots": 3
                },
                "stageHidden": 0,
                "lyricsDone": 0,
                "infoScroll": 0,
                "infoBg": {},
                "infoDoc": {},
                "infoCloseHover": 0,
                "infoScrollX": 0,
                "infoZoom": 1,
                "grab": {
                    "on": 0,
                    "x": 0,
                    "y": 0
                }
            },
            "root": {
                "type": "layer",
                "enter": {
                    "type": "fade",
                    "token": "backgroundTransition"
                },
                "controls": [
                    "fullscreen",
                    "lyricsToggle",
                    "quickPanel",
                    "playPause",
                    "previous",
                    "next",
                    "queue"
                ],
                "children": [
                    {
                        "type": "use",
                        "name": "cinemaBase"
                    },
                    {
                        "type": "use",
                        "name": "backdrop"
                    },
                    {
                        "type": "use",
                        "name": "latch"
                    },
                    {
                        "type": "use",
                        "name": "accents"
                    },
                    {
                        "type": "use",
                        "name": "lyrics"
                    },
                    {
                        "type": "use",
                        "name": "titleCard"
                    },
                    {
                        "type": "use",
                        "name": "pause"
                    },
                    {
                        "type": "use",
                        "name": "cinemaBars"
                    },
                    {
                        "type": "use",
                        "name": "grab"
                    },
                    {
                        "type": "use",
                        "name": "infoCatch"
                    },
                    {
                        "type": "use",
                        "name": "controls"
                    }
                ]
            }
        },
        "window": {
            "motion": {
                "tokens": {
                    "camSnap": {
                        "token": "layout",
                        "duration": 0.9,
                        "bounce": 0
                    },
                    "camLine": {
                        "token": "layout",
                        "duration": 1.3,
                        "bounce": 0
                    },
                    "camLineSlow": {
                        "token": "layout",
                        "duration": 1.8,
                        "bounce": 0
                    },
                    "camLineLong": {
                        "token": "layout",
                        "duration": 2.4,
                        "bounce": 0
                    },
                    "camWord": {
                        "token": "layout",
                        "duration": 1,
                        "bounce": 0
                    },
                    "camDrift": {
                        "token": "layout",
                        "duration": 3,
                        "bounce": 0
                    },
                    "camTilt": {
                        "token": "layout",
                        "duration": 2.6,
                        "bounce": 0
                    },
                    "titleExit": {
                        "token": "layout",
                        "duration": 1.7,
                        "bounce": 0
                    },
                    "queueFade": {
                        "token": "control",
                        "duration": 0.45,
                        "bounce": 0
                    },
                    "cinemaFrame": {
                        "token": "layout",
                        "duration": 0.55,
                        "bounce": 0
                    }
                }
            },
            "state": {
                "line": {
                    "index": -2,
                    "k": 1,
                    "t0": 0,
                    "dur": 4,
                    "out": 0.45,
                    "items": [],
                    "font": {},
                    "heroBox": {},
                    "accent": {
                        "kind": -1
                    },
                    "comet": {},
                    "ghost": {},
                    "cam": {
                        "x": 0,
                        "y": 0,
                        "ay": 0,
                        "lift": 0,
                        "zoom": 1,
                        "curve": "camLine",
                        "scrollX": 0,
                        "scrollY": 0
                    }
                },
                "slots": [],
                "word": {
                    "x": 0,
                    "y": 0,
                    "w": 0,
                    "h": 0
                },
                "gap": {
                    "on": 0,
                    "t0": -100000,
                    "count": 0,
                    "kind": 0,
                    "dots": 3
                },
                "stageHidden": 0,
                "lyricsDone": 0,
                "infoScroll": 0,
                "infoBg": {},
                "infoDoc": {},
                "infoCloseHover": 0,
                "infoScrollX": 0,
                "infoZoom": 1,
                "grab": {
                    "on": 0,
                    "x": 0,
                    "y": 0
                }
            },
            "root": {
                "type": "layer",
                "enter": {
                    "type": "fade",
                    "token": "backgroundTransition"
                },
                "children": [
                    {
                        "type": "use",
                        "name": "cinemaBase"
                    },
                    {
                        "type": "use",
                        "name": "backdrop"
                    },
                    {
                        "type": "use",
                        "name": "latch"
                    },
                    {
                        "type": "use",
                        "name": "accents"
                    },
                    {
                        "type": "use",
                        "name": "lyrics"
                    },
                    {
                        "type": "use",
                        "name": "titleCard"
                    },
                    {
                        "type": "use",
                        "name": "pause"
                    },
                    {
                        "type": "use",
                        "name": "cinemaBars"
                    },
                    {
                        "type": "use",
                        "name": "grab"
                    },
                    {
                        "type": "use",
                        "name": "infoCatch"
                    }
                ]
            }
        }
    }
};
