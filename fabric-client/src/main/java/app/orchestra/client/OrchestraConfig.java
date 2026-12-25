package app.orchestra.client;

import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import net.minecraft.client.Minecraft;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;

public final class OrchestraConfig {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final Path FILE = Minecraft.getInstance().gameDirectory.toPath().resolve("config").resolve("orchestra-client.json");
    public static boolean watermark = true, coordinates = true, fps = true, sprintStatus = true;
    public static int hudX = 12, hudY = 12, accent = 0;
    private OrchestraConfig() {}
    public static void load() {
        try {
            if (!Files.exists(FILE)) return;
            Data d = GSON.fromJson(Files.readString(FILE), Data.class);
            if (d == null) return;
            watermark=d.watermark; coordinates=d.coordinates; fps=d.fps; sprintStatus=d.sprintStatus;
            hudX=Math.max(0,Math.min(5000,d.hudX)); hudY=Math.max(0,Math.min(5000,d.hudY)); accent=Math.max(0,Math.min(2,d.accent));
        } catch (Exception ignored) {}
    }
    public static void save() {
        try { Files.createDirectories(FILE.getParent()); Files.writeString(FILE,GSON.toJson(new Data())); }
        catch (IOException ignored) {}
    }
    public static int accentColor() { return switch(accent) { case 1 -> 0xFFB36BFF; case 2 -> 0xFFE06BFF; default -> 0xFF9B68FF; }; }
    private static final class Data {
        boolean watermark=OrchestraConfig.watermark, coordinates=OrchestraConfig.coordinates, fps=OrchestraConfig.fps, sprintStatus=OrchestraConfig.sprintStatus;
        int hudX=OrchestraConfig.hudX, hudY=OrchestraConfig.hudY, accent=OrchestraConfig.accent;
    }
}