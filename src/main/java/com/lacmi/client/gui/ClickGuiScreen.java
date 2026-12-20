package com.lacmi.client.gui;

import com.lacmi.client.core.Module;
import com.lacmi.client.core.ModuleCategory;
import com.lacmi.client.core.ModuleManager;
import com.lacmi.client.render.LacmiRender2D;
import com.lacmi.client.render.WinterThemeRenderer;
import com.lacmi.client.core.ModuleKeybindManager;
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
 *
 * The module area is independently clipped and scrollable. This keeps large
 * categories such as PVE usable on short displays without drawing cards over
 * the footer or outside the main LacmiClient panel.
 */
public final class ClickGuiScreen extends Screen {
    private static final int PANEL_WIDTH = 700;
    private static final int PANEL_HEIGHT = 410;
    private static final int SIDEBAR_WIDTH = 142;

    private static final int CARD_HEIGHT = 80;
    private static final int CARD_SPACING = 85;
    private static final int CARD_GAP = 12;

    private static final int CONTENT_TOP_OFFSET = 122;
    private static final int CONTENT_BOTTOM_MARGIN = 50;
    private static final int SCROLL_STEP = 42;

    private ModuleCategory selectedCategory = ModuleCategory.RENDER;

    private int panelX;
    private int panelY;
    private int panelWidth;
    private int panelHeight;

    private int contentX;
    private int contentY;
    private int contentWidth;

    private int cardWidth;
    private int cardColumns;

    private int cardViewportTop;
    private int cardViewportBottom;

    private int maximumScrollOffset;
    private int scrollOffset;
    private Module bindingModule;
    private boolean bindingError;

    public ClickGuiScreen() {
        super(Text.literal("LacmiClient"));
    }

    @Override
    public void render(
            DrawContext context,
            int mouseX,
            int mouseY,
            float delta
    ) {
        context.fill(0, 0, width, height, 0xB80A0D16);

        panelWidth = Math.min(
                PANEL_WIDTH,
                Math.max(320, width - 28)
        );

        panelHeight = Math.min(
                PANEL_HEIGHT,
                Math.max(250, height - 28)
        );

        panelX = (width - panelWidth) / 2;
        panelY = (height - panelHeight) / 2;

        drawPanel(context);
        drawHeader(context);
        drawSidebar(context);
        drawModuleList(context, mouseX, mouseY);

        if (bindingModule != null) {
            LacmiRender2D.roundedBox(
                    context,
                    panelX + 18,
                    panelY + panelHeight - 66,
                    panelWidth - 36,
                    28,
                    bindingError ? 0xF04A2D36 : 0xF02D3D5A
            );
            LacmiRender2D.text(
                    context,
                    textRenderer,
                    bindingError
                            ? "KEY UNAVAILABLE — TRY ANOTHER  •  BACKSPACE CLEARS  •  ESC CANCELS"
                            : "PRESS A KEY FOR " + bindingModule.getName() + "  •  BACKSPACE CLEAR  •  ESC CANCEL",
                    panelX + 30,
                    panelY + panelHeight - 56,
                    0xFFFFFFFF
            );
        }
    }

    private void drawPanel(DrawContext context) {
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

        WinterThemeRenderer.drawGuiHeader(
                context,
                panelX + 3,
                panelY + 53,
                panelWidth - 6
        );
    }

    private void drawHeader(DrawContext context) {
        LacmiRender2D.text(
                context,
                textRenderer,
                "LACMI",
                panelX + 22,
                panelY + 17,
                0xFFFFFFFF
        );

        LacmiRender2D.text(
                context,
                textRenderer,
                "CLIENT  /  1.21.4",
                panelX + 77,
                panelY + 18,
                0xFF9AA8C5
        );

        LacmiRender2D.text(
                context,
                textRenderer,
                "RIGHT SHIFT  •  CLOSE",
                panelX + panelWidth - 174,
                panelY + 20,
                0xFF77839D
        );
    }

    private void drawSidebar(DrawContext context) {
        context.fill(
                panelX + SIDEBAR_WIDTH,
                panelY + 54,
                panelX + SIDEBAR_WIDTH + 1,
                panelY + panelHeight - 16,
                0xFF2A3348
        );

        int tabY = panelY + 68;

        for (ModuleCategory category : ModuleCategory.values()) {
            int y = tabY + category.ordinal() * 34;
            boolean selected = category == selectedCategory;

            if (selected) {
                LacmiRender2D.roundedBox(
                        context,
                        panelX + 12,
                        y - 5,
                        SIDEBAR_WIDTH - 24,
                        28,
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
            int mouseX,
            int mouseY
    ) {
        List<Module> modules = ModuleManager.getModules(selectedCategory);

        contentX = panelX + SIDEBAR_WIDTH + 22;
        contentY = panelY + 76;
        contentWidth = panelWidth - SIDEBAR_WIDTH - 42;

        cardColumns = contentWidth >= 280 ? 2 : 1;

        cardWidth = Math.max(
                110,
                (contentWidth - ((cardColumns - 1) * CARD_GAP)) / cardColumns
        );

        cardViewportTop = panelY + CONTENT_TOP_OFFSET;
        cardViewportBottom = panelY + panelHeight - CONTENT_BOTTOM_MARGIN;

        int viewportHeight = Math.max(
                1,
                cardViewportBottom - cardViewportTop
        );

        int rowCount = modules.isEmpty()
                ? 0
                : (modules.size() + cardColumns - 1) / cardColumns;

        int completeContentHeight = rowCount == 0
                ? 0
                : ((rowCount - 1) * CARD_SPACING) + CARD_HEIGHT;

        maximumScrollOffset = Math.max(
                0,
                completeContentHeight - viewportHeight
        );

        scrollOffset = clamp(
                scrollOffset,
                0,
                maximumScrollOffset
        );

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

        context.enableScissor(
                contentX,
                cardViewportTop,
                panelX + panelWidth - 14,
                cardViewportBottom
        );

        for (int index = 0; index < modules.size(); index++) {
            drawModuleCard(
                    context,
                    modules.get(index),
                    index,
                    mouseX,
                    mouseY
            );
        }

        context.disableScissor();

        drawScrollbar(context, completeContentHeight, viewportHeight);

        String footer = maximumScrollOffset > 0
                ? "Scroll modules • LMB toggle • RMB settings • MMB bind"
                : "LMB toggle • RMB settings • MMB bind";

        LacmiRender2D.text(
                context,
                textRenderer,
                footer,
                contentX,
                panelY + panelHeight - 28,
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
        int column = index % cardColumns;
        int row = index / cardColumns;

        int x = contentX + column * (cardWidth + CARD_GAP);
        int y = cardViewportTop + row * CARD_SPACING - scrollOffset;

        boolean hovered = mouseX >= x
                && mouseX <= x + cardWidth
                && mouseY >= y
                && mouseY <= y + CARD_HEIGHT;

        int background = hovered
                ? 0xFF29364D
                : 0xFF202A3D;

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
        String bindLabel = ModuleKeybindManager.getBindLabel(module);
        if (!bindLabel.equals("NONE")) {
            state += " [" + bindLabel + "]";
        }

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
            description = textRenderer.trimToWidth(
                    description,
                    cardWidth - 30
            ) + "...";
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

            String settingText = setting.getName()
                    + ": "
                    + setting.getDisplayValue();

            if (textRenderer.getWidth(settingText) > cardWidth - 48) {
                settingText = textRenderer.trimToWidth(
                        settingText,
                        cardWidth - 54
                ) + "...";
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

    private void drawScrollbar(
            DrawContext context,
            int completeContentHeight,
            int viewportHeight
    ) {
        if (maximumScrollOffset <= 0 || completeContentHeight <= 0) {
            return;
        }

        int trackX = panelX + panelWidth - 9;
        int trackWidth = 3;

        context.fill(
                trackX,
                cardViewportTop,
                trackX + trackWidth,
                cardViewportBottom,
                0xFF303A50
        );

        int thumbHeight = Math.max(
                24,
                (int) ((double) viewportHeight * viewportHeight / completeContentHeight)
        );

        thumbHeight = Math.min(thumbHeight, viewportHeight);

        int availableThumbTravel = viewportHeight - thumbHeight;

        int thumbOffset = (int) (
                (double) scrollOffset
                        / maximumScrollOffset
                        * availableThumbTravel
        );

        int thumbTop = cardViewportTop + thumbOffset;

        context.fill(
                trackX,
                thumbTop,
                trackX + trackWidth,
                thumbTop + thumbHeight,
                0xFF8EA2FF
        );
    }

    @Override
    public boolean mouseClicked(
            double mouseX,
            double mouseY,
            int button
    ) {
        if (button != 0 && button != 1 && button != 2) {
            return super.mouseClicked(mouseX, mouseY, button);
        }

        int tabY = panelY + 68;

        for (ModuleCategory category : ModuleCategory.values()) {
            int y = tabY + category.ordinal() * 34;

            if (mouseX >= panelX + 10
                    && mouseX <= panelX + SIDEBAR_WIDTH - 10
                    && mouseY >= y - 5
                    && mouseY <= y + 23) {
                selectedCategory = category;
                scrollOffset = 0;
                return true;
            }
        }

        if (mouseX < contentX
                || mouseX > panelX + panelWidth - 14
                || mouseY < cardViewportTop
                || mouseY > cardViewportBottom) {
            return super.mouseClicked(mouseX, mouseY, button);
        }

        List<Module> modules = ModuleManager.getModules(selectedCategory);

        for (int index = 0; index < modules.size(); index++) {
            int column = index % cardColumns;
            int row = index / cardColumns;

            int x = contentX + column * (cardWidth + CARD_GAP);
            int y = cardViewportTop + row * CARD_SPACING - scrollOffset;

            boolean insideCard = mouseX >= x
                    && mouseX <= x + cardWidth
                    && mouseY >= y
                    && mouseY <= y + CARD_HEIGHT;

            if (!insideCard) {
                continue;
            }

            Module module = modules.get(index);

            if (button == 1) {
                if ("macros".equals(module.getId())) {
                    client.setScreen(new MacroSettingsScreen(this));
                } else {
                    client.setScreen(new ModuleSettingsScreen(module, this));
                }
                return true;
            }

            if (button == 2) {
                if (module.isImplemented()) {
                    bindingModule = module;
                    bindingError = false;
                }
                return true;
            }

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
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (bindingModule != null) {
            if (keyCode == org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE) {
                bindingModule = null;
                bindingError = false;
                return true;
            }

            if (keyCode == org.lwjgl.glfw.GLFW.GLFW_KEY_BACKSPACE) {
                ModuleKeybindManager.clearBind(bindingModule);
                bindingModule = null;
                bindingError = false;
                return true;
            }

            if (ModuleKeybindManager.setBind(bindingModule, keyCode)) {
                bindingModule = null;
                bindingError = false;
            } else {
                bindingError = true;
            }
            return true;
        }

        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean mouseScrolled(
            double mouseX,
            double mouseY,
            double horizontalAmount,
            double verticalAmount
    ) {
        boolean insideModuleArea = mouseX >= contentX
                && mouseX <= panelX + panelWidth - 14
                && mouseY >= cardViewportTop
                && mouseY <= cardViewportBottom;

        if (insideModuleArea && maximumScrollOffset > 0) {
            int scrollDelta = (int) Math.round(verticalAmount * SCROLL_STEP);

            scrollOffset = clamp(
                    scrollOffset - scrollDelta,
                    0,
                    maximumScrollOffset
            );

            return true;
        }

        return super.mouseScrolled(
                mouseX,
                mouseY,
                horizontalAmount,
                verticalAmount
        );
    }

    private static int clamp(
            int value,
            int minimum,
            int maximum
    ) {
        return Math.max(minimum, Math.min(maximum, value));
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
