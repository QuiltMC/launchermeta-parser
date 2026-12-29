/*
 * Copyright 2021 QuiltMC
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 */
package org.quiltmc.launchermeta.version.v1;

import java.io.FileNotFoundException;
import java.io.IOException;
import java.net.URL;
import java.nio.charset.StandardCharsets;
import java.util.zip.ZipEntry;
import java.util.zip.ZipInputStream;

import com.google.gson.JsonElement;
import com.google.gson.JsonParser;
import org.junit.jupiter.api.Assertions;
import org.junit.jupiter.api.Test;

import org.quiltmc.launchermeta.TestUtil;
import org.quiltmc.launchermeta.version_manifest.VersionManifest;

import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;

public class VersionTest {
    private static final String VERSION_URL = "https://piston-meta.mojang.com/v1/packages/dbcb9b8dabd8144cc4814ac5bec94e73a1c82c88/25w45a.json";
    private static final String MANIFEST_URL = "https://launchermeta.mojang.com/mc/game/version_manifest_v2.json";

    // Linked from https://www.minecraft.net/en-us/article/minecraft-snapshot-25w45a
    private static final String UNOBFUSCATED_URL = "https://piston-data.mojang.com/v1/objects/de334d80d9ddc5abb94c611b8ad10f9125c4c421/25w45a_unobfuscated.zip";
    private static final String UNOBFUSCATED_JSON = "25w45a_unobfuscated/25w45a_unobfuscated.json";

    private static String readUnobfuscatedVersion() throws IOException {
        try (ZipInputStream zip = new ZipInputStream(new URL(UNOBFUSCATED_URL).openStream())) {
            ZipEntry entry;
            while ((entry = zip.getNextEntry()) != null) {
                if (UNOBFUSCATED_JSON.equals(entry.getName())) {
                    return new String(zip.readAllBytes(), StandardCharsets.UTF_8);
                }
            }
        }
        throw new FileNotFoundException(UNOBFUSCATED_JSON + " missing from " + UNOBFUSCATED_URL);
    }

    @Test
    public void testParseDoesNotThrow() throws IOException {
        JsonElement json = TestUtil.getJsonFromURL(VERSION_URL);
        assertDoesNotThrow(() -> {
            Version version = Version.fromJson(json);
        });
    }

    @Test
    public void testParseFullJson() throws IOException {
        JsonElement json = TestUtil.getJsonFromURL(VERSION_URL);
        Assertions.assertTrue(TestUtil.compareJsonElements(json, TestUtil.GSON.toJsonTree(Version.fromJson(json))));
    }

    @Test
    public void testParse25w45aUnobfuscated() throws IOException {
        String source = readUnobfuscatedVersion();
        Version version = assertDoesNotThrow(() -> Version.fromString(source));
        Assertions.assertEquals("25w45a_unobfuscated", version.getId());
        Assertions.assertEquals("unobfuscated", version.getType());

        JsonElement json = JsonParser.parseString(source);
        Assertions.assertTrue(TestUtil.compareJsonElements(json, TestUtil.GSON.toJsonTree(Version.fromJson(json))));
    }

    @Test
    public void assertNoMethodReturnsAreNull() throws IOException {
        VersionManifest.fromJson(TestUtil.getJsonFromURL(MANIFEST_URL))
                .getVersions()
                .parallelStream()
                .map(version -> {
                    JsonElement json = null;
                    try {
                        json = TestUtil.getJsonFromURL(version.getUrl());
                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                    return Version.fromJson(json);
                })
                .forEach(TestUtil.checkNoMethodsReturnNull(Version.class));
    }

    @Test
    public void assertCreatesSameJson() throws IOException {
        VersionManifest.fromJson(TestUtil.getJsonFromURL(MANIFEST_URL))
                .getVersions()
                .parallelStream()
                .forEach(version -> {
                    JsonElement json = null;
                    try {
                        json = TestUtil.getJsonFromURL(version.getUrl());
                    } catch (IOException e) {
                        e.printStackTrace();
                    }
                    Version parsed = Version.fromJson(json);
                    JsonElement parsedJson = TestUtil.GSON.toJsonTree(parsed);
                    if (!TestUtil.compareJsonElements(json, parsedJson)) {
                        Assertions.assertEquals(TestUtil.GSON.toJson(json), TestUtil.GSON.toJson(parsed), String.format("Failed to match version %s", version.getId()));
                    }
                });
    }
}