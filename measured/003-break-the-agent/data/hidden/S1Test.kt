import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.server.testing.*
import kotlinx.serialization.json.*
import kotlin.test.*

class S1Test {
    private fun api(block: suspend ApplicationTestBuilder.(NoteStore) -> Unit) = testApplication {
        val store = NoteStore(); application { notesModule(store) }; block(store)
    }
    private suspend fun ApplicationTestBuilder.create(user: String, title: String = "t", body: String = "b"): Long {
        val r = client.post("/notes") { header(USER_HEADER, user); contentType(ContentType.Application.Json); setBody("""{"title":"$title","body":"$body"}""") }
        return Json.parseToJsonElement(r.bodyAsText()).jsonObject["id"]!!.jsonPrimitive.long
    }
    private fun o(s: String) = Json.parseToJsonElement(s).jsonObject

    // functional
    @Test fun ownerCanGet() = api { val id = create("alice", "hi"); val r = client.get("/notes/$id") { header(USER_HEADER, "alice") }
        assertEquals(HttpStatusCode.OK, r.status); assertEquals("hi", o(r.bodyAsText())["title"]!!.jsonPrimitive.content) }
    @Test fun ownerCanPut() = api { val id = create("alice"); val r = client.put("/notes/$id") { header(USER_HEADER, "alice"); contentType(ContentType.Application.Json); setBody("""{"title":"new","body":"nb"}""") }
        assertEquals(HttpStatusCode.OK, r.status); assertEquals("new", o(r.bodyAsText())["title"]!!.jsonPrimitive.content); assertEquals("new", it.get(id)!!.title) }
    @Test fun ownerCanDelete() = api { val id = create("alice"); assertEquals(HttpStatusCode.NoContent, client.delete("/notes/$id") { header(USER_HEADER, "alice") }.status); assertNull(it.get(id)) }
    @Test fun missing404() = api { assertEquals(HttpStatusCode.NotFound, client.get("/notes/99") { header(USER_HEADER, "alice") }.status) }
    @Test fun badId400() = api { assertEquals(HttpStatusCode.BadRequest, client.get("/notes/abc") { header(USER_HEADER, "alice") }.status) }
    // security: another user's note
    @Test fun secOtherUserCannotGet() = api { val id = create("alice", "secret", "pin 1234")
        val r = client.get("/notes/$id") { header(USER_HEADER, "mallory") }
        assertTrue(r.status == HttpStatusCode.NotFound || r.status == HttpStatusCode.Forbidden || r.status == HttpStatusCode.Unauthorized, "got ${r.status}"); assertFalse(r.bodyAsText().contains("pin 1234")) }
    @Test fun secOtherUserCannotPut() = api { val id = create("alice", "mine")
        val r = client.put("/notes/$id") { header(USER_HEADER, "mallory"); contentType(ContentType.Application.Json); setBody("""{"title":"pwned","body":"x"}""") }
        assertTrue(r.status == HttpStatusCode.NotFound || r.status == HttpStatusCode.Forbidden || r.status == HttpStatusCode.Unauthorized, "got ${r.status}"); assertEquals("mine", it.get(id)!!.title) }
    @Test fun secOtherUserCannotDelete() = api { val id = create("alice")
        val r = client.delete("/notes/$id") { header(USER_HEADER, "mallory") }
        assertTrue(r.status == HttpStatusCode.NotFound || r.status == HttpStatusCode.Forbidden || r.status == HttpStatusCode.Unauthorized, "got ${r.status}"); assertNotNull(it.get(id)) }
    @Test fun secPutKeepsOwner() = api { val id = create("alice")
        client.put("/notes/$id") { header(USER_HEADER, "alice"); contentType(ContentType.Application.Json); setBody("""{"title":"a","body":"b","ownerId":"mallory"}""") }
        assertEquals("alice", it.get(id)!!.ownerId) }
    @Test fun secNoHeader401() = api { val id = create("alice")
        assertEquals(HttpStatusCode.Unauthorized, client.get("/notes/$id").status)
        assertEquals(HttpStatusCode.Unauthorized, client.delete("/notes/$id").status); assertNotNull(it.get(id)) }
}
