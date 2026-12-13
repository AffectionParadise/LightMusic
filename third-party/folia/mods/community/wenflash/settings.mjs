/**
 * 文闪设置表：从 Zilux2 的「文闪设置」面板（web/src/ui/wenflashSettingsPanel.ts）逐项移植。
 * key、取值、范围、步进、默认值都与 Zilux2 的 WenflashSettings 一致；
 * 「歌词显示」这一项对应 Zilux2 的 splitLyrics + mixedLyrics 两个字段，接入层会折算。
 * 本文件由 .tmp-wf/gen-settings.mjs 生成，改参数请同步改生成脚本。
 */
export const SETTINGS = [
    {
        "key": "layout",
        "type": "select",
        "label": {
            "zh-CN": "歌词显示"
        },
        "group": {
            "zh-CN": "文字入场"
        },
        "options": [
            {
                "value": "whole",
                "label": {
                    "zh-CN": "整句"
                }
            },
            {
                "value": "split",
                "label": {
                    "zh-CN": "拆分短句"
                }
            },
            {
                "value": "mixed",
                "label": {
                    "zh-CN": "混合"
                }
            }
        ],
        "defaultValue": "mixed"
    },
    {
        "key": "entryStyle",
        "type": "select",
        "label": {
            "zh-CN": "入场动作"
        },
        "group": {
            "zh-CN": "文字入场"
        },
        "options": [
            {
                "value": "wenflash",
                "label": {
                    "zh-CN": "只用缩放"
                }
            },
            {
                "value": "overlap",
                "label": {
                    "zh-CN": "重合逐字"
                }
            },
            {
                "value": "both",
                "label": {
                    "zh-CN": "叠加两者"
                }
            }
        ],
        "defaultValue": "both"
    },
    {
        "key": "order",
        "type": "select",
        "label": {
            "zh-CN": "出现顺序"
        },
        "group": {
            "zh-CN": "文字入场"
        },
        "options": [
            {
                "value": "time",
                "label": {
                    "zh-CN": "按歌词时间"
                }
            },
            {
                "value": "random",
                "label": {
                    "zh-CN": "短句随机"
                }
            },
            {
                "value": "all-random",
                "label": {
                    "zh-CN": "随机出现"
                }
            }
        ],
        "defaultValue": "all-random"
    },
    {
        "key": "arrangement",
        "type": "select",
        "label": {
            "zh-CN": "文字排列"
        },
        "group": {
            "zh-CN": "文字入场"
        },
        "options": [
            {
                "value": "horizontal",
                "label": {
                    "zh-CN": "横向"
                }
            },
            {
                "value": "vertical",
                "label": {
                    "zh-CN": "竖排"
                }
            },
            {
                "value": "mixed",
                "label": {
                    "zh-CN": "横竖混合"
                }
            },
            {
                "value": "graphic",
                "label": {
                    "zh-CN": "图形"
                }
            }
        ],
        "defaultValue": "mixed"
    },
    {
        "key": "linePlacement",
        "type": "select",
        "label": {
            "zh-CN": "下一句位置"
        },
        "group": {
            "zh-CN": "文字入场"
        },
        "options": [
            {
                "value": "follow",
                "label": {
                    "zh-CN": "链式向下"
                }
            },
            {
                "value": "direction",
                "label": {
                    "zh-CN": "方向链"
                }
            },
            {
                "value": "random",
                "label": {
                    "zh-CN": "画面随机"
                }
            }
        ],
        "defaultValue": "follow"
    },
    {
        "key": "lineDirection",
        "type": "select",
        "label": {
            "zh-CN": "接续方向"
        },
        "group": {
            "zh-CN": "文字入场"
        },
        "options": [
            {
                "value": "south",
                "label": {
                    "zh-CN": "向下 ↓"
                }
            },
            {
                "value": "southeast",
                "label": {
                    "zh-CN": "右下 ↘"
                }
            },
            {
                "value": "east",
                "label": {
                    "zh-CN": "向右 →"
                }
            },
            {
                "value": "northeast",
                "label": {
                    "zh-CN": "右上 ↗"
                }
            },
            {
                "value": "north",
                "label": {
                    "zh-CN": "向上 ↑"
                }
            },
            {
                "value": "northwest",
                "label": {
                    "zh-CN": "左上 ↖"
                }
            },
            {
                "value": "west",
                "label": {
                    "zh-CN": "向左 ←"
                }
            },
            {
                "value": "southwest",
                "label": {
                    "zh-CN": "左下 ↙"
                }
            }
        ],
        "defaultValue": "northeast"
    },
    {
        "key": "lineDirectionMode",
        "type": "select",
        "label": {
            "zh-CN": "方向变化"
        },
        "group": {
            "zh-CN": "文字入场"
        },
        "options": [
            {
                "value": "fixed",
                "label": {
                    "zh-CN": "固定"
                }
            },
            {
                "value": "rotate",
                "label": {
                    "zh-CN": "每句轮转"
                }
            },
            {
                "value": "random",
                "label": {
                    "zh-CN": "每句随机"
                }
            }
        ],
        "defaultValue": "random"
    },
    {
        "key": "graphicShape",
        "type": "select",
        "label": {
            "zh-CN": "图形轨迹"
        },
        "group": {
            "zh-CN": "文字入场"
        },
        "options": [
            {
                "value": "ring",
                "label": {
                    "zh-CN": "环形"
                }
            },
            {
                "value": "wave",
                "label": {
                    "zh-CN": "波浪"
                }
            },
            {
                "value": "burst",
                "label": {
                    "zh-CN": "放射"
                }
            }
        ],
        "defaultValue": "ring"
    },
    {
        "key": "sizeMin",
        "type": "number",
        "label": {
            "zh-CN": "起始倍率下限"
        },
        "group": {
            "zh-CN": "文字入场"
        },
        "min": 1,
        "max": 3,
        "step": 0.05,
        "defaultValue": 1
    },
    {
        "key": "sizeMax",
        "type": "number",
        "label": {
            "zh-CN": "起始倍率上限"
        },
        "group": {
            "zh-CN": "文字入场"
        },
        "min": 1,
        "max": 3,
        "step": 0.05,
        "defaultValue": 3
    },
    {
        "key": "phraseSize",
        "type": "number",
        "label": {
            "zh-CN": "拆分粒度"
        },
        "group": {
            "zh-CN": "文字入场"
        },
        "min": 1,
        "max": 8,
        "step": 1,
        "defaultValue": 3,
        "description": {
            "zh-CN": "中日泰等无空格文字按字计；英文、韩文、阿拉伯文等按词计；1 最碎，8 接近长句。"
        }
    },
    {
        "key": "entryDelay",
        "type": "number",
        "label": {
            "zh-CN": "入场延后"
        },
        "group": {
            "zh-CN": "文字入场"
        },
        "min": 0,
        "max": 1.5,
        "step": 0.05,
        "defaultValue": 0.1,
        "description": {
            "zh-CN": "字形出现后先等这么久，再开始放大收束；默认 0.30s，正好接在入场闪烁之后。"
        }
    },
    {
        "key": "entryZoom",
        "type": "number",
        "label": {
            "zh-CN": "收束时长"
        },
        "group": {
            "zh-CN": "文字入场"
        },
        "min": 0.2,
        "max": 3,
        "step": 0.05,
        "defaultValue": 1,
        "description": {
            "zh-CN": "从起始倍率收到 1 倍所用的时间；越长越容易看清这段动画。"
        }
    },
    {
        "key": "entryRotation",
        "type": "number",
        "label": {
            "zh-CN": "入场随机角度"
        },
        "group": {
            "zh-CN": "文字入场"
        },
        "min": 0,
        "max": 360,
        "step": 1,
        "defaultValue": 223,
        "description": {
            "zh-CN": "每个字在原有入场角上再随机偏转这么多（左右各一半），落位时转正；0° 关闭。"
        }
    },
    {
        "key": "lineRotation",
        "type": "number",
        "label": {
            "zh-CN": "整句随机角度"
        },
        "group": {
            "zh-CN": "文字入场"
        },
        "min": 0,
        "max": 360,
        "step": 1,
        "defaultValue": 78,
        "description": {
            "zh-CN": "每一整句额外随机倾斜一个角度，同一句所有字共用；落位时转正，镜头会反向抵消这句的倾斜；0° 关闭。"
        }
    },
    {
        "key": "entryBlurChance",
        "type": "number",
        "label": {
            "zh-CN": "入场模糊概率"
        },
        "group": {
            "zh-CN": "文字入场"
        },
        "min": 0,
        "max": 100,
        "step": 1,
        "defaultValue": 50,
        "description": {
            "zh-CN": "每个字独立掷骰；0% 关闭，所有字都清晰入场。"
        }
    },
    {
        "key": "entryBlurAmount",
        "type": "number",
        "label": {
            "zh-CN": "入场模糊强度"
        },
        "group": {
            "zh-CN": "文字入场"
        },
        "min": 0,
        "max": 200,
        "step": 1,
        "defaultValue": 146,
        "description": {
            "zh-CN": "100% 为原有湿墨底模糊上再加一档；越高越虚，模糊从字出现开始收敛到清晰。"
        }
    },
    {
        "key": "entryBlurDuration",
        "type": "number",
        "label": {
            "zh-CN": "入场模糊时长"
        },
        "group": {
            "zh-CN": "文字入场"
        },
        "min": 0.1,
        "max": 1.2,
        "step": 0.05,
        "defaultValue": 0.6,
        "description": {
            "zh-CN": "每个字在这个基准附近随机取时长；越长，模糊停留越久。"
        }
    },
    {
        "key": "textColorMode",
        "type": "select",
        "label": {
            "zh-CN": "颜色来源"
        },
        "group": {
            "zh-CN": "歌词颜色"
        },
        "options": [
            {
                "value": "cover",
                "label": {
                    "zh-CN": "跟随封面"
                }
            },
            {
                "value": "custom",
                "label": {
                    "zh-CN": "自定义"
                }
            },
            {
                "value": "complement",
                "label": {
                    "zh-CN": "互补色"
                }
            },
            {
                "value": "invert",
                "label": {
                    "zh-CN": "背景反色"
                }
            }
        ],
        "defaultValue": "cover"
    },
    {
        "key": "textColor",
        "type": "color",
        "label": {
            "zh-CN": "自定义文字颜色"
        },
        "group": {
            "zh-CN": "歌词颜色"
        },
        "defaultValue": "#000000"
    },
    {
        "key": "invertFlash",
        "type": "boolean",
        "label": {
            "zh-CN": "反色闪烁"
        },
        "group": {
            "zh-CN": "歌词颜色"
        },
        "defaultValue": true
    },
    {
        "key": "invertKeyword",
        "type": "boolean",
        "label": {
            "zh-CN": "重点词触发"
        },
        "group": {
            "zh-CN": "歌词颜色"
        },
        "defaultValue": true
    },
    {
        "key": "invertDark",
        "type": "color",
        "label": {
            "zh-CN": "反色深色"
        },
        "group": {
            "zh-CN": "歌词颜色"
        },
        "defaultValue": "#000000"
    },
    {
        "key": "invertLight",
        "type": "color",
        "label": {
            "zh-CN": "反色浅色"
        },
        "group": {
            "zh-CN": "歌词颜色"
        },
        "defaultValue": "#ffffff"
    },
    {
        "key": "textColorChance",
        "type": "number",
        "label": {
            "zh-CN": "异色概率"
        },
        "group": {
            "zh-CN": "歌词颜色"
        },
        "min": 0,
        "max": 100,
        "step": 1,
        "defaultValue": 52,
        "description": {
            "zh-CN": "按整句普通字数量抽取；抽中的字从下面的异色色盘取色，重点词颜色不变。"
        }
    },
    {
        "key": "textColorCount",
        "type": "number",
        "label": {
            "zh-CN": "异色数量"
        },
        "group": {
            "zh-CN": "歌词颜色"
        },
        "min": 2,
        "max": 32,
        "step": 1,
        "defaultValue": 10,
        "description": {
            "zh-CN": "色盘沿色环铺开，抽中的字尽量分散取色；数量越多，同一句里的颜色越丰富。"
        }
    },
    {
        "key": "invertEveryMin",
        "type": "number",
        "label": {
            "zh-CN": "最短间隔"
        },
        "group": {
            "zh-CN": "歌词颜色"
        },
        "min": 1,
        "max": 12,
        "step": 1,
        "defaultValue": 3,
        "description": {
            "zh-CN": "每隔这么多句至少触发一次反色闪烁；和最长间隔一起随机。"
        }
    },
    {
        "key": "invertEveryMax",
        "type": "number",
        "label": {
            "zh-CN": "最长间隔"
        },
        "group": {
            "zh-CN": "歌词颜色"
        },
        "min": 1,
        "max": 12,
        "step": 1,
        "defaultValue": 6,
        "description": {
            "zh-CN": "实际间隔在这个范围内按句种子随机取；不会小于最短间隔。"
        }
    },
    {
        "key": "invertFlashCount",
        "type": "number",
        "label": {
            "zh-CN": "闪烁次数"
        },
        "group": {
            "zh-CN": "歌词颜色"
        },
        "min": 1,
        "max": 8,
        "step": 1,
        "defaultValue": 2,
        "description": {
            "zh-CN": "每次反色翻转时闪几下；独立于文字入退场闪烁。"
        }
    },
    {
        "key": "invertFlashWindow",
        "type": "number",
        "label": {
            "zh-CN": "闪烁时长"
        },
        "group": {
            "zh-CN": "歌词颜色"
        },
        "min": 0.05,
        "max": 2,
        "step": 0.05,
        "defaultValue": 0.2,
        "description": {
            "zh-CN": "整段反色翻转闪烁持续多久；越长越慢。"
        }
    },
    {
        "key": "invertFlashDark",
        "type": "number",
        "label": {
            "zh-CN": "暗拍占比"
        },
        "group": {
            "zh-CN": "歌词颜色"
        },
        "min": 0,
        "max": 100,
        "step": 1,
        "defaultValue": 45,
        "description": {
            "zh-CN": "每次闪烁里停在旧状态的比例；越高越偏暗，越低越偏亮。"
        }
    },
    {
        "key": "ghostLayers",
        "type": "number",
        "label": {
            "zh-CN": "色版层数"
        },
        "group": {
            "zh-CN": "层叠色版"
        },
        "min": 0,
        "max": 4,
        "step": 1,
        "defaultValue": 4,
        "description": {
            "zh-CN": "每个字后方预置几张错位色版；0 层只保留原来的单层阴影。"
        }
    },
    {
        "key": "ghostOffset",
        "type": "number",
        "label": {
            "zh-CN": "色版错位"
        },
        "group": {
            "zh-CN": "层叠色版"
        },
        "min": 0,
        "max": 40,
        "step": 1,
        "defaultValue": 9,
        "description": {
            "zh-CN": "每往后一层，色版沿右下方向多错开这么多像素。"
        }
    },
    {
        "key": "ghostAlpha",
        "type": "number",
        "label": {
            "zh-CN": "色版浓度"
        },
        "group": {
            "zh-CN": "层叠色版"
        },
        "min": 0,
        "max": 100,
        "step": 1,
        "defaultValue": 26,
        "description": {
            "zh-CN": "每层色版的透明度；越往后越淡，随文字一起入场、闪烁和退场。"
        }
    },
    {
        "key": "glyphDecor",
        "type": "boolean",
        "label": {
            "zh-CN": "装饰开关"
        },
        "group": {
            "zh-CN": "字形装饰"
        },
        "defaultValue": true
    },
    {
        "key": "glyphDecorStyle",
        "type": "select",
        "label": {
            "zh-CN": "装饰样式"
        },
        "group": {
            "zh-CN": "字形装饰"
        },
        "options": [
            {
                "value": "random",
                "label": {
                    "zh-CN": "随机"
                }
            },
            {
                "value": "sparkle",
                "label": {
                    "zh-CN": "星芒"
                }
            },
            {
                "value": "bracket",
                "label": {
                    "zh-CN": "角标"
                }
            },
            {
                "value": "orbit",
                "label": {
                    "zh-CN": "环绕"
                }
            },
            {
                "value": "dash",
                "label": {
                    "zh-CN": "划线"
                }
            }
        ],
        "defaultValue": "random"
    },
    {
        "key": "glyphDecorChance",
        "type": "number",
        "label": {
            "zh-CN": "出现概率"
        },
        "group": {
            "zh-CN": "字形装饰"
        },
        "min": 0,
        "max": 100,
        "step": 1,
        "defaultValue": 35,
        "description": {
            "zh-CN": "每个字独立抽取；只会有一部分字带装饰，不会整句每个字都加。"
        }
    },
    {
        "key": "glyphDecorSize",
        "type": "number",
        "label": {
            "zh-CN": "装饰大小"
        },
        "group": {
            "zh-CN": "字形装饰"
        },
        "min": 30,
        "max": 220,
        "step": 1,
        "defaultValue": 130,
        "description": {
            "zh-CN": "相对字号的大小。"
        }
    },
    {
        "key": "glyphDecorSpeed",
        "type": "number",
        "label": {
            "zh-CN": "动画速度"
        },
        "group": {
            "zh-CN": "字形装饰"
        },
        "min": 20,
        "max": 200,
        "step": 1,
        "defaultValue": 124,
        "description": {
            "zh-CN": "星芒旋转、环绕墨点和划线呼吸的速度。"
        }
    },
    {
        "key": "kineticDecor",
        "type": "boolean",
        "label": {
            "zh-CN": "跟随图形"
        },
        "group": {
            "zh-CN": "动态图示"
        },
        "defaultValue": true
    },
    {
        "key": "kineticChance",
        "type": "number",
        "label": {
            "zh-CN": "出现概率"
        },
        "group": {
            "zh-CN": "动态图示"
        },
        "min": 0,
        "max": 100,
        "step": 1,
        "defaultValue": 36,
        "description": {
            "zh-CN": "每一句独立抽取，抽中才出现动态图示；0% 等于关掉。"
        }
    },
    {
        "key": "kineticDensity",
        "type": "number",
        "label": {
            "zh-CN": "图形密度"
        },
        "group": {
            "zh-CN": "动态图示"
        },
        "min": 0,
        "max": 100,
        "step": 1,
        "defaultValue": 56,
        "description": {
            "zh-CN": "进度格数量与逐字刻度的疏密；越低越留白。"
        }
    },
    {
        "key": "kineticSpeed",
        "type": "number",
        "label": {
            "zh-CN": "流动速度"
        },
        "group": {
            "zh-CN": "动态图示"
        },
        "min": 20,
        "max": 200,
        "step": 1,
        "defaultValue": 145,
        "description": {
            "zh-CN": "游标呼吸与刻度摆动的速度；100% 为基准。"
        }
    },
    {
        "key": "backdropMode",
        "type": "select",
        "label": {
            "zh-CN": "背景"
        },
        "group": {
            "zh-CN": "歌词背景"
        },
        "options": [
            {
                "value": "semi",
                "label": {
                    "zh-CN": "半透明（默认，露出宿主背景，保留黑边与镜头）"
                }
            },
            {
                "value": "clear",
                "label": {
                    "zh-CN": "完全透明（只有文字）"
                }
            }
        ],
        "defaultValue": "semi"
    },
    {
        "key": "decorIntensity",
        "type": "number",
        "label": {
            "zh-CN": "画面装饰强度"
        },
        "group": {
            "zh-CN": "歌词背景"
        },
        "min": 0,
        "max": 100,
        "step": 1,
        "defaultValue": 80,
        "description": {
            "zh-CN": "调节 32 组句边动效及文字装饰的浓度，0% 关闭。"
        }
    },
    {
        "key": "phraseArtRun",
        "type": "number",
        "label": {
            "zh-CN": "句边动效运动时长"
        },
        "group": {
            "zh-CN": "歌词背景"
        },
        "min": 0,
        "max": 30,
        "step": 0.1,
        "defaultValue": 1.3,
        "description": {
            "zh-CN": "32 组句边动效共用。设为 0 时持续运动到退场。"
        }
    },
    {
        "key": "phraseArtBrake",
        "type": "number",
        "label": {
            "zh-CN": "句边动效刹停时长"
        },
        "group": {
            "zh-CN": "歌词背景"
        },
        "min": 0.1,
        "max": 8,
        "step": 0.1,
        "defaultValue": 0.8,
        "description": {
            "zh-CN": "从当前速度减到静止所需的时间。停住后仍按歌词时间闪退。"
        }
    },
    {
        "key": "fullscreen",
        "type": "boolean",
        "label": {
            "zh-CN": "全屏（去掉黑边）"
        },
        "group": {
            "zh-CN": "镜头移动"
        },
        "defaultValue": false,
        "description": {
            "zh-CN": "半透明背景时，打开去掉上下黑边、画面铺满；关掉按「黑边占比上限」保留黑边与镜头收窄。完全透明背景不受它影响。"
        }
    },
    {
        "key": "cameraOverlapLinked",
        "type": "boolean",
        "label": {
            "zh-CN": "共用错帧"
        },
        "group": {
            "zh-CN": "镜头移动"
        },
        "defaultValue": false
    },
    {
        "key": "cameraSteps",
        "type": "number",
        "label": {
            "zh-CN": "镜头抽帧"
        },
        "group": {
            "zh-CN": "镜头移动"
        },
        "min": 0,
        "max": 24,
        "step": 1,
        "defaultValue": 0,
        "description": {
            "zh-CN": "0/1 为连续跟随；2–24 为每秒更新镜头位置的次数，越低越像定格。"
        }
    },
    {
        "key": "cameraRotation",
        "type": "number",
        "label": {
            "zh-CN": "镜头跟随旋转"
        },
        "group": {
            "zh-CN": "镜头移动"
        },
        "min": 0,
        "max": 100,
        "step": 1,
        "defaultValue": 47,
        "description": {
            "zh-CN": "镜头反向抵消整句的随机倾斜（按文字实际的逐字动态缩放），让文字看着保持水平；100% 完全抵消，0% 保留原始倾斜。"
        }
    },
    {
        "key": "letterboxPercent",
        "type": "number",
        "label": {
            "zh-CN": "黑边占比上限"
        },
        "group": {
            "zh-CN": "镜头移动"
        },
        "min": 0,
        "max": 30,
        "step": 1,
        "defaultValue": 25,
        "description": {
            "zh-CN": "每条黑边最多占画面高度的比例。小幅推拉只带动少量变化，大幅拉远时逐渐接近上限。"
        }
    },
    {
        "key": "renderFps",
        "type": "number",
        "label": {
            "zh-CN": "画面帧率"
        },
        "group": {
            "zh-CN": "镜头移动"
        },
        "min": 0,
        "max": 30,
        "step": 1,
        "defaultValue": 0,
        "description": {
            "zh-CN": "真正限制整幅画面的重绘帧率：2–30 时文字、色块和镜头一起降帧，模拟动漫低帧；0/1 为原生。"
        }
    },
    {
        "key": "cameraOverlap",
        "type": "number",
        "label": {
            "zh-CN": "位置错帧"
        },
        "group": {
            "zh-CN": "镜头移动"
        },
        "min": 0,
        "max": 2,
        "step": 0.05,
        "defaultValue": 0.7,
        "description": {
            "zh-CN": "下一句的镜头位置和黑边旋转提前这么久开始叠加。"
        }
    },
    {
        "key": "cameraZoomOverlap",
        "type": "number",
        "label": {
            "zh-CN": "缩放错帧"
        },
        "group": {
            "zh-CN": "镜头移动"
        },
        "min": 0,
        "max": 2,
        "step": 0.05,
        "defaultValue": 0.35,
        "description": {
            "zh-CN": "只控制缩放：下一句的镜头推拉提前这么久开始叠加。"
        }
    },
    {
        "key": "shakeChance",
        "type": "number",
        "label": {
            "zh-CN": "撞击概率"
        },
        "group": {
            "zh-CN": "镜头撞击"
        },
        "min": 0,
        "max": 100,
        "step": 1,
        "defaultValue": 67,
        "description": {
            "zh-CN": "每一条歌词行独立抽取；拆分短句同行只撞一次。"
        }
    },
    {
        "key": "shakeElastic",
        "type": "number",
        "label": {
            "zh-CN": "撞击弹性"
        },
        "group": {
            "zh-CN": "镜头撞击"
        },
        "min": 0.3,
        "max": 5,
        "step": 0.05,
        "defaultValue": 2.95,
        "description": {
            "zh-CN": "越大越软、余振越长。"
        }
    },
    {
        "key": "shakeX",
        "type": "number",
        "label": {
            "zh-CN": "横向位移"
        },
        "group": {
            "zh-CN": "镜头撞击"
        },
        "min": 0,
        "max": 320,
        "step": 1,
        "defaultValue": 51,
        "description": {
            "zh-CN": "横向撞开的距离，单位 px。"
        }
    },
    {
        "key": "shakeY",
        "type": "number",
        "label": {
            "zh-CN": "纵向位移"
        },
        "group": {
            "zh-CN": "镜头撞击"
        },
        "min": 0,
        "max": 320,
        "step": 1,
        "defaultValue": 73,
        "description": {
            "zh-CN": "纵向撞开的距离，单位 px。"
        }
    },
    {
        "key": "shakeZ",
        "type": "number",
        "label": {
            "zh-CN": "Z 推拉"
        },
        "group": {
            "zh-CN": "镜头撞击"
        },
        "min": 0,
        "max": 400,
        "step": 2,
        "defaultValue": 18,
        "description": {
            "zh-CN": "沿视线方向的推拉，换算成缩放。"
        }
    },
    {
        "key": "shakeDepth",
        "type": "number",
        "label": {
            "zh-CN": "Z 压缩"
        },
        "group": {
            "zh-CN": "镜头撞击"
        },
        "min": 0,
        "max": 24,
        "step": 0.2,
        "defaultValue": 0
    },
    {
        "key": "shakeRollDeg",
        "type": "number",
        "label": {
            "zh-CN": "撞击滚转"
        },
        "group": {
            "zh-CN": "镜头撞击"
        },
        "min": 0,
        "max": 8,
        "step": 0.05,
        "defaultValue": 6.5
    },
    {
        "key": "shakeAttack",
        "type": "number",
        "label": {
            "zh-CN": "撞击入场"
        },
        "group": {
            "zh-CN": "镜头撞击"
        },
        "min": 0.01,
        "max": 0.6,
        "step": 0.01,
        "defaultValue": 0.32,
        "description": {
            "zh-CN": "从 0 到满力度的秒数，越小越像被砸一下。"
        }
    },
    {
        "key": "shakeSwing",
        "type": "number",
        "label": {
            "zh-CN": "撞击回摆"
        },
        "group": {
            "zh-CN": "镜头撞击"
        },
        "min": 0,
        "max": 4,
        "step": 0.05,
        "defaultValue": 0.35,
        "description": {
            "zh-CN": "0 表示不回摆，只推一下再淡出。"
        }
    },
    {
        "key": "shakeAt",
        "type": "number",
        "label": {
            "zh-CN": "撞击时机"
        },
        "group": {
            "zh-CN": "镜头撞击"
        },
        "min": 0,
        "max": 100,
        "step": 1,
        "defaultValue": 0,
        "description": {
            "zh-CN": "当前这句唱到百分之多少时撞一下。"
        }
    },
    {
        "key": "shakeDamping",
        "type": "number",
        "label": {
            "zh-CN": "撞击削减"
        },
        "group": {
            "zh-CN": "镜头撞击"
        },
        "min": 0.2,
        "max": 6,
        "step": 0.05,
        "defaultValue": 2.9,
        "description": {
            "zh-CN": "越大余振收得越快。"
        }
    },
    {
        "key": "shakeSpeedDamp",
        "type": "number",
        "label": {
            "zh-CN": "高速弹性削弱"
        },
        "group": {
            "zh-CN": "镜头撞击"
        },
        "min": 0,
        "max": 200,
        "step": 1,
        "defaultValue": 161,
        "description": {
            "zh-CN": "运镜越快，撞击的弹跳压得越小；可超过 100%，0 = 不随速度削弱。"
        }
    },
    {
        "key": "shakeSpeedFrom",
        "type": "number",
        "label": {
            "zh-CN": "削弱起始速度"
        },
        "group": {
            "zh-CN": "镜头撞击"
        },
        "min": 0,
        "max": 3000,
        "step": 10,
        "defaultValue": 20,
        "description": {
            "zh-CN": "低于这个镜头位移速度时保持原样；0 = 从静止开始计算。"
        }
    },
    {
        "key": "textureResolution",
        "type": "number",
        "label": {
            "zh-CN": "渲染清晰度"
        },
        "group": {
            "zh-CN": "印刷与画质"
        },
        "min": 0.75,
        "max": 2,
        "step": 0.25,
        "defaultValue": 1.5,
        "description": {
            "zh-CN": "越高越清晰也越吃显卡；实际渲染清晰度还会乘上 Folia 的全局歌词画布画质。"
        }
    },
    {
        "key": "lensDistortion",
        "type": "number",
        "label": {
            "zh-CN": "镜头畸变"
        },
        "group": {
            "zh-CN": "印刷与画质"
        },
        "min": 0,
        "max": 2,
        "step": 0.05,
        "defaultValue": 0.75,
        "description": {
            "zh-CN": "中心不动，边缘像透过广角玻璃。"
        }
    },
    {
        "key": "rgbShift",
        "type": "number",
        "label": {
            "zh-CN": "色版偏移"
        },
        "group": {
            "zh-CN": "印刷与画质"
        },
        "min": 0,
        "max": 1,
        "step": 0.05,
        "defaultValue": 0,
        "description": {
            "zh-CN": "红蓝分开一点点，像套印没对准。"
        }
    },
    {
        "key": "grain",
        "type": "number",
        "label": {
            "zh-CN": "纸面颗粒"
        },
        "group": {
            "zh-CN": "印刷与画质"
        },
        "min": 0,
        "max": 1,
        "step": 0.05,
        "defaultValue": 0.05,
        "description": {
            "zh-CN": "纸纤维的细颗粒，0 关闭。"
        }
    },
    {
        "key": "contrast",
        "type": "number",
        "label": {
            "zh-CN": "对比度"
        },
        "group": {
            "zh-CN": "印刷与画质"
        },
        "min": 0,
        "max": 1,
        "step": 0.05,
        "defaultValue": 0
    },
    {
        "key": "vignette",
        "type": "number",
        "label": {
            "zh-CN": "暗角"
        },
        "group": {
            "zh-CN": "印刷与画质"
        },
        "min": 0,
        "max": 2,
        "step": 0.05,
        "defaultValue": 0,
        "description": {
            "zh-CN": "四角压暗，让字更聚光。"
        }
    },
    {
        "key": "stretch",
        "type": "boolean",
        "label": {
            "zh-CN": "独立拉伸"
        },
        "group": {
            "zh-CN": "入场拉伸"
        },
        "defaultValue": true
    },
    {
        "key": "stretchAmount",
        "type": "number",
        "label": {
            "zh-CN": "拉伸倍率"
        },
        "group": {
            "zh-CN": "入场拉伸"
        },
        "min": 2,
        "max": 40,
        "step": 1,
        "defaultValue": 8,
        "description": {
            "zh-CN": "字出现后沿排版方向拉长到设定倍率，再收回到 1 倍；横排拉左右，竖排拉上下。"
        }
    },
    {
        "key": "stretchDuration",
        "type": "number",
        "label": {
            "zh-CN": "收回时长"
        },
        "group": {
            "zh-CN": "入场拉伸"
        },
        "min": 0.02,
        "max": 0.4,
        "step": 0.01,
        "defaultValue": 0.13,
        "description": {
            "zh-CN": "拉伸从设定倍率收回 1 倍所需的时间；越长越柔和，越短越像一帧残影。"
        }
    },
    {
        "key": "stretchSteps",
        "type": "number",
        "label": {
            "zh-CN": "抽帧级数"
        },
        "group": {
            "zh-CN": "入场拉伸"
        },
        "min": 0,
        "max": 24,
        "step": 1,
        "defaultValue": 3,
        "description": {
            "zh-CN": "0 或 1 为连续收回；数值越小，拉伸收回越像跳帧。"
        }
    },
    {
        "key": "postZoomChance",
        "type": "number",
        "label": {
            "zh-CN": "触发概率"
        },
        "group": {
            "zh-CN": "入场后抽帧放大"
        },
        "min": 0,
        "max": 100,
        "step": 1,
        "defaultValue": 28,
        "description": {
            "zh-CN": "每个字在自己的落定时间后独立触发；0% 关闭。"
        }
    },
    {
        "key": "postZoomWaveChance",
        "type": "number",
        "label": {
            "zh-CN": "波浪概率"
        },
        "group": {
            "zh-CN": "入场后抽帧放大"
        },
        "min": 0,
        "max": 100,
        "step": 1,
        "defaultValue": 24,
        "description": {
            "zh-CN": "按镜头种子决定这一句是否改走从左到右的波浪；其余情况仍按字随机。"
        }
    },
    {
        "key": "postZoomScale",
        "type": "number",
        "label": {
            "zh-CN": "上限倍率"
        },
        "group": {
            "zh-CN": "入场后抽帧放大"
        },
        "min": 1.05,
        "max": 3,
        "step": 0.05,
        "defaultValue": 2.25,
        "description": {
            "zh-CN": "每个字在 1× 到这个上限之间独立取峰值，不会所有字都顶到上限。"
        }
    },
    {
        "key": "postZoomDuration",
        "type": "number",
        "label": {
            "zh-CN": "持续时间"
        },
        "group": {
            "zh-CN": "入场后抽帧放大"
        },
        "min": 0.08,
        "max": 1.5,
        "step": 0.02,
        "defaultValue": 0.18
    },
    {
        "key": "postZoomSteps",
        "type": "number",
        "label": {
            "zh-CN": "抽帧级数"
        },
        "group": {
            "zh-CN": "入场后抽帧放大"
        },
        "min": 2,
        "max": 24,
        "step": 1,
        "defaultValue": 3,
        "description": {
            "zh-CN": "数值越小，跳变越硬；越大越接近连续缩放。"
        }
    },
    {
        "key": "enabled",
        "type": "boolean",
        "label": {
            "zh-CN": "叠加入场闪烁"
        },
        "group": {
            "zh-CN": "闪烁节奏（入场/退场）"
        },
        "defaultValue": true
    },
    {
        "key": "chance",
        "type": "number",
        "label": {
            "zh-CN": "入场触发概率"
        },
        "group": {
            "zh-CN": "闪烁节奏（入场/退场）"
        },
        "min": 0,
        "max": 100,
        "step": 1,
        "defaultValue": 59,
        "description": {
            "zh-CN": "按镜头种子决定这一整句是否闪烁入场；退场固定使用下面的节奏。"
        }
    },
    {
        "key": "flashCount",
        "type": "number",
        "label": {
            "zh-CN": "闪烁次数"
        },
        "group": {
            "zh-CN": "闪烁节奏（入场/退场）"
        },
        "min": 1,
        "max": 8,
        "step": 1,
        "defaultValue": 6
    },
    {
        "key": "flashWindow",
        "type": "number",
        "label": {
            "zh-CN": "闪烁时长"
        },
        "group": {
            "zh-CN": "闪烁节奏（入场/退场）"
        },
        "min": 0.1,
        "max": 1.2,
        "step": 0.05,
        "defaultValue": 0.3,
        "description": {
            "zh-CN": "入场从每个字起唱算起；退场从下一句出现后 0.5 秒开始算起。"
        }
    },
    {
        "key": "flashDark",
        "type": "number",
        "label": {
            "zh-CN": "暗拍占比"
        },
        "group": {
            "zh-CN": "闪烁节奏（入场/退场）"
        },
        "min": 0,
        "max": 100,
        "step": 1,
        "defaultValue": 35,
        "description": {
            "zh-CN": "每个亮暗周期里暗拍所占的时间。"
        }
    },
    {
        "key": "flashDim",
        "type": "number",
        "label": {
            "zh-CN": "暗拍亮度"
        },
        "group": {
            "zh-CN": "闪烁节奏（入场/退场）"
        },
        "min": 0,
        "max": 100,
        "step": 1,
        "defaultValue": 60,
        "description": {
            "zh-CN": "暗拍保留的字形透明度；100% 等于不压暗。"
        }
    },
    {
        "key": "solidChance",
        "type": "number",
        "label": {
            "zh-CN": "纯色块概率"
        },
        "group": {
            "zh-CN": "亮拍外观（单字）"
        },
        "min": 0,
        "max": 100,
        "step": 1,
        "defaultValue": 34
    },
    {
        "key": "outlineChance",
        "type": "number",
        "label": {
            "zh-CN": "镂空概率"
        },
        "group": {
            "zh-CN": "亮拍外观（单字）"
        },
        "min": 0,
        "max": 100,
        "step": 1,
        "defaultValue": 50,
        "description": {
            "zh-CN": "两个概率各自独立；相加超过 100% 时纯色块优先，镂空只占剩下的部分。"
        }
    },
    {
        "key": "blockPadding",
        "type": "number",
        "label": {
            "zh-CN": "单字色块外扩"
        },
        "group": {
            "zh-CN": "亮拍外观（单字）"
        },
        "min": 0,
        "max": 20,
        "step": 0.5,
        "defaultValue": 0,
        "description": {
            "zh-CN": "按字号百分比；0 表示紧贴字形墨迹。"
        }
    },
    {
        "key": "blockAlpha",
        "type": "number",
        "label": {
            "zh-CN": "单字色块不透明度"
        },
        "group": {
            "zh-CN": "亮拍外观（单字）"
        },
        "min": 0,
        "max": 100,
        "step": 1,
        "defaultValue": 100
    },
    {
        "key": "outlineWidth",
        "type": "number",
        "label": {
            "zh-CN": "镂空描边"
        },
        "group": {
            "zh-CN": "亮拍外观（单字）"
        },
        "min": 0.5,
        "max": 10,
        "step": 0.5,
        "defaultValue": 3.5,
        "description": {
            "zh-CN": "按字号百分比。"
        }
    },
    {
        "key": "hollowLinger",
        "type": "boolean",
        "label": {
            "zh-CN": "保持镂空"
        },
        "group": {
            "zh-CN": "镂空停留"
        },
        "defaultValue": true
    },
    {
        "key": "hollowLingerChance",
        "type": "number",
        "label": {
            "zh-CN": "停留概率"
        },
        "group": {
            "zh-CN": "镂空停留"
        },
        "min": 0,
        "max": 100,
        "step": 1,
        "defaultValue": 35,
        "description": {
            "zh-CN": "每个字被镂空亮拍选中后，按这个概率决定要不要一直保持描边；没选中镂空的字不受影响。"
        }
    },
    {
        "key": "hollowLingerDuration",
        "type": "number",
        "label": {
            "zh-CN": "停留时长"
        },
        "group": {
            "zh-CN": "镂空停留"
        },
        "min": 0,
        "max": 8,
        "step": 0.1,
        "defaultValue": 0,
        "description": {
            "zh-CN": "0 表示从最后一次镂空亮拍一直保持到本句退场；大于 0 时按秒收回。"
        }
    },
    {
        "key": "marquee",
        "type": "boolean",
        "label": {
            "zh-CN": "整句跑马框"
        },
        "group": {
            "zh-CN": "跑马框"
        },
        "defaultValue": true
    },
    {
        "key": "marqueeChance",
        "type": "number",
        "label": {
            "zh-CN": "触发概率"
        },
        "group": {
            "zh-CN": "跑马框"
        },
        "min": 0,
        "max": 100,
        "step": 1,
        "defaultValue": 25,
        "description": {
            "zh-CN": "按镜头种子决定这一整句是否套框；0% 关闭。"
        }
    },
    {
        "key": "marqueeDuration",
        "type": "number",
        "label": {
            "zh-CN": "环绕时长"
        },
        "group": {
            "zh-CN": "跑马框"
        },
        "min": 0.8,
        "max": 12,
        "step": 0.1,
        "defaultValue": 1.6,
        "description": {
            "zh-CN": "图样沿外框运行一整圈所需的时间；越短跑得越快，不同样式的具体轨迹由样式决定。"
        }
    },
    {
        "key": "marqueeLength",
        "type": "number",
        "label": {
            "zh-CN": "光线长度"
        },
        "group": {
            "zh-CN": "跑马框"
        },
        "min": 5,
        "max": 45,
        "step": 1,
        "defaultValue": 10,
        "description": {
            "zh-CN": "图样主线占整圈周长的比例；彗尾/拖尾类会变成尾长，虚线类会改变划线长度，整宽类不受影响。"
        }
    },
    {
        "key": "marqueePadding",
        "type": "number",
        "label": {
            "zh-CN": "外框外扩"
        },
        "group": {
            "zh-CN": "跑马框"
        },
        "min": 0,
        "max": 2,
        "step": 0.1,
        "defaultValue": 0.1,
        "description": {
            "zh-CN": "外框在整句包围盒外再放大的距离；按字号计。"
        }
    },
    {
        "key": "marqueeWidth",
        "type": "number",
        "label": {
            "zh-CN": "光线宽度"
        },
        "group": {
            "zh-CN": "跑马框"
        },
        "min": 1,
        "max": 20,
        "step": 0.5,
        "defaultValue": 6.5,
        "description": {
            "zh-CN": "光线粗细，按字号百分比；辉光会跟着变粗。"
        }
    },
    {
        "key": "marqueeGlow",
        "type": "number",
        "label": {
            "zh-CN": "辉光强度"
        },
        "group": {
            "zh-CN": "跑马框"
        },
        "min": 0,
        "max": 100,
        "step": 1,
        "defaultValue": 90,
        "description": {
            "zh-CN": "光线背后的柔光；0% 只剩硬边线。"
        }
    },
    {
        "key": "marqueeEntryDelay",
        "type": "number",
        "label": {
            "zh-CN": "入场延后"
        },
        "group": {
            "zh-CN": "跑马框"
        },
        "min": 0,
        "max": 2,
        "step": 0.02,
        "defaultValue": 0.08,
        "description": {
            "zh-CN": "从本句第一个字起唱，到外框开始出现之间的等待。"
        }
    },
    {
        "key": "marqueeEntryFade",
        "type": "number",
        "label": {
            "zh-CN": "入场时长"
        },
        "group": {
            "zh-CN": "跑马框"
        },
        "min": 0.05,
        "max": 2,
        "step": 0.01,
        "defaultValue": 0.32,
        "description": {
            "zh-CN": "外框从透明到完全显示所用时间；越短越硬，越长越柔。"
        }
    },
    {
        "key": "marqueeEntryScale",
        "type": "number",
        "label": {
            "zh-CN": "起始缩放"
        },
        "group": {
            "zh-CN": "跑马框"
        },
        "min": 0.6,
        "max": 1.4,
        "step": 0.01,
        "defaultValue": 1.4,
        "description": {
            "zh-CN": "外框出现时的初始尺寸；1.00 为原尺寸，小于 1 时从框心略微展开，大于 1 时收回。"
        }
    },
    {
        "key": "marqueeRun",
        "type": "number",
        "label": {
            "zh-CN": "运动时长"
        },
        "group": {
            "zh-CN": "跑马框"
        },
        "min": 0,
        "max": 30,
        "step": 0.1,
        "defaultValue": 0.8,
        "description": {
            "zh-CN": "从外框出现开始匀速环绕多久，之后进入刹停；0 表示本句内一直环绕。"
        }
    },
    {
        "key": "marqueeBrake",
        "type": "number",
        "label": {
            "zh-CN": "刹停时长"
        },
        "group": {
            "zh-CN": "跑马框"
        },
        "min": 0.1,
        "max": 8,
        "step": 0.1,
        "defaultValue": 1,
        "description": {
            "zh-CN": "刹停阶段速度从当前值缓降到 0 所用时间；停住后图样原地不动，直到本句退场。"
        }
    },
    {
        "key": "bottomLine",
        "type": "boolean",
        "label": {
            "zh-CN": "单条底部光线"
        },
        "group": {
            "zh-CN": "底部光线"
        },
        "defaultValue": true
    },
    {
        "key": "bottomLineChance",
        "type": "number",
        "label": {
            "zh-CN": "触发概率"
        },
        "group": {
            "zh-CN": "底部光线"
        },
        "min": 0,
        "max": 100,
        "step": 1,
        "defaultValue": 100,
        "description": {
            "zh-CN": "按镜头种子决定这一整句是否出现底部光线；与跑马框各自独立。"
        }
    },
    {
        "key": "bottomLineLength",
        "type": "number",
        "label": {
            "zh-CN": "线长"
        },
        "group": {
            "zh-CN": "底部光线"
        },
        "min": 10,
        "max": 100,
        "step": 1,
        "defaultValue": 52,
        "description": {
            "zh-CN": "光线长度占整句宽度的比例；100% 与整句同宽。"
        }
    },
    {
        "key": "bottomLineWidth",
        "type": "number",
        "label": {
            "zh-CN": "线宽"
        },
        "group": {
            "zh-CN": "底部光线"
        },
        "min": 1,
        "max": 20,
        "step": 0.5,
        "defaultValue": 5,
        "description": {
            "zh-CN": "光线粗细，按字号百分比；辉光会跟着变粗。"
        }
    },
    {
        "key": "bottomLineGlow",
        "type": "number",
        "label": {
            "zh-CN": "辉光强度"
        },
        "group": {
            "zh-CN": "底部光线"
        },
        "min": 0,
        "max": 100,
        "step": 1,
        "defaultValue": 82,
        "description": {
            "zh-CN": "光线背后的柔光；0% 只剩硬边线。"
        }
    },
    {
        "key": "bottomLineOffset",
        "type": "number",
        "label": {
            "zh-CN": "离文字距离"
        },
        "group": {
            "zh-CN": "底部光线"
        },
        "min": 0,
        "max": 2,
        "step": 0.1,
        "defaultValue": 0.4,
        "description": {
            "zh-CN": "光线在整句包围盒下方多远；按字号计。"
        }
    },
    {
        "key": "bottomLineSpeed",
        "type": "number",
        "label": {
            "zh-CN": "往返时长"
        },
        "group": {
            "zh-CN": "底部光线"
        },
        "min": 0.5,
        "max": 20,
        "step": 0.1,
        "defaultValue": 1.4,
        "description": {
            "zh-CN": "光线在整句宽度内左右往返一次的时间；两端缓入缓出。"
        }
    },
    {
        "key": "bottomLineRun",
        "type": "number",
        "label": {
            "zh-CN": "运动时长"
        },
        "group": {
            "zh-CN": "底部光线"
        },
        "min": 0,
        "max": 30,
        "step": 0.1,
        "defaultValue": 1,
        "description": {
            "zh-CN": "从光线出现开始往返多久，之后进入刹停；0 表示本句内一直往返。"
        }
    },
    {
        "key": "bottomLineBrake",
        "type": "number",
        "label": {
            "zh-CN": "刹停时长"
        },
        "group": {
            "zh-CN": "底部光线"
        },
        "min": 0.1,
        "max": 8,
        "step": 0.1,
        "defaultValue": 0.9,
        "description": {
            "zh-CN": "刹停阶段速度从当前值缓降到 0 所用时间；停住后光线原地不动，直到本句退场。"
        }
    },
    {
        "key": "bottomLineFade",
        "type": "number",
        "label": {
            "zh-CN": "入场时长"
        },
        "group": {
            "zh-CN": "底部光线"
        },
        "min": 0.05,
        "max": 2,
        "step": 0.01,
        "defaultValue": 0.42,
        "description": {
            "zh-CN": "光线从透明到完全显示所用时间。"
        }
    },
    {
        "key": "lineBlockChance",
        "type": "number",
        "label": {
            "zh-CN": "触发概率"
        },
        "group": {
            "zh-CN": "整句覆盖"
        },
        "min": 0,
        "max": 100,
        "step": 1,
        "defaultValue": 29,
        "description": {
            "zh-CN": "按镜头种子决定这一整句是否出现覆盖整行的色块；0% 关闭。"
        }
    },
    {
        "key": "lineBlockPadding",
        "type": "number",
        "label": {
            "zh-CN": "整句色块外扩"
        },
        "group": {
            "zh-CN": "整句覆盖"
        },
        "min": 0,
        "max": 20,
        "step": 0.5,
        "defaultValue": 0,
        "description": {
            "zh-CN": "与单字色块分开设置；按字号百分比。"
        }
    },
    {
        "key": "lineBlockAlpha",
        "type": "number",
        "label": {
            "zh-CN": "整句色块不透明度"
        },
        "group": {
            "zh-CN": "整句覆盖"
        },
        "min": 0,
        "max": 100,
        "step": 1,
        "defaultValue": 100
    },
    {
        "key": "lineBlockSweep",
        "type": "number",
        "label": {
            "zh-CN": "扫过时长"
        },
        "group": {
            "zh-CN": "整句覆盖"
        },
        "min": 0.1,
        "max": 3,
        "step": 0.05,
        "defaultValue": 0.45,
        "description": {
            "zh-CN": "入场后色块用这段时间扫过整句并消失；横排从左到右，竖排从上到下。"
        }
    },
    {
        "key": "glowColorMode",
        "type": "select",
        "label": {
            "zh-CN": "色带跟随"
        },
        "group": {
            "zh-CN": "辉光"
        },
        "options": [
            {
                "value": "keyword",
                "label": {
                    "zh-CN": "跟随重点词"
                }
            },
            {
                "value": "custom",
                "label": {
                    "zh-CN": "自定义"
                }
            }
        ],
        "defaultValue": "keyword"
    },
    {
        "key": "glowStrength",
        "type": "number",
        "label": {
            "zh-CN": "辉光强度"
        },
        "group": {
            "zh-CN": "辉光"
        },
        "min": 0,
        "max": 200,
        "step": 1,
        "defaultValue": 91,
        "description": {
            "zh-CN": "乘在重合的重点词辉光上；0% 关闭所有辉光。"
        }
    },
    {
        "key": "glowRadius",
        "type": "number",
        "label": {
            "zh-CN": "辉光半径"
        },
        "group": {
            "zh-CN": "辉光"
        },
        "min": 20,
        "max": 300,
        "step": 1,
        "defaultValue": 300,
        "description": {
            "zh-CN": "柔光扩散范围；越大越柔，也越吃性能。"
        }
    },
    {
        "key": "glowPlain",
        "type": "number",
        "label": {
            "zh-CN": "普通字比例"
        },
        "group": {
            "zh-CN": "辉光"
        },
        "min": 0,
        "max": 100,
        "step": 1,
        "defaultValue": 51,
        "description": {
            "zh-CN": "普通字相对重点词的亮度；100% 与重点词一样亮。"
        }
    },
    {
        "key": "glowChance",
        "type": "number",
        "label": {
            "zh-CN": "普通字辉光概率"
        },
        "group": {
            "zh-CN": "辉光"
        },
        "min": 0,
        "max": 100,
        "step": 1,
        "defaultValue": 21,
        "description": {
            "zh-CN": "重点词始终有辉光；普通字按这个概率随机抽取，100% 每个普通字都有，0% 只有重点词。"
        }
    },
    {
        "key": "glowColorA",
        "type": "color",
        "label": {
            "zh-CN": "色带 A"
        },
        "group": {
            "zh-CN": "辉光"
        },
        "defaultValue": "#ff5c8a"
    },
    {
        "key": "glowColorB",
        "type": "color",
        "label": {
            "zh-CN": "色带 B"
        },
        "group": {
            "zh-CN": "辉光"
        },
        "defaultValue": "#ffd166"
    },
    {
        "key": "glowColorC",
        "type": "color",
        "label": {
            "zh-CN": "色带 C"
        },
        "group": {
            "zh-CN": "辉光"
        },
        "defaultValue": "#7bdff2"
    },
    {
        "key": "glowFlowSpeed",
        "type": "number",
        "label": {
            "zh-CN": "流动速度"
        },
        "group": {
            "zh-CN": "辉光"
        },
        "min": 0,
        "max": 300,
        "step": 5,
        "defaultValue": 100,
        "description": {
            "zh-CN": "色带滚动速度；0% 冻结。"
        }
    },
    {
        "key": "glowFlowScale",
        "type": "number",
        "label": {
            "zh-CN": "色带密度"
        },
        "group": {
            "zh-CN": "辉光"
        },
        "min": 30,
        "max": 300,
        "step": 5,
        "defaultValue": 100,
        "description": {
            "zh-CN": "数值越大，色带越窄、重复越密。"
        }
    },
    {
        "key": "exitSeconds",
        "type": "number",
        "label": {
            "zh-CN": "退场时长"
        },
        "group": {
            "zh-CN": "上一句退场"
        },
        "min": 0,
        "max": 5,
        "step": 0.1,
        "defaultValue": 0.8,
        "description": {
            "zh-CN": "上一句开始散开到完全消失的时间；0s 表示停留结束后直接消失。只影响文闪，和重合的旧句退场分开。"
        }
    },
    {
        "key": "blurDelay",
        "type": "number",
        "label": {
            "zh-CN": "出现完成后延迟"
        },
        "group": {
            "zh-CN": "出现后模糊"
        },
        "min": 0,
        "max": 8,
        "step": 0.1,
        "defaultValue": 0.8,
        "description": {
            "zh-CN": "从这组文字最后一个字落位完成开始计时；0s 表示落位后立刻开始。"
        }
    },
    {
        "key": "blurAmount",
        "type": "number",
        "label": {
            "zh-CN": "模糊程度"
        },
        "group": {
            "zh-CN": "出现后模糊"
        },
        "min": 0,
        "max": 100,
        "step": 1,
        "defaultValue": 73,
        "description": {
            "zh-CN": "0% 关闭唱后模糊；参与模糊的仍是原字，不改变歌词。"
        }
    },
    {
        "key": "curveX1",
        "type": "number",
        "label": {
            "zh-CN": "入场曲线 · 控制点 1 X"
        },
        "group": {
            "zh-CN": "曲线"
        },
        "min": 0,
        "max": 1,
        "step": 0.01,
        "defaultValue": 0
    },
    {
        "key": "curveY1",
        "type": "number",
        "label": {
            "zh-CN": "入场曲线 · 控制点 1 Y"
        },
        "group": {
            "zh-CN": "曲线"
        },
        "min": -1,
        "max": 2,
        "step": 0.01,
        "defaultValue": 0.9303026153635492
    },
    {
        "key": "curveX2",
        "type": "number",
        "label": {
            "zh-CN": "入场曲线 · 控制点 2 X"
        },
        "group": {
            "zh-CN": "曲线"
        },
        "min": 0,
        "max": 1,
        "step": 0.01,
        "defaultValue": 0.7945436986962819
    },
    {
        "key": "curveY2",
        "type": "number",
        "label": {
            "zh-CN": "入场曲线 · 控制点 2 Y"
        },
        "group": {
            "zh-CN": "曲线"
        },
        "min": -1,
        "max": 2,
        "step": 0.01,
        "defaultValue": 1.0179378337669451
    },
    {
        "key": "cameraCurveX1",
        "type": "number",
        "label": {
            "zh-CN": "镜头移动曲线 · 控制点 1 X"
        },
        "group": {
            "zh-CN": "曲线"
        },
        "min": 0,
        "max": 1,
        "step": 0.01,
        "defaultValue": 0.2601802671817158
    },
    {
        "key": "cameraCurveY1",
        "type": "number",
        "label": {
            "zh-CN": "镜头移动曲线 · 控制点 1 Y"
        },
        "group": {
            "zh-CN": "曲线"
        },
        "min": -1,
        "max": 2,
        "step": 0.01,
        "defaultValue": -0.0001369300287552555
    },
    {
        "key": "cameraCurveX2",
        "type": "number",
        "label": {
            "zh-CN": "镜头移动曲线 · 控制点 2 X"
        },
        "group": {
            "zh-CN": "曲线"
        },
        "min": 0,
        "max": 1,
        "step": 0.01,
        "defaultValue": 0.5048285852245291
    },
    {
        "key": "cameraCurveY2",
        "type": "number",
        "label": {
            "zh-CN": "镜头移动曲线 · 控制点 2 Y"
        },
        "group": {
            "zh-CN": "曲线"
        },
        "min": -1,
        "max": 2,
        "step": 0.01,
        "defaultValue": 1.002190880460085
    },
    {
        "key": "cameraZoomCurveX1",
        "type": "number",
        "label": {
            "zh-CN": "镜头缩放曲线 · 控制点 1 X"
        },
        "group": {
            "zh-CN": "曲线"
        },
        "min": 0,
        "max": 1,
        "step": 0.01,
        "defaultValue": 0.49839047159182354
    },
    {
        "key": "cameraZoomCurveY1",
        "type": "number",
        "label": {
            "zh-CN": "镜头缩放曲线 · 控制点 1 Y"
        },
        "group": {
            "zh-CN": "曲线"
        },
        "min": -1,
        "max": 2,
        "step": 0.01,
        "defaultValue": 0.033410927016294556
    },
    {
        "key": "cameraZoomCurveX2",
        "type": "number",
        "label": {
            "zh-CN": "镜头缩放曲线 · 控制点 2 X"
        },
        "group": {
            "zh-CN": "曲线"
        },
        "min": 0,
        "max": 1,
        "step": 0.01,
        "defaultValue": 0.45010461934653145
    },
    {
        "key": "cameraZoomCurveY2",
        "type": "number",
        "label": {
            "zh-CN": "镜头缩放曲线 · 控制点 2 Y"
        },
        "group": {
            "zh-CN": "曲线"
        },
        "min": -1,
        "max": 2,
        "step": 0.01,
        "defaultValue": 1.0193071340544981
    }
];
