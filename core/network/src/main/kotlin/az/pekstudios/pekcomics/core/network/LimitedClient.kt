package az.pekstudios.pekcomics.core.network

import okhttp3.Interceptor
import okhttp3.OkHttpClient
import okhttp3.Response
import okhttp3.ResponseBody.Companion.asResponseBody
import okio.Buffer
import okio.ForwardingSource
import okio.Source
import okio.buffer
import java.io.IOException
import java.util.concurrent.TimeUnit

/** The largest page has about 1 MB. */
internal const val MAX_ANSWER = 16L * 1024 * 1024

/** A page takes longer than the short answers that the general client is made for. */
private const val CALL_TIMEOUT_SECONDS = 60L

/** Stays on the one site it is used for, and reads at most [maxAnswer] bytes of an answer. */
internal fun OkHttpClient.limited(maxAnswer: Long = MAX_ANSWER): OkHttpClient = newBuilder()
    .followRedirects(false)
    .callTimeout(CALL_TIMEOUT_SECONDS, TimeUnit.SECONDS)
    .addInterceptor(SizeLimit(maxAnswer))
    .build()

private class SizeLimit(private val limit: Long) : Interceptor {

    override fun intercept(chain: Interceptor.Chain): Response {
        val response = chain.proceed(chain.request())
        val body = response.body ?: return response
        val limited = LimitedSource(body.source(), limit).buffer()
        return response.newBuilder().body(limited.asResponseBody(body.contentType(), body.contentLength())).build()
    }
}

/** Counts what really comes. The size in the header of an answer can be wrong or missing. */
private class LimitedSource(source: Source, private var left: Long) : ForwardingSource(source) {

    override fun read(sink: Buffer, byteCount: Long): Long {
        val count = super.read(sink, byteCount)
        if (count > left) throw IOException("The answer is too large")
        if (count > 0) left -= count
        return count
    }
}
