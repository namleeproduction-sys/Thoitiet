package com.example.data

import com.example.model.VietnamLocation
import java.text.Normalizer
import java.util.Locale

/**
 * Chuẩn hóa tên đơn vị hành chính Việt Nam theo Nghị quyết 202/2025/QH15
 * (hiệu lực 01/07/2025): 34 Tỉnh/Thành phố trực thuộc Trung ương và mô hình
 * chính quyền địa phương 2 cấp (Cấp Tỉnh/TP -> Cấp Xã/Phường/Đặc khu, bãi bỏ cấp Huyện/Quận).
 */
object VietnamAdminMerger {

    private data class ProvinceRule(
        val keywords: List<String>,
        val officialName: String,
        val region: String
    )

    private val provinceRules: List<ProvinceRule> = listOf(
        // 6 Thành phố trực thuộc Trung ương
        ProvinceRule(listOf("ha noi", "hanoi"), "TP. Hà Nội", "Miền Bắc"),
        ProvinceRule(
            listOf("ho chi minh", "sai gon", "saigon", "ba ria", "vung tau", "binh duong"),
            "TP. Hồ Chí Minh",
            "Miền Nam"
        ),
        ProvinceRule(listOf("hai phong", "haiphong", "hai duong"), "TP. Hải Phòng", "Miền Bắc"),
        ProvinceRule(listOf("da nang", "danang", "quang nam"), "TP. Đà Nẵng", "Miền Trung"),
        ProvinceRule(listOf("can tho", "cantho", "hau giang", "soc trang"), "TP. Cần Thơ", "Miền Nam"),
        ProvinceRule(listOf("thua thien", "hue"), "TP. Huế", "Miền Trung"),

        // 28 Tỉnh sau sáp nhập & giữ nguyên
        ProvinceRule(listOf("tuyen quang", "ha giang"), "Tỉnh Tuyên Quang", "Miền Bắc"),
        ProvinceRule(listOf("lao cai", "yen bai"), "Tỉnh Lào Cai", "Miền Bắc"),
        ProvinceRule(listOf("thai nguyen", "bac kan", "bac can"), "Tỉnh Thái Nguyên", "Miền Bắc"),
        ProvinceRule(listOf("phu tho", "vinh phuc", "hoa binh"), "Tỉnh Phú Thọ", "Miền Bắc"),
        ProvinceRule(listOf("bac ninh", "bac giang"), "Tỉnh Bắc Ninh", "Miền Bắc"),
        ProvinceRule(listOf("hung yen", "thai binh"), "Tỉnh Hưng Yên", "Miền Bắc"),
        ProvinceRule(listOf("ninh binh", "ha nam", "nam dinh"), "Tỉnh Ninh Bình", "Miền Bắc"),
        ProvinceRule(listOf("cao bang"), "Tỉnh Cao Bằng", "Miền Bắc"),
        ProvinceRule(listOf("lai chau"), "Tỉnh Lai Châu", "Miền Bắc"),
        ProvinceRule(listOf("dien bien"), "Tỉnh Điện Biên", "Miền Bắc"),
        ProvinceRule(listOf("son la"), "Tỉnh Sơn La", "Miền Bắc"),
        ProvinceRule(listOf("lang son"), "Tỉnh Lạng Sơn", "Miền Bắc"),
        ProvinceRule(listOf("quang ninh"), "Tỉnh Quảng Ninh", "Miền Bắc"),

        ProvinceRule(listOf("thanh hoa"), "Tỉnh Thanh Hóa", "Miền Trung"),
        ProvinceRule(listOf("nghe an"), "Tỉnh Nghệ An", "Miền Trung"),
        ProvinceRule(listOf("ha tinh"), "Tỉnh Hà Tĩnh", "Miền Trung"),
        ProvinceRule(listOf("quang tri", "quang binh"), "Tỉnh Quảng Trị", "Miền Trung"),
        ProvinceRule(listOf("quang ngai", "kon tum"), "Tỉnh Quảng Ngãi", "Miền Trung"),
        ProvinceRule(listOf("gia lai", "binh dinh"), "Tỉnh Gia Lai", "Miền Trung"),
        ProvinceRule(listOf("dak lak", "dac lac", "phu yen"), "Tỉnh Đắk Lắk", "Miền Trung"),
        ProvinceRule(listOf("khanh hoa", "ninh thuan"), "Tỉnh Khánh Hòa", "Miền Trung"),
        ProvinceRule(listOf("lam dong", "binh thuan", "dak nong", "dac nong"), "Tỉnh Lâm Đồng", "Miền Trung"),

        ProvinceRule(listOf("tay ninh", "long an"), "Tỉnh Tây Ninh", "Miền Nam"),
        ProvinceRule(listOf("dong nai", "binh phuoc"), "Tỉnh Đồng Nai", "Miền Nam"),
        ProvinceRule(listOf("dong thap", "tien giang"), "Tỉnh Đồng Tháp", "Miền Nam"),
        ProvinceRule(listOf("vinh long", "ben tre", "tra vinh"), "Tỉnh Vĩnh Long", "Miền Nam"),
        ProvinceRule(listOf("an giang", "kien giang"), "Tỉnh An Giang", "Miền Nam"),
        ProvinceRule(listOf("ca mau", "bac lieu"), "Tỉnh Cà Mau", "Miền Nam")
    )

    // 13 Đặc khu chính thức trực thuộc cấp tỉnh/TP (tương đương cấp xã/phường)
    private val specialZoneToProvince: Map<String, Pair<String, String>> = mapOf(
        "van don" to ("Đặc khu Vân Đồn" to "Tỉnh Quảng Ninh"),
        "co to" to ("Đặc khu Cô Tô" to "Tỉnh Quảng Ninh"),
        "cat hai" to ("Đặc khu Cát Hải" to "TP. Hải Phòng"),
        "bach long vi" to ("Đặc khu Bạch Long Vĩ" to "TP. Hải Phòng"),
        "con co" to ("Đặc khu Cồn Cỏ" to "Tỉnh Quảng Trị"),
        "hoang sa" to ("Đặc khu Hoàng Sa" to "TP. Đà Nẵng"),
        "ly son" to ("Đặc khu Lý Sơn" to "Tỉnh Quảng Ngãi"),
        "truong sa" to ("Đặc khu Trường Sa" to "Tỉnh Khánh Hòa"),
        "phu quy" to ("Đặc khu Phú Quý" to "Tỉnh Lâm Đồng"),
        "con dao" to ("Đặc khu Côn Đảo" to "TP. Hồ Chí Minh"),
        "phu quoc" to ("Đặc khu Phú Quốc" to "Tỉnh An Giang"),
        "kien hai" to ("Đặc khu Kiên Hải" to "Tỉnh An Giang"),
        "tho chau" to ("Đặc khu Thổ Châu" to "Tỉnh An Giang")
    )

    // Một số phường trung tâm tiêu biểu sáp nhập đổi tên tại các đô thị lớn (2025)
    private val mergedWardRules: List<Pair<List<String>, String>> = listOf(
        listOf("ben nghe", "nguyen thai binh") to "Phường Sài Gòn",
        listOf("van thanh", "loc tho", "vinh nguyen", "tan tien", "phuoc hoa") to "Phường Nha Trang",
        listOf("vinh hoa", "vinh hai", "vinh phuoc", "vinh tho", "vinh luong", "vinh phuong") to "Phường Bắc Nha Trang",
        listOf("ngoc hiep", "phuong sai", "vinh ngoc", "vinh thanh", "vinh hiep", "vinh trung") to "Phường Tây Nha Trang",
        listOf("phuoc hai", "phuoc long", "vinh truong", "vinh thai", "phuoc dong") to "Phường Nam Nha Trang",
        listOf("hai cang", "thi nai", "tran phu", "dong da") to "Phường Quy Nhơn",
        listOf("minh an", "cam pho", "son phong") to "Phường Hội An"
    )

    fun normalizeKey(text: String): String {
        val replaced = text
            .replace('đ', 'd')
            .replace('Đ', 'D')
        val normalized = Normalizer.normalize(replaced, Normalizer.Form.NFD)
        return normalized
            .replace(Regex("\\p{InCombiningDiacriticalMarks}+"), "")
            .lowercase(Locale.ROOT)
            .replace(Regex("[^a-z0-9\\s]"), " ")
            .replace(Regex("\\s+"), " ")
            .trim()
    }

    fun mapProvincePostMerger(rawProvince: String?): Pair<String, String>? {
        if (rawProvince.isNullOrBlank()) return null
        val key = normalizeKey(rawProvince)
        for (rule in provinceRules) {
            if (rule.keywords.any { key.contains(it) }) {
                return rule.officialName to rule.region
            }
        }
        return null
    }

    /**
     * Chuẩn hóa địa danh 2 cấp (Xã/Phường/Đặc khu + Tỉnh/Thành phố) từ kết quả
     * GPS Reverse Geocoder hoặc Open-Meteo Geocoder (vốn có thể trả về tên cũ 3 cấp).
     */
    fun normalizeTwoTierAddress(
        rawLocality: String?,
        rawCityOrDistrict: String?,
        rawProvince: String?,
        latitude: Double,
        countryCode: String?
    ): Triple<String, String, String> {
        val isVietnam = countryCode == null || countryCode.equals("VN", ignoreCase = true)
        if (!isVietnam) {
            val name = rawLocality?.takeIf { it.isNotBlank() }
                ?: rawCityOrDistrict?.takeIf { it.isNotBlank() }
                ?: rawProvince.orEmpty().ifBlank { "Vị trí hiện tại" }
            val admin = rawProvince.orEmpty().ifBlank { "Quốc tế" }
            return Triple(name, admin, "Quốc tế")
        }

        val combinedSearch = listOfNotNull(rawLocality, rawCityOrDistrict, rawProvince)
            .joinToString(" ")
        val combinedKey = normalizeKey(combinedSearch)

        // 1. Ưu tiên nhận diện 13 Đặc khu hải đảo
        for ((zoneKey, zonePair) in specialZoneToProvince) {
            if (combinedKey.contains(zoneKey)) {
                val region = mapProvincePostMerger(zonePair.second)?.second ?: inferRegionByLat(latitude)
                return Triple(zonePair.first, zonePair.second, region)
            }
        }

        // 2. Xác định Tỉnh / Thành phố mới sau sáp nhập
        val provinceMatch = mapProvincePostMerger(rawProvince)
            ?: mapProvincePostMerger(rawCityOrDistrict)
            ?: mapProvincePostMerger(rawLocality)
        val officialProvince = provinceMatch?.first ?: rawProvince?.trim().orEmpty().ifBlank { "Việt Nam" }
        val region = provinceMatch?.second ?: inferRegionByLat(latitude)

        // 3. Làm sạch tên cấp cơ sở (Xã / Phường), bỏ cấp Quận / Huyện / Thị xã đã bãi bỏ
        val localityCandidate = cleanAbolishedDistrictTokens(rawLocality.orEmpty())
        val cityCandidate = cleanAbolishedDistrictTokens(rawCityOrDistrict.orEmpty())

        // Ánh xạ tên phường mới sáp nhập tiêu biểu nếu trùng khớp
        val locKey = normalizeKey(localityCandidate)
        val mappedWard = if (locKey.isNotBlank()) {
            mergedWardRules.firstOrNull { (oldNames, _) ->
                oldNames.any { locKey == it || locKey == "phuong $it" || locKey == "xa $it" }
            }?.second
        } else null

        val primaryName = when {
            !mappedWard.isNullOrBlank() -> mappedWard
            localityCandidate.isNotBlank() && !isSameAdministrativeName(localityCandidate, officialProvince) ->
                formatCommuneOrWardPrefix(localityCandidate)
            cityCandidate.isNotBlank() && !isSameAdministrativeName(cityCandidate, officialProvince) ->
                cityCandidate
            else -> officialProvince
        }

        val adminArea = if (isSameAdministrativeName(primaryName, officialProvince)) {
            officialProvince
        } else {
            officialProvince
        }

        return Triple(primaryName, adminArea, region)
    }

    fun normalizeStoredLocation(location: VietnamLocation): VietnamLocation {
        val mapped = mapProvincePostMerger(location.adminArea)
            ?: mapProvincePostMerger(location.name)
        val combinedKey = normalizeKey("${location.name} ${location.adminArea}")

        for ((zoneKey, zonePair) in specialZoneToProvince) {
            if (combinedKey.contains(zoneKey)) {
                val region = mapProvincePostMerger(zonePair.second)?.second ?: location.region
                return location.copy(
                    name = zonePair.first,
                    adminArea = zonePair.second,
                    region = region
                )
            }
        }

        if (mapped == null) return location
        val cleanedName = cleanAbolishedDistrictTokens(location.name).ifBlank { mapped.first }
        return location.copy(
            name = cleanedName,
            adminArea = mapped.first,
            region = mapped.second
        )
    }

    private fun cleanAbolishedDistrictTokens(raw: String): String {
        val trimmed = raw.trim()
        if (trimmed.isBlank()) return ""
        // Bỏ tiền tố cấp huyện đã bãi bỏ (Quận, Huyện, Thị xã, Thành phố thuộc tỉnh)
        val stripped = trimmed
            .replace(Regex("(?i)^(quận|huyện|thị xã|district|county)\\s+"), "")
            .replace(Regex("(?i)\\s+(district|city|province)$"), "")
            .trim()
        // Nếu chuỗi chỉ còn là số (ví dụ "Quận 1" -> "1"), không dùng số trần làm tên phường
        if (stripped.all { it.isDigit() }) return ""
        return stripped
    }

    private fun formatCommuneOrWardPrefix(name: String): String {
        val trimmed = name.trim()
        val lower = normalizeKey(trimmed)
        return when {
            lower.startsWith("phuong ") ||
                lower.startsWith("xa ") ||
                lower.startsWith("dac khu ") ||
                lower.startsWith("tp ") ||
                lower.startsWith("tinh ") -> trimmed
            else -> trimmed
        }
    }

    private fun isSameAdministrativeName(a: String, b: String): Boolean {
        val ka = normalizeKey(a)
            .removePrefix("tp ")
            .removePrefix("thanh pho ")
            .removePrefix("tinh ")
            .removePrefix("phuong ")
            .trim()
        val kb = normalizeKey(b)
            .removePrefix("tp ")
            .removePrefix("thanh pho ")
            .removePrefix("tinh ")
            .removePrefix("phuong ")
            .trim()
        return ka.isNotBlank() && ka == kb
    }

    private fun inferRegionByLat(latitude: Double): String = when {
        latitude >= 19.5 -> "Miền Bắc"
        latitude >= 11.4 -> "Miền Trung"
        else -> "Miền Nam"
    }
}
