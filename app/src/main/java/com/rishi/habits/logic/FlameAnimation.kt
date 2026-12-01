package com.rishi.habits.logic

// The streak fire flickers only for a live streak with system animations on.
fun flameAnimates(current: Int, animationsOn: Boolean): Boolean = current > 0 && animationsOn
