package demo

import kotlinx.coroutines.flow.Flow
import kotlinx.coroutines.flow.flowOf
import model.Address

class User(val name: String, val age: Int?)

class NetworkException(message: String) : Exception(message)

sealed class LoadState {
    object Loading : LoadState()
    data class Done(val user: User) : LoadState()
    data class Failed(val reason: String) : LoadState()
}

interface Listener { fun onUser(user: User) }

class Repo {
    val users: Flow<User> = flowOf(User("Ada", 36), User("Ben", null))
    fun ages(): List<Int> = listOf(36, 41)
    fun maybeAge(): Int? = 36
    fun address(): Address = Address("Main St")
    fun state(): LoadState = LoadState.Done(User("Ada", 36))

    // No @Throws: Swift can't catch this.
    suspend fun load(id: Int): User {
        if (id < 0) throw NetworkException("no user $id")
        return User("Ada", 36)
    }

    @Throws(NetworkException::class, kotlin.coroutines.cancellation.CancellationException::class)
    suspend fun loadChecked(id: Int): User = load(id)

    fun crash(): Int = throw IllegalStateException("boom from Kotlin")

    // Kotlin keeps a Swift object: who frees it, and when?
    private var held: Listener? = null
    fun hold(listener: Listener) { held = listener }
    fun release() { held = null }
}
