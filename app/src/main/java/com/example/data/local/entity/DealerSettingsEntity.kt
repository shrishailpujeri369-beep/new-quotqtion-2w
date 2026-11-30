package com.example.data.local.entity

import androidx.room.Entity
import androidx.room.PrimaryKey
import com.example.data.remote.CatalogueFeedConfig

@Entity(tableName = "dealer_settings")
data class DealerSettingsEntity(
    @PrimaryKey val id: Int = 1,
    val showroomName: String = "SVANAM Motors",
    val logoPath: String = "",
    val address: String = "Vijayapur, Karnataka, India",
    val mobile: String = "6360953674",
    val email: String = "",
    val defaultTerms: String = """1. Prices and vehicle availability are subject to confirmation at the time of booking.
2. Registration (RTO) and Insurance charges are provisional and subject to actual government/insurer tariffs.
3. This quotation is valid up to the validity date mentioned above.
4. Delivery schedule depends on colour & variant availability.
5. This is a Price Quotation only and NOT a Tax Invoice.""",
    val defaultValidityDays: Int = 7,
    val defaultLayout: String = QuotationLayoutStyle.CLASSIC.name,
    val defaultShowFinance: Boolean = false,
    val defaultFollowUpDays: Int = 3,
    val activeCatalogueVersion: Int = 0,
    val initialCatalogueDownloaded: Boolean = false,
    val lastCatalogueCheckMillis: Long? = null,
    val lastSuccessfulUpdateMillis: Long? = null,
    val latestRemoteCatalogueVersion: Int? = null,
    val lastCatalogueErrorMessage: String = "",
    val activeFeedUrl: String = CatalogueFeedConfig.MANIFEST_URL,
    val lastCatalogueUpdateMillis: Long? = null,
    val lastCatalogueUpdateStatus: String = "Initial online catalogue download pending"
)
