import groovy.json.JsonSlurper
import java.security.MessageDigest
import java.util.zip.ZipFile

// Compare artifact contents so that native JARs with different classifiers remain distinct.
def packaged = new ZipFile(new File(basedir, 'target/application.war')).withCloseable { war ->
    war.entries().findAll { it.name.startsWith('WEB-INF/lib/') && it.name.endsWith('.jar') }.collect { entry ->
        war.getInputStream(entry).withCloseable { stream ->
            MessageDigest.getInstance('SHA-256').digest(stream.bytes).encodeHex().toString()
        }
    }.sort()
}
['bom', 'runtime-only'].each { name ->
    def bom = new JsonSlurper().parse(new File(basedir, "target/${name}.json"))
    def components = bom.components ?: []
    def reported = components.collect { component -> component.hashes.find { it.alg == 'SHA-256' }.content }.sort()
    assert reported == packaged
    assert !components.any { it.name == 'netty-all' }
}
return true
