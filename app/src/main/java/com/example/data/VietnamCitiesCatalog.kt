package com.example.data

import com.example.model.VietnamLocation
import com.example.model.VietnamRegion
import kotlin.math.atan2
import kotlin.math.cos
import kotlin.math.pow
import kotlin.math.sin
import kotlin.math.sqrt

/**
 * Danh mục đầy đủ 34 Tỉnh/Thành phố trực thuộc Trung ương sau sáp nhập (Nghị quyết 202/2025/QH15)
 * cùng các Phường trung tâm và Đặc khu trọng điểm theo mô hình chính quyền 2 cấp.
 */
object VietnamCitiesCatalog {

    val defaultLocation = VietnamLocation(
        id = "vn_hanoi",
        name = "TP. Hà Nội",
        adminArea = "Phường Hoàn Kiếm · Thủ đô",
        region = VietnamRegion.NORTH.label,
        latitude = 21.0285,
        longitude = 105.8542
    )

    // Từ khóa tìm kiếm mở rộng (gồm tên tỉnh cũ trước sáp nhập) để tra cứu nhanh
    private val searchAliases: Map<String, String> = mapOf(
        "vn_hcm" to "sai gon binh duong ba ria vung tau thu dau mot",
        "vn_haiphong" to "hai duong",
        "vn_danang" to "quang nam tam ky hoi an",
        "vn_cantho" to "hau giang soc trang vi thanh",
        "vn_hue" to "thua thien hue",
        "vn_tuyenquang" to "ha giang",
        "vn_laocai" to "yen bai sa pa",
        "vn_thainguyen" to "bac kan",
        "vn_phutho" to "vinh phuc hoa binh viet tri vinh yen",
        "vn_bacninh" to "bac giang",
        "vn_hungyen" to "thai binh",
        "vn_ninhbinh" to "ha nam nam dinh phu ly hoa lu",
        "vn_quangtri" to "quang binh dong hoi dong ha",
        "vn_quangngai" to "kon tum",
        "vn_gialai" to "binh dinh quy nhon pleiku",
        "vn_daklak" to "phu yen tuy hoa buon ma thuot",
        "vn_khanhhoa" to "ninh thuan phan rang nha trang",
        "vn_lamdong" to "binh thuan dak nong phan thiet gia nghia da lat",
        "vn_tayninh" to "long an tan an",
        "vn_dongnai" to "binh phuoc dong xoai bien hoa",
        "vn_dongthap" to "tien giang my tho cao lanh",
        "vn_vinhlong" to "ben tre tra vinh",
        "vn_angiang" to "kien giang rach gia long xuyen phu quoc",
        "vn_camau" to "bac lieu",
        "vn_phuquoc" to "kien giang dao ngoc",
        "vn_condao" to "ba ria vung tau tp ho chi minh",
        "vn_vungtau" to "ba ria vung tau tam thang",
        "vn_hoian" to "quang nam da nang",
        "vn_quynhon" to "binh dinh gia lai"
    )

    val cities: List<VietnamLocation> = listOf(
        // ==================== MIỀN BẮC (15 tỉnh, thành + phường/đặc khu) ====================
        defaultLocation,
        VietnamLocation("vn_haiphong", "TP. Hải Phòng", "Hợp nhất Hải Phòng & Hải Dương", VietnamRegion.NORTH.label, 20.8449, 106.6881),
        VietnamLocation("vn_quangninh", "Tỉnh Quảng Ninh", "Phường Hạ Long · Giữ nguyên", VietnamRegion.NORTH.label, 20.9599, 107.0425),
        VietnamLocation("vn_bacninh", "Tỉnh Bắc Ninh", "Hợp nhất Bắc Ninh & Bắc Giang", VietnamRegion.NORTH.label, 21.2731, 106.1946),
        VietnamLocation("vn_hungyen", "Tỉnh Hưng Yên", "Hợp nhất Hưng Yên & Thái Bình", VietnamRegion.NORTH.label, 20.6464, 106.0511),
        VietnamLocation("vn_ninhbinh", "Tỉnh Ninh Bình", "Hợp nhất Ninh Bình, Hà Nam & Nam Định", VietnamRegion.NORTH.label, 20.2506, 105.9745),
        VietnamLocation("vn_phutho", "Tỉnh Phú Thọ", "Hợp nhất Phú Thọ, Vĩnh Phúc & Hòa Bình", VietnamRegion.NORTH.label, 21.3227, 105.4020),
        VietnamLocation("vn_thainguyen", "Tỉnh Thái Nguyên", "Hợp nhất Thái Nguyên & Bắc Kạn", VietnamRegion.NORTH.label, 21.5942, 105.8482),
        VietnamLocation("vn_tuyenquang", "Tỉnh Tuyên Quang", "Hợp nhất Tuyên Quang & Hà Giang", VietnamRegion.NORTH.label, 21.8236, 105.2142),
        VietnamLocation("vn_laocai", "Tỉnh Lào Cai", "Hợp nhất Lào Cai & Yên Bái", VietnamRegion.NORTH.label, 21.7168, 104.8986),
        VietnamLocation("vn_caobang", "Tỉnh Cao Bằng", "Phường Thục Phán · Giữ nguyên", VietnamRegion.NORTH.label, 22.6657, 106.2579),
        VietnamLocation("vn_langson", "Tỉnh Lạng Sơn", "Phường Lương Văn Tri · Giữ nguyên", VietnamRegion.NORTH.label, 21.8537, 106.7615),
        VietnamLocation("vn_sonla", "Tỉnh Sơn La", "Phường Chiềng Cơi · Giữ nguyên", VietnamRegion.NORTH.label, 21.3256, 103.9188),
        VietnamLocation("vn_dienbien", "Tỉnh Điện Biên", "Phường Điện Biên Phủ · Giữ nguyên", VietnamRegion.NORTH.label, 21.3860, 103.0230),
        VietnamLocation("vn_laichau", "Tỉnh Lai Châu", "Phường Tân Phong · Giữ nguyên", VietnamRegion.NORTH.label, 22.3964, 103.4582),

        // Phường & Đặc khu nổi bật Miền Bắc
        VietnamLocation("vn_sapa", "Phường Sa Pa", "Tỉnh Lào Cai", VietnamRegion.NORTH.label, 22.3364, 103.8438),
        VietnamLocation("vn_vandon", "Đặc khu Vân Đồn", "Tỉnh Quảng Ninh", VietnamRegion.NORTH.label, 21.0593, 107.4282),
        VietnamLocation("vn_coto", "Đặc khu Cô Tô", "Tỉnh Quảng Ninh", VietnamRegion.NORTH.label, 20.9708, 107.7634),
        VietnamLocation("vn_cathai", "Đặc khu Cát Hải", "TP. Hải Phòng", VietnamRegion.NORTH.label, 20.7278, 107.0482),
        VietnamLocation("vn_namdinh_w", "Phường Nam Định", "Tỉnh Ninh Bình", VietnamRegion.NORTH.label, 20.4388, 106.1621),

        // ==================== MIỀN TRUNG & TÂY NGUYÊN (11 tỉnh, thành + phường/đặc khu) ====================
        VietnamLocation("vn_danang", "TP. Đà Nẵng", "Hợp nhất Đà Nẵng & Quảng Nam", VietnamRegion.CENTRAL.label, 16.0544, 108.2022),
        VietnamLocation("vn_hue", "TP. Huế", "Thành phố trực thuộc TW · Giữ nguyên", VietnamRegion.CENTRAL.label, 16.4637, 107.5909),
        VietnamLocation("vn_thanhhoa", "Tỉnh Thanh Hóa", "Phường Hạc Thành · Giữ nguyên", VietnamRegion.CENTRAL.label, 19.8067, 105.7852),
        VietnamLocation("vn_nghean", "Tỉnh Nghệ An", "Phường Trường Vinh · Giữ nguyên", VietnamRegion.CENTRAL.label, 18.6796, 105.6813),
        VietnamLocation("vn_hatinh", "Tỉnh Hà Tĩnh", "Phường Thành Sen · Giữ nguyên", VietnamRegion.CENTRAL.label, 18.3428, 105.9057),
        VietnamLocation("vn_quangtri", "Tỉnh Quảng Trị", "Hợp nhất Quảng Trị & Quảng Bình", VietnamRegion.CENTRAL.label, 16.8163, 107.1003),
        VietnamLocation("vn_quangngai", "Tỉnh Quảng Ngãi", "Hợp nhất Quảng Ngãi & Kon Tum", VietnamRegion.CENTRAL.label, 15.1214, 108.8044),
        VietnamLocation("vn_gialai", "Tỉnh Gia Lai", "Hợp nhất Gia Lai & Bình Định", VietnamRegion.CENTRAL.label, 13.7830, 109.2197),
        VietnamLocation("vn_daklak", "Tỉnh Đắk Lắk", "Hợp nhất Đắk Lắk & Phú Yên", VietnamRegion.CENTRAL.label, 12.6667, 108.0500),
        VietnamLocation("vn_khanhhoa", "Tỉnh Khánh Hòa", "Hợp nhất Khánh Hòa & Ninh Thuận", VietnamRegion.CENTRAL.label, 12.2388, 109.1967),
        VietnamLocation("vn_lamdong", "Tỉnh Lâm Đồng", "Hợp nhất Lâm Đồng, Bình Thuận & Đắk Nông", VietnamRegion.CENTRAL.label, 11.9404, 108.4583),

        // Phường & Đặc khu nổi bật Miền Trung
        VietnamLocation("vn_hoian", "Phường Hội An", "TP. Đà Nẵng", VietnamRegion.CENTRAL.label, 15.8801, 108.3380),
        VietnamLocation("vn_quynhon", "Phường Quy Nhơn", "Tỉnh Gia Lai", VietnamRegion.CENTRAL.label, 13.7830, 109.2197),
        VietnamLocation("vn_nhatrang", "Phường Nha Trang", "Tỉnh Khánh Hòa", VietnamRegion.CENTRAL.label, 12.2388, 109.1967),
        VietnamLocation("vn_dalat", "Phường Xuân Hương - Đà Lạt", "Tỉnh Lâm Đồng", VietnamRegion.CENTRAL.label, 11.9404, 108.4583),
        VietnamLocation("vn_phanthiet", "Phường Phan Thiết", "Tỉnh Lâm Đồng", VietnamRegion.CENTRAL.label, 10.9289, 108.1021),
        VietnamLocation("vn_tuyhoa", "Phường Tuy Hòa", "Tỉnh Đắk Lắk", VietnamRegion.CENTRAL.label, 13.0955, 109.3209),
        VietnamLocation("vn_donghoi", "Phường Đồng Hới", "Tỉnh Quảng Trị", VietnamRegion.CENTRAL.label, 17.4689, 106.6223),
        VietnamLocation("vn_lyson", "Đặc khu Lý Sơn", "Tỉnh Quảng Ngãi", VietnamRegion.CENTRAL.label, 15.3792, 109.1189),
        VietnamLocation("vn_phuquy", "Đặc khu Phú Quý", "Tỉnh Lâm Đồng", VietnamRegion.CENTRAL.label, 10.5269, 108.9438),

        // ==================== MIỀN NAM (8 tỉnh, thành + phường/đặc khu) ====================
        VietnamLocation("vn_hcm", "TP. Hồ Chí Minh", "Hợp nhất TP.HCM, Bình Dương & Bà Rịa - Vũng Tàu", VietnamRegion.SOUTH.label, 10.7769, 106.7009),
        VietnamLocation("vn_cantho", "TP. Cần Thơ", "Hợp nhất Cần Thơ, Hậu Giang & Sóc Trăng", VietnamRegion.SOUTH.label, 10.0452, 105.7469),
        VietnamLocation("vn_dongnai", "Tỉnh Đồng Nai", "Hợp nhất Đồng Nai & Bình Phước", VietnamRegion.SOUTH.label, 10.9453, 106.8243),
        VietnamLocation("vn_tayninh", "Tỉnh Tây Ninh", "Hợp nhất Tây Ninh & Long An", VietnamRegion.SOUTH.label, 11.3352, 106.1099),
        VietnamLocation("vn_dongthap", "Tỉnh Đồng Tháp", "Hợp nhất Đồng Tháp & Tiền Giang", VietnamRegion.SOUTH.label, 10.4567, 105.6327),
        VietnamLocation("vn_vinhlong", "Tỉnh Vĩnh Long", "Hợp nhất Vĩnh Long, Bến Tre & Trà Vinh", VietnamRegion.SOUTH.label, 10.2537, 105.9722),
        VietnamLocation("vn_angiang", "Tỉnh An Giang", "Hợp nhất An Giang & Kiên Giang", VietnamRegion.SOUTH.label, 10.0125, 105.0809),
        VietnamLocation("vn_camau", "Tỉnh Cà Mau", "Hợp nhất Cà Mau & Bạc Liêu", VietnamRegion.SOUTH.label, 9.1768, 105.1524),

        // Phường & Đặc khu nổi bật Miền Nam
        VietnamLocation("vn_saigon_w", "Phường Sài Gòn", "TP. Hồ Chí Minh", VietnamRegion.SOUTH.label, 10.7798, 106.7030),
        VietnamLocation("vn_vungtau", "Phường Vũng Tàu", "TP. Hồ Chí Minh", VietnamRegion.SOUTH.label, 10.3460, 107.0843),
        VietnamLocation("vn_thudaumot", "Phường Thủ Dầu Một", "TP. Hồ Chí Minh", VietnamRegion.SOUTH.label, 10.9804, 106.6519),
        VietnamLocation("vn_condao", "Đặc khu Côn Đảo", "TP. Hồ Chí Minh", VietnamRegion.SOUTH.label, 8.6830, 106.6085),
        VietnamLocation("vn_phuquoc", "Đặc khu Phú Quốc", "Tỉnh An Giang", VietnamRegion.SOUTH.label, 10.2899, 103.9840),
        VietnamLocation("vn_mytho", "Phường Mỹ Tho", "Tỉnh Đồng Tháp", VietnamRegion.SOUTH.label, 10.3600, 106.3600),
        VietnamLocation("vn_bentre", "Phường An Hội (Bến Tre)", "Tỉnh Vĩnh Long", VietnamRegion.SOUTH.label, 10.2434, 106.3756)
    )

    val defaultSavedCities: List<VietnamLocation> = listOf(
        cities.first { it.id == "vn_hanoi" },
        cities.first { it.id == "vn_hcm" },
        cities.first { it.id == "vn_danang" },
        cities.first { it.id == "vn_dalat" }
    )

    fun searchLocalCatalog(query: String): List<VietnamLocation> {
        val normQuery = VietnamAdminMerger.normalizeKey(query)
        if (normQuery.isBlank()) return emptyList()
        return cities.filter { city ->
            val nameNorm = VietnamAdminMerger.normalizeKey(city.name)
            val adminNorm = VietnamAdminMerger.normalizeKey(city.adminArea)
            val aliasNorm = searchAliases[city.id].orEmpty()
            nameNorm.contains(normQuery) || adminNorm.contains(normQuery) || aliasNorm.contains(normQuery)
        }
    }

    fun findNearestCity(latitude: Double, longitude: Double): VietnamLocation? {
        var nearest: VietnamLocation? = null
        var minDist = Double.MAX_VALUE
        for (city in cities) {
            val d = haversineKm(latitude, longitude, city.latitude, city.longitude)
            if (d < minDist) {
                minDist = d
                nearest = city
            }
        }
        return if (minDist <= 220.0) nearest else null
    }

    fun haversineKm(lat1: Double, lon1: Double, lat2: Double, lon2: Double): Double {
        val r = 6371.0
        val dLat = Math.toRadians(lat2 - lat1)
        val dLon = Math.toRadians(lon2 - lon1)
        val a = sin(dLat / 2).pow(2) +
            cos(Math.toRadians(lat1)) * cos(Math.toRadians(lat2)) * sin(dLon / 2).pow(2)
        val c = 2 * atan2(sqrt(a), sqrt(1 - a))
        return r * c
    }
}
