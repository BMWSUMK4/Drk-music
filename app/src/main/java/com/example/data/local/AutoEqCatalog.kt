package com.example.data.local

import com.example.data.model.AutoEqProfile

object AutoEqCatalog {
    val frequencyLabels = listOf("31", "62", "125", "250", "500", "1k", "2k", "4k", "8k", "16k")

    val builtInPresets: List<AutoEqProfile> = listOf(
        AutoEqProfile("preset_flat", "Flat Studio", "Levyra DSP", "Preset", listOf(0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f, 0f), 0f),
        AutoEqProfile("preset_bass", "Deep Sub-Bass", "Levyra DSP", "Preset", listOf(5.5f, 4.8f, 3.2f, 1.0f, -0.5f, -0.5f, 0.5f, 1.2f, 1.5f, 1.0f), -2.5f),
        AutoEqProfile("preset_vocal", "Vocal Clarity", "Levyra DSP", "Preset", listOf(-1.5f, -1.0f, 0f, 1.2f, 2.5f, 3.8f, 3.2f, 1.8f, 0.5f, -0.5f), -1.5f),
        AutoEqProfile("preset_electronic", "Electronic Club", "Levyra DSP", "Preset", listOf(4.5f, 3.8f, 1.5f, -0.5f, -1.5f, 0.5f, 2.0f, 3.2f, 3.8f, 2.5f), -2.0f),
        AutoEqProfile("preset_acoustic", "Warm Acoustic", "Levyra DSP", "Preset", listOf(1.5f, 2.0f, 1.8f, 1.2f, 0.5f, 0.8f, 1.8f, 2.2f, 1.5f, 0.8f), -1.0f),
        AutoEqProfile("preset_latenight", "Late Night Vinyl", "Levyra DSP", "Preset", listOf(2.5f, 2.0f, 1.2f, 0.5f, 0f, -0.5f, -1.0f, -2.0f, -3.0f, -3.5f), -1.0f),
        AutoEqProfile("preset_rock", "Arena Rock", "Levyra DSP", "Preset", listOf(3.5f, 2.5f, 1.0f, -1.0f, -1.5f, 0.5f, 2.5f, 3.5f, 3.0f, 2.0f), -2.0f),
        AutoEqProfile("preset_jazz", "Blue Note Jazz", "Levyra DSP", "Preset", listOf(2.0f, 1.5f, 0.8f, 1.2f, 0.5f, -0.5f, 1.0f, 1.8f, 2.2f, 1.5f), -1.0f),
        AutoEqProfile("preset_classical", "Concert Hall", "Levyra DSP", "Preset", listOf(1.0f, 0.8f, 0.4f, 0f, 0f, 0.2f, 0.8f, 1.5f, 2.4f, 2.8f), -1.0f)
    )

    // Real Harman-target inspired AutoEQ correction curves for popular headphones & IEMs
    val headphoneProfiles: List<AutoEqProfile> = listOf(
        AutoEqProfile("aeq_sony_xm5", "Sony WH-1000XM5", "Sony", "Over-Ear", listOf(-2.8f, -3.5f, -4.1f, -2.6f, 0.6f, 1.4f, 2.8f, 3.6f, -1.2f, 1.8f), -3.8f),
        AutoEqProfile("aeq_sony_xm4", "Sony WH-1000XM4", "Sony", "Over-Ear", listOf(-3.2f, -4.4f, -4.8f, -2.9f, 0.8f, 1.6f, 2.5f, 3.2f, -0.8f, 2.4f), -3.5f),
        AutoEqProfile("aeq_sony_wf_xm5", "Sony WF-1000XM5", "Sony", "In-Ear", listOf(-1.6f, -2.2f, -1.8f, -0.9f, 0.4f, 1.1f, 2.6f, 3.4f, 0.8f, 1.5f), -3.4f),
        AutoEqProfile("aeq_apple_app2", "Apple AirPods Pro 2", "Apple", "In-Ear", listOf(1.2f, 0.4f, -0.8f, -0.6f, 0.2f, 0.6f, 1.5f, 2.2f, -1.4f, 1.8f), -2.4f),
        AutoEqProfile("aeq_apple_apm", "Apple AirPods Max", "Apple", "Over-Ear", listOf(0.8f, -0.6f, -1.2f, -0.8f, 0.5f, 1.2f, 2.8f, 3.4f, -1.6f, 1.0f), -3.4f),
        AutoEqProfile("aeq_senn_hd600", "Sennheiser HD 600", "Sennheiser", "Over-Ear", listOf(5.2f, 3.6f, 0.8f, -1.2f, -0.4f, -0.6f, -1.2f, -0.8f, 1.4f, 2.2f), -5.2f),
        AutoEqProfile("aeq_senn_hd650", "Sennheiser HD 650", "Sennheiser", "Over-Ear", listOf(5.6f, 3.8f, 0.4f, -1.8f, -0.8f, -0.4f, 0.6f, 1.4f, 1.8f, 2.6f), -5.6f),
        AutoEqProfile("aeq_senn_hd660s2", "Sennheiser HD 660S2", "Sennheiser", "Over-Ear", listOf(4.2f, 2.8f, 0.2f, -1.5f, -0.6f, 0.2f, 1.8f, 2.4f, 1.2f, 1.8f), -4.2f),
        AutoEqProfile("aeq_senn_m4", "Sennheiser Momentum 4", "Sennheiser", "Over-Ear", listOf(-2.4f, -3.0f, -2.6f, -1.4f, 0.6f, 1.2f, 2.2f, 1.6f, -1.8f, 0.8f), -2.5f),
        AutoEqProfile("aeq_senn_ie200", "Sennheiser IE 200", "Sennheiser", "In-Ear", listOf(2.4f, 1.2f, -0.4f, -0.8f, 0.2f, 0.6f, 1.8f, 0.6f, -2.2f, 0.4f), -2.4f),
        AutoEqProfile("aeq_bose_qcu", "Bose QuietComfort Ultra", "Bose", "Over-Ear", listOf(-1.8f, -2.4f, -2.2f, -1.0f, 0.8f, 1.2f, 2.1f, 2.6f, -1.4f, 1.2f), -2.8f),
        AutoEqProfile("aeq_bose_qc45", "Bose QuietComfort 45", "Bose", "Over-Ear", listOf(0.8f, -0.6f, -1.4f, -0.4f, 0.6f, 0.8f, 1.6f, -1.2f, -2.8f, 0.6f), -2.0f),
        AutoEqProfile("aeq_at_m50x", "Audio-Technica ATH-M50x", "Audio-Technica", "Over-Ear", listOf(-1.4f, -2.2f, -2.6f, 0.6f, 1.8f, 0.8f, 1.2f, -2.4f, -1.8f, 1.4f), -2.2f),
        AutoEqProfile("aeq_at_m40x", "Audio-Technica ATH-M40x", "Audio-Technica", "Over-Ear", listOf(0.6f, -1.2f, -1.8f, 0.2f, 1.2f, 0.4f, 1.6f, 1.2f, -2.2f, 1.0f), -2.0f),
        AutoEqProfile("aeq_beyer_dt770", "Beyerdynamic DT 770 Pro 80Ω", "Beyerdynamic", "Over-Ear", listOf(1.2f, -0.8f, -1.6f, 1.4f, 1.2f, 0.6f, 2.2f, 0.8f, -4.8f, -1.2f), -2.4f),
        AutoEqProfile("aeq_beyer_dt990", "Beyerdynamic DT 990 Pro", "Beyerdynamic", "Over-Ear", listOf(3.4f, 1.6f, -2.2f, -2.4f, 0.4f, 0.8f, 1.6f, -1.8f, -5.6f, -2.4f), -3.6f),
        AutoEqProfile("aeq_beyer_dt1990", "Beyerdynamic DT 1990 Pro", "Beyerdynamic", "Over-Ear", listOf(3.2f, 1.8f, -1.2f, -1.6f, 0.4f, 0.8f, 1.4f, -0.8f, -5.2f, -1.8f), -3.2f),
        AutoEqProfile("aeq_samsung_b2p", "Samsung Galaxy Buds2 Pro", "Samsung", "In-Ear", listOf(-0.8f, -0.6f, -0.4f, 0.2f, 0.4f, 0.2f, -0.6f, -1.4f, -2.2f, 0.6f), -1.0f),
        AutoEqProfile("aeq_samsung_b3p", "Samsung Galaxy Buds3 Pro", "Samsung", "In-Ear", listOf(-1.2f, -1.0f, -0.8f, 0.4f, 0.6f, 0.4f, 0.8f, -0.8f, -1.6f, 0.8f), -1.2f),
        AutoEqProfile("aeq_moondrop_chu2", "Moondrop Chu II", "Moondrop", "In-Ear", listOf(0.8f, 0.2f, -0.6f, -0.4f, 0.2f, 0.4f, -0.6f, -0.8f, 0.6f, 1.2f), -1.4f),
        AutoEqProfile("aeq_moondrop_aria", "Moondrop Aria 2", "Moondrop", "In-Ear", listOf(1.0f, 0.4f, -0.8f, -0.4f, 0.2f, 0.4f, -0.4f, 0.8f, 0.4f, 1.4f), -1.6f),
        AutoEqProfile("aeq_moondrop_blessing3", "Moondrop Blessing 3", "Moondrop", "In-Ear", listOf(2.4f, 1.6f, 0.4f, -0.4f, 0.2f, 0.2f, -0.8f, -1.2f, -0.6f, 0.8f), -2.4f),
        AutoEqProfile("aeq_truthear_hexa", "Truthear Hexa", "Truthear", "In-Ear", listOf(2.8f, 1.8f, 0.2f, -0.4f, 0f, 0.2f, -0.6f, -0.8f, 0.4f, 0.8f), -2.8f),
        AutoEqProfile("aeq_truthear_zero_red", "Truthear x Crinacle ZERO:RED", "Truthear", "In-Ear", listOf(1.6f, 0.8f, -0.4f, -0.2f, 0.2f, 0.4f, 0.4f, 0.8f, 0.6f, 1.2f), -1.8f),
        AutoEqProfile("aeq_7hz_zero2", "7Hz x Crinacle Zero:2", "7Hz", "In-Ear", listOf(-0.6f, -0.8f, -0.6f, 0f, 0.4f, 0.4f, 0.8f, 1.2f, 0.6f, 1.0f), -1.4f),
        AutoEqProfile("aeq_koss_portapro", "Koss Porta Pro", "Koss", "On-Ear", listOf(4.2f, 1.4f, -2.8f, -3.4f, -1.2f, 0.8f, 2.4f, 3.6f, 2.8f, 3.2f), -4.2f),
        AutoEqProfile("aeq_koss_ksc75", "Koss KSC75", "Koss", "On-Ear", listOf(5.8f, 3.6f, 0.6f, -1.2f, -0.6f, -0.8f, -1.4f, -1.8f, 0.8f, 2.4f), -5.8f),
        AutoEqProfile("aeq_hifiman_sundara", "HIFIMAN Sundara", "HIFIMAN", "Over-Ear", listOf(4.4f, 2.8f, 1.0f, 0.2f, 0.2f, -0.6f, 1.8f, 0.4f, -2.2f, -0.6f), -4.4f),
        AutoEqProfile("aeq_hifiman_editionxs", "HIFIMAN Edition XS", "HIFIMAN", "Over-Ear", listOf(3.8f, 2.4f, 0.8f, 0f, 0.2f, -0.8f, 2.4f, 0.6f, -1.8f, -1.2f), -3.8f),
        AutoEqProfile("aeq_akg_k371", "AKG K371", "AKG", "Over-Ear", listOf(-0.4f, -0.6f, 0.2f, 0.4f, 0.2f, 0f, 0.4f, 1.2f, 0.6f, 0.8f), -1.2f),
        AutoEqProfile("aeq_akg_k702", "AKG K702", "AKG", "Over-Ear", listOf(5.4f, 3.8f, 1.2f, -0.8f, -0.4f, -1.2f, -2.4f, 0.6f, -1.6f, 1.4f), -5.4f),
        AutoEqProfile("aeq_focal_bathys", "Focal Bathys", "Focal", "Over-Ear", listOf(-1.0f, -1.4f, -1.6f, -0.8f, 0.4f, 0.2f, 1.4f, 1.8f, -0.8f, 1.4f), -1.8f),
        AutoEqProfile("aeq_shure_se215", "Shure SE215", "Shure", "In-Ear", listOf(0.8f, -1.2f, -2.4f, -1.6f, 0.4f, 1.2f, 2.6f, 3.8f, 4.2f, 3.6f), -4.2f),
        AutoEqProfile("aeq_nothing_ear", "Nothing Ear (2024)", "Nothing", "In-Ear", listOf(-1.6f, -1.8f, -1.4f, -0.4f, 0.6f, 0.8f, 1.2f, -0.6f, -1.4f, 1.2f), -1.8f),
        AutoEqProfile("aeq_pixel_buds_pro2", "Google Pixel Buds Pro 2", "Google", "In-Ear", listOf(-0.8f, -1.2f, -1.0f, -0.2f, 0.6f, 0.8f, 1.8f, 1.2f, -1.2f, 0.8f), -1.8f),
        AutoEqProfile("aeq_beats_studiopro", "Beats Studio Pro", "Beats", "Over-Ear", listOf(1.2f, 0.4f, -0.8f, -0.6f, 0.4f, 0.8f, 1.4f, 2.2f, 0.8f, 1.6f), -2.2f)
    )

    val allProfiles: List<AutoEqProfile> = builtInPresets + headphoneProfiles

    fun findById(id: String): AutoEqProfile? = allProfiles.firstOrNull { it.id == id }
}
