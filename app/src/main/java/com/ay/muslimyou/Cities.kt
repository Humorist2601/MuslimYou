package com.ay.muslimyou

import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

data class City(val name: String, val lat: Double, val lng: Double)

object Cities {
    val all = listOf(
        City("Islamabad", 33.6844, 73.0479), City("Rawalpindi", 33.5651, 73.0169),
        City("Lahore", 31.5204, 74.3587), City("Karachi", 24.8607, 67.0011),
        City("Peshawar", 34.0151, 71.5249), City("Quetta", 30.1798, 66.9750),
        City("Multan", 30.1575, 71.5249), City("Faisalabad", 31.4504, 73.1350),
        City("Hyderabad", 25.3960, 68.3578), City("Gujranwala", 32.1877, 74.1945),
        City("Sialkot", 32.4945, 74.5229), City("Bahawalpur", 29.3956, 71.6836),
        City("Sukkur", 27.7052, 68.8574), City("Sargodha", 32.0740, 72.6861),
        City("Abbottabad", 34.1688, 73.2215), City("Muzaffarabad", 34.3700, 73.4711),
        City("Gilgit", 35.9208, 74.3080), City("Skardu", 35.2971, 75.6333),
        City("Larkana", 27.5589, 68.2120), City("Mardan", 34.1989, 72.0231),
        City("Rahim Yar Khan", 28.4202, 70.2952), City("Jhelum", 32.9425, 73.7257),
    ).sortedBy { it.name }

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
