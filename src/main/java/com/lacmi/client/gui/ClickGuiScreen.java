package com.lacmi.client.gui;

import com.lacmi.client.core.Module;
import com.lacmi.client.core.ModuleCategory;
import com.lacmi.client.core.ModuleManager;
import com.lacmi.client.render.LacmiRender2D;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.List;

public final class ClickGuiScreen extends Screen {
    private static final int PANEL_WIDTH = 700;
    private static final int PANEL_HEIGHT = 410;
    private static final int SIDEBAR_WIDTH = 142;

    private ModuleCategory selectedCategory = ModuleCategory.RENDER;
    private int panelX;
    private int panelY;

    public ClickGuiScreen() {
        super(Text.literal("LacmiClient"));
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0xB80A0D16);

        int panelWidth = Math.min(PANEL_WIDTH, Math.max(320, width - 28));
        int panelHeight = Math.min(PANEL_HEIGHT, Math.max(250, height - 28));
        panelX = (width - panelWidth) / 2;
        panelY = (height - panelHeight) / 2;

        LacmiRender2D.roundedBox(context, panelX, panelY, panelWidth, panelHeight, 0xF0141928);
        LacmiRender2D.roundedBox(context, panelX + 1, panelY + 1, panelWidth - 2, 54, 0xFF1B2336);
        LacmiRender2D.text(context, textRenderer, "LACMI", panelX + 22, panelY + 17, 0xFFFFFFFF);
        LacmiRender2D.text(context, textRenderer, "CLIENT  /  1.21.4", panelX + 77, panelY + 18, 0xFF9AA8C5);
        LacmiRender2D.text(context, textRenderer, "RIGHT SHIFT  •  CLOSE", panelX + panelWidth - 174, panelY + 20, 0xFF77839D);

        context.fill(panelX + SIDEBAR_WIDTH, panelY + 54, panelX + SIDEBAR_WIDTH + 1, panelY + panelHeight - 16, 0xFF2A3348);

        int tabY = panelY + 76;
        for (ModuleCategory category : ModuleCategory.values()) {
            int y = tabY + category.ordinal() * 43;
            boolean selected = category == selectedCategory;
            if (selected) {
                LacmiRender2D.roundedBox(context, panelX + 12, y - 7, SIDEBAR_WIDTH - 24, 32, 0xFF303E5D);
                context.fill(panelX + 12, y, panelX + 15, y + 18, 0xFF8EA2FF);
            }
            LacmiRender2D.text(context, textRenderer, category.getDisplayName(), panelX + 27, y + 2,
                    selected ? 0xFFFFFFFF : 0xFF9BA7BF);
        }

        List<Module> modules = ModuleManager.getModules(selectedCategory);
        int contentX = panelX + SIDEBAR_WIDTH + 22;
        int contentY = panelY + 76;
        int contentWidth = panelWidth - SIDEBAR_WIDTH - 42;
        LacmiRender2D.text(context, textRenderer, selectedCategory.getDisplayName(), contentX, contentY - 2, 0xFFFFFFFF);
        LacmiRender2D.text(context, textRenderer, "MODULES", contentX, contentY + 17, 0xFF7F8BA5);

        int cardWidth = Math.max(130, (contentWidth - 12) / 2);
        for (int i = 0; i < modules.size(); i++) {
            Module module = modules.get(i);
            int column = i % 2;
            int row = i / 2;
            int x = contentX + column * (cardWidth + 12);
            int y = contentY + 46 + row * 77;

            LacmiRender2D.roundedBox(context, x, y, cardWidth, 65, 0xFF202A3D);
            LacmiRender2D.text(context, textRenderer, module.getName(), x + 12, y + 10, 0xFFF0F3FA);
            String state = module.isImplemented() ? (module.isEnabled() ? "ON" : "OFF") : "SOON";
            int stateColor = module.isImplemented() ? (module.isEnabled() ? 0xFF8EA2FF : 0xFF9BA7BF) : 0xFFFFC978;
            int stateWidth = textRenderer.getWidth(state);
            LacmiRender2D.text(context, textRenderer, state, x + cardWidth - stateWidth - 12, y + 10, stateColor);

            String description = module.getDescription();
            if (textRenderer.getWidth(description) > cardWidth - 24) {
                description = textRenderer.trimToWidth(description, cardWidth - 28) + "...";
            }
            LacmiRender2D.text(context, textRenderer, description, x + 12, y + 34, 0xFF9AA7BF);
        }

        LacmiRender2D.text(context, textRenderer, "Click a ready module to toggle it.", contentX, panelY + panelHeight - 28, 0xFF77839D);
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0) return super.mouseClicked(mouseX, mouseY, button);

        int tabY = panelY + 76;
        for (ModuleCategory category : ModuleCategory.values()) {
            int y = tabY + category.ordinal() * 43;
            if (mouseX >= panelX + 10 && mouseX <= panelX + SIDEBAR_WIDTH - 10
                    && mouseY >= y - 8 && mouseY <= y + 28) {
                selectedCategory = category;
                return true;
            }
        }

        List<Module> modules = ModuleManager.getModules(selectedCategory);
        int panelWidth = Math.min(PANEL_WIDTH, Math.max(320, width - 28));
        int contentX = panelX + SIDEBAR_WIDTH + 22;
        int contentY = panelY + 76;
        int contentWidth = panelWidth - SIDEBAR_WIDTH - 42;
        int cardWidth = Math.max(130, (contentWidth - 12) / 2);

        for (int i = 0; i < modules.size(); i++) {
            int column = i % 2;
            int row = i / 2;
            int x = contentX + column * (cardWidth + 12);
            int y = contentY + 46 + row * 77;
            if (mouseX >= x && mouseX <= x + cardWidth && mouseY >= y && mouseY <= y + 65) {
                Module module = modules.get(i);
                if (module.isImplemented()) module.toggle();
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
