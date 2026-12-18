#version 150

uniform sampler2D Sampler0;
uniform vec4 ColorModulator;
uniform float GameTime;

in vec4 vertexColor;

out vec4 fragColor;

const float LIGHT_THRESHOLD_LOW = 0.30;
const float LIGHT_THRESHOLD_HIGH = 0.75;
const float DISTORTION_STRENGTH = 0.004;
const float DISTORTION_FREQUENCY = 48.0;
const float DISTORTION_SPEED = 6.2831853 * 600.0 / 24000.0;

void main() {
    vec2 screenUv = gl_FragCoord.xy / vec2(textureSize(Sampler0, 0));
    float ticks = GameTime * 24000.0;
    vec2 distortion = vec2(
        sin(screenUv.y * DISTORTION_FREQUENCY + ticks * DISTORTION_SPEED),
        cos(screenUv.x * DISTORTION_FREQUENCY + ticks * DISTORTION_SPEED))
        * DISTORTION_STRENGTH;

    vec3 reflectedColor = texture(Sampler0, clamp(screenUv + distortion, vec2(0.0), vec2(1.0))).rgb;
    float luminance = dot(reflectedColor, vec3(0.2126, 0.7152, 0.0722));
    float lightMask = smoothstep(LIGHT_THRESHOLD_LOW, LIGHT_THRESHOLD_HIGH, luminance);
    float reflectionStrength = lightMask * vertexColor.a * ColorModulator.a;

    fragColor = vec4(reflectedColor * ColorModulator.rgb * reflectionStrength, 1.0);
}
