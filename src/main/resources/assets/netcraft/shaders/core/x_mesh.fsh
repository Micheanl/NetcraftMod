#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:fog.glsl>
#include <minecraft:oit.glsl>
#include <minecraft:sample_lightmap.glsl>
#include <netcraft:x_draw.glsl>

uniform sampler2D DiffuseSampler;
uniform sampler2D OpacitySampler;
uniform sampler2D LightmapSampler;

layout(location = 0) in vec2 uv;
layout(location = 1) in vec3 normal;
layout(location = 2) in float sphericalDistance;
layout(location = 3) in float cylindricalDistance;
layout(location = 4) in vec4 vertexColor;
layout(location = 5) in vec3 viewPosition;

#ifndef OIT_ALPHA_ONLY
layout(location = 0) out vec4 fragColor;
#endif

void main() {
    vec4 color = texture(DiffuseSampler, uv) * Tint * vertexColor;
    color.a *= texture(OpacitySampler, uv)[int(Material.z)];
    if (Material.x == 0.0) {
        color.a = 1.0;
    } else if (Material.x == 1.0) {
        if (color.a < Material.y) {
            discard;
        }
        color.a = 1.0;
    } else if (color.a <= 0.0) {
        discard;
    }
#ifdef OIT_ALPHA_ONLY
    executeAlphaOnlyPhase(gl_FragCoord.z, color.a);
#else
    vec3 direction = LightDirection.xyz;
    vec3 surfaceNormal = length(normal) > 0.0 ? normalize(normal) : direction;
    surfaceNormal *= gl_FrontFacing ? 1.0 : -1.0;
    float diffuse = max(0.0, dot(surfaceNormal, direction));
    vec3 reflection = reflect(-direction, surfaceNormal);
    float specular = diffuse > 0.0 && Specular.w > 0.0 && length(viewPosition) > 0.0
        ? pow(max(0.0, dot(reflection, normalize(-viewPosition))), Specular.w) : 0.0;
    vec4 lightmapColor = sample_lightmap(LightmapSampler, ivec2(Material.w, LightDirection.w));
    color.rgb = (color.rgb * (0.55 + diffuse * 0.45) + Specular.rgb * specular) * lightmapColor.rgb + Emissive.rgb;
    vec4 fogColor = FogColor;
#ifdef OIT_ACCUMULATE
    color = sampleColorForAccumulation(color);
    fogColor.rgb *= color.a;
#endif
    fragColor = apply_fog(color, sphericalDistance, cylindricalDistance, FogEnvironmentalStart,
        FogEnvironmentalEnd, FogRenderDistanceStart, FogRenderDistanceEnd, fogColor);
#endif
}
