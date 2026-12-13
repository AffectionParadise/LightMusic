// SPDX-License-Identifier: AGPL-3.0-or-later
// Copyright (C) 2026 furry-maimai-fork
// mods/zichao/post.mjs
// 字潮的镜头后处理：热浪、FOV（径向畸变 + 色散 + 边缘虚化）、LUT 调色、颗粒、虚焦，
// 以及 hero 字的 bloom 辉光。全部在 WebGL2 里一次画完。

const VERTEX = `#version 300 es
precision highp float;
out vec2 vUv;
void main() {
    vec2 p = vec2((gl_VertexID << 1) & 2, gl_VertexID & 2);
    vUv = p;
    gl_Position = vec4(p * 2.0 - 1.0, 0.0, 1.0);
}
`;

const FRAGMENT = `#version 300 es
precision highp float;
in vec2 vUv;
out vec4 outColor;

uniform sampler2D uText;
uniform sampler2D uGlow;
uniform highp sampler3D uLut;
uniform vec2 uRes;
uniform float uTime;
uniform float uOpacity;
uniform float uLutOn;
uniform float uLutAmount;

uniform float uHeat;
uniform float uHeatDistortion;
uniform float uHeatSize;
uniform float uHeatRise;
uniform float uHeatCoverage;

uniform float uFovDistortion;
uniform float uFovChromatic;
uniform float uFovBlur;
uniform float uFovStart;

uniform float uGrain;
uniform float uGrainRate;

uniform float uBokeh;
uniform float uBokehRadius;
uniform float uBokehProgress;
uniform float uBokehSwirl;
uniform float uBokehGlow;
uniform float uBokehThreshold;

uniform float uGlowStrength;
uniform float uGlowHaze;
uniform float uGlowSaturation;
uniform float uGlowRadius;
uniform float uHasGlow;
uniform float uRaw;

float hash(vec2 p) {
    p = fract(p * vec2(123.34, 456.21));
    p += dot(p, p + 45.32);
    return fract(p.x * p.y);
}

float noise(vec2 p) {
    vec2 i = floor(p);
    vec2 f = fract(p);
    vec2 u = f * f * (3.0 - 2.0 * f);
    return mix(mix(hash(i), hash(i + vec2(1.0, 0.0)), u.x),
               mix(hash(i + vec2(0.0, 1.0)), hash(i + vec2(1.0, 1.0)), u.x), u.y);
}

float fbm(vec2 p) {
    float value = 0.0;
    float amplitude = 0.5;
    for (int i = 0; i < 4; i++) {
        value += amplitude * noise(p);
        p *= 2.03;
        amplitude *= 0.5;
    }
    return value;
}

vec4 sampleText(vec2 uv) {
    vec4 c = texture(uText, uv);
    if (c.a > 0.0001) c.rgb /= c.a;
    return c;
}

vec4 blurLayer(sampler2D tex, vec2 uv, float radius, int samples, float swirl) {
    vec4 sum = vec4(0.0);
    float weight = 0.0;
    for (int i = 0; i < 24; i++) {
        if (i >= samples) break;
        float t = (float(i) + 0.5) / float(samples);
        float angle = float(i) * 2.399963 + swirl * t;
        float r = sqrt(t) * radius;
        vec2 offset = vec2(cos(angle), sin(angle)) * r / uRes;
        sum += texture(tex, uv + offset);
        weight += 1.0;
    }
    return sum / max(1.0, weight);
}

vec4 addGlow(vec4 text, vec2 uv) {
    if (uHasGlow < 0.5 || uGlowStrength < 0.001) return text;
    float radius = max(2.0, uGlowRadius);
    vec4 glow = blurLayer(uGlow, uv, radius, 18, 0.6);
    vec4 haze = blurLayer(uGlow, uv, radius * 2.4, 14, 1.2);
    vec3 color = glow.a > 0.0001 ? glow.rgb / glow.a : vec3(1.0);
    float luminance = dot(color, vec3(0.299, 0.587, 0.114));
    color = mix(vec3(luminance), color, 0.8 + 0.2 * uGlowSaturation);
    float amount = clamp(glow.a * uGlowStrength * 0.35 + haze.a * uGlowHaze * 0.12, 0.0, 1.0);
    text.rgb = text.rgb * (1.0 - 0.25 * amount) + color * amount * (0.8 + 0.6 * uGlowStrength * 0.25);
    text.a = clamp(text.a + amount * 0.35, 0.0, 1.0);
    return text;
}

vec3 grade(vec3 rgb, float alpha) {
    if (uLutOn > 0.5 && uLutAmount > 0.001) {
        vec3 graded = texture(uLut, clamp(rgb, 0.0, 1.0)).rgb;
        rgb = mix(rgb, graded, uLutAmount);
    }
    float grain = hash(gl_FragCoord.xy + floor(uTime * max(1.0, uGrainRate)) * 17.0) - 0.5;
    return rgb + grain * uGrain * max(0.25, alpha);
}

void main() {
    if (uRaw > 0.5) {
        outColor = texture(uText, vUv);
        return;
    }
    vec2 uv = vUv;
    vec2 aspect = vec2(uRes.x / max(1.0, uRes.y), 1.0);
    vec4 text;

    // 虚焦：hero 上搜焦，半径随时间收放，光斑按亮度提亮。
    if (uBokeh > 0.001 && uBokehRadius > 0.5 && uBokehProgress > 0.001) {
        float radius = uBokehRadius * uBokehProgress;
        vec4 soft = blurLayer(uText, uv, radius, 22, uBokehSwirl * 2.0);
        float luminance = dot(soft.rgb, vec3(0.299, 0.587, 0.114));
        soft.rgb += soft.rgb * smoothstep(uBokehThreshold, 1.0, luminance) * uBokehGlow;
        text = mix(sampleText(uv), soft, smoothstep(0.0, 0.35, uBokehProgress));
    } else {
        text = sampleText(uv);
    }

    // 热浪
    if (uHeat > 0.001) {
        float rise = uTime * uHeatRise / max(1.0, uHeatSize);
        vec2 heatUv = uv * uRes / max(1.0, uHeatSize);
        float n1 = fbm(heatUv + vec2(0.0, -rise));
        float n2 = fbm(heatUv * 1.7 + vec2(3.1, -rise * 1.3));
        vec2 offset = (vec2(n1, n2) - 0.5) * 2.0 * uHeatDistortion / uRes;
        float heatPatch = smoothstep(0.35, 0.85, fbm(heatUv * 0.55 + vec2(9.0, -rise * 0.6)));
        text = mix(text, sampleText(uv + offset * mix(1.0, heatPatch, uHeatCoverage)), uHeatCoverage);
    }

    // FOV：径向畸变、色散、边缘虚化
    float fovDistortion = max(0.0, uFovDistortion);
    vec2 fromCenter = (uv - 0.5) * aspect;
    float radius = length(fromCenter);
    if (fovDistortion > 0.0001 || uFovChromatic > 0.01 || uFovBlur > 0.1) {
        float scaleFactor = 1.0 + fovDistortion * 0.25 * radius * radius;
        vec2 distorted = 0.5 + (uv - 0.5) * scaleFactor;
        float chroma = uFovChromatic / uRes.x * 0.5;
        vec4 r = sampleText(distorted + vec2(chroma, 0.0));
        vec4 g = sampleText(distorted);
        vec4 b = sampleText(distorted - vec2(chroma, 0.0));
        text = vec4(r.r, g.g, b.b, max(r.a, max(g.a, b.a)));
        float edge = smoothstep(max(0.05, uFovStart), 1.05, radius) * uFovBlur;
        if (edge > 0.5) {
            vec4 soft = blurLayer(uText, distorted, edge, 12, 0.0);
            text = mix(text, soft, 0.6);
        }
    }

    text = addGlow(text, uv);
    vec3 rgb = grade(text.rgb, text.a);
    outColor = vec4(rgb, text.a) * uOpacity;
}
`;

const compile = (gl, type, source) => {
    const shader = gl.createShader(type);
    gl.shaderSource(shader, source);
    gl.compileShader(shader);
    if (!gl.getShaderParameter(shader, gl.COMPILE_STATUS)) {
        const log = gl.getShaderInfoLog(shader);
        gl.deleteShader(shader);
        throw new Error(`字潮 shader 编译失败：${log}`);
    }
    return shader;
};

export const createProgram = (gl, fragment) => {
    const program = gl.createProgram();
    gl.attachShader(program, compile(gl, gl.VERTEX_SHADER, VERTEX));
    gl.attachShader(program, compile(gl, gl.FRAGMENT_SHADER, fragment));
    gl.linkProgram(program);
    if (!gl.getProgramParameter(program, gl.LINK_STATUS)) {
        throw new Error(`字潮 shader 链接失败：${gl.getProgramInfoLog(program)}`);
    }
    return program;
};

export const createTexture = (gl) => {
    const texture = gl.createTexture();
    gl.bindTexture(gl.TEXTURE_2D, texture);
    gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MIN_FILTER, gl.LINEAR);
    gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_MAG_FILTER, gl.LINEAR);
    gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_S, gl.CLAMP_TO_EDGE);
    gl.texParameteri(gl.TEXTURE_2D, gl.TEXTURE_WRAP_T, gl.CLAMP_TO_EDGE);
    return texture;
};

export class LyricsPost {
    constructor(canvas) {
        this.canvas = canvas;
        const gl = canvas.getContext('webgl2', {
            alpha: true,
            antialias: false,
            premultipliedAlpha: false,
            preserveDrawingBuffer: false,
        });
        this.gl = gl;
        this.ok = Boolean(gl);
        if (!gl) return;
        this.program = createProgram(gl, FRAGMENT);
        this.locations = {};
        const count = gl.getProgramParameter(this.program, gl.ACTIVE_UNIFORMS);
        for (let i = 0; i < count; i += 1) {
            const info = gl.getActiveUniform(this.program, i);
            if (info) this.locations[info.name] = gl.getUniformLocation(this.program, info.name);
        }
        this.textTexture = createTexture(gl);
        this.glowTexture = createTexture(gl);
        this.lutTexture = null;
        // 没有 LUT 时也要占住 sampler3D 的纹理单元，否则和 2D 采样器共用单元会整帧不画。
        this.fallbackLut = gl.createTexture();
        gl.bindTexture(gl.TEXTURE_3D, this.fallbackLut);
        gl.pixelStorei(gl.UNPACK_ALIGNMENT, 1);
        gl.texImage3D(gl.TEXTURE_3D, 0, gl.RGB8, 1, 1, 1, 0, gl.RGB, gl.UNSIGNED_BYTE, new Uint8Array([255, 255, 255]));
        gl.texParameteri(gl.TEXTURE_3D, gl.TEXTURE_MIN_FILTER, gl.LINEAR);
        gl.texParameteri(gl.TEXTURE_3D, gl.TEXTURE_MAG_FILTER, gl.LINEAR);
        gl.enable(gl.BLEND);
        gl.blendFuncSeparate(gl.SRC_ALPHA, gl.ONE_MINUS_SRC_ALPHA, gl.ONE, gl.ONE_MINUS_SRC_ALPHA);
    }

    setSize(width, height) {
        if (!this.ok) return;
        this.canvas.width = Math.max(2, Math.round(width));
        this.canvas.height = Math.max(2, Math.round(height));
        this.gl.viewport(0, 0, this.canvas.width, this.canvas.height);
    }

    setLut(data) {
        if (!this.ok || !data) return;
        const gl = this.gl;
        if (this.lutTexture) gl.deleteTexture(this.lutTexture);
        const texture = gl.createTexture();
        gl.bindTexture(gl.TEXTURE_3D, texture);
        gl.pixelStorei(gl.UNPACK_ALIGNMENT, 1);
        gl.texImage3D(gl.TEXTURE_3D, 0, gl.RGB8, data.size, data.size, data.size, 0, gl.RGB, gl.UNSIGNED_BYTE, data.bytes);
        gl.texParameteri(gl.TEXTURE_3D, gl.TEXTURE_MIN_FILTER, gl.LINEAR);
        gl.texParameteri(gl.TEXTURE_3D, gl.TEXTURE_MAG_FILTER, gl.LINEAR);
        gl.texParameteri(gl.TEXTURE_3D, gl.TEXTURE_WRAP_S, gl.CLAMP_TO_EDGE);
        gl.texParameteri(gl.TEXTURE_3D, gl.TEXTURE_WRAP_T, gl.CLAMP_TO_EDGE);
        gl.texParameteri(gl.TEXTURE_3D, gl.TEXTURE_WRAP_R, gl.CLAMP_TO_EDGE);
        this.lutTexture = texture;
        this.lutSize = data.size;
    }

    render(textCanvas, glowCanvas, uniforms) {
        if (!this.ok) return;
        const gl = this.gl;
        gl.bindFramebuffer(gl.FRAMEBUFFER, null);
        gl.viewport(0, 0, this.canvas.width, this.canvas.height);
        gl.clearColor(0, 0, 0, 0);
        gl.clear(gl.COLOR_BUFFER_BIT);
        gl.useProgram(this.program);

        gl.activeTexture(gl.TEXTURE0);
        gl.bindTexture(gl.TEXTURE_2D, this.textTexture);
        gl.pixelStorei(gl.UNPACK_FLIP_Y_WEBGL, true);
        gl.pixelStorei(gl.UNPACK_PREMULTIPLY_ALPHA_WEBGL, false);
        gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA, gl.RGBA, gl.UNSIGNED_BYTE, textCanvas);
        gl.uniform1i(this.locations.uText, 0);

        gl.activeTexture(gl.TEXTURE1);
        gl.bindTexture(gl.TEXTURE_2D, this.glowTexture);
        gl.texImage2D(gl.TEXTURE_2D, 0, gl.RGBA, gl.RGBA, gl.UNSIGNED_BYTE, glowCanvas);
        gl.uniform1i(this.locations.uGlow, 1);

        gl.activeTexture(gl.TEXTURE2);
        gl.bindTexture(gl.TEXTURE_3D, this.lutTexture || this.fallbackLut);
        gl.uniform1i(this.locations.uLut, 2);

        const set = (name, value) => {
            const location = this.locations[name];
            if (location === undefined || location === null) return;
            if (typeof value === 'number') gl.uniform1f(location, value);
            else if (Array.isArray(value) && value.length === 2) gl.uniform2f(location, value[0], value[1]);
            else if (Array.isArray(value) && value.length === 3) gl.uniform3f(location, value[0], value[1], value[2]);
        };
        set('uRes', [this.canvas.width, this.canvas.height]);
        for (const [key, value] of Object.entries(uniforms || {})) set(key, value);

        gl.drawArrays(gl.TRIANGLES, 0, 3);
    }
}
