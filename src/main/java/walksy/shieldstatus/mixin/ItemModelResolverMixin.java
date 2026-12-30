package walksy.shieldstatus.mixin;

import net.minecraft.client.renderer.item.ItemModelResolver;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.core.component.DataComponents;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.ItemOwner;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.ShieldItem;
import net.minecraft.world.level.Level;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Unique;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import walksy.shieldstatus.config.ShieldStatusConfig;
import walksy.shieldstatus.render.ShieldLocation;

@Mixin(ItemModelResolver.class)
public abstract class ItemModelResolverMixin {
    @Unique
    private static final Identifier SHIELD_MODEL = Identifier.withDefaultNamespace("shield");

    @Inject(method = "updateForTopItem", at = @At("TAIL"))
    private void markShieldIcon(final ItemStackRenderState state, final ItemStack stack, final ItemDisplayContext context, final Level level, final ItemOwner owner, final int seed, final CallbackInfo ci) {
        if (context == ItemDisplayContext.GUI && usesShieldModel(stack)) {
            state.appendModelIdentityElement(ShieldLocation.ofIcon(ShieldStatusConfig.hotbarDiffersFromInventory()));
        }
    }

    @Unique
    private static boolean usesShieldModel(final ItemStack stack) {
        return stack.getItem() instanceof ShieldItem || SHIELD_MODEL.equals(stack.get(DataComponents.ITEM_MODEL));
    }
}
