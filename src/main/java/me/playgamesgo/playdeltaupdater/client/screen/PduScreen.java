package me.playgamesgo.playdeltaupdater.client.screen;

import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
//? if >=26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
import org.jspecify.annotations.NonNull;
//?} else {
/*import net.minecraft.client.gui.GuiGraphics;
*///?}

public abstract class PduScreen extends Screen {
    protected static final int BUTTON_HEIGHT = 20;

    protected PduScreen(Component title) {
        super(title);
    }

    //? if >=26.1 {
    @Override
    public void extractRenderState(@NonNull GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        super.extractRenderState(graphics, mouseX, mouseY, delta);
        drawContents(new Draw(graphics, this.font));
    }
    //?} else {
    /*@Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        super.render(graphics, mouseX, mouseY, delta);
        drawContents(new Draw(graphics, this.font));
    }
    *///?}

    protected abstract void drawContents(Draw draw);

    protected Button button(Component text, int x, int y, int width, Button.OnPress onPress) {
        return addRenderableWidget(Button.builder(text, onPress).bounds(x, y, width, BUTTON_HEIGHT).build());
    }

    protected int footerY() {
        return this.height - 28;
    }
}
