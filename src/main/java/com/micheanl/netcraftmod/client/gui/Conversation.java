package com.micheanl.netcraftmod.client.gui;

import com.micheanl.netcraftmod.mixin.gui.Suggestions;
import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.CommandSuggestions;
import net.minecraft.client.gui.screens.ChatScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.ClickEvent;
import net.minecraft.network.chat.Style;

public final class Conversation extends ChatScreen {
    private final Chat chat = Chat.INSTANCE;
    private Panel inputPanel;
    private Frame inputFrame;
    private boolean editable;

    public Conversation(String initial, boolean draft) {
        super(initial, draft, false);
    }

    @Override
    protected void init() {
        super.init();
        chat.beginEditing(initial.startsWith("/"));
        input.setTextShadow(false);
        inputPanel = null;
        editable = true;
        arrangeInput();
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        arrangeInput();
        boolean edit = editingAllowed();
        chat.draw(graphics, minecraft, edit);
        if (edit) {
            input.extractRenderState(graphics, mouseX, mouseY, delta);
        }
        if (command()) {
            suggestions().extractRenderState(graphics, mouseX, mouseY);
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (event.key() == InputConstants.KEY_TAB && !command()) {
            chat.cycle(event.hasShiftDown());
            arrangeInput();
            return true;
        }
        if (event.key() == InputConstants.KEY_F3) {
            return true;
        }
        if (event.isConfirmation() && !command()) {
            submit();
            return true;
        }
        if (event.key() == InputConstants.KEY_PAGEUP || event.key() == InputConstants.KEY_PAGEDOWN) {
            chat.moveScroll(event.key() == InputConstants.KEY_PAGEUP ? 10 : -10);
            return true;
        }
        return super.keyPressed(event);
    }

    @Override
    public boolean keyReleased(KeyEvent event) {
        if (event.key() == InputConstants.KEY_F3) {
            chat.shortcut(minecraft);
            onClose();
            return true;
        }
        return super.keyReleased(event);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (command() && suggestions().mouseClicked(event)) {
            return true;
        }
        if (event.button() != InputConstants.MOUSE_BUTTON_LEFT) {
            return false;
        }
        Panel layout = chat.layout(width, height);
        String expression = chat.expression(layout, event.x(), event.y());
        if (expression != null && editingAllowed()) {
            input.insertText(expression);
            return true;
        }
        return switch (chat.click(minecraft, width, height, event.x(), event.y(), true)) {
            case CLOSE -> {
                onClose();
                yield true;
            }
            case SEND -> {
                submit();
                yield true;
            }
            case INPUT -> {
                setFocused(input);
                setDragging(input.mouseClicked(event, doubleClick));
                yield true;
            }
            case MESSAGE -> {
                follow(chat.messageStyle(minecraft, layout, event.x(), event.y()), event);
                yield true;
            }
            case USED -> {
                arrangeInput();
                yield true;
            }
            case OUTSIDE -> false;
        };
    }

    private void submit() {
        String text = normalizeChatMessage(input.getValue());
        if (text.isEmpty() || !editingAllowed()) {
            return;
        }
        handleChatInput(text, true);
        input.setValue("");
    }

    private void follow(Style style, MouseButtonEvent event) {
        ClickEvent action = style.getClickEvent();
        if (event.hasShiftDown() && style.getInsertion() != null) {
            input.insertText(style.getInsertion());
        } else if (action instanceof ClickEvent.SuggestCommand suggestion) {
            input.setValue(suggestion.command());
            arrangeInput();
        } else if (action != null) {
            defaultHandleGameClickEvent(action, minecraft, this);
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontal, double vertical) {
        if (command() && suggestions().mouseScrolled(vertical)) {
            return true;
        }
        Panel layout = chat.layout(width, height);
        if (vertical != 0 && layout.covers(layout.localX(mouseX), layout.localY(mouseY))) {
            chat.moveScroll(vertical > 0 ? 3 : -3);
            return true;
        }
        return false;
    }

    @Override
    public void handleChatInput(String input, boolean history) {
        String text = normalizeChatMessage(input);
        if (text.startsWith("/")) {
            if (minecraft.player.chatAbilities().canSendCommands()) {
                super.handleChatInput(text, history);
                chat.showLatest();
            }
        } else if (!text.isEmpty() && chat.blocked(minecraft) == null) {
            if (history) {
                minecraft.gui.hud.getChat().addRecentChat(text);
            }
            String routed = chat.route(text);
            if (routed.startsWith("/")) {
                minecraft.player.connection.sendCommand(routed.substring(1));
            } else {
                minecraft.player.connection.sendChat(routed);
            }
            chat.showLatest();
        }
    }

    @Override
    public void removed() {
        super.removed();
        chat.showLatest();
    }

    private void arrangeInput() {
        Panel layout = chat.layout(width, height);
        Frame field = Panel.field(chat.picker());
        if (!layout.equals(inputPanel) || !field.equals(inputFrame)) {
            inputPanel = layout;
            inputFrame = field;
            int x = layout.screenX(field.x() + 12);
            int y = layout.screenY(field.y() + field.height() / 2) - font.lineHeight / 2;
            input.setWidth(Math.max(1, layout.screenX(field.right() - 10) - x));
            input.setHeight(font.lineHeight + 2);
            input.setX(x);
            input.setY(y);
        }
        boolean allowed = editingAllowed();
        if (editable != allowed) {
            input.setEditable(allowed);
            editable = allowed;
        }
        if (allowed && getFocused() != input) {
            setFocused(input);
        }
    }

    private boolean editingAllowed() {
        return command() ? minecraft.player.chatAbilities().canSendCommands() : chat.blocked(minecraft) == null;
    }

    private boolean command() {
        return input.getValue().startsWith("/");
    }

    private CommandSuggestions suggestions() {
        return ((Suggestions) (ChatScreen) this).suggestions();
    }
}
