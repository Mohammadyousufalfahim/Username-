package com.example.data

data class BdLocation(val en: String, val bn: String)

data class BdDistrict(
    val en: String,
    val bn: String,
    val upazilas: List<BdLocation>,
)

data class BdDivision(
    val en: String,
    val bn: String,
    val districts: List<BdDistrict>,
)

object BangladeshLocations {
    val divisions: List<BdDivision> = listOf(
        BdDivision(
            en = "Chattogram",
            bn = "চট্টগ্রাম",
            districts = listOf(
                BdDistrict(
                    en = "Cox's Bazar",
                    bn = "কক্সবাজার",
                    upazilas = listOf(
                        BdLocation("Eidgah", "ঈদগাঁও"),
                        BdLocation("Cox's Bazar Sadar", "কক্সবাজার সদর"),
                        BdLocation("Ramu", "রামু"),
                        BdLocation("Chakaria", "চকরিয়া"),
                        BdLocation("Pekua", "পেকুয়া"),
                        BdLocation("Maheshkhali", "মহেশখালী"),
                        BdLocation("Kutubdia", "কুতুবদিয়া"),
                        BdLocation("Ukhiya", "উখিয়া"),
                        BdLocation("Teknaf", "টেকনাফ"),
                    ),
                ),
                BdDistrict(
                    en = "Chattogram",
                    bn = "চট্টগ্রাম",
                    upazilas = listOf(
                        BdLocation("Kotwali", "কোতোয়ালী"),
                        BdLocation("Panchlaish", "পাঁচলাইশ"),
                        BdLocation("Agrabad", "আগ্রাবাদ"),
                        BdLocation("Halishahar", "হালিশহর"),
                        BdLocation("Patiya", "পটিয়া"),
                        BdLocation("Sitakunda", "সীতাকুণ্ড"),
                        BdLocation("Mirsharai", "মীরসরাই"),
                        BdLocation("Raozan", "রাউজান"),
                        BdLocation("Satkania", "সাতকানিয়া"),
                        BdLocation("Lohagara", "লোহাগাড়া"),
                        BdLocation("Banshkhali", "বাঁশখালী"),
                        BdLocation("Anwara", "আনোয়ারা"),
                        BdLocation("Boalkhali", "বোয়ালখালী"),
                        BdLocation("Hathazari", "হাটহাজারী"),
                    ),
                ),
                BdDistrict(
                    en = "Bandarban",
                    bn = "বান্দরবান",
                    upazilas = listOf(
                        BdLocation("Bandarban Sadar", "বান্দরবান সদর"),
                        BdLocation("Lama", "লামা"),
                        BdLocation("Alikadam", "আলীকদম"),
                        BdLocation("Naikhongchhari", "নাইক্ষ্যংছড়ি"),
                        BdLocation("Rowangchhari", "রোয়াংছড়ি"),
                        BdLocation("Ruma", "রুমা"),
                        BdLocation("Thanchi", "থানচি"),
                    ),
                ),
                BdDistrict(
                    en = "Cumilla",
                    bn = "কুমিল্লা",
                    upazilas = listOf(
                        BdLocation("Cumilla Sadar", "কুমিল্লা সদর"),
                        BdLocation("Daudkandi", "দাউদকান্দি"),
                        BdLocation("Chandina", "চান্দিনা"),
                        BdLocation("Laksam", "লাকসাম"),
                        BdLocation("Chauddagram", "চৌদ্দগ্রাম"),
                    ),
                ),
                BdDistrict(
                    en = "Feni",
                    bn = "ফেনী",
                    upazilas = listOf(
                        BdLocation("Feni Sadar", "ফেনী সদর"),
                        BdLocation("Chhagalnaiya", "ছাগলনাইয়া"),
                        BdLocation("Daganbhuiyan", "দাগনভূঞা"),
                        BdLocation("Sonagazi", "সোনাগাজী"),
                    ),
                ),
                BdDistrict(
                    en = "Noakhali",
                    bn = "নোয়াখালী",
                    upazilas = listOf(
                        BdLocation("Noakhali Sadar", "নোয়াখালী সদর"),
                        BdLocation("Begumganj", "বেগমগঞ্জ"),
                        BdLocation("Companiganj", "কোম্পানীগঞ্জ"),
                        BdLocation("Hatiya", "হাতিয়া"),
                    ),
                ),
                BdDistrict(
                    en = "Rangamati",
                    bn = "রাঙ্গামাটি",
                    upazilas = listOf(
                        BdLocation("Rangamati Sadar", "রাঙ্গামাটি সদর"),
                        BdLocation("Kaptai", "কাপ্তাই"),
                        BdLocation("Baghaichhari", "বাঘাইছড়ি"),
                    ),
                ),
                BdDistrict(
                    en = "Khagrachhari",
                    bn = "খাগড়াছড়ি",
                    upazilas = listOf(
                        BdLocation("Khagrachhari Sadar", "খাগড়াছড়ি সদর"),
                        BdLocation("Dighinala", "দীঘিনালা"),
                        BdLocation("Ramgarh", "রামগড়"),
                    ),
                ),
            ),
        ),
        BdDivision(
            en = "Dhaka",
            bn = "ঢাকা",
            districts = listOf(
                BdDistrict(
                    en = "Dhaka",
                    bn = "ঢাকা",
                    upazilas = listOf(
                        BdLocation("Dhanmondi", "ধানমন্ডি"),
                        BdLocation("Mirpur", "মিরপুর"),
                        BdLocation("Uttara", "উত্তরা"),
                        BdLocation("Gulshan", "গুলশান"),
                        BdLocation("Mohammadpur", "মোহাম্মদপুর"),
                        BdLocation("Motijheel", "মতিঝিল"),
                        BdLocation("Savar", "সাভার"),
                        BdLocation("Keraniganj", "কেরানীগঞ্জ"),
                        BdLocation("Dhamrai", "ধামরাই"),
                    ),
                ),
                BdDistrict(
                    en = "Gazipur",
                    bn = "গাজীপুর",
                    upazilas = listOf(
                        BdLocation("Gazipur Sadar", "গাজীপুর সদর"),
                        BdLocation("Tongi", "টঙ্গী"),
                        BdLocation("Kaliakair", "কালিয়াকৈর"),
                        BdLocation("Sreepur", "শ্রীপুর"),
                    ),
                ),
                BdDistrict(
                    en = "Narayanganj",
                    bn = "নারায়ণগঞ্জ",
                    upazilas = listOf(
                        BdLocation("Narayanganj Sadar", "নারায়ণগঞ্জ সদর"),
                        BdLocation("Rupganj", "রূপগঞ্জ"),
                        BdLocation("Sonargaon", "সোনারগাঁও"),
                    ),
                ),
                BdDistrict(
                    en = "Tangail",
                    bn = "টাঙ্গাইল",
                    upazilas = listOf(
                        BdLocation("Tangail Sadar", "টাঙ্গাইল সদর"),
                        BdLocation("Mirzapur", "মির্জাপুর"),
                        BdLocation("Madhupur", "মধুপুর"),
                    ),
                ),
                BdDistrict(
                    en = "Faridpur",
                    bn = "ফরিদপুর",
                    upazilas = listOf(
                        BdLocation("Faridpur Sadar", "ফরিদপুর সদর"),
                        BdLocation("Bhanga", "ভাঙ্গা"),
                        BdLocation("Boalmari", "বোয়ালমারী"),
                    ),
                ),
            ),
        ),
        BdDivision(
            en = "Sylhet",
            bn = "সিলেট",
            districts = listOf(
                BdDistrict(
                    en = "Sylhet",
                    bn = "সিলেট",
                    upazilas = listOf(
                        BdLocation("Sylhet Sadar", "সিলেট সদর"),
                        BdLocation("Beanibazar", "বিয়ানীবাজার"),
                        BdLocation("Golapganj", "গোলাপগঞ্জ"),
                        BdLocation("Companiganj", "কোম্পানীগঞ্জ"),
                        BdLocation("Jaintiapur", "জৈন্তাপুর"),
                    ),
                ),
                BdDistrict(
                    en = "Moulvibazar",
                    bn = "মৌলভীবাজার",
                    upazilas = listOf(
                        BdLocation("Moulvibazar Sadar", "মৌলভীবাজার সদর"),
                        BdLocation("Sreemangal", "শ্রীমঙ্গল"),
                        BdLocation("Kulaura", "কুলাউড়া"),
                    ),
                ),
                BdDistrict(
                    en = "Habiganj",
                    bn = "হবিগঞ্জ",
                    upazilas = listOf(
                        BdLocation("Habiganj Sadar", "হবিগঞ্জ সদর"),
                        BdLocation("Nabiganj", "নবীগঞ্জ"),
                    ),
                ),
                BdDistrict(
                    en = "Sunamganj",
                    bn = "সুনামগঞ্জ",
                    upazilas = listOf(
                        BdLocation("Sunamganj Sadar", "সুনামগঞ্জ সদর"),
                        BdLocation("Chhatak", "ছাতক"),
                    ),
                ),
            ),
        ),
        BdDivision(
            en = "Rajshahi",
            bn = "রাজশাহী",
            districts = listOf(
                BdDistrict(
                    en = "Rajshahi",
                    bn = "রাজশাহী",
                    upazilas = listOf(
                        BdLocation("Boalia", "বোয়ালিয়া"),
                        BdLocation("Rajpara", "রাজপাড়া"),
                        BdLocation("Paba", "পবা"),
                        BdLocation("Godagari", "গোদাগাড়ী"),
                    ),
                ),
                BdDistrict(
                    en = "Bogura",
                    bn = "বগুড়া",
                    upazilas = listOf(
                        BdLocation("Bogura Sadar", "বগুড়া সদর"),
                        BdLocation("Sherpur", "শেরপুর"),
                        BdLocation("Shibganj", "শিবগঞ্জ"),
                    ),
                ),
                BdDistrict(
                    en = "Pabna",
                    bn = "পাবনা",
                    upazilas = listOf(
                        BdLocation("Pabna Sadar", "পাবনা সদর"),
                        BdLocation("Ishwardi", "ঈশ্বরদী"),
                    ),
                ),
            ),
        ),
        BdDivision(
            en = "Khulna",
            bn = "খুলনা",
            districts = listOf(
                BdDistrict(
                    en = "Khulna",
                    bn = "খুলনা",
                    upazilas = listOf(
                        BdLocation("Khulna Sadar", "খুলনা সদর"),
                        BdLocation("Sonadanga", "সোনাডাঙ্গা"),
                        BdLocation("Khalishpur", "খালিশপুর"),
                        BdLocation("Dumuria", "ডুমুরিয়া"),
                    ),
                ),
                BdDistrict(
                    en = "Jashore",
                    bn = "যশোর",
                    upazilas = listOf(
                        BdLocation("Jashore Sadar", "যশোর সদর"),
                        BdLocation("Benapole", "বেনাপোল"),
                        BdLocation("Jhikargacha", "ঝিকরগাছা"),
                    ),
                ),
                BdDistrict(
                    en = "Kushtia",
                    bn = "কুষ্টিয়া",
                    upazilas = listOf(
                        BdLocation("Kushtia Sadar", "কুষ্টিয়া সদর"),
                        BdLocation("Bheramara", "ভেড়ামারা"),
                    ),
                ),
            ),
        ),
        BdDivision(
            en = "Barishal",
            bn = "বরিশাল",
            districts = listOf(
                BdDistrict(
                    en = "Barishal",
                    bn = "বরিশাল",
                    upazilas = listOf(
                        BdLocation("Barishal Sadar", "বরিশাল সদর"),
                        BdLocation("Bakerganj", "বাকেরগঞ্জ"),
                        BdLocation("Babuganj", "বাবুগঞ্জ"),
                    ),
                ),
                BdDistrict(
                    en = "Patuakhali",
                    bn = "পটুয়াখালী",
                    upazilas = listOf(
                        BdLocation("Patuakhali Sadar", "পটুয়াখালী সদর"),
                        BdLocation("Kalapara", "কলাপাড়া"),
                    ),
                ),
                BdDistrict(
                    en = "Bhola",
                    bn = "ভোলা",
                    upazilas = listOf(
                        BdLocation("Bhola Sadar", "ভোলা সদর"),
                        BdLocation("Char Fasson", "চরফ্যাশন"),
                    ),
                ),
            ),
        ),
        BdDivision(
            en = "Rangpur",
            bn = "রংপুর",
            districts = listOf(
                BdDistrict(
                    en = "Rangpur",
                    bn = "রংপুর",
                    upazilas = listOf(
                        BdLocation("Rangpur Sadar", "রংপুর সদর"),
                        BdLocation("Pirganj", "পীরগঞ্জ"),
                        BdLocation("Badarganj", "বদরগঞ্জ"),
                    ),
                ),
                BdDistrict(
                    en = "Dinajpur",
                    bn = "দিনাজপুর",
                    upazilas = listOf(
                        BdLocation("Dinajpur Sadar", "দিনাজপুর সদর"),
                        BdLocation("Birampur", "বিরামপুর"),
                    ),
                ),
            ),
        ),
        BdDivision(
            en = "Mymensingh",
            bn = "ময়মনসিংহ",
            districts = listOf(
                BdDistrict(
                    en = "Mymensingh",
                    bn = "ময়মনসিংহ",
                    upazilas = listOf(
                        BdLocation("Mymensingh Sadar", "ময়মনসিংহ সদর"),
                        BdLocation("Trishal", "ত্রিশাল"),
                        BdLocation("Bhaluka", "ভালুকা"),
                    ),
                ),
                BdDistrict(
                    en = "Jamalpur",
                    bn = "জামালপুর",
                    upazilas = listOf(
                        BdLocation("Jamalpur Sadar", "জামালপুর সদর"),
                        BdLocation("Sarishabari", "সরিষাবাড়ী"),
                    ),
                ),
            ),
        ),
    )

    fun displayDivision(nameEn: String, language: AppLanguage): String {
        val found = divisions.firstOrNull { it.en.equals(nameEn, ignoreCase = true) }
        return if (language == AppLanguage.BN) found?.bn ?: nameEn else found?.en ?: nameEn
    }

    fun displayDistrict(divisionEn: String?, districtEn: String, language: AppLanguage): String {
        val found = divisions
            .filter { divisionEn.isNullOrBlank() || it.en.equals(divisionEn, ignoreCase = true) }
            .flatMap { it.districts }
            .firstOrNull { it.en.equals(districtEn, ignoreCase = true) }
        return if (language == AppLanguage.BN) found?.bn ?: districtEn else found?.en ?: districtEn
    }

    fun displayUpazila(districtEn: String?, upazilaEn: String, language: AppLanguage): String {
        val found = divisions
            .flatMap { it.districts }
            .filter { districtEn.isNullOrBlank() || it.en.equals(districtEn, ignoreCase = true) }
            .flatMap { it.upazilas }
            .firstOrNull { it.en.equals(upazilaEn, ignoreCase = true) }
        return if (language == AppLanguage.BN) found?.bn ?: upazilaEn else found?.en ?: upazilaEn
    }

    fun districtsFor(divisionEn: String?): List<BdDistrict> {
        if (divisionEn.isNullOrBlank()) return emptyList()
        return divisions.firstOrNull { it.en.equals(divisionEn, ignoreCase = true) }?.districts.orEmpty()
    }

    fun upazilasFor(divisionEn: String?, districtEn: String?): List<BdLocation> {
        if (districtEn.isNullOrBlank()) return emptyList()
        return districtsFor(divisionEn)
            .firstOrNull { it.en.equals(districtEn, ignoreCase = true) }
            ?.upazilas.orEmpty()
    }

    /**
     * Fuzzy-matches Geocoder strings (English or Bengali) to canonical English administrative keys.
     */
    fun matchGeocodedAddress(rawAdmin: String?, rawSubAdmin: String?, rawLocality: String?): Triple<String, String, String> {
        val combined = listOfNotNull(rawAdmin, rawSubAdmin, rawLocality).joinToString(" ").lowercase()

        val matchedDiv = divisions.firstOrNull { div ->
            combined.contains(div.en.lowercase()) ||
                combined.contains(div.bn) ||
                (div.en == "Chattogram" && combined.contains("chittagong")) ||
                (div.en == "Cumilla" && combined.contains("comilla")) ||
                (div.en == "Barishal" && combined.contains("barisal"))
        } ?: divisions.first() // Default to Chattogram

        val matchedDist = matchedDiv.districts.firstOrNull { dist ->
            combined.contains(dist.en.lowercase()) ||
                combined.contains(dist.bn) ||
                (dist.en == "Cox's Bazar" && (combined.contains("coxs bazar") || combined.contains("cox"))) ||
                (dist.en == "Chattogram" && combined.contains("chittagong")) ||
                (dist.en == "Cumilla" && combined.contains("comilla")) ||
                (dist.en == "Jashore" && combined.contains("jessore")) ||
                (dist.en == "Bogura" && combined.contains("bogra"))
        } ?: matchedDiv.districts.first()

        val matchedUpz = matchedDist.upazilas.firstOrNull { upz ->
            combined.contains(upz.en.lowercase()) ||
                combined.contains(upz.bn) ||
                (upz.en == "Eidgah" && (combined.contains("eidgaon") || combined.contains("eidga")))
        } ?: matchedDist.upazilas.first()

        return Triple(matchedDiv.en, matchedDist.en, matchedUpz.en)
    }
}
