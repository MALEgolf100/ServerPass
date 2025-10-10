package com.serverpass;

import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.fabricmc.fabric.api.networking.v1.ServerPlayConnectionEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.server.network.ServerPlayerEntity;
import net.minecraft.text.Text;

import com.mojang.brigadier.arguments.StringArgumentType;

import java.util.HashSet;
import java.util.Set;

import static net.minecraft.server.command.CommandManager.literal;
import static net.minecraft.server.command.CommandManager.argument;

public class serverpassmain implements ModInitializer {

    private static final Set<ServerPlayerEntity> lockedPlayers = new HashSet<>();
    private static final String SERVER_PASSWORD = "letmein"; // Change this to your server password

    @Override
    public void onInitialize() {
        System.out.println("[ServerPass] Mod initialized!");

        // When player joins
        ServerPlayConnectionEvents.JOIN.register((handler, sender, server) -> {
            ServerPlayerEntity player = handler.player;
            lockedPlayers.add(player);
            player.sendMessage(Text.literal("§c[ServerPass] Please type /login <password> to access the server."));
            player.setInvulnerable(true);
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
                                    player.sendMessage(Text.literal("§aAccess granted! Welcome to the server."));
                                    player.setInvulnerable(false);
                                } else {
                                    player.sendMessage(Text.literal("§cIncorrect password. Try again."));
                                }
                                return 1;
                            })));
        });

        // Freeze locked players
        ServerTickEvents.END_SERVER_TICK.register(server -> {
            for (ServerPlayerEntity player : new HashSet<>(lockedPlayers)) {
                if (player != null && player.isAlive()) {
                    player.setVelocity(0, 0, 0);
                    player.velocityModified = true;
                    player.setInvulnerable(true);
                    player.getAbilities().allowFlying = true;
                }
            }
        });
    }
}
