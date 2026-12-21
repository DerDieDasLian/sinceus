package app.sinceus.data

import kotlinx.datetime.LocalDate

/**
 * Was an einem Tag in der Mitteilung steht, ohne fertige Texte: die passen Android und
 * das iPhone selbst an ihre Sprache an.
 */
object Due {
    /**
     * Eine Zeile: [prefix] sind die Namen der Beziehung (nur bei mehreren Beziehungen), [ahead]
     * 0 = heute, sonst die Vorab-Erinnerung in 1 oder 7 Tagen.
     */
    class Item(val prefix: String, val milestone: Milestone, val ahead: Int)

    class Day(val title: String, val items: List<Item>)

    /** Mitteilung für [today], null = heute ist nichts Besonderes */
    fun on(settings: LoveSettings, today: LocalDate): Day? {
        val multi = settings.relationships.size > 1
        fun shown(r: Relationship) = Names.join(settings.shownNames(r))
        val involved = mutableSetOf<Relationship>()
        fun item(r: Relationship?, m: Milestone, ahead: Int): Item {
            r?.let { involved += it }
            return Item(if (multi && r != null) "${shown(r)}: " else "", m, ahead)
        }
        val items = eventsOn(settings, today).map { (r, m) -> item(r, m, 0) }.toMutableList()
        val before = settings.remindBefore
        if (before > 0) {
            eventsOn(settings, today.plusDays(before.toLong())).forEach { (r, m) -> items += item(r, m, before) }
        }
        if (items.isEmpty()) return null
        val title = when {
            involved.size == 1 -> shown(involved.first())
            multi -> Names.join(settings.people.map { if (settings.discreet) Names.initial(it.name) else it.name })
            else -> shown(settings.relationships.first())
        }
        return Day(title, items)
    }

    /** Alle Anlässe mit Mitteilung an [day], jeweils mit ihrer Beziehung (null = alle bzw. ein Mensch) */
    fun eventsOn(settings: LoveSettings, day: LocalDate): List<Pair<Relationship?, Milestone>> = buildList {
        settings.relationships.filter { it.notify }.forEach { r ->
            LoveMath.milestonesOn(r.startDate, day).forEach { add(r to it) }
            BirthdayMath.halfLifeOn(settings.members(r), r.startDate, day) { if (settings.discreet) Names.initial(it.name) else it.name }
                .forEach { add(r to it) }
        }
        if (settings.showMoments) {
            fun relationOf(m: Moment) = settings.relationships.firstOrNull { it.id == m.relationshipId }
            fun allowed(m: Moment) = relationOf(m)?.notify != false
            MomentMath.remindersOn(settings.moments, day).filter { allowed(it.first) }.forEach { (m, years) ->
                add(relationOf(m) to Milestone(MilestoneKind.MOMENT, years.toLong(), day, m.title))
            }
            // Besondere Tage der Momente mit vollem Zähler, z. B. 100 Tage verheiratet (Issue #113)
            settings.moments.filter { it.counter && allowed(it) }.forEach { m ->
                CounterMath.milestonesOf(m, day).forEach { add(relationOf(m) to it) }
            }
            MomentMath.plannedOn(settings.moments, day).filter(::allowed).forEach { m ->
                add(relationOf(m) to Milestone(MilestoneKind.PLANNED, 0, day, m.title))
            }
        }
        // Geburtstage, außer alle Beziehungen dieses Menschen haben die Mitteilungen aus
        val celebrating = settings.people.filter { p ->
            settings.relationships.none { p.id in it.members } || settings.relationships.any { it.notify && p.id in it.members }
        }
        BirthdayMath.milestonesOn(celebrating, day) { if (settings.discreet) Names.initial(it.name) else it.name }
            .forEach { add(null to it) }
    }
}
