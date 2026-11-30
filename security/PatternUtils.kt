package online.dhiva404.dayora.security

object PatternUtils {
    fun encode(nodes: List<Int>): String = nodes.joinToString("-")
    fun decode(encoded: String): List<Int> =
        encoded.split("-").mapNotNull { it.toIntOrNull() }
}