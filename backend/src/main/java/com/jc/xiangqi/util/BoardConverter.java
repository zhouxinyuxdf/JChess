package com.jc.xiangqi.util;

import com.fasterxml.jackson.databind.JsonNode;
import com.fasterxml.jackson.databind.ObjectMapper;

/**
 * Utility class to convert between JSON board representation and char[][] array.
 * 
 * Frontend PieceType format:
 * - 'r-king', 'r-advisor', 'r-elephant', 'r-horse', 'r-rook', 'r-cannon', 'r-pawn'
 * - 'b-king', 'b-advisor', 'b-elephant', 'b-horse', 'b-rook', 'b-cannon', 'b-pawn'
 * - null for empty squares
 * 
 * Backend char[][] format:
 * - Uppercase: Red pieces (K, A, B, N, R, C, P)
 * - Lowercase: Black pieces (k, a, b, n, r, c, p)
 * - ' ' (space) for empty squares
 */
public class BoardConverter {
    
    private static final ObjectMapper objectMapper = new ObjectMapper();
    
    /**
     * Convert frontend PieceType string to backend char representation.
     * 
     * @param pieceType The frontend piece type (e.g., "r-king", "b-pawn", null)
     * @return The backend char representation (e.g., 'K', 'p', ' ')
     */
    public static char pieceTypeToChar(String pieceType) {
        if (pieceType == null) {
            return ' ';
        }
        
        switch (pieceType) {
            // Red pieces (uppercase)
            case "r-king":      return 'K';
            case "r-advisor":   return 'A';
            case "r-elephant":  return 'B';
            case "r-horse":     return 'N';
            case "r-rook":      return 'R';
            case "r-cannon":    return 'C';
            case "r-pawn":      return 'P';
            
            // Black pieces (lowercase)
            case "b-king":      return 'k';
            case "b-advisor":   return 'a';
            case "b-elephant":  return 'b';
            case "b-horse":     return 'n';
            case "b-rook":      return 'r';
            case "b-cannon":    return 'c';
            case "b-pawn":      return 'p';
            
            default:
                return ' ';
        }
    }
    
    /**
     * Convert backend char representation to frontend PieceType string.
     * 
     * @param piece The backend char (e.g., 'K', 'p', ' ')
     * @return The frontend piece type (e.g., "r-king", "b-pawn", null)
     */
    public static String charToPieceType(char piece) {
        switch (piece) {
            // Red pieces
            case 'K': return "r-king";
            case 'A': return "r-advisor";
            case 'B': return "r-elephant";
            case 'N': return "r-horse";
            case 'R': return "r-rook";
            case 'C': return "r-cannon";
            case 'P': return "r-pawn";
            
            // Black pieces
            case 'k': return "b-king";
            case 'a': return "b-advisor";
            case 'b': return "b-elephant";
            case 'n': return "b-horse";
            case 'r': return "b-rook";
            case 'c': return "b-cannon";
            case 'p': return "b-pawn";
            
            default:
                return null;
        }
    }
    
    /**
     * Convert JSON BoardState to char[][] array.
     * 
     * @param boardStateJson JSON string representing BoardState
     * @return char[10][9] board array
     * @throws Exception if JSON parsing fails
     */
    public static char[][] jsonToBoard(String boardStateJson) throws Exception {
        JsonNode boardState = objectMapper.readTree(boardStateJson);
        JsonNode piecesNode = boardState.get("pieces");
        
        char[][] board = new char[10][9];
        
        // Initialize board with empty squares
        for (int i = 0; i < 10; i++) {
            for (int j = 0; j < 9; j++) {
                board[i][j] = ' ';
            }
        }
        
        // Fill board from JSON
        // Frontend format: pieces[row][column] where row=0-9, column=0-8
        for (int row = 0; row < 10 && row < piecesNode.size(); row++) {
            JsonNode rowNode = piecesNode.get(row);
            for (int col = 0; col < 9 && col < rowNode.size(); col++) {
                JsonNode pieceNode = rowNode.get(col);
                String pieceType = pieceNode.isNull() ? null : pieceNode.asText();
                board[row][col] = pieceTypeToChar(pieceType);
            }
        }
        
        return board;
    }
    
    /**
     * Convert char[][] board array to JSON BoardState string.
     * 
     * @param board char[10][9] board array
     * @param currentSide Current side to move ("red" or "black")
     * @return JSON string representing BoardState
     * @throws Exception if JSON generation fails
     */
    public static String boardToJson(char[][] board, String currentSide) throws Exception {
        StringBuilder json = new StringBuilder();
        json.append("{\"pieces\":[");
        
        for (int row = 0; row < 10; row++) {
            if (row > 0) json.append(",");
            json.append("[");
            
            for (int col = 0; col < 9; col++) {
                if (col > 0) json.append(",");
                
                String pieceType = charToPieceType(board[row][col]);
                if (pieceType == null) {
                    json.append("null");
                } else {
                    json.append("\"").append(pieceType).append("\"");
                }
            }
            
            json.append("]");
        }
        
        json.append("],\"currentSide\":\"").append(currentSide).append("\"}");
        return json.toString();
    }
    
    /**
     * Get initial board position for a new game.
     * 
     * @return char[10][9] board with starting position
     */
    public static char[][] getInitialBoard() {
        char[][] board = new char[10][9];
        
        // Initialize with empty squares
        for (int i = 0; i < 10; i++) {
            for (int j = 0; j < 9; j++) {
                board[i][j] = ' ';
            }
        }
        
        // Black pieces (rows 0-2)
        board[0][0] = 'r'; board[0][8] = 'r'; // Rooks
        board[0][1] = 'n'; board[0][7] = 'n'; // Knights
        board[0][2] = 'b'; board[0][6] = 'b'; // Bishops
        board[0][3] = 'a'; board[0][5] = 'a'; // Advisors
        board[0][4] = 'k';                     // King
        board[2][1] = 'c'; board[2][7] = 'c'; // Cannons
        board[3][0] = 'p'; board[3][2] = 'p'; board[3][4] = 'p'; 
        board[3][6] = 'p'; board[3][8] = 'p'; // Pawns
        
        // Red pieces (rows 7-9)
        board[9][0] = 'R'; board[9][8] = 'R'; // Rooks
        board[9][1] = 'N'; board[9][7] = 'N'; // Knights
        board[9][2] = 'B'; board[9][6] = 'B'; // Bishops
        board[9][3] = 'A'; board[9][5] = 'A'; // Advisors
        board[9][4] = 'K';                     // King
        board[7][1] = 'C'; board[7][7] = 'C'; // Cannons
        board[6][0] = 'P'; board[6][2] = 'P'; board[6][4] = 'P';
        board[6][6] = 'P'; board[6][8] = 'P'; // Pawns
        
        return board;
    }
}
