package com.github.devcyntrix.deathchest.feature.report;

import com.github.devcyntrix.deathchest.api.report.PluginInfo;
import com.github.devcyntrix.deathchest.api.report.Report;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.condition.DisabledOnOs;
import org.junit.jupiter.api.condition.OS;
import org.junit.jupiter.api.io.TempDir;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.time.Instant;
import java.util.Date;
import java.util.List;
import java.util.Map;
import java.util.Set;

@DisplayName("Report store tests")
public class GsonReportStoreTest {

    private static final Date OLD = Date.from(Instant.parse("2024-01-02T03:04:05Z"));
    private static final Date NEW = Date.from(Instant.parse("2025-01-02T03:04:05Z"));

    @TempDir
    private Path folder;
    private GsonReportStore store;

    @BeforeEach
    public void setUp() {
        this.store = new GsonReportStore(folder.toFile());
    }

    private static Report report(Date date) {
        PluginInfo plugin = new PluginInfo("DeathChest", "1.0", true, List.of("Author"), List.of());
        return new Report(date, Set.of(plugin), null, Map.of("key", "value"));
    }

    @Test
    @DisplayName("There is no latest report in an empty folder")
    public void empty() {
        Assertions.assertNull(store.getLatestReport());
        Assertions.assertTrue(store.getReports().isEmpty());
        Assertions.assertTrue(store.getReportDates().isEmpty());
    }

    @Test
    @DisplayName("Reports are the same after reading them again")
    public void roundTrip() {
        store.addReport(report(OLD));

        Report report = new GsonReportStore(folder.toFile()).getLatestReport();
        Assertions.assertNotNull(report);
        Assertions.assertEquals(OLD, report.date());
        Assertions.assertEquals(report(OLD).plugins(), report.plugins());
        Assertions.assertEquals(Map.of("key", "value"), report.extra());
    }

    @Test
    @DisplayName("The latest report is the newest one regardless of the order")
    public void latest() {
        store.addReport(report(NEW));
        store.addReport(report(OLD));

        Assertions.assertEquals(List.of(OLD, NEW), List.copyOf(store.getReportDates()));
        Assertions.assertEquals(NEW, store.getLatestReport().date());
    }

    @Test
    @DisplayName("Only the given report is deleted")
    public void delete() {
        store.addReport(report(OLD));
        store.addReport(report(NEW));

        Assertions.assertTrue(store.deleteReport(NEW));
        Assertions.assertFalse(store.deleteReport(NEW));
        Assertions.assertEquals(Set.of(report(OLD)), store.getReports());
    }

    @Test
    @DisplayName("Deleting all reports keeps other files")
    public void deleteAll() throws IOException {
        store.addReport(report(OLD));
        store.addReport(report(NEW));
        Path other = Files.writeString(folder.resolve("notes.txt"), "keep");

        store.deleteReports();
        Assertions.assertTrue(store.getReports().isEmpty());
        Assertions.assertTrue(Files.exists(other));
    }

    @Test
    @DisplayName("Broken reports don't hide the other ones")
    public void brokenReport() throws IOException {
        store.addReport(report(OLD));
        Files.writeString(folder.resolve("report-2025-05-05T05-05-05Z.json"), "{ broken");
        Files.writeString(folder.resolve("report-invalid.json"), "{}");

        Assertions.assertTrue(store.getReports().contains(report(OLD)));
        Assertions.assertEquals(2, store.getReportDates().size());
    }

    @Test
    @DisplayName("The file names are allowed on Windows")
    public void fileName() {
        store.addReport(report(OLD));
        Assertions.assertArrayEquals(new String[]{"report-2024-01-02T03-04-05Z.json"}, folder.toFile().list());
    }

    @Test
    @DisabledOnOs(OS.WINDOWS)
    @DisplayName("Reports with the old file name can still be read, replaced and deleted")
    public void oldFileName() throws IOException {
        Path oldFile = folder.resolve("report-2025-01-02T03:04:05Z.json");
        store.addReport(report(OLD));
        store.addReport(report(NEW));
        Files.move(folder.resolve("report-2025-01-02T03-04-05Z.json"), oldFile);

        Assertions.assertEquals(List.of(OLD, NEW), List.copyOf(store.getReportDates()));
        Assertions.assertEquals(report(NEW), store.getLatestReport());

        store.addReport(report(NEW));
        Assertions.assertFalse(Files.exists(oldFile));
        Assertions.assertEquals(2, store.getReports().size());

        Files.move(folder.resolve("report-2025-01-02T03-04-05Z.json"), oldFile);
        Assertions.assertTrue(store.deleteReport(NEW));
        Assertions.assertEquals(Set.of(report(OLD)), store.getReports());
    }
}
