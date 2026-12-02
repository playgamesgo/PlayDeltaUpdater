package me.playgamesgo.playdeltaupdater.mixin;

import me.playgamesgo.playdeltaupdater.client.screen.ScreenRouter;
//? if >=26.2 {
import net.minecraft.client.gui.Gui;
//?} else {
/*import net.minecraft.client.Minecraft;
*///?}
import net.minecraft.client.gui.screens.Screen;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.ModifyVariable;

@Mixin(/*? if >=26.2 {*/Gui.class/*?} else {*//*Minecraft.class*//*?}*/)
public abstract class SetScreenMixin {
    @ModifyVariable(method = "setScreen", at = @At("HEAD"), argsOnly = true)
    private Screen playdeltaupdater$route(Screen screen) {
        return ScreenRouter.route(screen);
    }
}
