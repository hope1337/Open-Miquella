package org.miquella.open

import java.text.Normalizer
import java.util.Locale

data class PinyinKeys(val plain: String, val tones: String, val specified: Boolean, val pattern: String=tones)
object Pinyin {
    private val marks="\u0304\u0301\u030c\u0300"
    private val syllable=Regex("(?:zh|ch|sh|[bpmfdtnlgkhjqxrzcs])?(?:iang|iong|uang|ueng|iao|ian|uai|uan|ang|eng|ong|ai|ei|ao|ou|an|en|ia|ie|iu|in|ing|ua|uo|ui|un|ve|van|vn|er|[aoeiuv])")
    private fun ascii(value: String): String {
        val out=StringBuilder()
        for(c in Normalizer.normalize(value,Normalizer.Form.NFD)) {
            if(c=='\u0308' && out.lastOrNull()=='u') out.setCharAt(out.length-1,'v')
            else if(Character.getType(c)!=Character.NON_SPACING_MARK.toInt() && !c.isDigit()) out.append(c)
        };return out.toString()
    }
    private fun splitMarked(value: String): List<String> {
        if(Normalizer.normalize(value,Normalizer.Form.NFD).count {it in marks}<2) return listOf(value)
        val parts=mutableListOf<String>();var offset=0
        while(offset<value.length) {
            val length=(value.length-offset downTo 1).firstOrNull {n ->
                val part=value.substring(offset,offset+n)
                Normalizer.normalize(part,Normalizer.Form.NFD).count {it in marks}<=1 && syllable.matches(ascii(part))
            } ?: return listOf(value)
            parts+=value.substring(offset,offset+length);offset+=length
        };return parts
    }
    fun keys(input: String): PinyinKeys {
        val normalized = input.lowercase(Locale.ROOT).replace("u:", "ü").replace('v', 'ü')
        val syllables = Regex("[a-züāáǎàēéěèīíǐìōóǒòūúǔùǖǘǚǜêńňǹ]+[1-5]?").findAll(normalized).flatMap {splitMarked(it.value).asSequence()}
        val plain = StringBuilder(); val tones = StringBuilder();val pattern=StringBuilder(); var specified = false
        for (chunk in syllables) {
            val part = StringBuilder(); var tone = 5;var marked=false
            for (c in Normalizer.normalize(chunk, Normalizer.Form.NFD)) {
                when (c) {
                    '\u0304','\u0301','\u030c','\u0300' -> {
                        tone = when(c) { '\u0304' -> 1; '\u0301' -> 2; '\u030c' -> 3; else -> 4 }; specified = true;marked=true
                    }
                    '\u0308' -> if (part.lastOrNull() == 'u') part.setCharAt(part.length - 1, 'v')
                    in '1'..'5' -> { tone = c.digitToInt(); specified = true;marked=true }
                    else -> if (Character.getType(c) != Character.NON_SPACING_MARK.toInt()) part.append(c)
                }
            }
            plain.append(part); tones.append(part).append(tone)
            pattern.append(part).append(if(marked) tone.toString() else "_")
        }
        return PinyinKeys(plain.toString(), tones.toString(), specified,pattern.toString())
    }
}
