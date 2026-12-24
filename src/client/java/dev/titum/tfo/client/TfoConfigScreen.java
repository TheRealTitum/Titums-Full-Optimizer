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
    private static final int PREFERRED_PANEL_HEIGHT = 438;
    private static final int CONTENT_TOP = 70;
    private static final int CONTENT_BOTTOM = 392;
    private static final int FOOTER_HEIGHT = 34;

    private double scrollOffset;
    private boolean draggingContent;

    public TfoConfigScreen() {
        super(Component.literal("Titum's Full Optimizer"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float deltaTicks) {
        // Keep the game visible behind the settings panel.
    }

    private int panelHeight() {
        return Math.min(PREFERRED_PANEL_HEIGHT, Math.max(220, height - 24));
    }

    private int maxScroll() {
        int visibleBottom = panelHeight() - FOOTER_HEIGHT - 12;
        return Math.max(0, CONTENT_BOTTOM - visibleBottom);
    }

    private int contentY(int top, int originalY) {
        return top + originalY - (int) scrollOffset;
    }

    private void drawContentText(GuiGraphicsExtractor graphics, net.minecraft.client.gui.Font font,
                                 int left, int top, String value, int originalY, int color, boolean shadow) {
        int y = contentY(top, originalY);
        int clipTop = top + 62;
        int clipBottom = top + panelHeight() - FOOTER_HEIGHT - 8;
        if (y + 10 >= clipTop && y <= clipBottom) {
            graphics.text(font, value, left, y, color, shadow);
        }
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float deltaTicks) {
        int panelHeight = panelHeight();
        int left = (width - PANEL_WIDTH) / 2;
        int top = (height - panelHeight) / 2;
        int footerTop = top + panelHeight - FOOTER_HEIGHT - 8;

        graphics.fill(0, 0, width, height, 0x66000000);
        graphics.fill(left, top, left + PANEL_WIDTH, top + panelHeight, 0xF0181C25);
        graphics.fill(left, top, left + PANEL_WIDTH, top + 2, 0xFF55B7FF);

        var font = Minecraft.getInstance().font;
        graphics.text(font, "TITUM'S FULL OPTIMIZER", left + 14, top + 14, 0xFFFFFFFF, true);
        graphics.text(font, "Minecraft 26.3 · Fabric", left + 14, top + 30, 0xFF9AA7B7, true);

        drawContentText(graphics, font, left + 14, top, "DIAGNOSTICS", 54, 0xFF55B7FF, true);
        int toggleTop = contentY(top, 70);
        if (toggleTop + 24 >= top + 62 && toggleTop <= footerTop) {
            graphics.fill(left + 12, toggleTop, left + PANEL_WIDTH - 12, toggleTop + 24, 0xFF293342);
            String toggle = "Diagnostics: " + (TfoConfig.diagnosticsEnabled() ? "ON" : "OFF");
            int toggleColor = TfoConfig.diagnosticsEnabled() ? 0xFF8FE3A0 : 0xFFFFC078;
            graphics.text(font, toggle, left + 20, toggleTop + 8, toggleColor, true);
        }
        drawContentText(graphics, font, left + 14, top, "Tap this row to toggle and save.", 101, 0xFF9AA7B7, false);

        if (TfoConfig.diagnosticsEnabled()) {
            drawContentText(graphics, font, left + 14, top,
                    String.format("Client tick: last %.2f ms | avg %.2f ms",
                            TfoDiagnostics.lastTickMillis(), TfoDiagnostics.averageTickMillis()),
                    119, 0xFFFFFFFF, false);
            drawContentText(graphics, font, left + 14, top,
                    String.format("Client max: %.2f ms | samples: %d",
                            TfoDiagnostics.maxTickMillis(), TfoDiagnostics.sampleCount()),
                    133, 0xFFFFFFFF, false);
        } else {
            drawContentText(graphics, font, left + 14, top,
                    "Enable diagnostics to collect metrics.", 122, 0xFFFFC078, false);
        }

        drawContentText(graphics, font, left + 14, top, "INTEGRATED SERVER", 158, 0xFF55B7FF, true);
        if (TfoConfig.diagnosticsEnabled() && TfoDiagnostics.serverSampleCount() > 0) {
            drawContentText(graphics, font, left + 14, top,
                    String.format("Server tick: last %.2f ms | avg %.2f ms",
                            TfoDiagnostics.lastServerTickMillis(), TfoDiagnostics.averageServerTickMillis()),
                    178, 0xFFFFFFFF, false);
            drawContentText(graphics, font, left + 14, top,
                    String.format("Server max: %.2f ms | samples: %d",
                            TfoDiagnostics.maxServerTickMillis(), TfoDiagnostics.serverSampleCount()),
                    192, 0xFFFFFFFF, false);
        } else {
            drawContentText(graphics, font, left + 14, top,
                    TfoConfig.diagnosticsEnabled() ? "Waiting for integrated-server ticks..." : "Disabled",
                    180, 0xFF9AA7B7, false);
        }

        drawContentText(graphics, font, left + 14, top, "SODIUM CHUNK BUILDER", 220, 0xFF55B7FF, true);
        if (TfoConfig.diagnosticsEnabled()) {
            drawContentText(graphics, font, left + 14, top, TfoDiagnostics.sodiumBuilderSummary(),
                    239, 0xFFFFFFFF, false);
            drawContentText(graphics, font, left + 14, top, TfoDiagnostics.sodiumTasksSummary(),
                    253, 0xFFFFFFFF, false);
            drawContentText(graphics, font, left + 14, top, TfoDiagnostics.sodiumStatus(),
                    267, 0xFF9AA7B7, false);
        } else {
            drawContentText(graphics, font, left + 14, top, "Disabled", 241, 0xFF9AA7B7, false);
        }

        drawContentText(graphics, font, left + 14, top, "DETAILED PHASE TIMINGS (AVG / MAX)",
                292, 0xFF55B7FF, true);
        if (TfoConfig.diagnosticsEnabled()) {
            drawContentText(graphics, font, left + 14, top, TfoDiagnostics.worldgenTerrainSummary(),
                    312, 0xFFFFFFFF, false);
            drawContentText(graphics, font, left + 14, top, TfoDiagnostics.sodiumPrepareSummary(),
                    328, 0xFFFFFFFF, false);
            drawContentText(graphics, font, left + 14, top, TfoDiagnostics.sodiumSliceCopySummary(),
                    344, 0xFFFFFFFF, false);
            drawContentText(graphics, font, left + 14, top, TfoDiagnostics.sodiumMeshSummary(),
                    360, 0xFFFFFFFF, false);
            drawContentText(graphics, font, left + 14, top, TfoDiagnostics.sodiumResultProcessingSummary(),
                    376, 0xFFFFFFFF, false);
        } else {
            drawContentText(graphics, font, left + 14, top, "Disabled", 314, 0xFF9AA7B7, false);
        }

        // The copy action stays fixed and visible while the diagnostic content scrolls.
        graphics.fill(left + 12, footerTop, left + PANEL_WIDTH - 12, footerTop + 24, 0xFF293D50);
        graphics.fill(left + 12, footerTop, left + 14, footerTop + 24, 0xFF55B7FF);
        graphics.text(font, "COPY ALL DIAGNOSTIC DATA", left + 22, footerTop + 8, 0xFFFFFFFF, true);
        graphics.text(font, "ESC — close", left + PANEL_WIDTH - 82, top + panelHeight - 12,
                0xFF9AA7B7, false);

        if (maxScroll() > 0) {
            String hint = scrollOffset <= 0 ? "SCROLL FOR MORE ↓"
                    : scrollOffset >= maxScroll() ? "↑ TOP" : "↕ SCROLL";
            graphics.text(font, hint, left + PANEL_WIDTH - 100, top + 48, 0xFF9AA7B7, false);
        }
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        int left = (width - PANEL_WIDTH) / 2;
        int top = (height - panelHeight()) / 2;
        int footerTop = top + panelHeight() - FOOTER_HEIGHT - 8;
        if (mouseX >= left && mouseX <= left + PANEL_WIDTH
                && mouseY >= top + 58 && mouseY <= footerTop) {
            scrollOffset = Math.max(0, Math.min(maxScroll(), scrollOffset - scrollY * 24.0));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
        if (draggingContent && event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            // Move the content with the finger: dragging upward reveals lower entries.
            scrollOffset = Math.max(0, Math.min(maxScroll(), scrollOffset - deltaY));
            return true;
        }
        return super.mouseDragged(event, deltaX, deltaY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT && draggingContent) {
            draggingContent = false;
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
            int left = (width - PANEL_WIDTH) / 2;
            int top = (height - panelHeight()) / 2;
            int footerTop = top + panelHeight() - FOOTER_HEIGHT - 8;
            double x = event.x();
            double y = event.y();
            int toggleTop = contentY(top, 70);

            if (x >= left + 12 && x <= left + PANEL_WIDTH - 12
                    && y >= toggleTop && y <= toggleTop + 24
                    && y >= top + 62 && y <= footerTop) {
                TfoConfig.setDiagnosticsEnabled(!TfoConfig.diagnosticsEnabled());
                if (!TfoConfig.diagnosticsEnabled()) {
                    TfoDiagnostics.reset();
                }
                return true;
            }

            if (x >= left + 12 && x <= left + PANEL_WIDTH - 12
                    && y >= footerTop && y <= footerTop + 24) {
                Minecraft.getInstance().keyboardHandler.setClipboard(TfoDiagnostics.createClipboardReport());
                return true;
            }

            // Capture a finger/mouse drag only inside the scrollable content viewport.
            if (x >= left + 4 && x <= left + PANEL_WIDTH - 4
                    && y >= top + 58 && y <= footerTop) {
                draggingContent = true;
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
