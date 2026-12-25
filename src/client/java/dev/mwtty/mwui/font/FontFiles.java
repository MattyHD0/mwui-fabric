package dev.mwtty.mwui.font;

import org.slf4j.LoggerFactory;

import java.io.IOException;
import java.io.InputStream;
import java.nio.file.FileVisitOption;
import java.nio.file.FileVisitResult;
import java.nio.file.Files;
import java.nio.file.Path;
import java.nio.file.SimpleFileVisitor;
import java.nio.file.attribute.BasicFileAttributes;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;

/** Finds the font files installed in the system. */
final class FontFiles {
    private FontFiles() {}

    private static Map<String, Path> installed;

    /** The content of a source of a {@link FontFamily}, or null when it does not exist or cannot be read. */
    static byte[] read(String source) {
        try {
            if (source.startsWith("/")) {
                try (InputStream in = FontFiles.class.getResourceAsStream(source)) {
                    return in != null ? in.readAllBytes() : null;
                }
            }
            Path file = installed().get(source.toLowerCase(Locale.ROOT));
            return file != null ? Files.readAllBytes(file) : null;
        } catch (IOException | RuntimeException e) {
            LoggerFactory.getLogger("mwui").warn("Could not read the font {}", source, e);
            return null;
        }
    }

    private static synchronized Map<String, Path> installed() {
        if (installed == null) installed = scan(folders());
        return installed;
    }

    /** Every file under {@code folders} by its name in lower case; the first folder wins. */
    static Map<String, Path> scan(List<Path> folders) {
        Map<String, Path> found = new HashMap<>();
        for (Path folder : folders) {
            if (!Files.isDirectory(folder)) continue;
            try {
                Files.walkFileTree(folder, EnumSet.of(FileVisitOption.FOLLOW_LINKS), 8, new SimpleFileVisitor<>() {
                    @Override
                    public FileVisitResult visitFile(Path file, BasicFileAttributes attributes) {
                        if (attributes.isRegularFile()) found.putIfAbsent(file.getFileName().toString().toLowerCase(Locale.ROOT), file);
                        return FileVisitResult.CONTINUE;
                    }

                    @Override
                    public FileVisitResult visitFileFailed(Path file, IOException e) { return FileVisitResult.CONTINUE; }
                });
            } catch (IOException | RuntimeException e) {
                LoggerFactory.getLogger("mwui").warn("Could not list the fonts in {}", folder, e);
            }
        }
        return found;
    }

    private static List<Path> folders() {
        String os = System.getProperty("os.name", "").toLowerCase(Locale.ROOT), home = System.getProperty("user.home", "");
        List<Path> folders = new ArrayList<>();
        if (os.contains("win")) {
            String windows = System.getenv("WINDIR"), local = System.getenv("LOCALAPPDATA");
            folders.add(Path.of(windows != null ? windows : "C:\\Windows", "Fonts"));
            if (local != null) folders.add(Path.of(local, "Microsoft", "Windows", "Fonts")); // installed for one user only
        } else if (os.contains("mac")) {
            folders.add(Path.of("/System/Library/Fonts"));
            folders.add(Path.of("/Library/Fonts"));
            folders.add(Path.of(home, "Library", "Fonts"));
        } else {
            folders.add(Path.of("/usr/share/fonts"));
            folders.add(Path.of("/usr/local/share/fonts"));
            folders.add(Path.of(home, ".local", "share", "fonts"));
            folders.add(Path.of(home, ".fonts"));
        }
        return folders;
    }
}
