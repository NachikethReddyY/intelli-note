package com.intellinote.app.update

/**
 * Semantic-version ordering for release tags such as `v0.0-beta.1`, `0.0.beta.2` or `1.0.0`.
 * Missing numeric parts count as 0, and a pre-release sorts before its release (beta < final).
 */
object AppVersion : Comparator<String> {

    override fun compare(a: String, b: String): Int {
        val (coreA, preA) = split(a)
        val (coreB, preB) = split(b)
        for (i in 0 until maxOf(coreA.size, coreB.size)) {
            val c = coreA.getOrElse(i) { 0 }.compareTo(coreB.getOrElse(i) { 0 })
            if (c != 0) return c
        }
        return when {
            preA.isEmpty() && preB.isEmpty() -> 0
            preA.isEmpty() -> 1
            preB.isEmpty() -> -1
            else -> comparePre(preA, preB)
        }
    }

    fun isNewer(candidate: String, installed: String): Boolean = compare(candidate, installed) > 0

    /**
     * Leading numeric parts are the version; everything from the first non-numeric part on is the
     * pre-release, so `0.0-beta.1`, `0.0.beta.1` and `v0.0-beta-1` all read as 0.0 + [beta, 1].
     */
    private fun split(version: String): Pair<List<Int>, List<String>> {
        val parts = version.trim().removePrefix("v").removePrefix("V").substringBefore('+')
            .split('.', '-', '_').filter { it.isNotEmpty() }
        val core = parts.takeWhile { p -> p.all(Char::isDigit) }
        return core.map { it.toIntOrNull() ?: 0 } to parts.drop(core.size)
    }

    private fun comparePre(a: List<String>, b: List<String>): Int {
        for (i in 0 until minOf(a.size, b.size)) {
            val x = a[i]
            val y = b[i]
            val nx = x.toIntOrNull()
            val ny = y.toIntOrNull()
            val c = when {
                nx != null && ny != null -> nx.compareTo(ny)
                nx != null -> -1 // numeric identifiers sort before alphanumeric ones
                ny != null -> 1
                else -> x.compareTo(y, ignoreCase = true)
            }
            if (c != 0) return c
        }
        return a.size.compareTo(b.size)
    }
}
