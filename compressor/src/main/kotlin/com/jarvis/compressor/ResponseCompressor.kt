package com.jarvis.compressor

/** Stateless response compression boundary. Implemented in SOB-9. */
fun interface ResponseCompressor {
    suspend fun compress(text: String): String
}
