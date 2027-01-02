package com.jillesvangurp.geogeometry.manual

import com.jillesvangurp.geo.*
import com.jillesvangurp.geojson.*
import com.jillesvangurp.kotlin4example.Kotlin4Example
import kotlin.math.roundToInt

internal fun Kotlin4Example.coordinateGrids() {
    +"Convert field reports and survey data into longitude and latitude for a map, or turn a map position into a grid reference you can share."
    +"These examples use `com.jillesvangurp.geo.*`, `com.jillesvangurp.geojson.*`, and `kotlin.math.roundToInt`."
    +"""
        `toUtmOrUps()` chooses a grid from the latitude. GeoGeometry uses UTM
        (Universal Transverse Mercator) from 80°S through 84°N and UPS (Universal
        Polar Stereographic) beyond those limits. Both give an easting and a
        northing in meters. Keep the grid designation with the numbers.
        [GeographicLib UTM and UPS reference](https://geographiclib.sourceforge.io/C++/doc/classGeographicLib_1_1UTMUPS.html)
    """
    section("Compare two positions in the same UTM zone") {
        +"""
            Brandenburg Gate and Alexanderplatz are both in UTM zone 33, latitude
            band U. Subtract their grid coordinates to see how far east and north
            Alexanderplatz lies from the gate along the grid axes.
        """
        val berlin = example {
            val gate = latLon(52.51627, 13.37770).toUtmOrUps()
            val alex = latLon(52.52198, 13.41320).toUtmOrUps()

            println("Gate: ${gate.longitudeZone}${gate.latitudeZoneLetter}")
            println("${gate.easting.roundToInt()} m E, ${gate.northing.roundToInt()} m N")
            println("From Brandenburg Gate to Alexanderplatz:")
            println("East: ${(alex.easting - gate.easting).roundToInt()} m")
            println("North: ${(alex.northing - gate.northing).roundToInt()} m")
            gate.toPointCoordinates() to alex.toPointCoordinates()
        }
        output(berlin)
        val (gate, alex) = requireNotNull(berlin.result.getOrThrow())
        +"""
            Both pins show the positions after `toPointCoordinates()` converts them
            back to WGS 84 in GeoJSON order `[longitude, latitude]`. Start at
            Brandenburg Gate on the left. Alexanderplatz is much farther east than
            north of the gate, so its pin is well to the right and only a little higher.
        """
        mapLink(
            "Open both Berlin landmarks",
            FeatureCollection(
                listOf(
                    gate.geometry().mapPoint("Brandenburg Gate · UTM 33U", inputColor),
                    alex.geometry().mapPoint("Alexanderplatz · UTM 33U", resultColor),
                ),
            ),
        )
    }
    section("Cross the northern UTM limit into UPS") {
        +"""
            What changes when you cross 84°N? Compare the Svalbard Museum in
            Longyearbyen with a point almost due north of it in the Arctic Ocean.
            `toUtmOrUps()` selects a different grid for each point. The grids have
            different origins, so subtracting their eastings and northings would
            give misleading distances.
        """
        val polar = example {
            val museum = latLon(78.222378, 15.652313).toUtmOrUps()
            val offshore = latLon(84.5, 15.0).toUtmOrUps()

            fun gridName(grid: UtmCoordinate) = if (grid.isUps) {
                "UPS ${grid.latitudeZoneLetter}"
            } else {
                "UTM ${grid.longitudeZone}${grid.latitudeZoneLetter}"
            }
            println("Museum: ${gridName(museum)}")
            println("Offshore: ${gridName(offshore)}")
            val east = offshore.easting.roundToInt()
            println("$east m E, ${offshore.northing.roundToInt()} m N")
            val point = offshore.toPointCoordinates()
            println(point.map { GeoGeometry.roundToDecimals(it, 6) })
            museum.toPointCoordinates() to point
        }
        output(polar)
        val (museum, offshore) = requireNotNull(polar.result.getOrThrow())
        +"""
            The line marks the northern limit of UTM at 84°N. The lower pin is
            the museum on Svalbard (UTM 33X). We chose a point in the Arctic Ocean
            for the upper pin, half a degree beyond the line (UPS Z). Its coordinates
            after conversion back to WGS 84 are `[15.0, 84.5]`, the original
            longitude and latitude.
        """
        mapLink(
            "Open Svalbard, the UTM limit and the UPS position",
            FeatureCollection(
                listOf(
                    lineString(latLon(84.0, 0.0), latLon(84.0, 30.0)).lineStringGeometry()
                        .mapShape("Northern UTM limit · 84°N", comparisonColor),
                    museum.geometry().mapPoint("Svalbard Museum · UTM 33X", inputColor),
                    offshore.geometry().mapPoint("Arctic Ocean · UPS Z", resultColor),
                ),
            ),
        )
        +"""
            GitHub displays the points in Web Mercator, which cuts off near 85°N.
            Use a polar map projection for positions closer to the pole.
        """
        +"""
            `UtmCoordinate` represents either grid. Use `isUps` to identify a polar
            reference. `toPointCoordinates()` chooses the inverse from the band letter.
            If you know the grid in advance, use `toUtmCoordinate()` or `toUpsCoordinate()`.
        """
    }
    section("Parse a UTM reference") {
        +"""
            Take the rounded grid reference for Brandenburg Gate from the first example.
            `parseUTM` returns `null` if the text does not match the pattern.
            It does not validate the zone, band or offsets.
        """
        output(example {
            val utm = "33 U 389918 5819699".parseUTM()
            val point = requireNotNull(utm).toPointCoordinates()
            println(point.map { GeoGeometry.roundToDecimals(it, 6) })
        })
        +"Rounding to whole meters shifts the decoded position slightly from the original `[13.37770, 52.51627]`."
    }
    section("Format and parse MGRS or USNG") {
        +"""
            MGRS (Military Grid Reference System) identifies a grid square and a position
            within it. `mgrs()` produces the compact form and `usng()` produces the
            spaced US National Grid form. In both formats, use `MgrsPrecision` to choose
            a resolution from 10 km to 1 m. Coarser references identify larger cells.
            Decoding a reference gives the southwest corner of its cell.
            [FGDC U.S. National Grid standard](https://www.fgdc.gov/standards/projects/usng/fgdc_std_011_2001_usng.pdf/view)
        """
        val references = example {
            val gate = latLon(52.51627, 13.37770)
            val grid = gate.toMgrs()
            val precision = MgrsPrecision.ONE_KM
            val spaced = grid.usng(precision)
            val decoded = requireNotNull(spaced.parseMgrs())

            println(grid.mgrs(precision))
            println(spaced)
            println(decoded.toPointCoordinate().map { GeoGeometry.roundToDecimals(it, 6) })
            Triple(gate, decoded.toUtm(), precision.meters)
        }
        output(references)
        val (original, corner, size) = requireNotNull(references.result.getOrThrow())
        val west = corner.easting
        val south = corner.northing
        fun vertex(east: Double, north: Double) =
            corner.copy(easting = east, northing = north).toPointCoordinates()
        val cell = polygon(
            vertex(west, south), vertex(west + size, south),
            vertex(west + size, south + size), vertex(west, south + size),
        ).polygonGeometry()
        check(cell.contains(original))
        +"""
            The shaded square is the 1 km cell identified by both references.
            Brandenburg Gate is near its right edge. Every point in the square
            decodes to the same southwest corner, shown by the lower left pin.
            Try `MgrsPrecision.TEN_M` to narrow the square to 10 meters on each side.
        """
        mapLink(
            "Open Brandenburg Gate and its grid square",
            FeatureCollection(
                listOf(
                    cell.mapShape("1 km grid square", resultColor, opacity = 0.12),
                    original.geometry().mapPoint("Brandenburg Gate", inputColor),
                    corner.toPointCoordinates().geometry().mapPoint("Decoded southwest corner", resultColor),
                ),
            ),
        )
        +"""
            When starting from longitude and latitude, call `toMgrs()` directly.
            `toUtmCoordinate()` rounds to centimeters, which can move a point just
            short of a grid line into the next cell. Within the UTM latitude range,
            +180° and −180° both use zone 01. The formatter pads zones 1 through 9
            with a leading zero. The parser accepts either spelling.
        """
        +"""
            The Arctic Ocean point from the second map uses UPS. Its MGRS reference
            starts with the polar band Z, followed by the two square letters.
            Polar references omit the numeric zone.
        """
        output(example {
            val arctic = latLon(84.5, 15.0)
            val reference = arctic.toMgrs().mgrs()
            val corner = requireNotNull(reference.parseMgrs()).toPointCoordinate()
            println(reference)
            val distanceCm = (arctic.distanceTo(corner) * 100).roundToInt()
            println("Distance to southwest corner: $distanceCm cm")
        })
        +"""
            `parseMgrs` searches text for the first matching reference. It accepts
            uppercase compact or spaced references with one to five digits per axis.
            It skips cells wholly outside the stated UTM zone and latitude band
            or UPS region. A cell that straddles the boundary is valid even if
            its southwest corner lies outside.

            For example, at the equator zone 31 starts about 166,021 meters east
            on the grid. The 10 km cell `31NAA60` spans eastings from 160,000 to
            170,000 meters, so part of it falls in zone 31. The adjacent cell
            `31NAA50` ends at 160,000 meters and the parser rejects it.
        """
    }
}
