package com.jillesvangurp.geogeometry.manual

import com.jillesvangurp.geo.*
import com.jillesvangurp.geojson.*
import com.jillesvangurp.kotlin4example.Kotlin4Example
import kotlin.math.roundToInt

internal fun Kotlin4Example.coordinateGrids() {
    +"Convert field reports and survey data into longitude and latitude for a map, or turn a map position into a grid reference you can share."
    +"These examples use `com.jillesvangurp.geo.*`, `com.jillesvangurp.geojson.*`, and `kotlin.math.roundToInt`."
    section("Convert between WGS 84 and UTM or UPS") {
        +"""
            UTM (Universal Transverse Mercator) divides the globe into longitude zones.
            UPS (Universal Polar Stereographic) covers the polar regions. Both express
            positions in meters as an easting and a northing. Retain the zone and band
            along with the numbers, since different grid zones can reuse the same values.
            [GeographicLib UTM and UPS reference](https://geographiclib.sourceforge.io/C++/doc/classGeographicLib_1_1UTMUPS.html)
        """
        val grids = example {
            val gate = latLon(52.51627, 13.37770)
            val utm = gate.toUtmOrUps()

            println("UTM: ${utm.longitudeZone}${utm.latitudeZoneLetter}")
            println("${utm.easting.roundToInt()} m E, ${utm.northing.roundToInt()} m N")
            utm.toPointCoordinates().geometry()
        }
        output(grids)
        mapLink("Open the point converted back from UTM", requireNotNull(grids.result.getOrThrow()))
        +"""
            `toUtmOrUps()` uses UTM from 80° south through 84° north, and UPS beyond
            those limits. `UtmCoordinate` represents either grid, and
            `toPointCoordinates()` chooses the inverse using the band letter.
            If you already know the grid, use `toUtmCoordinate()` or `toUpsCoordinate()`.
        """
        val polar = example {
            val arctic = latLon(84.5, 15.0)
            val ups = arctic.toUtmOrUps()
            println(ups.isUps)
            ups.toPointCoordinates().geometry()
        }
        output(polar)
        mapLink("Open the point converted back from UPS", requireNotNull(polar.result.getOrThrow()))
        +"The sample stays within the latitude range of Web Mercator. Use a polar map projection for positions closer to the poles."
    }
    section("Parse a UTM reference") {
        +"Pass a zone and band followed by the easting and northing to `parseUTM`. It returns `null` if the text does not match the pattern. It does not check whether the matched zone, band, and offsets describe a valid position."
        val reference = example {
            val utm = "33 U 389918.0 5819699.0".parseUTM()
            requireNotNull(utm).toPointCoordinates().geometry()
        }
        mapLink("Open the parsed UTM position", requireNotNull(reference.result.getOrThrow()))
    }
    section("Format and parse MGRS or USNG") {
        +"""
            MGRS (Military Grid Reference System) identifies a grid square and a position
            within it. `mgrs()` produces the compact form and `usng()` produces the
            spaced US National Grid form. In both formats, use `MgrsPrecision` to choose
            a resolution from 10 km to 1 m. Coarser references identify larger cells.
            When parsed and converted back, the result represents the southwest corner
            of the cell rather than the original position.
            [FGDC U.S. National Grid standard](https://www.fgdc.gov/standards/projects/usng/fgdc_std_011_2001_usng.pdf/view)
        """
        val references = example {
            val gate = latLon(52.51627, 13.37770)
            val grid = gate.toMgrs()
            val compact = grid.mgrs(MgrsPrecision.TEN_M)
            val spaced = grid.usng(MgrsPrecision.TEN_M)
            val restored = requireNotNull(spaced.parseMgrs()).toPointCoordinate()

            println(compact)
            println(spaced)
            listOf(gate, restored).toFeatureCollection()
        }
        output(references)
        mapLink("Open the original and decoded grid positions", requireNotNull(references.result.getOrThrow()))
        +"The MGRS and USNG round trips shown here are for UTM latitudes. For polar coordinates, use the UPS conversion directly. `parseMgrs` searches for a matching reference inside the input string, so use additional validation if you require an exact input format."
    }
}
