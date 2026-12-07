package com.elfmcys.yesstevemodel.config;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

import java.nio.file.Files;
import java.nio.file.Path;

import static org.junit.jupiter.api.Assertions.*;

class ConfigSpecTest {
    @TempDir
    Path directory;

    @Test
    void removesObsoleteRendererOptionsWithoutResettingOtherSettings() throws Exception {
        Path file = directory.resolve("client.toml");
        Files.writeString(file, """
                [general]
                # obsolete compatibility renderer
                UseCompatibilityRenderer = true
                # obsolete GPU renderer
                UseGpuRenderer = false
                LazyModelLoading = false
                CustomSetting = 42
                """);

        GeneralConfig.buildSpec(file);

        String saved = Files.readString(file);
        assertFalse(saved.contains("UseCompatibilityRenderer"));
        assertFalse(saved.contains("UseGpuRenderer"));
        assertFalse(saved.contains("obsolete"));
        assertFalse(GeneralConfig.LAZY_MODEL_LOADING.get());
        assertTrue(saved.contains("CustomSetting = 42"));
    }
}
