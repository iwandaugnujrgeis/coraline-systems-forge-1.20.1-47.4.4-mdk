package net.zharok01.coralinesystems.client.texture;

import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.common.ForgeConfigSpec;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.fml.ModLoadingContext;
import net.minecraftforge.fml.config.ModConfig;
import net.minecraftforge.fml.event.config.ModConfigEvent;
import net.zharok01.coralinesystems.CoralineSystems;

import java.util.HashMap;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;

public final class CoralineTextureOmissionConfig {

    private static final ForgeConfigSpec.Builder BUILDER = new ForgeConfigSpec.Builder();
    public static final ForgeConfigSpec SPEC;

    private static final ForgeConfigSpec.BooleanValue ENABLED;
    private static final ForgeConfigSpec.ConfigValue<List<? extends String>> OMITTED_ATLAS_SPRITES;
    private static volatile Map<ResourceLocation, Set<ResourceLocation>> omittedSpritesByAtlas = Map.of();

    static {
        BUILDER.comment(
                "Experimental client-side texture-atlas sprite omission.",
                "Omitted sprites render as missing textures if anything requests them.",
                "Only add sprite IDs that have been verified as unused.",
                "Changes apply on the next resource reload (F3+T)."
        );
        ENABLED = BUILDER.define("enabled", false);
        OMITTED_ATLAS_SPRITES = BUILDER
                .comment(
                        "Each entry is atlas definition ID|sprite ID.",
                        "Atlas definition IDs include minecraft:blocks, minecraft:chests, minecraft:signs, minecraft:beds,",
                        "minecraft:shulker_boxes, minecraft:banner_patterns, minecraft:shield_patterns,",
                        "minecraft:armor_trims, minecraft:decorated_pot.",
                        "Example: minecraft:blocks|minecraft:item/music_disc_otherside",
                        "Malformed entries are logged and skipped."
                )
                .defineList("omitted_atlas_sprites", List.of(), value -> value instanceof String);
        SPEC = BUILDER.build();
    }

    private CoralineTextureOmissionConfig() {
    }

    @SuppressWarnings("removal")
    public static void register(IEventBus modEventBus) {
        ModLoadingContext.get().registerConfig(
                ModConfig.Type.CLIENT,
                SPEC,
                "coraline_systems_texture_omissions.toml"
        );
        modEventBus.addListener(CoralineTextureOmissionConfig::onConfigLoad);
        modEventBus.addListener(CoralineTextureOmissionConfig::onConfigReload);
    }

    public static Set<ResourceLocation> getOmittedSprites(ResourceLocation atlasId) {
        return ENABLED.get() ? omittedSpritesByAtlas.getOrDefault(atlasId, Set.of()) : Set.of();
    }

    private static void onConfigLoad(ModConfigEvent.Loading event) {
        refreshOmittedSpriteIds(event);
    }

    private static void onConfigReload(ModConfigEvent.Reloading event) {
        refreshOmittedSpriteIds(event);
    }

    private static void refreshOmittedSpriteIds(ModConfigEvent event) {
        if (event.getConfig().getSpec() != SPEC) {
            return;
        }

        Map<ResourceLocation, Set<ResourceLocation>> refreshed = new HashMap<>();
        for (String entry : OMITTED_ATLAS_SPRITES.get()) {
            AtlasSpriteId parsedEntry = AtlasSpriteId.parse(entry);
            if (parsedEntry == null) {
                CoralineSystems.LOGGER.error("Ignoring invalid atlas sprite entry in omission config: {}", entry);
                continue;
            }
            refreshed.computeIfAbsent(parsedEntry.atlasId(), atlasId -> new HashSet<>()).add(parsedEntry.spriteId());
        }

        refreshed.replaceAll((atlasId, sprites) -> Set.copyOf(sprites));
        omittedSpritesByAtlas = Map.copyOf(refreshed);
        CoralineSystems.LOGGER.info(
                "Loaded {} texture omission entries for {} atlases",
                refreshed.values().stream().mapToInt(Set::size).sum(),
                refreshed.size()
        );
    }

    private record AtlasSpriteId(ResourceLocation atlasId, ResourceLocation spriteId) {

        private static AtlasSpriteId parse(String entry) {
            int separatorIndex = entry.indexOf('|');
            if (separatorIndex <= 0 || separatorIndex == entry.length() - 1
                    || entry.indexOf('|', separatorIndex + 1) != -1) {
                return null;
            }

            ResourceLocation atlasId = ResourceLocation.tryParse(entry.substring(0, separatorIndex));
            ResourceLocation spriteId = ResourceLocation.tryParse(entry.substring(separatorIndex + 1));
            return atlasId == null || spriteId == null ? null : new AtlasSpriteId(atlasId, spriteId);
        }
    }
}
