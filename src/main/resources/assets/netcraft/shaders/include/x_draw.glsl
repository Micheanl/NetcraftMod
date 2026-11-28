layout(std140) uniform MeshDraw {
    mat4 View;
    vec4 Tint;
    vec4 Material;
    vec4 LightDirection;
    vec4 Emissive;
    vec4 Specular;
    mat4 Joints[253];
};
