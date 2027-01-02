package com.jillesvangurp.geogeometry.manual

import com.jillesvangurp.geo.GeoGeometry
import com.jillesvangurp.geo.vincenty
import com.jillesvangurp.geojson.*
import com.jillesvangurp.kotlin4example.Kotlin4Example
import kotlin.math.roundToInt

internal fun Kotlin4Example.measurements() {
    +"Distances are in meters, areas in square meters, and bearings in degrees clockwise from north. The calculations ignore elevation and terrain."
    imports(
        "com.jillesvangurp.geo.GeoGeometry",
        "com.jillesvangurp.geo.vincenty",
        "com.jillesvangurp.geojson.*",
        "kotlin.math.roundToInt",
    )
    section("Distance and bearing between two points") {
        +"""
            How much does the choice of formula matter between Brandenburg Gate
            and Berlin Central Station? All three calculations measure the direct
            distance between the landmarks.
        """
        output(example {
            val gate = lonLat(13.37770, 52.51627)
            val station = lonLat(13.36907, 52.52493)
            val geodesic = vincenty(gate, station)

            println("Spherical: ${gate.distanceTo(station).roundToInt()} m")
            val local = GeoGeometry.equirectangularDistance(gate, station)
            println("Local approximation: ${local.roundToInt()} m")
            println("Ellipsoidal: ${geodesic.distance.roundToInt()} m")
            println("Initial bearing: ${gate.headingTo(station).roundToInt()}°")
        })
        +"For this trip the spherical and local estimates agree to the nearest meter. The ellipsoidal result is about two meters longer. The initial heading of 329° points northwest."
        unorderedList(
            "`distanceTo` and `GeoGeometry.distance` use the [haversine formula](https://www.movable-type.co.uk/scripts/latlong.html) on a sphere. Use either for everyday estimates.",
            "`equirectangularDistance` approximates short distances on a flat surface. Avoid it across the antimeridian (±180°), where it can treat a short hop as a trip around the world.",
            "`vincenty` uses the [WGS 84 ellipsoid](https://www.ngs.noaa.gov/PUBS_LIB/inverse.pdf) and returns distance and both bearings. For distance alone, the API name is `GeoGeometry.vicentyDistance`. If the points are nearly opposite each other on Earth, the calculation can fail to converge and throw `IllegalStateException`.",
        )
    }
    section("Distance to a path or area") {
        +"""
            `distanceToLineString` estimates the shortest distance from a point
            to any segment of the path. The closest spot can be between vertices.
        """
        val path = example {
            val path = lineString(lonLat(13.37, 52.51), lonLat(13.38, 52.52))
            val point = lonLat(13.38, 52.51)
            println("${GeoGeometry.distanceToLineString(point, path).roundToInt()} m")
            listOf(path.lineStringGeometry(), point.geometry()).asFeatureCollection()
        }
        output(path)
        mapLink("Open the path and sample point", requireNotNull(path.result.getOrThrow()))
        +"`distanceToPolygon` returns zero inside or on the outer ring. Polygon and multipolygon distance functions ignore holes. For a point inside a hole, use `distanceToLineString` on that hole’s ring."
    }
    section("Area of a polygon") {
        +"""
            `area()` estimates the area of a local polygon using the
            [shoelace formula](https://mathworld.wolfram.com/ShoelaceFormula.html)
            on projected coordinates. It subtracts any holes. For a multipolygon,
            it adds the areas of all members, counting an overlap once for each member.
        """
        +"Split polygons that cross the antimeridian before measuring them."
        val area = example {
            val plot = polygon(
                lonLat(13.40, 52.50), lonLat(13.41, 52.50),
                lonLat(13.41, 52.51), lonLat(13.40, 52.51),
            ).polygonGeometry()

            println("${plot.area().roundToInt()} m²")
            plot
        }
        output(area)
        mapLink("Open the measured plot", requireNotNull(area.result.getOrThrow()))
    }
}
