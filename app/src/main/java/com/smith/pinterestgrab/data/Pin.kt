package com.smith.pinterestgrab.data

/**
 * One result row. A pin can have an image, a video, or both.
 * imageUrl = best display size, origUrl = full resolution (may be null).
 */
data class Pin(
    val id: String,
    val imageUrl: String,
    val origUrl: String?,
    val videoUrl: String?,
    val videoLabel: String?,
    val pinUrl: String
)
