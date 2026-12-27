package com.example.deepfocus.ui.progress

import android.os.Build
import androidx.annotation.RequiresApi
import java.time.LocalDate


@RequiresApi(Build.VERSION_CODES.O)
fun calculateStreak(dates: Set<LocalDate>, today: LocalDate) : Int {
    // 1. Start from today, or from yesterday if today isn't in the set
    var day = if (today in dates) today else today.minusDays(1)
    var streak = 0

    // 2. Your part: while `day` is in `dates`,
    //    add 1 to streak and move `day` back by one day

    while(day in dates){
        streak++
        day =  day.minusDays(1)

    }

    return streak
}