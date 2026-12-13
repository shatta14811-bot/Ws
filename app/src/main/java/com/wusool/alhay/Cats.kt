package com.wusool.alhay

/** حقل إضافي داخل بطاقة الفرد: نص حر، أو اختيار إذا وُجدت options. */
data class Field(val label: String, val options: List<String>? = null)

data class Cat(val key: String, val label: String, val f1: Field? = null, val f2: Field? = null)

val CATS = listOf(
    Cat("u5", "أطفال أقل من 5 سنوات"),
    Cat("preg", "حوامل ومرضعات", Field("الحالة", listOf("حامل", "مرضعة"))),
    Cat("div", "مطلقات"),
    Cat("wid", "أرامل"),
    Cat("orph", "أيتام", Field("نوع اليتم", listOf("فقد الأب", "فقد الأم", "فقد الاثنين"))),
    Cat("chr", "أمراض مزمنة", Field("نوع المرض (سكري، ضغط...)"), Field("يتلقى علاجًا؟", listOf("نعم", "لا"))),
    Cat("psy", "أمراض نفسية"),
    Cat("eld", "كبار سن"),
    Cat("nosup", "فاقدو سند"),
    Cat("dis", "إعاقة", Field("نوع الإعاقة"))
)

val AID_TYPES = listOf("غذائية", "نقدية", "علاجية", "إيواء ومستلزمات", "تعليمية", "أخرى")
val ENTITY_TYPES = listOf("منظمة دولية", "منظمة محلية", "جهة حكومية", "فاعل خير", "مبادرة مجتمعية")

fun statusLabel(s: String) = if (s == "displaced") "نازح" else "مقيم"

fun catLabel(key: String) = CATS.firstOrNull { it.key == key }?.label ?: key

fun applyFilter(list: List<Household>, f: Filter): List<Household> {
    val q = f.query.trim()
    return list.filter { h ->
        (f.status == "all" || h.status == f.status) &&
            (f.cat == "all" || h.count(f.cat) > 0) &&
            h.poverty >= f.minPoverty &&
            (q.isEmpty() || h.headName.contains(q) || h.houseNo.contains(q))
    }
}

fun filterDescription(f: Filter): String {
    val parts = mutableListOf<String>()
    if (f.status != "all") parts += statusLabel(f.status)
    if (f.cat != "all") parts += catLabel(f.cat)
    if (f.minPoverty > 0) parts += "فقر ≥ ${f.minPoverty}"
    if (f.query.isNotBlank()) parts += "بحث: ${f.query.trim()}"
    return if (parts.isEmpty()) "بدون فلترة" else parts.joinToString(" · ")
}

/** الأسرة مكتملة إذا كان لكل فئة عدد > 0 بطاقات بعدد مطابق وبأسماء. */
fun isComplete(h: Household, persons: List<Person>): Boolean =
    CATS.all { c ->
        val n = h.count(c.key)
        n == 0 || persons.count { it.cat == c.key && it.name.isNotBlank() } >= n
    }
