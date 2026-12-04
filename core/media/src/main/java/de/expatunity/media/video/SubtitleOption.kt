package de.expatunity.media.video

data class SubtitleOption(
    val id: String?,         // null = Off
    val label: String,
    val isSelected: Boolean,
) {
    val isOff get() = id == null
}