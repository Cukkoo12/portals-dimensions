package com.cukkoo.portals_dimensions.block;

import com.cukkoo.portals_dimensions.LighterSettings;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;

public class PortalPreview3DRenderer {

    public void render(GuiGraphicsExtractor ex, int x, int y, int w, int h,
                        LighterSettings settings, float delta) {
        Font font = Minecraft.getInstance().font;

        int pw = settings.portalWidth();
        int ph = settings.portalHeight();

        float aspect = (float) pw / (float) ph;
        int maxFrameH = h - 16;
        int maxFrameW = w - 16;

        int frameW, frameH;
        if (aspect >= 1f) {
            frameW = Math.min(maxFrameW, 90);
            frameH = Math.round(frameW / aspect);
            if (frameH > maxFrameH) {
                frameH = maxFrameH;
                frameW = Math.round(frameH * aspect);
            }
        } else {
            frameH = Math.min(maxFrameH, 90);
            frameW = Math.round(frameH * aspect);
            if (frameW > maxFrameW) {
                frameW = maxFrameW;
                frameH = Math.round(frameW / aspect);
            }
        }

        int fx = x + (w - frameW) / 2;
        int fy = y + (maxFrameH - frameH) / 2;
        int t = 6;

        if (frameW > 0 && frameH > 0) {
            int frameColor = frameBlockColor(settings.frameBlock());

            // 6px border — draw as a solid filled rectangle then overlay inner portal
            ex.fill(fx, fy, fx + frameW, fy + frameH, frameColor);

            // Portal interior at full opacity
            int portalColor = settings.portalColor() | 0xFF000000;
            int innerLeft = fx + t;
            int innerTop = fy + t;
            int innerRight = fx + frameW - t;
            int innerBottom = fy + frameH - t;

            // Scanline effect: alternate rows every 2px
            int scanlineDarken = 0x00181818;
            for (int row = innerTop; row < innerBottom; row += 2) {
                int rBottom = Math.min(row + 2, innerBottom);
                ex.fill(innerLeft, row, innerRight, rBottom, portalColor);
                row += 2;
                if (row < innerBottom) {
                    int rBottom2 = Math.min(row + 2, innerBottom);
                    int darker = darkenColor(portalColor, scanlineDarken);
                    ex.fill(innerLeft, row, innerRight, rBottom2, darker);
                }
            }
        }

        // Labels at bottom
        String orient = settings.orientation().name();
        ex.text(font, orient, x + 3, y + h - 11, 0xFF888888);

        String size = pw + "x" + ph;
        int sw = font.width(size);
        ex.text(font, size, x + w - sw - 3, y + h - 11, 0xFFCCCCCC);
    }

    private static int frameBlockColor(String blockId) {
        if (blockId == null) return 0xFF888888;
        String id = blockId.toLowerCase();
        if (id.contains("obsidian") && id.contains("crying")) return 0xFF2A1040;
        if (id.contains("obsidian")) return 0xFF1A1A1A;
        if (id.contains("iron")) return 0xFF888888;
        if (id.contains("gold")) return 0xFFFFD700;
        if (id.contains("diamond")) return 0xFF44CCCC;
        if (id.contains("emerald")) return 0xFF50CC50;
        if (id.contains("netherite")) return 0xFF4A2F2F;
        if (id.contains("copper")) return 0xFFD4784C;
        if (id.contains("lapis")) return 0xFF2244AA;
        if (id.contains("redstone")) return 0xFFAA2222;
        if (id.contains("quartz")) return 0xFFDDDDDD;
        if (id.contains("stone") || id.contains("brick")) return 0xFF777777;
        if (id.contains("end_stone")) return 0xFFDDDD88;
        if (id.contains("nether")) return 0xFF553333;
        return 0xFF888888;
    }

    private static int darkenColor(int color, int amount) {
        int r = Math.max(0, ((color >> 16) & 0xFF) - ((amount >> 16) & 0xFF));
        int g = Math.max(0, ((color >> 8) & 0xFF) - ((amount >> 8) & 0xFF));
        int b = Math.max(0, (color & 0xFF) - (amount & 0xFF));
        return (color & 0xFF000000) | (r << 16) | (g << 8) | b;
    }
}
