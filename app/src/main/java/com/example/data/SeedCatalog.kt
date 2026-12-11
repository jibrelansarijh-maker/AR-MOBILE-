package com.example.data

import com.example.model.PromotionalOffer
import com.example.model.RepairService

data class SeedProductEntry(
    val docId: String,
    val name: String,
    val description: String,
    val category: String,
    val sellingPrice: Double,
    val discountPrice: Double,
    val purchasePrice: Double,
    val stock: Long,
    val imageUrl: String,
    val featured: Boolean
)

data class SeedRepairEntry(
    val docId: String,
    val serviceName: String,
    val category: String,
    val description: String,
    val price: Double,
    val estimatedTime: String,
    val warranty: String,
    val imageUrl: String,
    val available: Boolean
)

data class SeedOfferEntry(
    val docId: String,
    val title: String,
    val subtitle: String,
    val badgeText: String,
    val discountPercent: Long,
    val code: String,
    val active: Boolean
)

object SeedCatalog {
    val sampleProducts = listOf(
        SeedProductEntry(
            docId = "prod_earbuds_anc",
            name = "AR SonicBuds Pro ANC",
            description = "Bluetooth 5.3 TWS earbuds with 40h battery backup, quad mic ENC calling, and deep bass drivers.",
            category = "Earbuds",
            sellingPrice = 1999.0,
            discountPrice = 1499.0,
            purchasePrice = 920.0,
            stock = 14L,
            imageUrl = "cat:Earbuds",
            featured = true
        ),
        SeedProductEntry(
            docId = "prod_speaker_boom",
            name = "PulseBeat 16W BT Speaker",
            description = "Portable splashproof Bluetooth speaker with RGB ring, TF card slot, and rich stereo sound.",
            category = "Bluetooth Speakers",
            sellingPrice = 2499.0,
            discountPrice = 1799.0,
            purchasePrice = 1150.0,
            stock = 8L,
            imageUrl = "cat:Bluetooth Speakers",
            featured = true
        ),
        SeedProductEntry(
            docId = "prod_charger_33w",
            name = "TurboCharge 33W Adapter",
            description = "Original grade 33W SuperVOOC & PD USB-C fast wall charger with surge and overheat protection.",
            category = "Chargers",
            sellingPrice = 999.0,
            discountPrice = 699.0,
            purchasePrice = 380.0,
            stock = 22L,
            imageUrl = "cat:Chargers",
            featured = true
        ),
        SeedProductEntry(
            docId = "prod_cable_braided",
            name = "Nylon Braided 65W Type-C Cable",
            description = "1.2m heavy-duty braided fast charging and 480Mbps data transfer cable with aluminium connectors.",
            category = "Data Cables",
            sellingPrice = 499.0,
            discountPrice = 299.0,
            purchasePrice = 140.0,
            stock = 35L,
            imageUrl = "cat:Data Cables",
            featured = false
        ),
        SeedProductEntry(
            docId = "prod_powerbank_20k",
            name = "VoltMax 20000mAh Power Bank",
            description = "22.5W dual USB + Type-C PD power bank with digital LED battery indicator and Li-Polymer cells.",
            category = "Power Banks",
            sellingPrice = 2199.0,
            discountPrice = 1599.0,
            purchasePrice = 1020.0,
            stock = 9L,
            imageUrl = "cat:Power Banks",
            featured = true
        ),
        SeedProductEntry(
            docId = "prod_cover_armor",
            name = "MagArmor Shockproof Case",
            description = "Crystal-clear anti-yellowing protective back cover with raised camera bump for flagship phones.",
            category = "Mobile Covers",
            sellingPrice = 599.0,
            discountPrice = 349.0,
            purchasePrice = 150.0,
            stock = 28L,
            imageUrl = "cat:Mobile Covers",
            featured = false
        ),
        SeedProductEntry(
            docId = "prod_glass_privacy",
            name = "11D Edge-to-Edge Tempered Glass",
            description = "9H hardness scratch-resistant HD glass with oleophobic coating and bubble-free installation.",
            category = "Tempered Glass",
            sellingPrice = 399.0,
            discountPrice = 199.0,
            purchasePrice = 65.0,
            stock = 45L,
            imageUrl = "cat:Tempered Glass",
            featured = false
        ),
        SeedProductEntry(
            docId = "prod_neckband_bass",
            name = "BassDrop Wireless Neckband",
            description = "Magnetic earbuds neckband with 30h playback, fast 10-min charge, and sweat resistance.",
            category = "Neckbands",
            sellingPrice = 1499.0,
            discountPrice = 999.0,
            purchasePrice = 590.0,
            stock = 11L,
            imageUrl = "cat:Neckbands",
            featured = false
        ),
        SeedProductEntry(
            docId = "prod_watch_amoled",
            name = "AR FitCall AMOLED Smart Watch",
            description = "1.96\" AMOLED BT calling smartwatch with SpO2, heart rate monitor, and 7-day battery.",
            category = "Smart Watches",
            sellingPrice = 3499.0,
            discountPrice = 2399.0,
            purchasePrice = 1550.0,
            stock = 6L,
            imageUrl = "cat:Smart Watches",
            featured = true
        ),
        SeedProductEntry(
            docId = "prod_other_otg",
            name = "3-in-1 Type-C OTG & Stand Kit",
            description = "Foldable aluminum desk mobile holder bundled with high-speed USB 3.0 Type-C OTG adapter.",
            category = "Other Accessories",
            sellingPrice = 449.0,
            discountPrice = 279.0,
            purchasePrice = 130.0,
            stock = 18L,
            imageUrl = "cat:Other Accessories",
            featured = false
        )
    )

    val sampleRepairs = listOf(
        SeedRepairEntry(
            docId = "rep_display_amoled",
            serviceName = "AMOLED / LCD Display Replacement",
            category = "Display Repair",
            description = "Original-grade touch & display combo replacement with frame alignment check and dust seal.",
            price = 1899.0,
            estimatedTime = "45 Mins",
            warranty = "90 Days Warranty",
            imageUrl = "cat:Display Repair",
            available = true
        ),
        SeedRepairEntry(
            docId = "rep_battery_oem",
            serviceName = "High-Capacity Battery Replacement",
            category = "Battery Replacement",
            description = "Zero-cycle tested lithium battery replacement for swollen or fast-draining smartphones.",
            price = 899.0,
            estimatedTime = "30 Mins",
            warranty = "6 Months Warranty",
            imageUrl = "cat:Battery Replacement",
            available = true
        ),
        SeedRepairEntry(
            docId = "rep_charging_jack",
            serviceName = "Type-C / Micro USB Charging Jack",
            category = "Charging Jack Repair",
            description = "Precision micro-soldered charging port and sub-board replacement supporting fast charging.",
            price = 499.0,
            estimatedTime = "35 Mins",
            warranty = "60 Days Warranty",
            imageUrl = "cat:Charging Jack Repair",
            available = true
        ),
        SeedRepairEntry(
            docId = "rep_speaker_clean",
            serviceName = "Ear & Loud Speaker Replacement",
            category = "Speaker Repair",
            description = "Fixes low call volume, crackling audio, or dead ringer speaker using genuine acoustic modules.",
            price = 449.0,
            estimatedTime = "30 Mins",
            warranty = "60 Days Warranty",
            imageUrl = "cat:Speaker Repair",
            available = true
        ),
        SeedRepairEntry(
            docId = "rep_mic_fix",
            serviceName = "HD Microphone Replacement",
            category = "Microphone Repair",
            description = "Crystal-clear voice pickup repair for calls and recordings with noise-cancelling mesh cleanup.",
            price = 399.0,
            estimatedTime = "30 Mins",
            warranty = "60 Days Warranty",
            imageUrl = "cat:Microphone Repair",
            available = true
        ),
        SeedRepairEntry(
            docId = "rep_software_flash",
            serviceName = "OS Flashing, Hang & Unlock Fix",
            category = "Software Services",
            description = "Official firmware flashing, boot-loop recovery, and software optimization without data risk where possible.",
            price = 350.0,
            estimatedTime = "40 Mins",
            warranty = "30 Days Support",
            imageUrl = "cat:Software Services",
            available = true
        ),
        SeedRepairEntry(
            docId = "rep_other_water",
            serviceName = "Water Damage & Motherboard Diagnosis",
            category = "Other Mobile Repairs",
            description = "Ultrasonic motherboard cleaning, short-circuit diagnosis, and IC level repair.",
            price = 699.0,
            estimatedTime = "2 - 4 Hours",
            warranty = "30 Days Warranty",
            imageUrl = "cat:Other Mobile Repairs",
            available = true
        )
    )

    val sampleOffers = listOf(
        SeedOfferEntry(
            docId = "offer_combo_audio",
            title = "Audio & Charger Mega Deal",
            subtitle = "Save up to 30% on Earbuds, Neckbands & 33W Fast Chargers at AR MOBILE",
            badgeText = "UP TO 30% OFF",
            discountPercent = 30L,
            code = "ARMOBILE30",
            active = true
        ),
        SeedOfferEntry(
            docId = "offer_free_glass",
            title = "Free 11D Tempered Glass",
            subtitle = "Get complimentary tempered glass installation on every Display Replacement",
            badgeText = "FREE GIFT",
            discountPercent = 100L,
            code = "REPAIRCARE",
            active = true
        )
    )
}
