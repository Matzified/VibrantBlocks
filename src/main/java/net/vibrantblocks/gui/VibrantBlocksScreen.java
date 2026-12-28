package net.vibrantblocks.gui;

import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.network.chat.Component;
import net.vibrantblocks.compat.VbCompat;
import net.vibrantblocks.compat.VbGui;
import net.vibrantblocks.core.BlockAdjustment;
import net.vibrantblocks.engine.BlockCatalog;
import net.vibrantblocks.engine.VibrantBlocksController;

import java.util.ArrayList;
import java.util.List;
import java.util.Map;

//? if >=26.1 {
import net.minecraft.client.gui.GuiGraphicsExtractor;
//?} else {
/*import net.minecraft.client.gui.GuiGraphics;*/
//?}
//? if >=1.21.9 {
import net.minecraft.client.input.KeyEvent;
import net.minecraft.client.input.MouseButtonEvent;
//?}

/**
 * Two-pane in-game menu for picking blocks and adjusting their saturation and lightness.
 */
public final class VibrantBlocksScreen extends Screen {
    private static final int COL_BACKDROP = 0x58101419;
    private static final int COL_PANEL = 0xF01B2027;
    private static final int COL_PANE = 0xEE14181E;
    private static final int COL_CARD = 0xFF20262E;
    private static final int COL_CARD_DISABLED = 0xFF191D23;
    private static final int COL_BORDER = 0xFF323A46;
    private static final int COL_TEXT = 0xFFEDF2F7;
    private static final int COL_MUTED = 0xFF94A3B8;
    private static final int COL_ACCENT = 0xFF3DDC84;
    private static final int COL_ACCENT_DARK = 0xFF1E4F35;
    private static final int COL_DANGER = 0xFFE05260;
    private static final int COL_BTN = 0xFF2A313C;
    private static final int COL_BTN_HOVER = 0xFF36404E;
    private static final int COL_TRACK = 0xFF101419;

    private static final int PICKER_ROW_H = 26;
    private static final int CARD_H = 68;
    private static final int CARD_GAP = 6;
    private static final int HEADER_H = 38;
    private static final int FOOTER_H = 22;

    private final Screen parent;
    private final VibrantBlocksController controller = VibrantBlocksController.get();

    private EditBox searchBox;
    private BlockCatalog.Filter activeFilter = BlockCatalog.Filter.ALL;
    private List<BlockCatalog.Entry> filteredPicker = List.of();
    private List<String> configuredIds = List.of();

    private double pickerScroll;
    private double cardsScroll;

    private int panelX, panelY, panelW, panelH;
    private int leftX, leftY, leftW, leftH;
    private int pickerListY, pickerListH;
    private int rightX, rightY, rightW, rightH;
    private int cardsListY, cardsListH;

    private int btnGlobalX, btnGlobalY, btnGlobalW, btnGlobalH;
    private int btnResetAllX, btnResetAllY, btnResetAllW, btnResetAllH;
    private int btnDoneX, btnDoneY, btnDoneW, btnDoneH;
    private int[] chipX = new int[3];
    private int[] chipW = new int[3];
    private int chipY, chipH = 16;

    private String draggingBlockId;
    private int draggingKind; // 1 = saturation, 2 = lightness
    private int dragTrackX, dragTrackW;

    public VibrantBlocksScreen(Screen parent) {
        super(Component.literal("VibrantBlocks"));
        this.parent = parent;
    }

    @Override
    protected void init() {
        computeLayout();
        String previous = searchBox != null ? searchBox.getValue() : "";
        searchBox = new EditBox(this.font, leftX + 8, leftY + 20, leftW - 16, 18, Component.literal("Search blocks"));
        searchBox.setMaxLength(80);
        searchBox.setValue(previous);
        searchBox.setHint(Component.literal("Search blocks..."));
        searchBox.setResponder(text -> {
            pickerScroll = 0;
            refreshLists();
        });
        addRenderableWidget(searchBox);
        refreshLists();
    }

    private void computeLayout() {
        panelW = Math.min(this.width - 24, 680);
        panelH = Math.min(this.height - 24, 420);
        panelX = (this.width - panelW) / 2;
        panelY = (this.height - panelH) / 2;

        int bodyY = panelY + HEADER_H + 6;
        int bodyH = panelH - HEADER_H - FOOTER_H - 12;
        leftW = Math.max(180, (int) (panelW * 0.37));
        leftX = panelX + 10;
        leftY = bodyY;
        leftH = bodyH;

        rightX = leftX + leftW + 10;
        rightY = bodyY;
        rightW = panelW - 20 - leftW - 10;
        rightH = bodyH;

        chipY = leftY + 42;
        int chipGap = 4;
        int totalChipW = leftW - 16 - chipGap * 2;
        int w0 = totalChipW / 3;
        chipX[0] = leftX + 8;
        chipW[0] = w0;
        chipX[1] = chipX[0] + w0 + chipGap;
        chipW[1] = w0;
        chipX[2] = chipX[1] + w0 + chipGap;
        chipW[2] = totalChipW - w0 * 2;

        pickerListY = chipY + chipH + 6;
        pickerListH = leftY + leftH - 6 - pickerListY;

        cardsListY = rightY + 20;
        cardsListH = rightY + rightH - 6 - cardsListY;

        btnDoneW = 54;
        btnDoneH = 20;
        btnDoneX = panelX + panelW - 10 - btnDoneW;
        btnDoneY = panelY + 9;

        btnResetAllW = 66;
        btnResetAllH = 20;
        btnResetAllX = btnDoneX - 6 - btnResetAllW;
        btnResetAllY = panelY + 9;

        btnGlobalW = 70;
        btnGlobalH = 20;
        btnGlobalX = btnResetAllX - 6 - btnGlobalW;
        btnGlobalY = panelY + 9;
    }

    private void refreshLists() {
        String search = searchBox != null ? searchBox.getValue() : "";
        filteredPicker = controller.catalog().query(search, activeFilter);
        configuredIds = new ArrayList<>(controller.config().getBlocks().keySet());
        clampScrolls();
    }

    private void clampScrolls() {
        int pickerContent = filteredPicker.size() * PICKER_ROW_H;
        pickerScroll = Math.max(0, Math.min(pickerScroll, Math.max(0, pickerContent - pickerListH)));

        int cardsContent = configuredIds.isEmpty() ? 0 : configuredIds.size() * (CARD_H + CARD_GAP) - CARD_GAP;
        cardsScroll = Math.max(0, Math.min(cardsScroll, Math.max(0, cardsContent - cardsListH)));
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void onClose() {
        controller.flushAndSave();
        VbCompat.setScreen(this.minecraft, parent);
    }

    //? if >=26.4 {
    @Override
    public void extractBackground(GuiGraphicsExtractor graphics) {
        graphics.fill(0, 0, this.width, this.height, COL_BACKDROP);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics) {
        renderCustomUi(new VbGui(graphics), graphics.mouseX(), graphics.mouseY());
        super.extractRenderState(graphics);
    }
    //?} elif >=26.1 {
    /*@Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        graphics.fill(0, 0, this.width, this.height, COL_BACKDROP);
    }

    @Override
    public void extractRenderState(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float delta) {
        renderCustomUi(new VbGui(graphics), mouseX, mouseY);
        super.extractRenderState(graphics, mouseX, mouseY, delta);
    }*/
    //?} else {
    /*@Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        graphics.fill(0, 0, this.width, this.height, COL_BACKDROP);
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float delta) {
        renderCustomUi(new VbGui(graphics), mouseX, mouseY);
        super.render(graphics, mouseX, mouseY, delta);
    }*/
    //?}

    private void renderCustomUi(VbGui ui, int mouseX, int mouseY) {
        ui.fill(panelX, panelY, panelX + panelW, panelY + panelH, COL_PANEL);
        ui.fillOutline(panelX, panelY, panelX + panelW, panelY + panelH, COL_BORDER);

        // Header bar
        ui.fill(panelX + 1, panelY + 1, panelX + panelW - 1, panelY + HEADER_H, 0xFF161A20);
        ui.fill(panelX, panelY + HEADER_H, panelX + panelW, panelY + HEADER_H + 1, COL_BORDER);

        // Emerald accent bar beside the title
        ui.fill(panelX + 10, panelY + 12, panelX + 15, panelY + 26, COL_ACCENT);
        ui.text(font, "VibrantBlocks", panelX + 21, panelY + 10, COL_TEXT, true);
        String subtitle = controller.catalog().all().size() + " blocks available";
        ui.text(font, subtitle, panelX + 21, panelY + 21, COL_MUTED, false);

        boolean globalOn = controller.isGlobalEnabled();
        drawButton(ui, btnGlobalX, btnGlobalY, btnGlobalW, btnGlobalH,
                globalOn ? "Mod: ON" : "Mod: OFF", mouseX, mouseY,
                globalOn ? COL_ACCENT_DARK : COL_BTN, globalOn ? COL_ACCENT : COL_MUTED);
        drawButton(ui, btnResetAllX, btnResetAllY, btnResetAllW, btnResetAllH,
                "Reset All", mouseX, mouseY, COL_BTN, COL_TEXT);
        drawButton(ui, btnDoneX, btnDoneY, btnDoneW, btnDoneH,
                "Done", mouseX, mouseY, COL_BTN, COL_TEXT);

        // Left pane
        ui.fill(leftX, leftY, leftX + leftW, leftY + leftH, COL_PANE);
        ui.fillOutline(leftX, leftY, leftX + leftW, leftY + leftH, COL_BORDER);
        ui.text(font, "ADD BLOCK", leftX + 8, leftY + 7, COL_MUTED, false);

        String[] chipLabels = {"All", "Tinted", "Texture"};
        BlockCatalog.Filter[] filters = {
                BlockCatalog.Filter.ALL, BlockCatalog.Filter.TINTED, BlockCatalog.Filter.TEXTURE
        };
        for (int i = 0; i < 3; i++) {
            boolean active = activeFilter == filters[i];
            drawButton(ui, chipX[i], chipY, chipW[i], chipH, chipLabels[i], mouseX, mouseY,
                    active ? COL_ACCENT_DARK : COL_BTN, active ? COL_ACCENT : COL_MUTED);
        }

        renderPickerList(ui, mouseX, mouseY);

        // Right pane
        ui.fill(rightX, rightY, rightX + rightW, rightY + rightH, COL_PANE);
        ui.fillOutline(rightX, rightY, rightX + rightW, rightY + rightH, COL_BORDER);
        ui.text(font, "CONFIGURED (" + configuredIds.size() + ")", rightX + 8, rightY + 7, COL_MUTED, false);

        renderConfiguredCards(ui, mouseX, mouseY);

        // Footer hint
        String tip = "Changes apply live in-world. Click a block on the left to add it.";
        ui.centeredText(font, tip, panelX + panelW / 2, panelY + panelH - 14, COL_MUTED);
    }

    private void renderPickerList(VbGui ui, int mouseX, int mouseY) {
        int listX = leftX + 4;
        int listW = leftW - 8;
        Map<String, BlockAdjustment> rules = controller.config().getBlocks();

        ui.enableScissor(listX, pickerListY, listX + listW, pickerListY + pickerListH);
        int startIdx = Math.max(0, (int) (pickerScroll / PICKER_ROW_H));
        int yBase = pickerListY - (int) pickerScroll;
        for (int i = startIdx; i < filteredPicker.size(); i++) {
            int ry = yBase + i * PICKER_ROW_H;
            if (ry > pickerListY + pickerListH) {
                break;
            }
            if (ry + PICKER_ROW_H < pickerListY) {
                continue;
            }
            BlockCatalog.Entry entry = filteredPicker.get(i);
            boolean added = rules.containsKey(entry.id());
            boolean hovered = inside(mouseX, mouseY, listX, ry, listW - 5, PICKER_ROW_H - 2)
                    && mouseY >= pickerListY && mouseY < pickerListY + pickerListH;

            int bg = added ? 0xFF1A2922 : (hovered ? 0xFF262D37 : 0x00000000);
            if (bg != 0) {
                ui.fill(listX, ry, listX + listW - 5, ry + PICKER_ROW_H - 2, bg);
            }
            ui.item(entry.icon(), listX + 3, ry + 4);

            String badge = added ? "Added" : "+";
            int badgeW = font.width(badge);
            int maxNameW = Math.max(40, listW - 38 - badgeW);
            String label = trimToWidth(entry.displayName(), maxNameW);
            ui.text(font, label, listX + 23, ry + 4, added ? COL_ACCENT : COL_TEXT, false);

            String mode = entry.tinted() ? "Tint" : (entry.sharedTexture() ? "Tex*" : "Texture");
            ui.text(font, mode, listX + 23, ry + 14, entry.tinted() ? 0xFF66C98C : COL_MUTED, false);

            ui.text(font, badge, listX + listW - 10 - badgeW, ry + 8, added ? COL_ACCENT : COL_MUTED, false);
        }
        ui.disableScissor();

        if (filteredPicker.isEmpty()) {
            ui.centeredText(font, "No matching blocks", leftX + leftW / 2, pickerListY + 18, COL_MUTED);
        }

        drawScrollbar(ui, listX + listW - 3, pickerListY, pickerListH,
                filteredPicker.size() * PICKER_ROW_H, pickerScroll);
    }

    private void renderConfiguredCards(VbGui ui, int mouseX, int mouseY) {
        int listX = rightX + 6;
        int listW = rightW - 12;

        if (configuredIds.isEmpty()) {
            ui.centeredText(font, "No blocks added yet", rightX + rightW / 2, cardsListY + 52, COL_TEXT);
            ui.centeredText(font, "Click Grass Block or search on the left.", rightX + rightW / 2, cardsListY + 66, COL_MUTED);
            return;
        }

        ui.enableScissor(listX, cardsListY, listX + listW, cardsListY + cardsListH);
        int yBase = cardsListY - (int) cardsScroll;
        int cardW = listW - 6;

        for (int i = 0; i < configuredIds.size(); i++) {
            int cy = yBase + i * (CARD_H + CARD_GAP);
            if (cy > cardsListY + cardsListH) {
                break;
            }
            if (cy + CARD_H < cardsListY) {
                continue;
            }

            String id = configuredIds.get(i);
            BlockAdjustment adj = controller.config().get(id);
            if (adj == null) {
                continue;
            }
            BlockCatalog.Entry entry = controller.catalog().get(id);
            boolean loaded = entry != null;
            String name = loaded ? entry.displayName() : BlockCatalog.prettifyId(id);

            ui.fill(listX, cy, listX + cardW, cy + CARD_H, adj.enabled() ? COL_CARD : COL_CARD_DISABLED);
            ui.fillOutline(listX, cy, listX + cardW, cy + CARD_H, adj.enabled() ? COL_BORDER : 0xFF252A32);

            if (loaded) {
                ui.item(entry.icon(), listX + 6, cy + 5);
            }

            int removeX = listX + cardW - 22;
            int resetX = removeX - 42;
            int toggleX = resetX - 36;
            int btnY = cy + 5;

            int maxNameW = Math.max(40, toggleX - (listX + 28));
            ui.text(font, trimToWidth(name, maxNameW), listX + 26, cy + 5,
                    adj.enabled() ? COL_TEXT : COL_MUTED, true);

            String tag;
            if (!loaded) {
                tag = "Missing block";
            } else if (entry.tinted()) {
                tag = "Biome tint";
            } else if (entry.sharedTexture()) {
                tag = "Texture (shared)";
            } else {
                tag = "Texture";
            }
            ui.text(font, tag, listX + 26, cy + 15, loaded && entry.tinted() ? COL_ACCENT : COL_MUTED, false);

            drawButton(ui, toggleX, btnY, 32, 15, adj.enabled() ? "ON" : "OFF", mouseX, mouseY,
                    adj.enabled() ? COL_ACCENT_DARK : COL_BTN, adj.enabled() ? COL_ACCENT : COL_MUTED);
            drawButton(ui, resetX, btnY, 38, 15, "Reset", mouseX, mouseY, COL_BTN, COL_TEXT);
            drawButton(ui, removeX, btnY, 18, 15, "X", mouseX, mouseY, COL_BTN, COL_DANGER);

            int labelW = 62;
            int valueW = 38;
            int trackX = listX + 8 + labelW;
            int trackW = Math.max(50, cardW - 16 - labelW - valueW);

            drawSliderRow(ui, listX + 8, cy + 31, trackX, trackW, "Saturation",
                    (adj.saturation() - BlockAdjustment.MIN_SATURATION)
                            / (BlockAdjustment.MAX_SATURATION - BlockAdjustment.MIN_SATURATION),
                    formatSignedPct(adj.saturation() * 100.0f),
                    adj.enabled(), mouseX, mouseY);

            drawSliderRow(ui, listX + 8, cy + 49, trackX, trackW, "Lightness",
                    (adj.lightness() - BlockAdjustment.MIN_LIGHTNESS)
                            / (BlockAdjustment.MAX_LIGHTNESS - BlockAdjustment.MIN_LIGHTNESS),
                    formatSignedPct(adj.lightness() * 100.0f),
                    adj.enabled(), mouseX, mouseY);
        }
        ui.disableScissor();

        int contentH = configuredIds.size() * (CARD_H + CARD_GAP) - CARD_GAP;
        drawScrollbar(ui, listX + listW - 3, cardsListY, cardsListH, contentH, cardsScroll);
    }

    private void drawSliderRow(
            VbGui ui,
            int labelX,
            int rowY,
            int trackX,
            int trackW,
            String label,
            float norm,
            String valueText,
            boolean active,
            int mouseX,
            int mouseY) {
        ui.text(font, label, labelX, rowY + 2, active ? COL_MUTED : 0xFF556070, false);

        int trackY = rowY + 3;
        int trackH = 6;
        ui.fill(trackX, trackY, trackX + trackW, trackY + trackH, COL_TRACK);
        ui.fillOutline(trackX, trackY, trackX + trackW, trackY + trackH, COL_BORDER);

        int centerX = trackX + trackW / 2;
        ui.fill(centerX, trackY - 1, centerX + 1, trackY + trackH + 1, 0xFF4B5563);

        float clamped = Math.max(0.0f, Math.min(1.0f, norm));
        int fillEnd = trackX + Math.round(clamped * trackW);
        int fillColor = active ? COL_ACCENT : 0xFF475569;
        if (fillEnd > centerX) {
            ui.fill(centerX, trackY + 1, fillEnd, trackY + trackH - 1, fillColor);
        } else if (fillEnd < centerX) {
            ui.fill(fillEnd, trackY + 1, centerX, trackY + trackH - 1, fillColor);
        }

        int knobX = Math.max(trackX + 1, Math.min(trackX + trackW - 4, fillEnd - 2));
        boolean hover = inside(mouseX, mouseY, trackX - 2, rowY, trackW + 4, 12);
        ui.fill(knobX, trackY - 2, knobX + 4, trackY + trackH + 2,
                active ? (hover ? 0xFFFFFFFF : COL_TEXT) : COL_MUTED);

        int vx = trackX + trackW + 6;
        ui.text(font, valueText, vx, rowY + 2, active ? COL_TEXT : COL_MUTED, false);
    }

    private void drawButton(
            VbGui ui, int x, int y, int w, int h, String label, int mouseX, int mouseY, int bg, int fg) {
        boolean hover = inside(mouseX, mouseY, x, y, w, h);
        ui.fill(x, y, x + w, y + h, hover && bg == COL_BTN ? COL_BTN_HOVER : bg);
        ui.fillOutline(x, y, x + w, y + h, hover ? COL_ACCENT : COL_BORDER);
        ui.centeredText(font, label, x + w / 2, y + (h - 8) / 2, fg);
    }

    private void drawScrollbar(VbGui ui, int x, int y, int viewH, int contentH, double scroll) {
        if (contentH <= viewH || viewH <= 0) {
            return;
        }
        ui.fill(x, y, x + 3, y + viewH, 0xFF101419);
        int thumbH = Math.max(18, (int) ((double) viewH * viewH / contentH));
        int maxScroll = contentH - viewH;
        int thumbY = y + (int) ((viewH - thumbH) * (scroll / maxScroll));
        ui.fill(x, thumbY, x + 3, thumbY + thumbH, COL_BORDER);
    }

    private boolean handleClick(double mouseX, double mouseY, int button) {
        if (button != 0) {
            return false;
        }
        if (inside(mouseX, mouseY, btnGlobalX, btnGlobalY, btnGlobalW, btnGlobalH)) {
            controller.setGlobalEnabled(!controller.isGlobalEnabled());
            return true;
        }
        if (inside(mouseX, mouseY, btnResetAllX, btnResetAllY, btnResetAllW, btnResetAllH)) {
            controller.resetAll();
            return true;
        }
        if (inside(mouseX, mouseY, btnDoneX, btnDoneY, btnDoneW, btnDoneH)) {
            onClose();
            return true;
        }

        BlockCatalog.Filter[] filters = {
                BlockCatalog.Filter.ALL, BlockCatalog.Filter.TINTED, BlockCatalog.Filter.TEXTURE
        };
        for (int i = 0; i < 3; i++) {
            if (inside(mouseX, mouseY, chipX[i], chipY, chipW[i], chipH)) {
                activeFilter = filters[i];
                pickerScroll = 0;
                refreshLists();
                return true;
            }
        }

        int pListX = leftX + 4;
        int pListW = leftW - 8;
        if (inside(mouseX, mouseY, pListX, pickerListY, pListW, pickerListH)) {
            int idx = (int) ((mouseY - pickerListY + pickerScroll) / PICKER_ROW_H);
            if (idx >= 0 && idx < filteredPicker.size()) {
                BlockCatalog.Entry entry = filteredPicker.get(idx);
                if (controller.config().get(entry.id()) == null) {
                    controller.addBlock(entry.id());
                    refreshLists();
                    cardsScroll = Math.max(0, configuredIds.size() * (CARD_H + CARD_GAP) - CARD_GAP - cardsListH);
                } else {
                    scrollToCard(entry.id());
                }
                return true;
            }
        }

        int cListX = rightX + 6;
        int cListW = rightW - 12;
        int cardW = cListW - 6;
        if (inside(mouseX, mouseY, cListX, cardsListY, cListW, cardsListH)) {
            int yBase = cardsListY - (int) cardsScroll;
            for (int i = 0; i < configuredIds.size(); i++) {
                int cy = yBase + i * (CARD_H + CARD_GAP);
                if (!inside(mouseX, mouseY, cListX, cy, cardW, CARD_H)) {
                    continue;
                }
                String id = configuredIds.get(i);
                BlockAdjustment adj = controller.config().get(id);
                if (adj == null) {
                    continue;
                }

                int removeX = cListX + cardW - 22;
                int resetX = removeX - 42;
                int toggleX = resetX - 36;
                int btnY = cy + 5;

                if (inside(mouseX, mouseY, removeX, btnY, 18, 15)) {
                    controller.removeBlock(id);
                    refreshLists();
                    return true;
                }
                if (inside(mouseX, mouseY, resetX, btnY, 38, 15)) {
                    controller.resetBlock(id);
                    return true;
                }
                if (inside(mouseX, mouseY, toggleX, btnY, 32, 15)) {
                    controller.setBlockEnabled(id, !adj.enabled());
                    return true;
                }

                int labelW = 62;
                int valueW = 38;
                int trackX = cListX + 8 + labelW;
                int trackW = Math.max(50, cardW - 16 - labelW - valueW);

                if (inside(mouseX, mouseY, trackX - 3, cy + 30, trackW + 6, 14)) {
                    draggingBlockId = id;
                    draggingKind = 1;
                    dragTrackX = trackX;
                    dragTrackW = trackW;
                    applySliderDrag(mouseX, false);
                    return true;
                }
                if (inside(mouseX, mouseY, trackX - 3, cy + 48, trackW + 6, 14)) {
                    draggingBlockId = id;
                    draggingKind = 2;
                    dragTrackX = trackX;
                    dragTrackW = trackW;
                    applySliderDrag(mouseX, false);
                    return true;
                }
                return true;
            }
        }
        return false;
    }

    private void applySliderDrag(double mouseX, boolean immediate) {
        if (draggingBlockId == null || dragTrackW <= 0) {
            return;
        }
        BlockAdjustment existing = controller.config().get(draggingBlockId);
        if (existing == null) {
            return;
        }
        float norm = (float) Math.max(0.0, Math.min(1.0, (mouseX - dragTrackX) / dragTrackW));
        float sat = existing.saturation();
        float light = existing.lightness();
        if (draggingKind == 1) {
            sat = BlockAdjustment.MIN_SATURATION
                    + norm * (BlockAdjustment.MAX_SATURATION - BlockAdjustment.MIN_SATURATION);
            if (Math.abs(sat) < 0.025f) {
                sat = 0.0f;
            }
        } else if (draggingKind == 2) {
            light = BlockAdjustment.MIN_LIGHTNESS
                    + norm * (BlockAdjustment.MAX_LIGHTNESS - BlockAdjustment.MIN_LIGHTNESS);
            if (Math.abs(light) < 0.015f) {
                light = 0.0f;
            }
        }
        controller.updateBlockValues(draggingBlockId, sat, light, immediate);
    }

    private void scrollToCard(String blockId) {
        int idx = configuredIds.indexOf(blockId);
        if (idx >= 0) {
            cardsScroll = idx * (CARD_H + CARD_GAP);
            clampScrolls();
        }
    }

    //? if >=1.21.9 {
    @Override
    public boolean mouseClicked(MouseButtonEvent event, boolean doubleClick) {
        if (super.mouseClicked(event, doubleClick)) {
            return true;
        }
        if (searchBox != null && !searchBox.isMouseOver(event.x(), event.y())) {
            searchBox.setFocused(false);
        }
        return handleClick(event.x(), event.y(), event.button());
    }

    @Override
    public boolean mouseDragged(MouseButtonEvent event, double dragX, double dragY) {
        if (draggingBlockId != null) {
            applySliderDrag(event.x(), false);
            return true;
        }
        return super.mouseDragged(event, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(MouseButtonEvent event) {
        if (draggingBlockId != null) {
            applySliderDrag(event.x(), true);
            draggingBlockId = null;
            draggingKind = 0;
            return true;
        }
        return super.mouseReleased(event);
    }

    @Override
    public boolean keyPressed(KeyEvent event) {
        if (searchBox != null && searchBox.isFocused()) {
            if (event.key() == 256) {
                onClose();
                return true;
            }
            return searchBox.keyPressed(event);
        }
        return super.keyPressed(event);
    }
    //?} else {
    /*@Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        if (super.mouseClicked(mouseX, mouseY, button)) {
            return true;
        }
        if (searchBox != null && !searchBox.isMouseOver(mouseX, mouseY)) {
            searchBox.setFocused(false);
        }
        return handleClick(mouseX, mouseY, button);
    }

    @Override
    public boolean mouseDragged(double mouseX, double mouseY, int button, double dragX, double dragY) {
        if (draggingBlockId != null) {
            applySliderDrag(mouseX, false);
            return true;
        }
        return super.mouseDragged(mouseX, mouseY, button, dragX, dragY);
    }

    @Override
    public boolean mouseReleased(double mouseX, double mouseY, int button) {
        if (draggingBlockId != null) {
            applySliderDrag(mouseX, true);
            draggingBlockId = null;
            draggingKind = 0;
            return true;
        }
        return super.mouseReleased(mouseX, mouseY, button);
    }

    @Override
    public boolean keyPressed(int keyCode, int scanCode, int modifiers) {
        if (searchBox != null && searchBox.isFocused()) {
            if (keyCode == 256) {
                onClose();
                return true;
            }
            return searchBox.keyPressed(keyCode, scanCode, modifiers);
        }
        return super.keyPressed(keyCode, scanCode, modifiers);
    }*/
    //?}

    @Override
    public boolean mouseScrolled(double mouseX, double mouseY, double scrollX, double scrollY) {
        if (inside(mouseX, mouseY, leftX, pickerListY, leftW, pickerListH)) {
            pickerScroll -= scrollY * 22.0;
            clampScrolls();
            return true;
        }
        if (inside(mouseX, mouseY, rightX, cardsListY, rightW, cardsListH)) {
            cardsScroll -= scrollY * 28.0;
            clampScrolls();
            return true;
        }
        return super.mouseScrolled(mouseX, mouseY, scrollX, scrollY);
    }

    private String trimToWidth(String text, int maxWidth) {
        if (font.width(text) <= maxWidth) {
            return text;
        }
        String ellipsis = "...";
        int target = Math.max(0, maxWidth - font.width(ellipsis));
        return font.plainSubstrByWidth(text, target) + ellipsis;
    }

    private static String formatSignedPct(float pct) {
        int rounded = Math.round(pct);
        return rounded > 0 ? "+" + rounded + "%" : rounded + "%";
    }

    private static boolean inside(double mx, double my, int x, int y, int w, int h) {
        return mx >= x && mx < x + w && my >= y && my < y + h;
    }
}
