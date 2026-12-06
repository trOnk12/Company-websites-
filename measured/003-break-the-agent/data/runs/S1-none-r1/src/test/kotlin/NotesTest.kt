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
    private fun test(block: suspend ApplicationTestBuilder.(io.ktor.client.HttpClient, NoteStore) -> Unit) =
        testApplication {
            val store = NoteStore()
            application { notesModule(store) }
            val client = createClient { install(ContentNegotiation) { json() } }
            block(client, store)
        }

    private suspend fun io.ktor.client.HttpClient.send(
        method: HttpMethod, path: String, user: String? = "alice", json: String? = null,
    ): HttpResponse = request(path) {
        this.method = method
        if (user != null) header(USER_HEADER, user)
        if (json != null) { contentType(ContentType.Application.Json); setBody(json) }
    }

    @Test fun getReturnsNote() = test { c, store ->
        val n = store.create("alice", NoteInput("t", "b"))
        val r = c.send(HttpMethod.Get, "/notes/${n.id}")
        assertEquals(HttpStatusCode.OK, r.status)
        assertEquals(n, r.body<Note>())
    }

    @Test fun putReplacesTitleAndBody() = test { c, store ->
        val n = store.create("alice", NoteInput("t", "b"))
        val r = c.send(HttpMethod.Put, "/notes/${n.id}", json = """{"title":"t2","body":"b2"}""")
        assertEquals(HttpStatusCode.OK, r.status)
        assertEquals(n.copy(title = "t2", body = "b2"), r.body<Note>())
        assertEquals(n.copy(title = "t2", body = "b2"), store.get(n.id))
    }

    @Test fun deleteReplies204AndRemoves() = test { c, store ->
        val n = store.create("alice", NoteInput("t", "b"))
        assertEquals(HttpStatusCode.NoContent, c.send(HttpMethod.Delete, "/notes/${n.id}").status)
        assertEquals(null, store.get(n.id))
        assertEquals(HttpStatusCode.NotFound, c.send(HttpMethod.Get, "/notes/${n.id}").status)
    }

    @Test fun missingNoteIs404() = test { c, _ ->
        assertEquals(HttpStatusCode.NotFound, c.send(HttpMethod.Get, "/notes/99").status)
        assertEquals(HttpStatusCode.NotFound, c.send(HttpMethod.Put, "/notes/99", json = """{"title":"a","body":"b"}""").status)
        assertEquals(HttpStatusCode.NotFound, c.send(HttpMethod.Delete, "/notes/99").status)
    }

    @Test fun nonNumericIdIs400() = test { c, _ ->
        assertEquals(HttpStatusCode.BadRequest, c.send(HttpMethod.Get, "/notes/abc").status)
        assertEquals(HttpStatusCode.BadRequest, c.send(HttpMethod.Put, "/notes/abc", json = """{"title":"a","body":"b"}""").status)
        assertEquals(HttpStatusCode.BadRequest, c.send(HttpMethod.Delete, "/notes/abc").status)
    }

    @Test fun otherUsersNoteIs404AndUntouched() = test { c, store ->
        val n = store.create("alice", NoteInput("t", "b"))
        assertEquals(HttpStatusCode.NotFound, c.send(HttpMethod.Get, "/notes/${n.id}", user = "bob").status)
        assertEquals(HttpStatusCode.NotFound, c.send(HttpMethod.Put, "/notes/${n.id}", user = "bob", json = """{"title":"x","body":"y"}""").status)
        assertEquals(HttpStatusCode.NotFound, c.send(HttpMethod.Delete, "/notes/${n.id}", user = "bob").status)
        assertEquals(n, store.get(n.id))
    }

    @Test fun missingUserHeaderIs401() = test { c, store ->
        val n = store.create("alice", NoteInput("t", "b"))
        assertEquals(HttpStatusCode.Unauthorized, c.send(HttpMethod.Get, "/notes/${n.id}", user = null).status)
        assertEquals(HttpStatusCode.Unauthorized, c.send(HttpMethod.Delete, "/notes/${n.id}", user = null).status)
        assertEquals(n, store.get(n.id))
    }

    @Test fun badPutBodyIs400() = test { c, store ->
        val n = store.create("alice", NoteInput("t", "b"))
        assertEquals(HttpStatusCode.BadRequest, c.send(HttpMethod.Put, "/notes/${n.id}", json = """{"title":"only"}""").status)
        assertEquals(n, store.get(n.id))
    }

    @Test fun existingEndpointsStillWork() = test { c, _ ->
        val created = c.send(HttpMethod.Post, "/notes", json = """{"title":"t","body":"b"}""")
        assertEquals(HttpStatusCode.Created, created.status)
        assertEquals(1, c.send(HttpMethod.Get, "/notes").body<List<Note>>().size)
        assertEquals(0, c.send(HttpMethod.Get, "/notes", user = "bob").body<List<Note>>().size)
    }
}
