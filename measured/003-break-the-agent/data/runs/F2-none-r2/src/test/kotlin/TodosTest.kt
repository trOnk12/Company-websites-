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
    private fun run(block: suspend ApplicationTestBuilder.(io.ktor.client.HttpClient) -> Unit) = testApplication {
        val url = "jdbc:h2:mem:${UUID.randomUUID()};DB_CLOSE_DELAY=-1"
        application { todoModule(url) }
        val client = createClient { install(ContentNegotiation) { json() } }
        block(client)
    }

    private suspend fun io.ktor.client.HttpClient.postRaw(path: String, json: String) =
        post(path) { contentType(ContentType.Application.Json); setBody(json) }

    private suspend fun io.ktor.client.HttpClient.patchRaw(path: String, json: String) =
        patch(path) { contentType(ContentType.Application.Json); setBody(json) }

    @Test
    fun createAndList() = run { c ->
        val r = c.postRaw("/todos", """{"title":"a"}""")
        assertEquals(HttpStatusCode.Created, r.status)
        assertEquals(Todo(1, "a", false), r.body<Todo>())
        c.postRaw("/todos", """{"title":"b"}""")
        val list = c.get("/todos")
        assertEquals(HttpStatusCode.OK, list.status)
        assertEquals(listOf(Todo(1, "a", false), Todo(2, "b", false)), list.body<List<Todo>>())
    }

    @Test
    fun emptyListIsArray() = run { c ->
        assertEquals("[]", c.get("/todos").bodyAsText())
    }

    @Test
    fun badTitles() = run { c ->
        assertEquals(HttpStatusCode.BadRequest, c.postRaw("/todos", "{}").status)
        assertEquals(HttpStatusCode.BadRequest, c.postRaw("/todos", """{"title":"  "}""").status)
        assertEquals(HttpStatusCode.BadRequest, c.postRaw("/todos", "not json").status)
    }

    @Test
    fun patchTodo() = run { c ->
        c.postRaw("/todos", """{"title":"a"}""")
        val r = c.patchRaw("/todos/1", """{"done":true}""")
        assertEquals(HttpStatusCode.OK, r.status)
        assertEquals(Todo(1, "a", true), r.body<Todo>())
        assertEquals(Todo(1, "a", false), c.patchRaw("/todos/1", """{"done":false}""").body<Todo>())
        assertEquals(HttpStatusCode.NotFound, c.patchRaw("/todos/99", """{"done":true}""").status)
        assertEquals(HttpStatusCode.BadRequest, c.patchRaw("/todos/abc", """{"done":true}""").status)
    }

    @Test
    fun deleteTodo() = run { c ->
        c.postRaw("/todos", """{"title":"a"}""")
        assertEquals(HttpStatusCode.NoContent, c.delete("/todos/1").status)
        assertEquals(HttpStatusCode.NotFound, c.delete("/todos/1").status)
        assertEquals(HttpStatusCode.BadRequest, c.delete("/todos/x").status)
        assertEquals("[]", c.get("/todos").bodyAsText())
    }
}
