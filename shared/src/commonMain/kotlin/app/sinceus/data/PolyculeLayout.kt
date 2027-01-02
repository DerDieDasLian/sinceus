package app.sinceus.data

object PolyculeLayout {

    fun minimizeCrossings(
        persons: List<Person>,
        relationships: List<Relationship>
    ): List<Person> {
        if (persons.size < 3) return persons

        val visiblePersons = persons.filter{it.inPicture}.map{it.id}.toSet()

        val edges = relationships
            .flatMap { rel -> rel.members.filter(visiblePersons::contains).combinations2() }
            .distinct()

        val starts = listOf(
            persons.toList(),
            persons.reversed(),
            persons.drop(persons.size / 2) + persons.take(persons.size / 2)
        )

        var bestOrder = persons.toList()
        var bestScore = score(bestOrder, edges)

        for (start in starts) {
            val order = start.toMutableList()

            while (true) {
                var nextOrder: List<Person>? = null
                var nextScore = score(order, edges)

                fun consider(candidate: List<Person>) {
                    val candidateScore = score(candidate, edges)

                    if (candidateScore < nextScore) {
                        nextScore = candidateScore
                        nextOrder = candidate
                    }
                }

                // Try moving individual persons.
                for (i in order.indices) {
                    val candidate = order.toMutableList()
                    val person = candidate.removeAt(i)

                    for (j in 0..candidate.size) {
                        candidate.add(j, person)
                        consider(candidate.toList())
                        candidate.removeAt(j)
                    }
                }

                // Try reversing segments.
                for (i in 0 until order.size - 1) {
                    for (j in i + 1 until order.size) {
                        val candidate = order.toMutableList()
                        candidate.subList(i, j + 1).reverse()
                        consider(candidate)
                    }
                }

                val improved = nextOrder ?: break

                order.clear()
                order.addAll(improved)
            }

            val finalScore = score(order, edges)

            if (finalScore < bestScore) {
                bestScore = finalScore
                bestOrder = order.toList()
            }

            if (bestScore == 0) break
        }

        return bestOrder
    }

    fun score(
        order: Iterable<Person>,
        edges: List<Pair<String, String>>
    ): Int = countCrossings(order.map { it.id }, edges)

    fun <T> countCrossings(
        order: Iterable<T>,
        edges: List<Pair<T, T>>
    ): Int {
        val positions = order.withIndex().associate {
            it.value to it.index
        }

        return edges.indices.sumOf { i ->
            val (a, b) = edges[i]

            val left1 = minOf(positions.getValue(a), positions.getValue(b))
            val right1 = maxOf(positions.getValue(a), positions.getValue(b))

            (i + 1 until edges.size).count { j ->
                val (c, d) = edges[j]

                if (a == c || a == d || b == c || b == d) {
                    false
                } else {
                    val left2 = minOf(positions.getValue(c), positions.getValue(d))
                    val right2 = maxOf(positions.getValue(c), positions.getValue(d))

                    (left1 < left2 && left2 < right1 && right1 < right2) ||
                            (left2 < left1 && left1 < right2 && right2 < right1)
                }
            }
        }
    }
}


fun <T> List<T>.combinations2(): List<Pair<T, T>> = flatMapIndexed { i, a ->
    drop(i + 1).map { b -> a to b }
}

private fun <T> MutableList<T>.swap(i: Int, j: Int) {
    val temp = this[i]
    this[i] = this[j]
    this[j] = temp
}