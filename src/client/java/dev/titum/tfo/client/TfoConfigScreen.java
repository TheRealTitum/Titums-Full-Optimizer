package dev.titum.tfo.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class TfoConfigScreen extends Screen {
    private static final int PANEL_WIDTH = 300;
    private static final int PANEL_HEIGHT = 190;

    public TfoConfigScreen() {
        super(Component.literal("Titum's Full Optimizer"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float deltaTicks) {
        // Keep the game visible behind the compact settings panel.
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float deltaTicks) {
        int left = (width - PANEL_WIDTH) / 2;
        int top = (height - PANEL_HEIGHT) / 2;

        graphics.fill(0, 0, width, height, 0x66000000);
        graphics.fill(left, top, left + PANEL_WIDTH, top + PANEL_HEIGHT, 0xF0181C25);
        graphics.fill(left, top, left + PANEL_WIDTH, top + 2, 0xFF55B7FF);

        var font = Minecraft.getInstance().font;
        graphics.text(font, "TITUM'S FULL OPTIMIZER", left + 14, top + 14, 0xFFFFFFFF, true);
        graphics.text(font, "Minecraft 26.3 · Fabric", left + 14, top + 30, 0xFF9AA7B7, true);

        graphics.text(font, "DIAGNOSTICS", left + 14, top + 58, 0xFF55B7FF, true);
        String toggle = "Client tick timing: " + (TfoConfig.diagnosticsEnabled() ? "ON" : "OFF");
        int toggleColor = TfoConfig.diagnosticsEnabled() ? 0xFF8FE3A0 : 0xFFFFC078;
        graphics.fill(left + 12, top + 76, left + PANEL_WIDTH - 12, top + 100, 0xFF293342);
        graphics.text(font, toggle, left + 20, top + 84, toggleColor, true);
        graphics.text(font, "Tap this row to toggle and save.", left + 14, top + 108, 0xFF9AA7B7, false);

        if (TfoConfig.diagnosticsEnabled()) {
            graphics.text(font, String.format("Last: %.2f ms", TfoDiagnostics.lastTickMillis()),
                    left + 14, top + 128, 0xFFFFFFFF, false);
            graphics.text(font, String.format("Average: %.2f ms", TfoDiagnostics.averageTickMillis()),
                    left + 14, top + 142, 0xFFFFFFFF, false);
            graphics.text(font, String.format("Maximum: %.2f ms · Samples: %d",
                    TfoDiagnostics.maxTickMillis(), TfoDiagnostics.sampleCount()),
                    left + 14, top + 156, 0xFFFFFFFF, false);
        } else {
            graphics.text(font, "Optimization modules: not implemented yet.",
                    left + 14, top + 138, 0xFFFFC078, false);
        }

        graphics.text(font, "ESC — close", left + PANEL_WIDTH - 82, top + PANEL_HEIGHT - 18,
                0xFF9AA7B7, false);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            int left = (width - PANEL_WIDTH) / 2;
            int top = (height - PANEL_HEIGHT) / 2;
            double x = event.x();
            double y = event.y();

            if (x >= left + 12 && x <= left + PANEL_WIDTH - 12
                    && y >= top + 76 && y <= top + 100) {
                TfoConfig.setDiagnosticsEnabled(!TfoConfig.diagnosticsEnabled());
                if (!TfoConfig.diagnosticsEnabled()) {
                    TfoDiagnostics.reset();
                }
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        return super.keyPressed(event);
    }
}
