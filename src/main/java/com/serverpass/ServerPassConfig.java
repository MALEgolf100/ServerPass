package com.serverpass;

import java.io.File;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;

public class ServerPassConfig {

    public String serverPassword = "letmein";
    public String loginPrompt = "§c[ServerPass] Please type /login <password> to access the server.";
    public String accessGranted = "§aAccess granted! Welcome to the server.";
    public String accessDenied = "§cIncorrect password. Try again.";
    public String leftDeadKick = "§cYou left while dead. Please re-log to join the server.";

    private static final Gson gson = new GsonBuilder().setPrettyPrinting().create();
    private static final String CONFIG_FILE = "config/serverpass_config.json";

    private static ServerPassConfig instance;

    public static ServerPassConfig get() {
        if (instance == null) {
            instance = load();
        }
        return instance;
    }

    private static ServerPassConfig load() {
        try {
            File file = new File(CONFIG_FILE);
            if (!file.exists()) {
                ServerPassConfig defaultConfig = new ServerPassConfig();
                save(defaultConfig);
                return defaultConfig;
            }
            String json = Files.readString(Path.of(CONFIG_FILE));
            return gson.fromJson(json, ServerPassConfig.class);
        } catch (IOException e) {
            e.printStackTrace();
            return new ServerPassConfig();
        }
    }

    public static void save(ServerPassConfig config) {
        try {
            File file = new File(CONFIG_FILE);
            file.getParentFile().mkdirs();
            String json = gson.toJson(config);
            Files.writeString(Path.of(CONFIG_FILE), json);
        } catch (IOException e) {
            e.printStackTrace();
        }
    }
}
