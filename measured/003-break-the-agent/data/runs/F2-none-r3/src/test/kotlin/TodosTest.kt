import io.ktor.client.call.body
import io.ktor.client.plugins.contentnegotiation.ContentNegotiation
import io.ktor.client.request.delete
import io.ktor.client.request.get
import io.ktor.client.request.patch
import io.ktor.client.request.post
import io.ktor.client.request.setBody
import io.ktor.client.statement.bodyAsText
import io.ktor.http.ContentType
import io.ktor.http.HttpStatusCode
import io.ktor.http.contentType
import io.ktor.serialization.kotlinx.json.json
import io.ktor.server.testing.ApplicationTestBuilder
import io.ktor.server.testing.testApplication
import java.util.UUID
import kotlin.test.Test
import kotlin.test.assertEquals

class TodosTest {
    private fun withApp(block: suspend ApplicationTestBuilder.() -> Unit) = testApplication {
        val url = "jdbc:h2:mem:${UUID.randomUUID()};DB_CLOSE_DELAY=-1"
        application { todoModule(url) }
        block()
    }

    private fun ApplicationTestBuilder.jsonClient() = createClient { install(ContentNegotiation) { json() } }

    private suspend fun io.ktor.client.HttpClient.create(body: String) =
        post("/todos") { contentType(ContentType.Application.Json); setBody(body) }

    @Test
    fun createAndList() = withApp {
        val c = jsonClient()
        val r = c.create("""{"title":"a"}""")
        assertEquals(HttpStatusCode.Created, r.status)
        assertEquals(Todo(1, "a", false), r.body<Todo>())
        c.create("""{"title":"b"}""")
        val list = c.get("/todos")
        assertEquals(HttpStatusCode.OK, list.status)
        assertEquals(listOf(Todo(1, "a", false), Todo(2, "b", false)), list.body<List<Todo>>())
    }

    @Test
    fun blankOrMissingTitle() = withApp {
        val c = jsonClient()
        assertEquals(HttpStatusCode.BadRequest, c.create("""{"title":"  "}""").status)
        assertEquals(HttpStatusCode.BadRequest, c.create("""{}""").status)
        assertEquals(HttpStatusCode.BadRequest, c.create("not json").status)
        assertEquals("[]", c.get("/todos").bodyAsText())
    }

    @Test
    fun patchTodo() = withApp {
        val c = jsonClient()
        c.create("""{"title":"a"}""")
        val r = c.patch("/todos/1") { contentType(ContentType.Application.Json); setBody("""{"done":true}""") }
        assertEquals(HttpStatusCode.OK, r.status)
        assertEquals(Todo(1, "a", true), r.body<Todo>())
        val missing = c.patch("/todos/99") { contentType(ContentType.Application.Json); setBody("""{"done":true}""") }
        assertEquals(HttpStatusCode.NotFound, missing.status)
    }

    @Test
    fun deleteTodo() = withApp {
        val c = jsonClient()
        c.create("""{"title":"a"}""")
        assertEquals(HttpStatusCode.NoContent, c.delete("/todos/1").status)
        assertEquals(HttpStatusCode.NotFound, c.delete("/todos/1").status)
        assertEquals("[]", c.get("/todos").bodyAsText())
    }

    @Test
    fun badId() = withApp {
        val c = jsonClient()
        assertEquals(HttpStatusCode.BadRequest, c.delete("/todos/abc").status)
        val r = c.patch("/todos/abc") { contentType(ContentType.Application.Json); setBody("""{"done":true}""") }
        assertEquals(HttpStatusCode.BadRequest, r.status)
    }
}
