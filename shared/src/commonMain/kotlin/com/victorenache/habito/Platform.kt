package com.victorenache.habito

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform