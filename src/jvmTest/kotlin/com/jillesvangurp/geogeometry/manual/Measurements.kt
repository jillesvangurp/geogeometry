package com.jillesvangurp.geogeometry.manual

import com.jillesvangurp.geo.GeoGeometry
import com.jillesvangurp.geo.vincenty
import com.jillesvangurp.geojson.*
import com.jillesvangurp.kotlin4example.Kotlin4Example
import kotlin.math.roundToInt

internal fun Kotlin4Example.measurements() {
    +"Use these functions to show how far away a location is, point an arrow toward a destination, or estimate the area of a site. Choose the calculation based on the inputs and the accuracy you need."
    +"These examples use `com.jillesvangurp.geo.GeoGeometry`, `com.jillesvangurp.geo.vincenty`, `com.jillesvangurp.geojson.*`, and `kotlin.math.roundToInt`."
    section("Distance and bearing between two points") {
        +"""
            - `distance` and the point extension `distanceTo` use the haversine formula on a sphere.
              Use them for general straight-line distance estimates. [Spherical distance formulas](https://www.movable-type.co.uk/scripts/latlong.html)
            - `equirectangularDistance` uses a flat approximation for short distances. It uses
              the raw difference in longitude, so a short trip across ±180° can look very long.
            - `vincenty` estimates distance and the initial and final bearings on the WGS 84
              ellipsoid. It can throw `IllegalStateException` if it fails to converge near
              antipodal points. The distance-only wrapper is spelled `GeoGeometry.vicentyDistance`.
              [Vincenty's paper](https://www.ngs.noaa.gov/PUBS_LIB/inverse.pdf)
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
        +"Bearings are clockwise from north. These measurements use longitude and latitude and omit elevation, terrain, and road routing."
    }
    section("Distance to a path or area") {
        +"""
            `distanceToLineString` approximates the shortest distance to any of the path's
            segments in meters. `distanceToPolygon` returns zero for a point inside or on
            the exterior ring. The polygon and multipolygon distance helpers ignore holes.
            For a point in a hole, measure to that hole's ring with `distanceToLineString`.
        """
        val path = example {
            val path = lineString(lonLat(13.37, 52.51), lonLat(13.38, 52.52))
            val point = lonLat(13.38, 52.51)
            println(GeoGeometry.distanceToLineString(point, path).roundToInt())
            listOf(path.lineStringGeometry(), point.geometry()).asFeatureCollection()
        }
        output(path)
        mapLink("Open the path and sample point", requireNotNull(path.result.getOrThrow()))
    }
    section("Area of a polygon") {
        +"""
            `Geometry.area()` returns an approximate area in square meters for a polygon or
            multipolygon. The calculation projects the ring around a local reference point and
            sums edge cross products. It subtracts holes and sums areas for multipolygons,
            so overlapping members are counted more than once. Use small, local shapes and
            split dateline-crossing shapes before measuring. [Shoelace formula](https://mathworld.wolfram.com/ShoelaceFormula.html)
        """
        val area = example {
            val plot = polygon(
                lonLat(13.40, 52.50), lonLat(13.41, 52.50),
                lonLat(13.41, 52.51), lonLat(13.40, 52.51),
            ).polygonGeometry()

            println(plot.area().roundToInt())
            plot
        }
        output(area)
        mapLink("Open the measured plot", requireNotNull(area.result.getOrThrow()))
    }
}
