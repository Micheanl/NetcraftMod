package com.micheanl.netcraftmod.client.model.render;

import com.micheanl.netcraftmod.client.model.asset.ModelAsset;
import com.micheanl.netcraftmod.client.model.asset.Surface;
import com.micheanl.netcraftmod.client.model.scene.Mesh;
import com.micheanl.netcraftmod.client.model.scene.Playback;
import com.micheanl.netcraftmod.client.model.scene.Pose;
import com.micheanl.netcraftmod.client.model.scene.Scene;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.renderpearl.api.buffers.GpuBuffer;
import com.mojang.renderpearl.api.commands.CommandEncoder;
import com.mojang.renderpearl.api.commands.RenderPass;
import com.mojang.renderpearl.api.device.GpuDevice;
import com.mojang.renderpearl.api.pipeline.IndexType;
import com.mojang.renderpearl.api.textures.AddressMode;
import com.mojang.renderpearl.api.textures.FilterMode;
import com.mojang.renderpearl.api.textures.GpuTextureView;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashMap;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.oit.OitStage;
import net.minecraft.client.renderer.state.level.LevelRenderState;
import net.minecraft.resources.Identifier;
import net.neoforged.neoforge.client.event.PrepareRenderBuffersEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;
import org.joml.Matrix4f;
import org.joml.Vector3f;

public final class Renderer implements AutoCloseable {
    private static final Playback BIND = new Playback.Bind();
    private final Pose pose = new Pose();
    private final Partitions partitions = new Partitions();
    private final Uniforms uniforms = new Uniforms();
    private final Textures textures = new Textures();
    private final Map<Mesh, Geometry> geometry = new IdentityHashMap<>();
    private final Map<DrawKey, GpuBuffer> palettes = new HashMap<>();
    private final Map<Mesh, List<Mesh>> batches = new IdentityHashMap<>();
    private Map<Identifier, ModelAsset> assets;
    private LevelRenderState frame;
    private final List<Draw> solid = new ArrayList<>();
    private final List<Draw> translucent = new ArrayList<>();

    public void prepare(PrepareRenderBuffersEvent event) {
        var state = event.getLevelRenderState();
        var extracted = state.getRenderData(Placement.KEY);
        if (extracted == null) {
            close();
            return;
        }
        if (assets != extracted.assets()) {
            close();
            assets = extracted.assets();
        }

        frame = state;
        solid.clear();
        translucent.clear();
        if (extracted.placements().isEmpty()) {
            discardUnused(Set.of());
            return;
        }

        var device = RenderSystem.getDevice();
        var encoder = device.createCommandEncoder();
        var active = new HashSet<DrawKey>();
        for (var placement : extracted.placements()) {
            prepareInstance(frame, device, encoder, placement, active);
        }
        discardUnused(active);
        translucent.sort(Comparator.comparingDouble(Draw::distance).reversed());
    }

    private void prepareInstance(LevelRenderState state, GpuDevice device, CommandEncoder encoder,
                                 Placement.Entry placement, Set<DrawKey> active) {
        var instance = placement.instance();
        var asset = placement.asset();
        var scene = asset.scene();
        var globals = placement.transforms() == null ? pose.sample(scene, asset.selectAnimation(instance.animation()),
                instance.playback(), placement.seconds(), instance.transition()) : placement.transforms();
        var delta = instance.position().subtract(state.cameraRenderState.pos);
        var view = new Matrix4f(state.cameraRenderState.viewRotationMatrix)
                .translate((float) delta.x, (float) delta.y, (float) delta.z)
                .rotateY((float) Math.toRadians(instance.yaw()))
                .scale((float) (instance.scale() * asset.scale()));
        var lightDirection = state.cameraRenderState.viewRotationMatrix.transformDirection(new Vector3f(0.35F, 0.8F, 0.48F)).normalize();
        var context = new DrawContext(placement.id(), device, encoder, active, placement.lightCoords(), lightDirection);
        var assembly = placement.assembly();
        var surfaces = assembly.surfaces() == null ? asset.surfaces() : assembly.surfaces();
        if (assembly.parts().isEmpty()) {
            prepareModel(context, null, scene, surfaces, view, globals, Set.of());
            return;
        }

        var hidden = new HashSet<Integer>();
        assembly.parts().values().forEach(part -> hidden.addAll(part.hidden()));
        prepareModel(context, null, scene, surfaces, view, globals, hidden);
        assembly.parts().forEach((slot, part) -> {
            var model = part.asset();
            if (part.rig() != null) {
                prepareModel(context, slot, model.scene(), model.surfaces(), view, part.rig().pose(globals), Set.of());
            } else {
                var bone = globals[part.socket()];
                var head = placement.head();
                var attachment = view.mul(part.headTurn() && head != null ? head.orient(bone) : bone, new Matrix4f())
                        .scale((float) model.scale());
                var bind = pose.sample(model.scene(), null, BIND, placement.seconds());
                prepareModel(context, slot, model.scene(), model.surfaces(), attachment, bind, Set.of());
            }
        });
    }

    private void prepareModel(DrawContext context, String slot, Scene scene, List<Surface> surfaces, Matrix4f view,
                              Matrix4f[] globals, Set<Integer> hidden) {
        for (int node = 0; node < scene.nodes().size(); node++) {
            if (hidden.contains(node)) {
                continue;
            }
            for (int meshIndex : scene.nodes().get(node).meshes()) {
                Mesh mesh = scene.meshes().get(meshIndex);
                if (mesh.indices().length == 0) {
                    continue;
                }
                var material = surfaces.get(mesh.material());
                var parts = batches.computeIfAbsent(mesh, partitions::split);
                for (int part = 0; part < parts.size(); part++) {
                    var batch = parts.get(part);
                    var key = new DrawKey(context.id(), slot, node, meshIndex, part);
                    context.active().add(key);
                    var gpu = geometry.computeIfAbsent(batch, source -> Geometry.upload(context.device(), source));
                    var buffer = palettes.computeIfAbsent(key, ignored -> uniforms.create(context.device()));
                    uniforms.upload(context.encoder(), buffer, view, material, batch, node, globals, context.lightCoords(), context.lightDirection());
                    var center = view.transformPosition(globals[node].transformPosition(gpu.center(), new Vector3f()));
                    var draw = new Draw(gpu, buffer, textures.get(context.device(), material.texture()),
                            textures.get(context.device(), material.opacityTexture()), material.doubleSided(), center.lengthSquared());
                    (material.alphaMode() == Surface.AlphaMode.BLEND ? translucent : solid).add(draw);
                }
            }
        }
    }

    private void discardUnused(Set<DrawKey> active) {
        palettes.entrySet().removeIf(entry -> {
            if (active.contains(entry.getKey())) {
                return false;
            }
            entry.getValue().close();
            return true;
        });
    }

    public void solid(RenderLevelStageEvent.AfterOpaqueFeatures event) {
        if (event.getLevelRenderState() == frame) {
            draw(event.getRenderPass(), solid, false, null);
        }
    }

    public void translucent(RenderLevelStageEvent.AfterTranslucentFeatures event) {
        if (event.getLevelRenderState() == frame) {
            draw(event.getRenderPass(), translucent, true, null);
        }
    }

    public void oit(RenderLevelStageEvent.OitTranslucent event) {
        if (event.getLevelRenderState() == frame) {
            draw(event.getRenderPass(), translucent, true, event.getOitStage());
        }
    }

    private void draw(RenderPass pass, List<Draw> draws, boolean blend, OitStage stage) {
        if (draws.isEmpty()) {
            return;
        }
        var lightmap = Minecraft.getInstance().gameRenderer.levelLightmap();
        if (lightmap == null) {
            return;
        }
        var sampler = RenderSystem.getSamplerCache().getSampler(
                AddressMode.REPEAT, AddressMode.REPEAT, FilterMode.NEAREST, FilterMode.NEAREST, false);
        var lightmapSampler = RenderSystem.getSamplerCache().getSampler(
                AddressMode.CLAMP_TO_EDGE, AddressMode.CLAMP_TO_EDGE, FilterMode.LINEAR, FilterMode.LINEAR, false);
        for (Draw draw : draws) {
            pass.setPipeline(RenderSystem.getCompiledPipeline(Pipelines.select(blend, draw.doubleSided(), stage)));
            pass.setUniform("MeshDraw", draw.palette());
            pass.setUniform("DiffuseSampler", draw.diffuse(), sampler);
            pass.setUniform("OpacitySampler", draw.opacity(), sampler);
            pass.setUniform("LightmapSampler", lightmap, lightmapSampler);
            pass.setVertexBuffer(0, draw.geometry().vertices().slice());
            pass.setIndexBuffer(draw.geometry().indices(), IndexType.INT);
            pass.drawIndexed(draw.geometry().indexCount(), 1, 0, 0, 0);
        }
    }

    @Override
    public void close() {
        palettes.values().forEach(GpuBuffer::close);
        palettes.clear();
        geometry.values().forEach(Geometry::close);
        geometry.clear();
        textures.close();
        batches.clear();
        solid.clear();
        translucent.clear();
        frame = null;
        assets = null;
    }

    private record DrawContext(UUID id, GpuDevice device, CommandEncoder encoder, Set<DrawKey> active,
                               int lightCoords, Vector3f lightDirection) {
    }

    private record DrawKey(UUID id, String slot, int node, int mesh, int part) {
    }

    private record Draw(Geometry geometry, GpuBuffer palette, GpuTextureView diffuse, GpuTextureView opacity,
                        boolean doubleSided, double distance) {
    }
}
