package com.micheanl.netcraftmod.client.gui;

import com.micheanl.netcraftmod.chat.Channels;
import com.micheanl.netcraftmod.client.gui.History.Channel;
import com.micheanl.netcraftmod.client.interaction.Cursor;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.ChatComponent.ChatMethod;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.Identifier;
import net.minecraft.util.FormattedCharSequence;
import net.neoforged.neoforge.client.event.InputEvent;
import net.neoforged.neoforge.client.event.RenderGuiLayerEvent;
import net.neoforged.neoforge.client.gui.VanillaGuiLayers;

public final class Chat {
    public static final Chat INSTANCE = new Chat();
    private static final Channel[] TABS = Channel.values();
    private static final Component[] LABELS = new Component[TABS.length];
    private static final Component[] FILTER_LABELS = new Component[TABS.length - 1];
    private static final Identifier CHAT = Art.sprite("YYHudImages/hud_chat_hover");
    private static final Identifier GEAR = icon("chat_set");
    private static final Identifier MINIMIZE = icon("minimum");
    private static final Identifier RESIZE = icon("stretching");
    private static final Identifier INPUT = icon("chat_input_bg");
    private static final Identifier EMOJI = icon("emoji");
    private static final Identifier KEYBOARD = icon("keyborad");
    private static final Identifier PICKER = icon("chatpop_m");
    private static final Identifier UNCHECKED = icon("unselect");
    private static final Identifier CHECKED = icon("select");
    private static final Component SEND = label("发送");
    private static final Component NO_CONTACTS = label("无最近联系人");
    private static final Component SELECT_CONTACT = label("请选择最近联系人私聊");
    private static final float LINE_SCALE = 1.9F;
    private static final int LINE_HEIGHT = 23;
    private static final int GAP = 6;
    private static final int WHITE = 0xFFFFFFFF;
    private static final int MUTED = 0xFFBFBFBF;
    private static final int ALL = (1 << TABS.length) - 1;

    static {
        for (Channel tab : TABS) {
            LABELS[tab.ordinal()] = label(tab.label);
            if (tab != Channel.WORLD) {
                FILTER_LABELS[tab.ordinal() - 1] = label("显示" + tab.label + "频道");
            }
        }
    }

    private final History history = new History();
    private Channel selected = Channel.WORLD;
    private String contact;
    private int filters = ALL;
    private int scroll;
    private int emojiRow;
    private boolean minimized;
    private boolean enlarged;
    private boolean filterOpen;
    private boolean picker;
    private Panel panel;
    private int width;
    private int height;

    private Chat() {
    }

    public static boolean available(Minecraft minecraft) {
        return minecraft.player != null && Looks.INSTANCE.frames("YYCommon/FriendChannelBg").containsKey("frame");
    }

    public boolean shortcut(Minecraft minecraft) {
        if (!available(minecraft) || minecraft.gui.hud.isHidden()) {
            return false;
        }
        minimized = !minimized;
        panel = null;
        endEditing();
        return true;
    }

    public void extract(RenderGuiLayerEvent.Pre event) {
        if (!VanillaGuiLayers.CHAT.equals(event.getName())) {
            return;
        }
        Minecraft minecraft = Minecraft.getInstance();
        if (!available(minecraft) || minecraft.gui.hud.isHidden()) {
            return;
        }
        event.setCanceled(true);
        if (!(minecraft.gui.screen() instanceof Conversation)) {
            draw(event.getGuiGraphics(), minecraft, false);
        }
    }

    public void scroll(InputEvent.MouseScrollingEvent event) {
        Minecraft minecraft = Minecraft.getInstance();
        if (!available(minecraft) || minecraft.gui.hud.isHidden() || !Cursor.accepts(minecraft) || minimized
                || event.getAccumulatedScrollY() == 0 || Cursor.controlled()) {
            return;
        }
        var window = minecraft.getWindow();
        Panel layout = layout(window.getGuiScaledWidth(), window.getGuiScaledHeight());
        var position = Cursor.position();
        int x = layout.localX(window.getGuiScaledWidth() * position.x());
        int y = layout.localY(window.getGuiScaledHeight() * position.y());
        if (Panel.MESSAGES.contains(x, y)) {
            moveScroll(event.getAccumulatedScrollY() * 3);
            event.setCanceled(true);
        }
    }

    boolean click(Minecraft minecraft, double x, double y) {
        if (!available(minecraft)) {
            return false;
        }
        var window = minecraft.getWindow();
        Click result = click(minecraft, window.getGuiScaledWidth(), window.getGuiScaledHeight(), x, y, false);
        if (result == Click.INPUT) {
            minecraft.gui.openChatScreen(ChatMethod.MESSAGE);
        }
        return result != Click.OUTSIDE;
    }

    boolean covers(Minecraft minecraft, int width, int height, double x, double y) {
        if (!available(minecraft)) {
            return false;
        }
        Panel layout = layout(width, height);
        return layout.covers(layout.localX(x), layout.localY(y));
    }

    Click click(Minecraft minecraft, int width, int height, double screenX, double screenY, boolean composing) {
        Panel layout = layout(width, height);
        int x = layout.localX(screenX);
        int y = layout.localY(screenY);
        if (!layout.covers(x, y)) {
            filterOpen = false;
            return Click.OUTSIDE;
        }
        if (minimized) {
            shortcut(minecraft);
            return Click.USED;
        }
        if (Panel.MINIMIZE.contains(x, y)) {
            shortcut(minecraft);
            return Click.CLOSE;
        }
        if (Panel.RESIZE.contains(x, y)) {
            enlarged = !enlarged;
            panel = null;
            return Click.USED;
        }
        if (selected == Channel.WORLD && Panel.SETTINGS.contains(x, y)) {
            filterOpen = !filterOpen;
            return Click.USED;
        }
        if (filterOpen && Panel.FILTERS.contains(x, y)) {
            for (int i = 0; i < FILTER_LABELS.length; i++) {
                if (Panel.filter(i).contains(x, y)) {
                    filters ^= 1 << (i + 1);
                    scroll = 0;
                    break;
                }
            }
            return Click.USED;
        }
        filterOpen = false;
        for (int i = 0; i < TABS.length; i++) {
            if (Panel.tab(i).contains(x, y)) {
                select(TABS[i]);
                return !composing && TABS[i] == Channel.WORLD ? Click.INPUT : Click.USED;
            }
        }
        if (selected == Channel.PRIVATE) {
            List<String> contacts = history.contacts();
            for (int i = 0; i < contacts.size(); i++) {
                if (Panel.contact(i).contains(x, y)) {
                    contact = contacts.get(i);
                    scroll = 0;
                    return composing ? Click.USED : Click.INPUT;
                }
            }
        }
        if (selected != Channel.PRIVATE || contact != null) {
            if (Panel.field(picker).contains(x, y)) {
                return Click.INPUT;
            }
            if (Panel.emoji(picker).contains(x, y) && blocked(minecraft) == null) {
                picker = !picker;
                emojiRow = 0;
                return composing ? Click.USED : Click.INPUT;
            }
            if (Panel.send(picker).contains(x, y) && blocked(minecraft) == null) {
                return composing ? Click.SEND : Click.INPUT;
            }
        }
        if (composing && !picker && messageArea().contains(x, y)) {
            return Click.MESSAGE;
        }
        return Click.USED;
    }

    void draw(GuiGraphicsExtractor graphics, Minecraft minecraft, boolean composing) {
        Panel layout = layout(graphics.guiWidth(), graphics.guiHeight());
        Font font = minecraft.font;
        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(layout.x(), layout.y());
        pose.scale(layout.scale(), layout.scale());
        if (minimized) {
            Art.draw(graphics, CHAT, Panel.OPEN);
        } else {
            drawPanel(graphics, font, minecraft, composing);
        }
        pose.popMatrix();
    }

    private void drawPanel(GuiGraphicsExtractor graphics, Font font, Minecraft minecraft, boolean composing) {
        history.update(minecraft);
        drawFrame(graphics, "YYCommon/FriendChannelBg", "frame", new Frame(0, 0, Panel.WIDTH, Panel.HEIGHT));
        for (int i = 0; i < TABS.length; i++) {
            Frame tab = Panel.tab(i);
            boolean active = selected == TABS[i];
            drawFrame(graphics, active ? "YellowButtonImageBL" : "BrownButtonImageBL", "normal", tab);
            text(graphics, font, LABELS[i], tab, LINE_SCALE, WHITE);
        }
        if (selected == Channel.WORLD) {
            Art.draw(graphics, GEAR, Panel.SETTINGS);
        }
        Art.draw(graphics, MINIMIZE, Panel.MINIMIZE);
        Art.draw(graphics, RESIZE, Panel.RESIZE);

        if (picker) {
            drawPicker(graphics);
        } else {
            drawMessages(graphics, font, minecraft);
        }
        drawToolbar(graphics, font, minecraft, composing);
        if (filterOpen) {
            drawFilters(graphics, font);
        }
    }

    private void drawMessages(GuiGraphicsExtractor graphics, Font font, Minecraft minecraft) {
        Frame area = messageArea();
        if (selected == Channel.PRIVATE) {
            List<String> contacts = history.contacts();
            if (contacts.isEmpty()) {
                text(graphics, font, NO_CONTACTS, new Frame(21, 188, 374, 120), 2.35F, WHITE);
            } else {
                for (int i = 0; i < contacts.size(); i++) {
                    Frame row = Panel.contact(i);
                    String name = contacts.get(i);
                    if (name.equals(contact)) {
                        graphics.fill(row.x(), row.y(), row.right(), row.y() + row.height(), 0x407F6028);
                    }
                    text(graphics, font, label(name), row, LINE_SCALE, WHITE);
                }
            }
        }
        List<History.Line> lines = lines(minecraft, area);
        graphics.enableScissor(area.x(), area.y(), area.right(), area.y() + area.height());
        int end = lines.size() - scroll;
        int y = area.y() + area.height();
        for (int i = end - 1; i >= 0 && y > area.y(); i--) {
            History.Line line = lines.get(i);
            y -= LINE_HEIGHT;
            var pose = graphics.pose();
            pose.pushMatrix();
            pose.translate(area.x(), y);
            pose.scale(LINE_SCALE, LINE_SCALE);
            graphics.text(font, line.text(), 0, 0, WHITE, false);
            pose.popMatrix();
            if (line.first()) {
                y -= GAP;
            }
        }
        graphics.disableScissor();
    }

    Style messageStyle(Minecraft minecraft, Panel layout, double screenX, double screenY) {
        Frame area = messageArea();
        List<History.Line> lines = lines(minecraft, area);
        int y = area.y() + area.height();
        int mouseY = layout.localY(screenY);
        float mouseX = (layout.localX(screenX) - area.x()) / LINE_SCALE;
        for (int i = lines.size() - scroll - 1; i >= 0 && y > area.y(); i--) {
            History.Line line = lines.get(i);
            y -= LINE_HEIGHT;
            if (mouseY >= y && mouseY < y + LINE_HEIGHT) {
                return styleAt(minecraft.font, line.text(), mouseX);
            }
            if (line.first()) {
                y -= GAP;
            }
        }
        return Style.EMPTY;
    }

    private List<History.Line> lines(Minecraft minecraft, Frame area) {
        List<History.Line> lines = history.lines(minecraft.font, new History.Selection(selected, filters, contact,
                minecraft.options.chatVisibility().get(), (int) (area.width() / LINE_SCALE)));
        scroll = Math.min(scroll, Math.max(0, lines.size() - area.height() / (LINE_HEIGHT + GAP) + 1));
        return lines;
    }

    private static Style styleAt(Font font, FormattedCharSequence text, float x) {
        Style[] match = {Style.EMPTY};
        float[] advance = {0};
        text.accept((index, style, codepoint) -> {
            advance[0] += font.getSplitter().stringWidth(FormattedCharSequence.codepoint(codepoint, style));
            if (advance[0] > x) {
                match[0] = style;
                return false;
            }
            return true;
        });
        return match[0];
    }

    private Frame messageArea() {
        Frame area = Panel.MESSAGES;
        return selected == Channel.PRIVATE ? new Frame(226, area.y(), 421, area.height()) : area;
    }

    private void drawPicker(GuiGraphicsExtractor graphics) {
        Art.draw(graphics, PICKER, 0, 175, Panel.WIDTH, Panel.HEIGHT - 175);
        int start = emojiRow * Panel.COLUMNS;
        for (int i = 0; i < Panel.PICKER_SIZE && start + i < Expressions.ENTRIES.size(); i++) {
            Frame slot = Panel.expression(i);
            Art.draw(graphics, Expressions.ENTRIES.get(start + i).sprite(), slot.x() + 3, slot.y() + 15, 44, 44);
        }
    }

    private void drawToolbar(GuiGraphicsExtractor graphics, Font font, Minecraft minecraft, boolean composing) {
        if (selected == Channel.PRIVATE && contact == null) {
            drawFrame(graphics, "YYCommon/EnterBg", "frame", Panel.PRIVATE);
            text(graphics, font, SELECT_CONTACT, Panel.PRIVATE, LINE_SCALE, MUTED);
            return;
        }
        Frame field = Panel.field(picker);
        Frame button = Panel.emoji(picker);
        Frame send = Panel.send(picker);
        Art.draw(graphics, INPUT, field);
        Art.draw(graphics, picker ? KEYBOARD : EMOJI, button);
        String disabled = blocked(minecraft);
        if (disabled != null) {
            graphics.fill(button.x(), button.y(), button.right(), button.y() + button.height(), 0x99000000);
        }
        drawFrame(graphics, "RedButtonImage", disabled == null ? "normal" : "disabled", send);
        text(graphics, font, SEND, send, LINE_SCALE, disabled == null ? WHITE : 0xFF7F7F7F);
        if (!composing && disabled != null) {
            text(graphics, font, label(disabled), field, LINE_SCALE, MUTED);
        }
    }

    private void drawFilters(GuiGraphicsExtractor graphics, Font font) {
        drawFrame(graphics, "YYCommon/FriendChannelBg", "frame", Panel.FILTERS);
        for (int i = 0; i < FILTER_LABELS.length; i++) {
            Frame row = Panel.filter(i);
            Art.draw(graphics, UNCHECKED, row.x(), row.y(), 27, 27);
            if ((filters & (1 << (i + 1))) != 0) {
                Art.draw(graphics, CHECKED, row.x(), row.y(), 27, 27);
            }
            text(graphics, font, FILTER_LABELS[i], new Frame(row.x() + 32, row.y(), 154, 26), 1.55F, WHITE);
        }
    }

    Panel layout(int width, int height) {
        if (panel == null || this.width != width || this.height != height) {
            this.width = width;
            this.height = height;
            panel = Panel.place(width, height, minimized, enlarged);
        }
        return panel;
    }

    void beginEditing(boolean command) {
        minimized = false;
        panel = null;
        if (command) {
            select(Channel.WORLD);
        }
    }

    void endEditing() {
        picker = false;
        filterOpen = false;
        scroll = 0;
    }

    void cycle(boolean backwards) {
        select(TABS[Math.floorMod(selected.ordinal() + (backwards ? -1 : 1), TABS.length)]);
    }

    private void select(Channel channel) {
        selected = channel;
        scroll = 0;
        filterOpen = false;
        if (channel == Channel.PRIVATE && contact == null) {
            picker = false;
        }
    }

    boolean picker() {
        return picker;
    }

    String expression(Panel layout, double screenX, double screenY) {
        if (!picker) {
            return null;
        }
        int x = layout.localX(screenX);
        int y = layout.localY(screenY);
        for (int i = 0; i < Panel.PICKER_SIZE; i++) {
            int index = emojiRow * Panel.COLUMNS + i;
            if (Panel.expression(i).contains(x, y) && index < Expressions.ENTRIES.size()) {
                return Expressions.ENTRIES.get(index).code();
            }
        }
        return null;
    }

    void moveScroll(int steps) {
        if (picker) {
            int last = Math.max(0, Math.ceilDiv(Expressions.ENTRIES.size(), Panel.COLUMNS) - 4);
            emojiRow = Math.clamp(emojiRow - Integer.signum(steps), 0, last);
        } else {
            scroll = Math.clamp(scroll + steps, 0, 512);
        }
    }

    String blocked(Minecraft minecraft) {
        if (!minecraft.player.chatAbilities().canSendMessages()) {
            return "聊天已被限制";
        }
        return switch (selected) {
            case WORLD -> null;
            case PRIVATE -> contact == null ? "请选择最近联系人私聊" : null;
            case TEAM -> minecraft.player.getTeam() == null ? "加入队伍后才能发送队伍消息" : null;
            case NEARBY, VILLAGE -> minecraft.player.connection.getCommands().getRoot().getChild(Channels.COMMAND) == null
                    ? "当前服务器未开启该频道" : null;
        };
    }

    String route(String message) {
        return switch (selected) {
            case WORLD -> message;
            case NEARBY -> "/" + Channels.COMMAND + " nearby " + message;
            case VILLAGE -> "/" + Channels.COMMAND + " village " + message;
            case PRIVATE -> "/msg " + contact + " " + message;
            case TEAM -> "/teammsg " + message;
        };
    }

    public void reset() {
        history.clear();
        selected = Channel.WORLD;
        contact = null;
        minimized = false;
        panel = null;
        endEditing();
    }

    private static Identifier icon(String name) {
        return Art.sprite("YYCommonImages/" + name);
    }

    private static Component label(String text) {
        return Component.literal(text).setStyle(Expressions.FONT);
    }

    private static void drawFrame(GuiGraphicsExtractor graphics, String look, String state, Frame frame) {
        Looks.INSTANCE.frames(look).get(state).draw(graphics, frame, 1.42F);
    }

    private static void text(GuiGraphicsExtractor graphics, Font font, Component label, Frame frame, float scale, int color) {
        var pose = graphics.pose();
        pose.pushMatrix();
        pose.translate(frame.x() + (frame.width() - font.width(label) * scale) / 2,
                frame.y() + (frame.height() - font.lineHeight * scale) / 2);
        pose.scale(scale, scale);
        graphics.text(font, label, 0, 0, color, false);
        pose.popMatrix();
    }

    enum Click {
        OUTSIDE, USED, CLOSE, INPUT, SEND, MESSAGE
    }
}
