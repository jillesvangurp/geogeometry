package com.jillesvangurp.geogeometry.manual

import com.jillesvangurp.geo.GeoGeometry
import com.jillesvangurp.geojson.*
import com.jillesvangurp.kotlin4example.Kotlin4Example
import kotlin.math.roundToInt

internal fun Kotlin4Example.readme() {
    +"![Java CI with Gradle](https://github.com/jillesvangurp/geogeometry/actions/workflows/gradle.yml/badge.svg)"
    +"GeoGeometry is a Kotlin Multiplatform library for working with geographic coordinates, measuring and building shapes, and reading and writing GeoJSON."
    +"The library targets JVM, JavaScript, WebAssembly (wasmJs), Linux, Windows (MinGW), macOS, and iOS. The same geometry APIs are available in shared Kotlin code."
    section("Install") { installation() }
    section("Try it") {
        mdCodeBlock(
            """
            import com.jillesvangurp.geo.GeoGeometry
            import com.jillesvangurp.geojson.latLon
            import kotlin.math.roundToInt
            """.trimIndent(),
            "kotlin",
        )
        +"Paste this example into a Kotlin `main` function."
        quickStart()
        +"Point arrays store longitude first. The `latLon` helper accepts latitude first and puts the values in array order."
    }
    section("Manual") {
        +"Start with the [manual index](docs/README.md) or go directly to a topic."
        pageLinks("docs/")
    }
    section("Build from source") {
        +"Use JDK 21 or newer to build and run the test suite. The published JVM library targets Java 11."
        +"Run `./gradlew jvmTest` for the JVM suite or `./gradlew build` for the broader build. The JVM suite runs the manual examples with [kotlin4example](https://github.com/jillesvangurp/kotlin4example) and regenerates this README and the pages in `docs/`. To regenerate them on their own, run `./gradlew jvmTest --tests '*GenerateManualTest' --rerun`."
        +"Edit the [manual sources](src/jvmTest/kotlin/com/jillesvangurp/geogeometry/manual) and commit the regenerated Markdown alongside the source changes."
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
    +"Add the dependency to `commonMain.dependencies` in a multiplatform project or `dependencies` in a JVM project. Replace `<VERSION>` with a version from [GitHub Releases](https://github.com/jillesvangurp/geogeometry/releases)."
    mdCodeBlock("""implementation("com.github.jillesvangurp:geogeometry:<VERSION>")""", "kotlin")
}

private fun Kotlin4Example.quickStart() {
    val distance = example {
        val gate = latLon(latitude = 52.51627, longitude = 13.37770)
        val station = latLon(latitude = 52.52493, longitude = 13.36907)

        println(GeoGeometry.distance(gate, station).roundToInt())
    }
    output(distance)
    +"The result is the direct distance in meters between Brandenburg Gate and Berlin Central Station."
}

internal fun Kotlin4Example.gettingStarted() {
    +"Start here if you need to put a pin on a map or read a coordinate from an input field. The examples show how GeoGeometry stores longitude and latitude so you can pass the same point to its other APIs."
    installation()
    section("Create and read a point") {
        +"Import `com.jillesvangurp.geo.GeoGeometry` and `com.jillesvangurp.geojson.*` for these examples."
        +"GeoJSON positions are WGS 84 longitude and latitude in decimal degrees. `PointCoordinates` is a `DoubleArray` in `[longitude, latitude]` order, with an optional third altitude value. Use `latLon` or `lonLat` to construct a point with range checks and `.latitude` and `.longitude` to read it."
        val point = example {
            val gate = latLon(latitude = 52.51627, longitude = 13.37770)
            println(gate.latitude)
            println(gate.longitude)
            gate.geometry()
        }
        output(point)
        mapLink("Open Brandenburg Gate", requireNotNull(point.result.getOrThrow()))
        +"The coordinate types are aliases for mutable arrays. An assignment shares the array, and plain array equality compares identity. Use `contentEquals` on points or `contentDeepEquals` on nested coordinate arrays."
    }
    section("Read coordinates from text") {
        +"`parseCoordinate` accepts a latitude-longitude pair separated by a comma and returns a point or `null`. It accepts up to six decimal places. Use `findAllCoordinates` for pairs embedded in text and `humanReadable()` to format a point in degrees, minutes, and seconds."
        output(example {
            val point = GeoGeometry.parseCoordinate("52.51627, 13.37770")
            println(point?.contentToString())
            println(GeoGeometry.parseCoordinate("92.0, 13.37770"))
        })
    }
    +"To put points into features or exchange them as JSON, see [GeoJSON](geojson.md)."
}
