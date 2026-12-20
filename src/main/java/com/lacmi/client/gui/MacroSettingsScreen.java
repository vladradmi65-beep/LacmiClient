package com.lacmi.client.gui;

import com.lacmi.client.config.KeyCodeUtil;
import com.lacmi.client.feature.misc.MacroManager;
import com.lacmi.client.render.LacmiRender2D;
import net.minecraft.client.gui.DrawContext;
import net.minecraft.client.gui.screen.Screen;
import net.minecraft.client.gui.widget.ButtonWidget;
import net.minecraft.client.gui.widget.TextFieldWidget;
import net.minecraft.text.Text;
import org.lwjgl.glfw.GLFW;

import java.util.List;
import java.util.Map;

/** GUI for creating and removing one-shot keyboard macros. */
public final class MacroSettingsScreen extends Screen {
    private final Screen parent;
    private TextFieldWidget keyField;
    private TextFieldWidget actionField;
    private int panelX;
    private int panelY;
    private int panelWidth;
    private int panelHeight;
    private int visibleMacroRows = 6;
    private int macroScrollOffset;
    private int maxMacroScroll;
    private String status = "A slash at the start sends a server command.";
    private int statusColor = 0xFF9AA7BF;

    public MacroSettingsScreen(Screen parent) {
        super(Text.literal("Lacmi Macros"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        panelWidth = Math.min(600, width - 32);
        panelHeight = Math.min(420, height - 32);
        panelX = (width - panelWidth) / 2;
        panelY = (height - panelHeight) / 2;

        keyField = addDrawableChild(new TextFieldWidget(
                textRenderer, panelX + 22, panelY + 84, 112, 20, Text.literal("Key")
        ));
        keyField.setMaxLength(12);
        keyField.setPlaceholder(Text.literal("F6"));

        actionField = addDrawableChild(new TextFieldWidget(
                textRenderer, panelX + 146, panelY + 84, panelWidth - 170, 20, Text.literal("Action")
        ));
        actionField.setMaxLength(256);
        actionField.setPlaceholder(Text.literal("/spawn or Hello!"));

        addDrawableChild(ButtonWidget.builder(Text.literal("SAVE MACRO"), button -> saveMacro())
                .dimensions(panelX + 22, panelY + 112, 126, 20)
                .build());
        addDrawableChild(ButtonWidget.builder(Text.literal("BACK"), button -> client.setScreen(parent))
                .dimensions(panelX + panelWidth - 106, panelY + 14, 84, 20)
                .build());
    }

    private void saveMacro() {
        int keyCode = KeyCodeUtil.parse(keyField.getText());
        if (keyCode < 0 || !MacroManager.setMacro(keyCode, actionField.getText())) {
            status = "Invalid key/action or key is already assigned to a module.";
            statusColor = 0xFFFF8C8C;
            return;
        }

        status = "Macro saved for " + KeyCodeUtil.display(keyCode) + ".";
        statusColor = 0xFF8FDEAC;
        actionField.setText("");
    }

    @Override
    public void render(DrawContext context, int mouseX, int mouseY, float delta) {
        context.fill(0, 0, width, height, 0xB80A0D16);
        LacmiRender2D.roundedBox(context, panelX, panelY, panelWidth, panelHeight, 0xF0141928);
        LacmiRender2D.roundedBox(context, panelX + 1, panelY + 1, panelWidth - 2, 48, 0xFF1B2336);
        LacmiRender2D.text(context, textRenderer, "MACROS", panelX + 20, panelY + 17, 0xFFFFFFFF);
        LacmiRender2D.text(context, textRenderer, "KEY", panelX + 22, panelY + 68, 0xFFB9C2D8);
        LacmiRender2D.text(context, textRenderer, "ACTION  (COMMAND OR CHAT TEXT)", panelX + 146, panelY + 68, 0xFFB9C2D8);
        LacmiRender2D.text(context, textRenderer, status, panelX + 22, panelY + 140, statusColor);

        LacmiRender2D.text(context, textRenderer, "SAVED MACROS", panelX + 22, panelY + 174, 0xFF8EA2FF);
        List<Map.Entry<Integer, String>> entries = MacroManager.getMacros().entrySet().stream()
                .sorted(Map.Entry.comparingByKey())
                .toList();
        visibleMacroRows = Math.max(1, Math.min(6, (panelHeight - 230) / 27));
        maxMacroScroll = Math.max(0, entries.size() - visibleMacroRows);
        macroScrollOffset = Math.max(0, Math.min(macroScrollOffset, maxMacroScroll));

        int visibleCount = 0;
        for (int index = macroScrollOffset;
             index < Math.min(entries.size(), macroScrollOffset + visibleMacroRows);
             index++) {
            Map.Entry<Integer, String> entry = entries.get(index);
            int row = index - macroScrollOffset;
            int y = panelY + 196 + row * 27;
            boolean hovered = mouseX >= panelX + 18 && mouseX <= panelX + panelWidth - 18
                    && mouseY >= y && mouseY <= y + 23;
            LacmiRender2D.roundedBox(
                    context,
                    panelX + 18,
                    y,
                    panelWidth - 36,
                    23,
                    hovered ? 0xFF29364D : 0xFF202A3D
            );
            String value = KeyCodeUtil.display(entry.getKey()) + "  ->  " + entry.getValue();
            if (textRenderer.getWidth(value) > panelWidth - 200) {
                value = textRenderer.trimToWidth(value, panelWidth - 210) + "...";
            }
            LacmiRender2D.text(context, textRenderer, value, panelX + 28, y + 7, 0xFFE8ECF7);
            LacmiRender2D.text(context, textRenderer, "RMB REMOVE", panelX + panelWidth - 106, y + 7, 0xFF9AA7BF);
            visibleCount++;
        }

        if (entries.isEmpty()) {
            LacmiRender2D.text(context, textRenderer, "No macros saved yet.", panelX + 22, panelY + 202, 0xFF9AA7BF);
        }

        if (maxMacroScroll > 0) {
            LacmiRender2D.text(
                    context,
                    textRenderer,
                    "Scroll to view all macros (" + (macroScrollOffset + 1) + "-"
                            + Math.min(entries.size(), macroScrollOffset + visibleMacroRows)
                            + " of " + entries.size() + ")",
                    panelX + 22,
                    panelY + 196 + visibleMacroRows * 27 + 4,
                    0xFF77839D
            );
        }
        LacmiRender2D.text(
                context,
                textRenderer,
                "Enable the Macros module. Each press sends once; holding the key does not repeat.",
                panelX + 22,
                panelY + panelHeight - 24,
                0xFF77839D
        );
        super.render(context, mouseX, mouseY, delta);
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (button == 1
                && mouseY >= panelY + 196
                && mouseY < panelY + 196 + visibleMacroRows * 27
                && mouseX >= panelX + 18
                && mouseX <= panelX + panelWidth - 18) {
            int row = (int) ((mouseY - (panelY + 196)) / 27.0D);
            int index = macroScrollOffset + row;
            List<Map.Entry<Integer, String>> entries = MacroManager.getMacros().entrySet().stream()
                    .sorted(Map.Entry.comparingByKey())
                    .toList();
            if (index >= 0 && index < entries.size()) {
                MacroManager.removeMacro(entries.get(index).getKey());
                status = "Macro removed.";
                statusColor = 0xFF8FDEAC;
                return true;
            }
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double horizontalAmount, double verticalAmount) {
        if (mouseX >= panelX + 18 && mouseX <= panelX + panelWidth - 18
                && mouseY >= panelY + 196
                && mouseY < panelY + 196 + visibleMacroRows * 27
                && maxMacroScroll > 0) {
            macroScrollOffset = Math.max(
                    0,
                    Math.min(maxMacroScroll, macroScrollOffset - (int) Math.signum(verticalAmount))
            );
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
