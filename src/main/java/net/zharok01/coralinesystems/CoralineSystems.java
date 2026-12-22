package net.zharok01.coralinesystems;

import com.mojang.logging.LogUtils;
import net.minecraft.core.cauldron.CauldronInteraction;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.stats.StatFormatter;
import net.minecraft.stats.Stats;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.Rarity;
import net.minecraft.world.item.alchemy.Potion;
import net.minecraft.world.item.alchemy.PotionBrewing;
import net.minecraft.world.item.alchemy.Potions;
import net.minecraftforge.event.BuildCreativeModeTabContentsEvent;
import net.minecraftforge.eventbus.api.IEventBus;
import net.minecraftforge.registries.ForgeRegistries;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.fml.event.lifecycle.FMLCommonSetupEvent;
import net.minecraftforge.fml.javafmlmod.FMLJavaModLoadingContext;
import com.github.alexthe666.alexsmobs.entity.EntityElephant;
import net.zharok01.coralinesystems.block.CentrifugeBlockEntity;
import net.zharok01.coralinesystems.client.entity.skin.CoralineSkinConfig;
import net.zharok01.coralinesystems.client.texture.CoralineTextureOmissionConfig;
import net.zharok01.coralinesystems.mixin.accessor.BlockBehaviourAccessor;
import net.zharok01.coralinesystems.mixin.accessor.PotionBrewingAccessor;
import net.zharok01.coralinesystems.registry.*;
import net.zharok01.coralinesystems.util.MinecartGameRules;
import net.zharok01.coralinesystems.util.block.BrewingCauldronInteractions;
import org.slf4j.Logger;

import java.util.List;

@Mod(CoralineSystems.MOD_ID)
public class CoralineSystems {
    public static final String MOD_ID = "coraline_systems";
    public static final Logger LOGGER = LogUtils.getLogger();

    public static ResourceLocation of(String path) {
        return ResourceLocation.tryBuild(MOD_ID, path);
    }

    @SuppressWarnings("removal")
    public CoralineSystems() {
        CoralineIntegrityChecker.verifyIntegrity();

        MinecartGameRules.bootstrap();

        @SuppressWarnings("unused")
        Rarity unusedRarityInitTrigger = CoralineRarity.SPECIAL;

        IEventBus bus = FMLJavaModLoadingContext.get().getModEventBus();

        CoralineBlocks.register(bus);
        CoralineItems.register(bus);
        CoralineRecipeSerializers.register(bus);
        IsotopicEntities.register(bus);
        CoralineSounds.register(bus);
        CoralineBlockEntities.register(bus);
        CoralineMenuTypes.register(bus);
        CoralineStats.register(bus);
        CoralineSerializers.register(bus);
        CoralineEffects.register(bus);
        CoralinePotions.register(bus);
        CoralineParticles.register(bus);
        CoralineFeatures.register(bus);
        CoralineTreeDecoratorTypes.register(bus);
        CoralineStructures.init(bus);
        CoralineFoliagePlacers.register(bus);
        CoralineTrunkPlacers.register(bus);

        // CoralineTextureOmissionConfig.register(bus);
        CoralineSkinConfig.register();

        bus.addListener(this::commonSetup);
        bus.addListener(this::addCreative);
    }

    private void commonSetup(final FMLCommonSetupEvent event) {
        CoralinePacketHandler.register();

        event.enqueueWork(() -> {
            CoralineTriggers.init();
            BrewingCauldronInteractions.bootstrap();
            CauldronInteraction.WATER.put(Items.WRITABLE_BOOK, CauldronInteraction.DYED_ITEM);
            CauldronInteraction.WATER.put(Items.WRITTEN_BOOK, CauldronInteraction.DYED_ITEM);
            ((BlockBehaviourAccessor) ForgeRegistries.BLOCKS
                    .getValue(ResourceLocation.fromNamespaceAndPath("upgrade_aquatic", "river_leaves")))
                    .setSoundType(CoralineSoundTypes.LEAVES);
            ((BlockBehaviourAccessor) ForgeRegistries.BLOCKS
                    .getValue(ResourceLocation.fromNamespaceAndPath("atmospheric", "rosewood_leaves")))
                    .setSoundType(CoralineSoundTypes.LEAVES);
            CentrifugeBlockEntity.registerDispenserBehavior(CoralineItems.ORB.get());
            CoralineBlocks.registerFlammables();

            List<PotionBrewing.Mix<Potion>> potionMixes = PotionBrewingAccessor.coraline$getPotionMixes();
            potionMixes.removeIf(mix -> mix.from.get() == Potions.AWKWARD
                    || mix.to.get() == Potions.AWKWARD);

            List<PotionBrewing.Mix<Potion>> glowstoneMixes = potionMixes.stream()
                    .filter(mix -> {
                        ItemStack[] ingredients = mix.ingredient.getItems();
                        return ingredients.length == 1 && ingredients[0].getItem() == Items.GLOWSTONE_DUST;
                    })
                    .toList();
            potionMixes.removeAll(glowstoneMixes);
            for (PotionBrewing.Mix<Potion> mix : glowstoneMixes) {
                PotionBrewingAccessor.coraline$invokeAddMix(
                        mix.from.get(), CoralineItems.PIXIE_DUST.get(), mix.to.get());
            }

            PotionBrewingAccessor.coraline$invokeAddMix(Potions.WATER, Items.GOLDEN_CARROT, Potions.NIGHT_VISION);
            PotionBrewingAccessor.coraline$invokeAddMix(Potions.WATER, Items.MAGMA_CREAM, Potions.FIRE_RESISTANCE);
            PotionBrewingAccessor.coraline$invokeAddMix(Potions.WATER, Items.RABBIT_FOOT, Potions.LEAPING);
            PotionBrewingAccessor.coraline$invokeAddMix(Potions.WATER, Items.TURTLE_HELMET, Potions.TURTLE_MASTER);
            PotionBrewingAccessor.coraline$invokeAddMix(Potions.WATER, Items.SUGAR, Potions.SWIFTNESS);
            PotionBrewingAccessor.coraline$invokeAddMix(Potions.WATER, Items.PUFFERFISH, Potions.WATER_BREATHING);
            PotionBrewingAccessor.coraline$invokeAddMix(Potions.WATER, Items.GLISTERING_MELON_SLICE, Potions.HEALING);
            PotionBrewingAccessor.coraline$invokeAddMix(Potions.WATER, Items.SPIDER_EYE, Potions.POISON);
            PotionBrewingAccessor.coraline$invokeAddMix(Potions.WATER, Items.GHAST_TEAR, Potions.REGENERATION);
            PotionBrewingAccessor.coraline$invokeAddMix(Potions.WATER, Items.BLAZE_POWDER, Potions.STRENGTH);
            PotionBrewingAccessor.coraline$invokeAddMix(Potions.WATER, Items.FEATHER, Potions.SLOW_FALLING);

            PotionBrewingAccessor.coraline$invokeAddMix(Potions.WATER, CoralineItems.DIMENSIONAL_SHARD.get(),
                    CoralinePotions.CLARITY.get());
            PotionBrewingAccessor.coraline$invokeAddMix(CoralinePotions.CLARITY.get(), Items.REDSTONE,
                    CoralinePotions.LONG_CLARITY.get());

            CoralineBlocks.CARPET.forEach(
                    (dyeColor, carpet) -> EntityElephant.DYE_COLOR_ITEM_MAP.put(dyeColor, carpet.get().asItem()));

            CoralineStats.STATS.getEntries().forEach(stat -> Stats.CUSTOM.get(stat.get(), StatFormatter.DEFAULT));
        });
    }

    private void addCreative(BuildCreativeModeTabContentsEvent event) {
        if (event.getTabKey() == CreativeModeTabs.FUNCTIONAL_BLOCKS) {
            event.getEntries().putAfter(
                    Items.TORCH.getDefaultInstance(),
                    CoralineBlocks.TORCH.get().asItem().getDefaultInstance(),
                    CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
            event.getEntries().putAfter(
                    CoralineBlocks.TORCH.get().asItem().getDefaultInstance(),
                    CoralineBlocks.PIXIE_TORCH.get().asItem().getDefaultInstance(),
                    CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS);
        }
    }
}