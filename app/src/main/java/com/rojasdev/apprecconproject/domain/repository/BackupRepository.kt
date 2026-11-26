package com.rojasdev.apprecconproject.domain.repository

import java.io.OutputStream

/** Export only: restoring would overwrite stored data and is out of scope. */
interface BackupRepository {
    /** Writes a consistent copy of the database to [out] and records the backup date. */
    suspend fun exportTo(out: OutputStream)
}
