package com.micheanl.netcraftmod;

import org.slf4j.Logger;

import com.mojang.logging.LogUtils;

import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.ModContainer;

@Mod(Netcraft.MODID)
public class Netcraft {
    public static final String MODID = "netcraft";
    public static final Logger LOGGER = LogUtils.getLogger();

    public Netcraft(IEventBus modEventBus, ModContainer modContainer) {
    }
}
