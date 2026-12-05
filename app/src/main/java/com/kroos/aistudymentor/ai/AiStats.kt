package com.kroos.aistudymentor.ai

object AiStats {
    var apiCalls  = 0
    var cacheHits = 0

    val total: Int get() = apiCalls + cacheHits

    val savedPercent: Int
        get() = if (total == 0) 0 else cacheHits * 100 / total
}
