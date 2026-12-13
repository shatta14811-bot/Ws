package com.wusool.alhay

import androidx.room.withTransaction
import java.text.SimpleDateFormat
import java.util.Date
import java.util.Locale
import java.util.UUID
import org.json.JSONObject

class Repo(private val app: App) {

    private val db get() = app.db
    private val dao get() = app.db.dao()

    private fun newId() = UUID.randomUUID().toString()
    private fun today(): String = SimpleDateFormat("yyyy-MM-dd", Locale.US).format(Date())

    /** يعيد رسالة خطأ للمستخدم، أو null عند النجاح. */
    suspend fun saveHousehold(existingId: String?, d: HouseholdDraft): String? {
        val houseNo = d.houseNo.trim()
        val head = d.headName.trim()
        if (houseNo.isEmpty()) return "أدخل رقم المنزل"
        val id = existingId ?: newId()
        if (dao.houseNoUsed(houseNo, id) > 0) return "رقم المنزل مسجّل من قبل"
        if (head.isEmpty()) return "أدخل اسم رب المنزل"
        if (d.familySize < 1) return "عدد الأفراد يجب أن يكون 1 على الأقل"
        val pov = d.poverty ?: return "نسبة الفقر بين 0 و100"
        if (pov !in 0..100) return "نسبة الفقر بين 0 و100"
        CATS.firstOrNull { (d.counts[it.key] ?: 0) > d.familySize }?.let {
            return "عدد «${it.label}» أكبر من عدد أفراد الأسرة"
        }

        val old = existingId?.let { dao.household(it) }
        val counts = JSONObject()
        CATS.forEach { c ->
            val n = d.counts[c.key] ?: 0
            if (n > 0) counts.put(c.key, n)
        }
        val h = Household(
            id = id, houseNo = houseNo, headName = head, status = d.status,
            familySize = d.familySize, poverty = pov, needsAid = old?.needsAid ?: false,
            counts = counts.toString()
        )
        db.withTransaction {
            dao.upsertHousehold(h)
            val existing = dao.personsOf(id).groupBy { it.cat }
            for (c in CATS) {
                val n = d.counts[c.key] ?: 0
                val drafts = (d.persons[c.key] ?: emptyList()).take(n).filter { it.name.isNotBlank() }
                val olds = existing[c.key] ?: emptyList()
                drafts.forEachIndexed { i, p ->
                    val pid = olds.getOrNull(i)?.id ?: newId()
                    dao.upsertPerson(
                        Person(
                            pid, id, c.key, p.name.trim(), p.age.trim().toIntOrNull(),
                            p.note.trim(), p.extra1.trim(), p.extra2.trim()
                        )
                    )
                }
                olds.drop(drafts.size).forEach { dao.deletePerson(it.id) }
            }
        }
        return null
    }

    suspend fun deleteHousehold(id: String) {
        db.withTransaction {
            dao.deletePersonsOf(id)
            dao.deleteAidsOf(id)
            dao.deleteHousehold(id)
        }
    }

    suspend fun setNeedy(id: String, needy: Boolean) {
        val h = dao.household(id) ?: return
        dao.upsertHousehold(h.copy(needsAid = needy))
    }

    suspend fun saveAid(householdId: String, d: AidDraft): String? {
        val desc = d.description.trim()
        val entity = d.entity.trim()
        if (desc.isEmpty()) return "أدخل وصف المساعدة"
        if (d.date.isEmpty()) return "اختر تاريخ المساعدة"
        if (d.date > today()) return "تاريخ المساعدة لا يمكن أن يكون في المستقبل"
        if (entity.isEmpty()) return "أدخل اسم الجهة المقدمة"
        dao.upsertAid(Aid(newId(), householdId, d.type, desc, d.date, entity, d.entityType))
        return null
    }

    suspend fun deleteAid(a: Aid) = dao.deleteAid(a.id)
}
