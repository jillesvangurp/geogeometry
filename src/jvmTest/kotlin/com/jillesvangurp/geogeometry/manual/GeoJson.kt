package com.jillesvangurp.geogeometry.manual

import com.jillesvangurp.geojson.*
import com.jillesvangurp.kotlin4example.Kotlin4Example
import kotlinx.serialization.json.Json
import kotlinx.serialization.json.put

internal fun Kotlin4Example.geoJson() {
    +"Use GeoJSON to exchange map data with an API, draw a route or boundary, or attach labels and other properties to features. You can also open a small result in geojson.io to see where it lands."
    +"Use `com.jillesvangurp.geojson.*` for coordinate builders, the GeoJSON model, and its extensions. The model covers Point, MultiPoint, LineString, MultiLineString, Polygon, MultiPolygon, and GeometryCollection."
    mdCodeBlock(
        """
        import com.jillesvangurp.geojson.*
        import kotlinx.serialization.json.Json
        import kotlinx.serialization.json.put
        """.trimIndent(),
        "kotlin",
    )
    section("Build a line and attach properties") {
        +"""
            Builders such as `lineString` produce coordinate arrays. Use `lineStringGeometry()`
            to wrap the array in a `Geometry.LineString`. A `Feature` pairs a geometry with
            optional JSON properties and an optional string ID. A `FeatureCollection` groups features.
        """
        val route = example {
            val gate = lonLat(13.37770, 52.51627)
            val station = lonLat(13.36907, 52.52493)
            val line = lineString(gate, station).lineStringGeometry()

            val route = line.asFeatureWithProperties {
                title("Gate to station")
                put("mode", "walking")
            }
            val collection = FeatureCollection(listOf(route, gate.geometry().asFeature()))
            collection
        }
        val collection = requireNotNull(route.result.getOrThrow())
        mapLink("Open the line and its starting point", collection)
        +"For multiple open lines, use `Geometry.MultiLineString(arrayOf(firstLine, secondLine))`. The `multiLineString` coordinate helper currently requires its members to be closed rings."
    }
    section("Build a polygon with a hole") {
        +"""
            Supply the outer ring first and put interior rings in `holes`.
            `linearRingCoordinates` repeats the starting position at the end when needed.
            Use counterclockwise order for the exterior and clockwise order for holes, or call
            `ensureFollowsRightHandSideRule()` on the geometry to adjust the winding.
            [GeoJSON polygon specification](https://www.rfc-editor.org/rfc/rfc7946#section-3.1.6)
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
        +"Ring builders check closure and minimum length. Check for self-intersections and verify that holes are inside the exterior when accepting untrusted input."
    }
    section("Serialize and parse") {
        +"""
            Use `kotlinx.serialization.json.Json` to encode and decode the model.
            When you decode into `Geometry`, the GeoJSON `type` member selects the concrete
            geometry class. Use `Feature` or `FeatureCollection` when the enclosing object
            has one of those types.
        """
        val serialization = example {
            val value: Geometry = lonLat(13.3777, 52.51627).geometry()
            val json = Json.encodeToString<Geometry>(value)
            println(json)
            Json.decodeFromString<Geometry>(json)
        }
        output(serialization)
        mapLink("Open the decoded point", requireNotNull(serialization.result.getOrThrow()))
    }
    section("Open a result on a map") {
        +"Both `Geometry` and `FeatureCollection` have a `geoJsonIOUrl` extension. The link encodes the GeoJSON in its fragment. Use it for small examples. For large results, write the GeoJSON to a file and open it in a map viewer."
        val preview = example {
            val point = lonLat(13.3777, 52.51627).geometry()
            val url = point.geoJsonIOUrl.toString()
            println(url.startsWith("https://geojson.io/"))
            point
        }
        output(preview)
        mapLink("Open the point", requireNotNull(preview.result.getOrThrow()))
    }
}
