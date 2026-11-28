#version 330
#extension GL_ARB_separate_shader_objects : require

#include <minecraft:projection.glsl>
#include <minecraft:fog.glsl>
#include <netcraft:x_draw.glsl>

layout(location = 0) in vec3 Position;
layout(location = 1) in vec3 Normal;
layout(location = 2) in vec2 TexCoord;
layout(location = 3) in uvec4 JointIndices;
layout(location = 4) in vec4 JointWeights;
layout(location = 5) in vec4 VertexColor;

layout(location = 0) out vec2 uv;
layout(location = 1) out vec3 normal;
layout(location = 2) out float sphericalDistance;
layout(location = 3) out float cylindricalDistance;
layout(location = 4) out vec4 vertexColor;
layout(location = 5) out vec3 viewPosition;

void main() {
    mat4 skin = Joints[JointIndices.x] * JointWeights.x
              + Joints[JointIndices.y] * JointWeights.y
              + Joints[JointIndices.z] * JointWeights.z
              + Joints[JointIndices.w] * JointWeights.w;
    mat4 transform = View * skin;
    vec4 position = transform * vec4(Position, 1.0);
    gl_Position = ProjMat * position;
    viewPosition = position.xyz;
    uv = TexCoord;
    vertexColor = VertexColor;
    mat3 basis = mat3(transform);
    normal = abs(determinant(basis)) > 0.00000001 ? transpose(inverse(basis)) * Normal : Normal;
    sphericalDistance = fog_spherical_distance(position.xyz);
    cylindricalDistance = fog_cylindrical_distance(position.xyz);
}
