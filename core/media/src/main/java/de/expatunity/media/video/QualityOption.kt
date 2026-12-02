package de.expatunity.media.video

data class QualityOption(
    val height: Int,
    val isSelected: Boolean
){
    val isAuto get() = height == 0
    val label get() = if (isAuto) "Auto" else "${height}p"
}