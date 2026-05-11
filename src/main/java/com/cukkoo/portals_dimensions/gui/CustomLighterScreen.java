package com.cukkoo.portals_dimensions.gui;

import com.cukkoo.portals_dimensions.LighterSettings;
import com.cukkoo.portals_dimensions.ModItems;
import com.cukkoo.portals_dimensions.block.PortalPreview3DRenderer;
import com.cukkoo.portals_dimensions.dimension.DimensionConfig;
import com.cukkoo.portals_dimensions.item.CustomLighterItem;
import com.cukkoo.portals_dimensions.network.ModNetworking;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.input.MouseButtonEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import java.util.ArrayList;
import java.util.List;

public class CustomLighterScreen extends Screen {

    private final ItemStack stack;
    private LighterSettings settings;
    private int activeTab;

    // === Dark Modern Theme ===
    private static final int BLUE       = 0xFF4A9EFF;
    private static final int BLUE_DIM   = 0xFF2A5588;
    private static final int BLUE_DARK  = 0xFF1A3355;
    private static final int BLUE_GLOW  = 0xFF1A3355;
    private static final int BG_DARK    = 0xDD080812;
    private static final int BG_PANEL   = 0xEE141428;
    private static final int BG_SIDEBAR = 0xF00C0C18;
    private static final int BG_CARD    = 0xFF181830;
    private static final int BG_CARD_HD = 0xFF1E1E38;
    private static final int BG_FIELD   = 0xFF12121E;
    private static final int BG_BTN     = 0xFF222240;
    private static final int BG_BTN_HOV = 0xFF2E2E4E;
    private static final int BG_DD      = 0xFF1A1A32;
    private static final int BG_DD_SEL  = 0xFF1A3355;
    private static final int BG_DD_HOV  = 0xFF282848;
    private static final int TEXT_1     = 0xFFE8E8F0;
    private static final int TEXT_2     = 0xFF9999BB;
    private static final int TEXT_DIM   = 0xFF666688;
    private static final int TEXT_ACC   = 0xFF88BBEE;
    private static final int BORDER     = 0xFF222240;
    private static final int GREEN      = 0xFF44AA66;
    private static final int RED        = 0xFFFF4444;

    // === Layout ===
    private static final int PANEL_W = 496, PANEL_H = 328;
    private static final int SIDEBAR_W = 56, SIDEBAR_X = 6, SIDEBAR_Y = 6, TAB_H = 46;
    private static final int CONTENT_X = 70, CONTENT_Y = 6, CONTENT_W = 248;
    private static final int CONTENT_H = PANEL_H - 12;
    private static final int PREVIEW_X = 326, PREVIEW_W = 160;
    private static final int ROW_H = 20, GAP = 2, ROW = ROW_H + GAP;

    private int panelX, panelY, scrollOffset, contentInnerH;

    // Dropdown
    private String openDropdown;
    private static final int DD_VISIBLE = 6;
    private int ddScroll;

    // Widgets
    private EditBox nameField, widthField, heightField;
    private EditBox rField, gField, bField;
    private EditBox lightField, gravityField, scaleField, timeField;
    private EditBox shareCodeField, dimIdField;
    private Button frameBtn, particleBtn, weatherBtn, targetBtn, terrainBtn, biomeBtn;
    private Button orientationBtn;
    private Button copyBtn, pasteBtn, createDimBtn, saveBtn;

    private PortalPreview3DRenderer previewRenderer;

    public static final List<String> knownDimensions = new ArrayList<>();
    private int manageScrollOffset;
    private String confirmationText;
    private long confirmationExpireTime;

    // Dimension tab state
    private DimensionConfig dimConfig;
    private boolean[] dimSectionOpen = {true, true, true, true};
    private EditBox dimNameField, seaLevelField, fogDensityField, formulaField;
    private EditBox skyRField, skyGField, skyBField;
    private EditBox fogRField, fogGField, fogBField;
    private EditBox ambRField, ambGField, ambBField;
    private EditBox cloudRField, cloudGField, cloudBField;
    private EditBox caveDensityField;
    private Button surfaceBlockBtn, undergroundBlockBtn, fluidBlockBtn, presetBtn;

    // Toggle state (custom-rendered)
    private boolean tDayNight, tMobs, tSounds, tOres, tStructs, tSmooth;
    private boolean tCeiling, tSkylight, tUltrawarm, tPvp, tFall, tFire, tRespawn, tKeepInv, tBeds, tNatSpawn, tCaves;

    // Toggle button bounds cache
    private final int[] toggleRects = new int[30 * 4]; // x,y,w,h per button
    private int toggleCount;

    // Formula
    private String formulaError, lastFormulaText;
    private int formulaSliceY;
    private int presetIndex;
    private final double[][] formulaHistoryRects = new double[6][4];
    private List<Integer> recentColors = new ArrayList<>();
    private int colorSwatchX, colorSwatchY;
    private final int[] dimSwatchX = new int[4], dimSwatchY = new int[4];
    private int activeDimColor = -1; // -1=portal, 0=Sky, 1=Fog, 2=Amb, 3=Cloud

    // Format: {category, name, formula}
    private static final String[][] FORMULA_PRESETS = {
        {"2D Easy", "Flat Plain", "64"},
        {"2D Easy", "Rolling Hills", "sin(x/10)*cos(z/10)*20 + 50"},
        {"2D Easy", "Waves", "sin(x/5)*30 + 60"},
        {"2D Easy", "Islands", "max(8, sin(x/18)*cos(z/22)*50 + 40)"},
        {"2D Easy", "Ridges", "abs(sin(x/8))*40 + 30"},
        {"2D Adv.", "Checkerboard", "abs(sin(x/20)+cos(z/20))*40 + 10"},
        {"2D Adv.", "Crater", "sqrt(x*x+z*z)/8 + 20"},
        {"2D Adv.", "Floating Isles", "cos(x/15)*sin(z/15)*25 + 80"},
        {"2D Adv.", "Twin Peaks", "max(sin(x/12)*30, cos(z/12)*30) + 40"},
        {"3D", "3D Hills", "sin(x/10)*cos(z/10)*20 + 50 - y"},
        {"3D", "3D Layers", "cos(y/8)*25 + 65 - y"},
        {"3D", "3D Caverns", "abs(sin(x/15)*cos(z/15))*40 + 30 - y"},
        {"3D", "Spikes", "max(0, 20 - sqrt(x*x+z*z)*0.3)*3 + 40 - y"},
        {"3D", "Tubes", "sin(x/8)*cos(z/8)*15 + 60 - y"},
        {"3D", "Cave World", "abs(sin(x/12)*cos(z/12)*20 + sin(y/8)*15 + 30) - 25"},
        {"Themed", "Nether Caverns", "abs(y - sin(x/12)*cos(z/12)*15 - 40) - 15"},
        {"Themed", "End Skylands", "max(0, cos(x/20)*cos(z/20)*40 + 70 - abs(y-70))"},
        {"Themed", "Skyblock", "max(0, 6 - sqrt(x*x+z*z))*10 + 60 - abs(y-65)"},
    };

    // ==================== INIT ====================

    public CustomLighterScreen(ItemStack stack) {
        super(Component.translatable("portals_dimensions.lighter_gui"));
        this.stack = stack;
        this.settings = CustomLighterItem.getSettings(stack);
        this.dimConfig = DimensionConfig.fromLighterSettings(settings, settings.targetDimension());
        this.formulaSliceY = dimConfig.getSeaLevel();
    }

    private void readToggleState() {
        tDayNight = settings.dayNightCycle();
        tMobs = settings.mobSpawning();
        tSounds = settings.ambientSounds();
        tOres = dimConfig.isOreGeneration();
        tStructs = dimConfig.isStructureGeneration();
        tSmooth = dimConfig.isSmoothTerrain();
        tCeiling = dimConfig.isHasCeiling();
        tSkylight = dimConfig.isHasSkylight();
        tUltrawarm = dimConfig.isUltrawarm();
        tPvp = dimConfig.isPvp();
        tFall = dimConfig.isFallDamage();
        tFire = dimConfig.isFireSpread();
        tRespawn = dimConfig.isRespawnAllowed();
        tKeepInv = dimConfig.isKeepInventory();
        tBeds = dimConfig.isBedWorks();
        tNatSpawn = dimConfig.isNaturalSpawning();
        tCaves = dimConfig.isCaveGeneration();
    }

    @Override
    protected void init() {
        panelX = (this.width - PANEL_W) / 2;
        panelY = (this.height - PANEL_H) / 2;
        readToggleState();
        createWidgets();
        previewRenderer = new PortalPreview3DRenderer();
        clearWidgets();
        addRenderableWidget(saveBtn);
        switchTab(activeTab);
    }

    // ==================== WIDGET CREATION ====================

    private void createWidgets() {
        int cx = panelX + CONTENT_X, cy = panelY + CONTENT_Y;
        int fw = CONTENT_W - 4;

        nameField = new EditBox(font, cx + 44, cy, fw - 44, 16, Component.literal("Name"));
        nameField.setValue(settings.displayName());

        widthField = new EditBox(font, cx + 4, cy, 40, 16, Component.literal("W"));
        widthField.setValue(String.valueOf(settings.portalWidth()));
        heightField = new EditBox(font, cx + 52, cy, 40, 16, Component.literal("H"));
        heightField.setValue(String.valueOf(settings.portalHeight()));

        rField = new EditBox(font, cx + 48, cy, 34, 16, Component.literal("R"));
        rField.setValue(String.valueOf((settings.portalColor() >> 16) & 0xFF));
        gField = new EditBox(font, cx + 86, cy, 34, 16, Component.literal("G"));
        gField.setValue(String.valueOf((settings.portalColor() >> 8) & 0xFF));
        bField = new EditBox(font, cx + 124, cy, 34, 16, Component.literal("B"));
        bField.setValue(String.valueOf(settings.portalColor() & 0xFF));

        lightField = new EditBox(font, cx + 44, cy, 38, 16, Component.literal("Light"));
        lightField.setValue(String.valueOf(settings.lightLevel()));
        gravityField = new EditBox(font, cx + 100, cy, 38, 16, Component.literal("Grav"));
        gravityField.setValue(String.valueOf(settings.gravityMultiplier()));
        scaleField = new EditBox(font, cx + 158, cy, 38, 16, Component.literal("Scale"));
        scaleField.setValue(String.valueOf(settings.coordinateScale()));
        timeField = new EditBox(font, cx + 188, cy, 34, 16, Component.literal("Time"));
        timeField.setValue(String.valueOf(settings.fixedTime()));

        shareCodeField = new EditBox(font, cx + 4, cy, fw - 80, 16, Component.literal("Code"));
        shareCodeField.setValue(settings.generateShareCode());
        dimIdField = new EditBox(font, cx + 4, cy, fw - 86, 16, Component.literal("Dim ID"));
        dimIdField.setValue(settings.targetDimension().toLowerCase());

        orientationBtn = makeBtn(cx, cy, 120, "Orient: " + settings.orientation().name(), this::toggleOrientation);
        frameBtn = makeBtn(cx, cy, fw, "Frame: " + shortName(settings.frameBlock()), () -> toggleDD("frame"));
        particleBtn = makeBtn(cx, cy, fw, "Particle: " + shortName(settings.particleType()), () -> toggleDD("particle"));
        weatherBtn = makeBtn(cx, cy, fw, "Weather: " + settings.weatherLock(), () -> toggleDD("weather"));
        targetBtn = makeBtn(cx, cy, fw, "Target: " + shortName(settings.targetDimension()), () -> toggleDD("target"));
        terrainBtn = makeBtn(cx, cy, fw, "Terrain: " + settings.terrainType(), () -> toggleDD("terrain"));
        biomeBtn = makeBtn(cx, cy, fw, "Biome: " + shortName(settings.biomeId()), () -> toggleDD("biome"));

        copyBtn = makeBtn(cx, cy, 36, "Copy", () -> minecraft.keyboardHandler.setClipboard(shareCodeField.getValue()));
        pasteBtn = makeBtn(cx, cy, 42, "Paste", () -> {
            String clip = minecraft.keyboardHandler.getClipboard();
            if (clip != null && !clip.isEmpty()) {
                LighterSettings p = LighterSettings.fromShareCode(clip);
                if (p != null) { settings = p; refreshAll(); }
            }
        });

        createDimBtn = Button.builder(Component.literal("Create Dimension"), b -> {
            saveDimConfig();
            String dimId = dimIdField.getValue().toLowerCase();
            dimConfig.setId(dimId);
            ClientPlayNetworking.send(new ModNetworking.CreateDimensionPayload(dimConfig));
            if (!dimId.isEmpty() && !knownDimensions.contains(dimId)) knownDimensions.add(dimId);
        }).pos(cx, cy).size(fw, 18).build();

        dimNameField = new EditBox(font, cx, cy, fw - 44, 16, Component.literal("Name"));
        dimNameField.setValue(dimConfig.getDisplayName());
        seaLevelField = new EditBox(font, cx, cy, 40, 16, Component.literal("Sea"));
        seaLevelField.setValue(String.valueOf(dimConfig.getSeaLevel()));
        fogDensityField = new EditBox(font, cx, cy, 40, 16, Component.literal("Fog"));
        fogDensityField.setValue(String.valueOf(dimConfig.getFogDensity()));

        skyRField = new EditBox(font, cx, cy, 30, 16, Component.literal("R"));
        skyRField.setValue(String.valueOf((dimConfig.getSkyColor() >> 16) & 0xFF));
        skyGField = new EditBox(font, cx, cy, 30, 16, Component.literal("G"));
        skyGField.setValue(String.valueOf((dimConfig.getSkyColor() >> 8) & 0xFF));
        skyBField = new EditBox(font, cx, cy, 30, 16, Component.literal("B"));
        skyBField.setValue(String.valueOf(dimConfig.getSkyColor() & 0xFF));

        fogRField = new EditBox(font, cx, cy, 30, 16, Component.literal("R"));
        fogRField.setValue(String.valueOf((dimConfig.getFogColor() >> 16) & 0xFF));
        fogGField = new EditBox(font, cx, cy, 30, 16, Component.literal("G"));
        fogGField.setValue(String.valueOf((dimConfig.getFogColor() >> 8) & 0xFF));
        fogBField = new EditBox(font, cx, cy, 30, 16, Component.literal("B"));
        fogBField.setValue(String.valueOf(dimConfig.getFogColor() & 0xFF));

        ambRField = new EditBox(font, cx, cy, 30, 16, Component.literal("R"));
        ambRField.setValue(String.valueOf((dimConfig.getAmbientLightColor() >> 16) & 0xFF));
        ambGField = new EditBox(font, cx, cy, 30, 16, Component.literal("G"));
        ambGField.setValue(String.valueOf((dimConfig.getAmbientLightColor() >> 8) & 0xFF));
        ambBField = new EditBox(font, cx, cy, 30, 16, Component.literal("B"));
        ambBField.setValue(String.valueOf(dimConfig.getAmbientLightColor() & 0xFF));

        cloudRField = new EditBox(font, cx, cy, 30, 16, Component.literal("R"));
        cloudRField.setValue(String.valueOf((dimConfig.getCloudColor() >> 16) & 0xFF));
        cloudGField = new EditBox(font, cx, cy, 30, 16, Component.literal("G"));
        cloudGField.setValue(String.valueOf((dimConfig.getCloudColor() >> 8) & 0xFF));
        cloudBField = new EditBox(font, cx, cy, 30, 16, Component.literal("B"));
        cloudBField.setValue(String.valueOf(dimConfig.getCloudColor() & 0xFF));

        surfaceBlockBtn = makeBtn(cx, cy, fw, "Surface: " + shortName(dimConfig.getSurfaceBlock()), () -> toggleDD("surface"));
        undergroundBlockBtn = makeBtn(cx, cy, fw, "Under: " + shortName(dimConfig.getUndergroundBlock()), () -> toggleDD("underground"));
        fluidBlockBtn = makeBtn(cx, cy, fw, "Fluid: " + shortName(dimConfig.getFluidBlock()), () -> toggleDD("fluid"));

        formulaField = new EditBox(font, cx, cy, fw, 16, Component.literal("Formula"));
        formulaField.setValue(dimConfig.getFormula() != null ? dimConfig.getFormula() : "sin(x/10)*cos(z/10)*20 + 50");

        presetBtn = Button.builder(Component.literal("Presets"), b -> {
            presetIndex = (presetIndex + 1) % FORMULA_PRESETS.length;
            String[] p = FORMULA_PRESETS[presetIndex];
            formulaField.setValue(p[2]);
            dimConfig.setFormula(p[2]);
            formulaError = null;
            formulaSliceY = dimConfig.getSeaLevel();
            String lbl = p[0] + ":" + p[1];
            presetBtn.setMessage(Component.literal(lbl.length() > 18 ? lbl.substring(0, 16) + ".." : lbl));
        }).pos(cx, cy).size(54, 16).build();

        caveDensityField = new EditBox(font, cx, cy, 42, 16, Component.literal("CaveD"));
        caveDensityField.setValue(String.format("%.2f", dimConfig.getCaveDensity()));

        saveBtn = Button.builder(Component.literal(""), b -> {}).pos(-100, -100).size(1, 1).build();
    }

    private Button makeBtn(int bx, int by, int bw, String text, Runnable onClick) {
        return Button.builder(Component.literal(text), b -> onClick.run()).pos(bx, by).size(bw, 16).build();
    }

    private void toggleDD(String id) {
        openDropdown = (openDropdown != null && openDropdown.equals(id)) ? null : id;
        ddScroll = 0;
    }

    private void toggleOrientation() {
        settings = settings.withOrientation(
            settings.orientation() == LighterSettings.Orientation.VERTICAL
                ? LighterSettings.Orientation.HORIZONTAL : LighterSettings.Orientation.VERTICAL);
        orientationBtn.setMessage(Component.literal("Orient: " + settings.orientation().name()));
    }

    // ==================== TAB SWITCHING ====================

    private void switchTab(int tab) {
        saveSettings();
        activeTab = tab;
        openDropdown = null;
        scrollOffset = 0;
        manageScrollOffset = 0;
        clearWidgets();
        addRenderableWidget(saveBtn);
        if (tab == 0) { contentInnerH = 12 * ROW; addPortalWidgets(); }
        else if (tab == 1) { contentInnerH = 36 * ROW; addDimWidgets(); }
    }

    private void addPortalWidgets() {
        addRenderableWidget(nameField); addRenderableWidget(frameBtn);
        addRenderableWidget(widthField); addRenderableWidget(heightField);
        addRenderableWidget(orientationBtn);
        addRenderableWidget(rField); addRenderableWidget(gField); addRenderableWidget(bField);
        addRenderableWidget(particleBtn); addRenderableWidget(weatherBtn);
        addRenderableWidget(targetBtn);
        addRenderableWidget(shareCodeField); addRenderableWidget(copyBtn); addRenderableWidget(pasteBtn);
    }

    private void addDimWidgets() {
        addRenderableWidget(dimIdField); addRenderableWidget(dimNameField);
        addRenderableWidget(terrainBtn); addRenderableWidget(seaLevelField);
        addRenderableWidget(surfaceBlockBtn); addRenderableWidget(undergroundBlockBtn);
        addRenderableWidget(fluidBlockBtn); addRenderableWidget(formulaField);
        addRenderableWidget(presetBtn);
        addRenderableWidget(biomeBtn);
        addRenderableWidget(skyRField); addRenderableWidget(skyGField); addRenderableWidget(skyBField);
        addRenderableWidget(fogRField); addRenderableWidget(fogGField); addRenderableWidget(fogBField);
        addRenderableWidget(fogDensityField);
        addRenderableWidget(ambRField); addRenderableWidget(ambGField); addRenderableWidget(ambBField);
        addRenderableWidget(cloudRField); addRenderableWidget(cloudGField); addRenderableWidget(cloudBField);
        addRenderableWidget(caveDensityField);
        addRenderableWidget(weatherBtn);
        addRenderableWidget(gravityField); addRenderableWidget(scaleField); addRenderableWidget(lightField);
        addRenderableWidget(timeField);
        addRenderableWidget(createDimBtn);
    }

    // ==================== LayoutCtx ====================

    private class LC {
        int y, x, w;
        LC(int x, int y, int w) { this.x = x; this.y = y; this.w = w; }
        LC nr() { y += ROW; return this; }
        void pos(EditBox e, int ex, int ew) { e.setX(x + ex); e.setY(y); e.setWidth(ew); }
        void pos(Button b, int bx, int bw) { b.setX(x + bx); b.setY(y); b.setWidth(bw); }
        void hide(EditBox e) { e.setY(-200); }
        void hide(Button b) { b.setY(-200); }
    }

    // ==================== RENDER ====================

    private void syncDimConfigColors() {
        try {
            dimConfig.setSkyColor(colorFromFields(skyRField, skyGField, skyBField));
            dimConfig.setFogColor(colorFromFields(fogRField, fogGField, fogBField));
            dimConfig.setAmbientLightColor(colorFromFields(ambRField, ambGField, ambBField));
            dimConfig.setCloudColor(colorFromFields(cloudRField, cloudGField, cloudBField));
        } catch (Exception ignored) {}
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor ex, int mx, int my, float delta) {
        if (activeTab == 1) syncDimConfigColors();
        Font f = minecraft.font;
        int px = panelX, py = panelY;

        // Backdrop
        ex.fill(0, 0, this.width, this.height, 0xCC060610);

        // Panel glow + body
        ex.fill(px - 1, py - 1, px + PANEL_W + 1, py + PANEL_H + 1, BLUE_GLOW);
        ex.fill(px, py, px + PANEL_W, py + PANEL_H, BG_DARK);
        ex.fill(px + 1, py + 1, px + PANEL_W - 1, py + PANEL_H - 1, BG_PANEL);

        // Title bar
        ex.fill(px, py, px + PANEL_W, py + 24, 0xDD0C0C1A);
        ex.fill(px, py + 23, px + PANEL_W, py + 24, BLUE_DIM);
        ex.text(f, "Portal & Dimension Editor", px + 12, py + 5, TEXT_1);

        // Sidebar
        int sx = px + SIDEBAR_X, sy = py + SIDEBAR_Y + 24;
        ex.fill(sx - 2, sy - 2, sx + SIDEBAR_W + 2, sy + 3 * (TAB_H + 3) + 2, BG_SIDEBAR);
        renderSidebarTab(ex, f, sx, sy, 0, "P", "Portal");
        renderSidebarTab(ex, f, sx, sy + TAB_H + 3, 1, "D", "Dimens");
        renderSidebarTab(ex, f, sx, sy + 2 * (TAB_H + 3), 2, "M", "Manage");

        // Content area
        int clx = px + CONTENT_X, cly = py + CONTENT_Y + 24;
        int clw = CONTENT_W, clh = CONTENT_H - 24;
        ex.fill(clx - 1, cly - 1, clx + clw + 1, cly + clh + 1, BORDER);
        ex.fill(clx, cly, clx + clw, cly + clh, BG_CARD);

        int maxScroll = Math.max(0, contentInnerH - clh);
        if (scrollOffset > maxScroll) scrollOffset = maxScroll;
        if (scrollOffset < 0) scrollOffset = 0;

        int ry = cly + 4 - scrollOffset;
        togCount = 0;
        if (activeTab == 0) renderPortalContent(ex, f, clx, ry, clw, mx, my);
        else if (activeTab == 1) renderDimensionContent(ex, f, clx, ry, clw, mx, my);

        // Scrollbar
        if (maxScroll > 0) {
            int sbX = clx + clw + 1;
            float thumbH = Math.max(20, clh * (float) clh / contentInnerH);
            float thumbY = cly + (clh - thumbH) * ((float) scrollOffset / maxScroll);
            ex.fill(sbX, cly, sbX + 4, cly + clh, 0xFF101020);
            ex.fill(sbX + 1, (int) thumbY, sbX + 3, (int) (thumbY + thumbH), 0xFF5555AA);
        }

        // Preview panel
        int pvx = px + PREVIEW_X, pvy = py + CONTENT_Y + 24;
        ex.fill(pvx - 1, pvy - 1, pvx + PREVIEW_W + 1, pvy + clh + 1, BORDER);
        ex.fill(pvx, pvy, pvx + PREVIEW_W, pvy + clh, BG_CARD);

        // Portal preview (upper portion)
        int ppTop = pvy + 4;
        ex.fill(pvx + 2, ppTop, pvx + PREVIEW_W - 2, ppTop + 14, BG_CARD_HD);
        ex.text(f, "Portal Preview", pvx + 6, ppTop + 2, TEXT_ACC);
        int ppH = Math.min(86, clh / 2 - 20);
        LighterSettings live = livePreviewSettings();
        if (previewRenderer != null) {
            previewRenderer.render(ex, pvx + 6, ppTop + 16, PREVIEW_W - 12, ppH - 4, live, delta);
        }
        // Portal info — placed after portal render ends (render starts at ppTop+16, height=ppH-4)
        int infoY = ppTop + 16 + ppH - 2;
        ex.text(f, live.portalWidth() + "x" + live.portalHeight(), pvx + 6, infoY, TEXT_1);
        ex.text(f, shortName(live.frameBlock()), pvx + 6, infoY + 12, TEXT_2);
        ex.text(f, shortName(live.targetDimension()), pvx + 6, infoY + 24, TEXT_DIM);

        // Formula preview (bottom portion)
        int fpTop = infoY + 32;
        ex.fill(pvx + 2, fpTop, pvx + PREVIEW_W - 2, fpTop + 14, BG_CARD_HD);
        ex.text(f, "Terrain Preview", pvx + 6, fpTop + 2, TEXT_ACC);
        int fpH = pvy + clh - fpTop - 6;
        if (activeTab == 1 && "MATH".equals(dimConfig.getTerrainType()) && formulaError == null) {
            renderFormulaPreview(ex, pvx + 4, fpTop + 16, PREVIEW_W - 8, fpH - 8);
        }

        // Save button
        int saveX = px + PANEL_W - 68, saveY = py + PANEL_H - 22;
        boolean saveHov = mx >= saveX && mx <= saveX + 56 && my >= saveY && my <= saveY + 16;
        ex.fill(saveX, saveY, saveX + 56, saveY + 16, saveHov ? BLUE : BLUE_DIM);
        int sw = f.width("Save");
        ex.text(f, "Save", saveX + (56 - sw) / 2, saveY + 3, TEXT_1);

        // Render vanilla widgets
        super.extractRenderState(ex, mx, my, delta);

        // Draw color swatches on top of EditBox backgrounds (read fields live, only here)
        if (activeTab == 0 && colorSwatchX > 0) {
            int sc;
            String rv = rField.getValue(), gv = gField.getValue(), bv = bField.getValue();
            if (rv.isEmpty() || gv.isEmpty() || bv.isEmpty()) sc = 0xFF000000 | (settings.portalColor() & 0xFFFFFF);
            else try { sc = 0xFF000000 | (prgb() & 0xFFFFFF); } catch (Exception e) { sc = 0xFF000000 | (settings.portalColor() & 0xFFFFFF); }
            ex.fill(colorSwatchX, colorSwatchY, colorSwatchX + 14, colorSwatchY + 12, sc);
            ex.fill(colorSwatchX - 1, colorSwatchY - 1, colorSwatchX + 15, colorSwatchY + 13, BORDER);
            if (mx >= colorSwatchX && mx <= colorSwatchX + 14 && my >= colorSwatchY && my <= colorSwatchY + 12)
                ex.fill(colorSwatchX, colorSwatchY, colorSwatchX + 14, colorSwatchY + 12, 0x44FFFFFF);
        } else if (activeTab == 1) {
            for (int di = 0; di < 4; di++) {
                if (dimSwatchX[di] <= 0) continue;
                EditBox[] flds = switch (di) { case 0 -> new EditBox[]{skyRField, skyGField, skyBField}; case 1 -> new EditBox[]{fogRField, fogGField, fogBField}; case 2 -> new EditBox[]{ambRField, ambGField, ambBField}; default -> new EditBox[]{cloudRField, cloudGField, cloudBField}; };
                int dc = colorFromFields(flds[0], flds[1], flds[2]);
                ex.fill(dimSwatchX[di], dimSwatchY[di], dimSwatchX[di] + 12, dimSwatchY[di] + 10, 0xFF000000 | dc);
                boolean hov = mx >= dimSwatchX[di] && mx <= dimSwatchX[di] + 12 && my >= dimSwatchY[di] && my <= dimSwatchY[di] + 10;
                ex.fill(dimSwatchX[di] - 1, dimSwatchY[di] - 1, dimSwatchX[di] + 13, dimSwatchY[di] + 11, hov ? 0xFFFFFFFF : BORDER);
            }
        }

        // Overlays
        renderDropdown(ex, f, mx, my);
        if ("color".equals(openDropdown)) renderColorPicker(ex, f, mx, my);
        if (activeTab == 2) renderManageTab(ex, f, mx, my);
    }

    // ==================== SIDEBAR ====================

    private void renderSidebarTab(GuiGraphicsExtractor ex, Font f, int sx, int sy, int tab, String icon, String label) {
        boolean on = activeTab == tab;
        ex.fill(sx, sy, sx + SIDEBAR_W, sy + TAB_H, on ? 0xFF1A2A3A : 0xFF0C0C14);
        if (on) ex.fill(sx, sy, sx + 3, sy + TAB_H, BLUE);
        ex.text(f, icon, sx + (SIDEBAR_W - f.width(icon)) / 2, sy + 8, on ? TEXT_1 : TEXT_2);
        ex.text(f, label, sx + (SIDEBAR_W - f.width(label)) / 2, sy + 26, on ? TEXT_ACC : TEXT_DIM);
    }

    // ==================== PORTAL TAB ====================

    private int renderPortalContent(GuiGraphicsExtractor ex, Font f, int cx, int y, int cw, int mx, int my) {
        LC l = new LC(cx, y, cw);

        secH(ex, f, l, "BASIC");
        ex.text(f, "Name", l.x + 2, l.y + 3, TEXT_2);
        l.pos(nameField, 44, l.w - 46); l.nr();

        ex.text(f, "Frame", l.x + 2, l.y + 3, TEXT_2);
        l.pos(frameBtn, 44, l.w - 46); l.nr();

        ex.text(f, "Size", l.x + 2, l.y + 3, TEXT_2);
        l.pos(widthField, 44, 42); l.pos(heightField, 90, 42);
        l.pos(orientationBtn, 138, Math.min(118, l.w - 140)); l.nr();

        secH(ex, f, l, "VISUAL");
        ex.text(f, "Color", l.x + 2, l.y + 3, TEXT_2);
        colorSwatchX = l.x + 44; colorSwatchY = l.y + 2;
        l.pos(rField, 62, 34); l.pos(gField, 100, 34); l.pos(bField, 138, 34); l.nr();

        ex.text(f, "Particle", l.x + 2, l.y + 3, TEXT_2);
        l.pos(particleBtn, 52, l.w - 54); l.nr();

        secH(ex, f, l, "RULES");
        ex.text(f, "Target", l.x + 2, l.y + 3, TEXT_2);
        l.pos(targetBtn, 48, l.w - 50); l.nr();

        ex.text(f, "Weather", l.x + 2, l.y + 3, TEXT_2);
        l.pos(weatherBtn, 56, l.w - 58); l.nr();

        // DayNight, Mobs, Sounds toggle row
        ex.text(f, "Rules", l.x + 2, l.y + 3, TEXT_2);
        renderToggle(ex, f, l.x + 44, l.y, 66, "Day: " + onOff(tDayNight), tDayNight, mx, my, 0);
        renderToggle(ex, f, l.x + 114, l.y, 52, "Mob: " + onOff(tMobs), tMobs, mx, my, 1);
        renderToggle(ex, f, l.x + 170, l.y, 66, "Snd: " + onOff(tSounds), tSounds, mx, my, 2);
        l.nr();

        secH(ex, f, l, "SHARE");
        ex.text(f, "Code", l.x + 2, l.y + 3, TEXT_2);
        l.pos(shareCodeField, 44, l.w - 126); l.pos(copyBtn, l.w - 80, 36); l.pos(pasteBtn, l.w - 42, 42); l.nr();

        ex.fill(l.x, l.y, l.x + l.w, l.y + 1, BLUE_DIM);
        ex.text(f, "Right-click lighter on a valid frame to bind", l.x + 4, l.y + 5, TEXT_DIM);

        return l.y;
    }

    // ==================== DIMENSION TAB ====================

    private int[] secY = new int[4];
    // Toggle tracking: store bounds for click detection
    private static final int MAX_TOGGLES = 40;
    private final int[] togX = new int[MAX_TOGGLES], togY = new int[MAX_TOGGLES];
    private final int[] togW = new int[MAX_TOGGLES], togH = new int[MAX_TOGGLES];
    private final boolean[] togIs = new boolean[MAX_TOGGLES]; // which toggle (index into fields)
    private int togCount;
    // Toggle field ids: 0=dayNight,1=mobs,2=sounds,3=ores,4=structs,5=smooth,
    // 6=ceiling,7=skylight,8=ultrawarm,9=pvp,10=fall,11=fire,12=respawn,
    // 13=keepInv,14=beds,15=natSpawn,16=caves

    private int renderDimensionContent(GuiGraphicsExtractor ex, Font f, int cx, int y, int cw, int mx, int my) {
        LC l = new LC(cx, y, cw);
        boolean math = "MATH".equals(dimConfig.getTerrainType());

        // --- IDENTITY ---
        renderSecHeader(ex, f, l.x, l.y, l.w, 0, "IDENTITY");
        secY[0] = l.y;
        l.y += 16;
        if (dimSectionOpen[0]) {
            ex.text(f, "ID", l.x + 2, l.y + 3, TEXT_2);
            l.pos(dimIdField, 28, l.w - 30); l.nr();
            ex.text(f, "Name", l.x + 2, l.y + 3, TEXT_2);
            l.pos(dimNameField, 40, l.w - 42); l.nr();
        } else { l.hide(dimIdField); l.hide(dimNameField); }
        l.y += 2;

        // --- TERRAIN ---
        renderSecHeader(ex, f, l.x, l.y, l.w, 1, "TERRAIN");
        secY[1] = l.y;
        l.y += 16;
        if (dimSectionOpen[1]) {
            ex.text(f, "Type", l.x + 2, l.y + 3, TEXT_2);
            l.pos(terrainBtn, 38, l.w - 40); l.nr();
            ex.text(f, "Sea Lv", l.x + 2, l.y + 3, TEXT_2);
            l.pos(seaLevelField, 46, 40);
            ex.text(f, "Biome", l.x + 92, l.y + 3, TEXT_2);
            l.pos(biomeBtn, 128, l.w - 130); l.nr();
            ex.text(f, "Surface", l.x + 2, l.y + 3, TEXT_2);
            l.pos(surfaceBlockBtn, 52, l.w - 54); l.nr();
            ex.text(f, "Under", l.x + 2, l.y + 3, TEXT_2);
            l.pos(undergroundBlockBtn, 52, l.w - 54); l.nr();
            ex.text(f, "Fluid", l.x + 2, l.y + 3, TEXT_2);
            l.pos(fluidBlockBtn, 52, l.w - 54); l.nr();

            if (math) {
                ex.text(f, "Formula", l.x + 2, l.y + 3, TEXT_2);
                l.pos(formulaField, 50, l.w - 108);
                l.pos(presetBtn, l.w - 56, 54); l.nr();

                if (!formulaField.getValue().equals(lastFormulaText)) {
                    lastFormulaText = formulaField.getValue();
                    try { com.cukkoo.portals_dimensions.math.MathExpression.compile(lastFormulaText); formulaError = null; }
                    catch (Exception e) { formulaError = friendlyFormulaError(e.getMessage()); }
                    formulaSliceY = dimConfig.getSeaLevel();
                }
                if (formulaError != null) {
                    ex.text(f, formulaError.length() > 42 ? formulaError.substring(0, 40) + ".." : formulaError, l.x + 2, l.y + 2, RED);
                    l.nr();
                } else {
                    ex.text(f, "Vars: x,z" + (formulaField.getValue().contains("y") ? ",y" : "") + " | sin,cos,noise...", l.x + 2, l.y, TEXT_DIM);
                    l.nr();
                }

                // Cave toggles
                renderToggle(ex, f, l.x + 2, l.y, 60, "Caves: " + onOff(tCaves), tCaves, mx, my, 16);
                ex.text(f, "Dens", l.x + 68, l.y + 3, TEXT_2);
                l.pos(caveDensityField, 98, 40); l.nr();
                renderToggle(ex, f, l.x + 2, l.y, 86, "Smooth: " + onOff(tSmooth), tSmooth, mx, my, 5);
                l.nr();

                // Formula history
                java.util.List<String> history = com.cukkoo.portals_dimensions.math.FormulaHistory.getAll();
                if (!history.isEmpty()) {
                    ex.text(f, "Hist:", l.x + 2, l.y + 2, TEXT_DIM);
                    int hx = l.x + 36; int hy = l.y;
                    for (int hi = 0; hi < Math.min(history.size(), 6); hi++) {
                        String hf = history.get(hi);
                        String lbl = hf.length() > 18 ? hf.substring(0, 16) + ".." : hf;
                        if (hx + f.width(lbl) + 8 > l.x + l.w) { hy += 12; hx = l.x + 2; }
                        formulaHistoryRects[hi][0] = hx; formulaHistoryRects[hi][1] = hy;
                        formulaHistoryRects[hi][2] = f.width(lbl); formulaHistoryRects[hi][3] = 10;
                        ex.text(f, lbl, hx, hy + 1, 0xFFAAAAFF);
                        hx += f.width(lbl) + 6;
                    }
                    for (int hi = Math.min(history.size(), 6); hi < 6; hi++) formulaHistoryRects[hi][0] = -1;
                    l.nr();
                }
            } else {
                l.hide(formulaField); l.hide(presetBtn); l.hide(caveDensityField);
            }

            renderToggle(ex, f, l.x + 2, l.y, 54, "Ore: " + onOff(tOres), tOres, mx, my, 3);
            renderToggle(ex, f, l.x + 60, l.y, 68, "Struct: " + onOff(tStructs), tStructs, mx, my, 4);
            l.nr();
        } else {
            l.hide(terrainBtn); l.hide(seaLevelField); l.hide(biomeBtn);
            l.hide(surfaceBlockBtn); l.hide(undergroundBlockBtn); l.hide(fluidBlockBtn);
            l.hide(formulaField); l.hide(presetBtn); l.hide(caveDensityField);
        }
        l.y += 2;

        // --- ATMOSPHERE ---
        renderSecHeader(ex, f, l.x, l.y, l.w, 2, "ATMOSPHERE & VISUALS");
        secY[2] = l.y;
        l.y += 16;
        if (dimSectionOpen[2]) {
            colorRow(ex, f, l, "Sky", skyRField, skyGField, skyBField, 0, mx, my);
            colorRow(ex, f, l, "Fog", fogRField, fogGField, fogBField, 1, mx, my);
            ex.text(f, "Dens", l.x + l.w - 76, l.y + 3, TEXT_2);
            l.pos(fogDensityField, l.w - 42, 38); l.nr();
            colorRow(ex, f, l, "Amb", ambRField, ambGField, ambBField, 2, mx, my);
            colorRow(ex, f, l, "Cloud", cloudRField, cloudGField, cloudBField, 3, mx, my);
            renderToggle(ex, f, l.x + 2, l.y, 66, "Ceil: " + onOff(tCeiling), tCeiling, mx, my, 6);
            renderToggle(ex, f, l.x + 72, l.y, 52, "Sky: " + onOff(tSkylight), tSkylight, mx, my, 7);
            renderToggle(ex, f, l.x + 128, l.y, 66, "Warm: " + onOff(tUltrawarm), tUltrawarm, mx, my, 8);
            l.nr();
        } else { l.hide(skyRField); l.hide(skyGField); l.hide(skyBField);
                 l.hide(fogRField); l.hide(fogGField); l.hide(fogBField);
                 l.hide(fogDensityField); l.hide(ambRField); l.hide(ambGField); l.hide(ambBField);
                 l.hide(cloudRField); l.hide(cloudGField); l.hide(cloudBField); }
        l.y += 2;

        // --- RULES ---
        renderSecHeader(ex, f, l.x, l.y, l.w, 3, "RULES");
        secY[3] = l.y;
        l.y += 16;
        if (dimSectionOpen[3]) {
            renderToggle(ex, f, l.x + 2, l.y, 54, "Day: " + onOff(tDayNight), tDayNight, mx, my, 0);
            ex.text(f, "Time", l.x + 60, l.y + 3, TEXT_2);
            l.pos(timeField, 88, 36);
            renderToggle(ex, f, l.x + 130, l.y, 50, "Mob: " + onOff(tMobs), tMobs, mx, my, 1);
            renderToggle(ex, f, l.x + 184, l.y, 54, "Snd: " + onOff(tSounds), tSounds, mx, my, 2);
            l.nr();

            ex.text(f, "Weather", l.x + 2, l.y + 3, TEXT_2);
            l.pos(weatherBtn, 56, 110); l.nr();

            ex.text(f, "Grav", l.x + 2, l.y + 3, TEXT_2);
            l.pos(gravityField, 36, 40);
            ex.text(f, "Scale", l.x + 82, l.y + 3, TEXT_2);
            l.pos(scaleField, 116, 40);
            ex.text(f, "Light", l.x + 162, l.y + 3, TEXT_2);
            l.pos(lightField, 194, 36); l.nr();

            renderToggle(ex, f, l.x + 2, l.y, 44, "PvP: " + onOff(tPvp), tPvp, mx, my, 9);
            renderToggle(ex, f, l.x + 50, l.y, 46, "Fall: " + onOff(tFall), tFall, mx, my, 10);
            renderToggle(ex, f, l.x + 100, l.y, 42, "Fire: " + onOff(tFire), tFire, mx, my, 11);
            l.nr();

            renderToggle(ex, f, l.x + 2, l.y, 56, "Resp: " + onOff(tRespawn), tRespawn, mx, my, 12);
            renderToggle(ex, f, l.x + 62, l.y, 52, "Keep: " + onOff(tKeepInv), tKeepInv, mx, my, 13);
            renderToggle(ex, f, l.x + 118, l.y, 44, "Bed: " + onOff(tBeds), tBeds, mx, my, 14);
            renderToggle(ex, f, l.x + 166, l.y, 52, "Nat: " + onOff(tNatSpawn), tNatSpawn, mx, my, 15);
            l.nr();
        } else { l.hide(timeField); l.hide(weatherBtn); l.hide(gravityField); l.hide(scaleField); l.hide(lightField); }
        l.y += 2;

        // Create button
        ex.fill(l.x, l.y, l.x + l.w, l.y + 1, BLUE_DIM);
        l.y += 2;
        l.pos(createDimBtn, 0, l.w);
        l.nr(); l.y += 2;

        return l.y;
    }

    // ==================== SECTION HELPERS ====================

    private void secH(GuiGraphicsExtractor ex, Font f, LC l, String text) {
        ex.fill(l.x, l.y, l.x + l.w, l.y + 1, BLUE_DIM);
        ex.text(f, text, l.x + 2, l.y + 4, TEXT_ACC);
        l.y += 12;
    }

    private void renderSecHeader(GuiGraphicsExtractor ex, Font f, int x, int y, int w, int idx, String text) {
        boolean open = dimSectionOpen[idx];
        ex.fill(x, y, x + w, y + 14, BG_CARD_HD);
        ex.fill(x, y, x + 3, y + 14, open ? BLUE : BLUE_DIM);
        ex.text(f, (open ? "▼ " : "▶ ") + text, x + 8, y + 2, open ? TEXT_ACC : TEXT_2);
    }

    private void colorRow(GuiGraphicsExtractor ex, Font f, LC l, String label, EditBox r, EditBox g, EditBox b, int dimColorIdx, int mx, int my) {
        ex.text(f, label, l.x + 2, l.y + 3, TEXT_2);
        if (dimColorIdx >= 0 && dimColorIdx < 4) {
            dimSwatchX[dimColorIdx] = l.x + 38; dimSwatchY[dimColorIdx] = l.y + 3;
        }
        l.pos(r, 56, 34); l.pos(g, 94, 34); l.pos(b, 132, 34); l.nr();
    }

    private void renderToggle(GuiGraphicsExtractor ex, Font f, int x, int y, int w, String text, boolean on, int mx, int my, int tid) {
        boolean hov = mx >= x && mx <= x + w && my >= y && my <= y + ROW_H - 2;
        int bg = on ? (hov ? BLUE : BLUE_DARK) : (hov ? BG_BTN_HOV : BG_BTN);
        ex.fill(x, y, x + w, y + ROW_H - 2, bg);
        if (on) ex.fill(x, y, x + 2, y + ROW_H - 2, BLUE);
        int tw = f.width(text);
        ex.text(f, text, x + (w - tw) / 2, y + 3, on ? TEXT_1 : TEXT_2);
        // Register for click detection (store by toggle id)
        if (tid >= 0 && tid < MAX_TOGGLES) { togX[tid] = x; togY[tid] = y; togW[tid] = w; togH[tid] = ROW_H - 2; if (tid >= togCount) togCount = tid + 1; }
    }

    private boolean handleToggleClick(double mx, double my) {
        for (int i = 0; i < togCount; i++) {
            if (togW[i] <= 0) continue;
            if (mx >= togX[i] && mx <= togX[i] + togW[i] && my >= togY[i] && my <= togY[i] + togH[i]) {
                setToggleState(i, !getToggleState(i));
                syncToggleStateToConfig();
                return true;
            }
        }
        return false;
    }

    // ==================== FORMULA PREVIEW ====================

    private void renderFormulaPreview(GuiGraphicsExtractor ex, int px, int py, int availW, int availH) {
        String formulaText = formulaField.getValue();
        if (formulaText.isBlank()) return;

        com.cukkoo.portals_dimensions.math.MathExpression.CompiledExpression expr;
        try { expr = com.cukkoo.portals_dimensions.math.MathExpression.compile(formulaText); }
        catch (Exception e) { return; }

        boolean is3D = expr.is3D();
        boolean hasZ = formulaText.contains("z");
        int size = Math.min(availW - 30, availH - 16);
        if (size < 32) return;
        int samples = 40;
        double scale = 1.8;

        double[][] heights = new double[samples][samples];
        double minH = Double.MAX_VALUE, maxH = -Double.MAX_VALUE;
        boolean hasNaN = false;

        for (int sx = 0; sx < samples; sx++) {
            for (int sz = 0; sz < samples; sz++) {
                double wx = (sx - samples / 2.0) * scale;
                double wz = (sz - samples / 2.0) * scale;
                double h;
                if (is3D) h = expr.eval3d(wx, formulaSliceY, wz);
                else h = expr.eval(wx, wz);
                if (!Double.isFinite(h)) { h = 0; hasNaN = true; }
                heights[sx][sz] = h;
                if (h < minH) minH = h;
                if (h > maxH) maxH = h;
            }
        }

        double range = maxH - minH;
        if (range < 1) range = 1;
        int cellSize = Math.max(1, size / samples);

        // Background
        ex.fill(px - 1, py - 1, px + size + 1, py + size + 1, BORDER);
        ex.fill(px, py, px + size, py + size, 0xFF000000);

        // If formula has no Z and is not 3D, render 1D line graph
        if (!hasZ && !is3D) {
            renderLineGraph(ex, px, py, size, heights, samples);
        } else {
            // 2D heatmap
            for (int sx = 0; sx < samples; sx++) {
                for (int sz = 0; sz < samples; sz++) {
                    double t = (heights[sx][sz] - minH) / range;
                    t = Math.clamp(t, 0, 1);
                    int c = heightToColor(t);
                    int cx = px + sx * cellSize;
                    int cy = py + sz * cellSize;
                    ex.fill(cx, cy, cx + cellSize, cy + cellSize, c);
                }
            }

            // Sea level contour line
            double sea = dimConfig.getSeaLevel();
            if (sea >= minH && sea <= maxH) {
                double seaT = (sea - minH) / range;
                int seaY = py + (int)((1 - seaT) * size);
                if (seaY > py && seaY < py + size) {
                    for (int dotX = px; dotX < px + size; dotX += 3) {
                        ex.fill(dotX, seaY, Math.min(dotX + 2, px + size), seaY + 1, 0x88FFFFFF);
                    }
                }
            }
        }

        // Legend bar
        int legX = px + size + 3;
        for (int i = 0; i < size; i++) {
            double t = 1.0 - (double) i / size;
            int c = heightToColor(t);
            ex.fill(legX, py + i, legX + 4, py + i + 1, c);
        }

        Font f = minecraft.font;
        ex.text(f, String.format("%.0f", maxH), legX + 5, py, TEXT_DIM);
        ex.text(f, String.format("%.0f", minH), legX + 5, py + size - 8, TEXT_DIM);
        if (dimConfig.getSeaLevel() >= minH && dimConfig.getSeaLevel() <= maxH) {
            double seaT = (dimConfig.getSeaLevel() - minH) / range;
            int seaLabelY = py + (int)((1 - seaT) * size) - 4;
            ex.text(f, "sea:" + dimConfig.getSeaLevel(), legX + 5, Math.clamp(seaLabelY, py, py + size - 8), 0xFF88AACC);
        }

        // Axis labels + slice label
        String label = is3D ? "3D slice Y=" + formulaSliceY : "2D height";
        ex.text(f, label, px + 2, py + size + 2, TEXT_DIM);

        if (is3D) {
            // Y-level adjustment buttons
            int adjY = py + size + 1;
            boolean upHov = false, dnHov = false; // mouse check done in click handler
            ex.fill(px + size - 30, adjY, px + size - 16, adjY + 8, BG_BTN);
            ex.text(f, "▲", px + size - 28, adjY + 0, TEXT_2);
            ex.fill(px + size - 14, adjY, px + size, adjY + 8, BG_BTN);
            ex.text(f, "▼", px + size - 12, adjY + 0, TEXT_2);
        }

        ex.text(f, "X→", px + size / 2 - 4, py + size + 2, TEXT_DIM);
        ex.text(f, "↑Z", px - 2, py + size / 2 - 6, TEXT_DIM);

        if (hasNaN) {
            ex.text(f, "⚠ NaN/inf in range", px + 2, py + 1, RED);
        }
    }

    private void renderLineGraph(GuiGraphicsExtractor ex, int px, int py, int size, double[][] heights, int samples) {
        ex.fill(px, py, px + size, py + size, 0xFF000000);
        // Y-axis reference
        ex.fill(px, py, px + 1, py + size, 0xFF333345);
        ex.fill(px, py + size / 2, px + size, py + size / 2 + 1, 0xFF333345);

        // Find min/max from heights[0..samples-1][0] (column 0 = z=0 slice)
        double minH = Double.MAX_VALUE, maxH = -Double.MAX_VALUE;
        for (int sx = 0; sx < samples; sx++) {
            double h = heights[sx][samples/2];
            if (Double.isFinite(h)) { if (h < minH) minH = h; if (h > maxH) maxH = h; }
        }
        if (maxH - minH < 1) { maxH = minH + 1; }
        double range = maxH - minH;

        // Plot line
        for (int sx = 0; sx < samples - 1; sx++) {
            double h0 = heights[sx][samples/2];
            double h1 = heights[sx+1][samples/2];
            double t0 = Math.clamp((h0 - minH) / range, 0, 1);
            double t1 = Math.clamp((h1 - minH) / range, 0, 1);
            int x0 = px + sx * (size / samples);
            int y0 = py + (int)((1 - t0) * size);
            int x1 = px + (sx + 1) * (size / samples);
            int y1 = py + (int)((1 - t1) * size);
            // Simple line segment
            drawLine(ex, x0, y0, x1, y1, 0xFF5BA4E6);
        }

        Font f = minecraft.font;
        ex.text(f, String.format("%.0f", maxH), px + 2, py + 2, TEXT_DIM);
        ex.text(f, String.format("%.0f", minH), px + 2, py + size - 8, TEXT_DIM);
    }

    private void drawLine(GuiGraphicsExtractor ex, int x0, int y0, int x1, int y1, int color) {
        // Simple Bresenham for short lines
        int dx = Math.abs(x1 - x0), dy = -Math.abs(y1 - y0);
        int sx2 = x0 < x1 ? 1 : -1, sy2 = y0 < y1 ? 1 : -1;
        int err = dx + dy;
        while (true) {
            ex.fill(x0, y0, x0 + 1, y0 + 1, color);
            if (x0 == x1 && y0 == y1) break;
            int e2 = 2 * err;
            if (e2 >= dy) { err += dy; x0 += sx2; }
            if (e2 <= dx) { err += dx; y0 += sy2; }
        }
    }

    // ==================== HEIGHT TO COLOR ====================

    private static int heightToColor(double t) {
        // Deep ocean -> beach -> lowland -> highland -> mountain -> peak
        if (t < 0.15) { double s = t / 0.15; return rgb((int)(10+s*10), (int)(20+s*80), (int)(100+s*70)); }
        else if (t < 0.30) { double s = (t-0.15)/0.15; return rgb((int)(20+s*40), (int)(100+s*80), (int)(170+s*30)); }
        else if (t < 0.45) { double s = (t-0.30)/0.15; return rgb((int)(60+s*180), (int)(180+s*40), (int)(200-s*100)); }
        else if (t < 0.60) { double s = (t-0.45)/0.15; return rgb((int)(240-s*140), (int)(220-s*90), (int)(100-s*40)); }
        else if (t < 0.80) { double s = (t-0.60)/0.20; return rgb((int)(100+s*80), (int)(130-s*40), (int)(60-s*20)); }
        else { double s = (t-0.80)/0.20; return rgb((int)(180+s*75), (int)(90+s*165), (int)(40+s*215)); }
    }

    private static int rgb(int r, int g, int b) {
        return 0xFF000000 | (Math.clamp(r,0,255)<<16) | (Math.clamp(g,0,255)<<8) | Math.clamp(b,0,255);
    }

    // ==================== DROPDOWN ====================

    private void renderDropdown(GuiGraphicsExtractor ex, Font f, int mx, int my) {
        if (openDropdown == null || openDropdown.equals("color")) return;
        List<String> items = getDropdownItems(openDropdown);
        String cur = getDropdownCurrent(openDropdown);
        Button btn = getDropdownButton(openDropdown);
        if (items.isEmpty() || btn == null) return;

        int dx = btn.getX(), dy = btn.getY() + btn.getHeight();
        int dw = Math.max(btn.getWidth(), 110);
        int itemH = 16, maxVis = Math.min(items.size(), DD_VISIBLE);
        int maxSc = Math.max(0, items.size() - maxVis);
        if (ddScroll > maxSc) ddScroll = maxSc;
        if (ddScroll < 0) ddScroll = 0;
        int dropH = maxVis * itemH;

        ex.fill(dx - 1, dy - 1, dx + dw + 1, dy + dropH + 2, BLUE_DIM);
        ex.fill(dx, dy, dx + dw, dy + dropH + 1, BG_DD);

        int end = Math.min(items.size(), ddScroll + maxVis);
        for (int i = ddScroll; i < end; i++) {
            int iy = dy + 1 + (i - ddScroll) * itemH;
            String item = items.get(i);
            boolean sel = item.equals(cur);
            boolean hov = mx >= dx + 1 && mx <= dx + dw - 1 && my >= iy && my <= iy + itemH;
            ex.fill(dx + 1, iy, dx + dw - 1, iy + itemH, sel ? BG_DD_SEL : (hov ? BG_DD_HOV : 0));
            if ("frame".equals(openDropdown)) {
                var block = net.minecraft.core.registries.BuiltInRegistries.BLOCK
                    .getValue(net.minecraft.resources.Identifier.parse(item));
                if (block != null && block.asItem() != Items.AIR)
                    ex.fakeItem(new ItemStack(block.asItem()), dx + 8, iy);
                ex.text(f, shortName(item), dx + 20, iy + 3, sel ? TEXT_ACC : TEXT_1);
            } else {
                ex.text(f, shortName(item), dx + 5, iy + 3, sel ? TEXT_ACC : TEXT_1);
            }
        }
        if (maxSc > 0) {
            int sbX = dx + dw - 3;
            float tH = Math.max(10, dropH * (float) maxVis / items.size());
            float tY = dy + 1 + (dropH - tH) * ((float) ddScroll / maxSc);
            ex.fill(sbX, dy + 1, sbX + 2, dy + dropH + 1, 0xFF101020);
            ex.fill(sbX, (int) tY, sbX + 2, (int) (tY + tH), BLUE);
        }
    }

    // ==================== COLOR PICKER ====================

    private static final int[] COLOR_PRESETS = {
        0x6B3FA0, 0xFF4444, 0x44FF44, 0x4444FF, 0xFFFF44, 0xFF44FF, 0x44FFFF,
        0xFF8844, 0xFF4488, 0x88FF44, 0x44FF88, 0x8844FF, 0xC0D8FF, 0x6A9CFF,
        0x3F76E4, 0x2D1A3E, 0xFF6B6B, 0xFFB347, 0x50C878, 0x4A9EFF,
    };

    private void renderColorPicker(GuiGraphicsExtractor ex, Font f, int mx, int my) {
        int refY = activeDimColor >= 0 && activeDimColor < 4 && dimSwatchY[activeDimColor] > 0 ? dimSwatchY[activeDimColor] : colorSwatchY;
        int px = panelX + CONTENT_X, py = Math.min(refY + 14, panelY + PANEL_H - 142);
        int pw = 200, ph = 140;
        ex.fill(px - 1, py - 1, px + pw + 1, py + ph + 1, BLUE_DIM);
        ex.fill(px, py, px + pw, py + ph, BG_DD);
        ex.fill(px, py, px + pw, py + 14, BG_CARD_HD);
        ex.text(f, "Pick Portal Color", px + 4, py + 2, TEXT_ACC);

        int cx = px + 6, cy = py + 18;
        int cols = 10;
        for (int i = 0; i < COLOR_PRESETS.length; i++) {
            int swX = cx + (i % cols) * 18;
            int swY = cy + (i / cols) * 18;
            ex.fill(swX, swY, swX + 16, swY + 16, 0xFF000000 | (COLOR_PRESETS[i] & 0xFFFFFF));
            if (mx >= swX && mx <= swX + 16 && my >= swY && my <= swY + 16)
                ex.fill(swX - 1, swY - 1, swX + 17, swY + 17, 0xFFFFFFFF);
        }

        // Recent colors
        int rcy = cy + 2 * 18 + 4;
        if (!recentColors.isEmpty()) {
            ex.text(f, "Recent:", cx, rcy + 2, TEXT_2);
            for (int i = 0; i < Math.min(recentColors.size(), 10); i++) {
                int rsX = cx + 42 + i * 18;
                ex.fill(rsX, rcy, rsX + 16, rcy + 16, 0xFF000000 | (recentColors.get(i) & 0xFFFFFF));
                if (mx >= rsX && mx <= rsX + 16 && my >= rcy && my <= rcy + 16)
                    ex.fill(rsX - 1, rcy - 1, rsX + 17, rcy + 17, 0xFFFFFFFF);
            }
        }

        // RGB display (read current values from the active fields)
        int ry = ph - 20;
        String rv, gv, bv;
        if (activeDimColor >= 0 && activeDimColor < 4) {
            rv = switch (activeDimColor) { case 0->skyRField.getValue(); case 1->fogRField.getValue(); case 2->ambRField.getValue(); default->cloudRField.getValue(); };
            gv = switch (activeDimColor) { case 0->skyGField.getValue(); case 1->fogGField.getValue(); case 2->ambGField.getValue(); default->cloudGField.getValue(); };
            bv = switch (activeDimColor) { case 0->skyBField.getValue(); case 1->fogBField.getValue(); case 2->ambBField.getValue(); default->cloudBField.getValue(); };
        } else {
            rv = rField.getValue(); gv = gField.getValue(); bv = bField.getValue();
        }
        ex.text(f, "R", px + 4, py + ry + 3, RED);
        ex.fill(px + 16, py + ry, px + 52, py + ry + 16, BG_FIELD);
        ex.text(f, rv, px + 18, py + ry + 3, TEXT_1);
        ex.text(f, "G", px + 56, py + ry + 3, GREEN);
        ex.fill(px + 68, py + ry, px + 104, py + ry + 16, BG_FIELD);
        ex.text(f, gv, px + 70, py + ry + 3, TEXT_1);
        ex.text(f, "B", px + 108, py + ry + 3, 0xFF4488FF);
        ex.fill(px + 120, py + ry, px + 156, py + ry + 16, BG_FIELD);
        ex.text(f, bv, px + 122, py + ry + 3, TEXT_1);
    }

    // ==================== MANAGE TAB ====================

    private void renderManageTab(GuiGraphicsExtractor ex, Font f, int mx, int my) {
        int x = panelX + CONTENT_X, y = panelY + CONTENT_Y + 24;
        int listW = CONTENT_W, rowH = 22, headerH = 14;
        int listH = CONTENT_H - 24;

        ex.fill(x - 1, y - 1, x + listW + 1, y + listH + 1, BORDER);
        ex.fill(x, y, x + listW, y + headerH, BG_CARD_HD);
        ex.text(f, "Manage Dimensions", x + 6, y + 2, TEXT_ACC);

        int impX = x + listW - 50, impW = 44;
        boolean impHov = mx >= impX && mx <= impX + impW && my >= y && my <= y + headerH;
        ex.fill(impX, y + 1, impX + impW, y + headerH - 1, impHov ? BLUE : BLUE_DARK);
        ex.text(f, "Import", impX + 4, y + 2, TEXT_1);

        int listY = y + headerH + 2, availH = listH - headerH - 2;
        if (knownDimensions.isEmpty()) {
            ex.text(f, "No dimensions yet. Create one in the Dimension tab.", x + 8, listY + 20, TEXT_DIM);
            return;
        }

        int visibleRows = availH / rowH;
        int maxScroll = Math.max(0, knownDimensions.size() - visibleRows);
        if (manageScrollOffset > maxScroll) manageScrollOffset = maxScroll;
        if (manageScrollOffset < 0) manageScrollOffset = 0;

        int btnW = 22, delW = 26, btnsTotal = btnW * 2 + delW + 8;

        for (int i = manageScrollOffset; i < Math.min(knownDimensions.size(), manageScrollOffset + visibleRows); i++) {
            int rowY = listY + (i - manageScrollOffset) * rowH;
            String dimId = knownDimensions.get(i);
            String fullId = "portals_dimensions:" + dimId;
            boolean isTarget = dimId.equals(settings.targetDimension()) || fullId.equals(settings.targetDimension());

            int nameW = listW - btnsTotal - 12;
            boolean nameHov = mx >= x + 4 && mx <= x + 4 + nameW && my >= rowY && my <= rowY + rowH;
            ex.fill(x + 4, rowY, x + 4 + nameW, rowY + rowH, isTarget ? 0xFF1A3A5C : (nameHov ? BG_BTN_HOV : 0));
            if (isTarget) ex.fill(x + 4, rowY, x + 7, rowY + rowH, BLUE);

            String display = f.plainSubstrByWidth(dimId, nameW - 44);
            ex.text(f, display, x + 12, rowY + 4, isTarget ? TEXT_ACC : (nameHov ? TEXT_1 : TEXT_2));
            if (isTarget) ex.text(f, "active", x + nameW - 40, rowY + 4, TEXT_ACC);

            int cloneX = x + listW - btnsTotal - 4;
            boolean cloneHov = mx >= cloneX && mx <= cloneX + btnW && my >= rowY + 2 && my <= rowY + rowH - 2;
            ex.fill(cloneX, rowY + 2, cloneX + btnW, rowY + rowH - 2, cloneHov ? 0xFF336644 : 0xFF224422);
            ex.text(f, "C", cloneX + (btnW - 4) / 2, rowY + 4, GREEN);

            int expX = cloneX + btnW + 2;
            boolean expHov = mx >= expX && mx <= expX + btnW && my >= rowY + 2 && my <= rowY + rowH - 2;
            ex.fill(expX, rowY + 2, expX + btnW, rowY + rowH - 2, expHov ? 0xFF446688 : 0xFF334466);
            ex.text(f, "E", expX + (btnW - 4) / 2, rowY + 4, TEXT_ACC);

            int delX = expX + btnW + 2;
            boolean delHov = mx >= delX && mx <= delX + delW && my >= rowY + 2 && my <= rowY + rowH - 2;
            ex.fill(delX, rowY + 2, delX + delW, rowY + rowH - 2, delHov ? 0xDDCC3333 : 0xDD883333);
            ex.text(f, "Del", delX + (delW - f.width("Del")) / 2, rowY + 4, TEXT_1);
        }

        if (maxScroll > 0) {
            int sbX = x + listW + 1;
            float tH = Math.max(20, availH * (float) availH / (knownDimensions.size() * rowH));
            float tY = listY + (availH - tH) * ((float) manageScrollOffset / maxScroll);
            ex.fill(sbX, listY, sbX + 4, listY + availH, 0xFF101020);
            ex.fill(sbX + 1, (int) tY, sbX + 3, (int) (tY + tH), 0xFF5555AA);
        }

        if (confirmationText != null && System.currentTimeMillis() < confirmationExpireTime) {
            int ctY = y + listH - 12;
            ex.fill(x, ctY - 2, x + listW, ctY + 12, 0xDD080812);
            ex.text(f, confirmationText, x + 6, ctY, 0xFF88CCAA);
        }
    }

    // ==================== MOUSE INPUT ====================

    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean grabbed) {
        double mx = event.x(), my = event.y();

        // Save button
        int saveX = panelX + PANEL_W - 68, saveY = panelY + PANEL_H - 22;
        if (mx >= saveX && mx <= saveX + 56 && my >= saveY && my <= saveY + 16) {
            saveSettings(); return true;
        }

        // Sidebar
        int sx = panelX + SIDEBAR_X, sy = panelY + SIDEBAR_Y + 24;
        for (int t = 0; t < 3; t++) {
            int ty = sy + t * (TAB_H + 3);
            if (mx >= sx && mx <= sx + SIDEBAR_W && my >= ty && my <= ty + TAB_H) {
                switchTab(t); return true;
            }
        }

        // Section headers (Dimension tab)
        if (activeTab == 1) {
            for (int s = 0; s < 4; s++) {
                int hy = secY[s];
                if (hy > 0 && mx >= panelX + CONTENT_X && mx <= panelX + CONTENT_X + CONTENT_W && my >= hy && my <= hy + 14) {
                    dimSectionOpen[s] = !dimSectionOpen[s]; return true;
                }
            }
        }

        // Color swatch (Portal tab)
        if (activeTab == 0 && event.button() == 0) {
            if (mx >= colorSwatchX && mx <= colorSwatchX + 14 && my >= colorSwatchY && my <= colorSwatchY + 12) {
                activeDimColor = -1; toggleDD("color"); return true;
            }
        }
        // Color swatch (Dimension tab - Sky/Fog/Amb/Cloud)
        if (activeTab == 1 && event.button() == 0) {
            for (int di = 0; di < 4; di++) {
                if (dimSwatchX[di] > 0 && mx >= dimSwatchX[di] && mx <= dimSwatchX[di] + 12 && my >= dimSwatchY[di] && my <= dimSwatchY[di] + 10) {
                    activeDimColor = di; toggleDD("color"); return true;
                }
            }
        }

        // Color picker — consume ALL clicks inside picker bounds
        if ("color".equals(openDropdown)) {
            if (handleColorPickerClick(mx, my)) return true;
            int refY = activeDimColor >= 0 && activeDimColor < 4 && dimSwatchY[activeDimColor] > 0 ? dimSwatchY[activeDimColor] : colorSwatchY;
            int pickerPx = panelX + CONTENT_X, pickerPy = Math.min(refY + 14, panelY + PANEL_H - 142);
            if (mx >= pickerPx && mx <= pickerPx + 200 && my >= pickerPy && my <= pickerPy + 140) return true;
        }

        // Dropdown
        if (openDropdown != null && !openDropdown.equals("color") && handleDropdownClick(mx, my)) return true;

        // Formula history
        if (activeTab == 1 && event.button() == 0) {
            java.util.List<String> history = com.cukkoo.portals_dimensions.math.FormulaHistory.getAll();
            for (int hi = 0; hi < 6; hi++) {
                double[] r = formulaHistoryRects[hi];
                if (r[0] < 0 || hi >= history.size()) continue;
                if (mx >= r[0] && mx <= r[0] + r[2] && my >= r[1] && my <= r[1] + r[3]) {
                    formulaField.setValue(history.get(hi)); dimConfig.setFormula(history.get(hi));
                    formulaError = null; lastFormulaText = history.get(hi); formulaSliceY = dimConfig.getSeaLevel();
                    return true;
                }
            }
        }

        // 3D slice Y adjustment
        if (activeTab == 1 && "MATH".equals(dimConfig.getTerrainType()) && formulaError == null && event.button() == 0) {
            int pvx = panelX + PREVIEW_X, pvy = panelY + CONTENT_Y + 24;
            int fpTop = pvy + 4 + Math.min(118, (CONTENT_H - 24) / 2 - 12) + 2 + 12 + 24 + 32 + 16;
            int fpH = (CONTENT_H - 24) - (fpTop - pvy) - 6;
            int size = Math.min(PREVIEW_W - 8 - 30, fpH - 8 - 16);
            int previewPx = pvx + 4, previewPy = fpTop + 16;
            int previewSize = Math.min(PREVIEW_W - 8 - 30, fpH - 8 - 16);
            if (previewSize >= 32) {
                int adjY = previewPy + previewSize + 2;
                if (mx >= previewPx + previewSize - 30 && mx <= previewPx + previewSize - 16 && my >= adjY && my <= adjY + 8) {
                    formulaSliceY = Math.min(320, formulaSliceY + 8); return true;
                }
                if (mx >= previewPx + previewSize - 14 && mx <= previewPx + previewSize && my >= adjY && my <= adjY + 8) {
                    formulaSliceY = Math.max(-64, formulaSliceY - 8); return true;
                }
            }
        }

        // Manage tab
        if (activeTab == 2 && event.button() == 0 && handleManageClick(mx, my)) return true;

        // Toggle buttons (custom rendered)
        if (event.button() == 0 && handleToggleClick(mx, my)) return true;

        if (openDropdown != null) openDropdown = null;
        return super.mouseClicked(event, grabbed);
    }

    private boolean getToggleState(int id) {
        return switch (id) {
            case 0 -> tDayNight; case 1 -> tMobs; case 2 -> tSounds; case 3 -> tOres;
            case 4 -> tStructs; case 5 -> tSmooth; case 6 -> tCeiling; case 7 -> tSkylight;
            case 8 -> tUltrawarm; case 9 -> tPvp; case 10 -> tFall; case 11 -> tFire;
            case 12 -> tRespawn; case 13 -> tKeepInv; case 14 -> tBeds; case 15 -> tNatSpawn;
            case 16 -> tCaves; default -> false;
        };
    }

    private void setToggleState(int id, boolean v) {
        switch (id) {
            case 0 -> tDayNight = v; case 1 -> tMobs = v; case 2 -> tSounds = v;
            case 3 -> tOres = v; case 4 -> tStructs = v; case 5 -> tSmooth = v;
            case 6 -> tCeiling = v; case 7 -> tSkylight = v; case 8 -> tUltrawarm = v;
            case 9 -> tPvp = v; case 10 -> tFall = v; case 11 -> tFire = v;
            case 12 -> tRespawn = v; case 13 -> tKeepInv = v; case 14 -> tBeds = v;
            case 15 -> tNatSpawn = v; case 16 -> tCaves = v;
        }
    }

    private boolean handleDropdownClick(double mx, double my) {
        List<String> items = getDropdownItems(openDropdown);
        Button btn = getDropdownButton(openDropdown);
        if (btn == null || items.isEmpty()) return false;
        int dx = btn.getX(), dy = btn.getY() + btn.getHeight();
        int dw = Math.max(btn.getWidth(), 110);
        int itemH = 16;
        int end = Math.min(items.size(), ddScroll + DD_VISIBLE);
        for (int i = ddScroll; i < end; i++) {
            int iy = dy + 1 + (i - ddScroll) * itemH;
            if (mx >= dx + 1 && mx <= dx + dw - 1 && my >= iy && my <= iy + itemH) {
                applyDropdownSelection(openDropdown, items.get(i));
                openDropdown = null; return true;
            }
        }
        return false;
    }

    private void applyDropdownSelection(String id, String value) {
        switch (id) {
            case "frame" -> { settings = settings.withFrameBlock(value); frameBtn.setMessage(Component.literal("Frame: " + shortName(value))); }
            case "particle" -> { settings = settings.withParticleType(value); particleBtn.setMessage(Component.literal("Particle: " + shortName(value))); }
            case "weather" -> { dimConfig.setWeatherLock(value); settings = settings.withWeatherLock(value); weatherBtn.setMessage(Component.literal("Weather: " + value)); }
            case "target" -> { settings = settings.withTargetDimension(value); targetBtn.setMessage(Component.literal("Target: " + shortName(value))); }
            case "terrain" -> { dimConfig.setTerrainType(value); settings = settings.withTerrainType(value); terrainBtn.setMessage(Component.literal("Terrain: " + value)); switchTab(1); }
            case "biome" -> { dimConfig.setBiomeId(value); settings = settings.withBiomeId(value); biomeBtn.setMessage(Component.literal("Biome: " + shortName(value))); }
            case "surface" -> { dimConfig.setSurfaceBlock(value); surfaceBlockBtn.setMessage(Component.literal("Surface: " + shortName(value))); }
            case "underground" -> { dimConfig.setUndergroundBlock(value); undergroundBlockBtn.setMessage(Component.literal("Under: " + shortName(value))); }
            case "fluid" -> { dimConfig.setFluidBlock(value); fluidBlockBtn.setMessage(Component.literal("Fluid: " + shortName(value))); }
        }
    }

    private boolean handleColorPickerClick(double mx, double my) {
        int refY = activeDimColor >= 0 && activeDimColor < 4 && dimSwatchY[activeDimColor] > 0 ? dimSwatchY[activeDimColor] : colorSwatchY;
        int px = panelX + CONTENT_X, py = Math.min(refY + 14, panelY + PANEL_H - 142);
        int cx = px + 6, cy = py + 18;
        int cols = 10;
        for (int i = 0; i < COLOR_PRESETS.length; i++) {
            int swX = cx + (i % cols) * 18, swY = cy + (i / cols) * 18;
            if (mx >= swX && mx <= swX + 16 && my >= swY && my <= swY + 16) {
                applyPickedColor(COLOR_PRESETS[i]); return true;
            }
        }
        // Recent colors
        int rcy = cy + 2 * 18 + 4;
        for (int i = 0; i < Math.min(recentColors.size(), 10); i++) {
            int rsX = cx + 42 + i * 18;
            if (mx >= rsX && mx <= rsX + 16 && my >= rcy && my <= rcy + 16) {
                applyPickedColor(recentColors.get(i)); return true;
            }
        }
        return false;
    }

    private void applyPickedColor(int c) {
        if (activeDimColor >= 0 && activeDimColor < 4) {
            // Apply to dimension color
            EditBox[] dimFields = switch (activeDimColor) {
                case 0 -> new EditBox[]{skyRField, skyGField, skyBField};
                case 1 -> new EditBox[]{fogRField, fogGField, fogBField};
                case 2 -> new EditBox[]{ambRField, ambGField, ambBField};
                default -> new EditBox[]{cloudRField, cloudGField, cloudBField};
            };
            dimFields[0].setValue(String.valueOf((c >> 16) & 0xFF));
            dimFields[1].setValue(String.valueOf((c >> 8) & 0xFF));
            dimFields[2].setValue(String.valueOf(c & 0xFF));
            syncDimConfigColors();
        } else {
            // Apply to portal color
            settings = settings.withPortalColor(c);
            rField.setValue(String.valueOf((c >> 16) & 0xFF));
            gField.setValue(String.valueOf((c >> 8) & 0xFF));
            bField.setValue(String.valueOf(c & 0xFF));
        }
        if (!recentColors.contains(c)) { recentColors.add(0, c); if (recentColors.size() > 10) recentColors.remove(10); }
        openDropdown = null; activeDimColor = -1;
    }

    private boolean handleManageClick(double mx, double my) {
        int x = panelX + CONTENT_X, y = panelY + CONTENT_Y + 24;
        int listW = CONTENT_W, rowH = 22, headerH = 14;
        int listH = CONTENT_H - 24, listY = y + headerH + 2;
        int availH = listH - headerH - 2;
        int btnW = 22, delW = 26, btnsTotal = btnW * 2 + delW + 8;
        int visibleRows = availH / rowH;

        int impX = x + listW - 50, impW = 44;
        if (mx >= impX && mx <= impX + impW && my >= y && my <= y + headerH) {
            importDimensionFromClipboard(); return true;
        }

        for (int i = manageScrollOffset; i < Math.min(knownDimensions.size(), manageScrollOffset + visibleRows); i++) {
            int rowY = listY + (i - manageScrollOffset) * rowH;
            String dimId = knownDimensions.get(i);
            int cloneX = x + listW - btnsTotal - 4;
            if (mx >= cloneX && mx <= cloneX + btnW && my >= rowY + 2 && my <= rowY + rowH - 2) {
                cloneDimension(dimId); return true;
            }
            int expX = cloneX + btnW + 2;
            if (mx >= expX && mx <= expX + btnW && my >= rowY + 2 && my <= rowY + rowH - 2) {
                exportDimension(dimId); return true;
            }
            int delX = expX + btnW + 2;
            if (mx >= delX && mx <= delX + delW && my >= rowY + 2 && my <= rowY + rowH - 2) {
                knownDimensions.remove(i);
                ClientPlayNetworking.send(new ModNetworking.DeleteDimensionPayload(dimId));
                String fullId = "portals_dimensions:" + dimId;
                if (dimId.equals(settings.targetDimension()) || fullId.equals(settings.targetDimension())) {
                    settings = settings.withTargetDimension("minecraft:overworld");
                    targetBtn.setMessage(Component.literal("Target: " + shortName("minecraft:overworld")));
                    saveSettings();
                    confirmationText = "Dimension deleted, target reset to overworld";
                    confirmationExpireTime = System.currentTimeMillis() + 3000;
                }
                return true;
            }
            int nameW = listW - btnsTotal - 12;
            if (mx >= x + 4 && mx <= x + 4 + nameW && my >= rowY - 1 && my <= rowY + rowH + 1) {
                settings = settings.withTargetDimension(dimId);
                targetBtn.setMessage(Component.literal("Target: " + shortName(dimId)));
                saveSettings();
                confirmationText = "Target set to: " + dimId;
                confirmationExpireTime = System.currentTimeMillis() + 2500;
                return true;
            }
        }
        return false;
    }

    private void cloneDimension(String dimId) {
        DimensionConfig source = com.cukkoo.portals_dimensions.client.ClientDimensionCache.getByPath(dimId);
        if (source == null) { confirmationText = "Cannot clone: config not found locally"; confirmationExpireTime = System.currentTimeMillis() + 3000; return; }
        String newJson = new com.google.gson.Gson().toJson(source);
        DimensionConfig clone = new com.google.gson.Gson().fromJson(newJson, DimensionConfig.class);
        String newId = dimId + "_copy"; int n = 1;
        while (knownDimensions.contains(newId)) { n++; newId = dimId + "_copy" + n; }
        clone.setId(newId);
        ClientPlayNetworking.send(new ModNetworking.CreateDimensionPayload(clone));
        confirmationText = "Cloned to: " + newId; confirmationExpireTime = System.currentTimeMillis() + 3000;
    }

    private void exportDimension(String dimId) {
        DimensionConfig config = com.cukkoo.portals_dimensions.client.ClientDimensionCache.getByPath(dimId);
        if (config == null) { confirmationText = "Cannot export: config not found locally"; confirmationExpireTime = System.currentTimeMillis() + 3000; return; }
        String json = new com.google.gson.GsonBuilder().setPrettyPrinting().create().toJson(config);
        try { net.minecraft.client.Minecraft.getInstance().keyboardHandler.setClipboard(json); confirmationText = "Exported " + dimId + " to clipboard"; confirmationExpireTime = System.currentTimeMillis() + 3000; }
        catch (Exception e) { confirmationText = "Clipboard copy failed"; confirmationExpireTime = System.currentTimeMillis() + 3000; }
    }

    private void importDimensionFromClipboard() {
        try {
            String json = net.minecraft.client.Minecraft.getInstance().keyboardHandler.getClipboard();
            if (json == null || json.isBlank()) { confirmationText = "Clipboard is empty"; confirmationExpireTime = System.currentTimeMillis() + 3000; return; }
            DimensionConfig imported = new com.google.gson.Gson().fromJson(json, DimensionConfig.class);
            if (imported.getId() == null || imported.getId().isEmpty()) { confirmationText = "Invalid dimension JSON"; confirmationExpireTime = System.currentTimeMillis() + 3000; return; }
            String id = imported.getId(); int n = 1;
            while (knownDimensions.contains(id)) { n++; id = imported.getId() + "_" + n; }
            imported.setId(id);
            ClientPlayNetworking.send(new ModNetworking.CreateDimensionPayload(imported));
            confirmationText = "Imported: " + id; confirmationExpireTime = System.currentTimeMillis() + 3000;
        } catch (Exception e) { confirmationText = "Failed to parse JSON from clipboard"; confirmationExpireTime = System.currentTimeMillis() + 3000; }
    }

    @Override
    public boolean mouseScrolled(double mx, double my, double scrollX, double scrollY) {
        if ("color".equals(openDropdown)) return true; // block scroll while picker open
        if (openDropdown != null) { ddScroll -= (int) scrollY; return true; }
        if (activeTab == 2) { manageScrollOffset -= (int) scrollY; return true; }
        int clx = panelX + CONTENT_X, cly = panelY + CONTENT_Y + 24;
        if (mx >= clx && mx <= clx + CONTENT_W && my >= cly && my <= cly + CONTENT_H - 24) {
            scrollOffset -= (int) scrollY * 16; return true;
        }
        return super.mouseScrolled(mx, my, scrollX, scrollY);
    }

    // ==================== HELPERS ====================

    private LighterSettings livePreviewSettings() {
        try {
            int color;
            String rv = rField.getValue(), gv = gField.getValue(), bv = bField.getValue();
            if (rv.isEmpty() || gv.isEmpty() || bv.isEmpty()) color = settings.portalColor();
            else color = prgb();
            return settings.withPortalWidth(clamp(pi(widthField.getValue()),1,20)).withPortalHeight(clamp(pi(heightField.getValue()),1,20)).withPortalColor(color);
        } catch (Exception e) { return settings; }
    }

    private String shortName(String s) { if (s == null) return "none"; int i = s.lastIndexOf(':'); return i >= 0 ? s.substring(i+1) : s; }
    private String onOff(boolean v) { return v ? "ON" : "OFF"; }

    private String friendlyFormulaError(String tech) {
        if (tech == null) return "Unknown error";
        String t = tech.toLowerCase();
        if (t.contains("empty expression")) return "Formula is empty";
        if (t.contains("unexpected character")) return "Invalid character in formula";
        if (t.contains("unknown identifier") || t.contains("unknown function")) return "Unknown function or variable";
        if (t.contains("expected ')'")) return "Missing closing parenthesis ')'";
        if (t.contains("unexpected token")) return "Formula syntax error";
        if (t.contains("division by zero") || t.contains("infinity")) return "Math error (division by zero?)";
        if (tech.length() > 50) return tech.substring(0, 47) + "...";
        return tech;
    }

    private void saveSettings() {
        try { settings = settings.withDisplayName(nameField.getValue()).withPortalWidth(clamp(pi(widthField.getValue()),1,20)).withPortalHeight(clamp(pi(heightField.getValue()),1,20)).withPortalColor(prgb()).withLightLevel(clamp(pi(lightField.getValue()),0,15)).withFixedTime(clamp(pi(timeField.getValue()),0,24000)).withCoordinateScale(clamp(pf(scaleField.getValue()),0.03125f,64.0f)).withGravityMultiplier(clamp(pf(gravityField.getValue()),0.1f,4.0f)); }
        catch (Exception ignored) {}
        syncToggleStateToConfig();
        CustomLighterItem.setSettings(stack, settings);
        ClientPlayNetworking.send(new ModNetworking.SaveSettingsPayload(settings));
    }

    private void syncToggleStateToConfig() {
        settings = settings.withDayNightCycle(tDayNight).withMobSpawning(tMobs).withAmbientSounds(tSounds);
        dimConfig.setDayNightCycle(tDayNight); dimConfig.setMobSpawning(tMobs); dimConfig.setAmbientSounds(tSounds);
        dimConfig.setOreGeneration(tOres); dimConfig.setStructureGeneration(tStructs); dimConfig.setSmoothTerrain(tSmooth);
        dimConfig.setHasCeiling(tCeiling); dimConfig.setHasSkylight(tSkylight); dimConfig.setUltrawarm(tUltrawarm);
        dimConfig.setPvp(tPvp); dimConfig.setFallDamage(tFall); dimConfig.setFireSpread(tFire);
        dimConfig.setRespawnAllowed(tRespawn); dimConfig.setKeepInventory(tKeepInv); dimConfig.setBedWorks(tBeds);
        dimConfig.setNaturalSpawning(tNatSpawn); dimConfig.setCaveGeneration(tCaves);
    }

    private void saveDimConfig() {
        try {
            dimConfig.setId(dimIdField.getValue().toLowerCase()); dimConfig.setDisplayName(dimNameField.getValue());
            dimConfig.setSeaLevel(clamp(pi(seaLevelField.getValue()),0,320)); dimConfig.setFogDensity(clamp(pf(fogDensityField.getValue()),0.0f,1.0f));
            dimConfig.setSkyColor(colorFromFields(skyRField,skyGField,skyBField)); dimConfig.setFogColor(colorFromFields(fogRField,fogGField,fogBField));
            dimConfig.setAmbientLightColor(colorFromFields(ambRField,ambGField,ambBField)); dimConfig.setCloudColor(colorFromFields(cloudRField,cloudGField,cloudBField));
            dimConfig.setLightLevel(clamp(pi(lightField.getValue()),0,15)); dimConfig.setFormula(formulaField.getValue());
            dimConfig.setCaveDensity(clamp(pf(caveDensityField.getValue()),0.01f,0.5f));
            dimConfig.setDayNightCycle(tDayNight); dimConfig.setMobSpawning(tMobs); dimConfig.setAmbientSounds(tSounds);
            dimConfig.setFixedTime(clamp(pi(timeField.getValue()),0,24000));
            dimConfig.setGravityMultiplier(clamp(pf(gravityField.getValue()),0.1f,4.0f));
            dimConfig.setCoordinateScale(clamp(pf(scaleField.getValue()),0.03125f,64.0f));
            com.cukkoo.portals_dimensions.math.FormulaHistory.add(formulaField.getValue());
            syncToggleStateToConfig();
        } catch (Exception ignored) {}
    }

    private int colorFromFields(EditBox r, EditBox g, EditBox b) { return (clamp(pi(r.getValue()),0,255)<<16) | (clamp(pi(g.getValue()),0,255)<<8) | clamp(pi(b.getValue()),0,255); }

    private void refreshAll() {
        nameField.setValue(settings.displayName()); widthField.setValue(String.valueOf(settings.portalWidth())); heightField.setValue(String.valueOf(settings.portalHeight()));
        rField.setValue(String.valueOf((settings.portalColor()>>16)&0xFF)); gField.setValue(String.valueOf((settings.portalColor()>>8)&0xFF)); bField.setValue(String.valueOf(settings.portalColor()&0xFF));
        shareCodeField.setValue(settings.generateShareCode()); dimIdField.setValue(settings.targetDimension().toLowerCase());
        lightField.setValue(String.valueOf(settings.lightLevel())); gravityField.setValue(String.valueOf(settings.gravityMultiplier()));
        scaleField.setValue(String.valueOf(settings.coordinateScale())); timeField.setValue(String.valueOf(settings.fixedTime()));
        frameBtn.setMessage(Component.literal("Frame: "+shortName(settings.frameBlock()))); particleBtn.setMessage(Component.literal("Particle: "+shortName(settings.particleType())));
        weatherBtn.setMessage(Component.literal("Weather: "+settings.weatherLock())); targetBtn.setMessage(Component.literal("Target: "+shortName(settings.targetDimension())));
        terrainBtn.setMessage(Component.literal("Terrain: "+settings.terrainType())); biomeBtn.setMessage(Component.literal("Biome: "+shortName(settings.biomeId())));
        orientationBtn.setMessage(Component.literal("Orient: "+settings.orientation().name()));
    }

    private int pi(String s) { try { return Integer.parseInt(s); } catch (Exception e) { return 0; } }
    private float pf(String s) { try { return Float.parseFloat(s); } catch (Exception e) { return 1f; } }
    private int prgb() { return (clamp(pi(rField.getValue()),0,255)<<16) | (clamp(pi(gField.getValue()),0,255)<<8) | clamp(pi(bField.getValue()),0,255); }
    private int clamp(int v, int mn, int mx) { return Math.max(mn, Math.min(mx, v)); }
    private float clamp(float v, float mn, float mx) { return Math.max(mn, Math.min(mx, v)); }

    // ==================== BUSINESS LOGIC (preserved) ====================

    private List<String> getDropdownItems(String id) {
        return switch (id) {
            case "frame" -> new ArrayList<>(com.cukkoo.portals_dimensions.portal.PortalBuilderLogic.getValidFrameBlocks());
            case "particle" -> List.of("minecraft:portal","minecraft:end_chest","minecraft:enchant","minecraft:flame","minecraft:soul_fire_flame","minecraft:wax_off");
            case "weather" -> List.of("NONE","CLEAR","RAIN","THUNDER");
            case "target" -> { List<String> d = new ArrayList<>(); d.add("minecraft:overworld"); d.add("minecraft:the_nether"); d.add("minecraft:the_end"); d.addAll(knownDimensions); yield d; }
            case "terrain" -> List.of("VOID","FLAT","NORMAL","AMPLIFIED","MATH");
            case "biome" -> List.of("minecraft:plains","minecraft:desert","minecraft:forest","minecraft:taiga","minecraft:swamp","minecraft:jungle","minecraft:badlands","minecraft:savanna","minecraft:snowy_plains","minecraft:dark_forest","minecraft:birch_forest","minecraft:mushroom_fields");
            case "surface" -> List.of("minecraft:grass_block","minecraft:sand","minecraft:red_sand","minecraft:stone","minecraft:snow_block","minecraft:mycelium","minecraft:podzol","minecraft:netherrack","minecraft:end_stone","minecraft:soul_sand");
            case "underground" -> List.of("minecraft:stone","minecraft:deepslate","minecraft:netherrack","minecraft:end_stone","minecraft:sandstone","minecraft:basalt","minecraft:blackstone","minecraft:calcite","minecraft:tuff");
            case "fluid" -> List.of("minecraft:water","minecraft:lava","minecraft:air");
            default -> List.of();
        };
    }

    private String getDropdownCurrent(String id) {
        return switch (id) {
            case "frame" -> settings.frameBlock(); case "particle" -> settings.particleType();
            case "weather" -> dimConfig.getWeatherLock(); case "target" -> settings.targetDimension();
            case "terrain" -> dimConfig.getTerrainType(); case "biome" -> dimConfig.getBiomeId();
            case "surface" -> dimConfig.getSurfaceBlock(); case "underground" -> dimConfig.getUndergroundBlock();
            case "fluid" -> dimConfig.getFluidBlock(); default -> "";
        };
    }

    private Button getDropdownButton(String id) {
        return switch (id) {
            case "frame" -> frameBtn; case "particle" -> particleBtn; case "weather" -> weatherBtn;
            case "target" -> targetBtn; case "terrain" -> terrainBtn; case "biome" -> biomeBtn;
            case "surface" -> surfaceBlockBtn; case "underground" -> undergroundBlockBtn; case "fluid" -> fluidBlockBtn;
            default -> null;
        };
    }

    @Override
    public void onClose() { saveSettings(); super.onClose(); }
    @Override
    public boolean isPauseScreen() { return false; }
}
