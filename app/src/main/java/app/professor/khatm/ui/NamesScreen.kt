package app.professor.khatm.ui

import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.lazy.grid.GridCells
import androidx.compose.foundation.lazy.grid.GridItemSpan
import androidx.compose.foundation.lazy.grid.LazyVerticalGrid
import androidx.compose.foundation.lazy.grid.itemsIndexed
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.text.style.TextAlign
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.professor.khatm.data.Names

@Composable
fun NamesScreen(onBack: () -> Unit) {
    val ex = LocalExtra.current
    Column(Modifier.fillMaxSize().background(MaterialTheme.colorScheme.background)) {
        TopBar("ناوە جوانەکانی خوا", onBack)
        LazyVerticalGrid(GridCells.Fixed(2), contentPadding = PaddingValues(12.dp),
            horizontalArrangement = Arrangement.spacedBy(10.dp), verticalArrangement = Arrangement.spacedBy(10.dp)) {
            item(span = { GridItemSpan(2) }) {
                Text("وَلِلَّهِ الْأَسْمَاءُ الْحُسْنَىٰ فَادْعُوهُ بِهَا", fontFamily = QuranFont, fontSize = 24.sp, color = ex.gold,
                    modifier = Modifier.fillMaxWidth().padding(8.dp), textAlign = TextAlign.Center)
            }
            itemsIndexed(Names.LIST) { i, (ar, ku) ->
                Column(
                    Modifier.clip(RoundedCornerShape(20.dp)).background(ex.card)
                        .border(1.dp, ex.gold.copy(alpha = 0.2f), RoundedCornerShape(20.dp)).padding(12.dp),
                    horizontalAlignment = Alignment.CenterHorizontally
                ) {
                    StarBadge(i + 1, 30.dp)
                    Text(ar, fontFamily = QuranFont, fontSize = 26.sp, color = MaterialTheme.colorScheme.primary, textAlign = TextAlign.Center)
                    Text(ku, fontSize = 12.sp, color = MaterialTheme.colorScheme.onSurfaceVariant, textAlign = TextAlign.Center, minLines = 2)
                }
            }
        }
    }
}
