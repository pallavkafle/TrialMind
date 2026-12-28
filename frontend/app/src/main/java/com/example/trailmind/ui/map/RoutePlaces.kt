package com.example.trailmind.ui.map

// A named point used by the route legs (replaces the old RoutePoint class)
data class MapPlace(
    val name: String,
    val lat: Double,
    val lon: Double,
    val type: String,
    val altitudeM: Int
)

// Start points for the wizard's cities.
// Coordinates were checked by one team member on Google Maps (not satellite-verified).
object CityPoints {
    val all = listOf(
        MapPlace("Kathmandu (city centre)", 27.7013392, 85.3135398, "City", 1400),
        MapPlace("Pokhara (Lakeside)", 28.2059061, 83.9605682, "City", 822),
        MapPlace("Chitwan (Bharatpur)", 27.6705399, 84.4384245, "City", 200),
        MapPlace("Itahari", 26.6629071, 87.2744626, "City", 100),
        MapPlace("Surkhet (Birendranagar)", 28.5951529, 81.6095701, "City", 720),
        MapPlace("Nepalgunj", 28.0537862, 81.6158736, "City", 150),
        MapPlace("Lumbini (museum area)", 27.4914229, 83.2734151, "City", 150)
    )

    // Wizard city name -> start point. Lumbini has no city point yet, so it returns null
    // and the map then begins at the first stop.
    private val byWizardCity = mapOf(
        "Kathmandu" to "Kathmandu (city centre)",
        "Pokhara" to "Pokhara (Lakeside)",
        "Chitwan" to "Chitwan (Bharatpur)",
        "Lumbini" to "Lumbini (museum area)",
        "Itahari" to "Itahari",
        "Surkhet" to "Surkhet (Birendranagar)",
        "Nepalgunj" to "Nepalgunj"
    )

    fun forStartingCity(city: String): MapPlace? =
        byWizardCity[city]?.let { n -> all.firstOrNull { it.name == n } }
}