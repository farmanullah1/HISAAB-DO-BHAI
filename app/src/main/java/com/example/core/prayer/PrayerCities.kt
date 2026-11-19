// core/prayer/PrayerCities.kt
package com.example.core.prayer

data class City(
    val key: String,
    val en: String,
    val region: String,
    val lat: Double,
    val lng: Double
)

object PrayerCities {
    val all: List<City> = listOf(
        City("karachi", "Karachi", "Sindh, Pakistan", 24.8607, 67.0011),
        City("lahore", "Lahore", "Punjab, Pakistan", 31.5204, 74.3587),
        City("islamabad", "Islamabad", "Federal Capital, Pakistan", 33.6844, 73.0479),
        City("rawalpindi", "Rawalpindi", "Punjab, Pakistan", 33.5651, 73.0169),
        City("faisalabad", "Faisalabad", "Punjab, Pakistan", 31.4504, 73.1350),
        City("multan", "Multan", "Punjab, Pakistan", 30.1575, 71.5249),
        City("hyderabad", "Hyderabad", "Sindh, Pakistan", 25.3960, 68.3578),
        City("peshawar", "Peshawar", "Khyber Pakhtunkhwa, Pakistan", 34.0151, 71.5249),
        City("quetta", "Quetta", "Balochistan, Pakistan", 30.1798, 66.9750),
        City("gujranwala", "Gujranwala", "Punjab, Pakistan", 32.1877, 74.1945),
        City("sialkot", "Sialkot", "Punjab, Pakistan", 32.4945, 74.5229),
        City("bahawalpur", "Bahawalpur", "Punjab, Pakistan", 29.3544, 71.6911),
        City("sargodha", "Sargodha", "Punjab, Pakistan", 32.0740, 72.6861),
        City("sukkur", "Sukkur", "Sindh, Pakistan", 27.7052, 68.8574),
        City("larkana", "Larkana", "Sindh, Pakistan", 27.5590, 68.2123),
        City("nawabshah", "Nawabshah (Shaheed Benazirabad)", "Sindh, Pakistan", 26.2442, 68.4100),
        City("mirpurkhas", "Mirpur Khas", "Sindh, Pakistan", 25.5276, 69.0159),
        City("abbottabad", "Abbottabad", "Khyber Pakhtunkhwa, Pakistan", 34.1558, 73.2194),
        City("mardan", "Mardan", "Khyber Pakhtunkhwa, Pakistan", 34.1989, 72.0231),
        City("mingora", "Mingora (Swat)", "Khyber Pakhtunkhwa, Pakistan", 34.7717, 72.3600),
        City("kohat", "Kohat", "Khyber Pakhtunkhwa, Pakistan", 33.5869, 71.4414),
        City("bannu", "Bannu", "Khyber Pakhtunkhwa, Pakistan", 32.9889, 70.6056),
        City("gilgit", "Gilgit", "Gilgit-Baltistan, Pakistan", 35.9208, 74.3080),
        City("muzaffarabad", "Muzaffarabad", "Azad Kashmir, Pakistan", 34.3700, 73.4711),
        City("jhelum", "Jhelum", "Punjab, Pakistan", 32.9405, 73.7276),
        City("gujrat", "Gujrat", "Punjab, Pakistan", 32.5742, 74.0754),
        City("sheikhupura", "Sheikhupura", "Punjab, Pakistan", 31.7167, 73.9850),
        City("kasur", "Kasur", "Punjab, Pakistan", 31.1187, 74.4500),
        City("sahiwal", "Sahiwal", "Punjab, Pakistan", 30.6682, 73.1114),
        City("okara", "Okara", "Punjab, Pakistan", 30.8138, 73.4534),
        City("rahimyarkhan", "Rahim Yar Khan", "Punjab, Pakistan", 28.4202, 70.2952),
        City("dgkhan", "Dera Ghazi Khan", "Punjab, Pakistan", 30.0489, 70.6455),
        City("khuzdar", "Khuzdar", "Balochistan, Pakistan", 27.8000, 66.6167),
        City("turbat", "Turbat", "Balochistan, Pakistan", 26.0012, 63.0544),
        City("gwadar", "Gwadar", "Balochistan, Pakistan", 25.1216, 62.3254),
        // Outside Pakistan (travel & family abroad)
        City("makkah", "Makkah", "Saudi Arabia", 21.3891, 39.8579),
        City("madinah", "Madinah", "Saudi Arabia", 24.5247, 39.5692),
        City("dubai", "Dubai", "United Arab Emirates", 25.2048, 55.2708),
        City("riyadh", "Riyadh", "Saudi Arabia", 24.7136, 46.6753)
    )

    fun byKey(key: String?) = all.firstOrNull { it.key == key }
}
