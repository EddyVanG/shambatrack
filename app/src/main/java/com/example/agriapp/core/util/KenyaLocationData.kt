package com.example.agriapp.core.util

/** Local, offline location choices currently supported by ShambaTrack. */
data class WardData(val name: String)
data class ConstituencyData(val name: String, val wards: List<WardData>)
data class CountyData(val name: String, val constituencies: List<ConstituencyData>)

object KenyaLocationData {
    val counties: List<CountyData> = listOf(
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

    /** Approximate county reference coordinates. These are NOT the farmer's exact farm coordinates. */
    fun getDefaultCoords(countyName: String): Pair<Double, Double>? = when {
        countyName.equals("Nairobi", true) -> -1.286389 to 36.817223
        countyName.equals("Kiambu", true) -> -1.171389 to 36.835556
        countyName.equals("Murang'a", true) || countyName.equals("Muranga", true) -> -0.716667 to 37.150000
        countyName.equals("Nyeri", true) -> -0.416667 to 36.950000
        countyName.equals("Kirinyaga", true) -> -0.500000 to 37.283333
        countyName.equals("Nyandarua", true) -> -0.366667 to 36.366667
        countyName.equals("Nakuru", true) -> -0.303099 to 36.080025
        countyName.equals("Kisumu", true) -> -0.091702 to 34.767956
        countyName.equals("Mombasa", true) -> -4.043477 to 39.668205
        else -> null
    }

    fun findCounty(name: String?): CountyData? = counties.firstOrNull {
        it.name.equals(name?.trim(), ignoreCase = true)
    }
}
