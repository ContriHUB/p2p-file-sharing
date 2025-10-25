package utils;

import java.io.File;
import java.io.FileInputStream;
import java.io.IOException;
import java.util.Properties;

public final class Config {

    private static final String DEFAULT_TEST_DIR = "./test";
    private static final String DEFAULT_DOWNLOADS_DIR = "./downloads";
    private static final String DEFAULT_BROADCAST_LISTENING_PORT = "12345";
    private static final String DEFAULT_REGISTRATION_PORT = "12346";
    private static final String DEFAULT_BROADCAST_COUNT = "3";
    private static final String DEFAULT_REGISTRATION_TIMEOUT = "5000";

    private static final Properties PROPERTIES = new Properties();

    static {
        // Try to load properties from working directory: config.properties
        // Fallback to defaults if not present or fails
        try (FileInputStream fis = new FileInputStream("config.properties")) {
            PROPERTIES.load(fis);
        } catch (IOException ignored) {
            // Using defaults
        }
    }

    private Config() {}

    public static String getTestDir() {
        String dir = PROPERTIES.getProperty("test.dir", DEFAULT_TEST_DIR);
        ensureDirectory(dir);
        return dir;
    }

    public static String getDownloadsDir() {
        String dir = PROPERTIES.getProperty("downloads.dir", DEFAULT_DOWNLOADS_DIR);
        ensureDirectory(dir);
        return dir;
    }

    public static int getBroadcastListeningPort() {
        return Integer.parseInt(PROPERTIES.getProperty("broadcast.listening.port", DEFAULT_BROADCAST_LISTENING_PORT));
    }

    public static int getRegistrationPort() {
        return Integer.parseInt(PROPERTIES.getProperty("registration.port", DEFAULT_REGISTRATION_PORT));
    }

    public static int getBroadcastCount() {
        return Integer.parseInt(PROPERTIES.getProperty("broadcast.count", DEFAULT_BROADCAST_COUNT));
    }

    public static int getRegistrationTimeout() {
        return Integer.parseInt(PROPERTIES.getProperty("registration.timeout", DEFAULT_REGISTRATION_TIMEOUT));
    }

    private static void ensureDirectory(String path) {
        File directory = new File(path);
        if (!directory.exists()) {
            directory.mkdirs();
        }
    }
}