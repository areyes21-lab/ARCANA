package com.arcana;

import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.monster.Enemy;
import net.minecraft.world.level.GameRules;
import net.minecraftforge.event.RegisterCommandsEvent;
import net.minecraftforge.event.entity.living.LivingDeathEvent;
import net.minecraftforge.event.entity.player.PlayerEvent;
import net.minecraftforge.event.server.ServerStartedEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;
import net.minecraftforge.fml.common.Mod;

@Mod.EventBusSubscriber(modid = Arcana.ID)
public final class ArcanaEvents {

    @SubscribeEvent
    public static void onStart(ServerStartedEvent e) {
        if (ArcanaConfig.KEEP_INVENTORY.get()) {
            e.getServer().getGameRules().getRule(GameRules.RULE_KEEPINVENTORY).set(true, e.getServer());
        }
    }

    private static boolean isOwner(ServerPlayer p) {
        String configured = ArcanaConfig.OWNER_UUID.get().trim();
        if (!configured.isEmpty()) return configured.equalsIgnoreCase(p.getStringUUID());
        return p.server.isSingleplayerOwner(p.getGameProfile());
    }

    @SubscribeEvent
    public static void onLogin(PlayerEvent.PlayerLoggedInEvent e) {
        if (!(e.getEntity() instanceof ServerPlayer p)) return;
        ArcanaData data = ArcanaData.get(p.server);
        if (data.find(p.getUUID()) == null && isOwner(p)) {
            data.assign(p.getUUID(), Grimoire.DEMONIO);
            give(p);
            p.sendSystemMessage(Component.literal("El Grimorio del Demonio te ha reconocido."));
        }
    }

    private static void give(ServerPlayer p) {
        if (!p.getInventory().add(GrimoireItem.boundTo(p))) p.drop(GrimoireItem.boundTo(p), false);
    }

    public static void showStatus(ServerPlayer p) {
        ArcanaData.Profile profile = ArcanaData.get(p.server).find(p.getUUID());
        if (profile == null) {
            p.sendSystemMessage(Component.literal("Aún no tienes grimorio. Usa /arcana ceremonia"));
            return;
        }
        String xp = profile.level == ArcanaData.MAX_LEVEL ? "máximo" : profile.xp + "/" + profile.xpToNext();
        p.sendSystemMessage(Component.literal("Grimorio: " + profile.grimoire.displayName()
                + " | Nivel " + profile.level + " | XP " + xp
                + " | Espacios de hechizo " + profile.unlockedSpells() + "/5"));
    }

    private static int ceremony(ServerPlayer p) {
        ArcanaData data = ArcanaData.get(p.server);
        if (data.find(p.getUUID()) != null) {
            showStatus(p);
            return 0;
        }
        // DEMONIO es el último valor y queda fuera del sorteo.
        Grimoire g = Grimoire.values()[p.getRandom().nextInt(Grimoire.values().length - 1)];
        data.assign(p.getUUID(), g);
        give(p);
        p.sendSystemMessage(Component.literal("Has recibido el grimorio de " + g.displayName() + "."));
        return 1;
    }

    private static int recover(ServerPlayer p) {
        if (ArcanaData.get(p.server).find(p.getUUID()) == null
                || p.getInventory().contains(GrimoireItem.boundTo(p))) return 0;
        give(p);
        return 1;
    }

    @SubscribeEvent
    public static void onCommands(RegisterCommandsEvent e) {
        e.getDispatcher().register(Commands.literal("arcana")
                .then(Commands.literal("ceremonia").executes(c -> ceremony(c.getSource().getPlayerOrException())))
                .then(Commands.literal("recuperar").executes(c -> recover(c.getSource().getPlayerOrException())))
                .then(Commands.literal("info").executes(c -> {
                    showStatus(c.getSource().getPlayerOrException());
                    return 1;
                })));
    }

    @SubscribeEvent
    public static void onKill(LivingDeathEvent e) {
        if (!(e.getSource().getEntity() instanceof ServerPlayer p) || !(e.getEntity() instanceof Enemy)) return;
        ArcanaData data = ArcanaData.get(p.server);
        ArcanaData.Profile profile = data.find(p.getUUID());
        if (profile == null || profile.level >= ArcanaData.MAX_LEVEL) return;
        if (data.addXp(profile, Math.max(5, (int) e.getEntity().getMaxHealth())) > 0) {
            p.sendSystemMessage(Component.literal("Tu grimorio subió al nivel " + profile.level + "."));
        }
    }
}
