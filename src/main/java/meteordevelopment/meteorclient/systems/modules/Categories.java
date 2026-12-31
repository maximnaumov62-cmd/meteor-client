/*
 * This file is part of the Meteor Client distribution (https://github.com).
 * Copyright (c) Meteor Development.
 */

package meteordevelopment.meteorclient.systems.modules;

import meteordevelopment.meteorclient.addons.AddonManager;
import meteordevelopment.meteorclient.addons.MeteorAddon;
import net.minecraft.item.Items;

public class Categories {
    public static final Category Combat = new Category("Бой", Items.NETHERITE_SWORD.getDefaultStack());
    public static final Category Movement = new Category("Движение", Items.FEATHER.getDefaultStack());
    public static final Category Render = new Category("Визуалы и ESP", Items.ENDER_EYE.getDefaultStack());
    public static final Category World = new Category("Мир и Строительство", Items.GRASS_BLOCK.getDefaultStack());
    public static final Category Player = new Category("Игрок и Инвентарь", Items.CHEST.getDefaultStack());
    public static final Category Misc = new Category("Утилиты и Сервер", Items.COMMAND_BLOCK.getDefaultStack());

    public static boolean REGISTERING;

    public static void init() {
        REGISTERING = true;

        Modules.registerCategory(Combat);
        Modules.registerCategory(Movement);
        Modules.registerCategory(Render);
        Modules.registerCategory(World);
        Modules.registerCategory(Player);
        Modules.registerCategory(Misc);

        AddonManager.ADDONS.forEach(MeteorAddon::onRegisterCategories);

        REGISTERING = false;
    }
}
