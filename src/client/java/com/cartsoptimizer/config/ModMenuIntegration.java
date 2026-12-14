package com.cartsoptimizer.config;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import net.minecraft.client.gui.screens.Screen;

// Read by Mod Menu when it is installed, giving the mod a config button. It lives in
// its own class and is only referenced from the "modmenu" entrypoint, so the mod
// still loads perfectly fine if Mod Menu is not present.
public class ModMenuIntegration implements ModMenuApi {

    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return parent -> new CartsConfigScreen(parent);
    }
}
