package walksy.shieldstatus.render;

import net.minecraft.world.item.ItemDisplayContext;

import java.util.List;

public enum ShieldLocation {
    HAND,
    HOTBAR,
    INVENTORY;

    private static boolean drawingHotbarSlot;
    private static boolean drawingHotbarIcon;

    public static ShieldLocation of(final ItemDisplayContext context) {
        if (context != ItemDisplayContext.GUI) {
            return HAND;
        }
        return drawingHotbarSlot || drawingHotbarIcon ? HOTBAR : INVENTORY;
    }

    public static void setDrawingHotbarSlot(final boolean drawing) {
        drawingHotbarSlot = drawing;
    }

    public static ShieldLocation ofIcon(final boolean hotbarDiffers) {
        return drawingHotbarSlot && hotbarDiffers ? HOTBAR : INVENTORY;
    }

    public static boolean marks(final List<?> modelIdentity) {
        return modelIdentity.contains(INVENTORY) || modelIdentity.contains(HOTBAR);
    }

    public static void beginIcon(final Object modelIdentity) {
        drawingHotbarIcon = modelIdentity instanceof final List<?> elements && elements.contains(HOTBAR);
    }
}
