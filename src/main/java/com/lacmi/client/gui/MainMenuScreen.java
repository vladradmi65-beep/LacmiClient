package com.lacmi.client.gui;

import com.lacmi.client.render.LacmiRender2D;
import com.lacmi.client.render.WinterThemeRenderer;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.screen.option.OptionsScreen;
import net.minecraft.client.gui.screen.multiplayer.MultiplayerScreen;
import net.minecraft.client.gui.screen.world.SelectWorldScreen;
import net.minecraft.text.Text;

public final class MainMenuScreen extends Screen {
    public MainMenuScreen() {
        super(Text.literal("LacmiClient"));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fillGradient(0, 0, width, height, 0xFF11182B, 0xFF080B13);
        WinterThemeRenderer.drawMenuDecoration(context, width, height);

        int panelWidth = Math.min(520, width - 32);
        int panelHeight = Math.min(330, height - 32);
        int x = (width - panelWidth) / 2;
        int y = (height - panelHeight) / 2;

        LacmiRender2D.roundedBox(context, x, y, panelWidth, panelHeight, 0xDD1A2234);
        LacmiRender2D.roundedBox(context, x + 25, y + 25, 42, 42, 0xFF8297F8);
        LacmiRender2D.centeredText(context, textRenderer, "L", x + 46, y + 38, 0xFFFFFFFF);
        LacmiRender2D.text(context, textRenderer, "LacmiClient", x + 80, y + 28, 0xFFFFFFFF);
        LacmiRender2D.text(context, textRenderer, "New Year Edition  •  2027", x + 80, y + 46, 0xFF9EABC5);
        LacmiRender2D.text(context, textRenderer, "MINECRAFT 1.21.4  •  FABRIC", x + 27, y + 88, 0xFF7F8CA8);

        int buttonWidth = (panelWidth - 74) / 2;
        int buttonHeight = 48;
        int firstX = x + 25;
        int secondX = firstX + buttonWidth + 24;
        int firstY = y + 122;
        drawMenuButton(context, firstX, firstY, buttonWidth, buttonHeight, "Singleplayer", mouseX, mouseY);
        drawMenuButton(context, secondX, firstY, buttonWidth, buttonHeight, "Multiplayer", mouseX, mouseY);
        drawMenuButton(context, firstX, firstY + 62, buttonWidth, buttonHeight, "Options", mouseX, mouseY);
        drawMenuButton(context, secondX, firstY + 62, buttonWidth, buttonHeight, "Client modules", mouseX, mouseY);
        LacmiRender2D.text(context, textRenderer, "LACMI CLIENT  •  WINTER UPDATE 2027", x + 26, y + panelHeight - 30, 0xFF73809B);
    }

    private void drawMenuButton(DrawContext context, int x, int y, int w, int h, String label, int mouseX, int mouseY) {
        boolean hovered = mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
        LacmiRender2D.roundedBox(context, x, y, w, h, hovered ? 0xFF354363 : 0xFF28334A);
        LacmiRender2D.text(context, textRenderer, label, x + 15, y + 18, 0xFFF4F6FC);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);

        int panelWidth = Math.min(520, width - 32);
        int panelHeight = Math.min(330, height - 32);
        int x = (width - panelWidth) / 2;
        int y = (height - panelHeight) / 2;
        int buttonWidth = (panelWidth - 74) / 2;
        int firstX = x + 25;
        int secondX = firstX + buttonWidth + 24;
        int firstY = y + 122;

        if (inside(mouseX, mouseY, firstX, firstY, buttonWidth, 48)) {
            client.setScreen(new SelectWorldScreen(this));
            return true;
        }
        if (inside(mouseX, mouseY, secondX, firstY, buttonWidth, 48)) {
            client.setScreen(new MultiplayerScreen(this));
            return true;
        }
        if (inside(mouseX, mouseY, firstX, firstY + 62, buttonWidth, 48)) {
            client.setScreen(new OptionsScreen(this, client.options));
            return true;
        }
        if (inside(mouseX, mouseY, secondX, firstY + 62, buttonWidth, 48)) {
            client.setScreen(new ClickGuiScreen());
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private boolean inside(double mouseX, double mouseY, int x, int y, int w, int h) {
        return mouseX >= x && mouseX <= x + w && mouseY >= y && mouseY <= y + h;
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
