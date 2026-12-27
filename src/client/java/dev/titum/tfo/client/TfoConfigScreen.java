package dev.titum.tfo.client;

import com.mojang.blaze3d.platform.InputConstants;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;

public final class TfoConfigScreen extends Screen {
    private static final int SIDEBAR_WIDTH = 112;
    private static final int PREFERRED_PANEL_HEIGHT = 430;
    private static final int FOOTER_HEIGHT = 36;
    private static final int DIAGNOSTICS_CONTENT_HEIGHT = 620;

    private static final int GOLD = 0xFFE0B45B;
    private static final int GOLD_BRIGHT = 0xFFFFD783;
    private static final int BACKGROUND = 0xF509090B;
    private static final int SIDEBAR = 0xFF0B0B0D;
    private static final int PANEL = 0xFF121215;
    private static final int CARD = 0xFF1B1B20;
    private static final int CARD_HOVER = 0xFF28231A;
    private static final int MUTED = 0xFF9B9589;
    private static final int WHITE = 0xFFF4F0E8;

    private double scrollOffset;
    private boolean draggingContent;
    private int selectedTab;

    public TfoConfigScreen() {
        super(Component.literal("Titum's Full Optimizer"));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float deltaTicks) {
        // Keep the world visible behind the client-style control panel.
    }

    private int panelWidth() {
        return Math.min(560, Math.max(280, width - 16));
    }

    private int panelHeight() {
        return Math.min(PREFERRED_PANEL_HEIGHT, Math.max(230, height - 16));
    }

    private int left() {
        return (width - panelWidth()) / 2;
    }

    private int top() {
        return (height - panelHeight()) / 2;
    }

    private int mainLeft() {
        return left() + SIDEBAR_WIDTH;
    }

    private int footerTop() {
        return top() + panelHeight() - FOOTER_HEIGHT - 8;
    }

    private int viewportTop() {
        return top() + 64;
    }

    private int viewportBottom() {
        return footerTop() - 8;
    }

    private int maxScroll() {
        return Math.max(0, DIAGNOSTICS_CONTENT_HEIGHT - (viewportBottom() - viewportTop()));
    }

    private int contentY(int originalY) {
        return top() + originalY - (int) scrollOffset;
    }

    private void drawContentText(GuiGraphicsExtractor graphics, net.minecraft.client.gui.Font font,
                                 String value, int originalY, int color, boolean shadow) {
        int y = contentY(originalY);
        if (y + 10 >= viewportTop() && y <= viewportBottom()) {
            graphics.text(font, value, mainLeft() + 16, y, color, shadow);
        }
    }

    private void drawSection(GuiGraphicsExtractor graphics, net.minecraft.client.gui.Font font,
                             String label, int originalY) {
        int y = contentY(originalY);
        if (y + 12 >= viewportTop() && y <= viewportBottom()) {
            graphics.fill(mainLeft() + 12, y - 5, left() + panelWidth() - 12, y + 13, 0xFF201C16);
            graphics.fill(mainLeft() + 12, y - 5, mainLeft() + 14, y + 13, GOLD);
            graphics.text(font, label, mainLeft() + 20, y, GOLD_BRIGHT, true);
        }
    }

    private void drawCard(GuiGraphicsExtractor graphics, net.minecraft.client.gui.Font font,
                          int x, int y, int w, int h, String title, String line1, String line2) {
        graphics.fill(x, y, x + w, y + h, CARD);
        graphics.fill(x, y, x + 2, y + h, GOLD);
        graphics.text(font, title, x + 12, y + 10, GOLD_BRIGHT, true);
        graphics.text(font, line1, x + 12, y + 27, WHITE, false);
        if (line2 != null && !line2.isBlank()) {
            graphics.text(font, line2, x + 12, y + 40, MUTED, false);
        }
    }

    private void drawFeatureCard(GuiGraphicsExtractor graphics, net.minecraft.client.gui.Font font,
                                 int x, int y, int w, int h) {
        graphics.fill(x, y, x + w, y + h, CARD);
        graphics.fill(x, y, x + 2, y + h, GOLD);
        graphics.text(font, "TFO STATUS", x + 12, y + 9, GOLD_BRIGHT, true);
        graphics.text(font, "Diagnostic and optimization framework", x + 12, y + 25, WHITE, false);
        graphics.text(font, "SECTION CACHE: " + (TfoConfig.terrainSectionCacheEnabled() ? "ON" : "OFF"),
                x + 12, y + 41, GOLD_BRIGHT, true);
        graphics.text(font, "Tap this card to toggle the safe lookup cache.", x + 12, y + 55, MUTED, false);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float deltaTicks) {
        int left = left();
        int top = top();
        int panelWidth = panelWidth();
        int panelHeight = panelHeight();
        int mainLeft = mainLeft();
        int mainWidth = panelWidth - SIDEBAR_WIDTH;
        int footerTop = footerTop();
        var font = Minecraft.getInstance().font;

        graphics.fill(0, 0, width, height, 0x99000000);
        graphics.fill(left, top, left + panelWidth, top + panelHeight, BACKGROUND);
        graphics.fill(left, top, left + SIDEBAR_WIDTH, top + panelHeight, SIDEBAR);
        graphics.fill(mainLeft, top, left + panelWidth, top + panelHeight, PANEL);
        graphics.fill(left, top, left + panelWidth, top + 2, GOLD);
        graphics.fill(left + SIDEBAR_WIDTH - 1, top, left + SIDEBAR_WIDTH, top + panelHeight, 0xFF393126);

        // Brand block and navigation.
        graphics.fill(left + 14, top + 16, left + 42, top + 44, 0xFF292116);
        graphics.fill(left + 14, top + 16, left + 17, top + 44, GOLD);
        graphics.text(font, "T", left + 24, top + 25, GOLD_BRIGHT, true);
        graphics.text(font, "TITUM", left + 48, top + 19, WHITE, true);
        graphics.text(font, "FULL OPTIMIZER", left + 48, top + 31, MUTED, false);
        graphics.fill(left + 12, top + 58, left + SIDEBAR_WIDTH - 12, top + 59, 0xFF302A20);

        drawNavigationItem(graphics, font, left, top, 0, "OVERVIEW", selectedTab == 0);
        drawNavigationItem(graphics, font, left, top, 1, "DIAGNOSTICS", selectedTab == 1);

        graphics.text(font, "BUILD 0.1.0", left + 14, top + panelHeight - 30, MUTED, false);
        graphics.text(font, "FABRIC 26.3", left + 14, top + panelHeight - 18, MUTED, false);

        graphics.text(font, selectedTab == 0 ? "CONTROL CENTER" : "DIAGNOSTICS",
                mainLeft + 16, top + 17, WHITE, true);
        graphics.text(font, "TITUM'S FULL OPTIMIZER  /  MINECRAFT 26.3",
                mainLeft + 16, top + 34, MUTED, false);
        graphics.fill(mainLeft + 16, top + 52, left + panelWidth - 16, top + 53, 0xFF393126);

        if (selectedTab == 0) {
            drawOverview(graphics, font, mainLeft, mainWidth, top);
        } else {
            drawDiagnostics(graphics, font);
        }

        // Fixed footer, like a client control panel.
        graphics.fill(mainLeft + 12, footerTop, left + panelWidth - 12, footerTop + 24, 0xFF292116);
        graphics.fill(mainLeft + 12, footerTop, mainLeft + 14, footerTop + 24, GOLD);
        if (selectedTab == 1) {
            graphics.text(font, "COPY DIAGNOSTIC REPORT", mainLeft + 22, footerTop + 8, GOLD_BRIGHT, true);
        } else {
            graphics.text(font, "RIGHT SHIFT  /  OPEN MENU", mainLeft + 22, footerTop + 8, GOLD_BRIGHT, true);
        }
        graphics.text(font, "ESC  CLOSE", left + panelWidth - 82, top + panelHeight - 12, MUTED, false);

        if (selectedTab == 1 && maxScroll() > 0) {
            String hint = scrollOffset <= 0 ? "SWIPE UP FOR MORE"
                    : scrollOffset >= maxScroll() ? "SWIPE DOWN TO TOP" : "SWIPE TO SCROLL";
            graphics.text(font, hint, left + panelWidth - 118, top + 57, MUTED, false);
        }
    }

    private void drawNavigationItem(GuiGraphicsExtractor graphics, net.minecraft.client.gui.Font font,
                                    int left, int top, int index, String label, boolean selected) {
        int y = top + 76 + index * 38;
        if (selected) {
            graphics.fill(left + 8, y, left + SIDEBAR_WIDTH - 8, y + 29, 0xFF292116);
            graphics.fill(left + 8, y, left + 10, y + 29, GOLD);
        }
        graphics.text(font, label, left + 18, y + 10, selected ? GOLD_BRIGHT : MUTED, selected);
    }

    private void drawOverview(GuiGraphicsExtractor graphics, net.minecraft.client.gui.Font font,
                              int mainLeft, int mainWidth, int top) {
        int x = mainLeft + 16;
        int y = top + 72;
        int cardWidth = Math.max(90, (mainWidth - 44) / 2);
        int gap = 12;

        drawFeatureCard(graphics, font, x, y, mainWidth - 32, 74);

        y += 88;
        drawCard(graphics, font, x, y, cardWidth, 62,
                "CLIENT TICK",
                String.format("AVG %.2f ms", TfoDiagnostics.averageTickMillis()),
                "Frame rendering is measured separately.");
        drawCard(graphics, font, x + cardWidth + gap, y, cardWidth, 62,
                "SERVER TICK",
                String.format("AVG %.2f ms", TfoDiagnostics.averageServerTickMillis()),
                "Integrated single-player server.");

        y += 76;
        drawCard(graphics, font, x, y, mainWidth - 32, 72,
                "WORLD GENERATION",
                "Active tasks: " + TfoDiagnostics.activeTerrainFills()
                        + "   /   Peak: " + TfoDiagnostics.peakActiveTerrainFills(),
                "Open Diagnostics for density, placement and Sodium timings.");

        y += 88;
        graphics.text(font, "SAFE-BY-DESIGN", x, y, GOLD_BRIGHT, true);
        graphics.text(font, "TFO diagnostics do not alter terrain, physics, AI or tick order.",
                x, y + 17, MUTED, false);
        graphics.text(font, "Press Right Shift to open this panel at any time.",
                x, y + 31, MUTED, false);
    }

    private void drawDiagnostics(GuiGraphicsExtractor graphics, net.minecraft.client.gui.Font font) {
        int x = mainLeft() + 12;
        int right = left() + panelWidth() - 12;
        int toggleY = contentY(70);

        if (toggleY + 26 >= viewportTop() && toggleY <= viewportBottom()) {
            graphics.fill(x, toggleY, right, toggleY + 26, CARD);
            graphics.fill(x, toggleY, x + 2, toggleY + 26, GOLD);
            String state = TfoConfig.diagnosticsEnabled() ? "ENABLED" : "DISABLED";
            graphics.text(font, "DIAGNOSTICS COLLECTION", x + 10, toggleY + 8, WHITE, true);
            graphics.text(font, state, right - font.width(state) - 10, toggleY + 8,
                    TfoConfig.diagnosticsEnabled() ? GOLD_BRIGHT : MUTED, true);
        }

        if (!TfoConfig.diagnosticsEnabled()) {
            drawContentText(graphics, font, "Enable diagnostics to collect new measurements.", 108, MUTED, false);
            return;
        }

        drawSection(graphics, font, "CLIENT TICK", 112);
        drawContentText(graphics, font,
                String.format("Last %.2f ms   AVG %.2f ms", TfoDiagnostics.lastTickMillis(),
                        TfoDiagnostics.averageTickMillis()), 132, WHITE, false);
        drawContentText(graphics, font,
                String.format("MAX %.2f ms   Samples %d", TfoDiagnostics.maxTickMillis(),
                        TfoDiagnostics.sampleCount()), 146, MUTED, false);

        drawSection(graphics, font, "INTEGRATED SERVER", 174);
        if (TfoDiagnostics.serverSampleCount() > 0) {
            drawContentText(graphics, font,
                    String.format("Last %.2f ms   AVG %.2f ms", TfoDiagnostics.lastServerTickMillis(),
                            TfoDiagnostics.averageServerTickMillis()), 194, WHITE, false);
            drawContentText(graphics, font,
                    String.format("MAX %.2f ms   Samples %d", TfoDiagnostics.maxServerTickMillis(),
                            TfoDiagnostics.serverSampleCount()), 208, MUTED, false);
        } else {
            drawContentText(graphics, font, "No new samples yet.", 194, MUTED, false);
        }

        drawSection(graphics, font, "SODIUM CHUNK BUILDER", 236);
        drawContentText(graphics, font, TfoDiagnostics.sodiumBuilderSummary(), 256, WHITE, false);
        drawContentText(graphics, font,
                TfoDiagnostics.sodiumTasksSummary().isBlank() ? "Task queue: no data" : TfoDiagnostics.sodiumTasksSummary(),
                270, MUTED, false);
        drawContentText(graphics, font, TfoDiagnostics.sodiumStatus(), 284, MUTED, false);

        drawSection(graphics, font, "WORLD GENERATION", 312);
        drawContentText(graphics, font,
                "Active " + TfoDiagnostics.activeTerrainFills() + "   |   Peak concurrent "
                        + TfoDiagnostics.peakActiveTerrainFills(), 332, WHITE, false);
        drawContentText(graphics, font, TfoDiagnostics.worldgenTerrainSummary(), 348, WHITE, false);
        drawContentText(graphics, font, TfoDiagnostics.worldgenDensitySummary(), 364, MUTED, false);
        drawContentText(graphics, font, TfoDiagnostics.worldgenPlacementSummary(), 380, MUTED, false);

        drawSection(graphics, font, "SODIUM PHASE TIMINGS", 410);
        drawContentText(graphics, font, TfoDiagnostics.sodiumPrepareSummary(), 430, WHITE, false);
        drawContentText(graphics, font, TfoDiagnostics.sodiumSliceCopySummary(), 446, MUTED, false);
        drawContentText(graphics, font, TfoDiagnostics.sodiumMeshSummary(), 462, WHITE, false);
        drawContentText(graphics, font, TfoDiagnostics.sodiumResultProcessingSummary(), 478, MUTED, false);
        drawContentText(graphics, font, "Percentiles use 1 ms histogram buckets; no samples means no work was measured.",
                500, MUTED, false);

        drawSection(graphics, font, "FRAME / RENDER", 526);
        drawContentText(graphics, font, TfoRuntimeDiagnostics.frameSummary(), 546, WHITE, false);
        drawContentText(graphics, font, TfoRuntimeDiagnostics.gpuSummary(), 562, MUTED, false);

        drawSection(graphics, font, "RUNTIME / MEMORY", 590);
        drawContentText(graphics, font, TfoRuntimeDiagnostics.runtimeSummary(), 610, WHITE, false);
        drawContentText(graphics, font, TfoRuntimeDiagnostics.gcSummary(), 626, MUTED, false);
    }

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (selectedTab == 1 && mouseX >= mainLeft() && mouseX <= left() + panelWidth()
                && mouseY >= viewportTop() && mouseY <= viewportBottom()) {
            scrollOffset = Math.max(0, Math.min(maxScroll(), scrollOffset - scrollY * 24.0));
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double deltaX, double deltaY) {
        if (selectedTab == 1 && draggingContent && event.button() == InputConstants.MOUSE_BUTTON_LEFT) {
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
            double x = event.x();
            double y = event.y();
            int left = left();
            int top = top();
            int footerTop = footerTop();

            if (x >= left + 8 && x <= left + SIDEBAR_WIDTH - 8) {
                if (y >= top + 76 && y <= top + 105) {
                    selectedTab = 0;
                    scrollOffset = 0;
                    draggingContent = false;
                    return true;
                }
                if (y >= top + 114 && y <= top + 143) {
                    selectedTab = 1;
                    scrollOffset = 0;
                    draggingContent = false;
                    return true;
                }
            }

            if (selectedTab == 0 && x >= mainLeft() + 16 && x <= left + panelWidth() - 16
                    && y >= top + 72 && y <= top + 146) {
                TfoConfig.setTerrainSectionCacheEnabled(!TfoConfig.terrainSectionCacheEnabled());
                return true;
            }

            if (selectedTab == 1 && x >= mainLeft() + 12 && x <= left + panelWidth() - 12
                    && y >= contentY(70) && y <= contentY(96)
                    && y >= viewportTop() && y <= viewportBottom()) {
                TfoConfig.setDiagnosticsEnabled(!TfoConfig.diagnosticsEnabled());
                if (!TfoConfig.diagnosticsEnabled()) TfoDiagnostics.reset();
                return true;
            }

            // Keep the copy hitbox larger than the visible button so touch input
            // on Android/launchers cannot miss it due to scaled coordinates.
            if (selectedTab == 1 && x >= mainLeft() - 4 && x <= left + panelWidth() + 4
                    && y >= footerTop - 6 && y <= top + panelHeight()) {
                copyReportToClipboard(TfoDiagnostics.createClipboardReport());
                draggingContent = false;
                return true;
            }

            if (selectedTab == 1 && x >= mainLeft() && x <= left + panelWidth()
                    && y >= viewportTop() && y <= viewportBottom()) {
                draggingContent = true;
                return true;
            }
        }
        return super.mouseClicked(event, doubleClick);
    }


    private void copyReportToClipboard(String report) {
        boolean copied = false;
        // Mojo/Android may not expose GLFW's desktop clipboard bridge reliably.
        try {
            Class<?> activityThread = Class.forName("android.app.ActivityThread");
            Object application = activityThread.getMethod("currentApplication").invoke(null);
            if (application != null) {
                Object manager = application.getClass().getMethod("getSystemService", String.class)
                        .invoke(application, "clipboard");
                Class<?> clipData = Class.forName("android.content.ClipData");
                Object clip = clipData.getMethod("newPlainText", CharSequence.class, CharSequence.class)
                        .invoke(null, "TFO Diagnostics", report);
                manager.getClass().getMethod("setPrimaryClip", clipData).invoke(manager, clip);
                copied = true;
            }
        } catch (ReflectiveOperationException | LinkageError ignored) {
            // Fall back to Minecraft's platform clipboard on desktop/other runtimes.
        }
        if (!copied) {
            Minecraft.getInstance().keyboardHandler.setClipboard(report);
        }
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        return super.keyPressed(event);
    }
}
