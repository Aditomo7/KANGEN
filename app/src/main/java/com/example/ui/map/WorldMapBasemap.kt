package com.example.ui.map

import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Path
import androidx.compose.ui.graphics.PathEffect
import androidx.compose.ui.graphics.StrokeCap
import androidx.compose.ui.graphics.StrokeJoin
import androidx.compose.ui.graphics.drawscope.DrawScope
import androidx.compose.ui.graphics.drawscope.Stroke
import com.example.domain.GeoPoint

/**
 * Handcrafted real-coordinate vector geographic basemap (ocean, coastlines of Indonesia,
 * Southeast Asia, and major world landmasses + real city markers) with full Light & Dark palettes.
 *
 * Guarantees an immediate, vibrant, unmistakably recognizable geographic map on Frame 0
 * and seamlessly sits underneath live Carto / OpenStreetMap / ArcGIS street & satellite tiles.
 */
object WorldMapBasemap {

    // Sunlit Day Atlas Palette
    val OceanColor = Color(0xFFCDEAF8)
    val OceanShallowColor = Color(0xFFDEF2FC)
    val LandFillColor = Color(0xFFF6F2E4)
    val CoastStrokeColor = Color(0xFF8EC2DE)
    val GridLineColor = Color(0xFFAED7EC).copy(alpha = 0.55f)
    val EquatorColor = Color(0xFFFF7A45).copy(alpha = 0.45f)
    val CorridorColor = Color(0xFFE9C99E)

    // Warm Midnight Dark Atlas Palette (Zero purple — deep marine teal + warm charcoal espresso land)
    val NightOceanColor = Color(0xFF13222B)
    val NightOceanShallowColor = Color(0xFF1A313E)
    val NightLandFillColor = Color(0xFF26231F)
    val NightCoastStrokeColor = Color(0xFF3E6A80)
    val NightGridLineColor = Color(0xFF2A4554).copy(alpha = 0.50f)
    val NightEquatorColor = Color(0xFFFF9162).copy(alpha = 0.42f)
    val NightCorridorColor = Color(0xFF6B5641)

    fun oceanBackground(isDark: Boolean): Color = if (isDark) NightOceanColor else OceanColor

    data class MapCity(
        val name: String,
        val point: GeoPoint,
        val minZoom: Float,
        val isPrimary: Boolean = false
    )

    val cities: List<MapCity> = listOf(
        // Indonesia major cities
        MapCity("Jakarta", GeoPoint(-6.2088, 106.8456), minZoom = 3.0f, isPrimary = true),
        MapCity("Bandung", GeoPoint(-6.9175, 107.6191), minZoom = 5.2f),
        MapCity("Semarang", GeoPoint(-6.9667, 110.4167), minZoom = 5.6f),
        MapCity("Yogyakarta", GeoPoint(-7.7956, 110.3695), minZoom = 5.2f),
        MapCity("Surabaya", GeoPoint(-7.2575, 112.7521), minZoom = 4.2f, isPrimary = true),
        MapCity("Malang", GeoPoint(-7.9666, 112.6326), minZoom = 6.5f),
        MapCity("Denpasar", GeoPoint(-8.6705, 115.2126), minZoom = 4.8f, isPrimary = true),
        MapCity("Medan", GeoPoint(3.5952, 98.6722), minZoom = 4.2f, isPrimary = true),
        MapCity("Padang", GeoPoint(-0.9471, 100.4172), minZoom = 5.5f),
        MapCity("Palembang", GeoPoint(-2.9761, 104.7754), minZoom = 5.0f),
        MapCity("Lampung", GeoPoint(-5.4292, 105.2610), minZoom = 5.8f),
        MapCity("Pontianak", GeoPoint(-0.0263, 109.3425), minZoom = 4.8f),
        MapCity("Banjarmasin", GeoPoint(-3.3194, 114.5908), minZoom = 5.2f),
        MapCity("Balikpapan", GeoPoint(-1.2379, 116.8529), minZoom = 4.6f),
        MapCity("Makassar", GeoPoint(-5.1477, 119.4327), minZoom = 4.2f, isPrimary = true),
        MapCity("Manado", GeoPoint(1.4748, 124.8421), minZoom = 5.0f),
        MapCity("Ambon", GeoPoint(-3.6954, 128.1814), minZoom = 5.2f),
        MapCity("Jayapura", GeoPoint(-2.5916, 140.6690), minZoom = 4.5f, isPrimary = true),
        // Regional & global LDR hubs
        MapCity("Singapura", GeoPoint(1.3521, 103.8198), minZoom = 3.8f, isPrimary = true),
        MapCity("Kuala Lumpur", GeoPoint(3.1390, 101.6869), minZoom = 4.0f),
        MapCity("Bangkok", GeoPoint(13.7563, 100.5018), minZoom = 3.5f),
        MapCity("Manila", GeoPoint(14.5995, 120.9842), minZoom = 3.8f),
        MapCity("Tokyo", GeoPoint(35.6762, 139.6503), minZoom = 2.5f, isPrimary = true),
        MapCity("Seoul", GeoPoint(37.5665, 126.9780), minZoom = 3.0f),
        MapCity("Sydney", GeoPoint(-33.8688, 151.2093), minZoom = 2.5f, isPrimary = true),
        MapCity("Melbourne", GeoPoint(-37.8136, 144.9631), minZoom = 3.2f),
        MapCity("Perth", GeoPoint(-31.9505, 115.8605), minZoom = 3.2f),
        MapCity("London", GeoPoint(51.5072, -0.1276), minZoom = 2.5f, isPrimary = true),
        MapCity("Amsterdam", GeoPoint(52.3676, 4.9041), minZoom = 3.2f),
        MapCity("New York", GeoPoint(40.7128, -74.0060), minZoom = 2.5f, isPrimary = true)
    )

    private val polygons: List<List<GeoPoint>> = listOf(
        // Sumatra
        listOf(
            GeoPoint(5.55, 95.32), GeoPoint(5.20, 97.45), GeoPoint(3.60, 98.95),
            GeoPoint(2.10, 100.70), GeoPoint(1.20, 102.30), GeoPoint(-0.40, 103.65),
            GeoPoint(-1.40, 104.50), GeoPoint(-2.80, 105.60), GeoPoint(-4.50, 105.90),
            GeoPoint(-5.90, 105.75), GeoPoint(-5.85, 104.60), GeoPoint(-4.35, 102.75),
            GeoPoint(-2.60, 101.10), GeoPoint(-0.90, 100.30), GeoPoint(1.50, 98.75),
            GeoPoint(3.70, 96.60), GeoPoint(5.10, 95.25)
        ),
        // Java
        listOf(
            GeoPoint(-6.05, 105.85), GeoPoint(-5.98, 106.85), GeoPoint(-6.20, 107.80),
            GeoPoint(-6.75, 108.60), GeoPoint(-6.85, 110.45), GeoPoint(-6.60, 111.50),
            GeoPoint(-7.10, 112.70), GeoPoint(-7.70, 114.40), GeoPoint(-8.45, 114.35),
            GeoPoint(-8.40, 113.10), GeoPoint(-8.20, 111.10), GeoPoint(-7.95, 110.00),
            GeoPoint(-7.70, 108.50), GeoPoint(-7.35, 106.50), GeoPoint(-6.80, 105.35)
        ),
        // Madura
        listOf(
            GeoPoint(-6.90, 112.75), GeoPoint(-6.90, 114.05), GeoPoint(-7.22, 114.00),
            GeoPoint(-7.18, 112.80)
        ),
        // Bali
        listOf(
            GeoPoint(-8.12, 114.45), GeoPoint(-8.10, 115.30), GeoPoint(-8.45, 115.70),
            GeoPoint(-8.82, 115.20), GeoPoint(-8.42, 114.60)
        ),
        // Lombok & Sumbawa
        listOf(
            GeoPoint(-8.25, 116.05), GeoPoint(-8.35, 116.65), GeoPoint(-8.85, 116.50),
            GeoPoint(-8.80, 116.00)
        ),
        listOf(
            GeoPoint(-8.35, 116.80), GeoPoint(-8.25, 118.95), GeoPoint(-8.90, 119.05),
            GeoPoint(-9.05, 116.85)
        ),
        // Flores & Timor
        listOf(
            GeoPoint(-8.45, 119.85), GeoPoint(-8.20, 122.95), GeoPoint(-8.65, 122.90),
            GeoPoint(-8.85, 119.90)
        ),
        listOf(
            GeoPoint(-10.25, 123.50), GeoPoint(-8.45, 127.20), GeoPoint(-8.95, 127.15),
            GeoPoint(-10.35, 124.20)
        ),
        // Kalimantan / Borneo
        listOf(
            GeoPoint(1.50, 109.10), GeoPoint(3.10, 112.80), GeoPoint(6.85, 116.85),
            GeoPoint(5.20, 119.15), GeoPoint(2.20, 118.40), GeoPoint(0.95, 118.95),
            GeoPoint(-1.30, 116.95), GeoPoint(-3.85, 116.15), GeoPoint(-3.95, 114.65),
            GeoPoint(-3.20, 111.75), GeoPoint(-2.85, 110.10), GeoPoint(-0.10, 109.15)
        ),
        // Sulawesi (iconic K-shape)
        listOf(
            GeoPoint(1.70, 125.15), GeoPoint(1.05, 124.45), GeoPoint(0.45, 121.00),
            GeoPoint(-0.70, 119.85), GeoPoint(-1.05, 122.90), GeoPoint(-1.55, 122.50),
            GeoPoint(-2.25, 121.55), GeoPoint(-4.45, 122.90), GeoPoint(-4.95, 122.15),
            GeoPoint(-3.00, 121.00), GeoPoint(-5.60, 120.30), GeoPoint(-5.55, 119.35),
            GeoPoint(-3.55, 118.85), GeoPoint(-1.20, 119.35), GeoPoint(0.95, 120.75),
            GeoPoint(1.30, 123.40)
        ),
        // Halmahera
        listOf(
            GeoPoint(2.15, 127.95), GeoPoint(1.30, 128.65), GeoPoint(0.25, 128.90),
            GeoPoint(-0.80, 128.20), GeoPoint(0.70, 127.45)
        ),
        // Seram
        listOf(
            GeoPoint(-2.85, 128.05), GeoPoint(-3.05, 130.75), GeoPoint(-3.65, 130.70),
            GeoPoint(-3.45, 128.10)
        ),
        // Papua & New Guinea
        listOf(
            GeoPoint(-0.45, 130.85), GeoPoint(-1.10, 134.10), GeoPoint(-2.45, 134.50),
            GeoPoint(-1.95, 137.80), GeoPoint(-2.65, 141.00), GeoPoint(-5.10, 145.90),
            GeoPoint(-10.20, 150.55), GeoPoint(-9.40, 147.00), GeoPoint(-8.80, 141.00),
            GeoPoint(-8.20, 138.90), GeoPoint(-5.30, 137.65), GeoPoint(-4.10, 134.30),
            GeoPoint(-2.40, 132.10), GeoPoint(-1.25, 130.90)
        ),
        // Malay Peninsula & Indochina
        listOf(
            GeoPoint(1.25, 103.85), GeoPoint(2.70, 101.40), GeoPoint(6.40, 100.15),
            GeoPoint(10.00, 98.50), GeoPoint(16.20, 97.60), GeoPoint(21.50, 92.20),
            GeoPoint(22.50, 107.80), GeoPoint(16.00, 108.30), GeoPoint(10.50, 109.20),
            GeoPoint(8.60, 104.80), GeoPoint(13.40, 100.50), GeoPoint(6.20, 102.25),
            GeoPoint(2.50, 103.90)
        ),
        // Philippines (Luzon + Mindanao)
        listOf(
            GeoPoint(18.50, 120.70), GeoPoint(18.20, 122.30), GeoPoint(13.20, 124.15),
            GeoPoint(12.60, 123.70), GeoPoint(14.50, 120.20)
        ),
        listOf(
            GeoPoint(9.75, 125.55), GeoPoint(6.20, 126.25), GeoPoint(5.60, 125.30),
            GeoPoint(7.10, 122.05), GeoPoint(8.60, 123.35)
        ),
        // Australia
        listOf(
            GeoPoint(-12.40, 130.85), GeoPoint(-11.00, 142.50), GeoPoint(-19.20, 146.80),
            GeoPoint(-27.50, 153.40), GeoPoint(-37.50, 150.00), GeoPoint(-38.60, 143.50),
            GeoPoint(-34.90, 135.60), GeoPoint(-31.70, 128.50), GeoPoint(-35.00, 117.90),
            GeoPoint(-32.00, 115.70), GeoPoint(-21.80, 114.10), GeoPoint(-16.40, 122.90)
        ),
        // East Asia
        listOf(
            GeoPoint(22.50, 108.00), GeoPoint(23.10, 116.50), GeoPoint(31.20, 121.80),
            GeoPoint(39.00, 118.00), GeoPoint(39.90, 124.30), GeoPoint(35.10, 129.10),
            GeoPoint(43.00, 131.50), GeoPoint(52.00, 126.00), GeoPoint(45.00, 90.00),
            GeoPoint(28.00, 88.00), GeoPoint(22.00, 98.00)
        ),
        // Japan
        listOf(
            GeoPoint(31.20, 130.50), GeoPoint(34.00, 135.50), GeoPoint(35.60, 140.80),
            GeoPoint(41.20, 141.40), GeoPoint(40.50, 139.90), GeoPoint(35.50, 135.00),
            GeoPoint(33.20, 129.80)
        ),
        // India & South Asia
        listOf(
            GeoPoint(23.50, 68.50), GeoPoint(28.00, 77.00), GeoPoint(22.00, 88.50),
            GeoPoint(16.00, 81.20), GeoPoint(8.10, 77.50), GeoPoint(15.50, 73.80)
        ),
        // Europe
        listOf(
            GeoPoint(36.00, -5.50), GeoPoint(43.50, -9.20), GeoPoint(48.80, -4.50),
            GeoPoint(51.20, 2.00), GeoPoint(57.50, 8.50), GeoPoint(70.00, 20.00),
            GeoPoint(68.00, 40.00), GeoPoint(46.00, 39.00), GeoPoint(41.00, 29.00),
            GeoPoint(38.00, 23.50), GeoPoint(45.50, 13.50), GeoPoint(43.50, 5.00)
        ),
        // UK
        listOf(
            GeoPoint(50.10, -5.50), GeoPoint(51.50, 1.50), GeoPoint(58.60, -3.00),
            GeoPoint(55.00, -5.00)
        ),
        // Africa
        listOf(
            GeoPoint(35.80, -5.80), GeoPoint(37.00, 10.50), GeoPoint(31.20, 32.30),
            GeoPoint(11.80, 51.20), GeoPoint(-10.50, 40.50), GeoPoint(-34.80, 20.00),
            GeoPoint(-18.00, 11.80), GeoPoint(4.50, 9.50), GeoPoint(5.00, -8.00),
            GeoPoint(14.70, -17.40), GeoPoint(28.00, -13.00)
        ),
        // North America
        listOf(
            GeoPoint(15.00, -92.00), GeoPoint(32.50, -117.10), GeoPoint(49.00, -125.00),
            GeoPoint(61.00, -150.00), GeoPoint(70.00, -140.00), GeoPoint(60.00, -64.00),
            GeoPoint(45.00, -60.00), GeoPoint(25.80, -80.20), GeoPoint(29.00, -95.00),
            GeoPoint(21.00, -87.00)
        ),
        // South America
        listOf(
            GeoPoint(10.50, -75.50), GeoPoint(5.00, -52.00), GeoPoint(-5.80, -35.20),
            GeoPoint(-23.00, -43.20), GeoPoint(-35.00, -57.00), GeoPoint(-54.80, -68.00),
            GeoPoint(-33.50, -71.70), GeoPoint(-12.00, -77.10), GeoPoint(2.00, -79.50)
        )
    )

    private val corridorPairs: List<Pair<GeoPoint, GeoPoint>> = listOf(
        GeoPoint(-6.2088, 106.8456) to GeoPoint(-6.9175, 107.6191),
        GeoPoint(-6.2088, 106.8456) to GeoPoint(-6.9667, 110.4167),
        GeoPoint(-6.9175, 107.6191) to GeoPoint(-7.7956, 110.3695),
        GeoPoint(-6.9667, 110.4167) to GeoPoint(-7.2575, 112.7521),
        GeoPoint(-7.7956, 110.3695) to GeoPoint(-7.2575, 112.7521),
        GeoPoint(-7.2575, 112.7521) to GeoPoint(-8.6705, 115.2126),
        GeoPoint(-6.2088, 106.8456) to GeoPoint(-5.4292, 105.2610),
        GeoPoint(-5.4292, 105.2610) to GeoPoint(-2.9761, 104.7754),
        GeoPoint(1.3521, 103.8198) to GeoPoint(3.1390, 101.6869)
    )

    fun DrawScope.drawGeographicBasemap(
        zoom: Float,
        isDark: Boolean = false,
        project: (GeoPoint) -> Offset
    ) {
        val ocean = if (isDark) NightOceanColor else OceanColor
        val shallow = if (isDark) NightOceanShallowColor else OceanShallowColor
        val land = if (isDark) NightLandFillColor else LandFillColor
        val coast = if (isDark) NightCoastStrokeColor else CoastStrokeColor
        val grid = if (isDark) NightGridLineColor else GridLineColor
        val equator = if (isDark) NightEquatorColor else EquatorColor
        val corridor = if (isDark) NightCorridorColor else CorridorColor

        drawRect(color = ocean)

        val stepDeg = when {
            zoom < 4.5f -> 15.0
            zoom < 7.0f -> 5.0
            zoom < 10.0f -> 1.0
            else -> 0.25
        }
        var lat = -75.0
        while (lat <= 75.0) {
            val y = project(GeoPoint(lat, 0.0)).y
            if (y in -20f..(size.height + 20f)) {
                val isEquator = lat == 0.0
                drawLine(
                    color = if (isEquator) equator else grid,
                    start = Offset(0f, y),
                    end = Offset(size.width, y),
                    strokeWidth = if (isEquator) 2f else 1f,
                    pathEffect = if (isEquator) PathEffect.dashPathEffect(floatArrayOf(12f, 8f), 0f) else null
                )
            }
            lat += stepDeg
        }
        var lon = -180.0
        while (lon <= 180.0) {
            val x = project(GeoPoint(0.0, lon)).x
            if (x in -20f..(size.width + 20f)) {
                drawLine(
                    color = grid,
                    start = Offset(x, 0f),
                    end = Offset(x, size.height),
                    strokeWidth = 1f
                )
            }
            lon += stepDeg
        }

        polygons.forEach { ring ->
            if (ring.size < 3) return@forEach
            val path = Path()
            var anyOnScreen = false
            ring.forEachIndexed { idx, pt ->
                val p = project(pt)
                if (p.x in -size.width..(size.width * 2f) && p.y in -size.height..(size.height * 2f)) {
                    anyOnScreen = true
                }
                if (idx == 0) path.moveTo(p.x, p.y) else path.lineTo(p.x, p.y)
            }
            if (!anyOnScreen) return@forEach
            path.close()

            drawPath(
                path = path,
                color = shallow,
                style = Stroke(width = 14f, join = StrokeJoin.Round, cap = StrokeCap.Round)
            )
            drawPath(path = path, color = land)
            drawPath(
                path = path,
                color = coast,
                style = Stroke(width = 2.4f, join = StrokeJoin.Round, cap = StrokeCap.Round)
            )
        }

        if (zoom >= 4.8f) {
            corridorPairs.forEach { (a, b) ->
                val pa = project(a)
                val pb = project(b)
                if ((pa.x in -200f..(size.width + 200f) || pb.x in -200f..(size.width + 200f)) &&
                    (pa.y in -200f..(size.height + 200f) || pb.y in -200f..(size.height + 200f))
                ) {
                    drawLine(
                        color = corridor,
                        start = pa,
                        end = pb,
                        strokeWidth = 2.6f,
                        cap = StrokeCap.Round
                    )
                }
            }
        }
    }
}
