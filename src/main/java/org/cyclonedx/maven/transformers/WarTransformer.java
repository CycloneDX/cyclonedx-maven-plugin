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
package org.cyclonedx.maven.transformers;

import org.apache.maven.artifact.Artifact;
import org.apache.maven.plugin.MojoExecution;
import org.cyclonedx.maven.BomTransformer;
import org.cyclonedx.model.Component;
import org.cyclonedx.model.Pedigree;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

import javax.inject.Named;
import javax.inject.Singleton;
import java.util.Map;

@Singleton
@Named("org.apache.maven.plugins:maven-war-plugin:war")
public class WarTransformer implements BomTransformer {
    private static final Logger LOG = LoggerFactory.getLogger(WarTransformer.class);

    @Override
    public void transform(MojoExecution execution, Component metadataComponent,
            Map<String, Component> components, Map<String, Artifact> artifacts) {
        metadataComponent.setType(Component.Type.APPLICATION);

        components.forEach((purl, c) -> {
            String scope = artifacts.get(purl).getScope();
            if (!(Artifact.SCOPE_COMPILE.equals(scope) || Artifact.SCOPE_RUNTIME.equals(scope))) {
                BomTransformer.markExternal(c);
                return;
            }
            c.setIsExternal(false);
            Pedigree p = new Pedigree();
            c.setPedigree(p);
            p.setNotes("stored in WEB-INF/lib/");
        });

        // TODO manage advanced configurations of the goal https://maven.apache.org/plugins/maven-war-plugin/war-mojo.html
        // - attachClasses
    }
}
