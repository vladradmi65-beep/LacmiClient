package com.lacmi.client.gui;

import com.lacmi.client.core.Module;
import com.lacmi.client.core.ModuleKeybindManager;
import com.lacmi.client.render.LacmiRender2D;
import com.lacmi.client.setting.ModuleSetting;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.text.Text;

import java.util.List;

/** Detailed settings page opened by right-clicking a module card. */
public final class ModuleSettingsScreen extends Screen {
    private final Module module;
    private final Screen parent;
    private int panelX;
    private int panelY;
    private int panelWidth;
    private int panelHeight;
    private int listTop;

    public ModuleSettingsScreen(Module module, Screen parent) {
        super(Text.literal(module.getName() + " settings"));
        this.module = module;
        this.parent = parent;
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0xB80A0D16);

        panelWidth = Math.min(540, width - 32);
        panelHeight = Math.min(340, height - 32);
        panelX = (width - panelWidth) / 2;
        panelY = (height - panelHeight) / 2;
        listTop = panelY + 112;

        LacmiRender2D.roundedBox(context, panelX, panelY, panelWidth, panelHeight, 0xF0141928);
        LacmiRender2D.roundedBox(context, panelX + 1, panelY + 1, panelWidth - 2, 48, 0xFF1B2336);
        LacmiRender2D.text(context, textRenderer, module.getName(), panelX + 20, panelY + 16, 0xFFFFFFFF);
        LacmiRender2D.text(context, textRenderer, "ESC  •  BACK", panelX + panelWidth - 104, panelY + 17, 0xFF9AA8C5);

        String state = module.isImplemented()
                ? (module.isEnabled() ? "ENABLED" : "DISABLED")
                : "NOT IMPLEMENTED";
        LacmiRender2D.text(context, textRenderer, state, panelX + 20, panelY + 62, 0xFF8EA2FF);

        String binding = "BIND: " + ModuleKeybindManager.getBindLabel(module);
        LacmiRender2D.text(context, textRenderer, binding, panelX + 20, panelY + 81, 0xFFB9C2D8);
        LacmiRender2D.text(context, textRenderer, module.getDescription(), panelX + 20, panelY + 96, 0xFF8795AF);

        List<ModuleSetting> settings = module.getSettings();
        if (settings.isEmpty()) {
            LacmiRender2D.text(context, textRenderer, "No additional settings for this function.", panelX + 20, listTop, 0xFF9AA7BF);
        } else {
            int rowHeight = 34;
            int visible = Math.min(settings.size(), Math.max(1, (panelY + panelHeight - 24 - listTop) / rowHeight));
            for (int index = 0; index < visible; index++) {
                ModuleSetting setting = settings.get(index);
                int y = listTop + index * rowHeight;
                boolean hovered = mouseX >= panelX + 16 && mouseX <= panelX + panelWidth - 16
                        && mouseY >= y && mouseY <= y + 28;

                LacmiRender2D.roundedBox(
                        context,
                        panelX + 16,
                        y,
                        panelWidth - 32,
                        28,
                        hovered ? 0xFF29364D : 0xFF202A3D
                );

                LacmiRender2D.text(context, textRenderer, setting.getName(), panelX + 28, y + 5, 0xFFF0F3FA);
                String value = setting.getDisplayValue();
                int valueWidth = textRenderer.getWidth(value);
                LacmiRender2D.text(context, textRenderer, value, panelX + panelWidth - valueWidth - 30, y + 5, 0xFF8EA2FF);
                LacmiRender2D.text(context, textRenderer, "‹  ›", panelX + panelWidth - 70, y + 17, 0xFFB8C5E0);
            }
        }

        LacmiRender2D.text(
                context,
                textRenderer,
                "Left click: next value  •  Right click: previous value",
                panelX + 20,
                panelY + panelHeight - 20,
                0xFF77839D
        );
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button != 0 && button != 1) return super.mouseClicked(mouseX, mouseY, button);

        List<ModuleSetting> settings = module.getSettings();
        int rowHeight = 34;
        int listBottom = panelY + panelHeight - 24;
        int visible = Math.min(settings.size(), Math.max(0, (listBottom - listTop) / rowHeight));

        for (int index = 0; index < visible; index++) {
            int y = listTop + index * rowHeight;
            if (mouseX < panelX + 16 || mouseX > panelX + panelWidth - 16
                    || mouseY < y || mouseY > y + 28) {
                continue;
            }

            settings.get(index).adjust(button == 1 ? -1 : 1);
            return true;
        }

        if (mouseX >= panelX + panelWidth - 128 && mouseY >= panelY && mouseY <= panelY + 48) {
            client.setScreen(parent);
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (keyCode == org.lwjgl.glfw.GLFW.GLFW_KEY_ESCAPE) {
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
