package app.cairn.frontend

import kotlinx.coroutines.flow.MutableSharedFlow

/** Controller buttons that Compose does not handle by itself. */
enum class Pad { L1, R1, L2, R2, X, Y, START, SELECT }

object InputBus {
    val events = MutableSharedFlow<Pad>(extraBufferCapacity = 8)
}
