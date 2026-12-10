package com.x29naybla.placeable_maps.mixin;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.stats.Stats;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.decoration.GlowItemFrame;
import net.minecraft.world.entity.decoration.HangingEntity;
import net.minecraft.world.entity.decoration.ItemFrame;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.Vec3;
import org.jetbrains.annotations.NotNull;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.Shadow;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ItemFrame.class)
public abstract class ItemFrameMixin extends HangingEntity {
    @Shadow
    public abstract ItemStack getItem();

    @Shadow
    public abstract void kill(@NotNull ServerLevel level);

    @Shadow
    public abstract boolean hasFramedMap();

    @Shadow
    public abstract int getRotation();

    @Shadow
    public abstract ItemStack getPickResult();

    protected ItemFrameMixin(EntityType<? extends HangingEntity> entityType, Level level) {
        super(entityType, level);
    }

    @Inject(at= {@At(value = "HEAD")}, method = "hurtServer", cancellable = true)
    private void placeableMaps_hurt(ServerLevel level, DamageSource source, float damage, CallbackInfoReturnable<Boolean> cir){
        if(this.getItem().is(Items.FILLED_MAP)) {
            if(source.getEntity() instanceof Player player && !player.isCreative()) {
                this.spawnAtLocation((ServerLevel) this.level(), this.getItem());
            }
            this.gameEvent(GameEvent.BLOCK_CHANGE, source.getEntity());
            this.playSound(SoundEvents.ITEM_FRAME_REMOVE_ITEM, 1.0F, 1.0F);
            this.kill(level);
            cir.setReturnValue(true);
        }
    }

    @Inject(at={@At(value = "HEAD")}, method = "interact", cancellable = true)
    private void placeableMaps_interact(Player player, InteractionHand hand, Vec3 location, CallbackInfoReturnable<InteractionResult> cir){
        if(this.getType() == EntityType.ITEM_FRAME && this.hasFramedMap() && player.getItemInHand(hand).is(Items.GLOW_INK_SAC) && !player.isCrouching()){
            GlowItemFrame glowItemFrame = new GlowItemFrame(this.level(), this.pos, this.getDirection());
            glowItemFrame.setItem(this.getItem());
            glowItemFrame.setRotation(this.getRotation());
            this.level().addFreshEntity(glowItemFrame);
            this.gameEvent(GameEvent.BLOCK_CHANGE, player);
            player.awardStat(Stats.ITEM_USED.get(Items.GLOW_INK_SAC));
            this.level().playSound(null, this.getPos(), SoundEvents.GLOW_INK_SAC_USE, SoundSource.BLOCKS, 1.0F, 1.0F);
            this.discard();
            if(!player.isCreative()) player.getItemInHand(hand).shrink(1);
            cir.setReturnValue(InteractionResult.SUCCESS);
        } else if(player.getItemInHand(hand).is(Items.FILLED_MAP)) {
            cir.setReturnValue(InteractionResult.FAIL);
        }
    }
}
