package com.metrolist.shared.state

import com.metrolist.shared.db.MusicDatabase
import com.metrolist.shared.db.entities.SongEntity
import com.metrolist.shared.db.withDatabaseTransaction
import com.metrolist.shared.model.SongItem
import com.metrolist.shared.model.isPodcast

object LegacyEpisodeProgress {
    suspend fun resumePosition(
        database: MusicDatabase,
        song: SongItem,
        requestedPositionMs: Long? = null,
        durationMs: Long = song.duration?.times(1000L) ?: 0L,
    ): Long {
        if (requestedPositionMs != null || !song.isPodcast) return requestedPositionMs?.coerceAtLeast(0L) ?: 0L
        val stored = database.dao().getSongById(song.id)?.song
        return podcastResumePosition(
            song,
            savedPositionMs = stored?.playbackPosition,
            durationMs = durationMs.takeIf { it > 0L } ?: (stored?.duration?.toLong() ?: 0L) * 1000L,
        )
    }

    suspend fun updatePlaybackPosition(
        database: MusicDatabase,
        song: SongItem,
        positionMs: Long,
        durationMs: Long = song.duration?.times(1000L) ?: 0L,
        updateMetadata: Boolean = true,
    ) {
        if (!updateMetadata && database.dao().updatePlaybackPosition(song.id, positionMs) > 0) return
        database.withDatabaseTransaction {
            val existing = database.dao().getSongById(song.id)?.song
            database.dao().upsert(
                existing?.copy(
                    title = song.title,
                    duration = durationMs.takeIf { it > 0L }?.div(1000L)?.toInt() ?: existing.duration,
                    thumbnailUrl = song.thumbnail ?: existing.thumbnailUrl,
                    albumId = song.podcastId ?: song.album?.id ?: existing.albumId,
                    albumName = song.album?.name ?: existing.albumName,
                    isEpisode = true,
                    playbackPosition = positionMs,
                ) ?: SongEntity(
                    id = song.id,
                    title = song.title,
                    duration = durationMs.takeIf { it > 0L }?.div(1000L)?.toInt() ?: -1,
                    thumbnailUrl = song.thumbnail,
                    albumId = song.podcastId ?: song.album?.id,
                    albumName = song.album?.name,
                    isEpisode = true,
                    playbackPosition = positionMs,
                ),
            )
        }
    }
}
