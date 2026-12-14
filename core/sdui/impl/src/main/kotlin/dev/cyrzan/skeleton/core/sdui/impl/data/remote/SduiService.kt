package dev.cyrzan.skeleton.core.sdui.impl.data.remote

import okhttp3.ResponseBody
import retrofit2.http.GET
import retrofit2.http.Query
import retrofit2.http.Streaming

internal interface SduiService {

    /**
     * Raw body, not a converted DTO: the size limit is enforced on the stream before anything is read
     * into memory, and sections are parsed one by one (`SduiParser`).
     *
     * @param ids comma-separated placement ids, e.g. `home_top_banner,home_bottom_info`.
     */
    @Streaming
    @GET("v1/sdui/placements")
    suspend fun placements(@Query("ids") ids: String): ResponseBody
}
