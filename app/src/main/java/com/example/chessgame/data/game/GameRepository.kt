package com.example.chessgame.data.game

import android.system.ErrnoException
import android.system.Os
import com.example.chessgame.game.GameState
import java.io.File
import java.io.FileNotFoundException
import java.io.IOException

internal interface GameRepository {
    fun load(): GameState?
    fun save(game: GameState)
}

internal class LocalGameRepository(
    private val path: File,
    private val replaceFile: (staged: File, target: File) -> Unit = ::replaceOnAndroid,
) : GameRepository {
    private val staged = path.resolveSibling("${path.name}.new")

    override fun load(): GameState? = synchronized(fileLock) {
        val input = try {
            path.inputStream()
        } catch (error: FileNotFoundException) {
            if (path.exists()) throw error
            return@synchronized null
        }
        input.use(GameSaveCodec::read)
    }

    override fun save(game: GameState) {
        synchronized(fileLock) {
            val snapshot = GameSaveCodec.encode(game)
            try {
                staged.outputStream().use { output ->
                    output.write(snapshot)
                    output.fd.sync()
                }
                replaceFile(staged, path)
            } finally {
                staged.delete()
            }
        }
    }

    private companion object {
        val fileLock = Any()
    }
}

private fun replaceOnAndroid(staged: File, target: File) {
    try {
        // Both paths share a directory so rename atomically replaces the previous save.
        Os.rename(staged.absolutePath, target.absolutePath)
    } catch (error: ErrnoException) {
        throw IOException("Could not replace the saved game", error)
    }
}
