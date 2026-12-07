package com.github.gezimos.inkos.ui.phone

/**
 * Bundled fixtures for dialer T9 / contacts list when [com.github.gezimos.inkos.BuildConfig.SEED_TEST_CONTACTS]
 * is on. Pure data — no ContentProvider writes.
 */
object TestContacts {
    val all: List<PhoneContact> = listOf(
        PhoneContact("test:anna", "Anna Petrova", listOf("+79001234567")),
        PhoneContact("test:boris", "Boris Ivanov", listOf("+79007654321")),
        PhoneContact("test:alice", "Alice Smith", listOf("5550100")),
        PhoneContact("test:bob", "Bob Jones", listOf("5550199")),
        PhoneContact("test:mama", "Мама", listOf("+79001112233")),
    )
}
