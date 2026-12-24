package dev.titum.tfo.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class TfoConfigScreen extends Screen {
    private static final int PANEL_WIDTH = 350;
    private static final int PANEL_HEIGHT = 438;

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

        graphics.text(font, "DIAGNOSTICS", left + 14, top + 54, 0xFF55B7FF, true);
        String toggle = "Diagnostics: " + (TfoConfig.diagnosticsEnabled() ? "ON" : "OFF");
        int toggleColor = TfoConfig.diagnosticsEnabled() ? 0xFF8FE3A0 : 0xFFFFC078;
        graphics.fill(left + 12, top + 70, left + PANEL_WIDTH - 12, top + 94, 0xFF293342);
        graphics.text(font, toggle, left + 20, top + 78, toggleColor, true);
        graphics.text(font, "Tap this row to toggle and save.", left + 14, top + 101, 0xFF9AA7B7, false);

        if (TfoConfig.diagnosticsEnabled()) {
            graphics.text(font, String.format("Client tick: last %.2f ms | avg %.2f ms",
                    TfoDiagnostics.lastTickMillis(), TfoDiagnostics.averageTickMillis()),
                    left + 14, top + 119, 0xFFFFFFFF, false);
            graphics.text(font, String.format("Client max: %.2f ms | samples: %d",
                    TfoDiagnostics.maxTickMillis(), TfoDiagnostics.sampleCount()),
                    left + 14, top + 133, 0xFFFFFFFF, false);
        } else {
            graphics.text(font, "Enable diagnostics to collect metrics.", left + 14, top + 122,
                    0xFFFFC078, false);
        }

        graphics.text(font, "INTEGRATED SERVER", left + 14, top + 158, 0xFF55B7FF, true);
        if (TfoConfig.diagnosticsEnabled() && TfoDiagnostics.serverSampleCount() > 0) {
            graphics.text(font, String.format("Server tick: last %.2f ms | avg %.2f ms",
                    TfoDiagnostics.lastServerTickMillis(), TfoDiagnostics.averageServerTickMillis()),
                    left + 14, top + 178, 0xFFFFFFFF, false);
            graphics.text(font, String.format("Server max: %.2f ms | samples: %d",
                    TfoDiagnostics.maxServerTickMillis(), TfoDiagnostics.serverSampleCount()),
                    left + 14, top + 192, 0xFFFFFFFF, false);
        } else {
            graphics.text(font, TfoConfig.diagnosticsEnabled()
                            ? "Waiting for integrated-server ticks..."
                            : "Disabled",
                    left + 14, top + 180, 0xFF9AA7B7, false);
        }

        graphics.text(font, "SODIUM CHUNK BUILDER", left + 14, top + 220, 0xFF55B7FF, true);
        if (TfoConfig.diagnosticsEnabled()) {
            graphics.text(font, TfoDiagnostics.sodiumBuilderSummary(),
                    left + 14, top + 239, 0xFFFFFFFF, false);
            graphics.text(font, TfoDiagnostics.sodiumTasksSummary(),
                    left + 14, top + 253, 0xFFFFFFFF, false);
            graphics.text(font, TfoDiagnostics.sodiumStatus(),
                    left + 14, top + 267, 0xFF9AA7B7, false);
        } else {
            graphics.text(font, "Disabled", left + 14, top + 241, 0xFF9AA7B7, false);
        }

        graphics.text(font, "DETAILED PHASE TIMINGS (AVG / MAX)", left + 14, top + 292,
                0xFF55B7FF, true);
        if (TfoConfig.diagnosticsEnabled()) {
            graphics.text(font, TfoDiagnostics.worldgenTerrainSummary(), left + 14, top + 312,
                    0xFFFFFFFF, false);
            graphics.text(font, TfoDiagnostics.sodiumPrepareSummary(), left + 14, top + 328,
                    0xFFFFFFFF, false);
            graphics.text(font, TfoDiagnostics.sodiumSliceCopySummary(), left + 14, top + 344,
                    0xFFFFFFFF, false);
            graphics.text(font, TfoDiagnostics.sodiumMeshSummary(), left + 14, top + 360,
                    0xFFFFFFFF, false);
            graphics.text(font, TfoDiagnostics.sodiumResultProcessingSummary(), left + 14, top + 376,
                    0xFFFFFFFF, false);
        } else {
            graphics.text(font, "Disabled", left + 14, top + 314, 0xFF9AA7B7, false);
        }

        graphics.fill(left + 12, top + 398, left + PANEL_WIDTH - 12, top + 422, 0xFF293D50);
        graphics.fill(left + 12, top + 398, left + 14, top + 422, 0xFF55B7FF);
        graphics.text(font, "COPY ALL DIAGNOSTIC DATA", left + 22, top + 406, 0xFFFFFFFF, true);

        graphics.text(font, "ESC — close", left + PANEL_WIDTH - 82, top + PANEL_HEIGHT - 12,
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
                    && y >= top + 70 && y <= top + 94) {
                TfoConfig.setDiagnosticsEnabled(!TfoConfig.diagnosticsEnabled());
                if (!TfoConfig.diagnosticsEnabled()) {
                    TfoDiagnostics.reset();
                }
                return true;
            }

            if (x >= left + 12 && x <= left + PANEL_WIDTH - 12
                    && y >= top + 398 && y <= top + 422) {
                Minecraft.getInstance().keyboardHandler.setClipboard(TfoDiagnostics.createClipboardReport());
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
