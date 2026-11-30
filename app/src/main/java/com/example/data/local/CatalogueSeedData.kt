package com.example.data.local

import com.example.data.local.entity.AvailabilityStatus
import com.example.data.local.entity.FuelCategory

data class SeedColour(
    val name: String,
    val hex: String
)

data class SeedVariant(
    val name: String,
    val exShowroomInr: Double,
    val spec: String,
    val colours: List<SeedColour>,
    val status: AvailabilityStatus = AvailabilityStatus.AVAILABLE
)

data class SeedModel(
    val name: String,
    val vehicleType: String,
    val fuelCategory: FuelCategory,
    val officialProductUrl: String,
    val variants: List<SeedVariant>,
    val status: AvailabilityStatus = AvailabilityStatus.AVAILABLE
)

data class SeedManufacturer(
    val name: String,
    val country: String = "India",
    val hasPetrol: Boolean,
    val hasElectric: Boolean,
    val officialWebsite: String,
    val sortOrder: Int,
    val models: List<SeedModel>
)

object CatalogueSeedData {

    fun getAllManufacturers(): List<SeedManufacturer> =
        petrolAndDualManufacturers() + electricManufacturers()

    private fun petrolAndDualManufacturers(): List<SeedManufacturer> = listOf(
        SeedManufacturer(
            name = "Hero MotoCorp",
            hasPetrol = true,
            hasElectric = false,
            officialWebsite = "https://www.heromotocorp.com",
            sortOrder = 1,
            models = listOf(
                SeedModel(
                    name = "Splendor+",
                    vehicleType = "Motorcycle",
                    fuelCategory = FuelCategory.PETROL,
                    officialProductUrl = "https://www.heromotocorp.com/en-in/motorcycles/practical/splendor-plus.html",
                    variants = listOf(
                        SeedVariant("Drum Self i3S", 76306.0, "97.2 cc • Air-cooled • i3S", listOf(
                            SeedColour("Black with Purple", "#1F1B24"),
                            SeedColour("Black with Silver", "#2B2D30"),
                            SeedColour("Blue Black", "#102542"),
                            SeedColour("Sports Red Black", "#991B1B")
                        )),
                        SeedVariant("XTEC Drum", 80161.0, "97.2 cc • Digital Cluster • Bluetooth", listOf(
                            SeedColour("Sparkling Beta Blue", "#1D4ED8"),
                            SeedColour("Canvas Black", "#111827"),
                            SeedColour("Tornado Grey", "#64748B"),
                            SeedColour("Pearl Fadeless White", "#F8FAFC")
                        )),
                        SeedVariant("XTEC 2.0", 82911.0, "97.2 cc • LED Headlamp • Hazard Light", listOf(
                            SeedColour("Matte Grey", "#475569"),
                            SeedColour("Gloss Black", "#0F172A"),
                            SeedColour("Gloss Red", "#B91C1C")
                        ))
                    )
                ),
                SeedModel(
                    name = "HF Deluxe",
                    vehicleType = "Motorcycle",
                    fuelCategory = FuelCategory.PETROL,
                    officialProductUrl = "https://www.heromotocorp.com/en-in/motorcycles/practical/hf-deluxe.html",
                    variants = listOf(
                        SeedVariant("Kick Alloy", 59998.0, "97.2 cc • 4-Speed • Kick Start", listOf(
                            SeedColour("Black with Red", "#1E1B18"),
                            SeedColour("Techno Blue", "#1E40AF")
                        )),
                        SeedVariant("Self i3S Alloy", 69018.0, "97.2 cc • Electric Start • i3S", listOf(
                            SeedColour("Candy Blazing Red", "#DC2626"),
                            SeedColour("Nexus Blue", "#1D4ED8"),
                            SeedColour("Canvas Black", "#18181B")
                        ))
                    )
                ),
                SeedModel(
                    name = "Super Splendor XTEC",
                    vehicleType = "Motorcycle",
                    fuelCategory = FuelCategory.PETROL,
                    officialProductUrl = "https://www.heromotocorp.com/en-in/motorcycles/executive/super-splendor-xtec.html",
                    variants = listOf(
                        SeedVariant("Drum", 85728.0, "124.7 cc • LED Headlamp • USB", listOf(
                            SeedColour("Candy Blazing Red", "#B91C1C"),
                            SeedColour("Matt Axis Grey", "#4B5563"),
                            SeedColour("Gloss Black", "#111827")
                        )),
                        SeedVariant("Disc", 89628.0, "124.7 cc • Front Disc • Bluetooth", listOf(
                            SeedColour("Gloss Black", "#111827"),
                            SeedColour("Candy Blazing Red", "#B91C1C")
                        ))
                    )
                ),
                SeedModel(
                    name = "Xtreme 125R",
                    vehicleType = "Motorcycle",
                    fuelCategory = FuelCategory.PETROL,
                    officialProductUrl = "https://www.heromotocorp.com/en-in/motorcycles/performance/xtreme-125r.html",
                    variants = listOf(
                        SeedVariant("IBS", 95000.0, "124.7 cc • 11.4 bhp • Projector LED", listOf(
                            SeedColour("Firestorm Red", "#DC2626"),
                            SeedColour("Cobalt Blue", "#1E3A8A"),
                            SeedColour("Stallion Black", "#0F172A")
                        )),
                        SeedVariant("Single-Channel ABS", 99500.0, "124.7 cc • Single-Channel ABS", listOf(
                            SeedColour("Firestorm Red", "#DC2626"),
                            SeedColour("Cobalt Blue", "#1E3A8A"),
                            SeedColour("Stallion Black", "#0F172A")
                        ))
                    )
                ),
                SeedModel(
                    name = "Xpulse 200 4V",
                    vehicleType = "Motorcycle",
                    fuelCategory = FuelCategory.PETROL,
                    officialProductUrl = "https://www.heromotocorp.com/en-in/motorcycles/performance/xpulse-200-4v.html",
                    variants = listOf(
                        SeedVariant("Standard 4V", 147391.0, "199.6 cc • Oil-Cooled • 3 ABS Modes", listOf(
                            SeedColour("Matte Nexus Blue", "#1E40AF"),
                            SeedColour("Techno Blue", "#0284C7"),
                            SeedColour("Black Sports Red", "#991B1B")
                        )),
                        SeedVariant("Pro Dakar Edition", 154766.0, "199.6 cc • Long-Travel Suspension", listOf(
                            SeedColour("Pearl Fadeless White", "#F1F5F9")
                        ))
                    )
                ),
                SeedModel(
                    name = "Destini 125",
                    vehicleType = "Scooter",
                    fuelCategory = FuelCategory.PETROL,
                    officialProductUrl = "https://www.heromotocorp.com/en-in/scooters/destini-125.html",
                    variants = listOf(
                        SeedVariant("VX Drum", 80450.0, "124.6 cc • Metal Body • i3S", listOf(
                            SeedColour("Eternal White", "#F8FAFC"),
                            SeedColour("Regal Black", "#1E293B"),
                            SeedColour("Groovy Red", "#B91C1C")
                        )),
                        SeedVariant("ZX+ Disc", 90300.0, "124.6 cc • Turn-by-Turn Navigation • Disc", listOf(
                            SeedColour("Mystique Magenta", "#831843"),
                            SeedColour("Cosmic Blue", "#1E3A8A")
                        ))
                    )
                ),
                SeedModel(
                    name = "Karizma XMR 250",
                    vehicleType = "Motorcycle",
                    fuelCategory = FuelCategory.PETROL,
                    officialProductUrl = "https://www.heromotocorp.com",
                    variants = listOf(
                        SeedVariant("Standard (Upcoming)", 200000.0, "250 cc • Liquid-Cooled", listOf(
                            SeedColour("Iconic Yellow", "#EAB308")
                        ), AvailabilityStatus.UPCOMING)
                    ),
                    status = AvailabilityStatus.UPCOMING
                )
            )
        ),
        SeedManufacturer(
            name = "Honda",
            country = "Japan / India",
            hasPetrol = true,
            hasElectric = true,
            officialWebsite = "https://www.honda2wheelersindia.com",
            sortOrder = 2,
            models = listOf(
                SeedModel(
                    name = "Activa 6G",
                    vehicleType = "Scooter",
                    fuelCategory = FuelCategory.PETROL,
                    officialProductUrl = "https://www.honda2wheelersindia.com/activa6g",
                    variants = listOf(
                        SeedVariant("STD", 76684.0, "109.51 cc • eSP • Silent Start", listOf(
                            SeedColour("Pearl Precious White", "#F8FAFC"),
                            SeedColour("Decent Blue Metallic", "#1E40AF"),
                            SeedColour("Rebel Red Metallic", "#991B1B"),
                            SeedColour("Black", "#111827"),
                            SeedColour("Mat Axis Grey Metallic", "#4B5563")
                        )),
                        SeedVariant("DLX", 79184.0, "109.51 cc • LED Headlamp • Alloy Wheels", listOf(
                            SeedColour("Matte Magnificent Copper", "#92400E"),
                            SeedColour("Pearl Siren Blue", "#1D4ED8"),
                            SeedColour("Pearl Precious White", "#F8FAFC")
                        )),
                        SeedVariant("H-Smart", 82684.0, "109.51 cc • Smart Key • Anti-Theft", listOf(
                            SeedColour("Decent Blue Metallic", "#1E40AF"),
                            SeedColour("Mat Axis Grey Metallic", "#4B5563"),
                            SeedColour("Rebel Red Metallic", "#991B1B")
                        ))
                    )
                ),
                SeedModel(
                    name = "Activa 125",
                    vehicleType = "Scooter",
                    fuelCategory = FuelCategory.PETROL,
                    officialProductUrl = "https://www.honda2wheelersindia.com/activa125",
                    variants = listOf(
                        SeedVariant("Drum", 80256.0, "124 cc • Side Stand Cut-Off", listOf(
                            SeedColour("Pearl Night Star Black", "#0F172A"),
                            SeedColour("Heavy Grey Metallic", "#64748B")
                        )),
                        SeedVariant("Disc", 85929.0, "124 cc • Front Disc • LED Headlamp", listOf(
                            SeedColour("Rebel Red Metallic", "#991B1B"),
                            SeedColour("Mid Night Blue Metallic", "#1E3A8A")
                        )),
                        SeedVariant("H-Smart", 89429.0, "124 cc • Smart Key • Alloy Disc", listOf(
                            SeedColour("Pearl Precious White", "#F8FAFC"),
                            SeedColour("Heavy Grey Metallic", "#64748B")
                        ))
                    )
                ),
                SeedModel(
                    name = "Shine 125",
                    vehicleType = "Motorcycle",
                    fuelCategory = FuelCategory.PETROL,
                    officialProductUrl = "https://www.honda2wheelersindia.com/shine",
                    variants = listOf(
                        SeedVariant("Drum", 81251.0, "123.94 cc • 5-Speed • eSP", listOf(
                            SeedColour("Black", "#111827"),
                            SeedColour("Geny Grey Metallic", "#6B7280"),
                            SeedColour("Rebel Red Metallic", "#991B1B"),
                            SeedColour("Decent Blue Metallic", "#1D4ED8")
                        )),
                        SeedVariant("Disc", 85251.0, "123.94 cc • 240mm Front Disc • CBS", listOf(
                            SeedColour("Black", "#111827"),
                            SeedColour("Matte Axis Grey", "#4B5563"),
                            SeedColour("Rebel Red Metallic", "#991B1B")
                        ))
                    )
                ),
                SeedModel(
                    name = "SP 125",
                    vehicleType = "Motorcycle",
                    fuelCategory = FuelCategory.PETROL,
                    officialProductUrl = "https://www.honda2wheelersindia.com/sp125",
                    variants = listOf(
                        SeedVariant("Drum", 87468.0, "123.94 cc • Digital Meter • LED DC Headlamp", listOf(
                            SeedColour("Black", "#111827"),
                            SeedColour("Imperial Red Metallic", "#B91C1C"),
                            SeedColour("Pearl Siren Blue", "#1D4ED8")
                        )),
                        SeedVariant("Disc", 91468.0, "123.94 cc • Front Disc • Gear Indicator", listOf(
                            SeedColour("Matte Marvel Blue", "#1E40AF"),
                            SeedColour("Matte Axis Grey Metallic", "#4B5563"),
                            SeedColour("Black", "#111827")
                        ))
                    )
                ),
                SeedModel(
                    name = "Unicorn",
                    vehicleType = "Motorcycle",
                    fuelCategory = FuelCategory.PETROL,
                    officialProductUrl = "https://www.honda2wheelersindia.com/unicorn",
                    variants = listOf(
                        SeedVariant("ABS", 111601.0, "162.7 cc • Monoshock • Single-Channel ABS", listOf(
                            SeedColour("Pearl Igneous Black", "#0F172A"),
                            SeedColour("Imperial Red Metallic", "#991B1B"),
                            SeedColour("Mat Axis Grey Metallic", "#4B5563")
                        ))
                    )
                ),
                SeedModel(
                    name = "H'ness CB350",
                    vehicleType = "Motorcycle",
                    fuelCategory = FuelCategory.PETROL,
                    officialProductUrl = "https://www.hondabigwing.in/hness-cb350",
                    variants = listOf(
                        SeedVariant("DLX", 210500.0, "348.36 cc • Dual-Channel ABS • Assist Clutch", listOf(
                            SeedColour("Precious Red Metallic", "#991B1B"),
                            SeedColour("Pearl Igneous Black", "#111827"),
                            SeedColour("Mat Marshal Green", "#365314")
                        )),
                        SeedVariant("DLX Pro", 213500.0, "348.36 cc • Smartphone Voice Control", listOf(
                            SeedColour("Athletic Blue Metallic", "#1D4ED8"),
                            SeedColour("Pearl Nightstar Black", "#0F172A")
                        ))
                    )
                ),
                SeedModel(
                    name = "Activa e:",
                    vehicleType = "EV Scooter",
                    fuelCategory = FuelCategory.ELECTRIC,
                    officialProductUrl = "https://www.honda2wheelersindia.com",
                    variants = listOf(
                        SeedVariant("Standard Swappable", 117000.0, "3.0 kWh Dual Swappable • 102 km Range", listOf(
                            SeedColour("Pearl Shallow Blue", "#38BDF8"),
                            SeedColour("Pearl Misty White", "#F8FAFC"),
                            SeedColour("Pearl Igneous Black", "#111827")
                        ))
                    )
                )
            )
        ),
        SeedManufacturer(
            name = "TVS",
            hasPetrol = true,
            hasElectric = false,
            officialWebsite = "https://www.tvsmotor.com",
            sortOrder = 3,
            models = listOf(
                SeedModel(
                    name = "Jupiter 110",
                    vehicleType = "Scooter",
                    fuelCategory = FuelCategory.PETROL,
                    officialProductUrl = "https://www.tvsmotor.com/tvs-jupiter",
                    variants = listOf(
                        SeedVariant("Drum", 74691.0, "113.3 cc • iGO Assist • Front Fuel Fill", listOf(
                            SeedColour("Lunar White Gloss", "#F8FAFC"),
                            SeedColour("Titanium Grey Matte", "#4B5563"),
                            SeedColour("Meteor Red Gloss", "#B91C1C")
                        )),
                        SeedVariant("SmartXonnect Disc", 87791.0, "113.3 cc • Digital Cluster • Front Disc", listOf(
                            SeedColour("Dawn Blue Matte", "#1E3A8A"),
                            SeedColour("Galactic Copper Matte", "#92400E"),
                            SeedColour("Starlight Blue Gloss", "#1D4ED8")
                        ))
                    )
                ),
                SeedModel(
                    name = "Jupiter 125",
                    vehicleType = "Scooter",
                    fuelCategory = FuelCategory.PETROL,
                    officialProductUrl = "https://www.tvsmotor.com/tvs-jupiter-125",
                    variants = listOf(
                        SeedVariant("Drum Alloy", 82395.0, "124.8 cc • 33L Underseat Storage", listOf(
                            SeedColour("Pristine White", "#F8FAFC"),
                            SeedColour("Indiblue", "#1E40AF"),
                            SeedColour("Titanium Grey", "#64748B")
                        )),
                        SeedVariant("SmartXonnect", 93080.0, "124.8 cc • TFT Console • Voice Assist", listOf(
                            SeedColour("Elegant Red", "#991B1B"),
                            SeedColour("Matte Copper Bronze", "#78350F")
                        ))
                    )
                ),
                SeedModel(
                    name = "Ntorq 125",
                    vehicleType = "Scooter",
                    fuelCategory = FuelCategory.PETROL,
                    officialProductUrl = "https://www.tvsmotor.com/tvs-ntorq",
                    variants = listOf(
                        SeedVariant("Disc", 86841.0, "124.8 cc • 3-Valve Race Tuned", listOf(
                            SeedColour("Metallic Red", "#DC2626"),
                            SeedColour("Metallic Blue", "#1D4ED8"),
                            SeedColour("Harbour Blue", "#0284C7")
                        )),
                        SeedVariant("Race XP", 97491.0, "124.8 cc • 10.2 PS • Dual Ride Modes", listOf(
                            SeedColour("Tri-Tone Race Red", "#B91C1C"),
                            SeedColour("Matte Black", "#111827")
                        )),
                        SeedVariant("XT", 104441.0, "124.8 cc • Hybrid SmartXonnect TFT", listOf(
                            SeedColour("Neon Green", "#65A30D")
                        ))
                    )
                ),
                SeedModel(
                    name = "Raider 125",
                    vehicleType = "Motorcycle",
                    fuelCategory = FuelCategory.PETROL,
                    officialProductUrl = "https://www.tvsmotor.com/tvs-raider",
                    variants = listOf(
                        SeedVariant("Drum", 85010.0, "124.8 cc • 5-Speed • 3-Valve", listOf(
                            SeedColour("Wicked Black", "#111827"),
                            SeedColour("Striking Red", "#DC2626")
                        )),
                        SeedVariant("Split Seat Disc", 98709.0, "124.8 cc • Reverse LCD • Ride Modes", listOf(
                            SeedColour("Fiery Yellow", "#EAB308"),
                            SeedColour("Blazing Blue", "#1D4ED8"),
                            SeedColour("Striking Red", "#DC2626")
                        )),
                        SeedVariant("SX SmartXonnect", 104471.0, "124.8 cc • 5-inch TFT • Navigation", listOf(
                            SeedColour("Wicked Black", "#111827"),
                            SeedColour("Fiery Yellow", "#EAB308")
                        ))
                    )
                ),
                SeedModel(
                    name = "Apache RTR 160 4V",
                    vehicleType = "Motorcycle",
                    fuelCategory = FuelCategory.PETROL,
                    officialProductUrl = "https://www.tvsmotor.com/tvs-apache",
                    variants = listOf(
                        SeedVariant("Single Disc", 124870.0, "159.7 cc • 17.55 PS • 3 Ride Modes", listOf(
                            SeedColour("Racing Red", "#DC2626"),
                            SeedColour("Knight Black", "#111827"),
                            SeedColour("Metallic Blue", "#1D4ED8")
                        )),
                        SeedVariant("Dual Channel ABS USD", 139990.0, "159.7 cc • USD Forks • Dual ABS", listOf(
                            SeedColour("Granite Grey", "#4B5563"),
                            SeedColour("Pearl White", "#F8FAFC")
                        ))
                    )
                ),
                SeedModel(
                    name = "Ronin",
                    vehicleType = "Motorcycle",
                    fuelCategory = FuelCategory.PETROL,
                    officialProductUrl = "https://www.tvsmotor.com/tvs-ronin",
                    variants = listOf(
                        SeedVariant("SS Base", 135000.0, "225.9 cc • USD Forks • Slipper Clutch", listOf(
                            SeedColour("Lightning Black", "#0F172A"),
                            SeedColour("Magma Red", "#991B1B")
                        )),
                        SeedVariant("TD Dual ABS", 168950.0, "225.9 cc • Dual-Channel ABS • SmartXonnect", listOf(
                            SeedColour("Nimbus Grey", "#64748B"),
                            SeedColour("Midnight Blue", "#1E3A8A")
                        ))
                    )
                )
            )
        ),
        SeedManufacturer(
            name = "Bajaj",
            hasPetrol = true,
            hasElectric = false,
            officialWebsite = "https://www.bajajauto.com",
            sortOrder = 4,
            models = listOf(
                SeedModel(
                    name = "Platina 110",
                    vehicleType = "Motorcycle",
                    fuelCategory = FuelCategory.PETROL,
                    officialProductUrl = "https://www.bajajauto.com/bikes/platina/platina-110",
                    variants = listOf(
                        SeedVariant("Drum", 71354.0, "115.45 cc • ComforTec • Nitrox", listOf(
                            SeedColour("Ebony Black Blue", "#111827"),
                            SeedColour("Cocktail Wine Red", "#881337")
                        )),
                        SeedVariant("ABS", 80774.0, "115.45 cc • Front Disc • ABS", listOf(
                            SeedColour("Ebony Black", "#111827"),
                            SeedColour("Saffire Blue", "#1E40AF")
                        ))
                    )
                ),
                SeedModel(
                    name = "Freedom 125",
                    vehicleType = "Motorcycle",
                    fuelCategory = FuelCategory.CNG_PETROL,
                    officialProductUrl = "https://www.bajajauto.com/bikes/freedom/freedom-125",
                    variants = listOf(
                        SeedVariant("NG04 Drum", 89997.0, "125 cc • World's First CNG+Petrol Bike", listOf(
                            SeedColour("Pewter Grey Yellow", "#64748B"),
                            SeedColour("Ebony Black Red", "#18181B")
                        )),
                        SeedVariant("NG04 Disc LED", 109997.0, "125 cc • LED Headlamp • Bluetooth", listOf(
                            SeedColour("Caribbean Blue", "#0284C7"),
                            SeedColour("Racing Red", "#DC2626"),
                            SeedColour("Cyber White", "#F8FAFC")
                        ))
                    )
                ),
                SeedModel(
                    name = "Pulsar 125",
                    vehicleType = "Motorcycle",
                    fuelCategory = FuelCategory.PETROL,
                    officialProductUrl = "https://www.bajajauto.com/bikes/pulsar/pulsar-125",
                    variants = listOf(
                        SeedVariant("Neon Single Seat", 81843.0, "124.4 cc • 11.8 PS • 5-Speed", listOf(
                            SeedColour("Black Silver", "#18181B"),
                            SeedColour("Black Solar Red", "#991B1B")
                        )),
                        SeedVariant("Carbon Fibre Split Seat", 92883.0, "124.4 cc • Carbon Graphics • Digital Console", listOf(
                            SeedColour("Black Blue", "#1E3A8A"),
                            SeedColour("Black Red", "#B91C1C")
                        ))
                    )
                ),
                SeedModel(
                    name = "Pulsar N160",
                    vehicleType = "Motorcycle",
                    fuelCategory = FuelCategory.PETROL,
                    officialProductUrl = "https://www.bajajauto.com/bikes/pulsar/pulsar-n160",
                    variants = listOf(
                        SeedVariant("Single Channel ABS", 122974.0, "164.82 cc • Bi-Functional LED Projector", listOf(
                            SeedColour("Brooklyn Black", "#0F172A"),
                            SeedColour("Polar Sky Blue", "#0284C7")
                        )),
                        SeedVariant("Dual Channel ABS USD", 139693.0, "164.82 cc • USD Forks • Turn-by-Turn Nav", listOf(
                            SeedColour("Pearl Metallic White", "#F8FAFC"),
                            SeedColour("Glossy Racing Red", "#DC2626"),
                            SeedColour("Brooklyn Black", "#0F172A")
                        ))
                    )
                ),
                SeedModel(
                    name = "Pulsar NS200",
                    vehicleType = "Motorcycle",
                    fuelCategory = FuelCategory.PETROL,
                    officialProductUrl = "https://www.bajajauto.com/bikes/pulsar/pulsar-ns200",
                    variants = listOf(
                        SeedVariant("Dual ABS USD", 158976.0, "199.5 cc • Liquid-Cooled • 24.5 PS", listOf(
                            SeedColour("Glossy Ebony Black", "#111827"),
                            SeedColour("Metallic Pearl White", "#F8FAFC"),
                            SeedColour("Cocktail Wine Red", "#991B1B"),
                            SeedColour("Pewter Grey", "#64748B")
                        ))
                    )
                )
            )
        ),
        SeedManufacturer(
            name = "Suzuki",
            country = "Japan / India",
            hasPetrol = true,
            hasElectric = false,
            officialWebsite = "https://www.suzukimotorcycle.co.in",
            sortOrder = 5,
            models = listOf(
                SeedModel(
                    name = "Access 125",
                    vehicleType = "Scooter",
                    fuelCategory = FuelCategory.PETROL,
                    officialProductUrl = "https://www.suzukimotorcycle.co.in/product-details/all-new-access-125",
                    variants = listOf(
                        SeedVariant("Drum Alloy", 81700.0, "124 cc • SEP Engine • External Fuel Fill", listOf(
                            SeedColour("Pearl Mirage White", "#F8FAFC"),
                            SeedColour("Metallic Matte Platinum Silver", "#94A3B8"),
                            SeedColour("Metallic Matte Black", "#18181B")
                        )),
                        SeedVariant("Ride Connect Disc", 93300.0, "124 cc • Bluetooth Turn-by-Turn • Disc", listOf(
                            SeedColour("Solid Ice Green", "#6EE7B7"),
                            SeedColour("Pearl Shining Beige", "#D6D3D1"),
                            SeedColour("Metallic Royal Bronze", "#78350F")
                        ))
                    )
                ),
                SeedModel(
                    name = "Burgman Street 125",
                    vehicleType = "Scooter",
                    fuelCategory = FuelCategory.PETROL,
                    officialProductUrl = "https://www.suzukimotorcycle.co.in/product-details/burgman-street",
                    variants = listOf(
                        SeedVariant("Ride Connect", 98300.0, "124 cc • Maxi-Scooter Ergonomics", listOf(
                            SeedColour("Metallic Matte Shadow Green", "#14532D"),
                            SeedColour("Pearl Mirage White", "#F8FAFC"),
                            SeedColour("Metallic Matte Black", "#111827")
                        )),
                        SeedVariant("EX", 115200.0, "124 cc • Silent Start • 12-inch Rear Wheel", listOf(
                            SeedColour("Metallic Matte Platinum Silver", "#94A3B8"),
                            SeedColour("Metallic Royal Bronze", "#78350F")
                        ))
                    )
                ),
                SeedModel(
                    name = "Gixxer SF 150",
                    vehicleType = "Motorcycle",
                    fuelCategory = FuelCategory.PETROL,
                    officialProductUrl = "https://www.suzukimotorcycle.co.in/product-details/gixxer-sf",
                    variants = listOf(
                        SeedVariant("Ride Connect ABS", 145900.0, "155 cc • Full Faired • Single ABS", listOf(
                            SeedColour("Metallic Triton Blue", "#1D4ED8"),
                            SeedColour("Glass Sparkle Black", "#111827")
                        ))
                    )
                )
            )
        ),
        SeedManufacturer(
            name = "Yamaha",
            country = "Japan / India",
            hasPetrol = true,
            hasElectric = false,
            officialWebsite = "https://www.yamaha-motor-india.com",
            sortOrder = 6,
            models = listOf(
                SeedModel(
                    name = "FZ-S FI V4",
                    vehicleType = "Motorcycle",
                    fuelCategory = FuelCategory.PETROL,
                    officialProductUrl = "https://www.yamaha-motor-india.com/yamaha-fzs-fi-v4.html",
                    variants = listOf(
                        SeedVariant("DLX Traction Control", 130200.0, "149 cc • TCS • LED Headlamp • Y-Connect", listOf(
                            SeedColour("Racing Blue", "#1D4ED8"),
                            SeedColour("Majesty Red", "#991B1B"),
                            SeedColour("Ice Fluo Vermillion", "#E2E8F0"),
                            SeedColour("Metallic Black", "#111827")
                        ))
                    )
                ),
                SeedModel(
                    name = "MT-15 V2",
                    vehicleType = "Motorcycle",
                    fuelCategory = FuelCategory.PETROL,
                    officialProductUrl = "https://www.yamaha-motor-india.com/yamaha-mt-15-v2.html",
                    variants = listOf(
                        SeedVariant("DLX Dual ABS", 173200.0, "155 cc • VVA Liquid-Cooled • USD Forks", listOf(
                            SeedColour("Cyan Storm", "#06B6D4"),
                            SeedColour("Racing Blue", "#1D4ED8"),
                            SeedColour("Metallic Black", "#111827"),
                            SeedColour("Ice Fluo Vermillion", "#E2E8F0")
                        ))
                    )
                ),
                SeedModel(
                    name = "R15 V4",
                    vehicleType = "Motorcycle",
                    fuelCategory = FuelCategory.PETROL,
                    officialProductUrl = "https://www.yamaha-motor-india.com/yamaha-r15-v4.html",
                    variants = listOf(
                        SeedVariant("Standard", 183600.0, "155 cc • VVA • Assist & Slipper Clutch", listOf(
                            SeedColour("Racing Blue", "#1D4ED8"),
                            SeedColour("Intensity White", "#F8FAFC"),
                            SeedColour("Dark Knight", "#111827")
                        )),
                        SeedVariant("R15M", 197900.0, "155 cc • Colour TFT • Quickshifter", listOf(
                            SeedColour("Metallic Grey", "#64748B")
                        ))
                    )
                ),
                SeedModel(
                    name = "Fascino 125 Fi Hybrid",
                    vehicleType = "Scooter",
                    fuelCategory = FuelCategory.PETROL,
                    officialProductUrl = "https://www.yamaha-motor-india.com/yamaha-fascino-125-fi-new.html",
                    variants = listOf(
                        SeedVariant("Drum", 79990.0, "125 cc • Smart Motor Generator Hybrid", listOf(
                            SeedColour("Cyan Blue", "#0891B2"),
                            SeedColour("Vivid Red", "#DC2626"),
                            SeedColour("Cool Blue Metallic", "#1E40AF")
                        )),
                        SeedVariant("Disc S", 94330.0, "125 cc • Y-Connect • Disc", listOf(
                            SeedColour("Matte Black", "#111827"),
                            SeedColour("Dark Matte Blue", "#1E3A8A")
                        ))
                    )
                ),
                SeedModel(
                    name = "Aerox 155",
                    vehicleType = "Scooter",
                    fuelCategory = FuelCategory.PETROL,
                    officialProductUrl = "https://www.yamaha-motor-india.com/yamaha-aerox155.html",
                    variants = listOf(
                        SeedVariant("Version S Smart Key", 150600.0, "155 cc • Liquid-Cooled VVA • Traction Control", listOf(
                            SeedColour("Racing Blue", "#1D4ED8"),
                            SeedColour("Silver", "#94A3B8")
                        ))
                    )
                )
            )
        ),
        SeedManufacturer(
            name = "Royal Enfield",
            hasPetrol = true,
            hasElectric = false,
            officialWebsite = "https://www.royalenfield.com/in/en/home/",
            sortOrder = 7,
            models = listOf(
                SeedModel(
                    name = "Hunter 350",
                    vehicleType = "Motorcycle",
                    fuelCategory = FuelCategory.PETROL,
                    officialProductUrl = "https://www.royalenfield.com/in/en/motorcycles/hunter-350/",
                    variants = listOf(
                        SeedVariant("Retro Factory", 149900.0, "349 cc • J-Series • Spoke Wheels", listOf(
                            SeedColour("Factory Black", "#111827")
                        )),
                        SeedVariant("Metro Dapper", 169656.0, "349 cc • Dual-Channel ABS • Alloy Wheels", listOf(
                            SeedColour("Dapper White", "#F8FAFC"),
                            SeedColour("Dapper Grey", "#64748B"),
                            SeedColour("Dapper Green", "#166534"),
                            SeedColour("Dapper Orange", "#EA580C")
                        )),
                        SeedVariant("Metro Rebel", 174655.0, "349 cc • Dual-Tone • Dual ABS", listOf(
                            SeedColour("Rebel Blue", "#1E40AF"),
                            SeedColour("Rebel Red", "#991B1B"),
                            SeedColour("Rebel Black", "#0F172A")
                        ))
                    )
                ),
                SeedModel(
                    name = "Classic 350",
                    vehicleType = "Motorcycle",
                    fuelCategory = FuelCategory.PETROL,
                    officialProductUrl = "https://www.royalenfield.com/in/en/motorcycles/classic-350/",
                    variants = listOf(
                        SeedVariant("Heritage", 193080.0, "349 cc • LED Headlamp • Gear Position", listOf(
                            SeedColour("Madras Red", "#991B1B"),
                            SeedColour("Jodhpur Blue", "#1D4ED8")
                        )),
                        SeedVariant("Signals / Dark", 225000.0, "349 cc • Dual-Channel ABS • Alloy/Spoke", listOf(
                            SeedColour("Stealth Black", "#111827"),
                            SeedColour("Gun Grey", "#475569"),
                            SeedColour("Commando Sand", "#A8A29E")
                        )),
                        SeedVariant("Chrome Emerald", 230000.0, "349 cc • Tripper Pod • Dual ABS", listOf(
                            SeedColour("Emerald Green", "#065F46")
                        ))
                    )
                ),
                SeedModel(
                    name = "Bullet 350",
                    vehicleType = "Motorcycle",
                    fuelCategory = FuelCategory.PETROL,
                    officialProductUrl = "https://www.royalenfield.com/in/en/motorcycles/bullet-350/",
                    variants = listOf(
                        SeedVariant("Military", 173562.0, "349 cc • Single-Channel ABS", listOf(
                            SeedColour("Military Black", "#18181B"),
                            SeedColour("Military Red", "#991B1B")
                        )),
                        SeedVariant("Standard", 197436.0, "349 cc • Hand-Painted Pinstripes • Dual ABS", listOf(
                            SeedColour("Standard Black", "#111827"),
                            SeedColour("Standard Maroon", "#7F1D1D")
                        ))
                    )
                ),
                SeedModel(
                    name = "Himalayan 450",
                    vehicleType = "Motorcycle",
                    fuelCategory = FuelCategory.PETROL,
                    officialProductUrl = "https://www.royalenfield.com/in/en/motorcycles/himalayan/",
                    variants = listOf(
                        SeedVariant("Base", 285000.0, "452 cc • Sherpa Liquid-Cooled • 40 PS", listOf(
                            SeedColour("Kaza Brown", "#78350F")
                        )),
                        SeedVariant("Pass / Summit", 298000.0, "452 cc • Google Maps Tripper Dash", listOf(
                            SeedColour("Kamet White", "#F8FAFC"),
                            SeedColour("Hanle Black", "#111827")
                        ))
                    )
                ),
                SeedModel(
                    name = "Classic 500",
                    vehicleType = "Motorcycle",
                    fuelCategory = FuelCategory.PETROL,
                    officialProductUrl = "https://www.royalenfield.com",
                    variants = listOf(
                        SeedVariant("UCE 500 (Discontinued)", 215000.0, "499 cc • Discontinued Model", listOf(
                            SeedColour("Desert Storm", "#C2B280")
                        ), AvailabilityStatus.DISCONTINUED)
                    ),
                    status = AvailabilityStatus.DISCONTINUED
                )
            )
        ),
        SeedManufacturer(
            name = "KTM",
            country = "Austria / India",
            hasPetrol = true,
            hasElectric = false,
            officialWebsite = "https://www.ktmindia.com",
            sortOrder = 8,
            models = listOf(
                SeedModel(
                    name = "200 Duke",
                    vehicleType = "Motorcycle",
                    fuelCategory = FuelCategory.PETROL,
                    officialProductUrl = "https://www.ktmindia.com/ktm-bikes/naked-bike/ktm-200-duke",
                    variants = listOf(
                        SeedVariant("TFT Dual ABS", 203412.0, "199.5 cc • 25 PS • 5-inch TFT", listOf(
                            SeedColour("Electronic Orange", "#EA580C"),
                            SeedColour("Dark Galvano", "#1E293B")
                        ))
                    )
                ),
                SeedModel(
                    name = "250 Duke",
                    vehicleType = "Motorcycle",
                    fuelCategory = FuelCategory.PETROL,
                    officialProductUrl = "https://www.ktmindia.com/ktm-bikes/naked-bike/ktm-250-duke",
                    variants = listOf(
                        SeedVariant("Gen-3 Quickshifter+", 245115.0, "249 cc • 31 PS • Ride-by-Wire", listOf(
                            SeedColour("Ceramic White", "#F8FAFC"),
                            SeedColour("Atlantic Blue", "#1E40AF"),
                            SeedColour("Ebony Black", "#111827")
                        ))
                    )
                ),
                SeedModel(
                    name = "390 Duke",
                    vehicleType = "Motorcycle",
                    fuelCategory = FuelCategory.PETROL,
                    officialProductUrl = "https://www.ktmindia.com/ktm-bikes/naked-bike/ktm-390-duke",
                    variants = listOf(
                        SeedVariant("Gen-3", 313136.0, "398.6 cc • 46 PS • Cornering ABS", listOf(
                            SeedColour("Electronic Orange", "#EA580C"),
                            SeedColour("Atlantic Blue", "#1E40AF")
                        ))
                    )
                )
            )
        ),
        SeedManufacturer(
            name = "Triumph",
            country = "UK / India",
            hasPetrol = true,
            hasElectric = false,
            officialWebsite = "https://www.triumphmotorcycles.in",
            sortOrder = 9,
            models = listOf(
                SeedModel(
                    name = "Speed T4",
                    vehicleType = "Motorcycle",
                    fuelCategory = FuelCategory.PETROL,
                    officialProductUrl = "https://www.triumphmotorcycles.in/motorcycles/classic/speed-t4",
                    variants = listOf(
                        SeedVariant("Standard", 199000.0, "398.15 cc • 31 PS • Dual ABS", listOf(
                            SeedColour("Metallic White", "#F8FAFC"),
                            SeedColour("Phantom Black", "#111827"),
                            SeedColour("Cocktail Wine Red", "#881337")
                        ))
                    )
                ),
                SeedModel(
                    name = "Speed 400",
                    vehicleType = "Motorcycle",
                    fuelCategory = FuelCategory.PETROL,
                    officialProductUrl = "https://www.triumphmotorcycles.in/motorcycles/classic/speed-400",
                    variants = listOf(
                        SeedVariant("MY25", 240000.0, "398.15 cc • 40 PS • USD Forks", listOf(
                            SeedColour("Racing Yellow", "#EAB308"),
                            SeedColour("Pearl Metallic White", "#F8FAFC"),
                            SeedColour("Racing Red", "#B91C1C"),
                            SeedColour("Phantom Black", "#111827")
                        ))
                    )
                ),
                SeedModel(
                    name = "Scrambler 400 X",
                    vehicleType = "Motorcycle",
                    fuelCategory = FuelCategory.PETROL,
                    officialProductUrl = "https://www.triumphmotorcycles.in/motorcycles/classic/scrambler-400-x",
                    variants = listOf(
                        SeedVariant("Standard", 264496.0, "398.15 cc • 19-inch Front Wheel • Switchable ABS", listOf(
                            SeedColour("Matt Khaki Green", "#3F6212"),
                            SeedColour("Carnival Red", "#991B1B"),
                            SeedColour("Phantom Black", "#111827")
                        ))
                    )
                )
            )
        ),
        SeedManufacturer(
            name = "BMW Motorrad",
            country = "Germany / India",
            hasPetrol = true,
            hasElectric = false,
            officialWebsite = "https://www.bmw-motorrad.in",
            sortOrder = 10,
            models = listOf(
                SeedModel(
                    name = "G 310 R",
                    vehicleType = "Motorcycle",
                    fuelCategory = FuelCategory.PETROL,
                    officialProductUrl = "https://www.bmw-motorrad.in/en/models/roadster/g310r.html",
                    variants = listOf(
                        SeedVariant("Standard", 290000.0, "313 cc • 34 hp • Ride-by-Wire", listOf(
                            SeedColour("Cosmic Black", "#111827"),
                            SeedColour("Racing Blue Metallic", "#1D4ED8"),
                            SeedColour("Polar White", "#F8FAFC")
                        ))
                    )
                ),
                SeedModel(
                    name = "G 310 RR",
                    vehicleType = "Motorcycle",
                    fuelCategory = FuelCategory.PETROL,
                    officialProductUrl = "https://www.bmw-motorrad.in/en/models/sport/g310rr.html",
                    variants = listOf(
                        SeedVariant("Standard", 305000.0, "313 cc • 4 Ride Modes • TFT", listOf(
                            SeedColour("Cosmic Black", "#111827"),
                            SeedColour("Style Sport White", "#F1F5F9")
                        ))
                    )
                ),
                SeedModel(
                    name = "G 310 GS",
                    vehicleType = "Motorcycle",
                    fuelCategory = FuelCategory.PETROL,
                    officialProductUrl = "https://www.bmw-motorrad.in/en/models/adventure/g310gs.html",
                    variants = listOf(
                        SeedVariant("Adventure", 330000.0, "313 cc • Long-Travel Suspension • Dual ABS", listOf(
                            SeedColour("Kalamata Dark Gold", "#78350F"),
                            SeedColour("Rallye Racing Blue", "#1D4ED8")
                        ))
                    )
                )
            )
        ),
        SeedManufacturer(
            name = "Jawa",
            hasPetrol = true,
            hasElectric = false,
            officialWebsite = "https://www.jawamotorcycles.com",
            sortOrder = 11,
            models = listOf(
                SeedModel(
                    name = "Jawa 350",
                    vehicleType = "Motorcycle",
                    fuelCategory = FuelCategory.PETROL,
                    officialProductUrl = "https://www.jawamotorcycles.com/motorcycles/jawa-350",
                    variants = listOf(
                        SeedVariant("Spoke Dual ABS", 198950.0, "334 cc • Liquid-Cooled • Slipper Clutch", listOf(
                            SeedColour("Maroon", "#7F1D1D"),
                            SeedColour("Black", "#111827"),
                            SeedColour("Mystique Orange", "#C2410C")
                        )),
                        SeedVariant("Alloy Dual ABS", 208950.0, "334 cc • Tubeless Alloy Wheels", listOf(
                            SeedColour("Obsidian Black", "#0F172A"),
                            SeedColour("Deep Forest", "#14532D")
                        ))
                    )
                ),
                SeedModel(
                    name = "Jawa 42 FJ",
                    vehicleType = "Motorcycle",
                    fuelCategory = FuelCategory.PETROL,
                    officialProductUrl = "https://www.jawamotorcycles.com/motorcycles/42-fj",
                    variants = listOf(
                        SeedVariant("350 Alloy", 210142.0, "334 cc • 29.1 PS • Brushed Aluminium Tank", listOf(
                            SeedColour("Aurora Green Matte", "#166534"),
                            SeedColour("Cosmo Blue Matte", "#1E40AF"),
                            SeedColour("Deep Black", "#111827")
                        ))
                    )
                )
            )
        ),
        SeedManufacturer(
            name = "Yezdi",
            hasPetrol = true,
            hasElectric = false,
            officialWebsite = "https://www.yezdi.com",
            sortOrder = 12,
            models = listOf(
                SeedModel(
                    name = "Roadster",
                    vehicleType = "Motorcycle",
                    fuelCategory = FuelCategory.PETROL,
                    officialProductUrl = "https://www.yezdi.com/motorcycles/roadster",
                    variants = listOf(
                        SeedVariant("Dark", 206142.0, "334 cc • Dual-Channel ABS • 6-Speed", listOf(
                            SeedColour("Smoke Grey", "#475569"),
                            SeedColour("Inferno Red", "#991B1B"),
                            SeedColour("Hunter Green", "#14532D")
                        ))
                    )
                ),
                SeedModel(
                    name = "Adventure",
                    vehicleType = "Motorcycle",
                    fuelCategory = FuelCategory.PETROL,
                    officialProductUrl = "https://www.yezdi.com/motorcycles/adventure",
                    variants = listOf(
                        SeedVariant("Tornado Dual ABS", 209900.0, "334 cc • 220mm Ground Clearance • 3 ABS Modes", listOf(
                            SeedColour("Tornado Black", "#111827"),
                            SeedColour("Magnite Maroon", "#7F1D1D"),
                            SeedColour("Glacier White", "#F8FAFC")
                        ))
                    )
                )
            )
        ),
        SeedManufacturer(
            name = "Aprilia",
            country = "Italy / India",
            hasPetrol = true,
            hasElectric = false,
            officialWebsite = "https://www.apriliaindia.com",
            sortOrder = 13,
            models = listOf(
                SeedModel(
                    name = "SR 160",
                    vehicleType = "Scooter",
                    fuelCategory = FuelCategory.PETROL,
                    officialProductUrl = "https://www.apriliaindia.com/aprilia-sr-160",
                    variants = listOf(
                        SeedVariant("Standard ABS", 132000.0, "160.03 cc • 14-inch Wheels • LED Headlamp", listOf(
                            SeedColour("Glossy Red", "#DC2626"),
                            SeedColour("Matte Black", "#111827"),
                            SeedColour("White", "#F8FAFC")
                        ))
                    )
                ),
                SeedModel(
                    name = "RS 457",
                    vehicleType = "Motorcycle",
                    fuelCategory = FuelCategory.PETROL,
                    officialProductUrl = "https://www.apriliaindia.com/aprilia-rs-457",
                    variants = listOf(
                        SeedVariant("Twin Cylinder", 410000.0, "457 cc • 47.6 PS • Aluminium Twin-Spar", listOf(
                            SeedColour("Racing Stripes", "#DC2626"),
                            SeedColour("Prismatic Dark", "#1E293B"),
                            SeedColour("Opalescent Light", "#E2E8F0")
                        ))
                    )
                )
            )
        ),
        SeedManufacturer(
            name = "Vespa",
            country = "Italy / India",
            hasPetrol = true,
            hasElectric = false,
            officialWebsite = "https://www.vespaindia.com",
            sortOrder = 14,
            models = listOf(
                SeedModel(
                    name = "VXL 125",
                    vehicleType = "Scooter",
                    fuelCategory = FuelCategory.PETROL,
                    officialProductUrl = "https://www.vespaindia.com/vespa-vxl-125",
                    variants = listOf(
                        SeedVariant("Monocoque CBS", 132000.0, "124.45 cc • Full Steel Body • LED", listOf(
                            SeedColour("Vibrant Yellow", "#EAB308"),
                            SeedColour("Pearl White", "#F8FAFC"),
                            SeedColour("Azure Blue", "#0284C7")
                        ))
                    )
                ),
                SeedModel(
                    name = "SXL 150",
                    vehicleType = "Scooter",
                    fuelCategory = FuelCategory.PETROL,
                    officialProductUrl = "https://www.vespaindia.com/vespa-sxl-150",
                    variants = listOf(
                        SeedVariant("ABS", 149000.0, "149.5 cc • Single-Channel ABS", listOf(
                            SeedColour("Matt Red Dragon", "#991B1B"),
                            SeedColour("Matt Black", "#111827"),
                            SeedColour("Midnight Blue", "#1E3A8A")
                        ))
                    )
                )
            )
        ),
        SeedManufacturer(
            name = "Harley-Davidson",
            country = "USA / India",
            hasPetrol = true,
            hasElectric = false,
            officialWebsite = "https://www.harley-davidson.com/in/en/index.html",
            sortOrder = 24,
            models = listOf(
                SeedModel(
                    name = "X440",
                    vehicleType = "Motorcycle",
                    fuelCategory = FuelCategory.PETROL,
                    officialProductUrl = "https://www.harley-davidson.com/in/en/motorcycles/x-440.html",
                    variants = listOf(
                        SeedVariant("Denim", 239500.0, "440 cc • Oil-Cooled • Dual ABS", listOf(
                            SeedColour("Mustard Denim", "#CA8A04")
                        )),
                        SeedVariant("S", 279500.0, "440 cc • Diamond-Cut Alloys • TFT Connect", listOf(
                            SeedColour("Matte Black", "#111827"),
                            SeedColour("Baja Orange", "#EA580C")
                        ))
                    )
                )
            )
        ),
        SeedManufacturer(
            name = "Kawasaki",
            country = "Japan / India",
            hasPetrol = true,
            hasElectric = false,
            officialWebsite = "https://kawasaki-india.com",
            sortOrder = 25,
            models = listOf(
                SeedModel(
                    name = "Ninja 300",
                    vehicleType = "Motorcycle",
                    fuelCategory = FuelCategory.PETROL,
                    officialProductUrl = "https://kawasaki-india.com/bikes/ninja-300/",
                    variants = listOf(
                        SeedVariant("Dual ABS", 343000.0, "296 cc Parallel-Twin • 39 PS", listOf(
                            SeedColour("Lime Green", "#65A30D"),
                            SeedColour("Candy Lime Green", "#4D7C0F"),
                            SeedColour("Metallic Moondust Grey", "#64748B")
                        ))
                    )
                )
            )
        )
    )

    private fun electricManufacturers(): List<SeedManufacturer> = listOf(
        SeedManufacturer(
            name = "Ather",
            hasPetrol = false,
            hasElectric = true,
            officialWebsite = "https://www.atherenergy.com",
            sortOrder = 15,
            models = listOf(
                SeedModel(
                    name = "Rizta",
                    vehicleType = "EV Scooter",
                    fuelCategory = FuelCategory.ELECTRIC,
                    officialProductUrl = "https://www.atherenergy.com/rizta",
                    variants = listOf(
                        SeedVariant("S (2.9 kWh)", 109999.0, "2.9 kWh • 123 km IDC • SkidControl", listOf(
                            SeedColour("Siachen White", "#F8FAFC"),
                            SeedColour("Deccan Grey", "#475569"),
                            SeedColour("Pangong Blue", "#0284C7")
                        )),
                        SeedVariant("Z (2.9 kWh)", 124999.0, "2.9 kWh • 7-inch TFT • MagicTwist", listOf(
                            SeedColour("Alphonso Yellow", "#EAB308"),
                            SeedColour("Terracotta Red", "#B91C1C"),
                            SeedColour("Cardamom Green", "#15803D")
                        )),
                        SeedVariant("Z (3.7 kWh)", 144999.0, "3.7 kWh • 159 km IDC • 56L Storage", listOf(
                            SeedColour("Pangong Blue", "#0284C7"),
                            SeedColour("Deccan Grey", "#475569")
                        ))
                    )
                ),
                SeedModel(
                    name = "450X",
                    vehicleType = "EV Scooter",
                    fuelCategory = FuelCategory.ELECTRIC,
                    officialProductUrl = "https://www.atherenergy.com/450x",
                    variants = listOf(
                        SeedVariant("2.9 kWh", 140599.0, "2.9 kWh • 90 km/h • 111 km IDC", listOf(
                            SeedColour("Space Grey", "#4B5563"),
                            SeedColour("Cosmic Black", "#111827"),
                            SeedColour("True Red", "#DC2626")
                        )),
                        SeedVariant("3.7 kWh", 154999.0, "3.7 kWh • 150 km IDC • Google Maps Dash", listOf(
                            SeedColour("Lunar Grey", "#94A3B8"),
                            SeedColour("Still White", "#F8FAFC"),
                            SeedColour("Salt Green", "#6EE7B7")
                        ))
                    )
                ),
                SeedModel(
                    name = "450S",
                    vehicleType = "EV Scooter",
                    fuelCategory = FuelCategory.ELECTRIC,
                    officialProductUrl = "https://www.atherenergy.com/450s",
                    variants = listOf(
                        SeedVariant("2.9 kWh", 115599.0, "2.9 kWh • 115 km IDC • DeepView Display", listOf(
                            SeedColour("Still White", "#F8FAFC"),
                            SeedColour("Space Grey", "#4B5563"),
                            SeedColour("Cosmic Black", "#111827")
                        ))
                    )
                )
            )
        ),
        SeedManufacturer(
            name = "TVS Electric",
            hasPetrol = false,
            hasElectric = true,
            officialWebsite = "https://www.tvsmotor.com/electric-scooters/tvs-iqube",
            sortOrder = 16,
            models = listOf(
                SeedModel(
                    name = "iQube",
                    vehicleType = "EV Scooter",
                    fuelCategory = FuelCategory.ELECTRIC,
                    officialProductUrl = "https://www.tvsmotor.com/electric-scooters/tvs-iqube",
                    variants = listOf(
                        SeedVariant("2.2 kWh", 107299.0, "2.2 kWh • 75 km Real Range • Fast Charge", listOf(
                            SeedColour("Walnut Brown", "#78350F"),
                            SeedColour("Pearl White", "#F8FAFC")
                        )),
                        SeedVariant("3.4 kWh", 136628.0, "3.4 kWh • 100 km Real Range • 5-inch TFT", listOf(
                            SeedColour("Titanium Grey Glossy", "#64748B"),
                            SeedColour("Shining Red", "#DC2626"),
                            SeedColour("Pearl White", "#F8FAFC")
                        ))
                    )
                ),
                SeedModel(
                    name = "iQube S",
                    vehicleType = "EV Scooter",
                    fuelCategory = FuelCategory.ELECTRIC,
                    officialProductUrl = "https://www.tvsmotor.com/electric-scooters/tvs-iqube",
                    variants = listOf(
                        SeedVariant("3.4 kWh", 146422.0, "3.4 kWh • 7-inch TFT • 32L Storage", listOf(
                            SeedColour("Copper Bronze Matte", "#92400E"),
                            SeedColour("Mercury Grey", "#6B7280"),
                            SeedColour("Mint Blue", "#0EA5E9")
                        ))
                    )
                ),
                SeedModel(
                    name = "iQube ST",
                    vehicleType = "EV Scooter",
                    fuelCategory = FuelCategory.ELECTRIC,
                    officialProductUrl = "https://www.tvsmotor.com/electric-scooters/tvs-iqube",
                    variants = listOf(
                        SeedVariant("5.1 kWh", 185373.0, "5.1 kWh • 150 km Real Range • Touchscreen", listOf(
                            SeedColour("Coral Sand Satin", "#D6D3D1"),
                            SeedColour("Starlight Blue", "#1E40AF")
                        ))
                    )
                )
            )
        ),
        SeedManufacturer(
            name = "Bajaj Chetak",
            hasPetrol = false,
            hasElectric = true,
            officialWebsite = "https://www.chetak.com",
            sortOrder = 17,
            models = listOf(
                SeedModel(
                    name = "Chetak 2903",
                    vehicleType = "EV Scooter",
                    fuelCategory = FuelCategory.ELECTRIC,
                    officialProductUrl = "https://www.chetak.com",
                    variants = listOf(
                        SeedVariant("2.9 kWh Metal Body", 95998.0, "2.9 kWh • 123 km Range • Steel Body", listOf(
                            SeedColour("Ebony Black", "#111827"),
                            SeedColour("Cyber White", "#F8FAFC"),
                            SeedColour("Racing Red", "#DC2626"),
                            SeedColour("Azure Blue", "#0284C7")
                        ))
                    )
                ),
                SeedModel(
                    name = "Chetak 3501",
                    vehicleType = "EV Scooter",
                    fuelCategory = FuelCategory.ELECTRIC,
                    officialProductUrl = "https://www.chetak.com",
                    variants = listOf(
                        SeedVariant("3.5 kWh TecPac", 127243.0, "3.5 kWh • 153 km Range • 35L Boot", listOf(
                            SeedColour("Brooklyn Black", "#0F172A"),
                            SeedColour("Pista Green", "#84CC16"),
                            SeedColour("Hazelnut", "#92400E"),
                            SeedColour("Indigo Metallic", "#1E3A8A")
                        ))
                    )
                )
            )
        ),
        SeedManufacturer(
            name = "Ola Electric",
            hasPetrol = false,
            hasElectric = true,
            officialWebsite = "https://www.olaelectric.com",
            sortOrder = 18,
            models = listOf(
                SeedModel(
                    name = "S1 X",
                    vehicleType = "EV Scooter",
                    fuelCategory = FuelCategory.ELECTRIC,
                    officialProductUrl = "https://www.olaelectric.com/s1-x",
                    variants = listOf(
                        SeedVariant("2 kWh", 74999.0, "2 kWh • 95 km IDC • Physical Key", listOf(
                            SeedColour("Red Velocity", "#DC2626"),
                            SeedColour("Midnight", "#111827"),
                            SeedColour("Porcelain White", "#F8FAFC")
                        )),
                        SeedVariant("3 kWh", 89999.0, "3 kWh • 151 km IDC • 90 km/h", listOf(
                            SeedColour("Stellar Blue", "#1D4ED8"),
                            SeedColour("Funk", "#EAB308"),
                            SeedColour("Vogue", "#64748B")
                        )),
                        SeedVariant("4 kWh", 101999.0, "4 kWh • 193 km IDC", listOf(
                            SeedColour("Midnight", "#111827"),
                            SeedColour("Porcelain White", "#F8FAFC")
                        ))
                    )
                ),
                SeedModel(
                    name = "S1 Pro",
                    vehicleType = "EV Scooter",
                    fuelCategory = FuelCategory.ELECTRIC,
                    officialProductUrl = "https://www.olaelectric.com/s1-pro",
                    variants = listOf(
                        SeedVariant("4 kWh Gen 2", 134999.0, "4 kWh • 195 km IDC • 120 km/h • Hyper Mode", listOf(
                            SeedColour("Jet Black", "#0F172A"),
                            SeedColour("Amethyst", "#7E22CE"),
                            SeedColour("Matte White", "#F1F5F9"),
                            SeedColour("Stellar Blue", "#1D4ED8")
                        ))
                    )
                )
            )
        ),
        SeedManufacturer(
            name = "Hero Vida",
            hasPetrol = false,
            hasElectric = true,
            officialWebsite = "https://www.vidaworld.com",
            sortOrder = 19,
            models = listOf(
                SeedModel(
                    name = "Vida V2",
                    vehicleType = "EV Scooter",
                    fuelCategory = FuelCategory.ELECTRIC,
                    officialProductUrl = "https://www.vidaworld.com",
                    variants = listOf(
                        SeedVariant("V2 Lite (2.2 kWh)", 96000.0, "2.2 kWh Removable • 94 km IDC", listOf(
                            SeedColour("Matte Abrax Orange", "#EA580C"),
                            SeedColour("Matte White", "#F8FAFC")
                        )),
                        SeedVariant("V2 Plus (3.44 kWh)", 115000.0, "3.44 kWh Dual Removable • 143 km IDC", listOf(
                            SeedColour("Matte Cyan", "#0891B2"),
                            SeedColour("Gloss Black", "#111827")
                        )),
                        SeedVariant("V2 Pro (3.94 kWh)", 135000.0, "3.94 kWh Dual Removable • 165 km IDC", listOf(
                            SeedColour("Matte Nexus Blue", "#1E40AF"),
                            SeedColour("Matte Abrax Orange", "#EA580C")
                        ))
                    )
                )
            )
        ),
        SeedManufacturer(
            name = "River",
            hasPetrol = false,
            hasElectric = true,
            officialWebsite = "https://www.rideriver.com",
            sortOrder = 20,
            models = listOf(
                SeedModel(
                    name = "Indie",
                    vehicleType = "EV Scooter",
                    fuelCategory = FuelCategory.ELECTRIC,
                    officialProductUrl = "https://www.rideriver.com/indie",
                    variants = listOf(
                        SeedVariant("Gen 2 (4 kWh)", 142999.0, "4 kWh • 161 km IDC • 55L Combined Storage", listOf(
                            SeedColour("Monsoon Blue", "#0284C7"),
                            SeedColour("Summer Red", "#DC2626"),
                            SeedColour("Spring Yellow", "#EAB308"),
                            SeedColour("Winter White", "#F8FAFC"),
                            SeedColour("Storm Grey", "#4B5563")
                        ))
                    )
                )
            )
        ),
        SeedManufacturer(
            name = "Revolt",
            hasPetrol = false,
            hasElectric = true,
            officialWebsite = "https://www.revoltmotors.com",
            sortOrder = 21,
            models = listOf(
                SeedModel(
                    name = "RV400",
                    vehicleType = "EV Motorcycle",
                    fuelCategory = FuelCategory.ELECTRIC,
                    officialProductUrl = "https://www.revoltmotors.com/rv400",
                    variants = listOf(
                        SeedVariant("Standard", 138750.0, "3.24 kWh Removable • 150 km Range", listOf(
                            SeedColour("Rebel Red", "#DC2626"),
                            SeedColour("Cosmic Black", "#111827"),
                            SeedColour("India Blue", "#1D4ED8"),
                            SeedColour("Mist Grey", "#64748B")
                        ))
                    )
                ),
                SeedModel(
                    name = "RV1",
                    vehicleType = "EV Motorcycle",
                    fuelCategory = FuelCategory.ELECTRIC,
                    officialProductUrl = "https://www.revoltmotors.com/rv1",
                    variants = listOf(
                        SeedVariant("2.2 kWh", 84990.0, "2.2 kWh • 100 km Range • Chain Drive", listOf(
                            SeedColour("Titan Red", "#B91C1C"),
                            SeedColour("Cosmic Black", "#111827")
                        )),
                        SeedVariant("RV1+ (3.24 kWh)", 99990.0, "3.24 kWh • 160 km Range • Fast Charger", listOf(
                            SeedColour("Neon Green", "#65A30D"),
                            SeedColour("Black Midnight", "#0F172A")
                        ))
                    )
                )
            )
        ),
        SeedManufacturer(
            name = "Ultraviolette",
            hasPetrol = false,
            hasElectric = true,
            officialWebsite = "https://www.ultraviolette.com",
            sortOrder = 22,
            models = listOf(
                SeedModel(
                    name = "F77 Mach 2",
                    vehicleType = "EV Motorcycle",
                    fuelCategory = FuelCategory.ELECTRIC,
                    officialProductUrl = "https://www.ultraviolette.com/f77",
                    variants = listOf(
                        SeedVariant("Standard (7.1 kWh)", 299000.0, "7.1 kWh • 211 km IDC • 155 km/h", listOf(
                            SeedColour("Laser Red", "#DC2626"),
                            SeedColour("Airstrike Blue", "#1D4ED8"),
                            SeedColour("Shadow Black", "#111827")
                        )),
                        SeedVariant("Recon (10.3 kWh)", 399000.0, "10.3 kWh • 323 km IDC • 40.2 hp", listOf(
                            SeedColour("Lightning Blue", "#0284C7"),
                            SeedColour("Cosmic White", "#F8FAFC"),
                            SeedColour("Supersonic Silver", "#94A3B8")
                        ))
                    )
                )
            )
        ),
        SeedManufacturer(
            name = "Simple Energy",
            hasPetrol = false,
            hasElectric = true,
            officialWebsite = "https://www.simpleenergy.in",
            sortOrder = 23,
            models = listOf(
                SeedModel(
                    name = "Simple One",
                    vehicleType = "EV Scooter",
                    fuelCategory = FuelCategory.ELECTRIC,
                    officialProductUrl = "https://www.simpleenergy.in/simple-one",
                    variants = listOf(
                        SeedVariant("5 kWh Gen 1.5", 166000.0, "5 kWh • 248 km IDC • 105 km/h", listOf(
                            SeedColour("Namma Red", "#DC2626"),
                            SeedColour("Brazen Black", "#111827"),
                            SeedColour("Azure Blue", "#0284C7"),
                            SeedColour("Grace White", "#F8FAFC")
                        ))
                    )
                )
            )
        )
    )
}
