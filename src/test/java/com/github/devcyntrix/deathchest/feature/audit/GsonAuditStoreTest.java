package com.github.devcyntrix.deathchest.feature.audit;

import com.github.devcyntrix.deathchest.api.audit.AuditAction;
import com.github.devcyntrix.deathchest.api.audit.AuditInfo;
import com.github.devcyntrix.deathchest.api.audit.AuditItem;
import org.junit.jupiter.api.AfterEach;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.text.SimpleDateFormat;
import java.time.Instant;
import java.util.Arrays;
import java.util.Date;
import java.util.List;

@DisplayName("Audit store tests")
public class GsonAuditStoreTest {

    private static final Date FIRST_DAY = Date.from(Instant.parse("2024-01-02T12:00:00Z"));
    private static final Date SECOND_DAY = Date.from(Instant.parse("2024-01-05T12:00:00Z"));

    @TempDir
    private Path folder;
    private GsonAuditStore store;

    @BeforeEach
    public void setUp() {
        this.store = new GsonAuditStore(folder.toFile());
    }

    @AfterEach
    public void tearDown() throws InterruptedException {
        store.close();
        store.join(5000);
    }

    private static AuditItem item(Date date, String info) {
        return new AuditItem(date, AuditAction.RELOAD_PLUGIN, new AuditInfo() {
            @Override
            public String toString() {
                return info;
            }
        });
    }

    /**
     * Uses an own date format because the format of the store is used by its thread
     */
    private Path file(Date date) {
        return folder.resolve("audit-" + new SimpleDateFormat("yyyy-MM-dd").format(date) + ".csv");
    }

    /**
     * The items are written by another thread
     */
    private List<String> awaitLines(Path file, int count) throws IOException, InterruptedException {
        long end = System.currentTimeMillis() + 5000;
        List<String> lines = List.of();
        while (System.currentTimeMillis() < end) {
            if (Files.isRegularFile(file)) {
                lines = Files.readAllLines(file);
                if (lines.size() >= count)
                    break;
            }
            Thread.sleep(10);
        }
        return lines;
    }

    @Test
    @DisplayName("Items are appended to the file of the day")
    public void writesItems() throws Exception {
        store.audit(item(FIRST_DAY, "first"));
        store.audit(item(FIRST_DAY, "second"));
        store.audit(item(SECOND_DAY, "third"));

        Assertions.assertEquals(List.of(
                "\"2024-01-02T12:00:00Z\";\"RELOAD_PLUGIN\";\"first\"",
                "\"2024-01-02T12:00:00Z\";\"RELOAD_PLUGIN\";\"second\""), awaitLines(file(FIRST_DAY), 2));
        Assertions.assertEquals(1, awaitLines(file(SECOND_DAY), 1).size());
    }

    @Test
    @DisplayName("A write error doesn't stop the audit")
    public void continuesAfterError() throws Exception {
        Files.createDirectory(file(FIRST_DAY)); // The file cannot be written
        store.audit(item(FIRST_DAY, "lost"));
        store.audit(item(SECOND_DAY, "written"));

        Assertions.assertEquals(1, awaitLines(file(SECOND_DAY), 1).size(), () -> Arrays.toString(folder.toFile().list()));
        Assertions.assertTrue(store.isAlive());
    }
}
