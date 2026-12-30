package com.example.data.network

/**
 * Curated regional index derived from the verified LyngSat India & Nepal directories
 * (including Dec 2026 LyngSat India regional additions) so Admin Studio & Live TV filters
 * can tag region buckets, E-Vidya education, devotional, and Nepali FTA desks accurately.
 */
data class RegionalBroadcastEntry(
    val name: String,
    val countryCode: String,
    val regionBucket: String,
    val category: String,
    val language: String,
    val lyngsatSlug: String,
    val isRecentAddition: Boolean = false
)

object LyngsatRegionalDirectory {

    val regionBuckets: List<String> = listOf(
        "All",
        "Nepal National",
        "India National",
        "Delhi NCR / UP-UK",
        "Bihar / Jharkhand",
        "Rajasthan / MP-CG",
        "West / Marathi / Gujarati",
        "East / Bangla / Odia",
        "South India",
        "Northeast",
        "Devotional",
        "E-Vidya Education"
    )

    val curatedIndex: List<RegionalBroadcastEntry> = listOf(
        // Dec 2026 LyngSat India Additions
        RegionalBroadcastEntry("Zee Delhi NCR Haryana", "in", "Delhi NCR / UP-UK", "News", "Hindi", "in/Zee-Delhi-NCR-Haryana.html", true),
        RegionalBroadcastEntry("Zee Bihar Jharkhand", "in", "Bihar / Jharkhand", "News", "Hindi", "in/Zee-Bihar-Jharkhand.html", true),
        RegionalBroadcastEntry("Taaza TV", "in", "East / Bangla / Odia", "News", "Hindi", "in/Taaza-TV.html", true),
        RegionalBroadcastEntry("Zee Rajasthan", "in", "Rajasthan / MP-CG", "News", "Hindi", "in/Zee-Rajasthan.html", true),
        RegionalBroadcastEntry("Zee Madhya Pradesh Chhattisgarh", "in", "Rajasthan / MP-CG", "News", "Hindi", "in/Zee-Madhya-Pradesh-Chhattisgarh.html", true),
        RegionalBroadcastEntry("Zee Uttar Pradesh Uttarakhand", "in", "Delhi NCR / UP-UK", "News", "Hindi", "in/Zee-Uttar-Pradesh-Uttarakhand.html", true),
        RegionalBroadcastEntry("Hornbill TV", "in", "Northeast", "News", "English", "in/Hornbill-TV.html", true),
        RegionalBroadcastEntry("Jantantra TV", "in", "India National", "News", "Hindi", "in/Jantantra-TV.html", true),

        // Core National India News & General
        RegionalBroadcastEntry("Aaj Tak", "in", "India National", "News", "Hindi", "in/Aaj-Tak.html"),
        RegionalBroadcastEntry("ABP News India", "in", "India National", "News", "Hindi", "in/ABP-News-India.html"),
        RegionalBroadcastEntry("DD India", "in", "India National", "News", "English", "in/DD-India.html"),
        RegionalBroadcastEntry("DD News", "in", "India National", "News", "Hindi", "in/DD-News.html"),
        RegionalBroadcastEntry("DD Kisan", "in", "India National", "Infotainment", "Hindi", "in/DD-Kisan.html"),
        RegionalBroadcastEntry("DD Urdu", "in", "India National", "Entertainment", "Urdu", "in/DD-Urdu.html"),
        RegionalBroadcastEntry("Firstpost", "in", "India National", "News", "English", "in/Firstpost.html"),
        RegionalBroadcastEntry("Good News Today", "in", "India National", "News", "Hindi", "in/Good-News-Today.html"),
        RegionalBroadcastEntry("India Daily 24x7", "in", "India National", "News", "Hindi", "in/India-Daily-24x7.html"),
        RegionalBroadcastEntry("India Today", "in", "India National", "News", "English", "in/India-Today.html"),
        RegionalBroadcastEntry("India TV", "in", "India National", "News", "Hindi", "in/India-TV.html"),
        RegionalBroadcastEntry("NDTV 24x7", "in", "India National", "News", "English", "in/NDTV-24x7.html"),
        RegionalBroadcastEntry("NDTV India", "in", "India National", "News", "Hindi", "in/NDTV-India.html"),
        RegionalBroadcastEntry("NDTV Profit", "in", "India National", "News", "English", "in/NDTV-Profit.html"),
        RegionalBroadcastEntry("NDTV World", "in", "India National", "News", "English", "in/NDTV-World.html"),
        RegionalBroadcastEntry("News 18 India", "in", "India National", "News", "Hindi", "in/News-18-India.html"),
        RegionalBroadcastEntry("Republic TV", "in", "India National", "News", "English", "in/Republic-TV.html"),
        RegionalBroadcastEntry("Republic Bharat", "in", "India National", "News", "Hindi", "in/Republic-Bharat.html"),
        RegionalBroadcastEntry("TV 9 Bharatvarsh", "in", "India National", "News", "Hindi", "in/TV-9-Bharatvarsh.html"),
        RegionalBroadcastEntry("WION", "in", "India National", "News", "English", "in/WION.html"),
        RegionalBroadcastEntry("Zee News", "in", "India National", "News", "Hindi", "in/Zee-News.html"),
        RegionalBroadcastEntry("Zee Business", "in", "India National", "News", "Hindi", "in/Zee-Business.html"),

        // Regional India Desks
        RegionalBroadcastEntry("ABP Ananda", "in", "East / Bangla / Odia", "News", "Bengali", "in/ABP-Ananda.html"),
        RegionalBroadcastEntry("News 18 Bengali", "in", "East / Bangla / Odia", "News", "Bengali", "in/News-18-Bengali.html"),
        RegionalBroadcastEntry("News 18 Odia", "in", "East / Bangla / Odia", "News", "Odia", "in/News-18-Odia.html"),
        RegionalBroadcastEntry("TV 9 Bangla", "in", "East / Bangla / Odia", "News", "Bengali", "in/TV-9-Bangla.html"),
        RegionalBroadcastEntry("ABP Majha", "in", "West / Marathi / Gujarati", "News", "Marathi", "in/ABP-Majha.html"),
        RegionalBroadcastEntry("ABP Asmita", "in", "West / Marathi / Gujarati", "News", "Gujarati", "in/ABP-Asmita.html"),
        RegionalBroadcastEntry("NDTV Marathi", "in", "West / Marathi / Gujarati", "News", "Marathi", "in/NDTV-Marathi.html"),
        RegionalBroadcastEntry("News 18 Marathi", "in", "West / Marathi / Gujarati", "News", "Marathi", "in/News-18-Marathi.html"),
        RegionalBroadcastEntry("News 18 Gujarati", "in", "West / Marathi / Gujarati", "News", "Gujarati", "in/News-18-Gujarati.html"),
        RegionalBroadcastEntry("TV 9 Marathi", "in", "West / Marathi / Gujarati", "News", "Marathi", "in/TV-9-Marathi.html"),
        RegionalBroadcastEntry("TV 9 Gujarati", "in", "West / Marathi / Gujarati", "News", "Gujarati", "in/TV-9-Gujarati.html"),
        RegionalBroadcastEntry("ABP Sanjha", "in", "Delhi NCR / UP-UK", "News", "Punjabi", "in/ABP-Sanjha.html"),
        RegionalBroadcastEntry("News 18 Punjab Haryana Himachal", "in", "Delhi NCR / UP-UK", "News", "Punjabi", "in/News-18-Punjab-Haryana-Himachal.html"),
        RegionalBroadcastEntry("News 18 Uttar Pradesh Uttarakhand", "in", "Delhi NCR / UP-UK", "News", "Hindi", "in/News-18-Uttar-Pradesh-Uttarakhand.html"),
        RegionalBroadcastEntry("News 18 Bihar Jharkhand", "in", "Bihar / Jharkhand", "News", "Hindi", "in/News-18-Bihar-Jharkhand.html"),
        RegionalBroadcastEntry("NDTV Rajasthan", "in", "Rajasthan / MP-CG", "News", "Hindi", "in/NDTV-Rajasthan.html"),
        RegionalBroadcastEntry("NDTV MP-CG", "in", "Rajasthan / MP-CG", "News", "Hindi", "in/NDTV-MP-CG.html"),
        RegionalBroadcastEntry("News 18 Rajasthan", "in", "Rajasthan / MP-CG", "News", "Hindi", "in/News-18-Rajasthan.html"),
        RegionalBroadcastEntry("News 18 Assam North East", "in", "Northeast", "News", "Assamese", "in/News-18-Assam-North-East.html"),
        RegionalBroadcastEntry("News 18 Tamil Nadu", "in", "South India", "News", "Tamil", "in/News-18-Tamil-Nadu.html"),
        RegionalBroadcastEntry("News 18 Kannada", "in", "South India", "News", "Kannada", "in/News-18-Kannada.html"),
        RegionalBroadcastEntry("News 18 Malayalam", "in", "South India", "News", "Malayalam", "in/News-18-Malayalam.html"),
        RegionalBroadcastEntry("TV 9 Kannada", "in", "South India", "News", "Kannada", "in/TV-9-Kannada.html"),
        RegionalBroadcastEntry("TV 9 Telugu", "in", "South India", "News", "Telugu", "in/TV-9-Telugu.html"),

        // Entertainment, Cinema, Music, Devotional & E-Vidya
        RegionalBroadcastEntry("Zoom", "in", "India National", "Music", "Hindi", "in/Zoom.html"),
        RegionalBroadcastEntry("Shubh Cinema", "in", "India National", "Movies", "Hindi", "in/Shubh-Cinema.html"),
        RegionalBroadcastEntry("Pitaara Live TV", "in", "Delhi NCR / UP-UK", "Movies", "Punjabi", "in/Pitaara-Live-TV.html"),
        RegionalBroadcastEntry("Songdew TV", "in", "India National", "Music", "Hindi", "in/Songdew-TV.html"),
        RegionalBroadcastEntry("Sanskar", "in", "Devotional", "Devotional", "Hindi", "in/Sanskar.html"),
        RegionalBroadcastEntry("Sadhna", "in", "Devotional", "Devotional", "Hindi", "in/Sadhna.html"),
        RegionalBroadcastEntry("SVBC", "in", "Devotional", "Devotional", "Telugu", "in/SVBC.html"),
        RegionalBroadcastEntry("Peace of Mind", "in", "Devotional", "Devotional", "Hindi", "in/Peace-of-Mind.html"),
        RegionalBroadcastEntry("PM E-Vidya", "in", "E-Vidya Education", "Science", "Hindi", "in/PM-e-Vidya.html"),

        // Nepal Free-to-Air National Directory
        RegionalBroadcastEntry("Kantipur TV HD", "np", "Nepal National", "News", "Nepali", "np/Kantipur-TV-HD.html", true),
        RegionalBroadcastEntry("Nepal Television (NTV)", "np", "Nepal National", "News", "Nepali", "np/Nepal-Television.html", true),
        RegionalBroadcastEntry("News 24 Nepal", "np", "Nepal National", "News", "Nepali", "np/News-24-Nepal.html", true),
        RegionalBroadcastEntry("Himalaya TV", "np", "Nepal National", "Entertainment", "Nepali", "np/Himalaya-TV.html", true),
        RegionalBroadcastEntry("Image Channel", "np", "Nepal National", "Entertainment", "Nepali", "np/Image-Channel.html"),
        RegionalBroadcastEntry("AP1 HD", "np", "Nepal National", "News", "Nepali", "np/AP1-HD.html"),
        RegionalBroadcastEntry("Avenues Khabar", "np", "Nepal National", "News", "Nepali", "np/Avenues-Khabar.html")
    )

    fun inferRegionBucket(channelName: String, countryCode: String, category: String): String {
        val lower = channelName.lowercase()
        return when {
            countryCode.equals("np", true) -> "Nepal National"
            lower.contains("e-vidya") || lower.contains("evidya") || lower.contains("swayam") || lower.contains("gyan darshan") -> "E-Vidya Education"
            category.equals("Devotional", true) || lower.contains("sanskar") || lower.contains("sadhna") || lower.contains("svbc") || lower.contains("peace of mind") -> "Devotional"
            lower.contains("bihar") || lower.contains("jharkhand") -> "Bihar / Jharkhand"
            lower.contains("delhi") || lower.contains("uttar pradesh") || lower.contains("up-uk") || lower.contains("uttarakhand") || lower.contains("ganga") || lower.contains("punjab") || lower.contains("haryana") || lower.contains("himachal") || lower.contains("sanjha") -> "Delhi NCR / UP-UK"
            lower.contains("rajasthan") || lower.contains("madhya pradesh") || lower.contains("mp-cg") || lower.contains("chhattisgarh") -> "Rajasthan / MP-CG"
            lower.contains("marathi") || lower.contains("majha") || lower.contains("gujarat") || lower.contains("asmita") -> "West / Marathi / Gujarati"
            lower.contains("bangla") || lower.contains("bengali") || lower.contains("ananda") || lower.contains("odia") || lower.contains("taaza") || lower.contains("calcutta") -> "East / Bangla / Odia"
            lower.contains("assam") || lower.contains("hornbill") || lower.contains("north east") || lower.contains("northeast") -> "Northeast"
            lower.contains("tamil") || lower.contains("telugu") || lower.contains("kannada") || lower.contains("malayalam") -> "South India"
            else -> "India National"
        }
    }
}
