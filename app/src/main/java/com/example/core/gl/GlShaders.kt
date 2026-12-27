package com.example.core.gl

import android.opengl.GLES30
import android.util.Log

/**
 * Custom GLSL ES 3.0 shaders for realistic cricket stadium rendering:
 * PBR-lite directional sun + hemisphere sky/ground ambient + floodlight specular sheen +
 * rim highlights + distance atmospheric fog + emissive glow + dynamic sky dome.
 */
object GlShaders {

    val MAIN_VERTEX = """#version 300 es
        precision highp float;
        layout(location = 0) in vec3 aPosition;
        layout(location = 1) in vec3 aNormal;
        layout(location = 2) in vec2 aTexCoord;

        uniform mat4 uMVP;
        uniform mat4 uModel;

        out vec3 vWorldPos;
        out vec3 vNormal;
        out vec2 vTexCoord;

        void main() {
            vec4 worldPos = uModel * vec4(aPosition, 1.0);
            vWorldPos = worldPos.xyz;
            vNormal = normalize(mat3(uModel) * aNormal);
            vTexCoord = aTexCoord;
            gl_Position = uMVP * vec4(aPosition, 1.0);
        }
    """.trimIndent()

    val MAIN_FRAGMENT = """#version 300 es
        precision mediump float;

        in vec3 vWorldPos;
        in vec3 vNormal;
        in vec2 vTexCoord;

        uniform sampler2D uTexture;
        uniform int uUseTexture;
        uniform vec4 uColor;
        uniform vec3 uCameraPos;
        uniform vec3 uLightDir;
        uniform vec3 uLightColor;
        uniform vec3 uSkyColor;
        uniform vec3 uGroundAmbient;
        uniform vec3 uFogColor;
        uniform float uFogDensity;
        uniform float uSpecStrength;
        uniform float uShininess;
        uniform float uEmissive;
        uniform float uNightFactor;

        out vec4 fragColor;

        void main() {
            vec4 baseCol = uColor;
            if (uUseTexture == 1) {
                baseCol = texture(uTexture, vTexCoord) * uColor;
            }

            vec3 N = normalize(vNormal);
            vec3 L = normalize(uLightDir);
            vec3 V = normalize(uCameraPos - vWorldPos);
            vec3 H = normalize(L + V);

            // Hemisphere ambient (soft sky blue top, warm turf bounce bottom)
            float hemi = N.y * 0.5 + 0.5;
            vec3 ambient = mix(uGroundAmbient, uSkyColor, hemi) * 0.62;

            // Main directional key light
            float ndl = max(dot(N, L), 0.0);
            vec3 diffuse = uLightColor * ndl * 0.92;

            // Floodlight secondary fill from stadium towers during evening/night
            vec3 flDir1 = normalize(vec3(45.0, 32.0, 45.0) - vWorldPos);
            vec3 flDir2 = normalize(vec3(-45.0, 32.0, -45.0) - vWorldPos);
            float fl1 = max(dot(N, flDir1), 0.0);
            float fl2 = max(dot(N, flDir2), 0.0);
            vec3 floodFill = vec3(0.95, 0.97, 1.0) * (fl1 + fl2) * (0.28 + 0.55 * uNightFactor);

            // Blinn-Phong specular reflection + stadium Fresnel rim
            float spec = pow(max(dot(N, H), 0.0), uShininess) * uSpecStrength * ndl;
            float rim = pow(1.0 - max(dot(N, V), 0.0), 3.0) * 0.22 * (0.4 + 0.6 * uNightFactor);

            vec3 lit = baseCol.rgb * (ambient + diffuse + floodFill) + vec3(spec) + uLightColor * rim;
            lit = mix(lit, baseCol.rgb * 1.45, clamp(uEmissive, 0.0, 1.0));

            // Exponential atmospheric distance fog
            float dist = length(uCameraPos - vWorldPos);
            float fogFactor = clamp(exp(-pow(dist * uFogDensity, 1.45)), 0.0, 1.0);
            vec3 finalRgb = mix(uFogColor, lit, fogFactor);

            // Subtle ACES-style highlight rolloff
            finalRgb = finalRgb / (finalRgb + vec3(0.28)) * 1.18;
            fragColor = vec4(finalRgb, baseCol.a);
        }
    """.trimIndent()

    val SKY_VERTEX = """#version 300 es
        precision highp float;
        layout(location = 0) in vec3 aPosition;
        uniform mat4 uMVP;
        out vec3 vDir;
        void main() {
            vDir = normalize(aPosition);
            gl_Position = uMVP * vec4(aPosition, 1.0);
        }
    """.trimIndent()

    val SKY_FRAGMENT = """#version 300 es
        precision mediump float;
        in vec3 vDir;
        uniform vec3 uZenithColor;
        uniform vec3 uHorizonColor;
        uniform vec3 uSunDir;
        uniform vec3 uSunColor;
        out vec4 fragColor;
        void main() {
            float h = clamp(vDir.y, 0.0, 1.0);
            vec3 sky = mix(uHorizonColor, uZenithColor, pow(h, 0.55));
            float sunAmt = max(dot(normalize(vDir), normalize(uSunDir)), 0.0);
            sky += uSunColor * pow(sunAmt, 90.0) * 0.9;
            sky += uSunColor * pow(sunAmt, 12.0) * 0.22;
            fragColor = vec4(sky, 1.0);
        }
    """.trimIndent()

    fun compileProgram(vertSrc: String, fragSrc: String): Int {
        val vs = compileShader(GLES30.GL_VERTEX_SHADER, vertSrc)
        val fs = compileShader(GLES30.GL_FRAGMENT_SHADER, fragSrc)
        val prog = GLES30.glCreateProgram()
        GLES30.glAttachShader(prog, vs)
        GLES30.glAttachShader(prog, fs)
        GLES30.glLinkProgram(prog)
        val linked = IntArray(1)
        GLES30.glGetProgramiv(prog, GLES30.GL_LINK_STATUS, linked, 0)
        if (linked[0] == 0) {
            Log.e("GlShaders", "Link error: ${GLES30.glGetProgramInfoLog(prog)}")
        }
        GLES30.glDeleteShader(vs)
        GLES30.glDeleteShader(fs)
        return prog
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES30.glCreateShader(type)
        GLES30.glShaderSource(shader, src)
        GLES30.glCompileShader(shader)
        val compiled = IntArray(1)
        GLES30.glGetShaderiv(shader, GLES30.GL_COMPILE_STATUS, compiled, 0)
        if (compiled[0] == 0) {
            Log.e("GlShaders", "Compile error: ${GLES30.glGetShaderInfoLog(shader)}")
        }
        return shader
    }
}
