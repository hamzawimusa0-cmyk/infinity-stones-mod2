package TAMARA501;

import net.fabricmc.loader.api.FabricLoader;

import java.io.IOException;
import java.io.InputStream;
import java.io.OutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public final class InfinityStonesConfig {
    private static final Path FILE = FabricLoader.getInstance().getConfigDir().resolve("infinity_stones.properties");
    private static boolean particlesEnabled = true;
    private static boolean loaded = false;

    private InfinityStonesConfig() {}

    public static synchronized void load() {
        if (loaded) return;
        Properties properties = new Properties();
        if (Files.exists(FILE)) {
            try (InputStream input = Files.newInputStream(FILE)) {
                properties.load(input);
                particlesEnabled = Boolean.parseBoolean(properties.getProperty("particles", "true"));
            } catch (IOException ignored) {
                particlesEnabled = true;
            }
        }
        loaded = true;
    }

    public static synchronized boolean areParticlesEnabled() {
        load();
        return particlesEnabled;
    }

    public static synchronized void setParticlesEnabled(boolean enabled) {
        load();
        particlesEnabled = enabled;
        Properties properties = new Properties();
        properties.setProperty("particles", Boolean.toString(enabled));
        try {
            Files.createDirectories(FILE.getParent());
            try (OutputStream output = Files.newOutputStream(FILE)) {
                properties.store(output, "Infinity Stones client settings");
            }
        } catch (IOException ignored) {
            // Keep the setting active for this session even if saving fails.
        }
    }
}
