package com.library;

import java.io.File;
import java.io.FileInputStream;
import java.io.FileOutputStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Properties;

public class Config {
    private static final Path CONFIG_PATH = Path.of("config", "library.properties");

    public static synchronized String getProperty(String key, String defaultValue) {
        try {
            Properties p = new Properties();
            File f = CONFIG_PATH.toFile();
            if (f.exists()) {
                try (FileInputStream in = new FileInputStream(f)) { p.load(in); }
            }
            return p.getProperty(key, defaultValue);
        } catch (Exception e) {
            return defaultValue;
        }
    }

    public static synchronized void saveProperty(String key, String value) {
        try {
            Properties p = new Properties();
            File f = CONFIG_PATH.toFile();
            if (f.exists()) {
                try (FileInputStream in = new FileInputStream(f)) { p.load(in); }
            } else {
                File dir = f.getParentFile();
                if (dir != null && !dir.exists()) Files.createDirectories(dir.toPath());
                f.createNewFile();
            }
            p.setProperty(key, value);
            try (FileOutputStream out = new FileOutputStream(f)) { p.store(out, "Updated by Theme toggle"); }
        } catch (Exception ignore) {}
    }
}
