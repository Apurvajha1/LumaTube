package com.lumatube.app.data.remote

import okhttp3.OkHttpClient
import okhttp3.RequestBody.Companion.toRequestBody
import org.schabi.newpipe.extractor.downloader.Downloader
import org.schabi.newpipe.extractor.downloader.Request
import org.schabi.newpipe.extractor.downloader.Response
import org.schabi.newpipe.extractor.exceptions.ReCaptchaException
import java.io.IOException

class OkHttpDownloader(
    private val client: OkHttpClient,
    private val cookieProvider: () -> String = { "" }
) : Downloader() {

    @Throws(IOException::class, ReCaptchaException::class)
    override fun execute(request: Request): Response {
        val httpMethod = request.httpMethod()
        val url = request.url()
        val headers = request.headers()
        val dataToSend = request.dataToSend()

        val requiresBody = httpMethod.equals("POST", ignoreCase = true) ||
            httpMethod.equals("PUT", ignoreCase = true) ||
            httpMethod.equals("PATCH", ignoreCase = true)

        val requestBody = when {
            dataToSend != null -> dataToSend.toRequestBody(null)
            requiresBody -> ByteArray(0).toRequestBody(null)
            else -> null
        }

        val okRequestBuilder = okhttp3.Request.Builder()
            .method(httpMethod, requestBody)
            .url(url)
            .header("User-Agent", DEFAULT_USER_AGENT)

        val authCookie = cookieProvider().trim()
        if (authCookie.isNotEmpty() && (url.contains("youtube.com") || url.contains("googlevideo.com"))) {
            okRequestBuilder.header("Cookie", authCookie)
        }

        for ((headerName, headerValues) in headers) {
            if (headerName.equals("Cookie", ignoreCase = true) && authCookie.isNotEmpty()) {
                continue
            }
            if (headerValues.size > 1) {
                okRequestBuilder.removeHeader(headerName)
                for (value in headerValues) {
                    okRequestBuilder.addHeader(headerName, value)
                }
            } else if (headerValues.size == 1) {
                okRequestBuilder.header(headerName, headerValues[0])
            }
        }

        client.newCall(okRequestBuilder.build()).execute().use { okResponse ->
            if (okResponse.code == 429) {
                throw ReCaptchaException("reCaptcha Challenge requested", url)
            }
            val responseBody = okResponse.body?.string()
            val latestUrl = okResponse.request.url.toString()

            return Response(
                okResponse.code,
                okResponse.message,
                okResponse.headers.toMultimap(),
                responseBody,
                latestUrl
            )
        }
    }

    companion object {
        const val DEFAULT_USER_AGENT =
            "Mozilla/5.0 (Windows NT 10.0; Win64; x64; rv:140.0) Gecko/20100101 Firefox/140.0"
    }
}
