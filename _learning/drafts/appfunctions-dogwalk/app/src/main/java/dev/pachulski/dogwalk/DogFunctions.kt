package dev.pachulski.dogwalk

import androidx.appfunctions.AppFunctionDeclaration
import androidx.appfunctions.AppFunctionSerializable
import androidx.appfunctions.AppFunctionService
import androidx.appfunctions.AppFunctionServiceEntryPoint
import java.time.LocalDate

/** How active the dog was on one day. */
@AppFunctionSerializable(isDescribedByKDoc = true)
data class DayActivity(
    /** The day this summary covers. */
    val date: LocalDate,
    /** Minutes the dog spent walking or running. */
    val activeMinutes: Int,
    /** The owner's daily goal, in active minutes. */
    val goalMinutes: Int,
)

@AppFunctionServiceEntryPoint(
    serviceName = "DogAppFunctionService",
    appFunctionXmlFileName = "dog_functions",
)
abstract class BaseDogAppFunctionService : AppFunctionService() {

    /**
     * Returns how active the dog was on a given day.
     *
     * @param date The day to summarise. Leave it out for today.
     * @return Active minutes for that day and the owner's daily goal.
     */
    @AppFunctionDeclaration(isDescribedByKDoc = true)
    suspend fun getDayActivity(date: LocalDate? = null): DayActivity {
        val day = date ?: LocalDate.now()
        return DayActivity(day, WalkLog.activeMinutesOn(day), goalMinutes = 60)
    }
}

/** Stand-in for the app's database: the walks the app recorded, in minutes. */
object WalkLog {
    private val walks = mutableMapOf<LocalDate, List<Int>>()
    fun record(day: LocalDate, minutes: Int) { walks[day] = walks[day].orEmpty() + minutes }
    fun activeMinutesOn(day: LocalDate): Int = walks[day].orEmpty().sum()
}
