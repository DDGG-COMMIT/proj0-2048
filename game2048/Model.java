package game2048;

import java.util.Formatter;
import java.util.Observable;


/** The state of a game of 2048.
 *  @author TODO: YOUR NAME HERE
 */
public class Model extends Observable {
    /** Current contents of the board. */
    private Board board;
    /** Current score. */
    private int score;
    /** Maximum score so far.  Updated when game ends. */
    private int maxScore;
    /** True iff game is ended. */
    private boolean gameOver;

    /* Coordinate System: column C, row R of the board (where row 0,
     * column 0 is the lower-left corner of the board) will correspond
     * to board.tile(c, r).  Be careful! It works like (x, y) coordinates.
     */

    /** Largest piece value. */
    public static final int MAX_PIECE = 2048;

    /** A new 2048 game on a board of size SIZE with no pieces
     *  and score 0. */
    public Model(int size) {
        board = new Board(size);
        score = maxScore = 0;
        gameOver = false;
    }

    /** A new 2048 game where RAWVALUES contain the values of the tiles
     * (0 if null). VALUES is indexed by (row, col) with (0, 0) corresponding
     * to the bottom-left corner. Used for testing purposes. */
    public Model(int[][] rawValues, int score, int maxScore, boolean gameOver) {
        int size = rawValues.length;
        board = new Board(rawValues, score);
        this.score = score;
        this.maxScore = maxScore;
        this.gameOver = gameOver;
    }

    /** Return the current Tile at (COL, ROW), where 0 <= ROW < size(),
     *  0 <= COL < size(). Returns null if there is no tile there.
     *  Used for testing. Should be deprecated and removed.
     *  */
    public Tile tile(int col, int row) {
        return board.tile(col, row);
    }

    /** Return the number of squares on one side of the board.
     *  Used for testing. Should be deprecated and removed. */
    public int size() {
        return board.size();
    }

    /** Return true iff the game is over (there are no moves, or
     *  there is a tile with value 2048 on the board). */
    public boolean gameOver() {
        checkGameOver();
        if (gameOver) {
            maxScore = Math.max(score, maxScore);
        }
        return gameOver;
    }

    /** Return the current score. */
    public int score() {
        return score;
    }

    /** Return the current maximum game score (updated at end of game). */
    public int maxScore() {
        return maxScore;
    }

    /** Clear the board to empty and reset the score. */
    public void clear() {
        score = 0;
        gameOver = false;
        board.clear();
        setChanged();
    }

    /** Add TILE to the board. There must be no Tile currently at the
     *  same position. */
    public void addTile(Tile tile) {
        board.addTile(tile);
        checkGameOver();
        setChanged();
    }

    /** Tilt the board toward SIDE. Return true iff this changes the board.
     * 
     * 核心设计思路：
     * 利用 Board 类的视角系统（Viewing Perspective）将所有方向的倾斜统一处理。
     * 通过 setViewingPerspective(side) 将指定方向转换为"向北"的逻辑视角，
     * 然后统一处理所有列的方块移动和合并，最后恢复为 NORTH 视角。
     * 
     * 实现原理：
     * 1. 设置视角：调用 board.setViewingPerspective(side) 将物理方向转换为逻辑向北
     * 2. 逐列处理：从下往上遍历每一列的方块
     * 3. 移动逻辑：每个方块尝试向"上方"移动，遇到以下情况停止：
     *    - 到达边界：将方块移动到最顶端位置
     *    - 遇到相同值且未合并的方块：合并两个方块，更新分数
     *    - 遇到不同值的方块：停止移动（若有空位则移动到空位）
     * 4. 合并保护：使用 merged 二维数组标记已合并的位置，防止二次合并
     * 5. 恢复视角：重置为 NORTH 视角，检查游戏结束状态
     * 
     * 关键特性：
     * - 支持 Tile.next() 链：使用 board.move() 方法保留移动轨迹，为 GUI 动画提供支持
     * - 单次合并保证：每个方块在一次倾斜中最多参与一次合并
     * - 效率优化：O(n²) 时间复杂度，n 为棋盘大小
     * 
     * 规则说明：
     * 1. 两个相邻且值相同的方块合并为一个值翻倍的方块，分数增加合并后的值
     * 2. 合并后的方块在本次倾斜中不会再次合并
     * 3. 三个相邻且值相同的方块，前两个合并，第三个保持不变
     * 
     * @param side 倾斜方向（NORTH/SOUTH/EAST/WEST）
     * @return 若棋盘发生变化返回 true，否则返回 false
     * */
    public boolean tilt(Side side) {
        boolean changed = false;
        board.setViewingPerspective(side);
        
        boolean[][] merged = new boolean[board.size()][board.size()];
        
        for (int col = 0; col < board.size(); col++) {
            for (int row = board.size() - 2; row >= 0; row--) {
                Tile t = board.tile(col, row);
                if (t == null) {
                    continue;
                }
                
                int nextRow = row + 1;
                while (nextRow < board.size()) {
                    Tile nextTile = board.tile(col, nextRow);
                    if (nextTile == null) {
                        if (nextRow == board.size() - 1) {
                            board.move(col, nextRow, t);
                            changed = true;
                            break;
                        }
                        nextRow++;
                    } else if (nextTile.value() == t.value() && !merged[col][nextRow]) {
                        boolean wasMerged = board.move(col, nextRow, t);
                        if (wasMerged) {
                            score += t.value() * 2;
                            merged[col][nextRow] = true;
                        }
                        changed = true;
                        break;
                    } else {
                        if (nextRow > row + 1) {
                            board.move(col, nextRow - 1, t);
                            changed = true;
                        }
                        break;
                    }
                }
            }
        }
        
        board.setViewingPerspective(Side.NORTH);
        checkGameOver();
        if (changed) {
            setChanged();
        }
        return changed;
    }
    
    /** Checks if the game is over and sets the gameOver variable
     *  appropriately.
     */
    private void checkGameOver() {
        gameOver = checkGameOver(board);
    }

    /** Determine whether game is over. */
    private static boolean checkGameOver(Board b) {
        return maxTileExists(b) || !atLeastOneMoveExists(b);
    }

    /** Returns true if at least one space on the Board is empty.
     *  Empty spaces are stored as null.
     * */
    public static boolean emptySpaceExists(Board b) {
        for (int col = 0; col < b.size(); col++) {
            for (int row = 0; row < b.size(); row++) {
                if (b.tile(col, row) == null) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Returns true if any tile is equal to the maximum valid value.
     * Maximum valid value is given by MAX_PIECE. Note that
     * given a Tile object t, we get its value with t.value().
     */
    public static boolean maxTileExists(Board b) {
        for (int col = 0; col < b.size(); col++) {
            for (int row = 0; row < b.size(); row++) {
                Tile t = b.tile(col, row);
                if (t != null && t.value() == MAX_PIECE) {
                    return true;
                }
            }
        }
        return false;
    }

    /**
     * Returns true if there are any valid moves on the board.
     * There are two ways that there can be valid moves:
     * 1. There is at least one empty space on the board.
     * 2. There are two adjacent tiles with the same value.
     */
    public static boolean atLeastOneMoveExists(Board b) {
        if (emptySpaceExists(b)) {
            return true;
        }
        
        for (int col = 0; col < b.size(); col++) {
            for (int row = 0; row < b.size(); row++) {
                Tile t = b.tile(col, row);
                if (t != null) {
                    if (col + 1 < b.size()) {
                        Tile right = b.tile(col + 1, row);
                        if (right != null && right.value() == t.value()) {
                            return true;
                        }
                    }
                    if (row + 1 < b.size()) {
                        Tile up = b.tile(col, row + 1);
                        if (up != null && up.value() == t.value()) {
                            return true;
                        }
                    }
                }
            }
        }
        return false;
    }


    @Override
     /** Returns the model as a string, used for debugging. */
    public String toString() {
        Formatter out = new Formatter();
        out.format("%n[%n");
        for (int row = size() - 1; row >= 0; row -= 1) {
            for (int col = 0; col < size(); col += 1) {
                if (tile(col, row) == null) {
                    out.format("|    ");
                } else {
                    out.format("|%4d", tile(col, row).value());
                }
            }
            out.format("|%n");
        }
        String over = gameOver() ? "over" : "not over";
        out.format("] %d (max: %d) (game is %s) %n", score(), maxScore(), over);
        return out.toString();
    }

    @Override
    /** Returns whether two models are equal. */
    public boolean equals(Object o) {
        if (o == null) {
            return false;
        } else if (getClass() != o.getClass()) {
            return false;
        } else {
            return toString().equals(o.toString());
        }
    }

    @Override
    /** Returns hash code of Model’s string. */
    public int hashCode() {
        return toString().hashCode();
    }
}
