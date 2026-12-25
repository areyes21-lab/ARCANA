package com.arcana;

import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

public class GrimoireItem extends Item {
    public GrimoireItem(Properties properties) { super(properties); }

    public static ItemStack boundTo(Player player) {
        ItemStack stack = new ItemStack(Arcana.GRIMOIRE.get());
        stack.getOrCreateTag().putUUID("owner", player.getUUID());
        return stack;
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack stack = player.getItemInHand(hand);
        if (player instanceof ServerPlayer sp) {
            if (stack.getTag() == null || !stack.getTag().hasUUID("owner")
                    || !stack.getTag().getUUID("owner").equals(sp.getUUID())) {
                sp.sendSystemMessage(Component.literal("Este grimorio no te pertenece."));
                return InteractionResultHolder.fail(stack);
            }
            ArcanaEvents.showStatus(sp);
        }
        return InteractionResultHolder.sidedSuccess(stack, level.isClientSide);
    }
}
