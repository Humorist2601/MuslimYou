package com.ay.muslimyou

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class City(val name: String, val lat: Double, val lng: Double, val country: String = "Pakistan")

object Cities {
    private fun c(country: String, vararg c: Triple<String, Double, Double>) = c.map { City(it.first, it.second, it.third, country) }
    private fun t(n: String, a: Double, b: Double) = Triple(n, a, b)

    private val pakistan = c("Pakistan",
        t("Abbottabad", 34.1688, 73.2215), t("Attock", 33.7667, 72.3609), t("Bahawalpur", 29.3956, 71.6836), t("Bannu", 32.9889, 70.6056),
        t("Chiniot", 31.7200, 72.9789), t("Chitral", 35.8518, 71.7864), t("Dera Ghazi Khan", 30.0561, 70.6403), t("Dera Ismail Khan", 31.8313, 70.9017),
        t("Faisalabad", 31.4504, 73.1350), t("Gilgit", 35.9208, 74.3080), t("Gujranwala", 32.1877, 74.1945), t("Gujrat", 32.5731, 74.0750),
        t("Gwadar", 25.1216, 62.3254), t("Haripur", 33.9942, 72.9344), t("Hyderabad", 25.3960, 68.3578), t("Islamabad", 33.6844, 73.0479),
        t("Jacobabad", 28.2769, 68.4514), t("Jhang", 31.2681, 72.3181), t("Jhelum", 32.9425, 73.7257), t("Karachi", 24.8607, 67.0011),
        t("Kasur", 31.1187, 74.4500), t("Kharian", 32.8167, 73.8667), t("Khuzdar", 27.8000, 66.6167), t("Kohat", 33.5869, 71.4414),
        t("Lahore", 31.5204, 74.3587), t("Larkana", 27.5589, 68.2120), t("Mansehra", 34.3333, 73.2000), t("Mardan", 34.1989, 72.0231),
        t("Mingora", 34.7717, 72.3600), t("Mirpur", 33.1478, 73.7517), t("Multan", 30.1575, 71.5249), t("Murree", 33.9070, 73.3943),
        t("Muzaffarabad", 34.3700, 73.4711), t("Nawabshah", 26.2483, 68.4097), t("Okara", 30.8081, 73.4458), t("Peshawar", 34.0151, 71.5249),
        t("Quetta", 30.1798, 66.9750), t("Rahim Yar Khan", 28.4202, 70.2952), t("Rawalpindi", 33.5651, 73.0169), t("Sahiwal", 30.6706, 73.1064),
        t("Sargodha", 32.0740, 72.6861), t("Sheikhupura", 31.7167, 73.9850), t("Sialkot", 32.4945, 74.5229), t("Skardu", 35.2971, 75.6333),
        t("Sukkur", 27.7052, 68.8574), t("Swabi", 34.1200, 72.4700), t("Taxila", 33.7463, 72.8397), t("Turbat", 26.0012, 63.0544),
        t("Wah Cantt", 33.7700, 72.7500), t("Zhob", 31.3411, 69.4481),
    )

    private val world = c("Saudi Arabia", t("Dammam", 26.4207, 50.0888), t("Jeddah", 21.5433, 39.1728), t("Madinah", 24.4686, 39.6142),
        t("Makkah", 21.4225, 39.8262), t("Riyadh", 24.7136, 46.6753), t("Taif", 21.2703, 40.4158)) +
        c("United Arab Emirates", t("Abu Dhabi", 24.4539, 54.3773), t("Dubai", 25.2048, 55.2708), t("Sharjah", 25.3463, 55.4209)) +
        c("Gulf", t("Doha", 25.2854, 51.5310), t("Kuwait City", 29.3759, 47.9774), t("Manama", 26.2285, 50.5860), t("Muscat", 23.5880, 58.3829)) +
        c("Middle East", t("Amman", 31.9454, 35.9284), t("Baghdad", 33.3152, 44.3661), t("Cairo", 30.0444, 31.2357), t("Jerusalem", 31.7683, 35.2137), t("Tehran", 35.6892, 51.3890)) +
        c("Turkey", t("Ankara", 39.9334, 32.8597), t("Istanbul", 41.0082, 28.9784)) +
        c("South and South-East Asia", t("Dhaka", 23.8103, 90.4125), t("Delhi", 28.6139, 77.2090), t("Hyderabad, India", 17.3850, 78.4867), t("Jakarta", -6.2088, 106.8456),
            t("Kabul", 34.5553, 69.2075), t("Kuala Lumpur", 3.1390, 101.6869), t("Mumbai", 19.0760, 72.8777), t("Singapore", 1.3521, 103.8198)) +
        c("Africa", t("Cape Town", -33.9249, 18.4241), t("Casablanca", 33.5731, -7.5898), t("Lagos", 6.5244, 3.3792)) +
        c("Europe", t("Berlin", 52.5200, 13.4050), t("Birmingham", 52.4862, -1.8904), t("Bradford", 53.7960, -1.7594), t("London", 51.5074, -0.1278),
            t("Manchester", 53.4808, -2.2426), t("Paris", 48.8566, 2.3522)) +
        c("North America", t("Chicago", 41.8781, -87.6298), t("Houston", 29.7604, -95.3698), t("Los Angeles", 34.0522, -118.2437),
            t("New York", 40.7128, -74.0060), t("Toronto", 43.6532, -79.3832)) +
        c("Australia", t("Melbourne", -37.8136, 144.9631), t("Sydney", -33.8688, 151.2093))

    val all = pakistan + world

    /** The cities by country, Pakistan first. */
    val byCountry: List<Pair<String, List<City>>> = all.groupBy { it.country }.toList()

    val default = all.first { it.name == "Rawalpindi" }

    fun km(a: City, lat: Double, lng: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat - a.lat)
        val dLng = Math.toRadians(lng - a.lng)
        val h = sin(dLat / 2) * sin(dLat / 2) + cos(Math.toRadians(a.lat)) * cos(Math.toRadians(lat)) * sin(dLng / 2) * sin(dLng / 2)
        return 2 * r * atan2(sqrt(h), sqrt(1 - h))
    }

    /** The listed city within 40 km of a point, if there is one. */
    fun near(lat: Double, lng: Double): City? = all.minByOrNull { km(it, lat, lng) }?.takeIf { km(it, lat, lng) < 40 }
}
