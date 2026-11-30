package com.jabulile.zaka.ui.onboarding

import androidx.compose.foundation.Canvas
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.Spacer
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.height
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.layout.width
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import com.jabulile.zaka.core.ExpenseCategory
import com.jabulile.zaka.ui.theme.color

/** Which drawing a tutorial page shows. */
enum class OnboardingArt { COIN, AMOUNT, DONUT, BARCODE, TILE, LOCK }

/**
 * The illustrations for the tutorial.
 *
 * Each one is the screen it describes, shrunk. Nothing is drawn here that the
 * app does not actually do — a tutorial that promises a feature the app lacks
 * is worse than no tutorial.
 */
@Composable
internal fun OnboardingArtwork(art: OnboardingArt) {
    when (art) {
        OnboardingArt.COIN -> CoinArt()
        OnboardingArt.AMOUNT -> AmountArt()
        OnboardingArt.DONUT -> DonutArt()
        OnboardingArt.BARCODE -> BarcodeArt()
        OnboardingArt.TILE -> TileArt()
        OnboardingArt.LOCK -> LockArt()
    }
}

@Composable
private fun CoinArt() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(86.dp)
                .clip(CircleShape)
                .background(Color(0xFFC3C9CF)),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(62.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFC8922F)),
                contentAlignment = Alignment.Center,
            ) {
                Text("R", fontSize = 36.sp, fontWeight = FontWeight.Bold, color = Color(0xFF4A3410))
            }
        }
        Text("Zaka", fontSize = 26.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2A2016))
    }
}

@Composable
private fun AmountArt() {
    Column(
        modifier = Modifier.padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(9.dp),
    ) {
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(7.dp))
                .border(1.5.dp, Color(0xFF8A5E12), RoundedCornerShape(7.dp))
                .padding(horizontal = 10.dp, vertical = 9.dp),
        ) {
            Text("R45,50", fontSize = 19.sp, fontWeight = FontWeight.Bold, color = Color(0xFF2A2016))
        }
        Text("Comma or dot — both work", fontSize = 9.sp, color = Color(0xFF6B6A75))

        val chips = listOf("Transport" to true, "Groceries" to false, "Rent" to false, "Airtime" to false)
        chips.chunked(2).forEach { row ->
            Row(horizontalArrangement = Arrangement.spacedBy(6.dp), modifier = Modifier.fillMaxWidth()) {
                row.forEach { (label, selected) ->
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .clip(CircleShape)
                            .background(if (selected) Color(0xFFE6D5AE) else Color.Transparent)
                            .border(
                                if (selected) 0.dp else 1.dp,
                                if (selected) Color.Transparent else Color(0xFFD8CBB2),
                                CircleShape,
                            )
                            .padding(vertical = 7.dp),
                        contentAlignment = Alignment.Center,
                    ) {
                        Text(label, fontSize = 9.sp, color = Color(0xFF3C3B44))
                    }
                }
            }
        }

        Spacer(Modifier.height(2.dp))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(Color(0xFF8A5E12))
                .padding(vertical = 9.dp),
            contentAlignment = Alignment.Center,
        ) {
            Text("Save", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = Color.White)
        }
    }
}

@Composable
private fun DonutArt() {
    val slices = listOf(
        ExpenseCategory.RENT to .47f,
        ExpenseCategory.GROCERIES to .14f,
        ExpenseCategory.TRAVELLING to .09f,
        ExpenseCategory.UTILITIES to .07f,
        ExpenseCategory.SHOPPING to .05f,
        ExpenseCategory.OTHERS to .18f,
    )
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Box(contentAlignment = Alignment.Center) {
            Canvas(Modifier.size(104.dp)) {
                var start = -90f
                slices.forEach { (category, share) ->
                    val sweep = share * 360f
                    drawArc(
                        color = category.color,
                        startAngle = start,
                        sweepAngle = sweep,
                        useCenter = true,
                    )
                    start += sweep
                }
            }
            Box(
                modifier = Modifier
                    .size(60.dp)
                    .clip(CircleShape)
                    .background(Color(0xFFDCEBE2)),
                contentAlignment = Alignment.Center,
            ) {
                Text("R13,871", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = Color(0xFF16301F))
            }
        }
        Text("Rent 47% · Groceries 14%", fontSize = 10.sp, color = Color(0xFF3C5A47))
    }
}

@Composable
private fun BarcodeArt() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(12.dp),
        modifier = Modifier.padding(horizontal = 14.dp),
    ) {
        Text("Clicks ClubCard", fontSize = 11.sp, fontWeight = FontWeight.Medium, color = Color(0xFF3A2414))
        Box(
            modifier = Modifier
                .fillMaxWidth()
                .clip(RoundedCornerShape(8.dp))
                .background(Color.White)
                .padding(horizontal = 10.dp, vertical = 12.dp),
        ) {
            Canvas(Modifier.fillMaxWidth().height(62.dp)) {
                // An arbitrary but plausible bar pattern; the real screen draws
                // the user's own number.
                val widths = listOf(2f, 1f, 3f, 1f, 2f, 4f, 1f, 2f, 1f, 3f, 2f, 1f, 4f, 1f, 2f, 3f, 1f, 2f)
                var x = 0f
                var i = 0
                while (x < size.width) {
                    val w = widths[i % widths.size] * 2.4f
                    if (i % 2 == 0) {
                        drawRect(
                            color = Color(0xFF1B1B1F),
                            topLeft = androidx.compose.ui.geometry.Offset(x, 0f),
                            size = androidx.compose.ui.geometry.Size(w, size.height),
                        )
                    }
                    x += w
                    i += 1
                }
            }
        }
        Text("6009803456728", fontSize = 10.sp, color = Color(0xFF3A2414))
    }
}

@Composable
private fun LockArt() {
    Column(
        horizontalAlignment = Alignment.CenterHorizontally,
        verticalArrangement = Arrangement.spacedBy(14.dp),
    ) {
        Box(
            modifier = Modifier
                .size(54.dp)
                .clip(RoundedCornerShape(14.dp))
                .border(3.dp, Color(0xFF2E6B4F), RoundedCornerShape(14.dp)),
            contentAlignment = Alignment.Center,
        ) {
            Box(
                modifier = Modifier
                    .size(18.dp)
                    .clip(RoundedCornerShape(4.dp))
                    .background(Color(0xFF2E6B4F)),
            )
        }
        Column(horizontalAlignment = Alignment.CenterHorizontally) {
            listOf("No account", "No internet permission", "No tracking").forEach {
                Text(it, fontSize = 10.sp, color = Color(0xFF2E4F3E))
            }
        }
    }
}

/** The shade, pulled down, with a Zaka tile sitting in it. */
@Composable
private fun TileArt() {
    Column(
        modifier = Modifier.padding(horizontal = 14.dp),
        verticalArrangement = Arrangement.spacedBy(8.dp),
    ) {
        Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
            repeat(2) { slot ->
                Box(
                    modifier = Modifier
                        .weight(1f)
                        .height(34.dp)
                        .clip(RoundedCornerShape(999.dp))
                        .background(if (slot == 0) Color(0xFF8A5E12) else Color(0x33000000)),
                    contentAlignment = Alignment.Center,
                ) {
                    if (slot == 0) {
                        Text(
                            "Zaka",
                            fontSize = 11.sp,
                            fontWeight = FontWeight.Medium,
                            color = Color.White,
                        )
                    }
                }
            }
        }
        repeat(2) {
            Row(horizontalArrangement = Arrangement.spacedBy(8.dp), modifier = Modifier.fillMaxWidth()) {
                repeat(2) {
                    Box(
                        modifier = Modifier
                            .weight(1f)
                            .height(34.dp)
                            .clip(RoundedCornerShape(999.dp))
                            .background(Color(0x22000000)),
                    )
                }
            }
        }
    }
}
