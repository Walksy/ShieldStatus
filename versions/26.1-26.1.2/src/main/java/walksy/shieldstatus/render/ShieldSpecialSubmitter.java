package walksy.shieldstatus.render;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import net.minecraft.client.model.object.equipment.ShieldModel;
import net.minecraft.client.renderer.OrderedSubmitNodeCollector;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.SubmitNodeCollector;
import net.minecraft.client.renderer.rendertype.RenderTypes;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.sprite.SpriteGetter;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.core.component.DataComponentMap;
import net.minecraft.core.component.DataComponents;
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
        final int color = this.state.tintedColor.getRGB();
        final BannerPatternLayers patterns = components != null ? components.getOrDefault(DataComponents.BANNER_PATTERNS, BannerPatternLayers.EMPTY) : BannerPatternLayers.EMPTY;
        final DyeColor baseColor = components != null ? components.get(DataComponents.BASE_COLOR) : null;
        submitNodeCollector.submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(this.state.shieldSheet), (pose, consumer) -> this.renderShield(pose, consumer, lightCoords, overlayCoords, color));
        int order = 1;
        if (!patterns.layers().isEmpty() || baseColor != null) {
            this.submitPatternLayer(Sheets.SHIELD_PATTERN_BASE, submitNodeCollector.order(order++), poseStack, lightCoords, overlayCoords, Objects.requireNonNullElse(baseColor, DyeColor.WHITE));
            for (int maskIndex = 0; maskIndex < MAX_PATTERNS && maskIndex < patterns.layers().size(); maskIndex++) {
                final BannerPatternLayers.Layer layer = patterns.layers().get(maskIndex);
                this.submitPatternLayer(Sheets.getShieldSprite(layer.pattern()), submitNodeCollector.order(order++), poseStack, lightCoords, overlayCoords, layer.color());
            }
        }
        if (this.state.banner != null) {
            submitNodeCollector.order(order++).submitCustomGeometry(poseStack, RenderTypes.entityTranslucent(this.state.banner), (pose, consumer) -> BannerQuad.emit(pose, consumer, lightCoords, overlayCoords, color));
        }
        if (hasFoil) {
            submitNodeCollector.order(order).submitCustomGeometry(poseStack, RenderTypes.entityGlint(), (pose, consumer) -> this.renderShield(pose, consumer, lightCoords, overlayCoords, -1));
        }
    }

    private void renderShield(final PoseStack.Pose pose, final VertexConsumer consumer, final int lightCoords, final int overlayCoords, final int color) {
        final PoseStack stack = stackOf(pose);
        this.model.handle().render(stack, consumer, lightCoords, overlayCoords, color);
        this.model.plate().render(stack, consumer, lightCoords, overlayCoords, color);
    }

    private void submitPatternLayer(final SpriteId sprite, final OrderedSubmitNodeCollector collector, final PoseStack poseStack, final int lightCoords, final int overlayCoords, final DyeColor color) {
        final TextureAtlasSprite texture = this.sprites.get(sprite);
        collector.submitCustomGeometry(poseStack, sprite.renderType(RenderTypes::entityTranslucent), (pose, consumer) -> this.model.plate().render(stackOf(pose), texture.wrap(consumer), lightCoords, overlayCoords, color.getTextureDiffuseColor()));
    }

    private static PoseStack stackOf(final PoseStack.Pose pose) {
        final PoseStack stack = new PoseStack();
        stack.last().set(pose);
        return stack;
    }
}
