package app.orchestra.client.accounts;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.client.Minecraft;
import net.minecraft.client.User;

public final class LocalAccountManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final List<String> ACCOUNTS = new ArrayList<>();
    private static User microsoftUser;
    private static String activeName = "";

    private LocalAccountManager() {
    }

    public static void initialize(Minecraft client) {
        microsoftUser = client.getUser();
        load();
        if (!activeName.isEmpty()) {
            applyLocal(client, activeName);
        }
    }

    public static List<String> accounts() {
        return List.copyOf(ACCOUNTS);
    }

    public static String activeName() {
        return activeName;
    }

    public static boolean add(String name) {
        String clean = name == null ? "" : name.trim();
        if (!clean.matches("[A-Za-z0-9_]{3,16}")) {
            return false;
        }
        if (ACCOUNTS.stream().anyMatch(existing -> existing.equalsIgnoreCase(clean))) {
            return false;
        }
        if (ACCOUNTS.size() >= 32) {
            return false;
        }
        ACCOUNTS.add(clean);
        save();
        return true;
    }

    public static void remove(String name) {
        ACCOUNTS.removeIf(existing -> existing.equalsIgnoreCase(name));
        if (activeName.equalsIgnoreCase(name)) {
            selectMicrosoft();
        } else {
            save();
        }
    }

    public static void select(String name) {
        if (name == null || name.isEmpty()) {
            selectMicrosoft();
            return;
        }
        String stored = ACCOUNTS.stream()
                .filter(existing -> existing.equalsIgnoreCase(name))
                .findFirst()
                .orElse(null);
        if (stored == null) {
            return;
        }
        activeName = stored;
        applyLocal(Minecraft.getInstance(), stored);
        save();
    }

    public static void selectMicrosoft() {
        activeName = "";
        Minecraft client = Minecraft.getInstance();
        if (microsoftUser != null) {
            ((MinecraftUserAccess) client).orchestra$setUser(microsoftUser);
        }
        save();
    }

    private static void applyLocal(Minecraft client, String name) {
        UUID uuid = UUID.nameUUIDFromBytes(
                ("OfflinePlayer:" + name).getBytes(StandardCharsets.UTF_8)
        );
        User localUser = new User(
                name,
                uuid,
                "",
                Optional.empty(),
                Optional.empty(),
                User.Type.LEGACY
        );
        ((MinecraftUserAccess) client).orchestra$setUser(localUser);
    }

    private static Path file() {
        return Minecraft.getInstance().gameDirectory.toPath()
                .resolve("config")
                .resolve("orchestra-local-accounts.json");
    }

    private static void load() {
        ACCOUNTS.clear();
        activeName = "";
        try {
            if (!Files.exists(file())) {
                return;
            }
            Data data = GSON.fromJson(Files.readString(file()), Data.class);
            if (data == null || data.accounts == null) {
                return;
            }
            for (String name : data.accounts) {
                if (name != null && name.matches("[A-Za-z0-9_]{3,16}")
                        && ACCOUNTS.size() < 32
                        && ACCOUNTS.stream().noneMatch(x -> x.equalsIgnoreCase(name))) {
                    ACCOUNTS.add(name);
                }
            }
            if (data.active != null && ACCOUNTS.stream().anyMatch(x -> x.equalsIgnoreCase(data.active))) {
                activeName = ACCOUNTS.stream()
                        .filter(x -> x.equalsIgnoreCase(data.active))
                        .findFirst().orElse("");
            }
        } catch (Exception ignored) {
            ACCOUNTS.clear();
            activeName = "";
        }
    }

    private static void save() {
        try {
            Files.createDirectories(file().getParent());
            Data data = new Data();
            data.accounts = new ArrayList<>(ACCOUNTS);
            data.active = activeName;
            Files.writeString(file(), GSON.toJson(data));
        } catch (IOException ignored) {
        }
    }

    private static final class Data {
        List<String> accounts = new ArrayList<>();
        String active = "";
    }
}
