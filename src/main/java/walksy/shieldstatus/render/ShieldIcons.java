package walksy.shieldstatus.render;

import net.minecraft.resources.Identifier;
import net.minecraft.world.item.ItemDisplayContext;
import org.jetbrains.annotations.Nullable;
import walksy.shieldstatus.ShieldStatus;
import walksy.shieldstatus.config.ShieldStatusConfig;

import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;

public final class ShieldIcons {
    private static final int MAX_REMEMBERED = 256;
    private static final Look VANILLA = new Look(-1, null, null);
    private static final ShieldSpecialConfigState STATE = new ShieldSpecialConfigState();
    private static final Map<Object, Look> DRAWN = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(final Map.Entry<Object, Look> eldest) {
            return this.size() > MAX_REMEMBERED;
        }
    };

    private record Look(int color, @Nullable Identifier sheet, @Nullable Identifier banner) {
    }

    private ShieldIcons() {
    }

    public static boolean needsRedraw(final Object modelIdentity) {
        ShieldLocation.beginIcon(modelIdentity);
        if (!(modelIdentity instanceof final List<?> elements) || !ShieldLocation.marks(elements)) {
            return false;
        }
        final Look look = currentLook();
        return !look.equals(DRAWN.put(modelIdentity, look));
    }

    public static void forget() {
        DRAWN.clear();
    }

    private static Look currentLook() {
        if (!ShieldStatusConfig.modEnabled) {
            return VANILLA;
        }
        ShieldStatus.checkDisplayContext(ItemDisplayContext.GUI);
        STATE.extractConfigState(ItemDisplayContext.GUI);
        return new Look(STATE.tintedColor.getRGB(), STATE.shieldSheet, STATE.banner);
    }
}
