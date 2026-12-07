import io.ktor.client.HttpClient

// Compiles on every target: HttpClient() is declared in ktor-client-core.
fun makeClient(): HttpClient = HttpClient()
