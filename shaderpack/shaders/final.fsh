#version 120
#define BLOOM 0.35 // [0.0 0.2 0.35 0.5 0.8]
#define SATURATION 1.20 // [1.0 1.1 1.2 1.35 1.5]
#define VIGNETTE 0.30 // [0.0 0.15 0.3 0.45]
#define PURPLE 0.04 // [0.0 0.02 0.04 0.08]

uniform sampler2D colortex0;
uniform float viewWidth;
uniform float viewHeight;
varying vec2 uv;

void main() {
    vec3 color = texture2D(colortex0, uv).rgb;

    vec2 px = vec2(3.0 / viewWidth, 3.0 / viewHeight);
    vec3 glow = vec3(0.0);
    for (int x = -2; x <= 2; x++) {
        for (int y = -2; y <= 2; y++) {
            vec3 s = texture2D(colortex0, uv + vec2(x, y) * px).rgb;
            glow += max(s - 0.7, 0.0);
        }
    }
    color += glow / 25.0 * BLOOM * 3.0;

    float gray = dot(color, vec3(0.299, 0.587, 0.114));
    color = mix(vec3(gray), color, SATURATION);
    color += vec3(PURPLE * 0.6, 0.0, PURPLE) * (1.0 - gray);

    float dist = distance(uv, vec2(0.5));
    color *= 1.0 - VIGNETTE * smoothstep(0.35, 0.75, dist);

    gl_FragColor = vec4(color, 1.0);
}
