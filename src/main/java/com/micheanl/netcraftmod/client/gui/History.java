package com.micheanl.netcraftmod.client.gui;

import com.micheanl.netcraftmod.mixin.gui.Messages;
import java.util.ArrayList;
import java.util.Collections;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Optional;
import java.util.function.Predicate;
import java.util.regex.Pattern;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.multiplayer.chat.GuiMessage;
import net.minecraft.client.multiplayer.chat.GuiMessageSource;
import net.minecraft.network.chat.ClickEvent.SuggestCommand;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.network.chat.contents.TranslatableContents;
import net.minecraft.network.chat.HoverEvent.ShowEntity;
import net.minecraft.util.FormattedCharSequence;
import net.minecraft.world.entity.player.ChatVisiblity;

final class History {
    static final int GREEN = 0x92D432;
    static final int GOLD = 0xF7DF42;
    static final int BLUE = 0x63BBFF;
    static final int PURPLE = 0xD59BFF;
    private static final Pattern USERNAME = Pattern.compile("[a-zA-Z0-9_]{1,16}");
    private List<GuiMessage> snapshot = List.of();
    private Predicate<GuiMessage> messageFilter;
    private List<Message> messages = List.of();
    private List<String> contacts = List.of();
    private Selection selection;
    private List<Line> lines = List.of();

    void update(Minecraft minecraft) {
        Messages chat = (Messages) minecraft.gui.hud.getChat();
        List<GuiMessage> current = chat.messages();
        Predicate<GuiMessage> filter = chat.messageFilter();
        if (messageFilter == filter && snapshot.equals(current)) {
            return;
        }
        messageFilter = filter;
        snapshot = List.copyOf(current);
        LinkedHashSet<String> recent = new LinkedHashSet<>();
        var parsed = new ArrayList<Message>(current.size());
        for (GuiMessage entry : current) {
            if (!filter.test(entry)) {
                continue;
            }
            Message message = parse(minecraft, entry.content(), entry.source() == GuiMessageSource.PLAYER);
            parsed.add(message);
            if (message.channel() == Channel.PRIVATE && message.player() != null && recent.size() < 8) {
                recent.add(message.player());
            }
        }
        messages = List.copyOf(parsed);
        contacts = List.copyOf(recent);
        selection = null;
    }

    List<String> contacts() {
        return contacts;
    }

    List<Line> lines(Font font, Selection requested) {
        if (requested.equals(selection)) {
            return lines;
        }
        var result = new ArrayList<Line>();
        if (requested.visibility() != ChatVisiblity.HIDDEN) {
            for (Message message : messages) {
                if (!requested.accepts(message)) {
                    continue;
                }
                List<FormattedCharSequence> rows = font.split(message.text(), requested.width());
                for (int i = rows.size() - 1; i >= 0; i--) {
                    result.add(new Line(rows.get(i), i == 0));
                }
            }
        }
        Collections.reverse(result);
        selection = requested;
        lines = List.copyOf(result);
        return lines;
    }

    void clear() {
        snapshot = List.of();
        messageFilter = null;
        messages = List.of();
        contacts = List.of();
        selection = null;
        lines = List.of();
    }

    static Message parse(Minecraft minecraft, Component content, boolean playerMessage) {
        if (content.getContents() instanceof TranslatableContents translation) {
            Object[] arguments = translation.getArgs();
            String key = translation.getKey();
            Channel channel = switch (key) {
                case "chat.type.text", "chat.type.announcement", "chat.type.emote" -> Channel.WORLD;
                case "[附近] <%s> %s" -> Channel.NEARBY;
                case "[村庄] <%s> %s" -> Channel.VILLAGE;
                case "commands.message.display.incoming", "commands.message.display.outgoing" -> Channel.PRIVATE;
                case "chat.type.team.text", "chat.type.team.sent" -> Channel.TEAM;
                default -> null;
            };
            if (channel != null && arguments.length >= 2) {
                int senderIndex = channel == Channel.TEAM && arguments.length >= 3 ? 1 : 0;
                Component sender = component(arguments[senderIndex]);
                Component body = component(arguments[arguments.length - 1]);
                String account = account(minecraft, sender);
                boolean announcement = key.equals("chat.type.announcement");
                int color = channel.color;
                boolean fixedColor = announcement || color != GREEN;
                MutableComponent line = text("【" + (announcement ? "公告" : channel.prefix) + "】", color);
                MutableComponent name = styled(sender, channel == Channel.WORLD && !announcement ? GOLD : color, fixedColor);
                if (account != null && channel != Channel.PRIVATE) {
                    name.withStyle(style -> style.withClickEvent(new SuggestCommand("/msg " + account + " ")));
                }
                line.append(name).append(text("：", color));
                line.append(styled(body, color, fixedColor));
                return new Message(channel, account, line, playerMessage);
            }
        }
        String plain = playerMessage ? "" : content.getString().stripLeading();
        boolean announcement = plain.startsWith("【公告】") || plain.startsWith("[公告]");
        return new Message(null, null, styled(content, announcement ? GREEN : 0xFFFFFF, announcement), playerMessage);
    }

    private static Component component(Object value) {
        return value instanceof Component component ? component : Component.literal(String.valueOf(value));
    }

    private static String account(Minecraft minecraft, Component component) {
        if (minecraft != null && component.getStyle().getHoverEvent() instanceof ShowEntity show && minecraft.getConnection() != null) {
            var info = minecraft.getConnection().getPlayerInfo(show.entity().uuid);
            if (info != null) {
                return info.getProfile().name();
            }
        }
        String plain = component.getString();
        return USERNAME.matcher(plain).matches() ? plain : null;
    }

    private static MutableComponent text(String value, int color) {
        return Component.literal(value).setStyle(Expressions.FONT.withColor(color));
    }

    private static MutableComponent styled(Component component, int color, boolean fixedColor) {
        MutableComponent result = Component.empty();
        component.visit((style, value) -> {
            Style segment = style.withFont(Expressions.FONT.getFont());
            if (fixedColor || segment.getColor() == null) {
                segment = segment.withColor(color);
            }
            Expressions.append(result, value, segment);
            return Optional.empty();
        }, Style.EMPTY);
        return result;
    }

    enum Channel {
        WORLD("综合", "世界", GREEN), NEARBY("附近", "附近", BLUE), VILLAGE("村庄", "村庄", GREEN),
        PRIVATE("私人", "私人", PURPLE), TEAM("队伍", "队伍", BLUE);

        final String label;
        final String prefix;
        final int color;

        Channel(String label, String prefix, int color) {
            this.label = label;
            this.prefix = prefix;
            this.color = color;
        }
    }

    record Selection(Channel channel, int filters, String contact, ChatVisiblity visibility, int width) {
        boolean accepts(Message message) {
            if (visibility == ChatVisiblity.SYSTEM && message.signedPlayer()) {
                return false;
            }
            if (channel == Channel.WORLD) {
                return message.channel() == null || message.channel() == Channel.WORLD
                        || (filters & (1 << message.channel().ordinal())) != 0;
            }
            if (message.channel() != channel) {
                return message.channel() == null && (channel != Channel.PRIVATE || contact != null);
            }
            return channel != Channel.PRIVATE || contact != null && contact.equalsIgnoreCase(message.player());
        }
    }

    record Message(Channel channel, String player, Component text, boolean signedPlayer) {
    }

    record Line(FormattedCharSequence text, boolean first) {
    }
}
