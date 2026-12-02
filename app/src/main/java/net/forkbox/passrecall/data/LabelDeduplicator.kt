package net.forkbox.passrecall.data

internal object LabelDeduplicator {
    fun nextUniqueLabel(rawLabel: String, seenLabels: MutableSet<String>): String {
        val base = rawLabel.trim().ifEmpty { "Target" }
        val uniqueLabel = if (base !in seenLabels) {
            base
        } else {
            var suffix = 2
            var candidate = "$base ($suffix)"
            while (candidate in seenLabels) {
                suffix++
                candidate = "$base ($suffix)"
            }
            candidate
        }
        seenLabels.add(uniqueLabel)
        return uniqueLabel
    }
}
