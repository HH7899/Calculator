package com.calculator.app.data.remote

import okhttp3.RequestBody
import okhttp3.ResponseBody
import retrofit2.Response
import retrofit2.http.Body
import retrofit2.http.POST

/**
 * Retrofit 服务接口。对应原包 nc1，12 个 v2/api/ 方法。
 * 统一返回 Response<ResponseBody>，JSON 序列化在仓库层手动完成。
 */
interface ApiService {

    @POST("v2/api/announcement")
    suspend fun announcement(@Body body: RequestBody): Response<ResponseBody>

    @POST("v2/api/tools/wallpaper/categories")
    suspend fun wallpaperCategories(@Body body: RequestBody): Response<ResponseBody>

    @POST("v2/api/url")
    suspend fun videoList(@Body body: RequestBody): Response<ResponseBody>

    @POST("v2/api/tools/hot")
    suspend fun hotList(@Body body: RequestBody): Response<ResponseBody>

    @POST("v2/api/check-update")
    suspend fun checkUpdate(@Body body: RequestBody): Response<ResponseBody>

    @POST("v2/api/categories")
    suspend fun categories(@Body body: RequestBody): Response<ResponseBody>

    @POST("v2/api/tools/wallpaper/list")
    suspend fun wallpaperList(@Body body: RequestBody): Response<ResponseBody>

    @POST("v2/api/share/content")
    suspend fun shareContent(@Body body: RequestBody): Response<ResponseBody>

    @POST("v2/api/tools/parse")
    suspend fun parse(@Body body: RequestBody): Response<ResponseBody>

    @POST("v2/api/download/permit")
    suspend fun downloadPermit(@Body body: RequestBody): Response<ResponseBody>

    @POST("v2/api/report-invalid")
    suspend fun reportInvalid(@Body body: RequestBody): Response<ResponseBody>

    @POST("v2/api/tools/categories")
    suspend fun builtInCategories(@Body body: RequestBody): Response<ResponseBody>
}
