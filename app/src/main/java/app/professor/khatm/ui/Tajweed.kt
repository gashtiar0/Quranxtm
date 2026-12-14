package app.professor.khatm.ui

import android.content.Context
import androidx.compose.foundation.background
import androidx.compose.foundation.verticalScroll
import androidx.compose.foundation.layout.*
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.material3.*
import androidx.compose.runtime.Composable
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.draw.clip
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.lerp
import androidx.compose.ui.text.AnnotatedString
import androidx.compose.ui.text.SpanStyle
import androidx.compose.ui.text.buildAnnotatedString
import androidx.compose.ui.unit.dp
import androidx.compose.ui.unit.sp
import app.professor.khatm.data.Quran

/** Tajweed colour-coded text (data: Quran.com API, text_uthmani_tajweed) */
object Tajweed {
    class Rule(val code: Char, val name: String, val color: Color)
    val RULES = listOf(
        Rule('a', "هەمزەی وەصل (ناخوێندرێت)", Color(0xFF9E9E9E)),
        Rule('b', "پیتی بێدەنگ", Color(0xFF9E9E9E)),
        Rule('c', "لامی شەمسی", Color(0xFF9E9E9E)),
        Rule('d', "مەدی سروشتی (٢ حەرەکە)", Color(0xFF537FFF)),
        Rule('e', "مەدی جائز (٢، ٤، ٦)", Color(0xFF4050FF)),
        Rule('g', "مەدی واجب (٤ یان ٥)", Color(0xFF2144C1)),
        Rule('f', "مەدی لازم (٦ حەرەکە)", Color(0xFF000EBC)),
        Rule('h', "قەلقەلە", Color(0xFFDD0008)),
        Rule('j', "ئیخفا", Color(0xFF9400A8)),
        Rule('i', "ئیخفای شەفەوی", Color(0xFFD500B7)),
        Rule('m', "ئیدغام بە غونە", Color(0xFF169777)),
        Rule('n', "ئیدغام بێ غونە", Color(0xFF169200)),
        Rule('k', "ئیدغامی شەفەوی", Color(0xFF58B800)),
        Rule('l', "ئیقلاب", Color(0xFF26BFFD)),
        Rule('q', "غونە", Color(0xFFFF7E1E)),
        Rule('o', "ئیدغامی موتەجانیسەین", Color(0xFFA1A1A1)),
        Rule('p', "ئیدغامی موتەقاریبەین", Color(0xFFA1A1A1)),
    )
    private val byCode = RULES.associateBy { it.code }

    fun color(code: Char, dark: Boolean): Color {
        val c = byCode[code]?.color ?: return Color.Unspecified
        return if (dark) lerp(c, Color.White, 0.30f) else c
    }

    /** Parse one ayah into (char, rule code or ' ') with support for nested tags */
    private fun parse(line: String): List<Pair<Char, Char>> {
        val out = ArrayList<Pair<Char, Char>>(line.length)
        val stack = ArrayList<Char>()
        var i = 0
        while (i < line.length) {
            val c = line[i]
            when {
                c == '{' && i + 1 < line.length -> { stack.add(line[i + 1]); i += 2; continue }
                c == '}' -> { if (stack.isNotEmpty()) stack.removeAt(stack.lastIndex) }
                else -> out.add(c to (stack.lastOrNull() ?: ' '))
            }
            i++
        }
        return out
    }

    private fun build(chars: List<Pair<Char, Char>>, dark: Boolean): AnnotatedString = buildAnnotatedString {
        for ((ch, code) in chars) {
            if (code == ' ') append(ch)
            else { val s = pushStyle(SpanStyle(color = color(code, dark))); append(ch); pop(s) }
        }
    }

    fun annotated(ctx: Context, i: Int, dark: Boolean): AnnotatedString = build(parse(Quran.load(ctx, "tajweed")[i]), dark)

    /** Words of an ayah, each coloured */
    fun words(ctx: Context, i: Int, dark: Boolean): List<AnnotatedString> {
        val chars = parse(Quran.load(ctx, "tajweed")[i])
        val words = ArrayList<AnnotatedString>(); var cur = ArrayList<Pair<Char, Char>>()
        for (p in chars) {
            if (p.first == ' ') { if (cur.isNotEmpty()) { words.add(build(cur, dark)); cur = ArrayList() } }
            else cur.add(p)
        }
        if (cur.isNotEmpty()) words.add(build(cur, dark))
        return words
    }

    fun plain(ctx: Context, i: Int): String = Quran.load(ctx, "tajweed")[i].replace(Regex("\\{[a-q]"), "").replace("}", "")
}

@Composable
fun TajweedLegend(onDismiss: () -> Unit) {
    val dark = LocalExtra.current.dark
    AlertDialog(
        onDismissRequest = onDismiss,
        confirmButton = { TextButton(onClick = onDismiss) { Text("باشە") } },
        title = { Text("ڕەنگەکانی تەجوید") },
        text = {
            Column(Modifier.heightIn(max = 460.dp).verticalScrollCompat()) {
                Tajweed.RULES.forEach { r ->
                    Row(Modifier.padding(vertical = 5.dp), verticalAlignment = Alignment.CenterVertically) {
                        Box(Modifier.size(18.dp).clip(CircleShape).background(Tajweed.color(r.code, dark)))
                        Spacer(Modifier.width(10.dp))
                        Text(r.name, fontSize = 14.sp)
                    }
                }
            }
        }
    )
}

@Composable
private fun Modifier.verticalScrollCompat(): Modifier = this.verticalScroll(androidx.compose.foundation.rememberScrollState())
