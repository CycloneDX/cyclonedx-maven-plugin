package org.cyclonedx.maven;

import java.io.File;
import java.util.Collections;
import java.util.Set;

import static org.cyclonedx.maven.TestUtils.getComponentNode;
import static org.cyclonedx.maven.TestUtils.getDependencyNode;
import static org.cyclonedx.maven.TestUtils.getDependencyReferences;
import static org.cyclonedx.maven.TestUtils.readXML;

import static org.junit.Assert.assertEquals;
import static org.junit.Assert.assertFalse;
import static org.junit.Assert.assertNotNull;
import static org.junit.Assert.assertNull;
import static org.junit.Assert.assertTrue;

import org.junit.Test;
import org.junit.runner.RunWith;
import org.w3c.dom.Document;
import org.w3c.dom.Node;
import org.w3c.dom.NodeList;

import io.takari.maven.testing.executor.MavenRuntime.MavenRuntimeBuilder;
import io.takari.maven.testing.executor.MavenVersions;
import io.takari.maven.testing.executor.junit.MavenJUnitTestRunner;

/**
 * test for <a href="https://github.com/CycloneDX/cyclonedx-maven-plugin/issues/328">issue #328</a>:
 * with useResolvedScope, a dependency declared with provided or test scope, which is also a transitive compile
 * dependency, is filtered with the scope Maven resolves for it, not with the scope of the transitive path.
 * <pre>
 * issue328
 * +- issue328_dependency (compile)
 * |  +- issue328_provided (compile, but the scope of the direct declaration wins)
 * |  |  \- issue328_shared (compile)
 * |  +- issue328_test (compile, but the scope of the direct declaration wins)
 * |  \- issue328_intermediate (compile)
 * |     \- issue328_shared (compile)
 * +- issue328_provided (provided)
 * \- issue328_test (test)
 * </pre>
 * Maven resolves issue328_provided as provided, issue328_test as test and issue328_shared as compile, so only
 * issue328_dependency, issue328_intermediate and issue328_shared are packaged (e.g. in a war). Without
 * useResolvedScope, issue328_provided and issue328_test are listed, because a compile path reaches them.
 */
@RunWith(MavenJUnitTestRunner.class)
@MavenVersions({"3.6.3"})
public class Issue328Test extends BaseMavenVerifier {

    private static final String ISSUE328_DEPENDENCY = "pkg:maven/com.example/issue328_dependency@1.0.0?type=jar";
    private static final String ISSUE328_INTERMEDIATE = "pkg:maven/com.example/issue328_intermediate@1.0.0?type=jar";
    private static final String ISSUE328_PROVIDED = "pkg:maven/com.example/issue328_provided@1.0.0?type=jar";
    private static final String ISSUE328_SHARED = "pkg:maven/com.example/issue328_shared@1.0.0?type=jar";
    private static final String ISSUE328_TEST = "pkg:maven/com.example/issue328_test@1.0.0?type=jar";

    public Issue328Test(MavenRuntimeBuilder runtimeBuilder) throws Exception {
        super(runtimeBuilder);
    }

    @Test
    public void testPathScopeFiltering() throws Exception {
        final File projDir = cleanAndBuild("issue-328", null);

        final Document bom = readXML(new File(projDir, "issue328/target/bom.xml"));

        final NodeList componentsList = bom.getElementsByTagName("components");
        assertEquals("Expected a single components element", 1, componentsList.getLength());
        final Node components = componentsList.item(0);

        // a compile path reaches them
        assertNotNull("Missing issue328_provided component", getComponentNode(components, ISSUE328_PROVIDED));
        assertNotNull("Missing issue328_test component", getComponentNode(components, ISSUE328_TEST));
        assertNotNull("Missing issue328_shared component", getComponentNode(components, ISSUE328_SHARED));
    }

    @Test
    public void testResolvedScopeFiltering() throws Exception {
        final File projDir = cleanAndBuild("issue-328", Collections.singletonMap("cyclonedx.useResolvedScope", "true"), null);

        final Document bom = readXML(new File(projDir, "issue328/target/bom.xml"));

        final NodeList componentsList = bom.getElementsByTagName("components");
        assertEquals("Expected a single components element", 1, componentsList.getLength());
        final Node components = componentsList.item(0);

        final NodeList dependenciesList = bom.getElementsByTagName("dependencies");
        assertEquals("Expected a single dependencies element", 1, dependenciesList.getLength());
        final Node dependencies = dependenciesList.item(0);

        // resolved as provided and test: neither component nor dependency
        assertNull("Unexpected issue328_provided component, its resolved scope is provided", getComponentNode(components, ISSUE328_PROVIDED));
        assertNull("Unexpected issue328_provided dependency, its resolved scope is provided", getDependencyNode(dependencies, ISSUE328_PROVIDED));
        assertNull("Unexpected issue328_test component, its resolved scope is test", getComponentNode(components, ISSUE328_TEST));
        assertNull("Unexpected issue328_test dependency, its resolved scope is test", getDependencyNode(dependencies, ISSUE328_TEST));

        // resolved as compile
        assertNotNull("Missing issue328_dependency component", getComponentNode(components, ISSUE328_DEPENDENCY));
        assertNotNull("Missing issue328_intermediate component", getComponentNode(components, ISSUE328_INTERMEDIATE));
        assertNotNull("Missing issue328_shared component", getComponentNode(components, ISSUE328_SHARED));

        /*
           <dependency ref="pkg:maven/com.example/issue328_dependency@1.0.0?type=jar">
             <dependency ref="pkg:maven/com.example/issue328_intermediate@1.0.0?type=jar"/>
           </dependency>
        */
        final Node dependencyNode = getDependencyNode(dependencies, ISSUE328_DEPENDENCY);
        assertNotNull("Missing issue328_dependency dependency", dependencyNode);
        final Set<String> dependencyDependencies = getDependencyReferences(dependencyNode);
        assertFalse("Unexpected issue328_provided dependency for issue328_dependency", dependencyDependencies.contains(ISSUE328_PROVIDED));
        assertFalse("Unexpected issue328_test dependency for issue328_dependency", dependencyDependencies.contains(ISSUE328_TEST));
        assertEquals("Invalid dependency count for issue328_dependency", 1, dependencyDependencies.size());
        assertTrue("Missing issue328_intermediate dependency for issue328_dependency", dependencyDependencies.contains(ISSUE328_INTERMEDIATE));

        /*
           <dependency ref="pkg:maven/com.example/issue328_intermediate@1.0.0?type=jar">
             <dependency ref="pkg:maven/com.example/issue328_shared@1.0.0?type=jar"/>
           </dependency>
        */
        final Node intermediateNode = getDependencyNode(dependencies, ISSUE328_INTERMEDIATE);
        assertNotNull("Missing issue328_intermediate dependency", intermediateNode);
        final Set<String> intermediateDependencies = getDependencyReferences(intermediateNode);
        assertEquals("Invalid dependency count for issue328_intermediate", 1, intermediateDependencies.size());
        assertTrue("Missing issue328_shared dependency for issue328_intermediate", intermediateDependencies.contains(ISSUE328_SHARED));
        assertNotNull("Missing issue328_shared dependency", getDependencyNode(dependencies, ISSUE328_SHARED));
    }
}
