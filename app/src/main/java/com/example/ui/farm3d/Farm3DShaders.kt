package com.example.ui.farm3d

import android.opengl.GLES20
import android.util.Log

/**
 * Material texture IDs rendered procedurally inside the GLSL ES 2.0 fragment shader
 * so every surface (grass, soil, wood, stone, brick roof, tile, plaster, fabric, foliage, water)
 * has rich, crisp, tactile surface texture & micro-bump shading instead of flat plastic colors!
 */
object Farm3DMaterial {
    const val PLAIN = 0f
    const val GRASS = 1f
    const val SOIL = 2f
    const val WOOD = 3f
    const val STONE = 4f
    const val TILE = 5f
    const val ROOF = 6f
    const val FABRIC = 7f
    const val PLASTER = 8f
    const val FOLIAGE = 9f
    const val WATER = 10f
    const val METAL = 11f
    const val SKIN = 12f
    const val HAIR = 13f
    const val BRICK = 14f
    const val WALLPAPER = 15f
    const val FLAGSTONE = 16f
    const val LEATHER = 17f
    const val CERAMIC = 18f
    const val PAINTED_WOOD = 19f
    const val WICKER_STRAW = 20f
    const val BARK = 21f
    const val CONCRETE = 22f
    const val GLASS = 23f
    const val WOOD_CATHEDRAL = 24f
    const val WOOD_PINE = 25f
    const val PLASTIC = 26f
    const val VELVET = 27f
    const val MARBLE = 28f
    const val FROSTED_GLASS = 29f
    const val METAL_MATTE = 30f
    const val METAL_POLISHED = 31f
    const val ROCK = 32f
    const val BIRCH_BARK = 33f
    const val PINE_BARK = 34f
    const val PALM_BARK = 35f
    const val MAPLE_BARK = 36f

    fun fromSurfaceKind(kind: com.example.data.model.MaterialSurfaceKind): Float = when (kind) {
        com.example.data.model.MaterialSurfaceKind.WOOD_NATURAL -> WOOD
        com.example.data.model.MaterialSurfaceKind.WOOD_CATHEDRAL -> WOOD_CATHEDRAL
        com.example.data.model.MaterialSurfaceKind.WOOD_PINE -> WOOD_PINE
        com.example.data.model.MaterialSurfaceKind.PAINTED_WOOD -> PAINTED_WOOD
        com.example.data.model.MaterialSurfaceKind.METAL_MATTE -> METAL_MATTE
        com.example.data.model.MaterialSurfaceKind.METAL_BRUSHED -> METAL
        com.example.data.model.MaterialSurfaceKind.METAL_POLISHED -> METAL_POLISHED
        com.example.data.model.MaterialSurfaceKind.PLASTIC_MATTE,
        com.example.data.model.MaterialSurfaceKind.PLASTIC_SATIN,
        com.example.data.model.MaterialSurfaceKind.PLASTIC_GLOSS -> PLASTIC
        com.example.data.model.MaterialSurfaceKind.FABRIC_WOVEN -> FABRIC
        com.example.data.model.MaterialSurfaceKind.FABRIC_VELVET -> VELVET
        com.example.data.model.MaterialSurfaceKind.STONE_MARBLE -> MARBLE
        com.example.data.model.MaterialSurfaceKind.STONE_ASHLAR -> STONE
        com.example.data.model.MaterialSurfaceKind.CERAMIC_GLAZED -> CERAMIC
        com.example.data.model.MaterialSurfaceKind.GLASS_CLEAR,
        com.example.data.model.MaterialSurfaceKind.GLASS_TINTED -> GLASS
        com.example.data.model.MaterialSurfaceKind.GLASS_FROSTED -> FROSTED_GLASS
    }
}

/**
 * Upgraded OpenGL ES 2.0 Shaders with procedural multi-material surface textures,
 * micro-bump normal variation, soft realistic sunlight + warm hemisphere bounce,
 * Fresnel rim depth, glossy Blinn-Phong specular, animated water ripples,
 * fireplace/lantern point lights, ground contact AO, and top-facing snow cover.
 */
object Farm3DShaders {
    private const val TAG = "Farm3DShaders"

    const val LIT_VERTEX_SHADER = """
        uniform mat4 uMVP;
        uniform mat4 uModel;
        #ifdef AVLU_MODEL_UV_TEX
        uniform mat4 uVP;
        uniform mat3 uNormalMat;
        uniform float uWindSway;
        uniform float uWindTime;
        uniform vec4 uPlayerBend;
        attribute vec2 aTexCoord;
        varying vec2 vTexCoord;
        #endif
        attribute vec3 aPos;
        attribute vec3 aNormal;
        attribute vec4 aColor;
        attribute float aSnowMask;
        attribute float aGloss;
        attribute float aMatId;
        varying vec3 vWorldPos;
        varying vec3 vNormal;
        varying vec4 vColor;
        varying float vSnowMask;
        varying float vGloss;
        varying float vMatId;
        void main() {
            vec3 animPos = aPos;
            #ifdef AVLU_MODEL_UV_TEX
            if (uWindSway > 0.001 && aPos.y > 0.02) {
                float hMask = clamp(aPos.y * 0.45, 0.0, 1.35);
                float phase = uWindTime * 1.45 + uModel[3].x * 0.65 + uModel[3].z * 0.45 + aPos.y * 0.35;
                float gust = 0.72 + 0.28 * sin(uWindTime * 0.55 + uModel[3].x * 0.25);
                animPos.x += sin(phase) * uWindSway * hMask * gust;
                animPos.z += cos(phase * 0.83) * uWindSway * 0.55 * hMask * gust;
            }
            #endif
            vec4 worldPos = uModel * vec4(animPos, 1.0);
            #ifdef AVLU_MODEL_UV_TEX
            if (uPlayerBend.w > 0.01 && uWindSway > 0.001 && aPos.y > 0.02 && aPos.y < 2.2) {
                vec2 away = worldPos.xz - uPlayerBend.xz;
                float distSq = dot(away, away);
                float rad = uPlayerBend.w;
                if (distSq < rad * rad && distSq > 0.0001) {
                    float dist = sqrt(distSq);
                    float yGate = 1.0 - smoothstep(1.2, 2.2, abs(worldPos.y - uPlayerBend.y));
                    float falloff = 1.0 - dist / rad;
                    falloff = falloff * falloff * yGate * clamp(aPos.y * 1.2, 0.0, 1.0);
                    vec2 pushDir = away / dist;
                    worldPos.xz += pushDir * (falloff * 0.42);
                    worldPos.y -= falloff * 0.14;
                }
            }
            #endif
            vWorldPos = worldPos.xyz;
            #ifdef AVLU_MODEL_UV_TEX
            vNormal = normalize(uNormalMat * aNormal);
            vTexCoord = aTexCoord;
            #else
            vNormal = normalize(mat3(uModel) * aNormal);
            #endif
            vColor = aColor;
            vSnowMask = aSnowMask;
            vGloss = aGloss;
            vMatId = aMatId;
            #ifdef AVLU_MODEL_UV_TEX
            gl_Position = uVP * worldPos;
            #else
            gl_Position = uMVP * vec4(animPos, 1.0);
            #endif
        }
    """

    const val LIT_FRAGMENT_SHADER = """
        precision mediump float;
        #ifdef GL_FRAGMENT_PRECISION_HIGH
        #define AVLU_HIGHP highp
        #else
        #define AVLU_HIGHP mediump
        #endif
        uniform vec3 uSunDir;
        uniform vec3 uSunColor;
        uniform vec3 uAmbientSky;
        uniform vec3 uAmbientGround;
        uniform vec3 uFogColor;
        uniform float uFogStart;
        uniform float uFogEnd;
        uniform float uSnowCover;
        uniform float uWetness;
        uniform vec3 uPointLight1Pos;
        uniform vec3 uPointLight1Color;
        uniform float uPointLight1Strength;
        uniform vec3 uPointLight2Pos;
        uniform vec3 uPointLight2Color;
        uniform float uPointLight2Strength;
        uniform vec3 uPointLight3Pos;
        uniform vec3 uPointLight3Color;
        uniform float uPointLight3Strength;
        uniform float uIsShadowPass;
        uniform float uThunderFlash;
        uniform vec3 uCameraPos;
        uniform float uTime;
        uniform float uFastShader;
        #ifdef AVLU_MATERIAL_ATLAS
        uniform sampler2D uMaterialAtlas;
        uniform sampler2D uMaterialLut;
        uniform vec2 uAtlasGrid;
        #endif
        #ifdef AVLU_MODEL_UV_TEX
        uniform sampler2D uModelTex;
        uniform float uHasModelTex;
        uniform vec4 uModelTint;
        uniform float uAlphaCutoff;
        varying AVLU_HIGHP vec2 vTexCoord;
        #endif

        varying AVLU_HIGHP vec3 vWorldPos;
        varying vec3 vNormal;
        varying vec4 vColor;
        varying float vSnowMask;
        varying float vGloss;
        varying float vMatId;

        // Lightweight deterministic hash & smooth value noise for crisp procedural textures
        float hash21(vec2 p) {
            p = fract(p * vec2(123.34, 456.21));
            p += dot(p, p + 45.32);
            return fract(p.x * p.y);
        }

        float vnoise(vec2 p) {
            vec2 i = floor(p);
            vec2 f = fract(p);
            f = f * f * (3.0 - 2.0 * f);
            float a = hash21(i);
            float b = hash21(i + vec2(1.0, 0.0));
            float c = hash21(i + vec2(0.0, 1.0));
            float d = hash21(i + vec2(1.0, 1.0));
            return mix(mix(a, b, f.x), mix(c, d, f.x), f.y);
        }

        float fbm(vec2 p) {
            float v = 0.0;
            v += 0.55 * vnoise(p);
            v += 0.30 * vnoise(p * 2.13 + vec2(1.7, 9.2));
            v += 0.15 * vnoise(p * 4.37 + vec2(8.3, 2.8));
            return v;
        }

        // Triplanar 2D coord selector so vertical walls, roofs & floors never stretch!
        AVLU_HIGHP vec2 triUV(AVLU_HIGHP vec3 wp, vec3 n) {
            vec3 an = abs(n);
            if (an.y >= an.x && an.y >= an.z) return wp.xz;
            if (an.x >= an.z) return wp.zy;
            return wp.xy;
        }

        void main() {
            if (uIsShadowPass > 0.5) {
                gl_FragColor = vec4(vColor.rgb, vColor.a);
                return;
            }
            vec3 n = normalize(vNormal);
            vec3 sunD = normalize(uSunDir);
            vec3 viewD = normalize(uCameraPos - vWorldPos);
            AVLU_HIGHP vec2 uv = mod(triUV(vWorldPos, n), 128.0);
            float mat = floor(vMatId + 0.5);

            vec3 baseColor = vColor.rgb;
            float effGloss = vGloss;
            float bumpShade = 1.0;
            float outAlpha = vColor.a;
            bool atlasApplied = false;

            #ifdef AVLU_MODEL_UV_TEX
            baseColor *= uModelTint.rgb;
            outAlpha *= uModelTint.a;
            if (uHasModelTex > 0.5) {
                vec4 modelTexel = texture2D(uModelTex, vTexCoord);
                if (uAlphaCutoff >= 0.0) {
                    if (modelTexel.a < uAlphaCutoff) discard;
                    // Double-sided foliage cards need inverted normals on their back face so leaves stay sunlit.
                    if (!gl_FrontFacing) n = -n;
                }
                baseColor *= modelTexel.rgb;
                outAlpha *= modelTexel.a;
                atlasApplied = true;
            }
            #endif

            #ifdef AVLU_MATERIAL_ATLAS
            // Look up tile availability in the tiny 64x1 LUT first so untextured materials
            // skip sampling the atlas and textured materials skip expensive procedural noise.
            if (!atlasApplied && mat >= 1.0 && mat <= 63.0) {
                vec4 lut = texture2D(uMaterialLut, vec2((mat + 0.5) / 64.0, 0.5));
                if (lut.a > 0.5) {
                    vec2 cell = floor(lut.rg * 255.0 + 0.5);
                    AVLU_HIGHP vec2 tileUv = fract(uv);
                    AVLU_HIGHP vec2 atlasUV = (cell + (vec2(4.0) + tileUv * 248.0) / 256.0) / uAtlasGrid;
                    vec4 surface = texture2D(uMaterialAtlas, atlasUV);
                    baseColor = baseColor * surface.rgb;
                    atlasApplied = true;
                }
            }
            #endif

            if (!atlasApplied && uFastShader < 0.5) {
            // --- Rich Procedural Surface Textures ---
            if (mat == 1.0) {
                // GRASS: organic meadow turf patches, blade tufts & tiny clover speckles
                float macro = fbm(vWorldPos.xz * 0.44);
                float mid = vnoise(vWorldPos.xz * 3.4);
                float blades = vnoise(vec2(vWorldPos.x * 20.0, vWorldPos.z * 9.0 + sin(vWorldPos.x * 3.2) * 0.45));
                float fine = hash21(floor(vWorldPos.xz * 15.0));
                baseColor *= mix(0.80, 1.15, macro);
                baseColor *= mix(0.90, 1.10, mid);
                baseColor = mix(baseColor, baseColor * vec3(1.13, 1.17, 0.85), blades * 0.28);
                if (fine > 0.96 && macro > 0.42) {
                    baseColor = mix(baseColor, vec3(0.96, 0.94, 0.72), 0.26);
                }
                bumpShade = mix(0.87, 1.11, blades);
            } else if (mat == 2.0) {
                // SOIL: crumbly dark earth clods, pebbles, organic furrows & damp micro-specks
                float clod = fbm(vWorldPos.xz * 6.0);
                float grit = vnoise(vWorldPos.xz * 22.0);
                float pebble = hash21(floor(vWorldPos.xz * 12.5));
                float ridge = sin(vWorldPos.z * 16.5 + clod * 1.4) * 0.5 + 0.5;
                baseColor *= mix(0.70, 1.22, clod);
                baseColor *= mix(0.84, 1.14, grit);
                baseColor *= mix(0.86, 1.10, ridge);
                if (pebble > 0.90) {
                    baseColor = mix(baseColor, vec3(0.58, 0.51, 0.43), 0.52);
                }
                bumpShade = mix(0.76, 1.18, grit * 0.6 + ridge * 0.4);
            } else if (mat == 3.0) {
                // WOOD: smooth natural longitudinal grain fibers (no brick-like staggered cross-seams!)
                float warp = vnoise(vec2(uv.x * 1.4, uv.y * 5.2)) * 1.35;
                float grain = sin(uv.y * 22.0 + warp) * 0.5 + 0.5;
                float fine = vnoise(vec2(uv.x * 4.5, uv.y * 16.0));
                baseColor *= mix(0.91, 1.07, grain * 0.65 + fine * 0.35);
                bumpShade = mix(0.95, 1.05, grain);
            } else if (mat == 4.0) {
                // STONE: staggered ashlar masonry blocks with deeper mortar joints & granite flecks
                float row = floor(uv.y * 2.6);
                float xOff = mod(row, 2.0) * 0.5;
                vec2 sUv = vec2(uv.x * 1.9 + xOff, uv.y * 2.6);
                vec2 fUv = fract(sUv);
                float mortarX = smoothstep(0.43, 0.49, abs(fUv.x - 0.5));
                float mortarY = smoothstep(0.41, 0.48, abs(fUv.y - 0.5));
                float mortar = max(mortarX, mortarY);
                float blockVar = 0.85 + 0.28 * hash21(floor(sUv));
                float speckle = vnoise(uv * 18.0);
                baseColor *= blockVar * mix(0.88, 1.12, speckle);
                baseColor = mix(baseColor, vec3(0.54, 0.51, 0.47), mortar * 0.62);
                bumpShade = mix(1.09, 0.72, mortar) * mix(0.91, 1.08, speckle);
            } else if (mat == 5.0) {
                // TILE: crisp glazed ceramic tile grout lines & beveled gloss variation
                vec2 tUv = fract(uv * 3.0);
                float gx = smoothstep(0.44, 0.49, abs(tUv.x - 0.5));
                float gy = smoothstep(0.44, 0.49, abs(tUv.y - 0.5));
                float grout = max(gx, gy);
                float glossVar = vnoise(uv * 7.0);
                float tileVar = 0.94 + 0.12 * hash21(floor(uv * 3.0));
                baseColor = mix(baseColor * tileVar * mix(0.95, 1.05, glossVar), vec3(0.73, 0.75, 0.77), grout * 0.62);
                effGloss = mix(max(effGloss, 0.52), 0.04, grout);
                bumpShade = mix(1.06, 0.76, grout);
            } else if (mat == 6.0) {
                // ROOF: overlapping terracotta shingle courses with drop shadow lip
                float row = floor(uv.y * 3.8);
                float xOff = mod(row, 2.0) * 0.5;
                vec2 rUv = vec2(uv.x * 3.2 + xOff, uv.y * 3.8);
                vec2 fUv = fract(rUv);
                float lip = smoothstep(0.0, 0.16, fUv.y);
                float gap = smoothstep(0.46, 0.50, abs(fUv.x - 0.5));
                float shade = 0.86 + 0.24 * hash21(floor(rUv));
                baseColor *= shade * mix(0.72, 1.07, lip) * mix(1.0, 0.75, gap);
                bumpShade = mix(0.80, 1.08, lip);
            } else if (mat == 7.0) {
                // FABRIC: soft woven linen / knit texture for sofas, rugs, beds & clothes
                float wx = sin(uv.x * 52.0) * 0.5 + 0.5;
                float wy = sin(uv.y * 52.0) * 0.5 + 0.5;
                float weave = mix(wx, wy, 0.5);
                float fold = fbm(uv * 3.6);
                baseColor *= mix(0.90, 1.07, weave) * mix(0.92, 1.08, fold);
                bumpShade = mix(0.93, 1.06, weave);
            } else if (mat == 8.0) {
                // PLASTER: subtle warm brushed stucco wall variation
                float st = fbm(uv * 2.2);
                float fine = vnoise(uv * 11.0);
                baseColor *= mix(0.93, 1.06, st) * mix(0.97, 1.03, fine);
                bumpShade = mix(0.96, 1.04, fine);
            } else if (mat == 9.0) {
                // FOLIAGE: multi-cluster organic leaf shading with deep interior crevices & sunlit outer tips
                float leafCluster = fbm(vWorldPos.xz * 3.8 + vWorldPos.y * 2.9);
                float leafSub = vnoise(vWorldPos.xz * 9.5 - vWorldPos.y * 6.8);
                float leafGrain = vnoise(vec2(vWorldPos.x * 18.0 + vWorldPos.z * 14.0, vWorldPos.y * 16.0));
                float canopyShade = smoothstep(0.20, 0.78, leafCluster * 0.62 + leafSub * 0.38);
                baseColor *= mix(0.64, 1.24, canopyShade);
                baseColor *= mix(0.88, 1.12, leafGrain);
                float topWarm = clamp(dot(n, normalize(vec3(0.35, 0.90, 0.25))), 0.0, 1.0);
                baseColor = mix(baseColor * vec3(0.82, 0.93, 0.88), baseColor * vec3(1.13, 1.14, 0.86), canopyShade * 0.55 + topWarm * 0.25);
                bumpShade = mix(0.76, 1.20, leafSub * 0.6 + leafGrain * 0.4);
            } else if (mat == 10.0) {
                // WATER: recessed translucent water with depth shadow, subtle ripple tint & specular sheen (no heavy trig reflection!)
                float depthNoise = vnoise(vWorldPos.xz * 2.6 + vec2(uTime * 0.08, uTime * 0.05));
                float fineRipple = vnoise(vWorldPos.xz * 7.8 - vec2(uTime * 0.14, uTime * 0.09));
                vec3 deepCol = baseColor * 0.76;
                vec3 clearCol = mix(baseColor, vec3(0.42, 0.80, 0.94), 0.24);
                baseColor = mix(deepCol, clearCol, 0.30 + 0.70 * (depthNoise * 0.65 + fineRipple * 0.35));
                float wNdv = clamp(dot(n, viewD), 0.0, 1.0);
                float fresnel = pow(1.0 - wNdv, 2.2);
                baseColor = mix(baseColor, vec3(0.78, 0.92, 0.98), fresnel * 0.30);
                effGloss = 0.78;
                bumpShade = mix(0.95, 1.06, fineRipple);
                outAlpha = clamp(vColor.a + fresnel * 0.12, 0.44, 0.90);
            } else if (mat == 11.0) {
                // METAL: brushed satin/chrome sheen
                float brush = vnoise(vec2(uv.x * 22.0, uv.y * 4.0));
                baseColor *= mix(0.93, 1.08, brush);
                effGloss = max(effGloss, 0.78);
            } else if (mat == 12.0) {
                // SKIN: subtle warm subsurface softness
                float sub = smoothstep(-0.2, 0.55, dot(n, sunD));
                baseColor = mix(baseColor * vec3(1.02, 0.92, 0.90), baseColor, sub);
            } else if (mat == 13.0) {
                // HAIR: soft directional glossy hair strands
                float strand = sin(uv.x * 38.0 + fbm(uv * 6.0) * 3.0) * 0.5 + 0.5;
                baseColor *= mix(0.88, 1.12, strand);
                effGloss = max(effGloss, 0.32);
            } else if (mat == 14.0) {
                // BRICK: running-bond terracotta/clay bricks with recessed warm mortar
                float row = floor(uv.y * 4.8);
                float xOff = mod(row, 2.0) * 0.5;
                vec2 bUv = vec2(uv.x * 2.6 + xOff, uv.y * 4.8);
                vec2 fUv = fract(bUv);
                float mx = smoothstep(0.42, 0.49, abs(fUv.x - 0.5));
                float my = smoothstep(0.39, 0.47, abs(fUv.y - 0.5));
                float mortar = max(mx, my);
                float bVar = 0.84 + 0.30 * hash21(floor(bUv));
                float grit = vnoise(uv * 20.0);
                baseColor *= bVar * mix(0.90, 1.10, grit);
                baseColor = mix(baseColor, vec3(0.76, 0.72, 0.66), mortar * 0.72);
                bumpShade = mix(1.08, 0.70, mortar) * mix(0.93, 1.07, grit);
            } else if (mat == 15.0) {
                // WALLPAPER: soft vertical woven stripe with gentle linen texture for cozy rooms
                float stripe = smoothstep(0.25, 0.75, sin(uv.x * 16.0) * 0.5 + 0.5);
                float diamond = smoothstep(0.65, 0.92, sin(uv.x * 16.0) * sin(uv.y * 12.0));
                float weave = vnoise(uv * 24.0);
                baseColor *= mix(0.93, 1.06, stripe) * mix(0.96, 1.04, weave);
                baseColor = mix(baseColor, baseColor * vec3(1.06, 1.05, 1.02), diamond * 0.35);
                bumpShade = mix(0.96, 1.04, stripe * 0.5 + weave * 0.5);
            } else if (mat == 16.0) {
                // FLAGSTONE: organic natural garden flagstones & pebbles (no rectangular brick grid!)
                float stoneSpot = vnoise(vWorldPos.xz * 3.6 + vec2(1.7, 3.1));
                float speckle = vnoise(vWorldPos.xz * 14.0);
                float moss = smoothstep(0.68, 0.92, vnoise(vWorldPos.xz * 2.2 + vec2(5.2, 2.9)));
                baseColor *= mix(0.84, 1.14, stoneSpot * 0.62 + speckle * 0.38);
                baseColor = mix(baseColor, baseColor * vec3(0.84, 0.97, 0.76), moss * 0.34);
                bumpShade = mix(0.88, 1.09, speckle);
            } else if (mat == 17.0) {
                // LEATHER: supple pebbled leather for saddles, boots, belts, and ranch vests
                float grain = vnoise(uv * 20.0);
                float crease = fbm(uv * 5.2);
                baseColor *= mix(0.84, 1.12, grain * 0.55 + crease * 0.45);
                effGloss = max(effGloss, 0.28);
                bumpShade = mix(0.90, 1.08, grain);
            } else if (mat == 18.0) {
                // CERAMIC: smooth zero-grout glazed porcelain for bathtub, sink bowls, toilet & mugs
                float glaze = vnoise(uv * 4.5);
                baseColor *= mix(0.96, 1.04, glaze);
                effGloss = max(effGloss, 0.74);
                bumpShade = 1.0;
            } else if (mat == 19.0) {
                // PAINTED_WOOD: smooth satin painted cabinetry & door trim
                float brush = vnoise(vec2(uv.x * 15.0, uv.y * 3.2));
                baseColor *= mix(0.94, 1.05, brush);
                effGloss = max(effGloss, 0.22);
                bumpShade = mix(0.97, 1.03, brush);
            } else if (mat == 20.0) {
                // WICKER_STRAW: woven straw/hay strands & patio wicker
                float wx = sin(uv.x * 38.0 + vnoise(uv * 6.0) * 1.8) * 0.5 + 0.5;
                float wy = sin(uv.y * 32.0) * 0.5 + 0.5;
                float fiber = vnoise(uv * 16.0);
                baseColor *= mix(0.76, 1.15, mix(wx, wy, 0.48) * 0.6 + fiber * 0.4);
                bumpShade = mix(0.82, 1.12, wx * 0.5 + wy * 0.5);
            } else if (mat == 21.0) {
                // BARK: furrowed organic tree bark
                float furrow = sin((vWorldPos.x + vWorldPos.z) * 24.0 + vnoise(uv * 4.0) * 3.5) * 0.5 + 0.5;
                float rough = vnoise(uv * 12.0);
                baseColor *= mix(0.68, 1.12, furrow * 0.65 + rough * 0.35);
                bumpShade = mix(0.78, 1.14, furrow);
            } else if (mat == 22.0) {
                // CONCRETE: clean troweled basic concrete slab for enclosed room floors
                float trowel = fbm(uv * 2.4);
                float speck = vnoise(uv * 16.0);
                baseColor *= mix(0.92, 1.07, trowel * 0.65 + speck * 0.35);
                bumpShade = mix(0.95, 1.04, speck);
            } else if (mat == 23.0) {
                // GLASS: crystal-clear or tinted translucent architectural glass with Fresnel reflection
                float gNdv = abs(dot(n, viewD));
                float gFresnel = pow(1.0 - clamp(gNdv, 0.0, 1.0), 2.8);
                baseColor = mix(baseColor, vec3(0.84, 0.93, 1.0), gFresnel * 0.42);
                effGloss = max(effGloss, 0.86);
                bumpShade = 1.0;
                outAlpha = clamp(vColor.a + gFresnel * 0.22, 0.16, 0.68);
            } else if (mat == 24.0) {
                // WOOD_CATHEDRAL: rich flowing walnut/mahogany/honey cathedral arch grain
                float swirl = fbm(vec2(uv.x * 2.2, uv.y * 0.9));
                float ring = sin((uv.y * 14.0 + swirl * 6.5)) * 0.5 + 0.5;
                float pore = vnoise(vec2(uv.x * 6.5, uv.y * 28.0));
                baseColor *= mix(0.76, 1.12, ring * 0.72 + pore * 0.28);
                bumpShade = mix(0.90, 1.08, ring);
            } else if (mat == 25.0) {
                // WOOD_PINE: light crisp straight Scandinavian grain with occasional soft knots
                float straight = sin(uv.y * 30.0 + vnoise(uv * 3.0) * 0.8) * 0.5 + 0.5;
                float fiber = vnoise(vec2(uv.x * 3.0, uv.y * 22.0));
                float knot = smoothstep(0.87, 0.96, vnoise(uv * 2.8));
                baseColor *= mix(0.90, 1.08, straight * 0.55 + fiber * 0.45);
                baseColor = mix(baseColor, baseColor * 0.72, knot * 0.45);
                bumpShade = mix(0.95, 1.05, straight);
            } else if (mat == 26.0) {
                // PLASTIC: uniform molded polymer with ultra-fine micro-pebble & soft satin/gloss sheen
                float micro = vnoise(uv * 48.0);
                baseColor *= mix(0.97, 1.03, micro);
                float pNdv = clamp(dot(n, viewD), 0.0, 1.0);
                float pFres = pow(1.0 - pNdv, 3.0);
                baseColor = mix(baseColor, vec3(0.96, 0.97, 0.98), pFres * (0.08 + effGloss * 0.14));
                bumpShade = mix(0.98, 1.02, micro);
            } else if (mat == 27.0) {
                // VELVET: plush anisotropic velvet pile that glows softly on grazing Fresnel edges
                float pile = vnoise(uv * 34.0);
                float vNdv = clamp(dot(n, viewD), 0.0, 1.0);
                float sheen = pow(1.0 - vNdv, 2.1);
                baseColor *= mix(0.86, 1.05, pile);
                baseColor = mix(baseColor, min(baseColor * 1.48 + vec3(0.08), vec3(1.0)), sheen * 0.52);
                effGloss = min(effGloss, 0.24);
                bumpShade = mix(0.92, 1.06, pile);
            } else if (mat == 28.0) {
                // MARBLE: flowing mineral veining across polished/honed stone slabs
                float veinSrc = uv.x * 2.6 + uv.y * 1.8 + fbm(uv * 2.8) * 3.8;
                float vein = pow(1.0 - abs(sin(veinSrc)), 6.0);
                float cloud = fbm(uv * 1.6);
                baseColor *= mix(0.92, 1.06, cloud);
                baseColor = mix(baseColor, baseColor * 0.62, vein * 0.58);
                bumpShade = mix(0.97, 1.03, cloud);
            } else if (mat == 29.0) {
                // FROSTED_GLASS: soft acid-etched diffusing glass with subtle sparkle frost
                float frost = vnoise(uv * 32.0);
                float fNdv = abs(dot(n, viewD));
                float fFres = pow(1.0 - clamp(fNdv, 0.0, 1.0), 2.2);
                baseColor = mix(baseColor, vec3(0.94, 0.97, 0.99), frost * 0.26 + fFres * 0.34);
                effGloss = max(effGloss, 0.42);
                bumpShade = mix(0.96, 1.04, frost);
                outAlpha = clamp(vColor.a + fFres * 0.16, 0.42, 0.78);
            } else if (mat == 30.0) {
                // METAL_MATTE: powder-coated / wrought matte iron with fine sandblast texture
                float grit = vnoise(uv * 42.0);
                baseColor *= mix(0.92, 1.08, grit);
                effGloss = clamp(effGloss, 0.20, 0.44);
                bumpShade = mix(0.94, 1.06, grit);
            } else if (mat == 31.0) {
                // METAL_POLISHED: high-sheen chrome, satin brass, copper & champagne gold
                float microBrush = vnoise(vec2(uv.x * 36.0, uv.y * 12.0));
                float mNdv = clamp(dot(n, viewD), 0.0, 1.0);
                float mFres = pow(1.0 - mNdv, 2.5);
                baseColor *= mix(0.94, 1.09, microBrush);
                baseColor = mix(baseColor, min(baseColor * 1.28 + vec3(0.10), vec3(1.0)), mFres * 0.40);
                effGloss = max(effGloss, 0.80);
            } else if (mat == 32.0) {
                // ROCK: faceted natural boulder & gravel grain
                float facet = fbm(uv * 3.4);
                float grit = vnoise(uv * 18.0);
                baseColor *= mix(0.76, 1.15, facet * 0.65 + grit * 0.35);
                bumpShade = mix(0.82, 1.14, facet);
            } else if (mat == 33.0) {
                // BIRCH_BARK: pale horizontal lenticels & dark knot bands
                float band = smoothstep(0.72, 0.92, vnoise(vec2(uv.x * 1.8, uv.y * 12.0)));
                float speck = vnoise(uv * 16.0);
                baseColor *= mix(0.92, 1.08, speck);
                baseColor = mix(baseColor, baseColor * 0.56, band * 0.65);
                bumpShade = mix(0.94, 1.06, speck);
            } else if (mat == 34.0) {
                // PINE_BARK: scaly plated conifer bark
                float plate = fbm(vec2(uv.x * 5.0, uv.y * 7.5));
                float crack = smoothstep(0.22, 0.46, plate);
                baseColor *= mix(0.68, 1.12, crack);
                bumpShade = mix(0.76, 1.14, crack);
            } else if (mat == 35.0) {
                // PALM_BARK: ringed fibrous trunk texture
                float ring = sin(uv.y * 18.0 + vnoise(uv * 5.0) * 1.6) * 0.5 + 0.5;
                float fiber = vnoise(vec2(uv.x * 18.0, uv.y * 4.0));
                baseColor *= mix(0.76, 1.12, ring * 0.6 + fiber * 0.4);
                bumpShade = mix(0.84, 1.12, ring);
            } else if (mat == 36.0) {
                // MAPLE_BARK: vertical hardwood ridges
                float furrow = sin((uv.x + uv.y * 0.12) * 20.0 + vnoise(uv * 4.5) * 2.8) * 0.5 + 0.5;
                baseColor *= mix(0.72, 1.10, furrow);
                bumpShade = mix(0.80, 1.12, furrow);
            }
            } else if (atlasApplied && uFastShader < 0.5) {
                // Keep material specular & grazing-sheen response without paying procedural noise cost.
                if (mat == 5.0) {
                    effGloss = max(effGloss, 0.52);
                } else if (mat == 11.0) {
                    effGloss = max(effGloss, 0.78);
                } else if (mat == 17.0) {
                    effGloss = max(effGloss, 0.28);
                } else if (mat == 18.0) {
                    effGloss = max(effGloss, 0.74);
                } else if (mat == 19.0) {
                    effGloss = max(effGloss, 0.22);
                } else if (mat == 26.0) {
                    float pNdv = clamp(dot(n, viewD), 0.0, 1.0);
                    float pFres = pow(1.0 - pNdv, 3.0);
                    baseColor = mix(baseColor, vec3(0.96, 0.97, 0.98), pFres * (0.08 + effGloss * 0.14));
                } else if (mat == 27.0) {
                    float vNdv = clamp(dot(n, viewD), 0.0, 1.0);
                    float sheen = pow(1.0 - vNdv, 2.1);
                    baseColor = mix(baseColor, min(baseColor * 1.48 + vec3(0.08), vec3(1.0)), sheen * 0.52);
                    effGloss = min(effGloss, 0.24);
                } else if (mat == 30.0) {
                    effGloss = clamp(effGloss, 0.20, 0.44);
                } else if (mat == 31.0) {
                    float mNdv = clamp(dot(n, viewD), 0.0, 1.0);
                    float mFres = pow(1.0 - mNdv, 2.5);
                    baseColor = mix(baseColor, min(baseColor * 1.28 + vec3(0.10), vec3(1.0)), mFres * 0.40);
                    effGloss = max(effGloss, 0.80);
                }
            } else if (!atlasApplied) {
                if (mat == 10.0) {
                    effGloss = 0.65;
                    outAlpha = clamp(vColor.a, 0.44, 0.90);
                } else if (mat == 23.0) {
                    effGloss = max(effGloss, 0.72);
                    outAlpha = clamp(vColor.a, 0.16, 0.68);
                } else if (mat == 29.0) {
                    effGloss = max(effGloss, 0.36);
                    outAlpha = clamp(vColor.a, 0.42, 0.78);
                }
            }

            // Soft natural Lambert + slight wrap for realistic grounded 3D form (not flat Minecraft!)
            float ndl = max(dot(n, sunD), 0.0);
            float wrapNdl = clamp((dot(n, sunD) + 0.25) / 1.25, 0.0, 1.0);
            float sunFactor = mix(ndl, wrapNdl, 0.38);

            float hemi = n.y * 0.5 + 0.5;
            vec3 ambient = mix(uAmbientGround, uAmbientSky, hemi);

            // Subtle vertical contact AO right where furniture/walls/characters meet floor
            float aoGround = mix(0.76, 1.0, smoothstep(-0.02, 0.45, vWorldPos.y));
            if (n.y > 0.96 && vWorldPos.y < 0.14) {
                aoGround = 1.0;
            }

            // Warm point light 1 (skipped cleanly when strength is zero!)
            vec3 light1 = vec3(0.0);
            if (uPointLight1Strength > 0.01) {
                vec3 toL1 = uPointLight1Pos - vWorldPos;
                float d1 = length(toL1);
                float att1 = uPointLight1Strength / (1.0 + d1 * d1 * 0.15);
                float diff1 = max(dot(n, toL1 / max(d1, 0.001)), 0.16);
                light1 = uPointLight1Color * att1 * diff1;
            }

            // Warm point light 2 (skipped cleanly when daytime/zero!)
            vec3 light2 = vec3(0.0);
            if (uPointLight2Strength > 0.01) {
                vec3 toL2 = uPointLight2Pos - vWorldPos;
                float d2 = length(toL2);
                float att2 = uPointLight2Strength / (1.0 + d2 * d2 * 0.14);
                float diff2 = max(dot(n, toL2 / max(d2, 0.001)), 0.12);
                light2 = uPointLight2Color * att2 * diff2;
            }

            // Warm interior house ceiling light (toggled by wall light switch)
            vec3 light3 = vec3(0.0);
            if (uPointLight3Strength > 0.01) {
                vec3 toL3 = uPointLight3Pos - vWorldPos;
                float d3 = length(toL3);
                float att3 = uPointLight3Strength / (1.0 + d3 * d3 * 0.075);
                float diff3 = max(dot(n, toL3 / max(d3, 0.001)), 0.34);
                float interiorMask = 1.0 - smoothstep(6.2, 8.8, d3);
                light3 = uPointLight3Color * att3 * diff3 * interiorMask;
            }

            // Gradual outdoor snow accumulation ONLY on top-facing outdoor surfaces
            float snowFactor = 0.0;
            if (uSnowCover > 0.01 && vSnowMask > 0.01) {
                float snowNoise = (uFastShader > 0.5) ? 0.96 : vnoise(vWorldPos.xz * 3.5);
                snowFactor = clamp(smoothstep(0.36, 0.78, n.y) * vSnowMask * uSnowCover * mix(0.85, 1.08, snowNoise), 0.0, 0.94);
                vec3 snowRgb = vec3(0.94, 0.96, 1.0);
                baseColor = mix(baseColor, snowRgb, snowFactor);
                effGloss = mix(effGloss, 0.25, clamp(snowFactor, 0.0, 0.8));
            }

            // G10 outdoor rain wetness & subtle flat-ground puddle sheen (suppressed indoors & beneath snow)
            if (uWetness > 0.01 && vSnowMask > 0.01 && snowFactor < 0.85) {
                float expose = clamp(smoothstep(0.18, 0.85, n.y) * 0.85 + 0.15, 0.0, 1.0);
                float wetAmt = uWetness * vSnowMask * (1.0 - snowFactor) * expose;
                baseColor *= mix(1.0, 0.74, wetAmt);
                effGloss = mix(effGloss, max(effGloss, 0.62), wetAmt * 0.85);
                if (uFastShader < 0.5 && n.y > 0.90) {
                    float puddleMask = smoothstep(0.56, 0.76, vnoise(vWorldPos.xz * 0.55 + vec2(3.1, 7.4))) *
                        clamp((uWetness - 0.18) / 0.82, 0.0, 1.0) * vSnowMask * (1.0 - snowFactor);
                    vec3 puddleTint = mix(uAmbientSky, uFogColor, 0.45) * 0.92;
                    baseColor = mix(baseColor, mix(baseColor * 0.78, puddleTint, 0.46), puddleMask);
                    effGloss = mix(effGloss, 0.90, puddleMask);
                }
            }

            vec3 rimColor = vec3(0.0);
            vec3 specColor = vec3(0.0);
            float spec = 0.0;
            if (uFastShader < 0.5) {
                // Subtle Fresnel rim highlight for natural silhouette separation
                float ndv = max(dot(n, viewD), 0.0);
                float omNdv = clamp(1.0 - ndv, 0.0, 1.0);
                float rimRaw = omNdv * omNdv * omNdv;
                float rimMask = smoothstep(-0.1, 0.65, n.y) * (1.0 - smoothstep(0.92, 1.0, n.y) * 0.65);
                rimColor = mix(uAmbientSky, uSunColor, 0.50) * rimRaw * rimMask * (0.14 + effGloss * 0.16);

                // Crisp Blinn-Phong specular highlight (colored metallic sheen on metals, neutral on dielectrics)
                vec3 halfVec = normalize(sunD + viewD);
                float specPow = mix(12.0, 56.0, effGloss);
                float isMetal = (mat == 11.0 || mat == 30.0 || mat == 31.0) ? 1.0 : 0.0;
                float specStrength = mix(0.46, 0.72, isMetal);
                specColor = mix(uSunColor, mix(uSunColor, baseColor * 1.25 + vec3(0.08), 0.72), isMetal);
                spec = pow(max(dot(n, halfVec), 0.0001), specPow) * effGloss * specStrength;
            }

            vec3 thunderLight = vec3(0.76, 0.84, 1.0) * uThunderFlash * (0.5 + hemi * 0.5);
            vec3 lightSum = (ambient + uSunColor * sunFactor * 0.88 + thunderLight + light1 + light2 + light3) * aoGround * bumpShade;

            vec3 lit = baseColor * lightSum + rimColor + specColor * spec;

            // Gentle aerial perspective haze
            float camDist = length(vWorldPos - uCameraPos);
            float fogAmt = clamp((camDist - uFogStart) / max(uFogEnd - uFogStart, 1.0), 0.0, 0.48);
            vec3 finalRgb = mix(lit, uFogColor, fogAmt);
            gl_FragColor = vec4(finalRgb, outAlpha);
        }
    """

    const val UNLIT_VERTEX_SHADER = """
        uniform mat4 uVP;
        attribute vec3 aPos;
        attribute vec4 aColor;
        attribute float aPointSize;
        varying vec4 vColor;
        void main() {
            vColor = aColor;
            gl_Position = uVP * vec4(aPos, 1.0);
            gl_PointSize = aPointSize;
        }
    """

    const val UNLIT_FRAGMENT_SHADER = """
        precision mediump float;
        uniform float uIsPoint;
        varying vec4 vColor;
        void main() {
            if (uIsPoint > 0.5) {
                vec2 c = gl_PointCoord - vec2(0.5);
                float r2 = dot(c, c);
                if (r2 > 0.25) discard;
                float soft = smoothstep(0.25, 0.03, r2);
                gl_FragColor = vec4(vColor.rgb, vColor.a * soft);
            } else {
                gl_FragColor = vColor;
            }
        }
    """

    fun compileProgram(vertSrc: String, fragSrc: String): Int {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vertSrc)
        if (vs == 0) return 0
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fragSrc)
        if (fs == 0) {
            GLES20.glDeleteShader(vs)
            return 0
        }
        val program = GLES20.glCreateProgram()
        if (program == 0) {
            GLES20.glDeleteShader(vs)
            GLES20.glDeleteShader(fs)
            return 0
        }
        GLES20.glAttachShader(program, vs)
        GLES20.glAttachShader(program, fs)
        GLES20.glLinkProgram(program)
        val linkStatus = IntArray(1)
        GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, linkStatus, 0)
        if (linkStatus[0] == 0) {
            Log.e(TAG, "Program link error: ${GLES20.glGetProgramInfoLog(program)}")
            GLES20.glDeleteProgram(program)
            GLES20.glDeleteShader(vs)
            GLES20.glDeleteShader(fs)
            return 0
        }
        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)
        return program
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        if (shader == 0) return 0
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        val status = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, status, 0)
        if (status[0] == 0) {
            Log.e(TAG, "Shader compile error: ${GLES20.glGetShaderInfoLog(shader)}")
            GLES20.glDeleteShader(shader)
            return 0
        }
        return shader
    }

    fun isSoftwareRendererName(renderer: String?): Boolean {
        val r = renderer?.lowercase().orEmpty()
        if (r.isBlank()) return false
        return r.contains("swiftshader") ||
            r.contains("llvmpipe") ||
            r.contains("softpipe") ||
            r.contains("emulator") ||
            r.contains("goldfish") ||
            r.contains("ranchu") ||
            r.contains("subzero")
    }
}
