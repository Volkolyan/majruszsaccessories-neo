package com.majruszsaccessories.recipes;

import com.majruszlibrary.math.Range;
import com.majruszsaccessories.MajruszsAccessories;
import com.majruszsaccessories.common.AccessoryHolder;
import com.majruszsaccessories.config.Config;
import net.minecraft.core.HolderLookup;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CustomRecipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.SimpleCraftingRecipeSerializer;
import net.minecraft.world.level.Level;

import java.util.function.Supplier;

public class CombineAccessoriesRecipe extends CustomRecipe {
    public static Supplier< RecipeSerializer< ? > > create() {
        return ()->new SimpleCraftingRecipeSerializer<>( CombineAccessoriesRecipe::new );
    }

    public CombineAccessoriesRecipe( CraftingBookCategory category ) {
        super( category );
    }

    @Override
    public boolean matches( CraftingInput input, Level level ) {
        RecipeData data = RecipeData.build( input );

        return data.getAccessoriesSize() > 1
                && data.hasIdenticalItemTypes()
                && data.getMaxBonus() < Config.Efficiency.RANGE.to
                && data.getBoostersSize() == 0
                && data.getCardsSize() == 0;
    }

    @Override
    public ItemStack assemble( CraftingInput input, HolderLookup.Provider provider ) {
        RecipeData data = RecipeData.build( input );
        float craftingMaxBonus = data.getMaxBonus();
        float minBonus = craftingMaxBonus - 0.02f * ( data.getAccessoriesSize() - 1 );
        float maxBonus = craftingMaxBonus + 0.07f * ( data.getAccessoriesSize() - 1 );

        return AccessoryHolder.create( data.getAccessory( 0 ).getItem() ).setBonus( Range.of( minBonus, maxBonus ) ).getItemStack();
    }

    @Override
    public boolean canCraftInDimensions( int width, int height ) {
        return width * height >= 2;
    }

    @Override
    public RecipeSerializer< ? > getSerializer() {
        return MajruszsAccessories.COMBINE_ACCESSORIES_RECIPE.get();
    }
}
