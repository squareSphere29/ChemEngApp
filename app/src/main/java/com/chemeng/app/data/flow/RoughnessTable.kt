package com.chemeng.app.data.flow

data class RoughnessEntry(
    val name: String,
    val roughnessMm: Double
)

object RoughnessTable {
    val entries = listOf(
        RoughnessEntry("Drawn tubing (brass, lead, glass)", 0.0015),
        RoughnessEntry("Stainless steel", 0.015),
        RoughnessEntry("Copper tubing", 0.0015),
        RoughnessEntry("PVC / plastic", 0.0015),
        RoughnessEntry("Fiberglass", 0.005),
        RoughnessEntry("Carbon steel (new)", 0.045),
        RoughnessEntry("Carbon steel (drawn)", 0.045),
        RoughnessEntry("Carbon steel (light rust)", 0.15),
        RoughnessEntry("Carbon steel (heavy rust)", 2.0),
        RoughnessEntry("Galvanized iron", 0.15),
        RoughnessEntry("Cast iron (asphalt dipped)", 0.12),
        RoughnessEntry("Cast iron (uncoated)", 0.26),
        RoughnessEntry("Wrought iron", 0.045),
        RoughnessEntry("Concrete (smooth)", 0.3),
        RoughnessEntry("Concrete (rough)", 3.0),
        RoughnessEntry("Riveted steel", 1.0),
        RoughnessEntry("Custom", 0.0)
    )
}
