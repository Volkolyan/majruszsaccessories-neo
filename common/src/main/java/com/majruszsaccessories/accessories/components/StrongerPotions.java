package com.majruszsaccessories.accessories.components;

import com.majruszlibrary.events.OnItemBrewed;
import com.majruszlibrary.level.LevelHelper;
import com.majruszlibrary.math.AnyPos;
import com.majruszlibrary.math.Range;
import com.majruszsaccessories.common.AccessoryHolder;
import com.majruszsaccessories.common.AccessoryHolders;
import com.majruszsaccessories.common.BonusComponent;
import com.majruszsaccessories.common.BonusHandler;
import com.majruszsaccessories.config.RangedFloat;
import com.majruszsaccessories.items.AccessoryItem;
import com.majruszsaccessories.tooltip.TooltipHelper;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.alchemy.PotionContents;

import java.util.List;
import java.util.Optional;
import java.util.stream.StreamSupport;

public class StrongerPotions extends BonusComponent< AccessoryItem > {
    RangedFloat durationPenalty = new RangedFloat().id( "duration_penalty" ).maxRange( Range.of( 0.0f, 1.0f ) );
    RangedFloat amplifier = new RangedFloat().id( "amplifier" ).maxRange( Range.of( 1.0f, 20.0f ) );

    public static ISupplier< AccessoryItem > create( float durationPenalty, float amplifier ) {
        return handler->new StrongerPotions( handler, durationPenalty, amplifier );
    }

    protected StrongerPotions( BonusHandler< AccessoryItem > handler, float durationPenalty, float amplifier ) {
        super( handler );

        this.durationPenalty.set( durationPenalty, Range.of( 0.0f, 1.0f ) );
        this.amplifier.set( amplifier, Range.of( 1.0f, 10.0f ) );

        OnItemBrewed.listen( this::boostPotions )
                .addCondition( data->data.items.subList( 0, 3 ).stream().anyMatch( StrongerPotions::hasEffects ) );

        this.addTooltip( "majruszsaccessories.bonuses.potion_amplifier", TooltipHelper.asValue( this.amplifier ).scaleOnlyOnDetailed() );
        this.addTooltip( "majruszsaccessories.bonuses.potion_duration", TooltipHelper.asPercent( this.durationPenalty ).bonusMultiplier( -1.0f ) );

        handler.getConfig()
                .define( "stronger_potion", subconfig->{
                    this.durationPenalty.define( subconfig );
                    this.amplifier.define( subconfig );
                } );
    }

    private static boolean hasEffects( ItemStack itemStack ) {
        PotionContents contents = itemStack.get( DataComponents.POTION_CONTENTS );
        return contents != null && contents.hasEffects();
    }

    private void boostPotions( OnItemBrewed data ) {
        Player player = LevelHelper.getNearestPlayer( data.level, data.blockPos, 10.0f );
        AccessoryHolder holder = AccessoryHolders.get( player ).get( this::getItem );
        if( !holder.isValid() || holder.isBonusDisabled() ) {
            return;
        }

        data.mapPotions( potions->{
            float durationMultiplier = 1.0f - holder.apply( this.durationPenalty, -1.0f );
            int extraAmplifier = Math.round( holder.apply( this.amplifier ) );

            return potions.stream()
                    .map( itemStack->{
                        PotionContents contents = itemStack.get( DataComponents.POTION_CONTENTS );
                        if( contents == null || !contents.hasEffects() ) {
                            return itemStack;
                        }

                        ItemStack potion = new ItemStack( itemStack.getItem() );
                        potion.set(
                                DataComponents.CUSTOM_NAME,
                                Component.translatable( "majruszsaccessories.bonuses.potion_name" )
                                        .withStyle( style->style.withItalic( false ) )
                        );

                        List< MobEffectInstance > upgradedEffects = StreamSupport.stream( contents.getAllEffects().spliterator(), false )
                                .map( effect->new MobEffectInstance(
                                        effect.getEffect(),
                                        Math.max( 40, ( int )( effect.getDuration() * durationMultiplier ) ),
                                        effect.getAmplifier() + extraAmplifier
                                ) )
                                .toList();

                        potion.set(
                                DataComponents.POTION_CONTENTS,
                                new PotionContents( Optional.empty(), contents.customColor(), upgradedEffects )
                        );

                        return potion;
                    } )
                    .toList();
        } );
        this.spawnEffects( data, holder );
    }

    private void spawnEffects( OnItemBrewed data, AccessoryHolder holder ) {
        holder.getParticleEmitter()
                .count( 6 )
                .position( AnyPos.from( data.blockPos ).center().vec3() )
                .emit( data.getServerLevel() );
    }
}
