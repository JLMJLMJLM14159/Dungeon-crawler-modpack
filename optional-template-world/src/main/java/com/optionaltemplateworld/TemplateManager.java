package com.optionaltemplateworld;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.NbtIo;
import net.minecraft.nbt.Tag;
import net.minecraft.world.Difficulty;
import net.minecraft.world.level.GameType;
import net.minecraftforge.fml.loading.FMLPaths;
import org.jetbrains.annotations.Nullable;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.Enumeration;
import java.util.List;
import java.util.Locale;
import java.util.concurrent.atomic.AtomicLong;
import java.util.stream.Stream;
import java.util.zip.ZipEntry;
import java.util.zip.ZipFile;

/** Finds template zips and turns one into a playable save folder. */
public final class TemplateManager {
    private TemplateManager() {}

    /** Template chosen in the Customize screen this session (file name incl. .zip), or null for the default. */
    @Nullable
    private static String selected;

    public static Path templateFolder() {
        Path p = Path.of(Config.TEMPLATE_FOLDER.get());
        return p.isAbsolute() ? p : FMLPaths.GAMEDIR.get().resolve(p).normalize();
    }

    /** All *.zip files in the template folder, sorted by name. Creates the folder if it does not exist. */
    public static List<String> listTemplates() {
        Path folder = templateFolder();
        try {
            Files.createDirectories(folder);
            try (Stream<Path> files = Files.list(folder)) {
                return files.filter(Files::isRegularFile)
                        .map(f -> f.getFileName().toString())
                        .filter(n -> n.toLowerCase(Locale.ROOT).endsWith(".zip"))
                        .sorted(String.CASE_INSENSITIVE_ORDER)
                        .toList();
            }
        } catch (IOException e) {
            OptionalTemplateWorld.LOGGER.error("Could not list world templates in {}", folder, e);
            return List.of();
        }
    }

    public static String displayName(String fileName) {
        return fileName.toLowerCase(Locale.ROOT).endsWith(".zip") ? fileName.substring(0, fileName.length() - 4) : fileName;
    }

    public static void setSelected(@Nullable String fileName) {
        selected = fileName;
    }

    /** The template that will be used: the user's pick, else the configured default, else the first one. Null if none exist. */
    @Nullable
    public static String getEffectiveSelection() {
        List<String> all = listTemplates();
        if (all.isEmpty()) return null;
        if (selected != null && all.contains(selected)) return selected;
        String def = Config.DEFAULT_TEMPLATE.get().trim();
        if (!def.isEmpty()) {
            for (String n : all) {
                if (n.equalsIgnoreCase(def) || displayName(n).equalsIgnoreCase(def)) return n;
            }
            OptionalTemplateWorld.LOGGER.warn("Configured default template '{}' not found in {}", def, templateFolder());
        }
        return all.get(0);
    }

    public record ScreenSettings(GameType gameType, boolean hardcore, Difficulty difficulty, boolean allowCommands) {}

    /** Thrown when the player cancels the copy. */
    public static final class CancelledException extends IOException {
        public CancelledException() {
            super("Cancelled");
        }
    }

    /** Shared between the copy thread and the progress screen. */
    public static final class Progress {
        private final AtomicLong done = new AtomicLong();
        private volatile long total = -1;
        private volatile boolean cancelled;

        public long done() { return done.get(); }
        /** Total uncompressed bytes, or -1 while still unknown. */
        public long total() { return total; }
        public void cancel() { cancelled = true; }
        public boolean isCancelled() { return cancelled; }

        /** 0..1, or -1 if unknown. */
        public float fraction() {
            long t = total;
            return t <= 0 ? -1 : Math.min(1f, (float) done.get() / t);
        }

        void add(long n) { done.addAndGet(n); }
        void setTotal(long t) { total = t; }
        void checkCancelled() throws CancelledException {
            if (cancelled) throw new CancelledException();
        }
    }

    /**
     * Extracts {@code templateFile} into {@code worldDir} (which must not exist yet) and patches level.dat.
     * The zip may contain the world files at its root or inside a single folder.
     */
    public static void createWorldFromTemplate(String templateFile, Path worldDir, String levelName,
                                               @Nullable ScreenSettings settings, Progress progress) throws IOException {
        Path zipPath = templateFolder().resolve(templateFile);
        if (!Files.isRegularFile(zipPath)) {
            throw new IOException("Template not found: " + zipPath);
        }
        if (Files.exists(worldDir)) {
            throw new IOException("Target world folder already exists: " + worldDir);
        }

        try {
            extract(zipPath, worldDir, progress);
            progress.checkCancelled();
            patchLevelDat(worldDir, levelName, settings);
        } catch (IOException | RuntimeException e) {
            deleteQuietly(worldDir);
            throw e;
        }
    }

    private static void extract(Path zipPath, Path worldDir, Progress progress) throws IOException {
        try (ZipFile zip = new ZipFile(zipPath.toFile())) {
            String root = findWorldRoot(zip);
            if (root == null) {
                throw new IOException("No level.dat found in " + zipPath.getFileName());
            }
            Path target = worldDir.toAbsolutePath().normalize();
            Files.createDirectories(target);
            progress.setTotal(totalSize(zip, root));
            byte[] buffer = new byte[1 << 16];

            Enumeration<? extends ZipEntry> entries = zip.entries();
            while (entries.hasMoreElements()) {
                progress.checkCancelled();
                ZipEntry entry = entries.nextElement();
                String name = entry.getName().replace('\\', '/');
                if (!name.startsWith(root) || isJunk(name)) continue;
                String relative = name.substring(root.length());
                if (relative.isEmpty()) continue;

                Path out = target.resolve(relative).normalize();
                if (!out.startsWith(target)) {
                    throw new IOException("Unsafe path in template zip: " + name);
                }
                if (entry.isDirectory()) {
                    Files.createDirectories(out);
                } else {
                    Files.createDirectories(out.getParent());
                    try (InputStream in = zip.getInputStream(entry);
                         OutputStream os = Files.newOutputStream(out)) {
                        int n;
                        while ((n = in.read(buffer)) > 0) {
                            os.write(buffer, 0, n);
                            progress.add(n);
                            progress.checkCancelled();
                        }
                    }
                }
            }
            // Files that should never be carried over from the template.
            Files.deleteIfExists(target.resolve("session.lock"));
            Files.deleteIfExists(target.resolve("uid.dat"));
        }
    }

    private static long totalSize(ZipFile zip, String root) {
        long total = 0;
        Enumeration<? extends ZipEntry> entries = zip.entries();
        while (entries.hasMoreElements()) {
            ZipEntry e = entries.nextElement();
            String name = e.getName().replace('\\', '/');
            if (e.isDirectory() || !name.startsWith(root) || isJunk(name)) continue;
            if (e.getSize() < 0) return -1; // size not recorded: progress shown as unknown
            total += e.getSize();
        }
        return total;
    }

    /** Returns the path prefix (e.g. "" or "MySkyblock/") of the shallowest level.dat in the zip. */
    @Nullable
    private static String findWorldRoot(ZipFile zip) {
        String best = null;
        Enumeration<? extends ZipEntry> entries = zip.entries();
        while (entries.hasMoreElements()) {
            ZipEntry e = entries.nextElement();
            String name = e.getName().replace('\\', '/');
            if (e.isDirectory() || isJunk(name)) continue;
            if (name.equals("level.dat") || name.endsWith("/level.dat")) {
                String prefix = name.substring(0, name.length() - "level.dat".length());
                if (best == null || depth(prefix) < depth(best)) best = prefix;
            }
        }
        return best;
    }

    private static boolean isJunk(String name) {
        return name.startsWith("__MACOSX/") || name.endsWith(".DS_Store");
    }

    private static int depth(String prefix) {
        return (int) prefix.chars().filter(c -> c == '/').count();
    }

    private static void patchLevelDat(Path worldDir, String levelName, @Nullable ScreenSettings settings) throws IOException {
        Path levelDat = worldDir.resolve("level.dat");
        CompoundTag root = NbtIo.readCompressed(levelDat.toFile());
        CompoundTag data = root.getCompound("Data");
        data.putString("LevelName", levelName);
        if (settings != null) {
            data.putInt("GameType", settings.gameType().getId());
            data.putBoolean("hardcore", settings.hardcore());
            data.putByte("Difficulty", (byte) settings.difficulty().getId());
            data.putBoolean("allowCommands", settings.allowCommands());
            // The singleplayer owner is loaded from Data.Player, which has its own game mode; keep it in step.
            if (data.contains("Player", Tag.TAG_COMPOUND)) {
                CompoundTag player = data.getCompound("Player");
                player.putInt("playerGameType", settings.gameType().getId());
                player.remove("previousPlayerGameType");
                data.put("Player", player);
            }
        }
        root.put("Data", data);
        NbtIo.writeCompressed(root, levelDat.toFile());
        // level.dat_old would still contain the template's old values; drop it so it can't be restored by accident.
        Files.deleteIfExists(worldDir.resolve("level.dat_old"));
    }

    private static void deleteQuietly(Path dir) {
        if (!Files.exists(dir)) return;
        try (Stream<Path> walk = Files.walk(dir)) {
            List<Path> paths = new ArrayList<>(walk.sorted(Comparator.reverseOrder()).toList());
            for (Path p : paths) Files.deleteIfExists(p);
        } catch (IOException e) {
            OptionalTemplateWorld.LOGGER.warn("Could not clean up partially created world {}", dir, e);
        }
    }
}
