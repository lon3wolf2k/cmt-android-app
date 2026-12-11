package com.cmt.app.domain

/**
 * MapLibre style JSON for the Corfu .pmtiles file saved on the phone.
 *
 * Raster archives (png/jpg/webp) are shown as they are. Vector archives (mvt)
 * get a plain style without labels, so no font files are needed offline. It
 * covers the layer names of the two common free schemas: OpenMapTiles (e.g.
 * Planetiler output) and Protomaps basemaps. Layers missing from the file
 * simply draw nothing.
 */
object OfflineStyle {

    /** Map colours; [DARK] is used when the app is in dark theme. */
    data class Palette(
        val water: String, val earth: String, val landcover: String, val landuse: String, val park: String,
        val waterway: String, val building: String, val path: String, val road: String, val rasterBg: String,
    )

    val LIGHT = Palette("#B9D3E6", "#EEF1E6", "#D9E6CF", "#DCE8D2", "#CFE2C3", "#9CC0DC", "#D8D2C8", "#8A6A4A", "#FFFFFF", "#E4EBDD")
    val DARK = Palette("#1B2B38", "#1C2420", "#1F2D23", "#212C24", "#223226", "#2E4A60", "#2F3431", "#C9A27A", "#4A5550", "#1C2420")

    fun build(path: String, raster: Boolean, minZoom: Int, maxZoom: Int, palette: Palette = LIGHT): String {
        val url = "pmtiles://file://$path"
        return if (raster) rasterStyle(url, minZoom, maxZoom, palette) else vectorStyle(url, palette)
    }

    private fun rasterStyle(url: String, minZoom: Int, maxZoom: Int, p: Palette) = """
        {"version":8,"name":"CMT offline",
         "sources":{"offline":{"type":"raster","url":"$url","tileSize":256,"minzoom":$minZoom,"maxzoom":$maxZoom}},
         "layers":[
          {"id":"bg","type":"background","paint":{"background-color":"${p.rasterBg}"}},
          {"id":"offline","type":"raster","source":"offline"}
         ]}
    """.trimIndent()

    private fun fill(id: String, layer: String, color: String, filter: String? = null) =
        """{"id":"$id","type":"fill","source":"o","source-layer":"$layer",""" +
            (if (filter != null) """"filter":$filter,""" else "") +
            """"paint":{"fill-color":"$color"}}"""

    private fun line(id: String, layer: String, color: String, width: String, filter: String? = null) =
        """{"id":"$id","type":"line","source":"o","source-layer":"$layer",""" +
            (if (filter != null) """"filter":$filter,""" else "") +
            """"layout":{"line-cap":"round","line-join":"round"},"paint":{"line-color":"$color","line-width":$width}}"""

    private fun vectorStyle(url: String, p: Palette): String {
        val roadWidth = """["interpolate",["linear"],["zoom"],8,0.5,12,1.5,16,4]"""
        val trailWidth = """["interpolate",["linear"],["zoom"],12,0.8,16,2]"""
        val layers = listOf(
            """{"id":"bg","type":"background","paint":{"background-color":"${p.water}"}}""",
            // Protomaps: land is the "earth" layer; OpenMapTiles draws land as background.
            fill("pm-earth", "earth", p.earth),
            fill("omt-landcover", "landcover", p.landcover),
            fill("pm-landuse", "landuse", p.landuse),
            fill("omt-park", "park", p.park),
            fill("water", "water", p.water),
            line("omt-waterway", "waterway", p.waterway, "1"),
            fill("building", "building", p.building),
            fill("pm-buildings", "buildings", p.building),
            line("omt-paths", "transportation", p.path, trailWidth, """["in",["get","class"],["literal",["path","track"]]]"""),
            line("omt-roads", "transportation", p.road, roadWidth, """["!",["in",["get","class"],["literal",["path","track"]]]]"""),
            line("pm-paths", "roads", p.path, trailWidth, """["in",["get","kind"],["literal",["path","track"]]]"""),
            line("pm-roads", "roads", p.road, roadWidth, """["!",["in",["get","kind"],["literal",["path","track"]]]]"""),
        )
        return """{"version":8,"name":"CMT offline","sources":{"o":{"type":"vector","url":"$url"}},"layers":[${layers.joinToString(",")}]}"""
    }
}
