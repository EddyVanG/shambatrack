package com.example.agriapp.core.util

data class WardData(val name: String)
data class ConstituencyData(val name: String, val wards: List<WardData>)
data class CountyData(val name: String, val constituencies: List<ConstituencyData>)

object KenyaLocationData {

    // Accurate county centers for major regions
    val counties = listOf(
        CountyData("Nairobi", listOf(
            ConstituencyData("Westlands", listOf(WardData("Kitisuru"), WardData("Parklands"), WardData("Karura"))),
            ConstituencyData("Dagoretti North", listOf(WardData("Kilimani"), WardData("Kawangware"), WardData("Gatina")))
        )),
        CountyData("Kiambu", listOf(
            ConstituencyData("Juja", listOf(WardData("Murera"), WardData("Theta"), WardData("Juja"))),
            ConstituencyData("Limuru", listOf(WardData("Bibirioni"), WardData("Limuru Central"), WardData("Ndeiya")))
        )),
        CountyData("Murang'a", listOf(
            ConstituencyData("Kiharu", listOf(WardData("Wangu"), WardData("Mugoiri"), WardData("Mbiri"))),
            ConstituencyData("Kandara", listOf(WardData("Kandara"), WardData("Ng'araria")))
        )),
        CountyData("Nyeri", listOf(
            ConstituencyData("Nyeri Town", listOf(WardData("Kiganjo/Mathari"), WardData("Rware"), WardData("Gatitu/Muruguru"))),
            ConstituencyData("Mathira", listOf(WardData("Ruguru"), WardData("Mukurweini"), WardData("Karatina Town")))
        )),
        CountyData("Kirinyaga", listOf(
            ConstituencyData("Mwea", listOf(WardData("Mutithi"), WardData("Kangai"))),
            ConstituencyData("Kirinyaga Central", listOf(WardData("Mutira"), WardData("Kanyekini")))
        )),
        CountyData("Nyandarua", listOf(
            ConstituencyData("Ol Kalou", listOf(WardData("Karau"), WardData("Kanjuiri Range"))),
            ConstituencyData("Kinangop", listOf(WardData("Githabai"), WardData("Magumu")))
        )),
        CountyData("Nakuru", listOf(
            ConstituencyData("Nakuru Town West", listOf(WardData("Barut"), WardData("London"))),
            ConstituencyData("Naivasha", listOf(WardData("Biashara"), WardData("Hells Gate")))
        )),
        CountyData("Kisumu", listOf(
            ConstituencyData("Kisumu Central", listOf(WardData("Railways"), WardData("Migosi")))
        )),
        CountyData("Mombasa", listOf(
            ConstituencyData("Mvita", listOf(WardData("Majengo"), WardData("Tudor")))
        ))
    )

    // REAL COORDINATES for the math to snap correctly
    fun getDefaultCoords(countyName: String): Pair<Double, Double> {
        return when {
            countyName.contains("Nairobi", ignoreCase = true) -> -1.286389 to 36.817223
            countyName.contains("Kiambu", ignoreCase = true) -> -1.171389 to 36.835556
            countyName.contains("Murang", ignoreCase = true) -> -0.716667 to 37.150000
            countyName.contains("Nyeri", ignoreCase = true) -> -0.416667 to 36.950000 // Accurate Nyeri
            countyName.contains("Kirinyaga", ignoreCase = true) -> -0.500000 to 37.283333
            countyName.contains("Nyandarua", ignoreCase = true) -> -0.366667 to 36.366667
            countyName.contains("Nakuru", ignoreCase = true) -> -0.303099 to 36.080025
            countyName.contains("Kisumu", ignoreCase = true) -> -0.091702 to 34.767956
            countyName.contains("Mombasa", ignoreCase = true) -> -4.043477 to 39.668205
            else -> -1.286389 to 36.817223 // Default to Nairobi
        }
    }
}