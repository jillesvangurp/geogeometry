package com.jillesvangurp.geogeometry.manual

import com.jillesvangurp.geo.tiles.Tile
import com.jillesvangurp.geo.tiles.parentAtZoom
import com.jillesvangurp.geo.tiles.parentTiles
import com.jillesvangurp.geo.tiles.tiles
import com.jillesvangurp.geojson.*
import com.jillesvangurp.kotlin4example.Kotlin4Example

internal fun Kotlin4Example.tiles() {
    +"Use tile coordinates to request map imagery for a viewport, cache map data by tile, or group results at different zoom levels."
    +"These examples use `com.jillesvangurp.geo.tiles.*` and `com.jillesvangurp.geojson.*`."
    section("Find the tile containing a point") {
        +"""
            `Tile` uses the Web Mercator XYZ grid. At each zoom, x increases east
            and y increases south. Zoom 0 is the world and the maximum zoom is 22.
            `coordinateToTile` takes latitude and longitude separately and clamps
            latitude to about ±85.05113°. [Tile math and quadkeys](https://learn.microsoft.com/en-us/bingmaps/articles/bing-maps-tile-system/)
        """
        val tile = example {
            val gate = lonLat(13.3777, 52.51627)
            val tile = Tile.coordinateToTile(
                lat = gate.latitude, lon = gate.longitude, zoom = 13,
            )
            println(tile.path)
            listOf(tile.bbox.toGeometry(), gate.geometry()).asFeatureCollection()
        }
        output(tile)
        mapLink("Open the tile bounds and point", requireNotNull(tile.result.getOrThrow()))
        +"The path is in `zoom/x/y` order and can be parsed with `Tile.fromPath`. At longitude 180°, tile lookup wraps the x coordinate to the western edge. At zoom 0, construct the world extent from the latitude limits because `Tile.bbox` currently reverses the south and north values at that zoom."
    }
    section("Navigate the tile hierarchy") {
        +"""
            Use `parentAtZoom` for one ancestor, `parentTiles` for all ancestors,
            and properties such as `east` or `northWest` for neighbors. Neighbors wrap
            east and west, and stop at the most northerly or southerly row. Quadkey
            strings encode the path from the world tile and share a prefix with their
            ancestors. Store the zoom with a numeric quadkey to preserve leading zeroes.
        """
        output(example {
            val tile = Tile.fromPath("4/8/5")
            val key = tile.toQuadKey()
            val parent = tile.parentAtZoom(3)
            println(key)
            println(parent.path)
            println(tile.parentTiles().map { it.path })
            println(tile.east.path)
            println(Tile.fromQuadKey(key) == tile)
            println(Tile.fromQuadKeyLong(tile.toQuadKeyLong(), tile.zoom) == tile)
        })
    }
    section("Find the tiles for a viewport") {
        +"""
            `BoundingBox.tiles(zoom)` enumerates tiles for an ordinary bounding box.
            Tile counts can grow quickly with zoom. Split boxes that cross the antimeridian
            and take the union of each piece's tiles. For a piece ending at +180°, use a
            longitude just below +180° to avoid wrapping to x = 0.
        """
        val tiles = example {
            val viewport = bbox(13.35, 52.51, 13.37, 52.53)
            val tiles = viewport.tiles(zoom = 13).sortedBy { it.path }
            println(tiles.map { it.path })
            tiles.map { it.bbox.toGeometry() }.asFeatureCollection()
        }
        output(tiles)
        mapLink("Open the viewport tiles", requireNotNull(tiles.result.getOrThrow()))
    }
}
