package com.seguraturbo.app.model

/** Modo de tema escolhido pelo usuário: sistema, claro, escuro, AMOLED ou HyperGlass. */
enum class TemaModo {
    SISTEMA,
    CLARO,
    ESCURO,

    /** Escuro com preto puro para economizar bateria em telas OLED. */
    AMOLED,

    HYPERGLASS
}
