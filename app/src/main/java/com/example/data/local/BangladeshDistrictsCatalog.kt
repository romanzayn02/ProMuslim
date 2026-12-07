package com.example.data.local

import com.example.domain.model.CityLocation
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Complete 64 Districts of Bangladesh (with Islamic Foundation Bangladesh coordinates and Asia/Dhaka timezone)
 * plus major international Islamic & global cities.
 */
object BangladeshDistrictsCatalog {

    private fun bd(en: String, bn: String, lat: Double, lon: Double) = CityLocation(
        cityName = en,
        countryName = "Bangladesh",
        latitude = lat,
        longitude = lon,
        isGpsDetected = false,
        cityNameBn = bn,
        countryNameBn = "বাংলাদেশ",
        timeZoneId = "Asia/Dhaka"
    )

    val bangladesh64Districts: List<CityLocation> = listOf(
        // Dhaka Division (Central Baitul Mukarram / Islamic Foundation Dhaka coordinate)
        bd("Dhaka", "ঢাকা", 23.7289, 90.4125),
        bd("Gazipur", "গাজীপুর", 24.0023, 90.4264),
        bd("Narayanganj", "নারায়ণগঞ্জ", 23.6238, 90.5000),
        bd("Tangail", "টাঙ্গাইল", 24.2513, 89.9167),
        bd("Narsingdi", "নরসিংদী", 23.9322, 90.7154),
        bd("Manikganj", "মানিকগঞ্জ", 23.8644, 90.0047),
        bd("Munshiganj", "মুন্সীগঞ্জ", 23.5422, 90.5305),
        bd("Kishoreganj", "কিশোরগঞ্জ", 24.4449, 90.7766),
        bd("Faridpur", "ফরিদপুর", 23.6071, 89.8429),
        bd("Gopalganj", "গোপালগঞ্জ", 23.0051, 89.8266),
        bd("Madaripur", "মাদারীপুর", 23.1641, 90.1897),
        bd("Rajbari", "রাজবাড়ী", 23.7574, 89.6445),
        bd("Shariatpur", "শরীয়তপুর", 23.2423, 90.4348),
        // Chattogram Division
        bd("Chattogram", "চট্টগ্রাম", 22.3569, 91.7832),
        bd("Cox's Bazar", "কক্সবাজার", 21.4272, 92.0058),
        bd("Cumilla", "কুমিল্লা", 23.4607, 91.1809),
        bd("Brahmanbaria", "ব্রাহ্মণবাড়িয়া", 23.9571, 91.1119),
        bd("Chandpur", "চাঁদপুর", 23.2333, 90.6713),
        bd("Noakhali", "নোয়াখালী", 22.8696, 91.0994),
        bd("Feni", "ফেনী", 23.0159, 91.3976),
        bd("Lakshmipur", "লক্ষ্মীপুর", 22.9447, 90.8282),
        bd("Rangamati", "রাঙ্গামাটি", 22.6533, 92.1789),
        bd("Bandarban", "বান্দরবান", 22.1953, 92.2184),
        bd("Khagrachhari", "খাগড়াছড়ি", 23.1193, 91.9847),
        // Sylhet Division
        bd("Sylhet", "সিলেট", 24.8949, 91.8687),
        bd("Moulvibazar", "মৌলভীবাজার", 24.4829, 91.7774),
        bd("Habiganj", "হবিগঞ্জ", 24.3749, 91.4155),
        bd("Sunamganj", "সুনামগঞ্জ", 25.0658, 91.3950),
        // Rajshahi Division
        bd("Rajshahi", "রাজশাহী", 24.3745, 88.6042),
        bd("Bogura", "বগুড়া", 24.8481, 89.3730),
        bd("Pabna", "পাবনা", 24.0064, 89.2372),
        bd("Sirajganj", "সিরাজগঞ্জ", 24.4534, 89.7007),
        bd("Natore", "নাটোর", 24.4206, 89.0006),
        bd("Naogaon", "নওগাঁ", 24.7936, 88.9318),
        bd("Chapainawabganj", "চাঁপাইনবাবগঞ্জ", 24.5965, 88.2775),
        bd("Joypurhat", "জয়পুরহাট", 25.0968, 89.0227),
        // Khulna Division
        bd("Khulna", "খুলনা", 22.8456, 89.5403),
        bd("Jashore", "যশোর", 23.1664, 89.2081),
        bd("Kushtia", "কুষ্টিয়া", 23.9013, 89.1204),
        bd("Satkhira", "সাতক্ষীরা", 22.7185, 89.0705),
        bd("Bagerhat", "বাগেরহাট", 22.6516, 89.7859),
        bd("Jhenaidah", "ঝিনাইদহ", 23.5450, 89.1726),
        bd("Chuadanga", "চুয়াডাঙ্গা", 23.6402, 88.8418),
        bd("Magura", "মাগুরা", 23.4873, 89.4199),
        bd("Meherpur", "মেহেরপুর", 23.7622, 88.6318),
        bd("Narail", "নড়াইল", 23.1725, 89.5127),
        // Barishal Division
        bd("Barishal", "বরিশাল", 22.7010, 90.3535),
        bd("Patuakhali", "পটুয়াখালী", 22.3596, 90.3299),
        bd("Bhola", "ভোলা", 22.6859, 90.6482),
        bd("Pirojpur", "পিরোজপুর", 22.5841, 89.9720),
        bd("Barguna", "বরগুনা", 22.1592, 90.1256),
        bd("Jhalokati", "ঝালকাঠি", 22.6406, 90.1987),
        // Rangpur Division
        bd("Rangpur", "রংপুর", 25.7439, 89.2752),
        bd("Dinajpur", "দিনাজপুর", 25.6217, 88.6354),
        bd("Kurigram", "কুড়িগ্রাম", 25.8054, 89.6362),
        bd("Gaibandha", "গাইবান্ধা", 25.3288, 89.5281),
        bd("Nilphamari", "নীলফামারী", 25.9318, 88.8560),
        bd("Lalmonirhat", "লালমনিরহাট", 25.9923, 89.2847),
        bd("Thakurgaon", "ঠাকুরগাঁও", 26.0337, 88.4617),
        bd("Panchagarh", "পঞ্চগড়", 26.3411, 88.5542),
        // Mymensingh Division
        bd("Mymensingh", "ময়মনসিংহ", 24.7471, 90.4203),
        bd("Jamalpur", "জামালপুর", 24.9375, 89.9378),
        bd("Netrokona", "নেত্রকোণা", 24.8710, 90.7277),
        bd("Sherpur", "শেরপুর", 25.0205, 90.0153)
    )

    val globalCities: List<CityLocation> = listOf(
        CityLocation("Makkah", "Saudi Arabia", 21.4225, 39.8262, false, "মক্কা", "সৌদি আরব", "Asia/Riyadh"),
        CityLocation("Madinah", "Saudi Arabia", 24.4672, 39.6111, false, "মদিনা", "সৌদি আরব", "Asia/Riyadh"),
        CityLocation("Kolkata", "India", 22.5726, 88.3639, false, "কলকাতা", "ভারত", "Asia/Kolkata"),
        CityLocation("Karachi", "Pakistan", 24.8607, 67.0011, false, "করাচি", "পাকিস্তান", "Asia/Karachi"),
        CityLocation("Kuala Lumpur", "Malaysia", 3.1390, 101.6869, false, "কুয়ালালামপুর", "মালয়েশিয়া", "Asia/Kuala_Lumpur"),
        CityLocation("Jakarta", "Indonesia", -6.2088, 106.8456, false, "জাকার্তা", "ইন্দোনেশিয়া", "Asia/Jakarta"),
        CityLocation("Dubai", "UAE", 25.2048, 55.2708, false, "দুবাই", "সংযুক্ত আরব আমিরাত", "Asia/Dubai"),
        CityLocation("Riyadh", "Saudi Arabia", 24.7136, 46.6753, false, "রিয়াদ", "সৌদি আরব", "Asia/Riyadh"),
        CityLocation("Doha", "Qatar", 25.2854, 51.5310, false, "দোহা", "কাতার", "Asia/Qatar"),
        CityLocation("London", "United Kingdom", 51.5074, -0.1278, false, "লন্ডন", "যুক্তরাজ্য", "Europe/London"),
        CityLocation("New York", "United States", 40.7128, -74.0060, false, "নিউ ইয়র্ক", "যুক্তরাষ্ট্র", "America/New_York"),
        CityLocation("Toronto", "Canada", 43.6532, -79.3832, false, "টরন্টো", "কানাডা", "America/Toronto")
    )

    val defaultLocation: CityLocation = bd("Bhurungamari", "ভুরুঙ্গামারী", 26.11037, 89.66608)

    val allBundledLocations: List<CityLocation> = listOf(defaultLocation) + bangladesh64Districts + globalCities

    fun findNearestBundledCity(lat: Double, lon: Double, maxDistanceKm: Double = 45.0): CityLocation? {
        var nearest: CityLocation? = null
        var bestDist = maxDistanceKm
        for (item in allBundledLocations) {
            val d = haversineKm(lat, lon, item.latitude, item.longitude)
            if (d <= bestDist) {
                bestDist = d
                nearest = item
            }
        }
        return nearest
    }

    private fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2) * sin(dLat / 2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2) * sin(dLon / 2)
        return r * 2.0 * atan2(sqrt(a), sqrt(1.0 - a))
    }
}
