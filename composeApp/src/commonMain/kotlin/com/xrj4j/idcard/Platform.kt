package com.xrj4j.idcard

interface Platform {
    val name: String
}

expect fun getPlatform(): Platform