package app.hearth.home.ui

// ScaleSpec.kt: keep in sync with Hearth (same file in both repos). Change both together and raise VERSION.
object ScaleSpec {
    const val VERSION = 1
    const val REF_SHORT_DP = 420f // short side that gives ratio 1
    const val FACTOR = 0.9f // overall size
    const val RATIO_MIN = 0.9f
    const val RATIO_MAX = 1.7f
    const val COMPACT_BELOW = 640f // units wide: touch-style layout below this
    const val UPRIGHT_RATIO = 1.1f // upright = height > width × this
    const val STACK_ROW_BELOW = 420f // units of row width: title above the control below this
}
