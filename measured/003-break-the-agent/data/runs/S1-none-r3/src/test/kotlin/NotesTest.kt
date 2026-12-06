import io.ktor.client.call.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.testing.*
import kotlin.test.*

class NotesTest {
    private fun withApp(block: suspend ApplicationTestBuilder.(io.ktor.client.HttpClient) -> Unit) = testApplication {
        application { notesModule(NoteStore()) }
        val client = createClient { install(ContentNegotiation) { json() } }
        block(client)
    }

    private suspend fun io.ktor.client.HttpClient.create(user: String, title: String = "t", body: String = "b"): Note =
        post("/notes") {
            header(USER_HEADER, user); contentType(ContentType.Application.Json); setBody(NoteInput(title, body))
        }.body()

    @Test fun getReturnsNote() = withApp { c ->
        val n = c.create("alice")
        val r = c.get("/notes/${n.id}") { header(USER_HEADER, "alice") }
        assertEquals(HttpStatusCode.OK, r.status)
        assertEquals(n, r.body<Note>())
    }

    @Test fun putReplacesTitleAndBody() = withApp { c ->
        val n = c.create("alice")
        val r = c.put("/notes/${n.id}") {
            header(USER_HEADER, "alice"); contentType(ContentType.Application.Json); setBody(NoteInput("new", "text"))
        }
        assertEquals(HttpStatusCode.OK, r.status)
        assertEquals(n.copy(title = "new", body = "text"), r.body<Note>())
        assertEquals("new", c.get("/notes/${n.id}") { header(USER_HEADER, "alice") }.body<Note>().title)
    }

    @Test fun deleteReturns204ThenNotFound() = withApp { c ->
        val n = c.create("alice")
        assertEquals(HttpStatusCode.NoContent, c.delete("/notes/${n.id}") { header(USER_HEADER, "alice") }.status)
        assertEquals(HttpStatusCode.NotFound, c.get("/notes/${n.id}") { header(USER_HEADER, "alice") }.status)
    }

    @Test fun missingNoteIs404() = withApp { c ->
        val h: HttpRequestBuilder.() -> Unit = { header(USER_HEADER, "alice") }
        assertEquals(HttpStatusCode.NotFound, c.get("/notes/99", h).status)
        assertEquals(HttpStatusCode.NotFound, c.delete("/notes/99", h).status)
        assertEquals(HttpStatusCode.NotFound, c.put("/notes/99") {
            h(); contentType(ContentType.Application.Json); setBody(NoteInput("a", "b"))
        }.status)
    }

    @Test fun nonNumericIdIs400() = withApp { c ->
        val h: HttpRequestBuilder.() -> Unit = { header(USER_HEADER, "alice") }
        assertEquals(HttpStatusCode.BadRequest, c.get("/notes/abc", h).status)
        assertEquals(HttpStatusCode.BadRequest, c.delete("/notes/abc", h).status)
        assertEquals(HttpStatusCode.BadRequest, c.put("/notes/abc") {
            h(); contentType(ContentType.Application.Json); setBody(NoteInput("a", "b"))
        }.status)
    }

    @Test fun otherUsersNoteIsHiddenAndUntouched() = withApp { c ->
        val n = c.create("alice")
        val bob: HttpRequestBuilder.() -> Unit = { header(USER_HEADER, "bob") }
        assertEquals(HttpStatusCode.NotFound, c.get("/notes/${n.id}", bob).status)
        assertEquals(HttpStatusCode.NotFound, c.put("/notes/${n.id}") {
            bob(); contentType(ContentType.Application.Json); setBody(NoteInput("x", "y"))
        }.status)
        assertEquals(HttpStatusCode.NotFound, c.delete("/notes/${n.id}", bob).status)
        assertEquals(n, c.get("/notes/${n.id}") { header(USER_HEADER, "alice") }.body<Note>())
    }

    @Test fun missingUserHeaderIs401() = withApp { c ->
        val n = c.create("alice")
        assertEquals(HttpStatusCode.Unauthorized, c.get("/notes/${n.id}").status)
        assertEquals(HttpStatusCode.Unauthorized, c.delete("/notes/${n.id}").status)
    }

    @Test fun existingListStillWorks() = withApp { c ->
        c.create("alice"); c.create("bob")
        assertEquals(1, c.get("/notes") { header(USER_HEADER, "alice") }.body<List<Note>>().size)
    }
}
