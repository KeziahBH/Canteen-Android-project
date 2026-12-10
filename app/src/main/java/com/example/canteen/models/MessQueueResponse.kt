package com.example.canteen.models

data class MessQueueResponse(
    val waitingCount: Int = 0,
    val preparingCount: Int = 0,
    val readyCount: Int = 0,
    val estimatedWaitMinutes: Int = 0,
    val nowServingTokens: List<String> = emptyList(),
    val activeQueue: List<Order> = emptyList()
)
