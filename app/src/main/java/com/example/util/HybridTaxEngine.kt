package com.example.util

import kotlin.math.roundToLong

enum class TaxMode { AUTO, MANUAL }

data class TaxConfigState(
    val ppnMode: TaxMode = TaxMode.AUTO,
    val pph21Mode: TaxMode = TaxMode.AUTO,
    val pph22Mode: TaxMode = TaxMode.AUTO,
    val pph23Mode: TaxMode = TaxMode.AUTO,
    val pajakDaerahMode: TaxMode = TaxMode.AUTO,
    val manualPpn: Double = 0.0,
    val manualPph21: Double = 0.0,
    val manualPph22: Double = 0.0,
    val manualPph23: Double = 0.0,
    val manualPajakDaerah: Double = 0.0
)

data class TaxCalculationResult(
    val ppn: Double,
    val pph21: Double,
    val pph22: Double,
    val pph23: Double,
    val pajakDaerah: Double,
    val totalPotongan: Double,
    val totalDibayar: Double
)

object HybridTaxEngine {
    fun calculate(
        nominal: Double,
        sumberDana: String,
        statusPkp: String,
        tujuan: String,
        config: TaxConfigState
    ): TaxCalculationResult {
        val safeNom = nominal.coerceAtLeast(0.0)
        val isPkp = statusPkp.equals("PKP", ignoreCase = true)
        val tujuanLower = tujuan.lowercase()

        val ppn = if (config.ppnMode == TaxMode.AUTO) {
            if (isPkp && safeNom > 0) (safeNom * (11.0 / 111.0)).roundToLong().toDouble() else 0.0
        } else config.manualPpn.coerceAtLeast(0.0)

        val pph21 = if (config.pph21Mode == TaxMode.AUTO) {
            if (tujuanLower.contains("honor") || tujuanLower.contains("jasa") || tujuanLower.contains("nara")) {
                (safeNom * 0.05).roundToLong().toDouble()
            } else 0.0
        } else config.manualPph21.coerceAtLeast(0.0)

        val pph22 = if (config.pph22Mode == TaxMode.AUTO) {
            if (!sumberDana.contains("BOS", ignoreCase = true)) {
                (safeNom * 0.015).roundToLong().toDouble()
            } else 0.0
        } else config.manualPph22.coerceAtLeast(0.0)

        val pph23 = if (config.pph23Mode == TaxMode.AUTO) {
            if (tujuanLower.contains("sewa") || tujuanLower.contains("maintenance")) {
                (safeNom * 0.02).roundToLong().toDouble()
            } else 0.0
        } else config.manualPph23.coerceAtLeast(0.0)

        val pajakDaerah = if (config.pajakDaerahMode == TaxMode.AUTO) {
            if (tujuanLower.contains("makan") || tujuanLower.contains("konsumsi")) {
                (safeNom * 0.10).roundToLong().toDouble()
            } else 0.0
        } else config.manualPajakDaerah.coerceAtLeast(0.0)

        val totalPotongan = ppn + pph21 + pph22 + pph23 + pajakDaerah
        val totalDibayar = (safeNom - totalPotongan).coerceAtLeast(0.0)

        return TaxCalculationResult(
            ppn = ppn,
            pph21 = pph21,
            pph22 = pph22,
            pph23 = pph23,
            pajakDaerah = pajakDaerah,
            totalPotongan = totalPotongan,
            totalDibayar = totalDibayar
        )
    }
}
