package com.example.deepfocus.ui.focus

// Milliseconds as a clock: 65_000 -> "01:05". From one hour on, hours come first: 5_400_000 -> "1:30:00".
// Rounds UP to the next second, so a 1-minute timer starts at 01:00 (not 00:59)
// and shows 00:00 only when the time is really up.
fun formatTime(ms: Long): String {
    val totalSeconds = (ms + 999) / 1000
    val hours = totalSeconds / 3600
    val minutes = totalSeconds % 3600 / 60
    val seconds = totalSeconds % 60
    val minutesAndSeconds = "${minutes.twoDigits()}:${seconds.twoDigits()}"
    return if (hours > 0) "$hours:$minutesAndSeconds" else minutesAndSeconds
}

// 5 -> "05". padStart instead of String.format: format can print other digits in some languages.
private fun Long.twoDigits(): String = toString().padStart(2, '0')
