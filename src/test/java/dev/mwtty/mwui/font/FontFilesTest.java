package dev.mwtty.mwui.font;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import static org.junit.jupiter.api.Assertions.*;

class FontFilesTest {
    @Test
    void findsFilesInSubfoldersIgnoringCase(@TempDir Path dir) throws Exception {
        Path file = Files.createDirectories(dir.resolve("truetype/noto")).resolve("NotoSans-Regular.ttf");
        Files.write(file, new byte[] {1});
        var found = FontFiles.scan(List.of(dir.resolve("missing"), dir));
        assertEquals(file, found.get("notosans-regular.ttf"));
    }

    @Test
    void firstFolderWins(@TempDir Path a, @TempDir Path b) throws Exception {
        Files.write(a.resolve("Arial.ttf"), new byte[] {1});
        Files.write(b.resolve("arial.ttf"), new byte[] {2});
        assertEquals(a.resolve("Arial.ttf"), FontFiles.scan(List.of(a, b)).get("arial.ttf"));
    }

    @Test
    void includedFontExists() { assertNotNull(FontFiles.read(FontFamily.BUBBLE.sources().getFirst())); }

    @Test
    void missingFontsAreNull() {
        assertNull(FontFiles.read("no-such-font.ttf"));
        assertNull(FontFiles.read("/assets/none/font.ttf"));
    }
}
