package com.serverpass;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.event.player.AttackEntityCallback;
import net.fabricmc.fabric.api.event.player.UseBlockCallback;
import net.fabricmc.fabric.api.event.player.UseEntityCallback;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.fabricmc.fabric.api.entity.event.v1.ServerPlayerEvents;

import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;
import net.minecraft.util.math.Vec3d;
import net.minecraft.util.ActionResult;

import com.mojang.brigadier.arguments.StringArgumentType;

import java.util.HashMap;
import java.util.HashSet;
import java.util.Map;
import java.util.Set;
import java.util.UUID;

import static net.minecraft.server.command.CommandManager.literal;
import static net.minecraft.server.command.CommandManager.argument;

public class serverpassmain implements ModInitializer {

    private static final Set<ServerPlayerEntity> lockedPlayers = new HashSet<>();
    private static final Map<UUID, Vec3d> lockedLocations = new HashMap<>();
    private static final Set<UUID> deadLeavers = new HashSet<>();
    private static final String SERVER_PASSWORD = "letmein"; // Change this to your server password

    @Override
    public void onInitialize() {
        System.out.println("[ServerPass] Mod initialized!");

        // When player joins
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayerEntity player = handler.player;
            lockedPlayers.add(player);
            lockedLocations.put(player.getUuid(), new Vec3d(player.getX(), player.getY(), player.getZ()));
            player.sendMessage(Text.literal("§c[ServerPass] Please type /login <password> to access the server."));
            player.setInvulnerable(true);
        });

        // Track players who leave while dead
        ServerPlayConnectionEvents.DISCONNECT.register((handler, server) -> {
            ServerPlayerEntity player = handler.player;
            if (!player.isAlive()) {
                deadLeavers.add(player.getUuid());
            }
        });

        // Kick player after respawn if they left while dead
        ServerPlayerEvents.AFTER_RESPAWN.register((oldPlayer, newPlayer, alive) -> {
            if (deadLeavers.contains(newPlayer.getUuid())) {
                newPlayer.networkHandler.disconnect(Text.literal("§cYou left while dead. Please re-log to join the server."));
                deadLeavers.remove(newPlayer.getUuid());
            }
        });

        // /login command
        CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
            dispatcher.register(literal("login")
                    .then(argument("password", StringArgumentType.string())
                            .executes(ctx -> {
                                ServerPlayerEntity player = ctx.getSource().getPlayer();
                                String input = StringArgumentType.getString(ctx, "password");

                                if (input.equals(SERVER_PASSWORD)) {
                                    lockedPlayers.remove(player);
                                    lockedLocations.remove(player.getUuid());
                                    player.sendMessage(Text.literal("§aAccess granted! Welcome to the server."));
                                    player.setInvulnerable(false);
                                    player.getAbilities().allowFlying = false;
                                } else {
                                    player.sendMessage(Text.literal("§cIncorrect password. Try again."));
                                }
                                return 1;
                            })));
        });

        // Freeze locked players each tick
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayerEntity player : new HashSet<>(lockedPlayers)) {
                if (player != null && player.isAlive()) {
                    Vec3d loc = lockedLocations.get(player.getUuid());
                    if (loc != null) {
                        // Teleport back to locked location
                        player.requestTeleport(loc.x, loc.y, loc.z);
                        player.setVelocity(0, 0, 0);
                        player.velocityModified = true;
                        player.setInvulnerable(true);
                        player.stopGliding();
                    }
                }
            }
        });

        // Prevent block breaking
        PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) -> {
            if (lockedPlayers.contains(player)) return false;
            return true;
        });

        // Prevent attacking entities
        AttackEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (lockedPlayers.contains(player)) return ActionResult.FAIL;
            return ActionResult.PASS;
        });

        // Prevent using blocks (doors, chests, etc.)
        UseBlockCallback.EVENT.register((player, world, hand, hitResult) -> {
            if (lockedPlayers.contains(player)) return ActionResult.FAIL;
            return ActionResult.PASS;
        });

        // Prevent interacting with entities (right-click mobs)
        UseEntityCallback.EVENT.register((player, world, hand, entity, hitResult) -> {
            if (lockedPlayers.contains(player)) return ActionResult.FAIL;
            return ActionResult.PASS;
        });
    }
}
