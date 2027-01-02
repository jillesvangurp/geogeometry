package com.jillesvangurp.geo

import com.jillesvangurp.geojson.PointCoordinates
import com.jillesvangurp.geojson.latitude
import com.jillesvangurp.geojson.longitude
import kotlin.math.hypot

/*
 * This mgrs code is the result of me doing a bit of dead code archeology on various
 * Java code repositories that appear abandoned.
 *
 * All of them had issues, and Java is just hard to read for this stuff (verbose, many levels of indirection, etc.).
 *
 * Some of the code bases I looked at:
 *
 * @see https://github.com/andreynovikov/Geo-Coordinate-Conversion-Java/blob/master/src/main/java/gov/nasa/worldwind/geom/coords/MGRSCoordConverter.java
 * @see https://github.com/ngageoint/mgrs-java/blob/master/src/main/java/mil/nga/mgrs/MGRS.java
 * @see https://github.com/OpenSextant/opensextant/blob/master/Xponents/XCoord/src/main/java/org/mitre/xcoord/MGRSFilter.java
 */

/**
 * MGRS precision for the easting and northing.
 * [MgrsCoordinate] stores everything in meter precision but can format with any of these precisions.
 */
enum class MgrsPrecision(val meters: Int, val digits: Int) {
    TEN_KM(10000,1),
    ONE_KM(1000,2),
    HUNDRED_M(100,3),
    TEN_M(10, 4),
    ONE_M(1, 5)
}

/**
 * Represent an MGRS coordinate.
 *
 * [longitudeZone] same as in [UtmCoordinate]
 * [latitudeZoneLetter] same as in [UtmCoordinate]
 * [firstLetter] Column of the 100 km square.
 * [secondLetter] Row of the 100 km square.
 * [easting] Easting in meters inside the square.
 * [northing] Northing in meters inside the square.
 */
data class MgrsCoordinate(
    val longitudeZone: Int,
    val latitudeZoneLetter: Char,
    val firstLetter: Char, // aka col
    val secondLetter: Char, //aka row
    val easting: Int,
    val northing: Int
) {
    override fun toString(): String = usng()

    /** Spaced grid reference. */
    fun usng(precision: MgrsPrecision = MgrsPrecision.ONE_M): String = format(precision, " ")

    /** Compact grid reference. UPS uses a band letter without a numeric zone. */
    fun mgrs(precision: MgrsPrecision = MgrsPrecision.ONE_M): String = format(precision, "")

    private fun format(precision: MgrsPrecision, separator: String): String {
        val zone = if (latitudeZoneLetter in UPS_BANDS) "" else longitudeZone.toString().padStart(2, '0')
        fun digits(meters: Int) = (meters / precision.meters).toString().padStart(precision.digits, '0')
        return "$zone$latitudeZoneLetter$separator$firstLetter$secondLetter$separator" +
            digits(easting) + separator + digits(northing)
    }
}

private const val HUNDRED_KM = 100_000

// UTM square letters repeat every three zones eastward and every 2,000 km northward.
private val utmColumns = listOf("ABCDEFGH", "JKLMNPQR", "STUVWXYZ")
private fun utmRows(zone: Int) = if (zone % 2 == 0) "FGHJKLMNPQRSTUVABCDE" else "ABCDEFGHJKLMNPQRSTUV"

// Inclusive 100 km row ranges by latitude band. Neighboring bands can share a row.
private val bandRows = mapOf(
    'C' to 11..20, 'D' to 20..29, 'E' to 28..37, 'F' to 37..46,
    'G' to 46..55, 'H' to 55..64, 'J' to 64..73, 'K' to 73..82,
    'L' to 82..91, 'M' to 91..99, 'N' to 0..8, 'P' to 8..17,
    'Q' to 17..26, 'R' to 26..35, 'S' to 35..44, 'T' to 44..53,
    'U' to 53..62, 'V' to 62..71, 'W' to 70..79, 'X' to 79..93,
)

private fun validZone(zone: Int, band: Char) =
    zone in 1..60 && !(band == 'X' && (zone == 32 || zone == 34 || zone == 36))

data class UpsConstant(
    val latitudeZoneLetter: Char,
    val chars: List<Char>,
    val falseEasting: Int,
    val falseNorthing: Int
)

// UPS squares use separate letter sequences on each side of the polar grid axis.
// Origins are in 100 km units. See NGA.STND.0037, Universal Grids and Grid Reference Systems.
private data class PolarGrid(val columns: String, val rows: String, val west: Int, val south: Int) {
    // UtmCoordinate uses 30/31 internally for the west/east halves of each UPS grid.
    val zone get() = if (west < 20) 30 else 31
}

private const val SOUTH_ROWS = "ABCDEFGHJKLMNPQRSTUVWXYZ"
private const val NORTH_ROWS = "ABCDEFGHJKLMNP"
private val polarGrids = mapOf(
    'A' to PolarGrid("JKLPQRSTUXYZ", SOUTH_ROWS, 8, 8),
    'B' to PolarGrid("ABCFGHJKLPQR", SOUTH_ROWS, 20, 8),
    'Y' to PolarGrid("RSTUXYZ", NORTH_ROWS, 13, 13),
    'Z' to PolarGrid("ABCFGHJ", NORTH_ROWS, 20, 13),
)

/** Truncate to the southwest corner of the containing one-meter square. */
fun UtmCoordinate.toMgrs(): MgrsCoordinate {
    if (isUps) return convertUPSToMGRS()
    require(validZone(longitudeZone, latitudeZoneLetter) && isUtm) { "Invalid UTM grid designation" }
    require(easting >= HUNDRED_KM && easting < 9 * HUNDRED_KM && northing in 0.0..10000000.0)
    val east = easting.toInt()
    // Centimeter rounding just south of the equator can give exactly 10,000,000 m.
    val north = if (latitudeZoneLetter == 'M') northing.toInt().coerceAtMost(9999999) else northing.toInt()
    val row = north / HUNDRED_KM
    require(row in bandRows.getValue(latitudeZoneLetter)) { "Northing outside latitude band" }
    return MgrsCoordinate(
        longitudeZone, latitudeZoneLetter,
        utmColumns[(longitudeZone - 1) % 3][east / HUNDRED_KM - 1],
        utmRows(longitudeZone)[row % 20],
        east % HUNDRED_KM, north % HUNDRED_KM,
    )
}

fun UtmCoordinate.convertUPSToMGRS(): MgrsCoordinate {
    val grid = requireNotNull(polarGrids[latitudeZoneLetter]) { "Expected a UPS band" }
    require(easting.isFinite() && northing.isFinite())
    val east = easting.toInt()
    val north = northing.toInt()
    val col = east / HUNDRED_KM - grid.west
    val row = north / HUNDRED_KM - grid.south
    require(col in grid.columns.indices && row in grid.rows.indices) { "Outside UPS grid" }
    return MgrsCoordinate(
        grid.zone, latitudeZoneLetter, grid.columns[col], grid.rows[row],
        east % HUNDRED_KM, north % HUNDRED_KM,
    )
}

private fun MgrsCoordinate.decode(): UtmCoordinate? {
    if (easting !in 0 until HUNDRED_KM || northing !in 0 until HUNDRED_KM) return null
    val polar = polarGrids[latitudeZoneLetter]
    val column: Int
    val row: Int
    if (polar != null) {
        val x = polar.columns.indexOf(firstLetter)
        val y = polar.rows.indexOf(secondLetter)
        if (x < 0 || y < 0) return null
        column = polar.west + x
        row = polar.south + y
    } else {
        val range = bandRows[latitudeZoneLetter] ?: return null
        if (!validZone(longitudeZone, latitudeZoneLetter)) return null
        column = utmColumns[(longitudeZone - 1) % 3].indexOf(firstLetter) + 1
        val index = utmRows(longitudeZone).indexOf(secondLetter)
        if (column == 0 || index < 0) return null
        // Select the occurrence of this row in the requested latitude band.
        row = range.first + (index + 20 - range.first % 20) % 20
        if (row > range.last) return null
    }
    return UtmCoordinate(
        polar?.zone ?: longitudeZone, latitudeZoneLetter,
        (column * HUNDRED_KM + easting).toDouble(), (row * HUNDRED_KM + northing).toDouble(),
    )
}

/** Return the UTM or UPS grid position at the southwest corner of this square. */
fun MgrsCoordinate.toUtm(): UtmCoordinate = requireNotNull(decode()) { "Invalid MGRS coordinate" }

/** Convert directly so centimeter rounding cannot move the point into the next MGRS cell. */
fun PointCoordinates.toMgrs(): MgrsCoordinate = projectGrid(roundUtm = false).toMgrs()

fun MgrsCoordinate.toPointCoordinate() = toUtm().toPointCoordinates()

private const val WEST = 1
private const val EAST = 2
private const val SOUTH = 4
private const val NORTH = 8

// The decoded coordinate is the southwest corner. Only part of the cell needs to be in the grid.
private fun UtmCoordinate.overlapsGrid(size: Int): Boolean {
    val right = easting + size
    val top = northing + size
    if (isUps) {
        // The letter tables already constrain the half-plane. Test the nearest point to the pole.
        val dx = UPS_FALSE_EASTING.coerceIn(easting, right) - UPS_FALSE_EASTING
        val dy = UPS_FALSE_NORTHING.coerceIn(northing, top) - UPS_FALSE_NORTHING
        return hypot(dx, dy) < if (isNorth) northUpsLimit else southUpsLimit
    }

    val south = -80.0 + UTM_BANDS.indexOf(latitudeZoneLetter) * 8
    val north = if (latitudeZoneLetter == 'X') 84.0 else south + 8

    // Classify longitude using the requested band even when the point is across a band
    // boundary. This keeps Norway and Svalbard consistent with forward zone selection.
    fun outside(x: Double, y: Double): Int {
        val point = copy(easting = x, northing = y).utmToPointCoordinates()
        val lon = when {
            longitudeZone == 1 && point.longitude > 0 -> point.longitude - 360
            longitudeZone == 60 && point.longitude < 0 -> point.longitude + 360
            else -> point.longitude
        }
        val zone = utmZone(lon, latitudeZoneLetter)
        val horizontal = when {
            zone < longitudeZone -> WEST
            zone > longitudeZone -> EAST
            else -> 0
        }
        val vertical = when {
            point.latitude < south -> SOUTH
            point.latitude >= north -> NORTH
            else -> 0
        }
        return horizontal or vertical
    }

    val sw = outside(easting, northing)
    if (sw == 0) return true
    val se = outside(right, northing)
    val ne = outside(right, top)
    val nw = outside(easting, top)
    if (se == 0 || ne == 0 || nw == 0) return true

    // A zone corner can clip an edge without containing any cell corner. Within a
    // cell, latitude and longitude are monotone along each edge: the equator and
    // central meridian are grid lines. Discard halves wholly outside the same limit.
    fun crosses(a: Double, b: Double, start: Int, end: Int, side: (Double) -> Int): Boolean {
        if (start and end != 0) return false
        val mid = (a + b) / 2
        if (mid == a || mid == b) return false
        val code = side(mid)
        return code == 0 || crosses(a, mid, start, code, side) || crosses(mid, b, code, end, side)
    }
    return crosses(easting, right, sw, se) { outside(it, northing) } ||
        crosses(easting, right, nw, ne) { outside(it, top) } ||
        crosses(northing, top, sw, nw) { outside(easting, it) } ||
        crosses(northing, top, se, ne) { outside(right, it) }
}

private val mgrsRegex = Regex(
    """\b(?:([0-9]{1,2})\s*([A-Z])|([ABYZ]))\s*([A-Z])\s*([A-Z])\s*([0-9]+)(?:\s+([0-9]+))?\b"""
)

/**
 * Find the first compact or spaced MGRS reference in text. Accept one to five digits
 * per axis. The square at that precision must overlap its stated UTM zone and band or UPS region.
 */
fun String.parseMgrs(): MgrsCoordinate? {
    for (match in mgrsRegex.findAll(this)) {
        val (zoneText, utmBand, upsBand, col, row, digits, second) = match.destructured
        if (zoneText.isNotEmpty() && utmBand[0] !in UTM_BANDS) continue
        val band = utmBand.firstOrNull() ?: upsBand[0]
        val zone = polarGrids[band]?.zone ?: zoneText.toInt()
        val east: String
        val north: String
        if (second.isEmpty()) {
            if (digits.length !in 2..10 || digits.length % 2 != 0) continue
            east = digits.take(digits.length / 2)
            north = digits.drop(east.length)
        } else {
            if (digits.length != second.length || digits.length > 5) continue
            east = digits
            north = second
        }
        val scale = MgrsPrecision.entries[east.length - 1].meters
        val grid = MgrsCoordinate(zone, band, col[0], row[0], east.toInt() * scale, north.toInt() * scale)
        val corner = grid.decode() ?: continue
        if (corner.overlapsGrid(scale)) return grid
    }
    return null
}
