package dev.nagramv.features.about;

import org.junit.Test;

import static org.junit.Assert.assertEquals;

public class BuildLabelTest {
    @Test
    public void releaseHidesCommitAndTimestamp() {
        assertEquals("Nagram V v12.10.0 (1, TG 7031) arm64-v8a release",
                BuildLabel.format("12.10.0-abc1234", 1, 7031, "ARM64-V8A", "release", false, 42));
    }

    @Test
    public void diagnosticBuildKeepsCommitAndTimestamp() {
        assertEquals("Nagram V v12.10.0-abc1234 (2, TG 7031) x86 debug 42",
                BuildLabel.format("12.10.0-abc1234", 2, 7031, "x86", "debug", true, 42));
    }
}
