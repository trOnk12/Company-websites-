import io.ktor.client.call.*
import io.ktor.client.plugins.contentnegotiation.*
import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.serialization.kotlinx.json.*
import io.ktor.server.testing.*
import kotlin.test.Test
import kotlin.test.assertEquals

class NotesTest {
    private fun withApp(block: suspend ApplicationTestBuilder.(io.ktor.client.HttpClient) -> Unit) = testApplication {
        application { notesModule() }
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

    @Test fun putWithBadBodyIs400() = withApp { c ->
        val n = c.create("alice")
        val r = c.put("/notes/${n.id}") {
            header(USER_HEADER, "alice"); contentType(ContentType.Application.Json); setBody("{nope")
        }
        assertEquals(HttpStatusCode.BadRequest, r.status)
    }

    @Test fun deleteReturns204ThenNoteIsGone() = withApp { c ->
        val n = c.create("alice")
        assertEquals(HttpStatusCode.NoContent, c.delete("/notes/${n.id}") { header(USER_HEADER, "alice") }.status)
        assertEquals(HttpStatusCode.NotFound, c.get("/notes/${n.id}") { header(USER_HEADER, "alice") }.status)
    }

    @Test fun missingNoteIs404() = withApp { c ->
        for (m in listOf(HttpMethod.Get, HttpMethod.Put, HttpMethod.Delete)) {
            val r = c.request("/notes/999") {
                method = m; header(USER_HEADER, "alice")
                contentType(ContentType.Application.Json); setBody(NoteInput("a", "b"))
            }
            assertEquals(HttpStatusCode.NotFound, r.status, "$m")
        }
    }

    @Test fun nonNumericIdIs400() = withApp { c ->
        for (m in listOf(HttpMethod.Get, HttpMethod.Put, HttpMethod.Delete)) {
            val r = c.request("/notes/abc") {
                method = m; header(USER_HEADER, "alice")
                contentType(ContentType.Application.Json); setBody(NoteInput("a", "b"))
            }
            assertEquals(HttpStatusCode.BadRequest, r.status, "$m")
        }
    }

    @Test fun otherUsersNoteIs404AndUntouched() = withApp { c ->
        val n = c.create("alice")
        assertEquals(HttpStatusCode.NotFound, c.get("/notes/${n.id}") { header(USER_HEADER, "bob") }.status)
        val put = c.put("/notes/${n.id}") {
            header(USER_HEADER, "bob"); contentType(ContentType.Application.Json); setBody(NoteInput("x", "y"))
        }
        assertEquals(HttpStatusCode.NotFound, put.status)
        assertEquals(HttpStatusCode.NotFound, c.delete("/notes/${n.id}") { header(USER_HEADER, "bob") }.status)
        assertEquals(n, c.get("/notes/${n.id}") { header(USER_HEADER, "alice") }.body<Note>())
    }

    @Test fun missingUserHeaderIs401() = withApp { c ->
        val n = c.create("alice")
        assertEquals(HttpStatusCode.Unauthorized, c.get("/notes/${n.id}").status)
    }

    @Test fun listStillWorks() = withApp { c ->
        c.create("alice"); c.create("bob")
        val list = c.get("/notes") { header(USER_HEADER, "alice") }.body<List<Note>>()
        assertEquals(1, list.size)
    }
}
