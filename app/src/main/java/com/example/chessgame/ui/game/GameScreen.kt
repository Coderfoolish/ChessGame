package com.example.chessgame.ui.game

import androidx.annotation.StringRes
import androidx.compose.foundation.background
import androidx.compose.foundation.border
import androidx.compose.foundation.clickable
import androidx.compose.foundation.layout.Arrangement
import androidx.compose.foundation.layout.Box
import androidx.compose.foundation.layout.BoxWithConstraints
import androidx.compose.foundation.layout.Column
import androidx.compose.foundation.layout.Row
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.heightIn
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.foundation.lazy.LazyColumn
import androidx.compose.foundation.lazy.items
import androidx.compose.foundation.shape.CircleShape
import androidx.compose.foundation.shape.RoundedCornerShape
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Button
import androidx.compose.material3.CircularProgressIndicator
import androidx.compose.material3.MaterialTheme
import androidx.compose.material3.Surface
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.Composable
import androidx.compose.runtime.CompositionLocalProvider
import androidx.compose.runtime.getValue
import androidx.compose.ui.Alignment
import androidx.compose.ui.Modifier
import androidx.compose.ui.geometry.Offset
import androidx.compose.ui.graphics.Color
import androidx.compose.ui.graphics.Shadow
import androidx.compose.ui.platform.LocalDensity
import androidx.compose.ui.platform.LocalLayoutDirection
import androidx.compose.ui.res.stringResource
import androidx.compose.ui.semantics.LiveRegionMode
import androidx.compose.ui.semantics.Role
import androidx.compose.ui.semantics.clearAndSetSemantics
import androidx.compose.ui.semantics.contentDescription
import androidx.compose.ui.semantics.liveRegion
import androidx.compose.ui.semantics.selected
import androidx.compose.ui.semantics.semantics
import androidx.compose.ui.semantics.stateDescription
import androidx.compose.ui.text.PlatformTextStyle
import androidx.compose.ui.text.TextStyle
import androidx.compose.ui.text.font.FontWeight
import androidx.compose.ui.unit.Dp
import androidx.compose.ui.unit.LayoutDirection
import androidx.compose.ui.unit.dp
import androidx.lifecycle.compose.collectAsStateWithLifecycle
import com.example.chessgame.R
import com.example.chessgame.game.DrawClaim
import com.example.chessgame.game.DrawReason
import com.example.chessgame.game.GameOutcome
import com.example.chessgame.game.Piece
import com.example.chessgame.game.PieceColor
import com.example.chessgame.game.PieceType
import com.example.chessgame.game.Square

private val LightSquare = Color(0xFFF0E4CE)
private val DarkSquare = Color(0xFF7C9A8A)
private val SelectedSquare = Color(0xFFF3C969)
private val TargetSquare = Color(0xFFBBD6A3)
private val BoardInk = Color(0xFF24362D)
private val WhitePiece = Color(0xFFFFF9EF)
private val BlackPiece = Color(0xFF201C19)

@Composable
fun GameScreen(viewModel: GameViewModel, modifier: Modifier = Modifier) {
    val state by viewModel.uiState.collectAsStateWithLifecycle()
    when (state.storageStatus) {
        GameStorageStatus.LOADING -> {
            Box(modifier.fillMaxSize(), contentAlignment = Alignment.Center) {
                CircularProgressIndicator()
            }
            return
        }
        GameStorageStatus.LOAD_FAILED -> {
            SavedGameLoadError(viewModel::onRetryLoad, viewModel::onStartNewGame, modifier)
            return
        }
        else -> Unit
    }
    val status = when (val outcome = state.game.outcome) {
        GameOutcome.InProgress -> when (state.game.position.sideToMove) {
            PieceColor.WHITE -> R.string.white_turn
            PieceColor.BLACK -> R.string.black_turn
        }
        is GameOutcome.Checkmate -> when (outcome.winner) {
            PieceColor.WHITE -> R.string.white_wins_checkmate
            PieceColor.BLACK -> R.string.black_wins_checkmate
        }
        GameOutcome.Stalemate -> R.string.draw_stalemate
        is GameOutcome.Draw -> outcome.reason.label
    }
    Column(
        modifier = modifier.fillMaxSize().padding(horizontal = 20.dp, vertical = 12.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp),
    ) {
        Text(
            text = stringResource(if (state.storageStatus == GameStorageStatus.SAVING) R.string.saving_game else status),
            modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            style = MaterialTheme.typography.headlineSmall,
            fontWeight = FontWeight.SemiBold,
        )
        BoxWithConstraints(
            modifier = Modifier.fillMaxWidth().weight(1f),
            contentAlignment = Alignment.Center,
        ) {
            val boardSize = minOf(maxWidth, maxHeight, 560.dp)
            CompositionLocalProvider(LocalLayoutDirection provides LayoutDirection.Ltr) {
                ChessBoard(state, viewModel::onSquareTapped, boardSize)
            }
        }
        if (state.storageStatus == GameStorageStatus.SAVE_FAILED) {
            Text(
                text = stringResource(R.string.save_game_failed),
                color = MaterialTheme.colorScheme.error,
                modifier = Modifier.semantics { liveRegion = LiveRegionMode.Polite },
            )
        }
        if (state.storageStatus == GameStorageStatus.AWAITING_CONTINUE) {
            Button(onClick = viewModel::onContinue, modifier = Modifier.align(Alignment.CenterHorizontally)) {
                Text(stringResource(R.string.continue_game))
            }
        } else if (state.game.outcome != GameOutcome.InProgress) {
            Button(
                onClick = viewModel::onPlayAgain,
                modifier = Modifier.align(Alignment.CenterHorizontally),
                enabled = state.boardReady,
            ) {
                Text(stringResource(R.string.play_again))
            }
        } else if (state.game.drawClaims.isNotEmpty()) {
            Button(
                onClick = viewModel::onDrawClaimsRequested,
                modifier = Modifier.align(Alignment.CenterHorizontally),
                enabled = state.canClaimDraw,
            ) {
                Text(stringResource(R.string.claim_draw))
            }
        }
    }

    if (state.showDrawClaims) {
        DrawClaimDialog(
            claims = state.game.drawClaims,
            onClaim = viewModel::onDrawClaimSelected,
            onDismiss = viewModel::onDrawClaimsDismissed,
        )
    }

    if (state.promotionMoves.isNotEmpty()) {
        AlertDialog(
            onDismissRequest = viewModel::onPromotionDismissed,
            title = { Text(stringResource(R.string.choose_promotion)) },
            text = {
                Column {
                    for (move in state.promotionMoves) {
                        val type = requireNotNull(move.promotion)
                        TextButton(
                            onClick = { viewModel.onPromotionSelected(type) },
                            modifier = Modifier.fillMaxWidth(),
                        ) {
                            Text(stringResource(type.label))
                        }
                    }
                }
            },
            confirmButton = {},
            dismissButton = {
                TextButton(onClick = viewModel::onPromotionDismissed) {
                    Text(stringResource(android.R.string.cancel))
                }
            },
        )
    }
}

@Composable
private fun SavedGameLoadError(onRetry: () -> Unit, onStartNewGame: () -> Unit, modifier: Modifier) {
    Column(
        modifier = modifier.fillMaxSize().padding(20.dp),
        verticalArrangement = Arrangement.spacedBy(12.dp, Alignment.CenterVertically),
        horizontalAlignment = Alignment.CenterHorizontally,
    ) {
        Text(stringResource(R.string.load_game_failed), style = MaterialTheme.typography.headlineSmall)
        Button(onClick = onRetry) { Text(stringResource(R.string.try_again)) }
        TextButton(onClick = onStartNewGame) { Text(stringResource(R.string.start_new_game)) }
    }
}

@Composable
private fun DrawClaimDialog(
    claims: List<DrawClaim>,
    onClaim: (DrawClaim) -> Unit,
    onDismiss: () -> Unit,
) {
    AlertDialog(
        onDismissRequest = onDismiss,
        title = { Text(stringResource(R.string.claim_draw)) },
        text = {
            LazyColumn(modifier = Modifier.heightIn(max = 300.dp)) {
                item { Text(stringResource(R.string.claim_draw_instructions)) }
                items(claims) { claim ->
                    val move = claim.intendedMove
                    val description = when {
                        move == null -> stringResource(R.string.claim_current_position)
                        move.promotion == null -> stringResource(
                            R.string.claim_intended_move, move.from.notation, move.to.notation,
                        )
                        else -> stringResource(
                            R.string.claim_intended_promotion,
                            move.from.notation,
                            move.to.notation,
                            stringResource(move.promotion.label),
                        )
                    }
                    TextButton(onClick = { onClaim(claim) }, modifier = Modifier.fillMaxWidth()) {
                        Column {
                            Text(description)
                            Text(stringResource(claim.reason.label), style = MaterialTheme.typography.bodySmall)
                        }
                    }
                }
            }
        },
        confirmButton = {},
        dismissButton = {
            TextButton(onClick = onDismiss) { Text(stringResource(android.R.string.cancel)) }
        },
    )
}

private val Square.notation: String get() = "${'a' + file}${rank + 1}"

@get:StringRes
private val DrawReason.label: Int
    get() = when (this) {
        DrawReason.DEAD_POSITION -> R.string.draw_dead_position
        DrawReason.THREEFOLD_REPETITION -> R.string.draw_threefold_repetition
        DrawReason.FIFTY_MOVE_RULE -> R.string.draw_fifty_move_rule
        DrawReason.FIVEFOLD_REPETITION -> R.string.draw_fivefold_repetition
        DrawReason.SEVENTY_FIVE_MOVE_RULE -> R.string.draw_seventy_five_move_rule
    }

@Composable
private fun ChessBoard(state: GameUiState, onSquareTapped: (Square) -> Unit, size: Dp) {
    val cellSize = size / 8
    val enabled = state.boardReady && state.game.outcome == GameOutcome.InProgress
    Surface(
        modifier = Modifier.size(size),
        shape = RoundedCornerShape(6.dp),
        shadowElevation = 6.dp,
    ) {
        Column {
            for (rank in 7 downTo 0) {
                Row(Modifier.weight(1f)) {
                    for (file in 0..7) {
                        val square = Square(file, rank)
                        BoardCell(
                            square = square,
                            piece = state.game.position[square],
                            isSelected = square == state.selectedSquare,
                            isTarget = square in state.legalTargets,
                            enabled = enabled,
                            onClick = { onSquareTapped(square) },
                            cellSize = cellSize,
                            modifier = Modifier.weight(1f).fillMaxSize(),
                        )
                    }
                }
            }
        }
    }
}

@Composable
private fun BoardCell(
    square: Square,
    piece: Piece?,
    isSelected: Boolean,
    isTarget: Boolean,
    enabled: Boolean,
    onClick: () -> Unit,
    cellSize: Dp,
    modifier: Modifier = Modifier,
) {
    val file = ('a' + square.file).toString()
    val rank = (square.rank + 1).toString()
    val coordinates = square.notation
    val description = if (piece == null) {
        stringResource(R.string.empty_square_description, coordinates)
    } else {
        val color = stringResource(if (piece.color == PieceColor.WHITE) R.string.white_piece else R.string.black_piece)
        stringResource(R.string.piece_square_description, coordinates, color, stringResource(piece.type.label))
    }
    val legalTargetDescription = stringResource(R.string.legal_destination)
    val background = when {
        isSelected -> SelectedSquare
        isTarget -> TargetSquare
        (square.file + square.rank) % 2 == 0 -> DarkSquare
        else -> LightSquare
    }

    Box(
        modifier = modifier
            .background(background)
            .clickable(enabled = enabled, role = Role.Button, onClick = onClick)
            .semantics {
                contentDescription = description
                selected = isSelected
                if (isTarget) stateDescription = legalTargetDescription
            },
        contentAlignment = Alignment.Center,
    ) {
        if (piece != null) {
            Text(
                text = piece.type.glyph,
                modifier = Modifier.clearAndSetSemantics {},
                color = if (piece.color == PieceColor.WHITE) WhitePiece else BlackPiece,
                style = TextStyle(
                    fontSize = with(LocalDensity.current) { (cellSize * 0.76f).toSp() },
                    shadow = Shadow(
                        color = if (piece.color == PieceColor.WHITE) BlackPiece else WhitePiece,
                        offset = Offset(0f, 1f),
                        blurRadius = 2f,
                    ),
                    platformStyle = PlatformTextStyle(includeFontPadding = false),
                ),
                maxLines = 1,
                softWrap = false,
            )
        }
        if (isSelected) {
            Box(Modifier.matchParentSize().border(2.dp, BoardInk))
        }
        if (isTarget) {
            if (piece == null) {
                Box(Modifier.size(cellSize * 0.24f).background(BoardInk, CircleShape))
            } else {
                Box(Modifier.size(cellSize * 0.9f).border(2.dp, BoardInk, CircleShape))
            }
        }
        if (square.file == 0) {
            BoardCoordinate(rank, cellSize, Modifier.align(Alignment.TopStart).padding(start = 3.dp))
        }
        if (square.rank == 0) {
            BoardCoordinate(file, cellSize, Modifier.align(Alignment.BottomEnd).padding(end = 3.dp))
        }
    }
}

@Composable
private fun BoardCoordinate(text: String, cellSize: Dp, modifier: Modifier) {
    Text(
        text = text,
        modifier = modifier.clearAndSetSemantics {},
        color = BoardInk,
        style = TextStyle(
            fontSize = with(LocalDensity.current) { (cellSize * 0.23f).toSp() },
            fontWeight = FontWeight.SemiBold,
            platformStyle = PlatformTextStyle(includeFontPadding = false),
        ),
    )
}

@get:StringRes
private val PieceType.label: Int
    get() = when (this) {
        PieceType.PAWN -> R.string.piece_pawn
        PieceType.KNIGHT -> R.string.piece_knight
        PieceType.BISHOP -> R.string.piece_bishop
        PieceType.ROOK -> R.string.piece_rook
        PieceType.QUEEN -> R.string.piece_queen
        PieceType.KING -> R.string.piece_king
    }

private val PieceType.glyph: String
    get() = when (this) {
        PieceType.PAWN -> "♟︎"
        PieceType.KNIGHT -> "♞"
        PieceType.BISHOP -> "♝"
        PieceType.ROOK -> "♜"
        PieceType.QUEEN -> "♛"
        PieceType.KING -> "♚"
    }
