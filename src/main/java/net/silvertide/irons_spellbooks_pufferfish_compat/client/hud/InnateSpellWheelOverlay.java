package net.silvertide.irons_spellbooks_pufferfish_compat.client.hud;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import io.redspace.ironsspellbooks.api.spells.AbstractSpell;
import io.redspace.ironsspellbooks.api.util.Utils;
import net.minecraft.ChatFormatting;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.Font;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.LayeredDraw;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.network.chat.Style;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.phys.Vec2;
import net.silvertide.irons_spellbooks_pufferfish_compat.IronsSpellbooksPufferfishCompat;
import net.silvertide.irons_spellbooks_pufferfish_compat.client.ClientInnateState;
import net.silvertide.irons_spellbooks_pufferfish_compat.client.InnateSlotAssignments;
import net.silvertide.irons_spellbooks_pufferfish_compat.client.InnateWheelPaging;
import net.silvertide.irons_spellbooks_pufferfish_compat.config.ClientConfig;
import net.silvertide.irons_spellbooks_pufferfish_compat.innate.InnateSpellGrant;
import net.silvertide.irons_spellbooks_pufferfish_compat.spells.SpellLookup;
import org.joml.Matrix4f;
import org.joml.Vector4f;

import java.util.List;
import java.util.Optional;

public final class InnateSpellWheelOverlay implements LayeredDraw.Layer {
    public static final InnateSpellWheelOverlay INSTANCE = new InnateSpellWheelOverlay();

    private static final String HUD_TRANSLATION_PREFIX = "hud." + IronsSpellbooksPufferfishCompat.MODID + ".";

    private static final Vector4f LINE_COLOR = new Vector4f(1f, .85f, .7f, 1f);
    private static final Vector4f WEDGE_COLOR = new Vector4f(.04f, .03f, .01f, .6f);
    private static final Vector4f HIGHLIGHTED_WEDGE_COLOR = new Vector4f(.8f, .7f, .55f, .7f);
    private static final float TRANSPARENT = 0f;
    private static final float RING_INNER_EDGE = 20f;
    private static final float RING_OUTER_EDGE = 80f;
    private static final float INNER_RIM_THICKNESS = 2f;
    private static final float DIVIDER_LENGTH_FACTOR = 1.4f;
    private static final float DIVIDER_INNER_WIDTH_RADIANS = 8f * Mth.DEG_TO_RAD;
    private static final float DIVIDER_OUTER_WIDTH_RADIANS = DIVIDER_INNER_WIDTH_RADIANS / 4f;
    private static final float DEAD_ZONE_RADIUS_IN_WINDOW_PIXELS = 65f;

    private static final float REFERENCE_WINDOW_WIDTH = 1920f;
    private static final float REFERENCE_WINDOW_HEIGHT = 1080f;
    private static final float SCALE_AT_REFERENCE_WINDOW_SIZE = 3f;

    private static final float ICON_LAYOUT_REFERENCE_SPELL_COUNT = 15f;
    private static final int ICON_SIZE = 16;
    private static final int ICON_HALF = ICON_SIZE / 2;
    private static final int BORDER_SIZE = 32;
    private static final int BORDER_HALF = BORDER_SIZE / 2;
    private static final int UNSELECTED_BORDER_U = 0;
    private static final int SELECTED_BORDER_U = 32;
    private static final int BORDER_V = 106;

    private static final int MIN_INFO_LINES = 3;
    private static final int INFO_BLOCK_PADDING = 5;
    private static final int LABEL_TEXT_MARGIN = 5;
    private static final int LABEL_TITLE_MARGIN = 5;
    private static final int LABEL_TEXT_COLOR = 0xFFFFFF;
    private static final int LABEL_INNATE_TAG_COLOR = 0xFFAAAAFF;
    private static final int LABEL_UNIQUE_INFO_COLOR = 0x3BE33B;
    private static final int LABEL_SLOT_NUMBER_COLOR = 0xFFFF55;
    private static final int SLOT_LABEL_INSET = 2;
    private static final int PAGE_INDICATOR_MARGIN = 6;
    private static final int NO_SPELL_HIGHLIGHTED = -1;

    private boolean active;
    private int page;
    private ResourceLocation hoveredSpellId;

    private InnateSpellWheelOverlay() {}

    public boolean isActive() {
        return active;
    }

    public Optional<ResourceLocation> hoveredSpellId() {
        return Optional.ofNullable(hoveredSpellId);
    }

    public void open() {
        Minecraft minecraft = Minecraft.getInstance();
        if (ClientInnateState.pool().isEmpty() || minecraft.options.hideGui) return;
        active = true;
        page = InnateWheelPaging.pageContaining(ClientInnateState.selectedIndex());
        hoveredSpellId = null;
        minecraft.mouseHandler.releaseMouse();
    }

    public void turnPage(int pageDelta) {
        page = InnateWheelPaging.wrapPage(page + pageDelta, ClientInnateState.pool().size());
        hoveredSpellId = null;
    }

    public void closeAndSelectHoveredSpell() {
        if (hoveredSpellId != null) {
            ClientInnateState.selectSpell(hoveredSpellId);
            InnateSelectedSpellOverlay.reveal();
        }
        closeWithoutSelecting();
    }

    public void closeWithoutSelecting() {
        if (!active) return;
        active = false;
        hoveredSpellId = null;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.screen == null) minecraft.mouseHandler.grabMouse();
    }

    public void closeIfInterrupted() {
        if (!active) return;
        Minecraft minecraft = Minecraft.getInstance();
        if (minecraft.player == null || minecraft.player.isSpectator() || minecraft.screen != null
                || minecraft.options.hideGui || ClientInnateState.pool().isEmpty()) {
            closeWithoutSelecting();
        } else if (minecraft.mouseHandler.isMouseGrabbed()) {
            discardUseItemClicksFromTheSelectingClick(minecraft);
            closeAndSelectHoveredSpell();
        }
    }

    @SuppressWarnings("StatementWithEmptyBody")
    private static void discardUseItemClicksFromTheSelectingClick(Minecraft minecraft) {
        while (minecraft.options.keyUse.consumeClick()) ;
    }

    @Override
    public void render(GuiGraphics graphics, DeltaTracker deltaTracker) {
        Minecraft minecraft = Minecraft.getInstance();
        List<InnateSpellGrant> pool = ClientInnateState.pool();
        if (!active || minecraft.player == null || minecraft.screen != null || minecraft.options.hideGui
                || minecraft.mouseHandler.isMouseGrabbed() || pool.isEmpty()) {
            return;
        }

        page = InnateWheelPaging.wrapPage(page, pool.size());
        List<InnateSpellGrant> pageSpells = InnateWheelPaging.spellsOnPage(pool, page);
        int selectedIndexOnPage = InnateWheelPaging.indexOnPage(ClientInnateState.selectedIndex(), page, pool.size())
                .orElse(NO_SPELL_HIGHLIGHTED);
        Vec2 windowCenter = new Vec2(
                minecraft.getWindow().getScreenWidth() * .5f,
                minecraft.getWindow().getScreenHeight() * .5f);
        Vec2 mousePosition = new Vec2((float) minecraft.mouseHandler.xpos(), (float) minecraft.mouseHandler.ypos());
        boolean isHovering = mousePosition.distanceToSqr(windowCenter)
                >= DEAD_ZONE_RADIUS_IN_WINDOW_PIXELS * DEAD_ZONE_RADIUS_IN_WINDOW_PIXELS;
        int highlightedIndexOnPage = isHovering
                ? wedgeIndexAtAngle(Utils.getAngle(mousePosition, windowCenter), pageSpells.size())
                : selectedIndexOnPage;
        hoveredSpellId = isHovering ? pageSpells.get(highlightedIndexOnPage).spell() : null;

        PoseStack poseStack = graphics.pose();
        poseStack.pushPose();
        poseStack.translate(graphics.guiWidth() / 2, graphics.guiHeight() / 2, 0);
        float wheelScale = wheelScale(minecraft);
        poseStack.scale(wheelScale, wheelScale, 1);

        drawWedges(graphics, highlightedIndexOnPage, pageSpells.size());
        drawDividers(graphics, pageSpells.size());
        graphics.flush();
        if (highlightedIndexOnPage != NO_SPELL_HIGHLIGHTED) {
            renderSpellInfo(graphics, minecraft.font, minecraft.player, pageSpells.get(highlightedIndexOnPage));
        }
        renderSpellIcons(graphics, minecraft.font, pageSpells, selectedIndexOnPage);
        int pageCount = InnateWheelPaging.pageCount(pool.size());
        if (pageCount > 1) renderPageIndicator(graphics, minecraft.font, pageCount);

        poseStack.popPose();
    }

    static int wedgeIndexAtAngle(float mouseAngleRadians, int wedgeCount) {
        float radiansPerWedge = Mth.TWO_PI / wedgeCount;
        float angleFromFirstWedgeStart = Mth.positiveModulo(
                mouseAngleRadians + Mth.HALF_PI + radiansPerWedge * .5f, Mth.TWO_PI);
        return Mth.clamp((int) (angleFromFirstWedgeStart / radiansPerWedge), 0, wedgeCount - 1);
    }

    private static float wheelScale(Minecraft minecraft) {
        if (!ClientConfig.WHEEL_IGNORES_GUI_SCALE.get()) return 1f;
        float windowSizeFactor = Math.min(
                minecraft.getWindow().getScreenWidth() / REFERENCE_WINDOW_WIDTH,
                minecraft.getWindow().getScreenHeight() / REFERENCE_WINDOW_HEIGHT);
        return (float) (windowSizeFactor * SCALE_AT_REFERENCE_WINDOW_SIZE
                * ClientConfig.WHEEL_SIZE_MULTIPLIER.get() / minecraft.getWindow().getGuiScale());
    }

    private void renderPageIndicator(GuiGraphics graphics, Font font, int pageCount) {
        Component indicator = Component.translatable(HUD_TRANSLATION_PREFIX + "wheel_page", page + 1, pageCount);
        graphics.drawString(font, indicator,
                -font.width(indicator) / 2,
                (int) RING_OUTER_EDGE + PAGE_INDICATOR_MARGIN,
                LABEL_TEXT_COLOR, true);
    }

    private static void renderSpellIcons(GuiGraphics graphics, Font font,
                                         List<InnateSpellGrant> pageSpells, int selectedIndexOnPage) {
        int spellCount = pageSpells.size();
        float fullnessOfWheel = spellCount / ICON_LAYOUT_REFERENCE_SPELL_COUNT;
        float iconScale = Mth.lerp(fullnessOfWheel, 2f, 1.25f) * .65f;
        double iconRingRadius = 3f / iconScale * RING_INNER_EDGE * (.85f + .25f * fullnessOfWheel);
        double radiansPerSpell = Mth.TWO_PI / spellCount;

        PoseStack poseStack = graphics.pose();
        poseStack.pushPose();
        poseStack.scale(iconScale, iconScale, iconScale);
        for (int index = 0; index < spellCount; index++) {
            ResourceLocation spellId = pageSpells.get(index).spell();
            Optional<AbstractSpell> spell = SpellLookup.resolve(spellId);
            if (spell.isEmpty()) continue;

            int iconCenterX = (int) (Math.sin(radiansPerSpell * index) * iconRingRadius);
            int iconCenterY = (int) (-Math.cos(radiansPerSpell * index) * iconRingRadius);

            graphics.blit(spell.get().getSpellIconResource(),
                    iconCenterX - ICON_HALF, iconCenterY - ICON_HALF,
                    0, 0, ICON_SIZE, ICON_SIZE, ICON_SIZE, ICON_SIZE);
            graphics.blit(InnateHudLayers.ICON_ATLAS,
                    iconCenterX - BORDER_HALF, iconCenterY - BORDER_HALF,
                    index == selectedIndexOnPage ? SELECTED_BORDER_U : UNSELECTED_BORDER_U,
                    BORDER_V, BORDER_SIZE, BORDER_SIZE);
            InnateSlotAssignments.slotNumberOf(spellId).ifPresent(slotNumber -> graphics.drawString(
                    font, String.valueOf(slotNumber),
                    iconCenterX + ICON_HALF - SLOT_LABEL_INSET, iconCenterY + ICON_HALF - SLOT_LABEL_INSET,
                    LABEL_SLOT_NUMBER_COLOR, true));
        }
        poseStack.popPose();
    }

    private static void renderSpellInfo(GuiGraphics graphics, Font font, Player player, InnateSpellGrant grant) {
        Optional<AbstractSpell> resolvedSpell = SpellLookup.resolve(grant.spell());
        if (resolvedSpell.isEmpty()) return;
        AbstractSpell spell = resolvedSpell.get();

        int effectiveLevel = spell.getLevelFor(SpellLookup.castableLevel(spell, grant.level()), player);
        int manaCost = spell.getManaCost(effectiveLevel);
        List<MutableComponent> uniqueInfo = spell.getUniqueInfo(effectiveLevel, player);
        int infoBlockHeight = Math.max(MIN_INFO_LINES, uniqueInfo.size()) * font.lineHeight + INFO_BLOCK_PADDING;

        Component title = spell.getDisplayName(player).copy().withStyle(Style.EMPTY.withUnderlined(true));
        Component innateTag = Component.translatable(HUD_TRANSLATION_PREFIX + "innate_tag");
        Component levelLine = Component.translatable(HUD_TRANSLATION_PREFIX + "wheel_level", effectiveLevel);
        Component manaLine = Component.translatable(HUD_TRANSLATION_PREFIX + "wheel_mana", manaCost)
                .withStyle(ChatFormatting.AQUA);

        int titleY = -(int) (RING_OUTER_EDGE + infoBlockHeight);
        int firstInfoLineY = titleY + font.lineHeight + LABEL_TITLE_MARGIN;
        graphics.drawString(font, innateTag,
                -font.width(innateTag) / 2, titleY - font.lineHeight - 1, LABEL_INNATE_TAG_COLOR, true);
        graphics.drawString(font, title, -font.width(title) / 2, titleY, LABEL_TEXT_COLOR, true);
        graphics.drawString(font, levelLine,
                -font.width(levelLine) - LABEL_TEXT_MARGIN, firstInfoLineY, LABEL_TEXT_COLOR, true);
        if (manaCost > 0) {
            graphics.drawString(font, manaLine,
                    -font.width(manaLine) - LABEL_TEXT_MARGIN, firstInfoLineY + font.lineHeight,
                    LABEL_TEXT_COLOR, true);
        }
        for (int line = 0; line < uniqueInfo.size(); line++) {
            graphics.drawString(font, uniqueInfo.get(line),
                    LABEL_TEXT_MARGIN, firstInfoLineY + font.lineHeight * line,
                    LABEL_UNIQUE_INFO_COLOR, true);
        }
    }

    private static void drawWedges(GuiGraphics graphics, int highlightedWedgeIndex, int wedgeCount) {
        int segmentCount = wedgeCount < 6
                ? (wedgeCount % 2 == 1 ? 15 : 12)
                : wedgeCount * 2;
        float radiansPerSegment = Mth.TWO_PI / segmentCount;
        float firstWedgeStartRadians = firstWedgeStartRadians(wedgeCount);
        VertexConsumer vertices = graphics.bufferSource().getBuffer(RenderType.gui());
        Matrix4f pose = graphics.pose().last().pose();

        for (int segment = 0; segment < segmentCount; segment++) {
            float startRadians = firstWedgeStartRadians + segment * radiansPerSegment;
            float endRadians = startRadians + radiansPerSegment;
            boolean isHighlighted = (segment * wedgeCount) / segmentCount == highlightedWedgeIndex;
            Vector4f wedgeColor = isHighlighted ? HIGHLIGHTED_WEDGE_COLOR : WEDGE_COLOR;

            addVertex(vertices, pose, startRadians, RING_INNER_EDGE, wedgeColor, wedgeColor.w());
            addVertex(vertices, pose, endRadians, RING_INNER_EDGE, wedgeColor, wedgeColor.w());
            addVertex(vertices, pose, endRadians, RING_OUTER_EDGE, wedgeColor, TRANSPARENT);
            addVertex(vertices, pose, startRadians, RING_OUTER_EDGE, wedgeColor, TRANSPARENT);

            float innerRimOuterEdge = RING_INNER_EDGE + INNER_RIM_THICKNESS;
            addVertex(vertices, pose, startRadians, RING_INNER_EDGE, LINE_COLOR, LINE_COLOR.w());
            addVertex(vertices, pose, endRadians, RING_INNER_EDGE, LINE_COLOR, LINE_COLOR.w());
            addVertex(vertices, pose, endRadians, innerRimOuterEdge, LINE_COLOR, LINE_COLOR.w());
            addVertex(vertices, pose, startRadians, innerRimOuterEdge, LINE_COLOR, LINE_COLOR.w());
        }
    }

    private static void drawDividers(GuiGraphics graphics, int wedgeCount) {
        if (wedgeCount <= 1) return;

        float radiansPerWedge = Mth.TWO_PI / wedgeCount;
        float firstWedgeStartRadians = firstWedgeStartRadians(wedgeCount);
        float dividerOuterEdge = RING_OUTER_EDGE * DIVIDER_LENGTH_FACTOR;
        VertexConsumer vertices = graphics.bufferSource().getBuffer(RenderType.gui());
        Matrix4f pose = graphics.pose().last().pose();

        for (int wedge = 0; wedge < wedgeCount; wedge++) {
            float boundaryRadians = firstWedgeStartRadians + wedge * radiansPerWedge;
            float innerStartRadians = boundaryRadians - DIVIDER_INNER_WIDTH_RADIANS / 4f;
            float innerEndRadians = innerStartRadians + DIVIDER_INNER_WIDTH_RADIANS;
            float outerStartRadians = boundaryRadians - DIVIDER_OUTER_WIDTH_RADIANS / 4f;
            float outerEndRadians = innerStartRadians + DIVIDER_OUTER_WIDTH_RADIANS;

            addVertex(vertices, pose, innerStartRadians, RING_INNER_EDGE, LINE_COLOR, LINE_COLOR.w());
            addVertex(vertices, pose, innerEndRadians, RING_INNER_EDGE, LINE_COLOR, LINE_COLOR.w());
            addVertex(vertices, pose, outerEndRadians, dividerOuterEdge, LINE_COLOR, TRANSPARENT);
            addVertex(vertices, pose, outerStartRadians, dividerOuterEdge, LINE_COLOR, TRANSPARENT);
        }
    }

    private static float firstWedgeStartRadians(int wedgeCount) {
        return -(Mth.HALF_PI + Mth.TWO_PI / wedgeCount / 2f);
    }

    private static void addVertex(VertexConsumer vertices, Matrix4f pose,
                                  float angleRadians, float radius, Vector4f color, float alpha) {
        vertices.addVertex(pose, Mth.cos(angleRadians) * radius, Mth.sin(angleRadians) * radius, 0)
                .setColor(color.x(), color.y(), color.z(), alpha);
    }
}
