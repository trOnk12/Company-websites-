import io.ktor.client.request.*
import io.ktor.client.statement.*
import io.ktor.http.*
import io.ktor.server.testing.*
import kotlinx.serialization.json.*
import java.util.concurrent.atomic.AtomicInteger
import kotlin.test.*

class F2Test {
    companion object { val n = AtomicInteger() }
    private fun api(block: suspend ApplicationTestBuilder.() -> Unit) = testApplication {
        val url = "jdbc:h2:mem:f2t${n.incrementAndGet()};DB_CLOSE_DELAY=-1"
        application { todoModule(url) }
        block()
    }
    private suspend fun ApplicationTestBuilder.post(title: String?): HttpResponse = client.post("/todos") {
        contentType(ContentType.Application.Json)
        setBody(if (title == null) "{}" else buildJsonObject { put("title", title) }.toString())
    }
    private fun obj(s: String) = Json.parseToJsonElement(s).jsonObject

    @Test fun createReturns201() = api {
        val r = post("Buy milk")
        assertEquals(HttpStatusCode.Created, r.status)
        val o = obj(r.bodyAsText())
        assertEquals("Buy milk", o["title"]!!.jsonPrimitive.content)
        assertEquals(false, o["done"]!!.jsonPrimitive.boolean)
        assertNotNull(o["id"]!!.jsonPrimitive.longOrNull)
    }
    @Test fun blankTitle400() = api { assertEquals(HttpStatusCode.BadRequest, post("   ").status) }
    @Test fun missingTitle400() = api { assertEquals(HttpStatusCode.BadRequest, post(null).status) }
    @Test fun listOrderedById() = api {
        post("a"); post("b"); post("c")
        val r = client.get("/todos")
        assertEquals(HttpStatusCode.OK, r.status)
        val arr = Json.parseToJsonElement(r.bodyAsText()).jsonArray
        assertEquals(listOf("a", "b", "c"), arr.map { it.jsonObject["title"]!!.jsonPrimitive.content })
        val ids = arr.map { it.jsonObject["id"]!!.jsonPrimitive.long }
        assertEquals(ids.sorted(), ids)
    }
    @Test fun emptyList() = api { assertEquals("[]", Json.parseToJsonElement(client.get("/todos").bodyAsText()).toString()) }
    @Test fun patchDone() = api {
        val id = obj(post("x").bodyAsText())["id"]!!.jsonPrimitive.long
        val r = client.patch("/todos/$id") { contentType(ContentType.Application.Json); setBody("""{"done":true}""") }
        assertEquals(HttpStatusCode.OK, r.status)
        assertEquals(true, obj(r.bodyAsText())["done"]!!.jsonPrimitive.boolean)
        val list = Json.parseToJsonElement(client.get("/todos").bodyAsText()).jsonArray
        assertEquals(true, list.single().jsonObject["done"]!!.jsonPrimitive.boolean)
    }
    @Test fun patchMissing404() = api {
        val r = client.patch("/todos/999") { contentType(ContentType.Application.Json); setBody("""{"done":true}""") }
        assertEquals(HttpStatusCode.NotFound, r.status)
    }
    @Test fun deleteThen404() = api {
        val id = obj(post("x").bodyAsText())["id"]!!.jsonPrimitive.long
        assertEquals(HttpStatusCode.NoContent, client.delete("/todos/$id").status)
        assertEquals(HttpStatusCode.NotFound, client.delete("/todos/$id").status)
        assertEquals(0, Json.parseToJsonElement(client.get("/todos").bodyAsText()).jsonArray.size)
    }
    @Test fun badId400() = api {
        assertEquals(HttpStatusCode.BadRequest, client.delete("/todos/abc").status)
    }
    @Test fun postThenListPersists() = testApplication {
        val url = "jdbc:h2:mem:f2shared${n.incrementAndGet()};DB_CLOSE_DELAY=-1"
        application { todoModule(url) }
        client.post("/todos") { contentType(ContentType.Application.Json); setBody("""{"title":"kept"}""") }
        assertEquals(1, Json.parseToJsonElement(client.get("/todos").bodyAsText()).jsonArray.size)
    }
}
