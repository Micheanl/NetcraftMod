package com.micheanl.netcraftmod.chat;

import com.micheanl.netcraftmod.Netcraft;
import com.mojang.brigadier.context.CommandContext;
import com.mojang.brigadier.exceptions.CommandSyntaxException;
import com.mojang.brigadier.exceptions.SimpleCommandExceptionType;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.commands.arguments.MessageArgument;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.ChatType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.OutgoingChatMessage;
import net.minecraft.network.chat.PlayerChatMessage;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.players.PlayerList;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.level.levelgen.structure.StructureStart;
import net.neoforged.neoforge.event.RegisterCommandsEvent;

public final class Channels {
    public static final String COMMAND = Netcraft.MODID + ":chat";
    private static final ResourceKey<ChatType> NEARBY = type("nearby");
    private static final ResourceKey<ChatType> VILLAGE = type("village");
    private static final double RANGE_SQUARED = 64 * 64;
    private static final SimpleCommandExceptionType OUTSIDE_VILLAGE = new SimpleCommandExceptionType(
            Component.literal("进入村庄后才能发送村庄消息"));

    private Channels() {
    }

    public static void register(RegisterCommandsEvent event) {
        event.getDispatcher().register(Commands.literal(COMMAND).requires(CommandSourceStack::isPlayer)
                .then(Commands.literal("nearby").then(Commands.argument("message", MessageArgument.message())
                        .executes(context -> send(context, NEARBY))))
                .then(Commands.literal("village").then(Commands.argument("message", MessageArgument.message())
                        .executes(context -> send(context, VILLAGE)))));
    }

    private static int send(CommandContext<CommandSourceStack> context, ResourceKey<ChatType> channel)
            throws CommandSyntaxException {
        CommandSourceStack source = context.getSource();
        ServerPlayer player = source.getPlayerOrException();
        StructureStart village = channel == VILLAGE ? village(player) : StructureStart.INVALID_START;
        if (channel == VILLAGE && !village.isValid()) {
            throw OUTSIDE_VILLAGE.create();
        }
        MessageArgument.resolveChatMessage(context, "message", message -> deliver(source, channel, village, message));
        return 1;
    }

    private static void deliver(CommandSourceStack source, ResourceKey<ChatType> channel,
            StructureStart village, PlayerChatMessage message) {
        var outgoing = OutgoingChatMessage.create(message);
        var bound = ChatType.bind(channel, source);
        boolean filtered = false;
        for (ServerPlayer recipient : source.getServer().getPlayerList().getPlayers()) {
            if (recipient.level() != source.getLevel()) {
                continue;
            }
            if (channel == NEARBY ? recipient.distanceToSqr(source.getPosition()) > RANGE_SQUARED
                    : !sharesVillage(recipient, village)) {
                continue;
            }
            boolean filter = source.shouldFilterMessageTo(recipient);
            recipient.sendChatMessage(outgoing, filter, bound);
            filtered |= filter && message.isFullyFiltered();
        }
        if (filtered) {
            source.sendSystemMessage(PlayerList.CHAT_FILTERED_FULL);
        }
    }

    private static StructureStart village(ServerPlayer player) {
        var level = player.level();
        var villages = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(StructureTags.VILLAGE);
        return level.structureManager().getStructureAt(player.blockPosition(), villages);
    }

    private static boolean sharesVillage(ServerPlayer player, StructureStart village) {
        return village.getBoundingBox().isInside(player.blockPosition());
    }

    private static ResourceKey<ChatType> type(String path) {
        return ResourceKey.create(Registries.CHAT_TYPE, Identifier.fromNamespaceAndPath(Netcraft.MODID, path));
    }
}
