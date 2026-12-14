package dev.cyrzan.skeleton.core.sdui.impl.data.remote

import dev.cyrzan.skeleton.core.sdui.impl.Fixtures
import dev.cyrzan.skeleton.core.sdui.impl.domain.FailureReason
import kotlinx.coroutines.Dispatchers
import kotlinx.coroutines.test.runTest
import okhttp3.Interceptor
import okhttp3.MediaType.Companion.toMediaType
import okhttp3.OkHttpClient
import okhttp3.Protocol
import okhttp3.Request
import okhttp3.Response
import okhttp3.ResponseBody.Companion.toResponseBody
import org.junit.Assert.assertEquals
import org.junit.Assert.assertTrue
import org.junit.Test
import retrofit2.Retrofit
import java.util.concurrent.TimeUnit

/** No network: the "backend" is the last interceptor in the chain, like in the app's MockInterceptorTest. */
class SduiRemoteDataSourceTest {

    private var lastRequest: Request? = null

    @Test
    fun `success - placements are parsed`() = runTest {
        val result = dataSource(backend(200, Fixtures.read("valid"))).fetch(listOf("home_top_banner", "home_bottom_info"))

        result as RemoteResult.Success
        assertEquals(2, result.response.placements.getValue("home_top_banner").size)
        assertEquals("/v1/sdui/placements", lastRequest!!.url.encodedPath)
        assertEquals("home_top_banner,home_bottom_info", lastRequest!!.url.queryParameter("ids"))
    }

    @Test
    fun `context headers are sent`() = runTest {
        dataSource(backend(200, Fixtures.read("valid"))).fetch(listOf("a"))

        val request = lastRequest!!
        assertEquals("android", request.header("X-Platform"))
        assertEquals("1.2.3", request.header("X-App-Version"))
        assertEquals("1", request.header("X-SDUI-Version"))
        assertEquals("pl-PL", request.header("Accept-Language"))
    }

    @Test
    fun `401 is a silent failure, not a sign-out`() = runTest {
        val result = dataSource(backend(401, "{}")).fetch(listOf("a"))
        assertEquals(RemoteResult.Failure(FailureReason.Unauthorized), result)
    }

    @Test
    fun `server error`() = runTest {
        val result = dataSource(backend(503, "")).fetch(listOf("a"))
        assertEquals(RemoteResult.Failure(FailureReason.Http(503)), result)
    }

    @Test
    fun `body over the limit is rejected`() = runTest {
        val huge = "{\"schemaVersion\":1,\"placements\":{},\"pad\":\"" + "x".repeat(MAX_RESPONSE_BYTES.toInt()) + "\"}"
        val result = dataSource(backend(200, huge, chunked = true)).fetch(listOf("a"))
        assertEquals(RemoteResult.Failure(FailureReason.TooLarge), result)
    }

    @Test
    fun `declared content length over the limit is rejected before reading`() = runTest {
        val huge = "x".repeat(MAX_RESPONSE_BYTES.toInt() + 1)
        val result = dataSource(backend(200, huge)).fetch(listOf("a"))
        assertEquals(RemoteResult.Failure(FailureReason.TooLarge), result)
    }

    @Test
    fun `timeout`() = runTest {
        val slow = Interceptor { chain ->
            Thread.sleep(1_000)
            backend(200, Fixtures.read("valid")).intercept(chain)
        }
        val result = dataSource(slow, callTimeoutMs = 100).fetch(listOf("a"))
        assertEquals(RemoteResult.Failure(FailureReason.Timeout), result)
    }

    @Test
    fun `not a placements response`() = runTest {
        val result = dataSource(backend(200, "<html>")).fetch(listOf("a"))
        assertEquals(RemoteResult.Failure(FailureReason.Malformed("Not a JSON object")), result)
    }

    @Test
    fun `incompatible response`() = runTest {
        val result = dataSource(backend(200, Fixtures.read("future_schema"))).fetch(listOf("a"))
        assertEquals(RemoteResult.Failure(FailureReason.IncompatibleSchema(2)), result)
    }

    private fun backend(code: Int, body: String, chunked: Boolean = false) = Interceptor { chain ->
        lastRequest = chain.request()
        val responseBody = body.toResponseBody("application/json".toMediaType())
        Response.Builder()
            .request(chain.request())
            .protocol(Protocol.HTTP_1_1)
            .code(code)
            .message("Test")
            .body(
                if (chunked) {
                    // No Content-Length: only the stream check can stop it.
                    object : okhttp3.ResponseBody() {
                        override fun contentType() = responseBody.contentType()
                        override fun contentLength() = -1L
                        override fun source() = responseBody.source()
                    }
                } else {
                    responseBody
                },
            )
            .build()
    }

    private fun dataSource(backend: Interceptor, callTimeoutMs: Long = 3_000): SduiRemoteDataSource {
        val client = OkHttpClient.Builder()
            .callTimeout(callTimeoutMs, TimeUnit.MILLISECONDS)
            .addInterceptor(SduiHeadersInterceptor(appVersion = "1.2.3", language = { "pl-PL" }))
            .addInterceptor(backend)
            .build()
        val service = Retrofit.Builder()
            .baseUrl("https://api.test/")
            .client(client)
            .build()
            .create(SduiService::class.java)
        return SduiRemoteDataSource(service, parsingDispatcher = Dispatchers.Unconfined)
    }
}
