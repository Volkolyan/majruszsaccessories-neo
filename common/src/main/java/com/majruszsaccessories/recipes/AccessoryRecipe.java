package com.majruszsaccessories.recipes;

import com.majruszlibrary.math.Range;
import com.majruszsaccessories.MajruszsAccessories;
import com.majruszsaccessories.common.AccessoryHolder;
import com.majruszsaccessories.config.Config;
import com.majruszsaccessories.items.AccessoryItem;
import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.level.Level;

import java.util.List;
import java.util.function.Supplier;

public class AccessoryRecipe extends CustomRecipe {
    final AccessoryItem result;
    final List< AccessoryItem > ingredients;

    public static Supplier< RecipeSerializer< ? > > create() {
        return Serializer::new;
    }

    public AccessoryRecipe( AccessoryItem result, List< AccessoryItem > ingredients ) {
        super( CraftingBookCategory.EQUIPMENT );

        this.result = result;
        this.ingredients = ingredients;
    }

    @Override
    public boolean matches( CraftingInput input, Level level ) {
        RecipeData data = RecipeData.build( input );

        return data.getCardsSize() == 0
                && data.getBoostersSize() == 0
                && data.getAccessoriesSize() == this.ingredients.size()
                && this.ingredients.stream().allMatch( data::hasAccessory );
    }

    @Override
    public ItemStack assemble( CraftingInput input, HolderLookup.Provider provider ) {
        RecipeData data = RecipeData.build( input );
        float average = data.getAverageBonus();
        float std = data.getStandardDeviation();
        float minBonus = Config.Efficiency.RANGE.clamp( average - std );
        float maxBonus = Config.Efficiency.RANGE.clamp( average + std );

        return AccessoryHolder.create( this.result ).setBonus( Range.of( minBonus, maxBonus ) ).getItemStack();
    }

    @Override
    public boolean canCraftInDimensions( int width, int height ) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer< ? > getSerializer() {
        return MajruszsAccessories.ACCESSORY_RECIPE.get();
    }

    public static class Serializer implements RecipeSerializer< AccessoryRecipe > {
        private static final Codec< AccessoryItem > ACCESSORY_ITEM_CODEC = BuiltInRegistries.ITEM.byNameCodec().flatXmap(
                item->item instanceof AccessoryItem accessory ? DataResult.success( accessory ) : DataResult.error( ()->"Item is not an AccessoryItem: " + item ),
                DataResult::success
        );

        private static final MapCodec< AccessoryRecipe > CODEC = RecordCodecBuilder.mapCodec( instance->instance.group(
                ACCESSORY_ITEM_CODEC.fieldOf( "result" ).forGetter( recipe->recipe.result ),
                ACCESSORY_ITEM_CODEC.listOf().fieldOf( "ingredients" ).validate(
                        list->list.isEmpty() ? DataResult.error( ()->"No ingredients for accessory recipe" ) : DataResult.success( list )
                ).forGetter( recipe->recipe.ingredients )
        ).apply( instance, AccessoryRecipe::new ) );

        private static final StreamCodec< RegistryFriendlyByteBuf, AccessoryItem > ACCESSORY_STREAM_CODEC = ByteBufCodecs.fromCodecWithRegistries(
                ACCESSORY_ITEM_CODEC
        );

        private static final StreamCodec< RegistryFriendlyByteBuf, AccessoryRecipe > STREAM_CODEC = StreamCodec.composite(
                ACCESSORY_STREAM_CODEC, recipe->recipe.result,
                ACCESSORY_STREAM_CODEC.apply( ByteBufCodecs.list() ), recipe->recipe.ingredients,
                AccessoryRecipe::new
        );

        @Override
        public MapCodec< AccessoryRecipe > codec() {
            return CODEC;
        }

        @Override
        public StreamCodec< RegistryFriendlyByteBuf, AccessoryRecipe > streamCodec() {
            return STREAM_CODEC;
        }
    }
}
