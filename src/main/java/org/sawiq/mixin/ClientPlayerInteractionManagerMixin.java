package org.sawiq.mixin;

import net.minecraft.block.Block;
import net.minecraft.block.BlockState;
import net.minecraft.block.Blocks;
import net.minecraft.client.MinecraftClient;
import net.minecraft.client.network.ClientPlayerEntity;
import net.minecraft.client.network.ClientPlayerInteractionManager;
import net.minecraft.entity.Entity;
import net.minecraft.entity.decoration.EndCrystalEntity;
import net.minecraft.entity.player.PlayerEntity;
import net.minecraft.item.ItemStack;
import net.minecraft.item.Items;
import net.minecraft.util.ActionResult;
import net.minecraft.util.Hand;
import net.minecraft.util.Formatting;
import net.minecraft.util.hit.BlockHitResult;
import net.minecraft.util.math.BlockPos;
import net.minecraft.world.World;
import org.sawiq.SafeCrystalLogic;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.injection.At;
import org.spongepowered.asm.mixin.injection.Inject;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfo;
import org.spongepowered.asm.mixin.injection.callback.CallbackInfoReturnable;

@Mixin(ClientPlayerInteractionManager.class)
public class ClientPlayerInteractionManagerMixin {

    @Inject(method = "interactBlock", at = @At("HEAD"), cancellable = true)
    private void safecrystal$interactBlock(ClientPlayerEntity player, Hand hand, BlockHitResult hitResult, CallbackInfoReturnable<ActionResult> cir) {
        if (player == null || player.getEntityWorld() == null) {
            return;
        }

        World world = player.getEntityWorld();

        ItemStack stack = player.getStackInHand(hand);
        if (stack == null || stack.getItem() != Items.END_CRYSTAL) {
            return;
        }

        BlockPos pos = hitResult.getBlockPos();
        BlockState state = world.getBlockState(pos);
        Block block = state.getBlock();
        if (block != Blocks.OBSIDIAN && block != Blocks.BEDROCK) {
            return;
        }

        if (SafeCrystalLogic.shouldBlockCrystalPlacement(world, pos)) {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client != null && client.player != null) {
                client.player.sendMessage(net.minecraft.text.Text.translatable("message.safecrystal.blocked").formatted(Formatting.GOLD), true);
            }
            cir.setReturnValue(ActionResult.FAIL);
        }
    }

    @Inject(method = "attackEntity", at = @At("HEAD"), cancellable = true)
    private void safecrystal$attackEntity(PlayerEntity player, Entity target, CallbackInfo ci) {
        if (!(target instanceof EndCrystalEntity)) {
            return;
        }
        if (player == null || player.getEntityWorld() == null) {
            return;
        }

        World world = player.getEntityWorld();
        BlockPos pos = target.getBlockPos();
        if (SafeCrystalLogic.shouldBlockCrystalPlacement(world, pos)) {
            MinecraftClient client = MinecraftClient.getInstance();
            if (client != null && client.player != null) {
                client.player.sendMessage(net.minecraft.text.Text.translatable("message.safecrystal.blocked").formatted(Formatting.GOLD), true);
            }
            ci.cancel();
        }
    }
}
