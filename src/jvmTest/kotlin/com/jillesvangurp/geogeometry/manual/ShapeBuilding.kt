package com.jillesvangurp.geogeometry.manual

import com.jillesvangurp.geo.GeoGeometry
import com.jillesvangurp.geo.calculateConcaveHull
import com.jillesvangurp.geojson.*
import com.jillesvangurp.kotlin4example.Kotlin4Example

internal fun Kotlin4Example.shapeBuilding() {
    +"Draw a radius around a site, turn a cluster of observations into an outline, or simplify a detailed route before drawing it at a lower zoom."
    +"These examples use `com.jillesvangurp.geo.GeoGeometry`, `com.jillesvangurp.geo.calculateConcaveHull`, and `com.jillesvangurp.geojson.*`."
    section("Approximate a circle or rectangle") {
        +"""
            GeoJSON has no circle type. `circle2polygon` returns a closed polygon with a
            radius in meters and at least three segments. More segments give a smoother
            outline and a larger result. The approximation works best for small circles
            away from the poles. For a rectangle around a point, use
            `rectangleAroundCentroid` with the full north–south and east–west dimensions in meters.
        """
        val shapes = example {
            val circle = GeoGeometry.circle2polygon(
                segments = 16, centerLat = 52.516, centerLon = 13.378, radius = 150.0,
            ).polygonGeometry()
            val rectangle = GeoGeometry.rectangleAroundCentroid(
                latitude = 52.516, longitude = 13.378,
                latitudinalMeters = 360.0, longitudinalMeters = 420.0,
            ).toGeometry()
            listOf(rectangle, circle).asFeatureCollection()
        }
        mapLink("Open the circle and rectangle", requireNotNull(shapes.result.getOrThrow()))
    }
    section("Build an outline around points") {
        +"""
            `polygonForPoints` builds a convex hull using a monotone-chain algorithm.
            The convex hull is the outline a stretched rubber band would make around the
            points. Use at least three distinct points that are not on one line. The
            calculation treats longitude and latitude as planar coordinates. Use it with
            local data away from the antimeridian and poles.
            [Andrew's convex hull paper](https://doi.org/10.1016/0020-0190(79)90072-3)
        """
        val convex = example {
            val points = multiPoint(
                lonLat(13.400, 52.500), lonLat(13.405, 52.500),
                lonLat(13.405, 52.505), lonLat(13.400, 52.505),
                lonLat(13.402, 52.501), lonLat(13.401, 52.503),
            )
            val ring = GeoGeometry.polygonForPoints(points)
            val hull = Geometry.Polygon(arrayOf(ring)).ensureFollowsRightHandSideRule()
            listOf(hull, points.multiPointGeometry()).asFeatureCollection()
        }
        mapLink("Open the convex hull and input points", requireNotNull(convex.result.getOrThrow()))
        +"""
            `calculateConcaveHull` can follow indentations. It uses a local projection and
            searches nearby points, starting with `k` neighbors. The search can adjust
            `k` and return a fallback outline. Treat the result as a best-effort estimate
            and check that it encloses the inputs and has a valid ring before using it as
            a boundary. [Moreira and Santos's k-nearest-neighbors approach](https://hdl.handle.net/1822/6429)
        """
        val concave = example {
            val points = listOf(
                lonLat(13.400, 52.500), lonLat(13.402, 52.500),
                lonLat(13.404, 52.500), lonLat(13.404, 52.502),
                lonLat(13.404, 52.504), lonLat(13.403, 52.504),
                lonLat(13.403, 52.501), lonLat(13.401, 52.501),
                lonLat(13.401, 52.504), lonLat(13.400, 52.504),
                lonLat(13.400, 52.502),
            )
            val ring = calculateConcaveHull(points, k = 3)
            val hull = polygon(*ring.toTypedArray()).polygonGeometry()
                .ensureFollowsRightHandSideRule()
            listOf(hull, multiPoint(*points.toTypedArray()).multiPointGeometry())
                .asFeatureCollection()
        }
        mapLink("Open the concave hull and input points", requireNotNull(concave.result.getOrThrow()))
        +"To pad an outline, `expandPolygon` builds a convex hull around offset copies of the original vertices. It fills concavities and drops holes. The distance is approximate."
        val expanded = example {
            val outline = polygon(
                lonLat(13.400, 52.500), lonLat(13.404, 52.500),
                lonLat(13.404, 52.504), lonLat(13.400, 52.504),
            )
            val expanded = GeoGeometry.expandPolygon(25.0, outline).polygonGeometry()
                .ensureFollowsRightHandSideRule()
            listOf(expanded, outline.polygonGeometry()).asFeatureCollection()
        }
        mapLink("Open the padded and original outlines", requireNotNull(expanded.result.getOrThrow()))
    }
    section("Simplify a line or polygon") {
        +"""
            `simplifyLine`, `simplifyPolygon`, and `simplifyMultiPolygon` use a
            Douglas–Peucker-style algorithm with a tolerance in meters. Use them to
            reduce detail for display. It can drop endpoints when splitting a line and
            collapse polygon rings, so check the result before using it for routing,
            containment, or export. [Douglas and Peucker's paper](https://www2.ipcku.kansai-u.ac.jp/~yasumuro/M_InfoMedia/paper/Douglas73.pdf)
        """
        val simplification = example {
            val path = lineString(
                lonLat(13.370, 52.510),
                lonLat(13.375, 52.5101),
                lonLat(13.380, 52.510),
            )
            val simplified = GeoGeometry.simplifyLine(path, tolerance = 20.0)
            println("${path.size} vertices became ${simplified.size}")
            listOf(path.lineStringGeometry(), simplified.lineStringGeometry())
                .asFeatureCollection()
        }
        output(simplification)
        mapLink("Open the original and simplified route", requireNotNull(simplification.result.getOrThrow()))
    }
}
