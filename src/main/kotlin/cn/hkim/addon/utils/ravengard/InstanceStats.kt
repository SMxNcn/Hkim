package cn.hkim.addon.utils.ravengard

class InstanceStats {
    private val ratioRegex = Regex("(\\d+)/(\\d+)(?:\\1/\\2)+")
    private val singleRatioRegex = Regex("(\\d+)/(\\d+)")
    private val timerRegex = Regex("[\uE002\uE00B](\\d{2}):(\\d{2})")
    private val statsRegex = Regex("\uE003(\\d+)\\s+\uE004(\\d+)\\s+\uE005(\\d+)\\s+\uE00E(\\d+)")
    private val hubStatsRegex = Regex("\uD83D\uDC51(\\d+)\\s+\uF254(\\d+)\\s+\uE004(\\d+)")
    private val locationRegex = Regex("\uE00C([^\uE000-\uF8FF]+)")

    fun parse(lines: List<String>): InstanceState {
        if (!isRavengardSidebar(lines)) return InstanceState.EMPTY

        var health: Pair<Int, Int>? = null
        var stamina: Pair<Int, Int>? = null
        var elapsedSeconds: Int? = null

        var kills = 0
        var alive = 0
        var remainingTeams = 0
        var portals = 0
        var location: String? = null
        var crowns = 0
        var cursedFragments = 0

        for (line in lines) {
            if (health == null || stamina == null) {
                var ratios = ratioRegex.findAll(line).mapNotNull { it.toRatio() }.toList()
                if (ratios.isEmpty()) ratios = singleRatioRegex.findAll(line).mapNotNull { it.toRatio() }.toList()
                if (health == null) health = ratios.getOrNull(0)
                if (stamina == null) stamina = ratios.getOrNull(1)
            }

            timerRegex.find(line)?.let { match ->
                val min = match.groupValues[1].toIntOrNull() ?: 0
                val sec = match.groupValues[2].toIntOrNull() ?: 0
                elapsedSeconds = min * 60 + sec
            }

            statsRegex.find(line)?.let { match ->
                kills = match.groupValues[1].toIntOrNull() ?: 0
                alive = match.groupValues[2].toIntOrNull() ?: 0
                remainingTeams = match.groupValues[3].toIntOrNull() ?: 0
                portals = match.groupValues[4].toIntOrNull() ?: 0
            }

            hubStatsRegex.find(line)?.let { match ->
                crowns = match.groupValues[1].toIntOrNull() ?: 0
                cursedFragments = match.groupValues[2].toIntOrNull() ?: 0
                alive = match.groupValues[3].toIntOrNull() ?: 0
            }

            locationRegex.find(line)?.let { match ->
                location = match.groupValues[1].trim()
            }
        }

        val inInstance = location == null && (health != null || elapsedSeconds != null)

        return InstanceState(
            health = health,
            stamina = stamina,
            elapsedSeconds = elapsedSeconds,
            kills = kills,
            alivePlayers = alive,
            remainingTeams = remainingTeams,
            portals = portals,
            isValid = inInstance,
            location = location,
            crowns = crowns,
            cursedFragments = cursedFragments
        )
    }

    private fun MatchResult.toRatio(): Pair<Int, Int>? {
        val current = groupValues[1].toIntOrNull() ?: return null
        val max = groupValues[2].toIntOrNull() ?: return null
        return current to max
    }

    /** "hypixel.net" (U+E000) + "RAVENGARD" (U+E001) */
    fun isRavengardSidebar(lines: List<String>): Boolean =
        lines.any { it.contains('\uE000') && it.contains('\uE001') }
}