package io.github.bizcub.recipesketch.platform;

import net.minecraftforge.fml.IExtensionPoint.DisplayTest;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;

@Mod("recipe_sketch")
public final class Forge {
    public Forge(FMLJavaModLoadingContext context) {
        context.registerExtensionPoint(DisplayTest.class, DisplayTest.IGNORE_ALL_VERSION);
    }
}
