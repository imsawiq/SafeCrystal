package org.sawiq.safecrystal;

import com.terraformersmc.modmenu.api.ConfigScreenFactory;
import com.terraformersmc.modmenu.api.ModMenuApi;
import org.sawiq.safecrystal.gui.SafeCrystalScreen;

public final class SafeCrystalModMenu implements ModMenuApi {
    @Override
    public ConfigScreenFactory<?> getModConfigScreenFactory() {
        return SafeCrystalScreen::new;
    }
}
