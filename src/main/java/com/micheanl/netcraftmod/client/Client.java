package com.micheanl.netcraftmod.client;

import com.micheanl.netcraftmod.Netcraft;
import com.micheanl.netcraftmod.client.camera.View;
import com.micheanl.netcraftmod.client.interaction.Cursor;
import com.micheanl.netcraftmod.client.interaction.Reticle;
import com.micheanl.netcraftmod.client.model.asset.ModelAsset;
import com.micheanl.netcraftmod.client.model.asset.Models;
import com.micheanl.netcraftmod.client.model.render.Instances;
import com.micheanl.netcraftmod.client.model.render.Pipelines;
import com.micheanl.netcraftmod.client.model.render.Placement;
import com.micheanl.netcraftmod.client.model.render.Renderer;
import java.util.Map;
import net.minecraft.resources.Identifier;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.event.AddClientReloadListenersEvent;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.common.NeoForge;

@Mod(value = Netcraft.MODID, dist = Dist.CLIENT)
public final class Client {
    private static final Models MODELS = new Models();
    private static final Instances INSTANCES = new Instances();
    private static final Renderer RENDERER = new Renderer();

    public Client(IEventBus modBus) {
        modBus.addListener(Client::registerModels);
        modBus.addListener(Pipelines::register);

        var bus = NeoForge.EVENT_BUS;
        View.register(bus);
        bus.addListener(Cursor::tick);
        bus.addListener(Cursor::scroll);
        bus.addListener(new Reticle()::extract);
        bus.addListener(new Placement(MODELS, INSTANCES)::extract);
        bus.addListener(RENDERER::prepare);
        bus.addListener(RENDERER::solid);
        bus.addListener(RENDERER::translucent);
        bus.addListener(RENDERER::oit);
        bus.addListener(Client::loggedOut);
    }

    public static Instances instances() {
        return INSTANCES;
    }

    public static Map<Identifier, ModelAsset> models() {
        return MODELS.assets();
    }

    private static void registerModels(AddClientReloadListenersEvent event) {
        event.addListener(Identifier.fromNamespaceAndPath(Netcraft.MODID, "x_models"), MODELS);
    }

    private static void loggedOut(ClientPlayerNetworkEvent.LoggingOut event) {
        INSTANCES.clear();
        RENDERER.close();
    }
}
