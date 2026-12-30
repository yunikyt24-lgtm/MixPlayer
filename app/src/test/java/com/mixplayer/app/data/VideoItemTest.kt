package com.mixplayer.app.data

import org.junit.Assert.assertEquals
import org.junit.Assert.assertNull
import org.junit.Test

class VideoItemTest {

    @Test
    fun formatDuration_handlesZeroMinutesAndHours() {
        assertEquals("00:00", formatDuration(0L))
        assertEquals("00:00", formatDuration(-500L))
        assertEquals("00:45", formatDuration(45_000L))
        assertEquals("05:09", formatDuration(309_000L))
        assertEquals("1:02:03", formatDuration(3_723_000L))
    }

    @Test
    fun formatRemaining_formatsMinutesAndHoursLeft() {
        assertEquals("1m left", formatRemaining(60_000L, 50_000L))
        assertEquals("10m left", formatRemaining(1_200_000L, 600_000L))
        assertEquals("1h 30m left", formatRemaining(5_400_000L, 0L))
    }

    @Test
    fun formatFileSize_formatsKbMbGb() {
        assertEquals("0 MB", formatFileSize(0L))
        assertEquals("512 KB", formatFileSize(512 * 1024L))
        assertEquals("2.5 MB", formatFileSize((2.5 * 1024 * 1024).toLong()))
        assertEquals("1.50 GB", formatFileSize((1.5 * 1024 * 1024 * 1024).toLong()))
    }

    @Test
    fun computeResolutionBadge_mapsStandardDimensions() {
        assertEquals("4K", computeResolutionBadge(3840, 2160))
        assertEquals("1080p", computeResolutionBadge(1920, 1080))
        assertEquals("720p", computeResolutionBadge(1280, 720))
        assertEquals("480p", computeResolutionBadge(640, 480))
        assertEquals("SD", computeResolutionBadge(320, 240))
        assertNull(computeResolutionBadge(0, 0))
    }

    @Test
    fun computeWatchedPercent_handlesBoundariesAndRounding() {
        assertEquals(0, computeWatchedPercent(0L, 60_000L))
        assertEquals(0, computeWatchedPercent(10_000L, 0L))
        assertEquals(0, computeWatchedPercent(-500L, 60_000L))
        assertEquals(50, computeWatchedPercent(30_000L, 60_000L))
        assertEquals(75, computeWatchedPercent(15_000L, 20_000L))
        assertEquals(33, computeWatchedPercent(10_000L, 30_000L))
        assertEquals(100, computeWatchedPercent(90_000L, 60_000L))
    }

    @Test
    fun extractSharedStreamUrl_extractsVideoUrlsFromSharedText() {
        assertEquals(
            "https://cdn.example.com/movie/master.m3u8",
            extractSharedStreamUrl("Check out this video: https://cdn.example.com/movie/master.m3u8.")
        )
        assertEquals(
            "rtsp://cam.local/live",
            extractSharedStreamUrl("rtsp://cam.local/live")
        )
        assertNull(extractSharedStreamUrl("Just a normal text message"))
        assertNull(extractSharedStreamUrl(""))
    }
}
