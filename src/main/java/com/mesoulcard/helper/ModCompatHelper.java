package com.mesoulcard.helper;

import java.util.List;
import net.neoforged.fml.ModList;

public class ModCompatHelper {
    private static final List<String> COMPAT_LIST = List.of("appflux", "expandedae");

    public static boolean hasCompatModsLoaded() {
        for (String item : COMPAT_LIST ) {
            if (ModList.get().isLoaded(item)) {
                return true;
            }
        }
        return false;
    }
}
