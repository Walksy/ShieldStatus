package walksy.shieldstatus.mixin;

import com.mojang.blaze3d.vertex.PoseStack;
import net.minecraft.client.gui.render.GuiRenderer;
import net.minecraft.client.gui.render.state.GuiItemRenderState;
import org.apache.commons.lang3.mutable.MutableBoolean;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import walksy.shieldstatus.render.ShieldIcons;

@Mixin(GuiRenderer.class)
public abstract class GuiRendererMixin {
    @Inject(method = "/^lambda\\$prepareItemElements\\$\\d+$/", at = @At("HEAD"))
    private void prepareItemElements(MutableBoolean hasOversizedItems, int guiScale, int atlasSize, MutableBoolean atlasChanged, PoseStack poseStack, GuiItemRenderState itemState, CallbackInfo ci) {
        if (ShieldIcons.needsRedraw(itemState.itemStackRenderState().getModelIdentity())) {
            itemState.itemStackRenderState().setAnimated();
        }
    }
}
