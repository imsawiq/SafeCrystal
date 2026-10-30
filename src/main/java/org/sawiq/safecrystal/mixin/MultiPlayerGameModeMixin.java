package org.sawiq.safecrystal.mixin;

import net.minecraft.client.multiplayer.MultiPlayerGameMode;
import net.minecraft.client.player.LocalPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.boss.enderdragon.EndCrystal;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import org.sawiq.safecrystal.SafeCrystalClient;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

/** Stops the two client actions that set off a crystal: placing one and hitting one. */
@Mixin(MultiPlayerGameMode.class)
abstract class MultiPlayerGameModeMixin {
    @Inject(method = "useItemOn", at = @At("HEAD"), cancellable = true)
    private void safecrystal$guardPlacement(LocalPlayer player, InteractionHand hand, BlockHitResult hit,
                                            CallbackInfoReturnable<InteractionResult> cir) {
        if (!player.getItemInHand(hand).is(Items.END_CRYSTAL)) {
            return;
        }
        BlockState base = player.level().getBlockState(hit.getBlockPos());
        if (!base.is(Blocks.OBSIDIAN) && !base.is(Blocks.BEDROCK)) {
            return;
        }
        if (SafeCrystalClient.isDangerous(player.level(), hit.getBlockPos().above())) {
            SafeCrystalClient.notifyBlocked(player);
            cir.setReturnValue(InteractionResult.FAIL);
        }
    }

    @Inject(method = "attack", at = @At("HEAD"), cancellable = true)
    private void safecrystal$guardDetonation(Player player, Entity target, CallbackInfo ci) {
        if (target instanceof EndCrystal && SafeCrystalClient.isDangerous(player.level(), target.blockPosition())) {
            SafeCrystalClient.notifyBlocked(player);
            ci.cancel();
        }
    }
}
