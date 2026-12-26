package com.github.devcyntrix.deathchest.util.update;

import org.jetbrains.annotations.NotNull;

import java.math.BigInteger;
import java.util.Comparator;

/**
 * Compares versions like 3.1.0, v3.1 or 3.1.0-SNAPSHOT. A version with a suffix is older than the same one without it.
 */
public final class VersionComparator implements Comparator<String> {

    public static final VersionComparator INSTANCE = new VersionComparator();

    private VersionComparator() {
    }

    public static boolean isNewer(@NotNull String version, @NotNull String current) {
        return INSTANCE.compare(version, current) > 0;
    }

    @Override
    public int compare(@NotNull String first, @NotNull String second) {
        String[] firstParts = normalize(first).split("-", 2);
        String[] secondParts = normalize(second).split("-", 2);

        String[] firstNumbers = firstParts[0].split("\\.");
        String[] secondNumbers = secondParts[0].split("\\.");
        for (int i = 0; i < Math.max(firstNumbers.length, secondNumbers.length); i++) {
            int result = getNumber(firstNumbers, i).compareTo(getNumber(secondNumbers, i));
            if (result != 0)
                return result;
        }

        if (firstParts.length != secondParts.length)
            return firstParts.length < secondParts.length ? 1 : -1;
        return firstParts.length == 1 ? 0 : firstParts[1].compareToIgnoreCase(secondParts[1]);
    }

    private static String normalize(String version) {
        String trimmed = version.trim();
        return trimmed.startsWith("v") || trimmed.startsWith("V") ? trimmed.substring(1) : trimmed;
    }

    private static BigInteger getNumber(String[] numbers, int index) {
        if (index >= numbers.length || !numbers[index].matches("[0-9]+"))
            return BigInteger.ZERO;
        return new BigInteger(numbers[index]);
    }
}
