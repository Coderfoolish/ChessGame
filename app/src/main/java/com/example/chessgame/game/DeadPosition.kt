package com.example.chessgame.game

internal object DeadPosition {
    fun isProven(position: Position, forcedMove: Move?): Boolean {
        if (cannotMateWithMaterial(position) || pawnsArePermanentlyLocked(position)) return true

        // Follow forced moves only. Repeating the same forced position proves mate is unreachable.
        // Stop when the line branches or the proof would require a longer search.
        var move = forcedMove ?: return false
        var current = position
        val seen = mutableSetOf<RepetitionKey>()
        repeat(32) {
            if (!seen.add(ChessRules.repetitionKey(current))) return true
            current = ChessRules.positionAfter(current, move)
            if (cannotMateWithMaterial(current) || pawnsArePermanentlyLocked(current)) return true
            val moves = ChessRules.legalMoveSequence(current).take(2).toList()
            if (moves.isEmpty()) return !ChessRules.isInCheck(current)
            move = moves.singleOrNull() ?: return false
        }
        return false
    }

    private fun cannotMateWithMaterial(position: Position): Boolean {
        val material = position.board.filterValues { it.type != PieceType.KING }
        if (material.isEmpty()) return true
        if (material.size == 1 && material.values.single().type == PieceType.KNIGHT) return true
        return material.values.all { it.type == PieceType.BISHOP } &&
            material.keys.map { (it.file + it.rank) % 2 }.distinct().size == 1
    }

    private fun pawnsArePermanentlyLocked(position: Position): Boolean {
        val pawns = position.board.filterValues { it.type == PieceType.PAWN }
        if (pawns.isEmpty() || pawns.size + 2 != position.board.size) return false
        if (ChessRules.repetitionKey(position).enPassantTarget != null) return false

        val attacks = PieceColor.entries.associateWith { color ->
            pawns.entries.filter { it.value.color == color }
                .flatMap { (square, _) -> pawnAttacks(square, color) }
                .toSet()
        }
        for ((square, pawn) in pawns) {
            val ahead = square.offset(0, pawn.color.forward())
            if (ahead == null || ahead !in pawns) return false
            if (pawnAttacks(square, pawn.color).any { pawns[it]?.color == pawn.color.opponent() }) return false
        }

        // Ignoring the other king gives an upper bound on reachable squares.
        // If neither king can capture a pawn even then, all pawn attacks are permanent.
        return position.board.entries.filter { it.value.type == PieceType.KING }.all { (from, king) ->
            val enemy = king.color.opponent()
            val enemyAttacks = attacks.getValue(enemy)
            from !in enemyAttacks && !kingCanReachEnemyPawn(from, enemy, pawns, enemyAttacks)
        }
    }

    private fun kingCanReachEnemyPawn(
        from: Square,
        enemy: PieceColor,
        pawns: Map<Square, Piece>,
        enemyAttacks: Set<Square>,
    ): Boolean {
        val visited = mutableSetOf(from)
        val pending = ArrayDeque<Square>()
        pending.add(from)
        while (pending.isNotEmpty()) {
            val square = pending.removeFirst()
            for (file in -1..1) {
                for (rank in -1..1) {
                    val next = square.offset(file, rank) ?: continue
                    if (next in enemyAttacks || !visited.add(next)) continue
                    val pawn = pawns[next]
                    if (pawn?.color == enemy) return true
                    if (pawn == null) pending.add(next)
                }
            }
        }
        return false
    }

    private fun pawnAttacks(square: Square, color: PieceColor): List<Square> =
        listOfNotNull(square.offset(-1, color.forward()), square.offset(1, color.forward()))
}
