package com.lacmi.client.gui;

import com.lacmi.client.core.Module;
import com.lacmi.client.core.ModuleCategory;
import com.lacmi.client.core.ModuleManager;
import com.lacmi.client.render.LacmiRender2D;
import com.lacmi.client.setting.ModuleSetting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.List;

/**
 * Compact DropDown-style GUI.
 *
 * The screen uses opaque panels only. There is no blur shader or vanilla
 * background pass, so module labels remain sharp and readable.
 */
public final class ClickGuiScreen extends Screen {
    private static final int PANEL_WIDTH = 700;
    private static final int PANEL_HEIGHT = 410;
    private static final int SIDEBAR_WIDTH = 142;
    private static final int CARD_HEIGHT = 80;
    private static final int CARD_SPACING = 85;

    private ModuleCategory selectedCategory = ModuleCategory.RENDER;

    private int panelX;
    private int panelY;
    private int contentX;
    private int contentY;
    private int cardWidth;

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

        LacmiRender2D.roundedBox(
                context,
                panelX,
                panelY,
                panelWidth,
                panelHeight,
                0xF0141928
        );

        LacmiRender2D.roundedBox(
                context,
                panelX + 1,
                panelY + 1,
                panelWidth - 2,
                54,
                0xFF1B2336
        );

        LacmiRender2D.text(context, textRenderer, "LACMI", panelX + 22, panelY + 17, 0xFFFFFFFF);
        LacmiRender2D.text(context, textRenderer, "CLIENT  /  1.21.4", panelX + 77, panelY + 18, 0xFF9AA8C5);
        LacmiRender2D.text(context, textRenderer, "RIGHT SHIFT  •  CLOSE", panelX + panelWidth - 174, panelY + 20, 0xFF77839D);

        drawSidebar(context);
        drawModuleList(context, panelWidth, mouseX, mouseY);
    }

    private void drawSidebar(DrawContext context) {
        context.fill(
                panelX + SIDEBAR_WIDTH,
                panelY + 54,
                panelX + SIDEBAR_WIDTH + 1,
                panelY + PANEL_HEIGHT - 16,
                0xFF2A3348
        );

        int tabY = panelY + 76;

        for (ModuleCategory category : ModuleCategory.values()) {
            int y = tabY + category.ordinal() * 43;
            boolean selected = category == selectedCategory;

            if (selected) {
                LacmiRender2D.roundedBox(
                        context,
                        panelX + 12,
                        y - 7,
                        SIDEBAR_WIDTH - 24,
                        32,
                        0xFF303E5D
                );

                context.fill(
                        panelX + 12,
                        y,
                        panelX + 15,
                        y + 18,
                        0xFF8EA2FF
                );
            }

            LacmiRender2D.text(
                    context,
                    textRenderer,
                    category.getDisplayName(),
                    panelX + 27,
                    y + 2,
                    selected ? 0xFFFFFFFF : 0xFF9BA7BF
            );
        }
    }

    private void drawModuleList(
            DrawContext context,
            int panelWidth,
            int mouseX,
            int mouseY
    ) {
        List<Module> modules = ModuleManager.getModules(selectedCategory);

        contentX = panelX + SIDEBAR_WIDTH + 22;
        contentY = panelY + 76;

        int contentWidth = panelWidth - SIDEBAR_WIDTH - 42;
        cardWidth = Math.max(130, (contentWidth - 12) / 2);

        LacmiRender2D.text(
                context,
                textRenderer,
                selectedCategory.getDisplayName(),
                contentX,
                contentY - 2,
                0xFFFFFFFF
        );

        LacmiRender2D.text(
                context,
                textRenderer,
                "MODULES",
                contentX,
                contentY + 17,
                0xFF7F8BA5
        );

        for (int index = 0; index < modules.size(); index++) {
            drawModuleCard(context, modules.get(index), index, mouseX, mouseY);
        }

        LacmiRender2D.text(
                context,
                textRenderer,
                "Top area: toggle module. Bottom area: adjust its first setting.",
                contentX,
                panelY + PANEL_HEIGHT - 28,
                0xFF77839D
        );
    }

    private void drawModuleCard(
            DrawContext context,
            Module module,
            int index,
            int mouseX,
            int mouseY
    ) {
        int column = index % 2;
        int row = index / 2;
        int x = contentX + column * (cardWidth + 12);
        int y = contentY + 46 + row * CARD_SPACING;

        boolean hovered = mouseX >= x
                && mouseX <= x + cardWidth
                && mouseY >= y
                && mouseY <= y + CARD_HEIGHT;

        int background = hovered ? 0xFF29364D : 0xFF202A3D;

        LacmiRender2D.roundedBox(
                context,
                x,
                y,
                cardWidth,
                CARD_HEIGHT,
                background
        );

        LacmiRender2D.text(
                context,
                textRenderer,
                module.getName(),
                x + 12,
                y + 9,
                0xFFF0F3FA
        );

        String state = module.isImplemented()
                ? (module.isEnabled() ? "ON" : "OFF")
                : "SOON";

        int stateColor = module.isImplemented()
                ? (module.isEnabled() ? 0xFF8EA2FF : 0xFF9BA7BF)
                : 0xFFFFC978;

        int stateWidth = textRenderer.getWidth(state);

        LacmiRender2D.text(
                context,
                textRenderer,
                state,
                x + cardWidth - stateWidth - 12,
                y + 9,
                stateColor
        );

        String description = module.getDescription();

        if (textRenderer.getWidth(description) > cardWidth - 24) {
            description = textRenderer.trimToWidth(description, cardWidth - 30) + "...";
        }

        LacmiRender2D.text(
                context,
                textRenderer,
                description,
                x + 12,
                y + 29,
                0xFF9AA7BF
        );

        drawSettings(context, module, x, y);
    }

    private void drawSettings(
            DrawContext context,
            Module module,
            int x,
            int y
    ) {
        List<ModuleSetting> settings = module.getSettings();
        int visibleSettings = Math.min(settings.size(), 2);

        for (int settingIndex = 0; settingIndex < visibleSettings; settingIndex++) {
            ModuleSetting setting = settings.get(settingIndex);
            String settingText = setting.getName() + ": " + setting.getDisplayValue();

            if (textRenderer.getWidth(settingText) > cardWidth - 48) {
                settingText = textRenderer.trimToWidth(settingText, cardWidth - 54) + "...";
            }

            int settingY = y + 47 + (settingIndex * 14);

            LacmiRender2D.text(
                    context,
                    textRenderer,
                    settingText,
                    x + 12,
                    settingY,
                    0xFFB8C5E0
            );

            LacmiRender2D.text(
                    context,
                    textRenderer,
                    "‹  ›",
                    x + cardWidth - 28,
                    settingY,
                    0xFF8EA2FF
            );
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0 && button != 1) {
            return super.mouseClicked(mouseX, mouseY, button);
        }

        int tabY = panelY + 76;

        for (ModuleCategory category : ModuleCategory.values()) {
            int y = tabY + category.ordinal() * 43;

            if (mouseX >= panelX + 10
                    && mouseX <= panelX + SIDEBAR_WIDTH - 10
                    && mouseY >= y - 8
                    && mouseY <= y + 28) {
                selectedCategory = category;
                return true;
            }
        }

        List<Module> modules = ModuleManager.getModules(selectedCategory);

        for (int index = 0; index < modules.size(); index++) {
            int column = index % 2;
            int row = index / 2;
            int x = contentX + column * (cardWidth + 12);
            int y = contentY + 46 + row * CARD_SPACING;

            boolean insideCard = mouseX >= x
                    && mouseX <= x + cardWidth
                    && mouseY >= y
                    && mouseY <= y + CARD_HEIGHT;

            if (!insideCard) {
                continue;
            }

            Module module = modules.get(index);

            if (mouseY <= y + 43) {
                if (module.isImplemented()) {
                    module.toggle();
                }

                return true;
            }

            int settingIndex = (int) ((mouseY - (y + 45)) / 14.0D);
            List<ModuleSetting> settings = module.getSettings();

            if (settingIndex >= 0 && settingIndex < Math.min(settings.size(), 2)) {
                ModuleSetting setting = settings.get(settingIndex);
                int direction = mouseX < x + (cardWidth / 2) ? -1 : 1;
                setting.adjust(direction);
            }

            return true;
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
