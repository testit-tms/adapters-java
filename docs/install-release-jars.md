# Install adapters-java from GitHub Release JAR zip

Use this when Maven Central is unavailable. Download  
`adapters-java-<version>-jars.zip` from the [Releases](https://github.com/testit-tms/adapters-java/releases) page, unpack it.

Inside:

```text
jars/
  testit-java-commons-<version>.jar
  testit-adapter-junit5-<version>.jar
  …
```

Group id: **`ru.testit`**. Version: the release tag (e.g. `4.2.7` or `4.2.2-TMS-6.0`).

Always need **`testit-java-commons`** plus the adapter you use (junit5 / testng / cucumber7 / …).  
Third-party deps (JUnit, Cucumber, HTTP client, …) still come from Maven Central as usual.

---

## Option A — install into local Maven repo (recommended)

Requires Maven CLI. From the unpacked `jars/` directory:

```bash
VERSION=4.2.7   # same as release tag

for f in testit-*.jar; do
  artifact="${f%-${VERSION}.jar}"
  mvn install:install-file \
    -Dfile="$f" \
    -DgroupId=ru.testit \
    -DartifactId="$artifact" \
    -Dversion="$VERSION" \
    -Dpackaging=jar
done
```

PowerShell:

```powershell
$VERSION = "4.2.7"
Get-ChildItem testit-*.jar | ForEach-Object {
  $artifact = $_.BaseName -replace "-$VERSION$", ""
  mvn install:install-file `
    "-Dfile=$($_.FullName)" `
    "-DgroupId=ru.testit" `
    "-DartifactId=$artifact" `
    "-Dversion=$VERSION" `
    "-Dpackaging=jar"
}
```

Then keep normal dependencies in `pom.xml` / `build.gradle`:

```xml
<dependency>
  <groupId>ru.testit</groupId>
  <artifactId>testit-adapter-junit5</artifactId>
  <version>4.2.7</version>
</dependency>
```

```kotlin
implementation("ru.testit:testit-adapter-junit5:4.2.7")
```

Gradle/Maven will resolve them from `~/.m2/repository`.

---

## Option B — Gradle `flatDir` / files (no Maven install)

```kotlin
repositories {
    flatDir { dirs("/path/to/unpacked/jars") }
    mavenCentral()
}

dependencies {
    implementation(":testit-java-commons-4.2.7")
    implementation(":testit-adapter-junit5-4.2.7")
}
```

Or:

```kotlin
dependencies {
    implementation(files(
        "libs/testit-java-commons-4.2.7.jar",
        "libs/testit-adapter-junit5-4.2.7.jar",
    ))
}
```

Note: with `files` / `flatDir`, transitive POM metadata for Test IT modules is missing — put **commons + adapter** jars on the classpath explicitly.

---

## Option C — IDE / classpath

Add the needed jars from `jars/` to the module classpath (commons + your adapter). Runtime frameworks still need their own deps from Maven Central.

---

## Check

After Option A:

```text
~/.m2/repository/ru/testit/testit-adapter-junit5/<version>/
```

Run a smoke test with TMS env as usual (`TMS_URL`, `TMS_PRIVATE_TOKEN`, …).
