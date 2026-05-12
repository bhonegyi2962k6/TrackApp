package com.example.trackapp.network

import okhttp3.MultipartBody
import okhttp3.RequestBody
import retrofit2.Call
import retrofit2.http.*

interface ApiService {

    @FormUrlEncoded
    @POST("register.php")
    fun registerUser(
        @Field("full_name") fullName: String,
        @Field("username") username: String,
        @Field("email") email: String,
        @Field("password") password: String
    ): Call<RegisterResponse>

    @FormUrlEncoded
    @POST("login.php")
    fun loginUser(
        @Field("email") email: String,
        @Field("password") password: String
    ): Call<LoginResponse>

    @GET("home.php")
    fun getHomeData(): Call<HomeResponse>

    @GET("browse.php")
    fun getBrowseData(
        @Query("type") type: String? = null,
        @Query("search") search: String? = null
    ): Call<BrowseResponse>

    @GET("getMovieDetail.php")
    fun getMovieDetail(
        @Query("media_id") mediaId: Int,
        @Query("user_id") userId: Int
    ): Call<MovieDetailResponse>

    @FormUrlEncoded
    @POST("toggleFavourite.php")
    fun toggleFavourite(
        @Field("user_id") userId: Int,
        @Field("media_id") mediaId: Int
    ): Call<SimpleResponse>

    @FormUrlEncoded
    @POST("addReview.php")
    fun addReview(
        @Field("user_id") userId: Int,
        @Field("media_id") mediaId: Int,
        @Field("rating") rating: Float,
        @Field("comment") comment: String
    ): Call<SimpleResponse>

    @GET("getMusicPlaylist.php")
    fun getMusicPlaylists(
        @Query("user_id") userId: Int
    ): Call<MusicPlaylistResponse>

    @FormUrlEncoded
    @POST("createMusicPlaylist.php")
    fun createMusicPlaylist(
        @Field("user_id") userId: Int,
        @Field("playlist_name") playlistName: String
    ): Call<CreatePlaylistResponse>

    @GET("getPlaylistSongs.php")
    fun getPlaylistSongs(
        @Query("playlist_id") playlistId: Int
    ): Call<PlaylistSongsResponse>

    @GET("getAllMusicForPlaylist.php")
    fun getAllMusicForPlaylist(
        @Query("playlist_id") playlistId: Int
    ): Call<AllMusicResponse>

    @FormUrlEncoded
    @POST("addSongToPlaylist.php")
    fun addSongToPlaylist(
        @Field("playlist_id") playlistId: Int,
        @Field("media_id") mediaId: Int
    ): Call<SimpleResponse>

    @FormUrlEncoded
    @POST("removeSongFromPlaylist.php")
    fun removeSongFromPlaylist(
        @Field("playlist_id") playlistId: Int,
        @Field("media_id") mediaId: Int
    ): Call<SimpleResponse>

    @FormUrlEncoded
    @POST("deletePlaylist.php")
    fun deletePlaylist(
        @Field("playlist_id") playlistId: Int,
        @Field("user_id") userId: Int
    ): Call<SimpleResponse>

    @Multipart
    @POST("uploadPlaylistCover.php")
    fun uploadPlaylistCover(
        @Part("user_id") userId: RequestBody,
        @Part("playlist_id") playlistId: RequestBody,
        @Part cover: MultipartBody.Part
    ): Call<UploadPlaylistCoverResponse>

    @GET("getProfile.php")
    fun getProfile(
        @Query("user_id") userId: Int
    ): Call<ProfileResponse>

    @FormUrlEncoded
    @POST("updateProfile.php")
    fun updateProfile(
        @Field("user_id") userId: Int,
        @Field("full_name") fullName: String,
        @Field("username") username: String,
        @Field("email") email: String
    ): Call<BasicResponse>

    @FormUrlEncoded
    @POST("changePassword.php")
    fun changePassword(
        @Field("user_id") userId: Int,
        @Field("current_password") currentPassword: String,
        @Field("new_password") newPassword: String
    ): Call<BasicResponse>

    @Multipart
    @POST("uploadProfileImage.php")
    fun uploadProfileImage(
        @Part("user_id") userId: RequestBody,
        @Part image: MultipartBody.Part
    ): Call<UploadProfileImageResponse>
}