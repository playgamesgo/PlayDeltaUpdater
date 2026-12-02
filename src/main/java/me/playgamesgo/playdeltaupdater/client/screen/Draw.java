package me.playgamesgo.playdeltaupdater.client.screen;

import net.minecraft.client.gui.Font;
import net.minecraft.network.chat.Component;
import net.minecraft.util.FormattedCharSequence;
//? if >=26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//?} else {
/*import net.minecraft.client.gui.GuiGraphics;
*///?}

import java.util.List;

public final class Draw {
    public static final int WHITE = 0xFFFFFFFF;
    public static final int GRAY = 0xFFA0A0A0;
    public static final int RED = 0xFFFF5555;
    public static final int YELLOW = 0xFFFFFF55;
    public static final int BLACK = 0xFF000000;

    //? if >=26.1 {
    private final GuiGraphicsExtractor g;

    public Draw(GuiGraphicsExtractor g, Font font) {
        this.g = g;
        this.font = font;
    }
    //?} else {
    /*private final GuiGraphics g;

    public Draw(GuiGraphics g, Font font) {
        this.g = g;
        this.font = font;
    }
    *///?}

    public final Font font;

    public void fill(int x1, int y1, int x2, int y2, int argb) {
        g.fill(x1, y1, x2, y2, argb);
    }

    public void centered(Component text, int centerX, int y, int argb) {
        //? if >=26.1 {
        g.centeredText(font, text, centerX, y, argb);
        //?} else {
        /*g.drawCenteredString(font, text, centerX, y, argb);
        *///?}
    }

    public void centered(FormattedCharSequence text, int centerX, int y, int argb) {
        //? if >=26.1 {
        g.centeredText(font, text, centerX, y, argb);
        //?} else {
        /*g.drawCenteredString(font, text, centerX, y, argb);
        *///?}
    }

    public void text(Component text, int x, int y, int argb) {
        //? if >=26.1 {
        g.text(font, text, x, y, argb);
        //?} else {
        /*g.drawString(font, text, x, y, argb);
        *///?}
    }

    public void text(String text, int x, int y, int argb) {
        //? if >=26.1 {
        g.text(font, text, x, y, argb);
        //?} else {
        /*g.drawString(font, text, x, y, argb);
        *///?}
    }

    public void text(FormattedCharSequence text, int x, int y, int argb) {
        //? if >=26.1 {
        g.text(font, text, x, y, argb);
        //?} else {
        /*g.drawString(font, text, x, y, argb);
        *///?}
    }

    public int wrappedCentered(Component text, int centerX, int y, int maxWidth, int maxLines, int argb) {
        List<FormattedCharSequence> lines = font.split(text, maxWidth);
        for (int i = 0; i < lines.size() && i < maxLines; i++) {
            centered(lines.get(i), centerX, y, argb);
            y += font.lineHeight + 2;
        }
        return y;
    }

    public void progressBar(int x, int y, int width, int height, double progress) {
        fill(x, y, x + width, y + height, WHITE);
        fill(x + 1, y + 1, x + width - 1, y + height - 1, BLACK);
        int inner = (int) Math.round((width - 4) * Math.clamp(progress, 0, 1));
        if (inner > 0) fill(x + 2, y + 2, x + 2 + inner, y + height - 2, WHITE);
    }
}
