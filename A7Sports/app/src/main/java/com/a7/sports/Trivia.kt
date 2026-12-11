package com.a7.sports

import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.Card
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Text
import androidx.compose.runtime.Composable
import androidx.compose.runtime.remember
import androidx.compose.ui.Modifier
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp

/** Fixed football facts (not news), one per day, in English and Arabic. */
object Trivia {
    val items: List<Pair<String, String>> = listOf(
        "The first World Cup was held in 1930 in Uruguay." to "أول كأس عالم اتلعبت سنة 1930 في الأوروغواي.",
        "A normal match lasts 90 minutes, in two halves of 45 minutes." to "المباراة العادية مدتها 90 دقيقة، مقسومة لشوطين كل شوط 45 دقيقة.",
        "A penalty kick is taken from a spot 11 metres from the goal." to "ضربة الجزاء بتتاخد من نقطة على بعد 11 متر من المرمى.",
        "Each team has 11 players on the pitch, including the goalkeeper." to "كل فريق بيلعب بـ11 لاعب في الملعب، ومنهم حارس المرمى.",
        "The Premier League was founded in 1992." to "الدوري الإنجليزي الممتاز اتأسس سنة 1992.",
        "Only the goalkeeper may use their hands inside their own penalty area." to "حارس المرمى بس هو اللي يقدر يمسك الكورة بإيده جوه منطقة الجزاء بتاعته.",
        "Yellow and red cards were first used at the 1970 World Cup in Mexico." to "الكروت الصفرا والحمرا اتستخدمت لأول مرة في كأس العالم 1970 في المكسيك.",
        "FIFA, the world football body, was founded in 1904." to "الاتحاد الدولي لكرة القدم (فيفا) اتأسس سنة 1904."
    )

    /** The fact for a given day (the same for everyone on that day). */
    fun forDay(epochDay: Long): Pair<String, String> = items[(epochDay % items.size).toInt()]
}

@Composable
fun TriviaCard() {
    val ar = isArabic()
    val fact = remember { Trivia.forDay(System.currentTimeMillis() / 86_400_000L) }
    Card(Modifier.fillMaxWidth(), shape = RoundedCornerShape(16.dp), colors = glassCard(), border = cardBorder()) {
        Column(Modifier.padding(Space.md)) {
            Text(stringResource(R.string.trivia_title), fontWeight = FontWeight.Bold, fontSize = 13.sp, color = MaterialTheme.colorScheme.primary)
            Text(if (ar) fact.second else fact.first, fontSize = 14.sp)
        }
    }
}
