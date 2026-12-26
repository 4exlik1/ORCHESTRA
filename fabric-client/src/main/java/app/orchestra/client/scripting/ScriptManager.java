package app.orchestra.client.scripting;

import app.orchestra.client.Module;
import app.orchestra.client.OrchestraConfig;
import app.orchestra.client.ModuleManager;
import com.google.gson.Gson;
import com.google.gson.GsonBuilder;
import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import org.mozilla.javascript.BaseFunction;
import org.mozilla.javascript.Context;
import org.mozilla.javascript.ContextFactory;
import org.mozilla.javascript.Function;
import org.mozilla.javascript.EvaluatorException;
import org.mozilla.javascript.NativeObject;
import org.mozilla.javascript.Script;
import org.mozilla.javascript.Scriptable;
import org.mozilla.javascript.ScriptableObject;
import org.mozilla.javascript.Undefined;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;

/** Restricted Rhino runtime: scripts can draw HUD shapes and text only. */
public final class ScriptManager {
    private static final Gson GSON = new GsonBuilder().setPrettyPrinting().create();
    private static final int MAX_SCRIPTS = 32;
    private static final long MAX_SCRIPT_BYTES = 64 * 1024;
    private static final Map<String, ScriptEntry> SCRIPTS = new HashMap<>();
    private static final Map<String, Boolean> ENABLED = new HashMap<>();

    private static final ContextFactory SAFE_FACTORY = new ContextFactory() {
        @Override
        protected Context makeContext() {
            Context context = super.makeContext();
            context.setOptimizationLevel(-1);
            context.setInstructionObserverThreshold(10_000);
            context.setClassShutter(className -> false);
            return context;
        }

        @Override
        protected void observeInstructionCount(Context context, int instructionCount) {
            throw new ScriptExecutionLimitError();
        }
    };

    private ScriptManager() {
    }

    public static List<Module> loadModules() {
        SCRIPTS.clear();
        loadEnabled();
        Path directory = Minecraft.getInstance().gameDirectory.toPath()
                .resolve("config").resolve("orchestra").resolve("scripts");
        try {
            Files.createDirectories(directory);
            Path example = directory.resolve("example.js");
            if (!Files.exists(example)) {
                Files.writeString(example,
                        "function render(hud) {\n"
                        + "  hud.rect(0, 0, 140, 26, 0xCC171321);\n"
                        + "  hud.text(\"ORCHESTRA SCRIPT\", 8, 8, 0xFFE9DDF7);\n"
                        + "}\n");
            }
            List<Path> files;
            try (var stream = Files.list(directory)) {
                files = stream.filter(path -> path.getFileName().toString().endsWith(".js"))
                        .sorted().limit(MAX_SCRIPTS).toList();
            }
            List<Module> modules = new ArrayList<>();
            for (Path file : files) {
                try {
                    if (Files.size(file) > MAX_SCRIPT_BYTES) {
                        System.err.println("[ORCHESTRA] Script skipped (over 64 KB): " + file.getFileName());
                        continue;
                    }
                    ScriptEntry entry = compile(file);
                    if (entry != null) {
                        SCRIPTS.put(entry.id, entry);
                        modules.add(new ScriptModule(entry));
                    }
                } catch (Exception | ScriptExecutionLimitError exception) {
                    System.err.println("[ORCHESTRA] Script load failed: "
                            + file.getFileName() + " — " + exception.getMessage());
                }
            }
            return modules;
        } catch (IOException exception) {
            System.err.println("[ORCHESTRA] Cannot load scripts: " + exception.getMessage());
            return List.of();
        }
    }

    private static ScriptEntry compile(Path file) throws IOException {
        String source = Files.readString(file);
        String id = file.getFileName().toString().toLowerCase(java.util.Locale.ROOT);
        String display = file.getFileName().toString().replaceFirst("(?i)\\.js$", "")
                .replace('_', ' ').replace('-', ' ');
        if (!display.isBlank()) {
            display = Character.toUpperCase(display.charAt(0)) + display.substring(1);
        }
        final String moduleDisplayName = display;
        return (ScriptEntry) SAFE_FACTORY.call(context -> {
            ScriptableObject scope = context.initSafeStandardObjects();
            HudApi api = new HudApi();
            NativeObject hud = new NativeObject();
            hud.setParentScope(scope);
            hud.setPrototype(ScriptableObject.getObjectPrototype(scope));
            putFunction(scope, hud, "text", new BaseFunction() {
                @Override
                public Object call(Context cx, Scriptable callScope,
                                   Scriptable thisObject, Object[] args) {
                    if (args.length >= 4) {
                        api.text(Context.toString(args[0]),
                                (int) Context.toNumber(args[1]),
                                (int) Context.toNumber(args[2]),
                                (int) Context.toNumber(args[3]));
                    }
                    return Undefined.instance;
                }
            });
            putFunction(scope, hud, "rect", new BaseFunction() {
                @Override
                public Object call(Context cx, Scriptable callScope,
                                   Scriptable thisObject, Object[] args) {
                    if (args.length >= 5) {
                        api.rect((int) Context.toNumber(args[0]),
                                (int) Context.toNumber(args[1]),
                                (int) Context.toNumber(args[2]),
                                (int) Context.toNumber(args[3]),
                                (int) Context.toNumber(args[4]));
                    }
                    return Undefined.instance;
                }
            });
            ScriptableObject.putProperty(scope, "hud", hud);
            Script script = context.compileString(source, file.getFileName().toString(), 1, null);
            script.exec(context, scope);
            Object render = ScriptableObject.getProperty(scope, "render");
            if (!(render instanceof Function function)) {
                throw new EvaluatorException("Script must define function render(hud)");
            }
            return new ScriptEntry(id, moduleDisplayName, scope, function, api);
        });
    }

    private static void putFunction(Scriptable scope, ScriptableObject target,
                                    String name, BaseFunction function) {
        function.setParentScope(scope);
        function.setPrototype(ScriptableObject.getFunctionPrototype(scope));
        ScriptableObject.putProperty(target, name, function);
    }

    public static boolean isEnabled(String id) {
        return ENABLED.getOrDefault(id, false);
    }

    public static void setEnabled(String id, boolean enabled) {
        ENABLED.put(id, enabled);
        saveEnabled();
    }

    public static void render(String id, GuiGraphics graphics, Minecraft client) {
        ScriptEntry entry = SCRIPTS.get(id);
        if (entry == null || !isEnabled(id)) {
            return;
        }
        entry.api.graphics = graphics;
        try {
            SAFE_FACTORY.call(context -> {
                entry.render.call(context, entry.scope, entry.scope,
                        new Object[]{ScriptableObject.getProperty(entry.scope, "hud")});
                return null;
            });
        } catch (Exception | ScriptExecutionLimitError exception) {
            setEnabled(id, false);
            System.err.println("[ORCHESTRA] Script disabled after runtime error: "
                    + entry.id + " — " + exception.getMessage());
        } finally {
            entry.api.graphics = null;
        }
    }

    public static List<String> scriptFiles() {
        Path directory = scriptDirectory();
        try {
            Files.createDirectories(directory);
            try (var stream = Files.list(directory)) {
                return stream.filter(path -> path.getFileName().toString().matches("[A-Za-z0-9_-]{1,32}\\.js"))
                        .map(path -> path.getFileName().toString()).sorted().limit(MAX_SCRIPTS).toList();
            }
        } catch (IOException exception) {
            return List.of();
        }
    }

    public static String readSource(String fileName) {
        if (fileName == null || !fileName.matches("[A-Za-z0-9_-]{1,32}\\.js")) {
            return "";
        }
        try {
            Path file = scriptDirectory().resolve(fileName);
            if (!Files.exists(file) || Files.size(file) > MAX_SCRIPT_BYTES) {
                return "";
            }
            return Files.readString(file);
        } catch (IOException exception) {
            return "";
        }
    }

    public static String saveSource(String fileName, String source) {
        if (fileName == null || !fileName.matches("[A-Za-z0-9_-]{1,32}\\.js")) {
            return "Имя файла: латиница, цифры, _ или -; максимум 32 символа.";
        }
        if (source == null || source.getBytes(java.nio.charset.StandardCharsets.UTF_8).length > MAX_SCRIPT_BYTES) {
            return "Скрипт превышает лимит 64 КБ.";
        }
        try {
            Path directory = scriptDirectory();
            Files.createDirectories(directory);
            Path file = directory.resolve(fileName);
            if (!Files.exists(file) && scriptFiles().size() >= MAX_SCRIPTS) {
                return "Достигнут лимит в 32 скрипта.";
            }
            Files.writeString(file, source);
            ModuleManager.reloadScripts();
            ScriptEntry loaded = SCRIPTS.get(fileName.toLowerCase(java.util.Locale.ROOT));
            if (loaded == null) {
                return "Файл сохранён, но скрипт не загрузился. Проверь функцию render(hud) и синтаксис.";
            }
            setEnabled(loaded.id, true);
            return "Сохранено и запущено: " + fileName;
        } catch (Exception exception) {
            return "Ошибка: " + exception.getMessage();
        }
    }

    private static Path scriptDirectory() {
        return Minecraft.getInstance().gameDirectory.toPath()
                .resolve("config").resolve("orchestra").resolve("scripts");
    }

    private static Path enabledFile() {
        return Minecraft.getInstance().gameDirectory.toPath()
                .resolve("config").resolve("orchestra").resolve("scripts-enabled.json");
    }

    private static void loadEnabled() {
        ENABLED.clear();
        try {
            if (Files.exists(enabledFile())) {
                Map<?, ?> loaded = GSON.fromJson(Files.readString(enabledFile()), Map.class);
                if (loaded != null) {
                    loaded.forEach((key, value) -> {
                        if (key instanceof String id && value instanceof Boolean enabled) {
                            ENABLED.put(id, enabled);
                        }
                    });
                }
            }
        } catch (Exception ignored) {
            ENABLED.clear();
        }
    }

    private static void saveEnabled() {
        try {
            Files.createDirectories(enabledFile().getParent());
            Files.writeString(enabledFile(), GSON.toJson(ENABLED));
        } catch (IOException ignored) {
        }
    }

    private static final class ScriptExecutionLimitError extends Error {
        private ScriptExecutionLimitError() {
            super("ORCHESTRA script instruction limit exceeded");
        }
    }

    private record ScriptEntry(String id, String name, Scriptable scope,
                               Function render, HudApi api) {
    }

    private static final class HudApi {
        private GuiGraphics graphics;

        void text(String text, int x, int y, int color) {
            if (graphics == null || text == null) {
                return;
            }
            String safe = text.length() > 256 ? text.substring(0, 256) : text;
            graphics.drawString(Minecraft.getInstance().font, safe,
                    clamp(x, -2048, 2048), clamp(y, -2048, 2048), color, false);
        }

        void rect(int x, int y, int width, int height, int color) {
            if (graphics == null) {
                return;
            }
            int safeWidth = clamp(width, 0, 512);
            int safeHeight = clamp(height, 0, 512);
            graphics.fill(clamp(x, -2048, 2048), clamp(y, -2048, 2048),
                    clamp(x, -2048, 2048) + safeWidth,
                    clamp(y, -2048, 2048) + safeHeight, color);
        }

        private static int clamp(int value, int min, int max) {
            return Math.max(min, Math.min(max, value));
        }
    }

    private static final class ScriptModule extends Module {
        ScriptModule(ScriptEntry entry) {
            super(
                    "Script: " + entry.name,
                    "Restricted JavaScript HUD script. Only text and rectangle drawing are available.",
                    "Tools",
                    () -> ScriptManager.isEnabled(entry.id),
                    value -> ScriptManager.setEnabled(entry.id, value),
                    () -> 1.0f,
                    value -> { },
                    () -> 1.0f,
                    value -> { },
                    (graphics, client, x, y, accent, preview) ->
                            ScriptManager.render(entry.id, graphics, client),
                    client -> 140,
                    42,
                    (client, preview) -> true,
                    false,
                    false
            );
        }
    }
}
