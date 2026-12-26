package com.github.devcyntrix.deathchest.util.update;

import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.DisplayName;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.params.ParameterizedTest;
import org.junit.jupiter.params.provider.CsvSource;

@DisplayName("Version comparator tests")
public class VersionComparatorTest {

    @ParameterizedTest(name = "{0} is newer than {1}")
    @CsvSource({
            "3.1.0, 3.0.1",
            "3.0.2, 3.0.1",
            "3.10.0, 3.9.9",
            "4.0, 3.9.9",
            "3.1.1, 3.1",
            "v3.1.0, 3.0.1",
            "3.1.0, 3.1.0-SNAPSHOT",
            "3.1.0-SNAPSHOT, 3.0.1",
    })
    public void newerVersion(String newer, String older) {
        Assertions.assertTrue(VersionComparator.isNewer(newer, older));
        Assertions.assertFalse(VersionComparator.isNewer(older, newer), "The plugin would be downgraded");
    }

    @ParameterizedTest(name = "{0} is the same as {1}")
    @CsvSource({"3.1.0, 3.1.0", "3.1, 3.1.0", "v3.1.0, 3.1.0", "3.1.0-SNAPSHOT, 3.1.0-snapshot"})
    public void sameVersion(String first, String second) {
        Assertions.assertFalse(VersionComparator.isNewer(first, second));
        Assertions.assertFalse(VersionComparator.isNewer(second, first));
    }

    @Test
    @DisplayName("An unreadable answer is never newer")
    public void invalidVersion() {
        for (String version : new String[]{"", "<html>", "unknown", "-"}) {
            Assertions.assertFalse(VersionComparator.isNewer(version, "3.1.0"), version);
        }
    }
}
