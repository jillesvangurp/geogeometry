package com.jillesvangurp.geogeometry.manual

import com.jillesvangurp.geojson.*
import com.jillesvangurp.kotlin4example.Kotlin4Example
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.put

internal fun Kotlin4Example.geoJson() {
    +"A **geometry** describes a shape. A **feature** adds information about it, such as a name or a travel mode. A **feature collection** groups features in one GeoJSON document."
    imports(
        "com.jillesvangurp.geojson.*",
        "kotlinx.serialization.json.Json",
        "kotlinx.serialization.json.put",
    )
    section("Build a line and attach properties") {
        +"""
            This example draws a straight line from Brandenburg Gate to Berlin
            Central Station and marks the starting point. `lineString` builds the
            coordinate array. `lineStringGeometry()` turns it into a GeoJSON line.
        """
        val route = example {
            val gate = lonLat(13.37770, 52.51627)
            val station = lonLat(13.36907, 52.52493)
            val line = lineString(gate, station).lineStringGeometry()

            val route = line.asFeatureWithProperties {
                title("Gate to station")
                put("mode", "walking")
            }
            FeatureCollection(listOf(route, gate.geometry().asFeature()))
        }
        val collection = requireNotNull(route.result.getOrThrow())
        mapLink("Open the line and its starting point", collection)
        +"For several open paths, pass their coordinate arrays to `Geometry.MultiLineString(arrayOf(firstLine, secondLine))`. The `multiLineString` helper requires closed rings."
    }
    section("Build a polygon with a hole") {
        +"""
            To exclude a courtyard from a building, pass its ring in `holes`.
            `linearRingCoordinates` closes the ring by repeating the first point
            if needed.
        """
        val polygon = example {
            val courtyard = linearRingCoordinates(
                lonLat(13.401, 52.501), lonLat(13.401, 52.502),
                lonLat(13.402, 52.502), lonLat(13.402, 52.501),
            )
            polygon(
                lonLat(13.400, 52.500), lonLat(13.403, 52.500),
                lonLat(13.403, 52.503), lonLat(13.400, 52.503),
                holes = arrayOf(courtyard),
            ).polygonGeometry()
        }
        mapLink("Open the polygon and courtyard", requireNotNull(polygon.result.getOrThrow()))
        +"The [GeoJSON specification](https://www.rfc-editor.org/rfc/rfc7946#section-3.1.6) calls for counterclockwise exterior rings and clockwise holes. Call `ensureFollowsRightHandSideRule()` to adjust the winding."
        +"Ring builders check closure and minimum length. For external data, also check that the rings do not cross themselves and that each hole lies inside the exterior."
    }
    section("Serialize and parse") {
        +"""
            Choose the Kotlin type that matches the outermost JSON object.
            For a geometry, `Json.decodeFromString<Geometry>` reads the `type` field
            to decide which shape to create. For a feature or collection, decode
            to `Feature` or `FeatureCollection` instead.
        """
        val serialization = example {
            val value: Geometry = lonLat(13.3777, 52.51627).geometry()
            val json = Json.encodeToString<Geometry>(value)
            println(json)
            Json.decodeFromString<Geometry>(json)
        }
        output(serialization)
    }
    section("Open a result on a map") {
        +"Use `geoJsonIOUrl` on a `Geometry` or `FeatureCollection` to create a geojson.io link. The URL contains the entire GeoJSON document, so use a file for large datasets."
        val preview = example {
            val point = lonLat(13.3777, 52.51627).geometry()
            println(point.geoJsonIOUrl)
            point
        }
        mapLink("Open the point", requireNotNull(preview.result.getOrThrow()))
    }
}
