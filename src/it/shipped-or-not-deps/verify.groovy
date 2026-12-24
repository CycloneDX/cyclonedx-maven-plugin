import groovy.json.JsonSlurper

File aggregateBom = new File(basedir, "target/bom.json")
assert aggregateBom.exists() : "aggregate BOM was not generated"

def bom = new JsonSlurper().parse(aggregateBom)
assert !bom.components.any { it.isExternal && it.evidence?.occurrences }

def war = bom.components.find { component ->
    component.purl == "pkg:maven/org.cyclonedx.its/war@1.0-SNAPSHOT?type=war"
}

assert war != null : "war reactor component is missing from aggregate BOM"
assert war.type == "application" : "war reactor component was not transformed with its own lifecycle plan"

def checkPackaging = { String module, String archive, String libDir, boolean packagesProvided ->
    File target = new File(basedir, "shipped/${module}/target")
    def moduleBom = new JsonSlurper().parse(new File(target, "bom.json"))
    def xml = new groovy.xml.XmlSlurper().parse(new File(target, "bom.xml"))
    new java.util.zip.ZipFile(new File(target, archive)).withCloseable { zip ->
        def checkDependency = { String name, String version, boolean packaged ->
            def component = moduleBom.components.find { it.name == name }
            assert component != null
            String location = "${libDir}/${name}-${version}.jar"
            assert (zip.getEntry(location) != null) == packaged
            def xmlComponent = xml.components.component.find { it.name.text() == name }
            assert xmlComponent.evidence.occurrences.occurrence.location*.text() == (packaged ? [location] : [])
            assert (component.evidence?.occurrences*.location ?: []) == (packaged ? [location] : [])
            assert component.pedigree?.notes == null
            assert component.isExternal == !packaged
            if (packaged) {
                assert component.version == version
                assert component.versionRange == null
            } else {
                assert component.version == null
                assert component.versionRange == 'vers:maven/*'
            }
        }
        checkDependency('commons-codec', '1.18.0', true)
        checkDependency('commons-cli', '1.9.0', true)
        checkDependency('commons-lang3', '3.17.0', packagesProvided)
        checkDependency('hamcrest', '2.2', false)
    }
}

checkPackaging('war', 'war-1.0-SNAPSHOT.war', 'WEB-INF/lib', false)
checkPackaging('springboot-jetty', 'sprinboot-jetty-1.0-SNAPSHOT-exec.jar', 'BOOT-INF/lib', true)
