package com.jillesvangurp.geogeometry.manual

import com.jillesvangurp.geo.GeoGeometry
import com.jillesvangurp.geojson.*
import com.jillesvangurp.kotlin4example.Kotlin4Example
import kotlin.math.roundToInt

internal fun Kotlin4Example.readme() {
    +"![Java CI with Gradle](https://github.com/jillesvangurp/geogeometry/actions/workflows/gradle.yml/badge.svg)"
    +"GeoGeometry is a Kotlin Multiplatform library for geographic calculations and GeoJSON. You can measure distances, check whether a point lies inside a polygon, and convert GPS coordinates to grid references."
    +"Use the same code on the JVM, JavaScript, WebAssembly (wasmJs), Linux, Windows (MinGW), macOS, and iOS."
    section("Install") { installation() }
    section("Measure the distance between two points") {
        +"How far is it from Brandenburg Gate to Berlin Central Station as the crow flies?"
        imports(
            "com.jillesvangurp.geo.GeoGeometry",
            "com.jillesvangurp.geojson.latLon",
            "kotlin.math.roundToInt",
        )
        +"Run this code in a `main` function."
        output(example {
            val gate = latLon(latitude = 52.51627, longitude = 13.37770)
            val station = latLon(latitude = 52.52493, longitude = 13.36907)

            println("${GeoGeometry.distance(gate, station).roundToInt()} m")
        })
        +"`latLon` takes latitude first. It returns a point in GeoJSON order, `[longitude, latitude]`. If your input already follows that order, use `lonLat`."
    }
    section("Manual") {
        +"The [manual](docs/README.md) includes runnable examples and links to view the results on geojson.io."
        readmeLinks()
    }
    section("Build from source") {
        +"Use JDK 21 or newer. The published JVM library targets Java 11."
        unorderedList(
            "`./gradlew jvmTest` runs the JVM tests, including the manual examples.",
            "`./gradlew build` builds and tests the targets supported by your machine.",
            "`./gradlew jvmTest --tests '*GenerateManualTest' --rerun` regenerates the README and manual with [kotlin4example](https://github.com/jillesvangurp/kotlin4example).",
        )
        +"To update the documentation, edit the [manual sources](src/jvmTest/kotlin/com/jillesvangurp/geogeometry/manual) and commit the regenerated Markdown with your changes."
    }
    section("License") {
        +"GeoGeometry is [MIT licensed](LICENSE). `GeoHashUtils` retains its Apache 2.0 notice from Apache Lucene. The Vincenty implementation retains its BSD 3-Clause notice from GeoCalc."
    }
}

private fun Kotlin4Example.installation() {
    +"Add the FORMATION Maven repository to your Gradle build."
    mdCodeBlock(
        """
        repositories {
            mavenCentral()
            maven("https://maven.tryformation.com/releases")
        }
        """.trimIndent(),
        "kotlin",
        reIndent = false,
    )
    +"Choose a version from [GitHub Releases](https://github.com/jillesvangurp/geogeometry/releases) and replace `<VERSION>` below. Add this line to `commonMain.dependencies` for Kotlin Multiplatform or `dependencies` for a JVM project."
    mdCodeBlock("""implementation("com.github.jillesvangurp:geogeometry:<VERSION>")""", "kotlin")
}

internal fun Kotlin4Example.gettingStarted() {
    section("Install") { installation() }
    section("Create and read a point") {
        +"`PointCoordinates` is an alias for `DoubleArray`. The first two values are `[longitude, latitude]` in WGS 84 decimal degrees. An optional third value holds altitude."
        imports(
            "com.jillesvangurp.geo.GeoGeometry",
            "com.jillesvangurp.geojson.*",
        )
        +"Choose the builder that matches your input order. Both check the ranges and store longitude first."
        val point = example {
            val gate = latLon(latitude = 52.51627, longitude = 13.37770)
            val sameGate = lonLat(longitude = 13.37770, latitude = 52.51627)
            println(gate.contentToString())
            println(gate.contentEquals(sameGate))
            gate.geometry()
        }
        output(point)
        mapLink("Open Brandenburg Gate", requireNotNull(point.result.getOrThrow()))
        +"Read the values with `gate.latitude` and `gate.longitude`. Use `contentEquals` to compare points and `contentDeepEquals` for nested coordinate arrays."
        +"Point arrays are mutable. Assigning a point to another variable shares the same array. Use `copyOf()` if you plan to change the copy."
    }
    section("Read coordinates from text") {
        +"`parseCoordinate` expects `latitude, longitude` with up to six decimal places per number. It returns `null` for invalid input, such as a latitude of 92°."
        output(example {
            val point = GeoGeometry.parseCoordinate("52.51627, 13.37770")
            println(point?.contentToString())
            println(GeoGeometry.parseCoordinate("92.0, 13.37770"))
        })
        +"Use `GeoGeometry.findAllCoordinates` to extract pairs from longer text. To display a point in degrees, minutes, and seconds, call `point?.humanReadable()` on the parsed result."
    }
    +"See [GeoJSON](geojson.md) to turn a point into a feature and serialize it."
}
