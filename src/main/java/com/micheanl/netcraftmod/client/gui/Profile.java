package com.micheanl.netcraftmod.client.gui;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.inventory.InventoryMenu;
import net.minecraft.world.inventory.Slot;

final class Profile {
    private static final Frame EQUIPPABLE = new Frame(485, 46, 609, 521);
    private static final Frame IDENTITY = new Frame(387, 46, 707, 144);
    private static final Frame DETAILS = new Frame(387, 208, 707, 358);
    private static final Frame PORTRAIT = new Frame(403, 70, 88, 88);
    private static final Frame RENAME = new Frame(950, 59, 130, 54);
    private static final Frame CHANGE_PHOTO = new Frame(950, 122, 130, 54);
    private static final Frame HISTORY = new Frame(737, 65, 41, 36);
    private static final Frame NAMES = new Frame(618, 109, 215, 324);
    private static final Frame CHANGE_SKIN = new Frame(1033, 279, 46, 41);
    private static final Frame COLLECT = new Frame(684, 452, 46, 41);
    private static final Frame SWITCH = new Frame(39, 65, 55, 52);
    private static final Frame COSTUME = new Frame(35, 498, 155, 61);
    private static final Frame GEMS = new Frame(200, 498, 155, 61);
    private static final Frame BACK = new Frame(42, 63, 202, 53);
    private static final Frame CLOSET_LIST = new Frame(386, 46, 708, 522);
    private static final Frame BUY = new Frame(927, 62, 146, 68);
    private static final Frame LEFT_FILTER = new Frame(677, 513, 185, 69);
    private static final Frame RIGHT_FILTER = new Frame(888, 513, 185, 69);
    private static final Frame PHOTO_GRID = new Frame(21, 41, 1075, 447);
    private static final Frame SKIN_GRID = new Frame(32, 31, 1052, 462);
    private static final Frame COSTUME_GRID = new Frame(61, 123, 1005, 444);
    private static final Frame MALE = new Frame(61, 519, 64, 64);
    private static final Frame FEMALE = new Frame(148, 519, 64, 64);
    private static final Frame CHANGE = new Frame(909, 525, 141, 54);
    private static final Frame HELP = new Frame(299, 519, 52, 52);
    private static final Frame AWARD = new Frame(933, 34, 89, 87);
    private static final String[] EQUIP = {"头", "胸", "腿", "脚", "副手", "戒指"};
    private static final String[] WARDROBE = {"时装", "背饰", "头饰", "披风", "发型", "眼饰"};
    private static final String[] WARDROBE_ART = {"fashion", "back", "hat", "mantle", "hair", "glasses"};
    private static final String[] RARITIES = {"传说头像", "史诗头像", "稀有头像", "普通头像", "全部"};
    private static final String[] OWNERSHIP = {"已收集", "未收集", "全部"};
    private static final Map<UUID, Name> LOCAL_NAMES = new HashMap<>();
    private Page page = Page.INFO;
    private List<Slot> equipment = List.of();
    private LocalPlayer player;
    private int inventoryRevision = -1;
    private int outfit;
    private int wardrobe;
    private int offset;
    private int rarity = 4;
    private int ownership = 2;
    private int dropdown;
    private int gender;
    private int skinIndex;
    private boolean showNames;
    private EditBox name;

    void tab(boolean equipment) {
        page = equipment ? Page.EQUIPMENT : Page.INFO;
        offset = 0;
        dropdown = 0;
        showNames = false;
    }

    void trade() {
        page = Page.TRADE;
    }

    String heading() {
        return switch (page) {
            case COLLECTION -> "我的装扮";
            case PORTRAITS -> "头像";
            case TRADE -> "交易记录";
            default -> null;
        };
    }

    boolean fullPage() {
        return page == Page.PORTRAITS || page == Page.SKINS || page == Page.COLLECTION || page == Page.TRADE;
    }

    boolean overlay() {
        return fullPage() || page == Page.CLOSET || page == Page.ELF || page == Page.SKILLS || page == Page.GEMS || name != null;
    }

    boolean editing() {
        return name != null;
    }

    boolean back() {
        if (name != null) {
            name.setFocused(false);
            name = null;
            return true;
        }
        if (page == Page.EQUIPMENT || page == Page.INFO) {
            return false;
        }
        page = switch (page) {
            case CLOSET, SKILLS, GEMS -> Page.EQUIPMENT;
            case TRADE, ELF, PORTRAITS, SKINS, COLLECTION -> Page.INFO;
            default -> page;
        };
        offset = 0;
        dropdown = 0;
        return true;
    }

    List<Slot> equipment() {
        return equipment;
    }

    void draw(GuiGraphicsExtractor graphics, Minecraft minecraft, LocalPlayer player, InventoryMenu menu, BagLayout layout, int x, int y) {
        this.player = player;
        switch (page) {
            case EQUIPMENT -> equipment(graphics, minecraft, menu, layout, x, y);
            case INFO -> info(graphics, minecraft, layout, x, y);
            case CLOSET -> closet(graphics, minecraft, layout, x, y);
            case ELF -> elf(graphics, minecraft.font);
            case SKILLS, GEMS -> detail(graphics, minecraft.font);
            case TRADE -> trade(graphics, minecraft.font);
            case PORTRAITS -> portraits(graphics, minecraft.font, x, y);
            case COLLECTION -> collection(graphics, minecraft.font, x, y);
            case SKINS -> skins(graphics, minecraft.font);
        }
        if (name != null) {
            graphics.nextStratum();
            Pieces.panel(graphics, "CommonYellowBG", BagLayout.DIALOG);
            Pieces.center(graphics, minecraft.font, "更改昵称", new Frame(345, 188, 420, 52), 2.8F, Pieces.BROWN);
            Pieces.fill(graphics, new Frame(372, 269, 359, 48), 0xFFC8B995);
            Pieces.button(graphics, minecraft.font, BagLayout.CANCEL, "Red", "取消");
            Pieces.button(graphics, minecraft.font, BagLayout.CONFIRM, "Green", "确定");
        }
    }

    void drawInput(GuiGraphicsExtractor graphics, int x, int y, float delta) {
        if (name != null) {
            name.extractRenderState(graphics, x, y, delta);
        }
    }

    private void equipment(GuiGraphicsExtractor graphics, Minecraft minecraft, InventoryMenu menu, BagLayout layout, int x, int y) {
        var font = minecraft.font;
        character(graphics, layout, x, y);
        Pieces.image(graphics, "YYMallImages/btn_fashion", new Frame(32, 55, 66, 83));
        Pieces.center(graphics, font, displayName(), new Frame(97, 62, 222, 36), 2.3F, 0xFF363636);
        Pieces.center(graphics, font, "UID： " + uid(), new Frame(94, 102, 227, 32), 1.8F, Pieces.GRAY);
        Pieces.image(graphics, "YYCommonImages/equip_level_frame", new Frame(163, 141, 61, 34));
        Pieces.text(graphics, font, Integer.toString(player.getArmorValue()), 203, 147, 1.9F, Pieces.WHITE);
        for (int i = 0; i < 3; i++) {
            Frame preset = preset(i);
            Pieces.image(graphics, "YYCommonImages/equip_formula_" + (i + 1) + "_n", preset);
            if (i == outfit) {
                Pieces.fill(graphics, new Frame(preset.x() + 7, preset.y() + preset.height() - 6, 39, 4), 0xFFFFA42B);
            }
        }
        Pieces.image(graphics, "YYMallImages/btn_skill_info", COSTUME);
        Pieces.image(graphics, "YYMallImages/gem_attr_normal", GEMS);
        Pieces.panel(graphics, "CraftPanel", EQUIPPABLE);
        Pieces.text(graphics, font, "可装备物品列表", 515, 74, 2.75F, Pieces.ORANGE);
        for (int i = 0; i < EQUIP.length; i++) {
            var stack = i == 5 ? null : menu.getSlot(i == 4 ? InventoryMenu.SHIELD_SLOT : InventoryMenu.ARMOR_SLOT_START + i).getItem();
            Frame area = BagLayout.armor(i);
            if (stack == null || stack.isEmpty()) {
                Pieces.frame(graphics, "YYCommon/InvBg", "normal", area);
                Pieces.center(graphics, font, EQUIP[i], area, 1.85F, Pieces.GRAY);
            } else {
                Pieces.stack(graphics, font, stack, area, false);
            }
        }
        refreshEquipment(menu);
        for (int i = 0; i < 20; i++) {
            Frame area = BagLayout.candidate(i);
            if (i < equipment.size()) {
                Pieces.stack(graphics, font, equipment.get(i).getItem(), area, false);
            } else {
                Pieces.frame(graphics, "YYCommon/InvBg", "normal", area);
            }
        }
    }

    private void refreshEquipment(InventoryMenu menu) {
        int revision = player.getInventory().getTimesChanged();
        if (inventoryRevision != revision) {
            inventoryRevision = revision;
            List<Slot> candidates = new ArrayList<>();
            for (int i = InventoryMenu.INV_SLOT_START; i < InventoryMenu.USE_ROW_SLOT_END && candidates.size() < 20; i++) {
                Slot slot = menu.getSlot(i);
                if (slot.getItem().has(DataComponents.EQUIPPABLE)) {
                    candidates.add(slot);
                }
            }
            equipment = List.copyOf(candidates);
        }
    }

    private void character(GuiGraphicsExtractor graphics, BagLayout layout, int x, int y) {
        Pieces.image(graphics, "YYCreaterole/role_bg", BagLayout.CHARACTER);
        Frame area = new Frame(108, 192, 174, 241);
        var point = layout.screen(area);
        var mouse = layout.screen(new Frame(x, y, 1, 1));
        var pose = graphics.pose();
        pose.pushMatrix();
        pose.scale(1f / layout.scale(), 1f / layout.scale());
        pose.translate(-layout.x(), -layout.y());
        InventoryScreen.extractEntityInInventoryFollowsMouse(graphics, point.x(), point.y(), point.right(),
                point.y() + point.height(), Math.round(119 * layout.scale()), 0.0625F, mouse.x(), mouse.y(), player);
        pose.popMatrix();
    }

    private void info(GuiGraphicsExtractor graphics, Minecraft minecraft, BagLayout layout, int x, int y) {
        var font = minecraft.font;
        character(graphics, layout, x, y);
        Pieces.image(graphics, "YYNoviceAchieve/btn_elf", SWITCH);
        Pieces.image(graphics, "YYCreaterole/good_impress", new Frame(51, 508, 44, 45));
        Pieces.image(graphics, "YYCreaterole/bad_impress", new Frame(222, 508, 44, 45));
        Pieces.text(graphics, font, "0", 137, 519, 2.3F, 0xFF4C9BC5);
        Pieces.text(graphics, font, "0", 302, 519, 2.3F, 0xFFF07964);
        Pieces.panel(graphics, "MallInfoPanel", IDENTITY);
        Pieces.panel(graphics, "MallInfoPanel", DETAILS);
        Pieces.image(graphics, player.getSkin().model().name().equals("SLIM") ? "head/f_1" : "head/m_1", PORTRAIT);
        Pieces.text(graphics, font, "昵称： " + displayName(), 503, 77, 2.3F, Pieces.GRAY);
        Pieces.image(graphics, "YYCommonImages/history_begin_normal", HISTORY);
        Pieces.button(graphics, font, RENAME, "Blue", "更改昵称");
        Pieces.button(graphics, font, CHANGE_PHOTO, "Blue", "更改头像");
        String[] left = {"UID： " + uid(), "称号： 暂无称号", "村落： 暂无定居村落", "见证人： 无",
                "装扮收集： 0/" + Catalog.COSTUMES.size(), "成就点： " + player.getScore()};
        String[] right = {"等级： " + player.experienceLevel + "（经验： " + player.totalExperience + "）",
                "皮肤： " + (player.getSkin().model().name().equals("SLIM") ? "纤细" : "标准"),
                "伴侣： 无", "师傅： 无", "坐骑收集： 暂无记录", "领地点赞： 0"};
        for (int i = 0; i < left.length; i++) {
            int row = 211 + i * 59;
            if (i % 2 == 0) {
                Pieces.image(graphics, "YYCommonImages/list_choice_m", new Frame(391, row, 349, 58));
            } else {
                Pieces.image(graphics, "YYCommonImages/list_choice_m", new Frame(743, row, 346, 58));
            }
            Pieces.text(graphics, font, left[i], 409, row + 19, 2.24F, Pieces.GRAY);
            Pieces.text(graphics, font, right[i], 756, row + 19, 2.24F, Pieces.GRAY);
        }
        Pieces.fill(graphics, new Frame(739, 211, 3, 353), 0xFFC2BCA8);
        Pieces.image(graphics, "YYCreaterole/switch_normal", CHANGE_SKIN);
        Pieces.image(graphics, "YYCreaterole/switch_normal", COLLECT);
        if (showNames) {
            graphics.nextStratum();
            Pieces.panel(graphics, "CommonYellowBG", NAMES);
            Pieces.text(graphics, font, "曾用昵称：", NAMES.x() + 15, NAMES.y() + 20, 1.95F, Pieces.GRAY);
            Name local = localName();
            for (int i = 0; i < local.history().size(); i++) {
                Pieces.text(graphics, font, local.history().get(i), NAMES.x() + 15, NAMES.y() + 55 + i * 32, 1.9F, Pieces.GRAY);
            }
        }
    }

    private void closet(GuiGraphicsExtractor graphics, Minecraft minecraft, BagLayout layout, int x, int y) {
        Font font = minecraft.font;
        character(graphics, layout, x, y);
        Pieces.text(graphics, font, "‹ 我的衣柜", 49, 77, 2.45F, Pieces.BROWN);
        Pieces.image(graphics, "YYMallImages/btn_fashion_collection", new Frame(120, 498, 156, 60));
        Pieces.panel(graphics, "MallInfoPanel", CLOSET_LIST);
        for (int i = 0; i < WARDROBE.length; i++) {
            Frame area = wardrobe(i);
            Pieces.image(graphics, "YYMallImages/" + WARDROBE_ART[i] + "_normal", area);
            if (i == wardrobe) {
                Pieces.fill(graphics, area, 0x72000000);
            }
        }
        Pieces.button(graphics, font, BUY, "Green", "去购买");
        Pieces.image(graphics, "YYMallImages/chicken", new Frame(639, 201, 214, 153));
        Pieces.center(graphics, font, "您的衣柜中暂时没有" + WARDROBE[wardrobe] + "喔～",
                new Frame(442, 367, 610, 53), 2.65F, Pieces.GRAY);
    }

    private void elf(GuiGraphicsExtractor graphics, Font font) {
        Pieces.image(graphics, "YYCreaterole/role_bg", BagLayout.CHARACTER);
        Pieces.image(graphics, "YYNoviceAchieve/elf_info_normal_bg", new Frame(79, 142, 232, 278));
        String[] tip = {"当前无契约精灵", "快去与您的精灵对话", "来签订契约吧！"};
        for (int i = 0; i < tip.length; i++) {
            Pieces.center(graphics, font, tip[i], new Frame(37, 432 + 30 * i, 313, 32), 2.2F, Pieces.GRAY);
        }
        Pieces.panel(graphics, "MallInfoPanel", CLOSET_LIST);
        Pieces.image(graphics, "YYNoviceAchieve/elf_info_role_bg", new Frame(728, 76, 350, 438));
        Pieces.text(graphics, font, "精灵契约说明：", 398, 74, 2.24F, Pieces.GRAY);
        elfBlock(graphics, font, 126, "契约精灵的属性会加强到主人身上；", "精灵的心情越好，属性加成越高。");
        elfBlock(graphics, font, 229, "精灵的心情影响经验的获得比例；", "获得经验的劳累会使心情下降；",
                "小精灵的心情会随时间变化；", "心情不佳时，无法使用精灵背包及技能。");
        elfBlock(graphics, font, 465, "契约精灵学习技能后，可以帮助主人战斗。");
    }

    private static void elfBlock(GuiGraphicsExtractor graphics, Font font, int y, String... rows) {
        Pieces.image(graphics, "YYNoviceAchieve/elf_info_butterfly", new Frame(398, y, 27, 24));
        for (int i = 0; i < rows.length; i++) {
            Pieces.text(graphics, font, rows[i], 433, y + 36 * i, 2.06F, Pieces.GRAY);
        }
    }

    private void detail(GuiGraphicsExtractor graphics, Font font) {
        Pieces.panel(graphics, "MallInfoPanel", new Frame(22, 46, 1071, 520));
        Pieces.text(graphics, font, page == Page.SKILLS ? "‹ 技能说明" : "‹ 宝石属性", 49, 80, 2.55F, Pieces.BROWN);
        if (page == Page.GEMS) {
            Pieces.text(graphics, font, "护甲： " + player.getArmorValue(), 68, 152, 2.25F, Pieces.GRAY);
            Pieces.text(graphics, font, "攻击伤害： " + Math.round(player.getAttributeValue(Attributes.ATTACK_DAMAGE)),
                    68, 199, 2.25F, Pieces.GRAY);
        } else {
            Pieces.text(graphics, font, "当前没有已接入的装备技能", 68, 152, 2.25F, Pieces.GRAY);
        }
    }

    private static void trade(GuiGraphicsExtractor graphics, Font font) {
        String[] titles = {"对方昵称", "UID", "交易时间", "操作"};
        for (int i = 0; i < titles.length; i++) {
            Pieces.center(graphics, font, titles[i], new Frame(20 + i * 268, 35, 268, 55), 2.65F, 0xFFFFC65E);
        }
        Pieces.center(graphics, font, "注：列表最多存储最近100条信息", new Frame(75, 113, 966, 52), 2.25F, 0xFFF06450);
        Pieces.center(graphics, font, "暂无交易记录", new Frame(75, 171, 966, 47), 2.1F, Pieces.WHITE);
    }

    private void portraits(GuiGraphicsExtractor graphics, Font font, int x, int y) {
        List<Catalog.Entry> entries = portraits();
        gridClip(graphics, PHOTO_GRID);
        for (int i = offset; i < Math.min(offset + 50, entries.size()); i++) {
            Frame area = photo(i - offset);
            Pieces.image(graphics, entries.get(i).icon(), area);
            Pieces.fill(graphics, area, 0x6A000000);
            Pieces.image(graphics, "YYCommonImages/lock", new Frame(area.right() - 28, area.y() + 50, 27, 30));
        }
        graphics.disableScissor();
        Pieces.image(graphics, "YYCommonImages/help", HELP);
        Pieces.button(graphics, font, LEFT_FILTER, "Yellow", RARITIES[rarity]);
        Pieces.button(graphics, font, RIGHT_FILTER, "Yellow", OWNERSHIP[ownership]);
        if (dropdown != 0) {
            graphics.nextStratum();
            String[] labels = dropdown == 1 ? RARITIES : OWNERSHIP;
            for (int i = 0; i < labels.length; i++) {
                Frame row = dropdown(i, labels.length);
                Pieces.panel(graphics, "MallInfoPanel", row);
                Pieces.text(graphics, font, labels[i], row.x() + 17, row.y() + 18, 2.3F, Pieces.BROWN);
                if (i == (dropdown == 1 ? rarity : ownership)) {
                    Pieces.image(graphics, "YYCommonImages/select", new Frame(row.right() - 43, row.y() + 15, 32, 32));
                }
            }
        } else if (HELP.contains(x, y)) {
            popup(graphics, font, "头像收集说明", "当前服务器未接入头像收集奖励与卡券兑换。");
        }
    }

    private List<Catalog.Entry> portraits() {
        if (ownership == 0) {
            return List.of();
        }
        return rarity == 4 ? Catalog.PORTRAITS : Catalog.PORTRAITS.stream().filter(entry -> entry.kind() == 4 - rarity).toList();
    }

    private Frame dropdown(int row, int rows) {
        Frame button = dropdown == 1 ? LEFT_FILTER : RIGHT_FILTER;
        return new Frame(button.x(), button.y() - (rows - row) * 63, button.width(), 63);
    }

    private void collection(GuiGraphicsExtractor graphics, Font font, int x, int y) {
        Pieces.fill(graphics, new Frame(157, 63, 708, 21), 0xFF654826);
        Pieces.text(graphics, font, "0/" + Catalog.COSTUMES.size(), 887, 60, 2.1F, 0xFFFFD66D);
        Pieces.image(graphics, "YYMallImages/collection_award", AWARD);
        gridClip(graphics, COSTUME_GRID);
        for (int i = offset; i < Math.min(offset + 15, Catalog.COSTUMES.size()); i++) {
            Frame area = costume(i - offset);
            Catalog.Entry item = Catalog.COSTUMES.get(i);
            Pieces.panel(graphics, "MallInfoPanel", area);
            Pieces.center(graphics, font, item.label(), new Frame(area.x(), area.y(), area.width(), 47), 1.9F, 0xFF3B3A37);
            Pieces.image(graphics, item.icon(), new Frame(area.x() + 43, area.y() + 50, 98, 98));
            Pieces.fill(graphics, area, 0x71000000);
        }
        graphics.disableScissor();
    }

    private void skins(GuiGraphicsExtractor graphics, Font font) {
        List<Catalog.Entry> entries = skins();
        gridClip(graphics, SKIN_GRID);
        for (int i = offset; i < Math.min(offset + 12, entries.size()); i++) {
            Frame area = skin(i - offset);
            Catalog.Entry entry = entries.get(i);
            Pieces.panel(graphics, "MallSkinItemBg", area);
            if (i == skinIndex) {
                Pieces.fill(graphics, area, 0x55C74E2C);
            }
            Pieces.image(graphics, entry.icon(), new Frame(area.x() + 12, area.y() + 18, 114, 103));
            Pieces.text(graphics, font, entry.label(), area.x() + 137, area.y() + 15, 2.33F, Pieces.ORANGE);
            int y = area.y() + 48;
            for (var row : font.split(Pieces.label(entry.description()), 108)) {
                if (y > area.y() + 128) {
                    break;
                }
                Pieces.text(graphics, font, row, area.x() + 137, y, 1.48F, 0xFFBDBDBD);
                y += 18;
            }
        }
        graphics.disableScissor();
        Pieces.image(graphics, gender == 1 ? "YYMallImages/male_normal" : "YYMallImages/male_dis", MALE);
        Pieces.image(graphics, gender == 0 ? "YYMallImages/female_normal" : "YYMallImages/female_dis", FEMALE);
        Pieces.button(graphics, font, CHANGE, "Green", "更改");
    }

    private List<Catalog.Entry> skins() {
        return Catalog.SKINS.stream().filter(entry -> entry.kind() == gender).toList();
    }

    private static void popup(GuiGraphicsExtractor graphics, Font font, String heading, String message) {
        graphics.nextStratum();
        Frame area = new Frame(302, 383, 563, 119);
        Pieces.fill(graphics, area, 0xFFC6C6C6);
        Pieces.fill(graphics, new Frame(304, 385, 559, 115), 0xFF50514E);
        Pieces.text(graphics, font, heading, 328, 402, 2.5F, Pieces.ORANGE);
        Pieces.text(graphics, font, message, 328, 448, 1.9F, Pieces.WHITE);
    }

    private static void gridClip(GuiGraphicsExtractor graphics, Frame area) {
        graphics.enableScissor(area.x(), area.y(), area.right(), area.y() + area.height());
    }

    boolean click(Backpack screen, Minecraft minecraft, int x, int y) {
        if (name != null) {
            if (BagLayout.CANCEL.contains(x, y)) {
                back();
            } else if (BagLayout.CONFIRM.contains(x, y)) {
                saveName();
            }
            return true;
        }
        return switch (page) {
            case EQUIPMENT -> equipmentClick(screen, x, y);
            case INFO -> infoClick(screen, minecraft, x, y);
            case CLOSET -> closetClick(screen, x, y);
            case ELF, SKILLS, GEMS -> {
                if (BACK.contains(x, y)) {
                    back();
                }
                yield true;
            }
            case PORTRAITS -> portraitClick(screen, x, y);
            case COLLECTION -> {
                if (AWARD.contains(x, y)) {
                    screen.unavailable("当前服务器未接入装扮收集奖励");
                }
                yield true;
            }
            case SKINS -> skinClick(screen, x, y);
            case TRADE -> true;
        };
    }

    private boolean equipmentClick(Backpack screen, int x, int y) {
        if (SWITCH.contains(x, y) || new Frame(32, 55, 66, 83).contains(x, y)) {
            page = Page.CLOSET;
            return true;
        }
        if (COSTUME.contains(x, y) || GEMS.contains(x, y)) {
            page = COSTUME.contains(x, y) ? Page.SKILLS : Page.GEMS;
            return true;
        }
        for (int i = 0; i < 3; i++) {
            if (preset(i).contains(x, y)) {
                outfit = i;
                screen.unavailable("当前服务器未接入装备方案");
                return true;
            }
        }
        return false;
    }

    private boolean infoClick(Backpack screen, Minecraft minecraft, int x, int y) {
        if (SWITCH.contains(x, y)) {
            page = Page.ELF;
            return true;
        }
        if (HISTORY.contains(x, y)) {
            showNames = !showNames;
            return true;
        }
        if (showNames && NAMES.contains(x, y)) {
            return true;
        }
        showNames = false;
        if (RENAME.contains(x, y)) {
            Frame a = screen.layout().screen(new Frame(381, 282, 331, 34));
            name = new EditBox(minecraft.font, a.x(), a.y(), a.width(), a.height(), Component.literal("本机显示昵称"));
            name.setMaxLength(24);
            name.setValue(displayName());
            name.setBordered(false);
            name.setTextColor(0xFF47423B);
            screen.setFocused(name);
            return true;
        }
        if (CHANGE_PHOTO.contains(x, y) || PORTRAIT.contains(x, y) || CHANGE_SKIN.contains(x, y) || COLLECT.contains(x, y)) {
            page = COLLECT.contains(x, y) ? Page.COLLECTION : CHANGE_SKIN.contains(x, y) ? Page.SKINS : Page.PORTRAITS;
            offset = 0;
            return true;
        }
        return false;
    }

    private boolean closetClick(Backpack screen, int x, int y) {
        if (BACK.contains(x, y)) {
            back();
        } else if (new Frame(120, 498, 156, 60).contains(x, y)) {
            page = Page.COLLECTION;
            offset = 0;
        } else if (BUY.contains(x, y)) {
            screen.unavailable("当前服务器未接入时装商城");
        } else {
            for (int i = 0; i < WARDROBE.length; i++) {
                if (wardrobe(i).contains(x, y)) {
                    wardrobe = i;
                    break;
                }
            }
        }
        return true;
    }

    private boolean portraitClick(Backpack screen, int x, int y) {
        if (dropdown != 0) {
            int rows = dropdown == 1 ? RARITIES.length : OWNERSHIP.length;
            for (int i = 0; i < rows; i++) {
                if (dropdown(i, rows).contains(x, y)) {
                    if (dropdown == 1) {
                        rarity = i;
                    } else {
                        ownership = i;
                    }
                    dropdown = 0;
                    offset = 0;
                    return true;
                }
            }
        }
        if (LEFT_FILTER.contains(x, y) || RIGHT_FILTER.contains(x, y)) {
            int button = LEFT_FILTER.contains(x, y) ? 1 : 2;
            dropdown = dropdown == button ? 0 : button;
            return true;
        }
        dropdown = 0;
        List<Catalog.Entry> entries = portraits();
        for (int i = offset; i < Math.min(offset + 50, entries.size()); i++) {
            if (PHOTO_GRID.contains(x, y) && photo(i - offset).contains(x, y)) {
                screen.unavailable(entries.get(i).label() + " 尚未解锁");
                return true;
            }
        }
        return true;
    }

    private boolean skinClick(Backpack screen, int x, int y) {
        if (MALE.contains(x, y) || FEMALE.contains(x, y)) {
            gender = MALE.contains(x, y) ? 1 : 0;
            offset = 0;
            skinIndex = 0;
        } else if (CHANGE.contains(x, y)) {
            screen.unavailable("这套皮肤可在目录预览。游戏角色仍使用当前已安装的皮肤。");
        } else {
            List<Catalog.Entry> entries = skins();
            for (int i = offset; i < Math.min(offset + 12, entries.size()); i++) {
                if (SKIN_GRID.contains(x, y) && skin(i - offset).contains(x, y)) {
                    skinIndex = i;
                    break;
                }
            }
        }
        return true;
    }

    boolean scroll(double amount) {
        int width = switch (page) {
            case PORTRAITS -> 10;
            case SKINS -> 3;
            case COLLECTION -> 5;
            default -> 0;
        };
        if (width == 0) {
            return false;
        }
        int size = switch (page) {
            case PORTRAITS -> portraits().size();
            case SKINS -> skins().size();
            default -> Catalog.COSTUMES.size();
        };
        int displayedRows = page == Page.PORTRAITS ? 4 : page == Page.SKINS ? 3 : 2;
        offset = Math.clamp(offset + (amount < 0 ? width : -width), 0,
                Math.max(0, Math.ceilDiv(size, width) - displayedRows) * width);
        return true;
    }

    boolean key(KeyEvent event) {
        if (name != null && event.isConfirmation()) {
            saveName();
            return true;
        }
        return false;
    }

    boolean fieldClicked(MouseButtonEvent event, boolean doubleClick) {
        return name != null && name.mouseClicked(event, doubleClick);
    }

    private void saveName() {
        String value = name.getValue().strip();
        if (!value.isEmpty() && !value.equals(displayName())) {
            var previous = new ArrayList<>(localName().history());
            previous.addFirst(displayName());
            LOCAL_NAMES.put(player.getUUID(), new Name(value, List.copyOf(previous.subList(0, Math.min(7, previous.size())))));
        }
        back();
    }

    private Name localName() {
        return LOCAL_NAMES.getOrDefault(player.getUUID(), new Name(player.getGameProfile().name(), List.of()));
    }

    private String displayName() {
        return localName().current();
    }

    private String uid() {
        return player.getUUID().toString().substring(0, 8);
    }

    private static Frame preset(int row) { return new Frame(287, 197 + row * 78, 54, 54); }
    private static Frame photo(int index) { return new Frame(27 + index % 10 * 107, 43 + index / 10 * 104, 82, 82); }
    private static Frame costume(int index) { return new Frame(62 + index % 5 * 201, 125 + index / 5 * 173, 178, 154); }
    private static Frame skin(int index) { return new Frame(35 + index % 3 * 352, 34 + index / 3 * 156, 332, 139); }
    private static Frame wardrobe(int index) { return new Frame(399 + index * 84, 65, 84, 53); }

    private enum Page {
        EQUIPMENT, INFO, CLOSET, ELF, SKILLS, GEMS, TRADE, PORTRAITS, COLLECTION, SKINS
    }

    private record Name(String current, List<String> history) {
    }
}
