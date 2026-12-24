/*
 * This file is part of CycloneDX Maven Plugin.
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
 *
 * SPDX-License-Identifier: Apache-2.0
 * Copyright (c) OWASP Foundation. All Rights Reserved.
 */
package org.cyclonedx.maven;

import org.apache.maven.artifact.Artifact;
import org.apache.maven.artifact.DefaultArtifact;
import org.apache.maven.artifact.handler.DefaultArtifactHandler;
import org.cyclonedx.maven.transformers.SpringBootRepackageTransformer;
import org.cyclonedx.maven.transformers.WarTransformer;
import org.cyclonedx.model.Component;
import org.cyclonedx.model.Evidence;
import org.cyclonedx.model.Pedigree;
import org.cyclonedx.model.component.evidence.Occurrence;
import org.junit.jupiter.api.Test;

import java.io.File;
import java.util.Arrays;

import static java.util.Collections.singletonList;
import static java.util.Collections.singletonMap;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertNull;
import static org.junit.jupiter.api.Assertions.assertTrue;

class BomTransformerTest {
    @Test
    void systemScopeClearsOnlyGeneratedOccurrences() {
        for (BomTransformer transformer : Arrays.asList(new WarTransformer(), new SpringBootRepackageTransformer())) {
            Component component = new Component();
            Occurrence existing = new Occurrence();
            existing.setLocation("source/pom.xml");
            component.setEvidence(new Evidence());
            component.getEvidence().addOccurrence(existing);
            Artifact artifact = new DefaultArtifact("org.example", "lib", "1", Artifact.SCOPE_COMPILE,
                    "jar", null, new DefaultArtifactHandler("jar"));
            artifact.setFile(new File("repo/lib-1.jar"));
            transformer.transform(null, new Component(), singletonMap("lib", component), singletonMap("lib", artifact));
            assertEquals(2, component.getEvidence().getOccurrences().size());

            artifact.setScope(Artifact.SCOPE_SYSTEM);
            transformer.transform(null, new Component(), singletonMap("lib", component), singletonMap("lib", artifact));
            assertTrue(component.getIsExternal());
            assertEquals(singletonList(existing), component.getEvidence().getOccurrences());
        }
    }

    @Test
    void packagingPreservesUnrelatedNotes() {
        Component component = new Component();
        component.setPedigree(new Pedigree());
        component.getPedigree().setNotes("Patched by vendor");

        Artifact artifact = new DefaultArtifact("org.example", "lib", "1", Artifact.SCOPE_COMPILE,
                "jar", "tests", new DefaultArtifactHandler("jar"));
        artifact.setFile(new File("repo/lib-1-tests.jar"));
        BomTransformer.markEmbedded(component, artifact, "WEB-INF/lib/");
        BomTransformer.markEmbedded(component, artifact, "BOOT-INF/lib/");
        assertEquals(1, component.getEvidence().getOccurrences().size());
        assertEquals("BOOT-INF/lib/lib-1-tests.jar", component.getEvidence().getOccurrences().get(0).getLocation());
        BomTransformer.markExternal(component);
        assertNull(component.getEvidence());

        assertEquals("Patched by vendor", component.getPedigree().getNotes());
    }
}
