File bomFileXml = new File(basedir, "target/bom.xml")
File bomFileJson = new File(basedir, "target/bom.json")

assert bomFileXml.exists()
assert bomFileJson.exists()

// normalize line endings: the BOM is written with the platform line separator (CRLF on Windows)
assert bomFileXml.text.normalize().contains('<reference type="website">\n' +
        '          <url>https://github.com/CycloneDX/cyclonedx-maven-plugin</url>\n' +
        '        </reference>')

assert !bomFileXml.text.contains('<property name="maven.optional.unused">')

// check default schema version
assert bomFileJson.text.contains('"specVersion" : "1.7"')

// Reproducible Builds
assert !bomFileJson.text.contains('"timestamp"')
assert bomFileJson.text.contains('"name" : "cdx:reproducible",')
assert bomFileJson.text.contains('"value" : "enabled"')

// dependency type=zip: check that artifact is described with license info (issue #431)
assert bomFileJson.text.contains('"group" : "com.ibm.websphere.appserver.features"')
assert bomFileJson.text.contains('"name" : "IBM International License Agreement for Non-Warranted Programs",')

File bomAggregateFileXml = new File(basedir, "target/bom-makeAggregateBom.xml")
File bomAggregateFileJson = new File(basedir, "target/bom-makeAggregateBom.json")

assert bomAggregateFileXml.exists()
assert bomAggregateFileJson.exists()

assert ! new File(basedir, "build.log").text.contains('[INFO] CycloneDX: Parameters')

// regression for https://github.com/CycloneDX/cyclonedx-maven-plugin/issues/564
assert ! new File(basedir, "build.log").text.contains('Unknown keyword')
