package com.micheanl.netcraftmod.client.model.render;

import com.micheanl.netcraftmod.Netcraft;
import com.mojang.renderpearl.api.GpuFormat;
import com.mojang.renderpearl.api.pipeline.BindGroupLayout;
import com.mojang.renderpearl.api.pipeline.BlendFunction;
import com.mojang.renderpearl.api.pipeline.ColorTargetState;
import com.mojang.renderpearl.api.pipeline.CompareOp;
import com.mojang.renderpearl.api.pipeline.DepthStencilState;
import com.mojang.renderpearl.api.pipeline.PrimitiveTopology;
import com.mojang.renderpearl.api.pipeline.RenderPipeline;
import com.mojang.renderpearl.api.pipeline.UniformType;
import com.mojang.renderpearl.api.vertex.VertexFormat;
import net.minecraft.client.renderer.BindGroupLayouts;
import net.minecraft.client.renderer.oit.OitPipelineSet;
import net.minecraft.client.renderer.oit.OitStage;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.event.RegisterRenderPipelinesEvent;

public final class Pipelines {
    static final VertexFormat VERTEX = VertexFormat.builder(0)
            .addAttribute("Position", GpuFormat.RGB32_FLOAT)
            .addAttribute("Normal", GpuFormat.RGB32_FLOAT)
            .addAttribute("TexCoord", GpuFormat.RG32_FLOAT)
            .addAttribute("JointIndices", GpuFormat.RGBA32_UINT)
            .addAttribute("JointWeights", GpuFormat.RGBA32_FLOAT)
            .addAttribute("VertexColor", GpuFormat.RGBA32_FLOAT)
            .build();
    private static final RenderPipeline SOLID = solid(false);
    private static final RenderPipeline SOLID_DOUBLE = solid(true);
    private static final RenderPipeline BLEND = blend(false);
    private static final RenderPipeline BLEND_DOUBLE = blend(true);
    private static final OitPipelineSet OIT = oit(false);
    private static final OitPipelineSet OIT_DOUBLE = oit(true);

    private Pipelines() {
    }

    public static void register(RegisterRenderPipelinesEvent event) {
        event.registerPipeline(SOLID);
        event.registerPipeline(SOLID_DOUBLE);
        event.registerPipeline(BLEND);
        event.registerPipeline(BLEND_DOUBLE);
        event.registerOitPipelineSet(OIT);
        event.registerOitPipelineSet(OIT_DOUBLE);
    }

    static RenderPipeline select(boolean translucent, boolean doubleSided, OitStage stage) {
        if (stage != null) {
            return (doubleSided ? OIT_DOUBLE : OIT).getPipeline(stage);
        }
        if (!translucent) {
            return doubleSided ? SOLID_DOUBLE : SOLID;
        }
        return doubleSided ? BLEND_DOUBLE : BLEND;
    }

    private static RenderPipeline solid(boolean doubleSided) {
        return pipeline(doubleSided)
                .withLocation(id(doubleSided ? "pipeline/x_solid_double" : "pipeline/x_solid"))
                .withColorTargetState(ColorTargetState.DEFAULT)
                .withDepthStencilState(DepthStencilState.DEFAULT)
                .build();
    }

    private static RenderPipeline blend(boolean doubleSided) {
        return pipeline(doubleSided)
                .withLocation(id(doubleSided ? "pipeline/x_blend_double" : "pipeline/x_blend"))
                .withColorTargetState(new ColorTargetState(BlendFunction.TRANSLUCENT))
                .withDepthStencilState(new DepthStencilState(CompareOp.GREATER_THAN_OR_EQUAL, false))
                .build();
    }

    private static OitPipelineSet oit(boolean doubleSided) {
        return OitPipelineSet.builder(id(doubleSided ? "x_mesh_double" : "x_mesh"), pipeline(doubleSided)).build();
    }

    private static RenderPipeline.Builder pipeline(boolean doubleSided) {
        return RenderPipeline.builder()
                .withVertexShader(id("core/x_mesh"))
                .withFragmentShader(id("core/x_mesh"))
                .withBindGroupLayout(BindGroupLayouts.PROJECTION)
                .withBindGroupLayout(BindGroupLayouts.FOG)
                .withBindGroupLayout(BindGroupLayout.builder()
                        .withUniform("MeshDraw", UniformType.UNIFORM_BUFFER)
                        .withUniform("DiffuseSampler", UniformType.COMBINED_IMAGE_SAMPLER)
                        .withUniform("OpacitySampler", UniformType.COMBINED_IMAGE_SAMPLER)
                        .withUniform("LightmapSampler", UniformType.COMBINED_IMAGE_SAMPLER)
                        .build())
                .withVertexBinding(0, VERTEX)
                .withPrimitiveTopology(PrimitiveTopology.TRIANGLES)
                .withCull(!doubleSided);
    }

    private static Identifier id(String path) {
        return Identifier.fromNamespaceAndPath(Netcraft.MODID, path);
    }
}
