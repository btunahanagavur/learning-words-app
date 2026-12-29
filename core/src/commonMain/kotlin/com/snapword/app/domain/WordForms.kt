package com.snapword.app.domain

/** Bir biçimden olası sözlük köklerini üretir, en güvenlisi başta. Sözlük ve defter aynı listeyi kullanır. */
object WordForms {
    private val IRREGULAR: Map<String, String> = (
        "mitochondria=mitochondrion bacteria=bacterium fungi=fungus nuclei=nucleus nucleoli=nucleolus algae=alga larvae=larva " +
        "vertebrae=vertebra stimuli=stimulus alveoli=alveolus villi=villus cilia=cilium flagella=flagellum ova=ovum bronchi=bronchus " +
        "stomata=stoma phyla=phylum genera=genus testes=testis data=datum criteria=criterion phenomena=phenomenon spectra=spectrum " +
        "quanta=quantum media=medium radii=radius foci=focus indices=index matrices=matrix vertices=vertex appendices=appendix formulae=formula " +
        "used=use children=child men=man women=woman people=person mice=mouse feet=foot teeth=tooth geese=goose oxen=ox " +
        "leaves=leaf lives=life knives=knife wives=wife wolves=wolf shelves=shelf thieves=thief halves=half calves=calf loaves=loaf " +
        "selves=self hooves=hoof scarves=scarf elves=elf " +
        "better=good best=good worse=bad worst=bad"
    ).split(' ').associate { it.substringBefore('=') to it.substringAfter('=') }

    private val NAME_LIKE = setOf("conner", "forrest", "webber", "oliver", "homer", "parker", "walker", "turner", "miller", "hunter", "potter", "tucker", "fischer", "becker", "spencer", "comer")

    // İngiliz ve Amerikan yazımı
    private val SPELLING = listOf(
        "haem" to "hem", "sulph" to "sulf", "oestr" to "estr", "foet" to "fet", "oesoph" to "esoph", "leuco" to "leuko",
        "aluminium" to "aluminum", "colour" to "color", "tumour" to "tumor", "vapour" to "vapor", "behaviour" to "behavior",
        "fibre" to "fiber", "litre" to "liter", "metre" to "meter", "centre" to "center", "mollusc" to "mollusk", "isation" to "ization"
    )

    private val ISE = listOf("ised" to "ize", "ising" to "ize", "ises" to "ize", "ise" to "ize", "yse" to "yze", "ysed" to "yze", "ysing" to "yze")

    fun candidates(raw: String): List<String> {
        val w = raw.trim().lowercase().replace('’', '\'').replace(Regex("\\s+"), " ")
        if (w.length < 3) return emptyList()
        val out = LinkedHashSet<String>()
        val base = w.removeSuffix("'s").removeSuffix("'")
        out += base
        if (' ' in base) {
            val head = base.substringBeforeLast(' ')
            singular(base.substringAfterLast(' ')).forEach { out += "$head $it" }
            out += base.replace(' ', '-')
        } else {
            out += stems(base)
            if ('-' in base) { out += base.replace('-', ' '); out += base.replace("-", "") }
        }
        for (c in out.toList()) for ((a, b) in ISE) if (c.length > 6 && c.endsWith(a)) out += c.dropLast(a.length) + b
        for (c in out.toList()) for ((a, b) in SPELLING) {
            if (a in c) out += c.replace(a, b) else if (b in c) out += c.replace(b, a)
        }
        return out.filter { it != w && it.length >= 2 }
    }

    private fun singular(w: String): List<String> = buildList {
        IRREGULAR[w]?.let { add(it) }
        if (w.length > 4 && w.endsWith("ies")) add(w.dropLast(3) + "y")
        if (w.length > 4 && w.endsWith("yses")) add(w.dropLast(2) + "is")
        if (w.length > 5 && (w.endsWith("eses") || w.endsWith("oses") || w.endsWith("ases"))) add(w.dropLast(2) + "is")
        if (w.length > 4 && listOf("sses", "shes", "ches", "xes", "zes", "oes").any { w.endsWith(it) }) add(w.dropLast(2))
        if (w.length > 3 && w.endsWith("s") && !w.endsWith("ss") && !w.endsWith("us") && !w.endsWith("is")) add(w.dropLast(1))
        if (w.length > 4 && w.endsWith("es")) add(w.dropLast(2))
        if (w.length > 3 && (w.endsWith("us") || w.endsWith("is"))) add(w.dropLast(1)) // menus, skis
    }

    /** hated -> hate, ama singing -> sing, waited -> wait */
    private fun prefersBare(b: String): Boolean {
        if (b.endsWith("th") || b.length < 3) return false
        if (b.length > 4 && b.endsWith("er")) return true
        fun vowel(i: Int) = b[b.length - i] in "aeiou"
        return !vowel(1) && (!vowel(2) || vowel(3))
    }

    private fun stems(w: String): List<String> = buildList {
        addAll(singular(w))
        fun strip(suffix: String, min: Int) {
            if (w.length <= min || !w.endsWith(suffix)) return
            val b = w.dropLast(suffix.length)
            if (b.last() == 'i' && suffix != "ing") add(b.dropLast(1) + "y")
            if (b.length >= 3 && b.last() == b[b.length - 2]) { if (b.last() in "lsfz" || b.length == 3) { add(b); add(b.dropLast(1)) } else { add(b.dropLast(1)); add(b) } }
            else if (prefersBare(b)) { add(b); add(b + "e") }
            else { add(b + "e"); add(b) }
        }
        strip("ed", 4); strip("ing", 5); strip("er", 4); strip("est", 5)
        // Özel adlar kısa köklere bağlanmasın: Conner -> con, Forrest -> for, Webber -> web
        if (w in NAME_LIKE) clear()
        if (w.length == 5 && w.endsWith("ying")) add(w.dropLast(4) + "ie")
        if (w.length > 5 && w.endsWith("ily")) add(w.dropLast(3) + "y")
        if (w.length > 4 && w.endsWith("ly")) { add(w.dropLast(2)); add(w.dropLast(1) + "e") }
        if (w.length > 6 && w.endsWith("ically")) add(w.dropLast(4))
    }
}
