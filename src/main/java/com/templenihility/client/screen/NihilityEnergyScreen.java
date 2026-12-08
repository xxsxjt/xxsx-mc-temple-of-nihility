package com.templenihility.client.screen;

import com.templenihility.TempleNihilityMod;
import com.templenihility.energy.VoidEnergyUiPolicy;
import com.templenihility.menu.NihilityEnergyMenu;
import net.minecraft.client.gui.GuiGraphicsExtractor;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.Tooltip;
import net.minecraft.client.gui.screens.inventory.AbstractContainerScreen;
import net.minecraft.client.renderer.RenderPipelines;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.player.Inventory;

public class NihilityEnergyScreen extends AbstractContainerScreen<NihilityEnergyMenu> {
    private static final Identifier TEXTURE = Identifier.fromNamespaceAndPath(
        TempleNihilityMod.MOD_ID, "textures/gui/container/nihility_energy.png");

    private int animationTicks;
    private Button absorbButton;
    private Button storeButton;
    private Button autoChargeButton;

    public NihilityEnergyScreen(NihilityEnergyMenu menu, Inventory inventory, Component title) {
        super(menu, inventory, title, 192, 140);
        this.titleLabelX = 12;
        this.titleLabelY = 8;
        this.inventoryLabelY = -1000;
    }

    @Override
    protected void init() {
        super.init();
        absorbButton = addRenderableWidget(Button.builder(
                Component.translatable("screen.templenihility.energy_absorb"),
                button -> sendButton(NihilityEnergyMenu.BUTTON_ABSORB_TO_PLAYER))
            .bounds(leftPos + 12, topPos + 88, 80, 18)
            .tooltip(Tooltip.create(Component.translatable("screen.templenihility.energy_absorb_tip",
                VoidEnergyUiPolicy.TRANSFER_STEP)))
            .build());
        storeButton = addRenderableWidget(Button.builder(
                Component.translatable("screen.templenihility.energy_store"),
                button -> sendButton(NihilityEnergyMenu.BUTTON_STORE_FROM_PLAYER))
            .bounds(leftPos + 100, topPos + 88, 80, 18)
            .tooltip(Tooltip.create(Component.translatable("screen.templenihility.energy_store_tip",
                VoidEnergyUiPolicy.TRANSFER_STEP)))
            .build());
        autoChargeButton = addRenderableWidget(Button.builder(
                Component.translatable("screen.templenihility.energy_auto_on"),
                button -> sendButton(NihilityEnergyMenu.BUTTON_TOGGLE_AUTO_CHARGE))
            .bounds(leftPos + 12, topPos + 111, 168, 18)
            .tooltip(Tooltip.create(Component.translatable("screen.templenihility.energy_auto_tip")))
            .build());
    }

    @Override
    protected void containerTick() {
        super.containerTick();
        animationTicks++;
        if (absorbButton != null) {
            absorbButton.active = VoidEnergyUiPolicy.computeExtractToPlayer(
                menu.getEnergy(), menu.getPlayerVoidPower(), menu.getPlayerMaxVoidPower(),
                VoidEnergyUiPolicy.TRANSFER_STEP) > 0;
        }
        if (storeButton != null) {
            storeButton.active = VoidEnergyUiPolicy.computeDepositFromPlayer(
                menu.getEnergy(), menu.getMaxEnergy(), menu.getPlayerVoidPower(),
                VoidEnergyUiPolicy.TRANSFER_STEP) > 0;
        }
        if (autoChargeButton != null) {
            autoChargeButton.setMessage(Component.translatable(
                menu.isAutoChargeEnabled()
                    ? "screen.templenihility.energy_auto_on"
                    : "screen.templenihility.energy_auto_off"));
        }
    }

    @Override
    public void extractBackground(GuiGraphicsExtractor graphics, int mouseX, int mouseY, float partialTick) {
        super.extractBackground(graphics, mouseX, mouseY, partialTick);
        graphics.blit(RenderPipelines.GUI_TEXTURED, TEXTURE, leftPos, topPos, 0, 0, imageWidth, imageHeight, 256, 256);
    }

    @Override
    protected void extractLabels(GuiGraphicsExtractor graphics, int mouseX, int mouseY) {
        graphics.text(font, title, titleLabelX, titleLabelY, 0xFFF1F5F9, false);

        int pct = VoidEnergyUiPolicy.percent(menu.getEnergy(), menu.getMaxEnergy());
        Component pctComp = Component.literal(pct + "%");
        graphics.text(font, pctComp, 180 - font.width(pctComp), 8, pct >= 85 ? 0xFFFFFFFF : 0xFFCBD5E1, false);

        // Station Void Energy Gauge
        Component stationLabel = Component.translatable("screen.templenihility.energy_station_label",
            menu.getEnergy(), menu.getMaxEnergy());
        graphics.text(font, stationLabel, 14, 24, 0xFFCBD5E1, false);
        drawAchromaticBar(graphics, 14, 35, 164, 10, menu.getEnergy(), menu.getMaxEnergy(), true);

        // Player Void Power Gauge
        Component playerLabel = Component.translatable("screen.templenihility.energy_player_label",
            menu.getPlayerVoidPower(), menu.getPlayerMaxVoidPower());
        graphics.text(font, playerLabel, 14, 51, 0xFF94A3B8, false);
        drawAchromaticBar(graphics, 14, 62, 164, 8, Math.max(0, menu.getPlayerVoidPower()), menu.getPlayerMaxVoidPower(), false);

        // Live Telemetry Line (Open Faces + Harvest Rate for Prism, Charge Tier + Range for Cell)
        Component telemetry = menu.isPrism()
            ? Component.translatable("screen.templenihility.energy_prism_telemetry",
                menu.getOpenFaces(), menu.getGenerationPerSecond())
            : Component.translatable("screen.templenihility.energy_cell_telemetry",
                VoidEnergyUiPolicy.chargeLevelFor(menu.getEnergy(), menu.getMaxEnergy()));
        graphics.text(font, telemetry, 14, 74, 0xFF94A3B8, false);
    }

    private void drawAchromaticBar(GuiGraphicsExtractor graphics, int x, int y, int width, int height,
                                   int current, int max, boolean primary) {
        graphics.fill(x, y, x + width, y + height, 0xFF0E1116);
        int fillW = VoidEnergyUiPolicy.fillPixels(current, max, width - 2);
        if (fillW > 0) {
            int baseColor = primary ? 0xFFD4DBE3 : 0xFF8C97A6;
            int topHighlight = primary ? 0xFFF4F7FA : 0xFFB8C2CE;
            graphics.fill(x + 1, y + 1, x + 1 + fillW, y + height - 1, baseColor);
            graphics.fill(x + 1, y + 1, x + 1 + fillW, y + 2, topHighlight);
            if (primary && fillW >= 12) {
                int pulseOffset = (animationTicks * 2) % Math.max(1, fillW - 8);
                graphics.fill(x + 1 + pulseOffset, y + 1, x + 1 + Math.min(fillW, pulseOffset + 8),
                    y + height - 1, 0xFFFFFFFF);
            }
        }
    }

    private void sendButton(int id) {
        if (minecraft != null && minecraft.gameMode != null) {
            minecraft.gameMode.handleInventoryButtonClick(menu.containerId, id);
        }
    }
}
