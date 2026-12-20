package com.lacmi.client.gui;

import com.lacmi.client.core.Module;
import com.lacmi.client.core.ModuleKeybindManager;
import com.lacmi.client.render.LacmiRender2D;
import com.lacmi.client.setting.ModuleSetting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.List;

/** Detailed, scrollable settings page opened by right-clicking a module card. */
public final class ModuleSettingsScreen extends Screen {
    private static final int ROW_HEIGHT = 42;

    private final Module module;
    private final Screen parent;
    private int panelX;
    private int panelY;
    private int panelWidth;
    private int panelHeight;
    private int listTop;
    private int listBottom;
    private int scrollOffset;
    private int maxScroll;

    public ModuleSettingsScreen(Module module, Screen parent) {
        super(Text.literal(module.getName() + " settings"));
        this.module = module;
        this.parent = parent;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0xB80A0D16);
        panelWidth = Math.min(560, width - 32);
        panelHeight = Math.min(390, height - 32);
        panelX = (width - panelWidth) / 2;
        panelY = (height - panelHeight) / 2;
        listTop = panelY + 124;
        listBottom = panelY + panelHeight - 34;

        LacmiRender2D.roundedBox(context, panelX, panelY, panelWidth, panelHeight, 0xF0141928);
        LacmiRender2D.roundedBox(context, panelX + 1, panelY + 1, panelWidth - 2, 48, 0xFF1B2336);
        LacmiRender2D.text(context, textRenderer, module.getName(), panelX + 20, panelY + 16, 0xFFFFFFFF);
        LacmiRender2D.text(context, textRenderer, "ESC  •  BACK", panelX + panelWidth - 104, panelY + 17, 0xFF9AA8C5);

        String state = module.isImplemented()
                ? (module.isEnabled() ? "ENABLED" : "DISABLED")
                : "NOT IMPLEMENTED";
        LacmiRender2D.text(context, textRenderer, state, panelX + 20, panelY + 62, 0xFF8EA2FF);
        LacmiRender2D.text(
                context,
                textRenderer,
                "BIND: " + ModuleKeybindManager.getBindLabel(module) + "  •  MIDDLE CLICK CARD TO CHANGE",
                panelX + 20,
                panelY + 81,
                0xFFB9C2D8
        );
        String description = module.getDescription();
        if (textRenderer.getWidth(description) > panelWidth - 40) {
            description = textRenderer.trimToWidth(description, panelWidth - 50) + "...";
        }
        LacmiRender2D.text(context, textRenderer, description, panelX + 20, panelY + 99, 0xFF8795AF);

        List<ModuleSetting> settings = module.getSettings();
        int contentHeight = settings.size() * ROW_HEIGHT;
        maxScroll = Math.max(0, contentHeight - Math.max(1, listBottom - listTop));
        scrollOffset = Math.max(0, Math.min(scrollOffset, maxScroll));

        context.enableScissor(panelX + 12, listTop, panelX + panelWidth - 12, listBottom);
        if (settings.isEmpty()) {
            LacmiRender2D.text(context, textRenderer, "No adjustable settings for this function.", panelX + 20, listTop + 6, 0xFF9AA7BF);
        } else {
            for (int index = 0; index < settings.size(); index++) {
                ModuleSetting setting = settings.get(index);
                int y = listTop + index * ROW_HEIGHT - scrollOffset;
                if (y + ROW_HEIGHT < listTop || y > listBottom) continue;

                boolean hovered = mouseX >= panelX + 16 && mouseX <= panelX + panelWidth - 16
                        && mouseY >= y && mouseY <= y + ROW_HEIGHT - 5;
                LacmiRender2D.roundedBox(
                        context,
                        panelX + 16,
                        y,
                        panelWidth - 32,
                        ROW_HEIGHT - 6,
                        hovered ? 0xFF29364D : 0xFF202A3D
                );

                LacmiRender2D.text(context, textRenderer, setting.getName(), panelX + 28, y + 4, 0xFFF0F3FA);
                String value = setting.getDisplayValue();
                int valueWidth = textRenderer.getWidth(value);
                LacmiRender2D.text(context, textRenderer, value, panelX + panelWidth - valueWidth - 30, y + 4, 0xFF8EA2FF);

                String help = setting.getDescription();
                if (textRenderer.getWidth(help) > panelWidth - 58) {
                    help = textRenderer.trimToWidth(help, panelWidth - 68) + "...";
                }
                LacmiRender2D.text(context, textRenderer, help, panelX + 28, y + 20, 0xFF9AA7BF);
                LacmiRender2D.text(context, textRenderer, "‹  ›", panelX + panelWidth - 68, y + 20, 0xFFB8C5E0);
            }
        }
        context.disableScissor();

        if (maxScroll > 0) {
            int trackX = panelX + panelWidth - 7;
            context.fill(trackX, listTop, trackX + 2, listBottom, 0xFF303A50);
            int viewport = listBottom - listTop;
            int thumbHeight = Math.max(24, viewport * viewport / Math.max(viewport, contentHeight));
            int thumbY = listTop + (int) ((double) (viewport - thumbHeight) * scrollOffset / maxScroll);
            context.fill(trackX, thumbY, trackX + 2, thumbY + thumbHeight, 0xFF8EA2FF);
        }

        LacmiRender2D.text(
                context,
                textRenderer,
                maxScroll > 0
                        ? "Scroll to view all settings  •  Left click next  •  Right click previous"
                        : "Left click next value  •  Right click previous value",
                panelX + 20,
                panelY + panelHeight - 20,
                0xFF77839D
        );
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0 && button != 1) return super.mouseClicked(mouseX, mouseY, button);

        if (mouseX >= panelX + panelWidth - 128
                && mouseY >= panelY
                && mouseY <= panelY + 48) {
            client.setScreen(parent);
            return true;
        }

        if (mouseY >= listTop && mouseY <= listBottom
                && mouseX >= panelX + 12 && mouseX <= panelX + panelWidth - 12) {
            List<ModuleSetting> settings = module.getSettings();
            int index = (int) ((mouseY - listTop + scrollOffset) / ROW_HEIGHT);
            if (index >= 0 && index < settings.size()) {
                settings.get(index).adjust(button == 1 ? -1 : 1);
                return true;
            }
        }

        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (mouseX >= panelX + 12 && mouseX <= panelX + panelWidth - 12
                && mouseY >= listTop && mouseY <= listBottom && maxScroll > 0) {
            scrollOffset = Math.max(0, Math.min(maxScroll, scrollOffset - (int) Math.round(verticalAmount * 36.0D)));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, horizontalAmount, verticalAmount);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == GLFW.GLFW_KEY_ESCAPE) {
            client.setScreen(parent);
            return true;
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }

    @Override
    public boolean shouldPause() {
        return false;
    }
}
