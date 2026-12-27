package com.example.game

import android.opengl.GLES20

/**
 * Handcrafted GLSL ES 2.0 shaders with Blinn-Phong specular clearcoat, Fresnel rim lighting,
 * atmospheric horizon fog, procedural sky gradient + sun disc, and soft billboard particles.
 */
object Shaders {

    const val LIT_VERT = """
        uniform mat4 uMVP;
        uniform mat4 uModel;
        uniform vec3 uCamPos;
        attribute vec3 aPos;
        attribute vec3 aNormal;
        attribute vec2 aUv;
        varying vec3 vNormal;
        varying vec3 vViewVec;
        varying vec2 vUv;
        varying float vDist;
        void main() {
            vec4 world = uModel * vec4(aPos, 1.0);
            vec3 viewVec = uCamPos - world.xyz;
            vNormal = normalize((uModel * vec4(aNormal, 0.0)).xyz);
            vViewVec = viewVec;
            vUv = aUv;
            vDist = length(viewVec);
            gl_Position = uMVP * vec4(aPos, 1.0);
        }
    """

    // Glossy metallic clearcoat + Fresnel rim shader for cars & showroom
    const val CAR_FRAG = """
        precision mediump float;
        uniform vec3 uBaseColor;
        uniform vec3 uEmissive;
        uniform vec3 uLightDir;
        uniform vec3 uLightColor;
        uniform vec3 uAmbientSky;
        uniform vec3 uAmbientGround;
        uniform vec3 uFogColor;
        uniform float uFogStart;
        uniform float uFogEnd;
        uniform float uShininess;
        uniform float uSpecStrength;
        uniform float uRimStrength;
        varying vec3 vNormal;
        varying vec3 vViewVec;
        varying float vDist;
        void main() {
            vec3 N = normalize(vNormal);
            vec3 V = normalize(vViewVec);
            vec3 L = normalize(uLightDir);
            vec3 H = normalize(L + V);

            float ndl = max(dot(N, L), 0.0);
            // Hemisphere ambient fill (sky above, ground bounce below)
            float hemi = N.y * 0.5 + 0.5;
            vec3 ambient = mix(uAmbientGround, uAmbientSky, hemi);

            // Clearcoat Blinn-Phong specular
            float spec = pow(max(dot(N, H), 0.0001), uShininess) * uSpecStrength;
            // Secondary subtle overhead fill specular for showroom pop
            vec3 L2 = normalize(vec3(-0.35, 0.85, 0.3));
            vec3 H2 = normalize(L2 + V);
            float spec2 = pow(max(dot(N, H2), 0.0001), uShininess * 0.6) * (uSpecStrength * 0.48);

            // Fresnel rim reflection
            float fresnel = pow(max(1.0 - max(dot(N, V), 0.0), 0.0001), 3.0) * uRimStrength;
            vec3 rimColor = mix(uAmbientSky, uLightColor, 0.52);

            vec3 lit = uBaseColor * (ambient + uLightColor * ndl * 0.92)
                     + uLightColor * (spec + spec2)
                     + rimColor * fresnel
                     + uEmissive;

            float fog = clamp((vDist - uFogStart) / max(uFogEnd - uFogStart, 1.0), 0.0, 1.0);
            vec3 finalColor = mix(lit, uFogColor, fog * fog);
            gl_FragColor = vec4(finalColor, 1.0);
        }
    """

    // Textured world shader for road asphalt, curbs, terrain, gantries, skyscrapers
    const val WORLD_FRAG = """
        precision mediump float;
        uniform sampler2D uTex;
        uniform vec3 uTint;
        uniform vec3 uLightDir;
        uniform vec3 uLightColor;
        uniform vec3 uAmbientSky;
        uniform vec3 uAmbientGround;
        uniform vec3 uFogColor;
        uniform float uFogStart;
        uniform float uFogEnd;
        uniform float uSpecStrength;
        uniform float uEmissiveBoost;
        varying vec3 vNormal;
        varying vec3 vViewVec;
        varying vec2 vUv;
        varying float vDist;
        void main() {
            vec4 tex = texture2D(uTex, vUv);
            vec3 N = normalize(vNormal);
            vec3 V = normalize(vViewVec);
            vec3 L = normalize(uLightDir);
            vec3 H = normalize(L + V);

            float ndl = max(dot(N, L), 0.0);
            float hemi = N.y * 0.5 + 0.5;
            vec3 ambient = mix(uAmbientGround, uAmbientSky, hemi);
            float spec = pow(max(dot(N, H), 0.0001), 32.0) * uSpecStrength * ndl;

            vec3 base = tex.rgb * uTint;
            vec3 lit = base * (ambient + uLightColor * ndl * 0.85 + uEmissiveBoost)
                     + uLightColor * spec;

            float fog = clamp((vDist - uFogStart) / max(uFogEnd - uFogStart, 1.0), 0.0, 1.0);
            vec3 finalColor = mix(lit, uFogColor, fog);
            gl_FragColor = vec4(finalColor, tex.a);
        }
    """

    // Smooth atmospheric sky dome with glowing sun/moon disc
    const val SKY_VERT = """
        uniform mat4 uVP;
        attribute vec3 aPos;
        varying vec3 vDir;
        void main() {
            vDir = normalize(aPos);
            gl_Position = uVP * vec4(aPos, 1.0);
        }
    """

    const val SKY_FRAG = """
        precision mediump float;
        uniform vec3 uZenith;
        uniform vec3 uHorizon;
        uniform vec3 uGround;
        uniform vec3 uSunDir;
        uniform vec3 uSunColor;
        uniform float uTime;
        uniform float uStars;
        varying vec3 vDir;
        void main() {
            vec3 d = normalize(vDir);
            float h = d.y;
            vec3 col;
            if (h >= 0.0) {
                float t = pow(max(clamp(h, 0.0, 1.0), 0.0001), 0.55);
                col = mix(uHorizon, uZenith, t);
            } else {
                float t = clamp(-h * 3.0, 0.0, 1.0);
                col = mix(uHorizon, uGround, t);
            }

            // Soft layered atmospheric cloud wisps catching horizon sunlight
            if (h > 0.03) {
                vec2 cloudUv = d.xz / (h + 0.28);
                float w1 = sin(cloudUv.x * 2.1 + uTime * 0.025) * cos(cloudUv.y * 1.7 - uTime * 0.014);
                float w2 = sin(cloudUv.x * 4.3 - cloudUv.y * 3.1 + uTime * 0.035) * 0.5;
                float cloud = smoothstep(0.28, 0.85, w1 + w2) * smoothstep(0.03, 0.24, h) * (1.0 - smoothstep(0.55, 0.92, h));
                vec3 cloudColor = mix(uHorizon * 1.08, uSunColor * 1.05, 0.42);
                col = mix(col, cloudColor, cloud * 0.28);
            }

            // Subtle crisp twilight/night stars
            if (uStars > 0.01 && h > 0.10) {
                float sGrid = sin(d.x * 165.0) * sin(d.y * 185.0) * sin(d.z * 145.0);
                float star = smoothstep(0.93, 0.99, sGrid) * smoothstep(0.10, 0.40, h);
                col += vec3(0.92, 0.96, 1.0) * star * uStars;
            }

            float sunDot = max(dot(d, normalize(uSunDir)), 0.0001);
            float halo = pow(sunDot, 10.0) * 0.46;
            float innerHalo = pow(sunDot, 48.0) * 0.52;
            float disc = pow(sunDot, 260.0) * 1.55;
            col += uSunColor * (halo + innerHalo + disc);
            gl_FragColor = vec4(col, 1.0);
        }
    """

    // Simple unlit textured transparent quad (shadows, particles, flames, glowing lights)
    const val SPRITE_VERT = """
        uniform mat4 uMVP;
        attribute vec3 aPos;
        attribute vec2 aUv;
        varying vec2 vUv;
        void main() {
            vUv = aUv;
            gl_Position = uMVP * vec4(aPos, 1.0);
        }
    """

    const val SPRITE_FRAG = """
        precision mediump float;
        uniform sampler2D uTex;
        uniform vec4 uColor;
        varying vec2 vUv;
        void main() {
            vec4 t = texture2D(uTex, vUv);
            gl_FragColor = vec4(t.rgb * uColor.rgb, t.a * uColor.a);
        }
    """

    fun compileProgram(vertSrc: String, fragSrc: String): Int {
        val vs = compileShader(GLES20.GL_VERTEX_SHADER, vertSrc)
        val fs = compileShader(GLES20.GL_FRAGMENT_SHADER, fragSrc)
        val program = GLES20.glCreateProgram()
        GLES20.glAttachShader(program, vs)
        GLES20.glAttachShader(program, fs)
        GLES20.glLinkProgram(program)
        val linked = IntArray(1)
        GLES20.glGetProgramiv(program, GLES20.GL_LINK_STATUS, linked, 0)
        if (linked[0] == 0) {
            val log = GLES20.glGetProgramInfoLog(program)
            GLES20.glDeleteProgram(program)
            throw RuntimeException("Shader link error: $log")
        }
        GLES20.glDeleteShader(vs)
        GLES20.glDeleteShader(fs)
        return program
    }

    private fun compileShader(type: Int, src: String): Int {
        val shader = GLES20.glCreateShader(type)
        GLES20.glShaderSource(shader, src)
        GLES20.glCompileShader(shader)
        val compiled = IntArray(1)
        GLES20.glGetShaderiv(shader, GLES20.GL_COMPILE_STATUS, compiled, 0)
        if (compiled[0] == 0) {
            val log = GLES20.glGetShaderInfoLog(shader)
            GLES20.glDeleteShader(shader)
            throw RuntimeException("Shader compile error: $log")
        }
        return shader
    }
}
