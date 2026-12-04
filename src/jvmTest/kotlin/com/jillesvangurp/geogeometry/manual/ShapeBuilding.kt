package com.jillesvangurp.geogeometry.manual

import com.jillesvangurp.geo.GeoGeometry
import com.jillesvangurp.geo.calculateConcaveHull
import com.jillesvangurp.geojson.*
import com.jillesvangurp.kotlin4example.Kotlin4Example

internal fun Kotlin4Example.shapeBuilding() {
    +"Draw a radius around a site, turn a cluster of observations into an outline, or simplify a detailed route before drawing it at a lower zoom."
    +"These examples use `com.jillesvangurp.geo.GeoGeometry`, `com.jillesvangurp.geo.calculateConcaveHull`, and `com.jillesvangurp.geojson.*`."
    +"The colors described on this page refer to geojson.io. GitHub renders the embedded maps in its default colors."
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
            rectangle to circle
        }
        val (rectangle, circle) = requireNotNull(shapes.result.getOrThrow())
        +"The map shows the rectangle in purple and the circle in teal."
        mapLink(
            "Open the circle and rectangle",
            FeatureCollection(
                listOf(
                    rectangle.mapShape("Rectangle", comparisonColor),
                    circle.mapShape("Circle", resultColor, opacity = 0.15),
                ),
            ),
        )
    }
    section("Compare convex and concave hulls") {
        +"""
            These sample observations trace a survey site with an inlet on its eastern
            side. Both hulls use the same samples. The convex hull spans the mouth of
            the inlet, while the concave hull follows the indentation.
        """
        +"""
            `polygonForPoints` builds a convex hull using a monotone-chain algorithm.
            The outline is like a rubber band stretched around the observations. Use at
            least three distinct points that are not on one line. The calculation
            treats longitude and latitude as planar coordinates, so use local data away
            from the antimeridian and poles.
            [Andrew's convex hull paper](https://doi.org/10.1016/0020-0190(79)90072-3)
        """
        +"""
            `calculateConcaveHull` uses a local projection and searches nearby points,
            starting with `k` neighbors. It can adjust `k` or return a fallback outline.
            Check that the result encloses the inputs and forms a valid ring before
            using it as a boundary.
            [Moreira and Santos's k-nearest-neighbors approach](https://hdl.handle.net/1822/6429)
        """
        val survey = example {
            val observations = listOf(
                lonLat(13.4687, 52.4959), lonLat(13.4701, 52.4951),
                lonLat(13.4736, 52.4950), lonLat(13.4773, 52.4959),
                lonLat(13.4779, 52.4972), lonLat(13.4756, 52.4971),
                lonLat(13.4731, 52.4972), lonLat(13.4718, 52.4981),
                lonLat(13.4727, 52.4993), lonLat(13.4745, 52.5000),
                lonLat(13.4770, 52.5005), lonLat(13.4766, 52.5020),
                lonLat(13.4744, 52.5026), lonLat(13.4715, 52.5020),
                lonLat(13.4693, 52.5008), lonLat(13.4686, 52.4986),
            )
            val convexRing = GeoGeometry.polygonForPoints(observations.toTypedArray())
            val concaveRing = calculateConcaveHull(observations, k = 3).toTypedArray()
            val convex = polygon(*convexRing)
            val concave = polygon(*concaveRing)
            Triple(observations, convex, concave)
        }
        val (observations, convex, concave) = requireNotNull(survey.result.getOrThrow())
        check(GeoGeometry.area(concave) < GeoGeometry.area(convex) * 0.90)
        check(observations.all { concave.contains(it) })
        val convexShape = convex.polygonGeometry().ensureFollowsRightHandSideRule()
        val concaveShape = concave.polygonGeometry().ensureFollowsRightHandSideRule()
        +"Orange dots mark the observations. The wider purple outline is the convex hull. The teal outline shows the concave hull."
        mapLink(
            "Open the survey observations and compare both hulls",
            FeatureCollection(
                listOf(
                    convexShape.mapShape("Convex hull", comparisonColor, opacity = 0.10, width = 4.0),
                    concaveShape.mapShape("Concave hull", resultColor, opacity = 0.20),
                    Geometry.MultiPoint(observations.toTypedArray()).mapPoint("Survey observations", inputColor),
                ),
            ),
        )
        +"To pad an outline, `expandPolygon` builds a convex hull around offset copies of the original vertices. The map shows how the teal result surrounds the orange survey outline and fills the inlet. The padding distance is approximate and any holes are dropped."
        val expanded = example {
            val padded = GeoGeometry.expandPolygon(meters = 25.0, points = concave)
            padded.polygonGeometry().ensureFollowsRightHandSideRule()
        }
        mapLink(
            "Open the original survey outline and the padded hull",
            FeatureCollection(
                listOf(
                    requireNotNull(expanded.result.getOrThrow())
                        .mapShape("Padded hull", resultColor, opacity = 0.15),
                    concaveShape.mapShape("Original survey outline", inputColor, width = 3.0),
                ),
            ),
        )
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
                lonLat(13.3658, 52.51160), lonLat(13.3669, 52.51178),
                lonLat(13.3680, 52.51170), lonLat(13.3692, 52.51194),
                lonLat(13.3703, 52.51184), lonLat(13.3715, 52.51202),
                lonLat(13.3724, 52.51194), lonLat(13.3733, 52.51200),
            )
            val simplified = GeoGeometry.simplifyLine(path, tolerance = 20.0)
            println("${path.size} vertices became ${simplified.size}")
            path.lineStringGeometry() to simplified.lineStringGeometry()
        }
        output(simplification)
        val (original, simplified) = requireNotNull(simplification.result.getOrThrow())
        +"The sample track through Tiergarten has several small bends. The original is orange and the simplified line is teal."
        mapLink(
            "Open the original and simplified route",
            FeatureCollection(
                listOf(
                    original.mapShape("Original route", inputColor, width = 5.0),
                    simplified.mapShape("Simplified route", resultColor),
                ),
            ),
        )
    }
}
