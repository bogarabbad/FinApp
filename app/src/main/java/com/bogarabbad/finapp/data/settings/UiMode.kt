package com.bogarabbad.finapp.data.settings

enum class UiMode {
    LIGHT,
    DARK,
    ;

    companion object {
        fun fromStorage(value: String?): UiMode {
            return entries.firstOrNull { it.name == value } ?: LIGHT
        }
    }
}
