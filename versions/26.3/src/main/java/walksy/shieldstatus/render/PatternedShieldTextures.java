package walksy.shieldstatus.render;

import com.mojang.blaze3d.platform.NativeImage;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.renderer.texture.AbstractTexture;
import net.minecraft.client.renderer.texture.DynamicTexture;
import net.minecraft.client.renderer.texture.TextureManager;
import net.minecraft.client.resources.model.sprite.SpriteId;
import net.minecraft.resources.Identifier;
import net.minecraft.server.packs.resources.Resource;
import net.minecraft.world.item.DyeColor;
import net.minecraft.world.level.block.entity.BannerPatternLayers;
import org.jetbrains.annotations.Nullable;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.util.LinkedHashMap;
import java.util.Map;
import java.util.Optional;


public final class PatternedShieldTextures {
    private static final Logger LOGGER = LoggerFactory.getLogger("ShieldStatus");
    private static final int MAX_ENTRIES = 32;
    private static final int MAX_LAYERS = 16;
    private static int nextId;

    public record Textures(Identifier frame, Identifier face) {
    }

    private record Key(Identifier sheet, DyeColor baseColor, BannerPatternLayers patterns) {
    }

    private static final Map<Key, Textures> CACHE = new LinkedHashMap<>(16, 0.75f, true) {
        @Override
        protected boolean removeEldestEntry(final Map.Entry<Key, Textures> eldest) {
            if (this.size() > MAX_ENTRIES) {
                release(eldest.getValue());
                return true;
            }
            return false;
        }
    };

    private PatternedShieldTextures() {
    }

    public static @Nullable Textures get(final Identifier sheet, final DyeColor baseColor, final BannerPatternLayers patterns) {
        final Key key = new Key(sheet, baseColor, patterns);
        final Textures cached = CACHE.get(key);
        if (cached != null || CACHE.containsKey(key)) {
            return cached;
        }
        final Textures built = build(key);
        CACHE.put(key, built);
        return built;
    }

    private static @Nullable Textures build(final Key key) {
        final NativeImage sheet = readSheet(key.sheet());
        if (sheet == null) {
            return null;
        }
        final int width = sheet.getWidth();
        final int height = sheet.getHeight();
        final NativeImage face = new NativeImage(width, height, true);
        try {
            composite(face, Sheets.SHIELD_PATTERN_BASE, key.baseColor());
            final int count = Math.min(MAX_LAYERS, key.patterns().layers().size());
            for (int i = 0; i < count; i++) {
                final BannerPatternLayers.Layer layer = key.patterns().layers().get(i);
                composite(face, Sheets.getShieldSprite(layer.pattern()), layer.color());
            }
            final NativeImage frame = new NativeImage(width, height, true);
            for (int y = 0; y < height; y++) {
                for (int x = 0; x < width; x++) {
                    final int pixel = sheet.getPixel(x, y);
                    final int coverage = face.getPixel(x, y) >>> 24;
                    final int alpha = (pixel >>> 24) * (255 - coverage) / 255;
                    frame.setPixel(x, y, alpha << 24 | (pixel & 0x00FFFFFF));
                }
            }
            final int id = nextId++;
            return new Textures(register("frame/" + id, frame), register("face/" + id, face));
        } catch (final RuntimeException e) {
            LOGGER.error("Failed to bake see-through shield pattern texture", e);
            face.close();
            return null;
        } finally {
            sheet.close();
        }
    }

    private static void composite(final NativeImage target, final SpriteId sprite, final DyeColor dye) {
        final Identifier location = sprite.texture().withPath(path -> "textures/" + path + ".png");
        final NativeImage layer = readResource(location);
        if (layer == null) {
            LOGGER.warn("Missing shield pattern texture {}", location);
            return;
        }
        try {
            final int tint = dye.getTextureDiffuseColor();
            final int tr = (tint >> 16) & 0xFF;
            final int tg = (tint >> 8) & 0xFF;
            final int tb = tint & 0xFF;
            final int width = target.getWidth();
            final int height = target.getHeight();
            for (int y = 0; y < height; y++) {
                final int sy = y * layer.getHeight() / height;
                for (int x = 0; x < width; x++) {
                    final int src = layer.getPixel(x * layer.getWidth() / width, sy);
                    final int sa = src >>> 24;
                    if (sa == 0) {
                        continue;
                    }
                    final int sr = ((src >> 16) & 0xFF) * tr / 255;
                    final int sg = ((src >> 8) & 0xFF) * tg / 255;
                    final int sb = (src & 0xFF) * tb / 255;
                    target.setPixel(x, y, over(sa, sr, sg, sb, target.getPixel(x, y)));
                }
            }
        } finally {
            layer.close();
        }
    }

    private static int over(final int sa, final int sr, final int sg, final int sb, final int dst) {
        final int da = dst >>> 24;
        final int dw = da * (255 - sa) / 255;
        final int oa = sa + dw;
        if (oa == 0) {
            return 0;
        }
        final int or = (sr * sa + ((dst >> 16) & 0xFF) * dw) / oa;
        final int og = (sg * sa + ((dst >> 8) & 0xFF) * dw) / oa;
        final int ob = (sb * sa + (dst & 0xFF) * dw) / oa;
        return oa << 24 | or << 16 | og << 8 | ob;
    }

    private static Identifier register(final String name, final NativeImage image) {
        final Identifier id = Identifier.fromNamespaceAndPath("shieldstatus", "see_through_shield/" + name);
        Minecraft.getInstance().getTextureManager().register(id, new DynamicTexture(id::toString, image));
        return id;
    }

    private static void release(final @Nullable Textures textures) {
        if (textures == null) {
            return;
        }
        final TextureManager manager = Minecraft.getInstance().getTextureManager();
        manager.release(textures.frame());
        manager.release(textures.face());
    }

    private static @Nullable NativeImage readSheet(final Identifier location) {
        final AbstractTexture texture = Minecraft.getInstance().getTextureManager().getTexture(location);
        if (texture instanceof final DynamicTexture dynamic && dynamic.getPixels() != null) {
            final NativeImage pixels = dynamic.getPixels();
            final NativeImage copy = new NativeImage(pixels.getWidth(), pixels.getHeight(), false);
            copy.copyFrom(pixels);
            return copy;
        }
        return readResource(location);
    }

    private static @Nullable NativeImage readResource(final Identifier location) {
        final Optional<Resource> resource = Minecraft.getInstance().getResourceManager().getResource(location);
        if (resource.isEmpty()) {
            return null;
        }
        try (final InputStream in = resource.get().open()) {
            return NativeImage.read(in);
        } catch (final IOException e) {
            LOGGER.error("Failed to read texture {}", location, e);
            return null;
        }
    }
}
