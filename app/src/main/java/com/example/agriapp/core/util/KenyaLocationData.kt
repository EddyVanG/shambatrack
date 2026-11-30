package com.example.agriapp.core.util

data class WardData(val name: String)
data class ConstituencyData(val name: String, val wards: List<WardData>)
data class CountyData(val name: String, val constituencies: List<ConstituencyData>)

object KenyaLocationData {

    // Expanded dataset focusing on Central Kenya + Nairobi and Nakuru
    val counties = listOf(
        CountyData("Nairobi", listOf(
            ConstituencyData("Westlands", listOf(WardData("Kitisuru"), WardData("Parklands"), WardData("Karura"), WardData("Kangemi"), WardData("Mountain View"))),
            ConstituencyData("Dagoretti North", listOf(WardData("Kilimani"), WardData("Kawangware"), WardData("Gatina"), WardData("Kileleshwa"), WardData("Kabiro"))),
            ConstituencyData("Langata", listOf(WardData("Karen"), WardData("Nairobi West"), WardData("Mugumu-ini"), WardData("South C"), WardData("Nyayo Highrise"))),
            ConstituencyData("Kasarani", listOf(WardData("Clay City"), WardData("Mwiki"), WardData("Kasarani"), WardData("Njiru"), WardData("Ruai")))
        )),
        CountyData("Kiambu", listOf(
            ConstituencyData("Juja", listOf(WardData("Murera"), WardData("Theta"), WardData("Juja"), WardData("Witeithie"), WardData("Kalimoni"))),
            ConstituencyData("Limuru", listOf(WardData("Bibirioni"), WardData("Limuru Central"), WardData("Ndeiya"), WardData("Limuru East"), WardData("Ngecha Tigoni"))),
            ConstituencyData("Kikuyu", listOf(WardData("Karai"), WardData("Nachu"), WardData("Sigona"), WardData("Kikuyu"), WardData("Kinoo"))),
            ConstituencyData("Ruiru", listOf(WardData("Gitothua"), WardData("Biashara"), WardData("Gatongora"), WardData("Kahawa Sukari"), WardData("Kahawa Wendani"))),
            ConstituencyData("Thika Town", listOf(WardData("Township"), WardData("Kamenu"), WardData("Hospital"), WardData("Gatuanyaga"), WardData("Ngoliba"))),
            ConstituencyData("Gatundu South", listOf(WardData("Kiamwangi"), WardData("Kiganjo"), WardData("Ndarugu"), WardData("Ngenda")))
        )),
        CountyData("Murang'a", listOf(
            ConstituencyData("Kiharu", listOf(WardData("Wangu"), WardData("Mugoiri"), WardData("Mbiri"), WardData("Township"), WardData("Murarandia"))),
            ConstituencyData("Kandara", listOf(WardData("Kandara"), WardData("Ng'araria"), WardData("Ithiru"), WardData("Gaichanjiru"), WardData("Ruchu"))),
            ConstituencyData("Kigumo", listOf(WardData("Kahumbu"), WardData("Muthithi"), WardData("Kigumo"), WardData("Kangari"), WardData("Kinyona")))
        )),
        CountyData("Nyeri", listOf(
            ConstituencyData("Nyeri Town", listOf(WardData("Kiganjo/Mathari"), WardData("Rware"), WardData("Gatitu/Muruguru"), WardData("Ruring'u"), WardData("Kamakwa/Mukaro"))),
            ConstituencyData("Mathira", listOf(WardData("Ruguru"), WardData("Mukurweini"), WardData("Karatina Town"), WardData("Konyu"), WardData("Magutu"))),
            ConstituencyData("Othaya", listOf(WardData("Mahiga"), WardData("Iriaini"), WardData("Chinga"), WardData("Karima")))
        )),
        CountyData("Kirinyaga", listOf(
            ConstituencyData("Mwea", listOf(WardData("Mutithi"), WardData("Kangai"), WardData("Thiba"), WardData("Wamumu"), WardData("Nyangati"))),
            ConstituencyData("Kirinyaga Central", listOf(WardData("Mutira"), WardData("Kanyekini"), WardData("Kerugoya"), WardData("Inoi"))),
            ConstituencyData("Ndia", listOf(WardData("Kabare"), WardData("Baragwi"), WardData("Njukiini"), WardData("Kiine")))
        )),
        CountyData("Nyandarua", listOf(
            ConstituencyData("Ol Kalou", listOf(WardData("Karau"), WardData("Kanjuiri Range"), WardData("Mirangine"), WardData("Kaimbaga"), WardData("Rurii"))),
            ConstituencyData("Kinangop", listOf(WardData("Githabai"), WardData("Magumu"), WardData("Nyakio"), WardData("Murungaru"), WardData("Engineer"))),
            ConstituencyData("Ndaragwa", listOf(WardData("Shamata"), WardData("Kiriita"), WardData("Leshau Pondo"), WardData("Central")))
        )),
        CountyData("Nakuru", listOf(
            ConstituencyData("Nakuru Town West", listOf(WardData("Barut"), WardData("London"), WardData("Kaptembwo"), WardData("Rhoda"), WardData("Shabab"))),
            ConstituencyData("Naivasha", listOf(WardData("Biashara"), WardData("Hells Gate"), WardData("Lake View"), WardData("Mai Mahiu"), WardData("Maiella")))
        ))
        // You can continue adding the remaining 40 counties here...
    )

    // Helper function to get the default coordinates for a county (for Weather when manually selected)
    fun getDefaultCoords(countyName: String): Pair<Double, Double> {
        return when {
            countyName.contains("Nairobi", ignoreCase = true) -> -1.286389 to 36.817223
            countyName.contains("Kiambu", ignoreCase = true) -> -1.171389 to 36.835556
            countyName.contains("Murang", ignoreCase = true) -> -0.716667 to 37.150000
            countyName.contains("Nyeri", ignoreCase = true) -> -0.416667 to 36.950000
            countyName.contains("Kirinyaga", ignoreCase = true) -> -0.500000 to 37.283333
            countyName.contains("Nyandarua", ignoreCase = true) -> -0.366667 to 36.366667
            countyName.contains("Nakuru", ignoreCase = true) -> -0.303099 to 36.080025
            else -> -1.286389 to 36.817223 // Default to Nairobi
        }
    }
}