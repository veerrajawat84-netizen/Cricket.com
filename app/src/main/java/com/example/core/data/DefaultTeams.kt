package com.example.core.data

import com.example.core.model.BatWood
import com.example.core.model.BattingHand
import com.example.core.model.BowlingStyle
import com.example.core.model.CricketPlayer
import com.example.core.model.CricketTeam
import com.example.core.model.HairStyle
import com.example.core.model.PlayerAppearance
import com.example.core.model.PlayerRole

object DefaultTeams {

    private fun makeSquad(
        prefix: String,
        names: List<String>,
        primaryAccent: Long,
        skinPalette: List<Long>
    ): List<CricketPlayer> {
        return names.mapIndexed { idx, name ->
            val role = when {
                idx <= 3 -> PlayerRole.BATSMAN
                idx == 4 -> PlayerRole.WICKETKEEPER
                idx in 5..6 -> PlayerRole.ALL_ROUNDER
                else -> PlayerRole.BOWLER
            }
            val batHand = if (idx == 1 || idx == 5 || idx == 9) BattingHand.LEFT else BattingHand.RIGHT
            val bowlStyle = when {
                idx == 6 -> BowlingStyle.OFF_SPIN
                idx == 8 -> BowlingStyle.LEG_SPIN
                idx == 9 -> BowlingStyle.MEDIUM
                else -> BowlingStyle.FAST
            }
            val batWood = BatWood.entries[idx % BatWood.entries.size]
            CricketPlayer(
                id = "${prefix}_p$idx",
                name = name,
                role = role,
                battingHand = batHand,
                bowlingStyle = bowlStyle,
                battingRating = when (role) {
                    PlayerRole.BATSMAN -> 88 - idx * 2
                    PlayerRole.WICKETKEEPER -> 83
                    PlayerRole.ALL_ROUNDER -> 80
                    PlayerRole.BOWLER -> 58 + (10 - idx) * 2
                }.coerceIn(52, 95),
                powerRating = when (role) {
                    PlayerRole.BATSMAN -> 85 - idx
                    PlayerRole.WICKETKEEPER -> 82
                    PlayerRole.ALL_ROUNDER -> 84
                    PlayerRole.BOWLER -> 60
                }.coerceIn(50, 94),
                bowlingRating = when (role) {
                    PlayerRole.BOWLER -> 88 - (idx - 7) * 2
                    PlayerRole.ALL_ROUNDER -> 81
                    else -> 54
                }.coerceIn(50, 95),
                fieldingRating = 78 + (idx % 4) * 3,
                appearance = PlayerAppearance(
                    skinToneHex = skinPalette[idx % skinPalette.size],
                    hairColorHex = if (idx % 3 == 0) 0xFF2B2118L else 0xFF151210L,
                    hairStyle = HairStyle.entries[idx % HairStyle.entries.size],
                    facePreset = idx % 4,
                    batWood = batWood,
                    shoeColorHex = if (idx % 2 == 0) 0xFFF8FAFC else primaryAccent,
                    gloveColorHex = 0xFFFFFFFFL,
                    jerseyAccentHex = primaryAccent
                )
            )
        }
    }

    private val southAsianSkins = listOf(0xFFC68652L, 0xFFB07144L, 0xFFD2996CL, 0xFF9C5F38L)
    private val fairSkins = listOf(0xFFE5B899L, 0xFFD9A684L, 0xFFECBFA2L, 0xFFCE946FL)
    private val mixedSkins = listOf(0xFF8D5524L, 0xFFC68652L, 0xFF6B3E26L, 0xFFE0AC86L)

    val internationalTeams: List<CricketTeam> = listOf(
        CricketTeam(
            id = "ind",
            name = "India XI",
            shortCode = "IND",
            primaryColorHex = 0xFF1D4ED8L,
            secondaryColorHex = 0xFF0F2B70L,
            accentColorHex = 0xFFF97316L,
            stadiumName = "Mumbai Oval Stadium",
            squad = makeSquad(
                "ind",
                listOf("Aarav Sharma", "Yash Verma", "Vikram Kohli", "Rohan Iyer", "Kabir Pant", "Dev Pandya", "Siddharth Jadeja", "Arjun Bumrah", "Kunal Kuldeep", "Pranav Siraj", "Nikhil Shami"),
                0xFFF97316L,
                southAsianSkins
            )
        ),
        CricketTeam(
            id = "aus",
            name = "Australia XI",
            shortCode = "AUS",
            primaryColorHex = 0xFFEAB308L,
            secondaryColorHex = 0xFF14532DL,
            accentColorHex = 0xFF16A34AL,
            stadiumName = "Melbourne Grand Bowl",
            squad = makeSquad(
                "aus",
                listOf("Lachlan Head", "Cooper Marsh", "Ethan Smith", "Liam Maxwell", "Mason Inglis", "Jack Green", "Noah Stoinis", "Dylan Cummins", "Oscar Zampa", "Lucas Starc", "Blake Hazlewood"),
                0xFF16A34AL,
                fairSkins
            )
        ),
        CricketTeam(
            id = "eng",
            name = "England XI",
            shortCode = "ENG",
            primaryColorHex = 0xFFDC2626L,
            secondaryColorHex = 0xFF1E3A8AL,
            accentColorHex = 0xFFF8FAFC,
            stadiumName = "London Heritage Ground",
            squad = makeSquad(
                "eng",
                listOf("Oliver Salt", "Harry Brook", "James Root", "Ben Stokes", "George Buttler", "Sam Curran", "Tom Ali", "Mark Wood", "Adil Rashid", "Chris Archer", "Reece Topley"),
                0xFFF8FAFC,
                fairSkins
            )
        ),
        CricketTeam(
            id = "rsa",
            name = "South Africa",
            shortCode = "RSA",
            primaryColorHex = 0xFF15803DL,
            secondaryColorHex = 0xFF052E16L,
            accentColorHex = 0xFFFACC15L,
            stadiumName = "Cape Horizon Arena",
            squad = makeSquad(
                "rsa",
                listOf("Quinton Reeves", "Aiden Markram", "David Miller", "Tristan Stubbs", "Heinrich Klaasen", "Marco Jansen", "Keshav Maharaj", "Kagiso Rabada", "Tabraiz Shamsi", "Anrich Nortje", "Lungi Ngidi"),
                0xFFFACC15L,
                mixedSkins
            )
        ),
        CricketTeam(
            id = "pak",
            name = "Pakistan XI",
            shortCode = "PAK",
            primaryColorHex = 0xFF047857L,
            secondaryColorHex = 0xFF064E3BL,
            accentColorHex = 0xFF86EFACL,
            stadiumName = "Lahore Crescent Park",
            squad = makeSquad(
                "pak",
                listOf("Fakhar Zaman", "Babar Azam", "Saim Ayub", "Salman Agha", "Rizwan Khan", "Shadab Khan", "Imad Wasim", "Shaheen Afridi", "Haris Rauf", "Naseem Shah", "Abrar Ahmed"),
                0xFF86EFACL,
                southAsianSkins
            )
        ),
        CricketTeam(
            id = "nzl",
            name = "New Zealand",
            shortCode = "NZL",
            primaryColorHex = 0xFF1E293BL,
            secondaryColorHex = 0xFF020617L,
            accentColorHex = 0xFF94A3B8L,
            stadiumName = "Auckland Harbour Oval",
            squad = makeSquad(
                "nzl",
                listOf("Devon Conway", "Finn Allen", "Kane Williamson", "Daryl Mitchell", "Glenn Phillips", "Rachin Ravindra", "Mitch Santner", "Trent Boult", "Ish Sodhi", "Matt Henry", "Lockie Ferguson"),
                0xFF94A3B8L,
                fairSkins
            )
        )
    )

    val iplTeams: List<CricketTeam> = listOf(
        CricketTeam(
            id = "ipl_mum",
            name = "Mumbai Titans",
            shortCode = "MUM",
            primaryColorHex = 0xFF0284C7L,
            secondaryColorHex = 0xFF0C4A6EL,
            accentColorHex = 0xFFF59E0BL,
            stadiumName = "Marine Drive Arena",
            isFranchise = true,
            squad = makeSquad(
                "mum",
                listOf("Rohan Verma", "Ishan Kishore", "Surya Yadav", "Tilak Nair", "Naman Dhir", "Hardik Singh", "Tim David", "Jaspreet Rao", "Piyush Chawla", "Akash Madhwal", "Gerald Coetzee"),
                0xFFF59E0BL,
                southAsianSkins
            )
        ),
        CricketTeam(
            id = "ipl_chn",
            name = "Chennai Lions",
            shortCode = "CHN",
            primaryColorHex = 0xFFFACC15L,
            secondaryColorHex = 0xFF854D0EL,
            accentColorHex = 0xFF1D4ED8L,
            stadiumName = "Coromandel Fortress",
            isFranchise = true,
            squad = makeSquad(
                "chn",
                listOf("Ruturaj Deshmukh", "Devon Sparks", "Ajinkya Rao", "Shivam Dube", "Mahendra Rao", "Ravindra Jadeja", "Moeen Ali", "Deepak Chahar", "Maheesh Spin", "Matheesha Pathi", "Tushar Deshpande"),
                0xFF1D4ED8L,
                southAsianSkins
            )
        ),
        CricketTeam(
            id = "ipl_blr",
            name = "Bengaluru Royals",
            shortCode = "BLR",
            primaryColorHex = 0xFFB91C1CL,
            secondaryColorHex = 0xFF111827L,
            accentColorHex = 0xFFF59E0BL,
            stadiumName = "Garden City Stadium",
            isFranchise = true,
            squad = makeSquad(
                "blr",
                listOf("Virat Kapoor", "Faf du Pless", "Rajat Patidar", "Glenn Max", "Dinesh Verma", "Cameron Green", "Will Jacks", "Mohd Siraj", "Karn Sharma", "Yash Dayal", "Lockie Dash"),
                0xFFF59E0BL,
                southAsianSkins
            )
        ),
        CricketTeam(
            id = "ipl_kol",
            name = "Kolkata Knights",
            shortCode = "KOL",
            primaryColorHex = 0xFF581C87L,
            secondaryColorHex = 0xFF2E1065L,
            accentColorHex = 0xFFF59E0BL,
            stadiumName = "Hooghly Grand Park",
            isFranchise = true,
            squad = makeSquad(
                "kol",
                listOf("Sunil Star", "Phil Salt", "Venkatesh Iyer", "Shreyas Iyer", "Rinku Singh", "Andre Russell", "Nitish Rana", "Varun Chakra", "Harshit Rana", "Mitchell Pace", "Vaibhav Arora"),
                0xFFF59E0BL,
                mixedSkins
            )
        ),
        CricketTeam(
            id = "ipl_hyd",
            name = "Hyderabad Eagles",
            shortCode = "HYD",
            primaryColorHex = 0xFFEA580CL,
            secondaryColorHex = 0xFF1C1917L,
            accentColorHex = 0xFFFACC15L,
            stadiumName = "Deccan Ridge Arena",
            isFranchise = true,
            squad = makeSquad(
                "hyd",
                listOf("Abhishek Sharma", "Travis Blaze", "Aiden Mark", "Heinrich Power", "Nitish Reddy", "Abdul Samad", "Shahbaz Ahmed", "Pat Leader", "Bhuvneshwar Kumar", "T Natarajan", "Mayank Markande"),
                0xFFFACC15L,
                southAsianSkins
            )
        ),
        CricketTeam(
            id = "ipl_raj",
            name = "Rajasthan Kings",
            shortCode = "RAJ",
            primaryColorHex = 0xFFDB2777L,
            secondaryColorHex = 0xFF1E3A8AL,
            accentColorHex = 0xFF38BDF8L,
            stadiumName = "Pink City Oval",
            isFranchise = true,
            squad = makeSquad(
                "raj",
                listOf("Yashasvi Jaiswal", "Jos Striker", "Sanju Menon", "Riyan Parag", "Dhruv Jurel", "Shimron Het", "R Ashwin", "Yuzvendra Chahal", "Trent Swing", "Sandeep Sharma", "Avesh Khan"),
                0xFF38BDF8L,
                southAsianSkins
            )
        )
    )

    val allBuiltInTeams: List<CricketTeam> = internationalTeams + iplTeams

    val stadiums: List<String> = listOf(
        "Emerald Oval Arena",
        "Mumbai Oval Stadium",
        "Melbourne Grand Bowl",
        "London Heritage Ground",
        "Cape Horizon Arena",
        "Garden City Stadium"
    )
}
