package com.example.trackapp.network

data class RegisterRequest(
    val full_name: String,
    val username: String,
    val email: String,
    val password: String
)

data class LoginRequest(
    val email: String,
    val password: String
)

data class LoginResponse(
    val success: Boolean,
    val message: String,
    val user: User?
)

data class User(
    val user_id: Int,
    val full_name: String,
    val username: String,
    val email: String,
    val profile_image: String
)

data class Media(
    val media_id: Int,
    val title: String,
    val description: String?,
    val media_type: String,
    val release_year: String?,
    val duration: String?,
    val thumbnail: String,
    val media_url: String,
    val is_trending: Int,
    val is_featured: Int,
    val genre_name: String?,
    val director_name: String?,
    val album_title: String?,
    val artist: String?,
    val avg_rating: Float?,
    val rating_count: Int?
)

data class ProfileResponse(
    val success: Boolean,
    val message: String,
    val user: User?
)

data class MovieDetailResponse(
    val success: Boolean,
    val movie: MovieDetail?,
    val actors: List<Actor>,
    val reviews: List<MovieReview>,
    val is_favourite: Boolean
)

data class MovieDetail(
    val media_id: Int,
    val title: String,
    val description: String?,
    val thumbnail: String?,
    val media_url: String?,
    val release_year: String?,
    val duration: String?,
    val genre_name: String?,
    val director_name: String?,
    val director_image: String?,
    val average_rating: String?
)

data class Actor(
    val actor_id: Int,
    val actor_name: String,
    val role_name: String?,
    val profile_image: String?
)

data class MovieReview(
    val username: String,
    val rating: String?,
    val comment: String?,
    val created_at: String
)

data class SimpleResponse(
    val success: Boolean,
    val message: String
)

data class HomeResponse(
    val success: Boolean,
    val message: String,
    val trending: List<Media>,
    val movies: List<Media>,
    val music: List<Media>
)

data class BrowseResponse(
    val success: Boolean,
    val message: String,
    val media: List<Media>
)

data class MusicPlaylistResponse(
    val success: Boolean,
    val message: String,
    val my_playlists: List<MusicPlaylist>,
    val collaborative_playlists: List<MusicPlaylist>
)

data class MusicPlaylist(
    val playlist_id: Int,
    val user_id: Int?,
    val username: String?,
    val playlist_name: String,
    val description: String?,
    val total_tracks: Int,
    val cover_image: String?,
    val created_at: String?
)

data class CreatePlaylistResponse(
    val success: Boolean,
    val message: String,
    val playlist_id: Int?
)

data class PlaylistSongsResponse(
    val success: Boolean,
    val message: String,
    val songs: List<PlaylistSong>
)

data class PlaylistSong(
    val media_id: Int,
    val title: String,
    val description: String?,
    val file_path: String,
    val thumbnail: String?,
    val duration: String?,
    val artist_name: String?
)

data class AllMusicResponse(
    val success: Boolean,
    val message: String,
    val music: List<PlaylistSong>
)

data class BasicResponse(
    val success: Boolean,
    val message: String
)

data class UploadProfileImageResponse(
    val success: Boolean,
    val message: String,
    val profile_image: String?
)

data class UploadPlaylistCoverResponse(
    val success: Boolean,
    val message: String,
    val cover_image: String?
)