package com.workflow360.app.core

/** Wraps "what time is it?" so tests can freeze the clock. */
fun interface TimeProvider {
    fun now(): Long
}

object SystemTimeProvider : TimeProvider {
    override fun now(): Long = System.currentTimeMillis()
}
