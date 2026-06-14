package com.chemeng.app.data.flow

data class PipeScheduleEntry(
    val nominalSizeInch: String,
    val odMm: Double,
    val schedule: String,
    val wallMm: Double
) {
    val idMm: Double get() = odMm - 2.0 * wallMm
}

object PipeSchedules {
    val entries: List<PipeScheduleEntry> = buildList {
        fun addNps(nps: String, od: Double, vararg pairs: Pair<String, Double>) {
            pairs.forEach { (sch, wall) -> add(PipeScheduleEntry(nps, od, sch, wall)) }
        }
        addNps("⅛", 10.3, "40" to 1.73, "80" to 2.41)
        addNps("¼", 13.7, "40" to 2.24, "80" to 3.02)
        addNps("⅜", 17.1, "40" to 2.31, "80" to 3.20)
        addNps("½", 21.3, "40" to 2.77, "80" to 3.73, "160" to 4.75)
        addNps("¾", 26.7, "40" to 2.87, "80" to 3.91, "160" to 5.56)
        addNps("1", 33.4, "40" to 3.38, "80" to 4.55, "160" to 6.35)
        addNps("1½", 48.3, "40" to 3.68, "80" to 5.08, "160" to 7.14)
        addNps("2", 60.3, "40" to 3.91, "80" to 5.54, "160" to 8.74)
        addNps("3", 88.9, "40" to 5.49, "80" to 7.62, "160" to 11.13)
        addNps("4", 114.3, "40" to 6.02, "80" to 8.56, "160" to 13.49)
        addNps("6", 168.3, "40" to 7.11, "80" to 10.97, "160" to 18.26)
        addNps("8", 219.1, "40" to 8.18, "80" to 12.70, "160" to 23.01)
        addNps("10", 273.1, "40" to 9.27, "80" to 15.09, "160" to 28.45)
        addNps("12", 323.8, "40" to 10.31, "80" to 17.48, "160" to 33.32)

        fun stretchNps(nps: String, od: Double, vararg pairs: Pair<String, Double>) {
            pairs.forEach { (sch, wall) -> add(PipeScheduleEntry(nps, od, sch, wall)) }
        }
        stretchNps("14", 355.6, "40" to 11.13, "80" to 19.05)
        stretchNps("16", 406.4, "40" to 12.70, "80" to 21.41)
        stretchNps("18", 457.2, "40" to 14.27, "80" to 23.80)
        stretchNps("20", 508.0, "40" to 15.09, "80" to 26.19)
    }

    val nominalSizes = entries.map { it.nominalSizeInch }.distinct()
    val schedules = entries.map { it.schedule }.distinct().sorted()
}
