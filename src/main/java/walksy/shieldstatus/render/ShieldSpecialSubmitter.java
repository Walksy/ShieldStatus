package walksy.shieldstatus.render;

import com.mojang.blaze3d.vertex.PoseStack;
import main.walksy.lib.api.config.value.WLColor;
import net.minecraft.client.model.object.equipment.ShieldModel;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.resources.model.sprite.SpriteGetter;
import net.minecraft.client.resources.model.sprite.SpriteId;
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

    private static final int MAX_PATTERNS = 16;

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
        final Identifier sheet = this.state.shieldSheet;
        final BannerPatternLayers patterns = components != null ? components.getOrDefault(DataComponents.BANNER_PATTERNS, BannerPatternLayers.EMPTY) : BannerPatternLayers.EMPTY;
        final DyeColor baseColor = components != null ? components.get(DataComponents.BASE_COLOR) : null;
        final boolean hasPatterns = !patterns.layers().isEmpty() || baseColor != null;
        submitNodeCollector.submitModel(this.model, Unit.INSTANCE, poseStack, RenderTypes.entityTranslucent(sheet), lightCoords, overlayCoords, color.getRGB(), null, 0, null);
        if (hasPatterns) {
            this.submitPattern(poseStack, submitNodeCollector.order(1), lightCoords, overlayCoords, Sheets.SHIELD_PATTERN_BASE, Objects.requireNonNullElse(baseColor, DyeColor.WHITE));
            for (int i = 0; i < Math.min(MAX_PATTERNS, patterns.layers().size()); i++) {
                final BannerPatternLayers.Layer layer = patterns.layers().get(i);
                this.submitPattern(poseStack, submitNodeCollector.order(i + 2), lightCoords, overlayCoords, Sheets.getShieldSprite(layer.pattern()), layer.color());
            }
        }
        final int bannerOrder = patterns.layers().size() + 2;
        if (this.state.banner != null) {
            submitNodeCollector.order(bannerOrder).submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(this.state.banner), (pose, consumer) -> BannerQuad.emit(pose, consumer, lightCoords, overlayCoords, color.getRGB()));
        }
        if (hasFoil) {
            submitNodeCollector.order(bannerOrder + 1).submitModel(this.model, Unit.INSTANCE, poseStack, RenderTypes.entityGlint(), lightCoords, overlayCoords, -1, null, 0, null);
        }
    }

    private void submitPattern(final PoseStack poseStack, final OrderedSubmitNodeCollector collector, final int lightCoords, final int overlayCoords, final SpriteId sprite, final DyeColor color) {
        collector.submitModel(this.model, Unit.INSTANCE, poseStack, sprite.renderType(RenderTypes::bannerPattern), lightCoords, overlayCoords, color.getTextureDiffuseColor(), this.sprites.get(sprite), 0, null);
    }
}
