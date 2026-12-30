package walksy.shieldstatus.render;

import com.mojang.blaze3d.vertex.PoseStack;
import main.walksy.lib.api.config.value.WLColor;
import net.minecraft.client.model.object.equipment.ShieldModel;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.blockentity.BannerRenderer;
import net.minecraft.client.renderer.rendertype.RenderType;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.resources.model.sprite.SpriteGetter;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.util.Unit;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.level.block.entity.BannerPatternLayers;
import walksy.shieldstatus.ShieldStatus;

import java.util.Objects;


public class ShieldSpecialSubmitter {

    private final ShieldModel model;
    private final SpriteGetter sprites;
    private final ShieldSpecialConfigState state;

    public ShieldSpecialSubmitter(final ShieldModel model, final SpriteGetter sprites) {
        this.model = model;
        this.sprites = sprites;
        this.state = new ShieldSpecialConfigState();
    }

    public void submit(final ItemDisplayContext context, final DataComponentMap components, final PoseStack poseStack, final SubmitNodeCollector submitNodeCollector, final int lightCoords, final int overlayCoords, final boolean hasFoil) {
        ShieldStatus.checkDisplayContext(context);
        this.state.extractConfigState(context);
        final WLColor color = this.state.tintedColor;
        final int tint = color.getRGB();
        final Identifier sheet = this.state.shieldSheet;
        final BannerPatternLayers patterns = components != null ? components.getOrDefault(DataComponents.BANNER_PATTERNS, BannerPatternLayers.EMPTY) : BannerPatternLayers.EMPTY;
        final DyeColor baseColor = components != null ? components.get(DataComponents.BASE_COLOR) : null;
        final boolean hasPatterns = !patterns.layers().isEmpty() || baseColor != null;
        final DyeColor patternBase = Objects.requireNonNullElse(baseColor, DyeColor.WHITE);

        if ((tint >>> 24) == 0xFF) {
            this.submitOpaque(poseStack, submitNodeCollector, lightCoords, overlayCoords, hasFoil, tint, sheet, hasPatterns, patternBase, patterns);
        } else {
            this.submitSeeThrough(poseStack, submitNodeCollector, lightCoords, overlayCoords, hasFoil, tint, sheet, hasPatterns, patternBase, patterns);
        }

        if (this.state.banner != null) {
            final int bannerOrder = patterns.layers().size() + 1;
            submitNodeCollector.order(bannerOrder).submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(this.state.banner), (pose, consumer) -> BannerQuad.emit(pose, consumer, lightCoords, overlayCoords, tint));
        }
    }

    private void submitOpaque(final PoseStack poseStack, final SubmitNodeCollector collector, final int lightCoords, final int overlayCoords, final boolean hasFoil, final int tint, final Identifier sheet, final boolean hasPatterns, final DyeColor patternBase, final BannerPatternLayers patterns) {
        collector.submitModel(this.model, Unit.INSTANCE, poseStack, RenderTypes.entityCutout(sheet), lightCoords, overlayCoords, tint, null, 0);
        if (hasPatterns) {
            BannerRenderer.submitPatterns(this.sprites, poseStack, collector, lightCoords, overlayCoords, this.model, Unit.INSTANCE, false, patternBase, patterns);
        }
        if (hasFoil) {
            collector.order(patterns.layers().size() + 2).submitModel(this.model, Unit.INSTANCE, poseStack, RenderTypes.patternedShieldGlint(), lightCoords, overlayCoords, -1, null, 0);
        }
    }

    private void submitSeeThrough(final PoseStack poseStack, final SubmitNodeCollector collector, final int lightCoords, final int overlayCoords, final boolean hasFoil, final int tint, final Identifier sheet, final boolean hasPatterns, final DyeColor patternBase, final BannerPatternLayers patterns) {
        final PatternedShieldTextures.Textures baked = hasPatterns ? PatternedShieldTextures.get(sheet, patternBase, patterns) : null;
        if (baked == null) {
            collector.submitModel(this.model, Unit.INSTANCE, poseStack, translucent(sheet, hasFoil), lightCoords, overlayCoords, tint, null, 0);
            return;
        }
        final int faceColor = (tint & 0xFF000000) | 0x00FFFFFF;
        collector.submitModel(this.model, Unit.INSTANCE, poseStack, translucent(baked.frame(), hasFoil), lightCoords, overlayCoords, tint, null, 0);
        collector.submitModel(this.model, Unit.INSTANCE, poseStack, translucent(baked.face(), hasFoil), lightCoords, overlayCoords, faceColor, null, 0);
    }

    private static RenderType translucent(final Identifier texture, final boolean hasFoil) {
        return hasFoil ? RenderTypes.itemTranslucentGlint(texture) : RenderTypes.entityTranslucent(texture);
    }
}
