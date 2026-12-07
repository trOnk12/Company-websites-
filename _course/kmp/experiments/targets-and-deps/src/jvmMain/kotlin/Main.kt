fun main() {
    try {
        makeClient()
        println("client created")
    } catch (e: Throwable) {
        println("${e::class.qualifiedName}: ${e.message}")
    }
}
