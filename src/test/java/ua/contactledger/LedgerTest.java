package ua.contactledger;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;
import java.io.IOException;
import java.nio.file.*;
import java.util.*;
import static org.junit.jupiter.api.Assertions.*;

class LedgerTest {
    @TempDir Path temporary;

    private Contact example() {
        return new Contact(UUID.randomUUID(), "Марія Лісова", "+380 (67) 000-12-34",
                "maria@example.invalid", "Львів", "Зустріч\nДругий рядок\tі табуляція");
    }

    @Test void searchHandlesCyrillicAndFormattedNumber() {
        Contact c = example();
        assertTrue(c.matches(" ЛІСОВА "));
        assertTrue(c.matches("670001234"));
        assertFalse(c.matches("EXAMPLE.INVALID"));
        assertFalse(c.matches("Київ"));
    }

    @Test void recordsSurviveRoundTripUpdateAndRemoval() throws IOException {
        LedgerStore store = new LedgerStore(temporary.resolve("deep/contacts.tsv"));
        assertTrue(store.read().isEmpty());
        Contact c = example();
        store.write(List.of(c));
        assertEquals(List.of(c), store.read());
        Contact edited = new Contact(c.id(), "Марія", "", "", "", "");
        store.write(List.of(edited));
        assertEquals(List.of(edited), store.read());
        store.write(List.of());
        assertTrue(store.read().isEmpty());
    }

    @Test void corruptedFilesAndBlankNamesAreRejected() throws IOException {
        Path file = temporary.resolve("contacts.tsv");
        Files.writeString(file, "invalid");
        assertThrows(IOException.class, () -> new LedgerStore(file).read());
        assertEquals("invalid", Files.readString(file));
        assertThrows(IllegalArgumentException.class, () -> new Contact(UUID.randomUUID()," ",null,null,null,null));
    }
}
