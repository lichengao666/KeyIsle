package com.example.keyisle_android

import org.json.JSONObject

internal data class AccountRank(
    val pinned:Boolean, val fresh:Boolean, val uses:Long, val lastUsed:Long, val created:Long
)

internal val accountOrder=compareByDescending<AccountRank>{it.pinned}
    .thenByDescending{it.fresh}
    .thenByDescending{it.uses}
    .thenByDescending{it.lastUsed}
    .thenByDescending{it.created}

internal fun JSONObject.rank()=AccountRank(
    optBoolean("pinned"),optBoolean("newEntry"),optLong("uses"),optLong("lastUsed"),optLong("created")
)

