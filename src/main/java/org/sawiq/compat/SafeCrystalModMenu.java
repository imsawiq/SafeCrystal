package org.sawiq.compat;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import net.minecraft.client.gui.screen.Screen;
import org.sawiq.gui.SafeCrystalConfigScreen;

public class SafeCrystalModMenu implements ModMenuApi {
    @Override
    public ConfigScreenFactory<Screen> getModConfigScreenFactory() {
        return SafeCrystalConfigScreen::new;
    }
}
