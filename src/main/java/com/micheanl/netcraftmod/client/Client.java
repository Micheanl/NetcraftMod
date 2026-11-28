package com.micheanl.netcraftmod.client;

import com.micheanl.netcraftmod.Netcraft;
import com.micheanl.netcraftmod.client.camera.View;
import com.micheanl.netcraftmod.client.interaction.Cursor;
import com.micheanl.netcraftmod.client.interaction.Facing;
import com.micheanl.netcraftmod.client.interaction.Reticle;
import com.micheanl.netcraftmod.client.model.asset.ModelAsset;
import com.micheanl.netcraftmod.client.model.asset.Models;
import com.micheanl.netcraftmod.client.model.render.Instances;
import com.micheanl.netcraftmod.client.model.render.Pipelines;
import com.micheanl.netcraftmod.client.model.render.Placement;
import com.micheanl.netcraftmod.client.model.render.Renderer;
import com.micheanl.netcraftmod.client.player.Avatars;
import com.micheanl.netcraftmod.client.player.Sprint;
import com.micheanl.netcraftmod.client.player.Wardrobe;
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
    private static final Instances INSTANCES = new Instances(MODELS);
    private static final Wardrobe WARDROBE = new Wardrobe(MODELS);
    private static final Avatars AVATARS = new Avatars(MODELS, WARDROBE);
    private static final Renderer RENDERER = new Renderer();

    public Client(IEventBus modBus) {
        modBus.addListener(Client::registerModels);
        modBus.addListener(Pipelines::register);

        var bus = NeoForge.EVENT_BUS;
        View.register(bus);
        bus.addListener(Cursor::tick);
        bus.addListener(Cursor::scroll);
        bus.addListener(Facing::tick);
        bus.addListener(ActionLock::tick);
        bus.addListener(Sprint::tick);
        bus.addListener(new Reticle()::extract);
        bus.addListener(new Placement(MODELS, INSTANCES, WARDROBE::assembly, AVATARS::extract)::extract);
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

    public static Wardrobe wardrobe() {
        return WARDROBE;
    }

    public static Avatars avatars() {
        return AVATARS;
    }

    private static void registerModels(AddClientReloadListenersEvent event) {
        Identifier models = Identifier.fromNamespaceAndPath(Netcraft.MODID, "x_models");
        Identifier wardrobe = Identifier.fromNamespaceAndPath(Netcraft.MODID, "player_wardrobe");
        Identifier avatars = Identifier.fromNamespaceAndPath(Netcraft.MODID, "player_avatars");
        event.addListener(models, MODELS);
        event.addListener(wardrobe, WARDROBE);
        event.addListener(avatars, AVATARS);
        event.addDependency(models, wardrobe);
        event.addDependency(wardrobe, avatars);
    }

    private static void loggedOut(ClientPlayerNetworkEvent.LoggingOut event) {
        INSTANCES.clear();
        WARDROBE.clear();
        AVATARS.clear();
        RENDERER.close();
    }
}
