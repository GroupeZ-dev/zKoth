package fr.maxlego08.koth.scoreboard;

import fr.maxlego08.koth.KothPlugin;
import fr.maxlego08.koth.api.KothScoreboard;
import fr.maxlego08.koth.save.Config;
import fr.maxlego08.koth.zcore.utils.ZUtils;
import fr.maxlego08.koth.api.utils.interfaces.CollectionConsumer;
import fr.mrmicky.fastboard.FastBoard;
import org.bukkit.Bukkit;
import org.bukkit.entity.Player;

import java.util.HashSet;
import java.util.Iterator;
import java.util.Map;
import java.util.Set;
import java.util.UUID;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.ConcurrentMap;
import java.util.function.Consumer;
import java.util.logging.Level;

public class ScoreBoardManager extends ZUtils {

    private final ConcurrentMap<Player, FastBoard> boards = new ConcurrentHashMap<>();
    private final Set<UUID> failures = new HashSet<>();
    private final KothPlugin plugin;
    private boolean isRunning = false;
    private CollectionConsumer<Player> lines;
    private KothScoreboard scoreboard;

    public ScoreBoardManager(KothPlugin plugin) {
        this.plugin = plugin;
    }

    /**
     * Start scheduler
     */
    public void schedule() {

        if (Config.schedulerMillisecond == 1000) return;

        if (isRunning)
            return;

        isRunning = true;

        scheduleFix(plugin, Config.schedulerMillisecond, (task, canRun) -> {

            // If the task cannot continue then we do not update the scoreboard
            if (!canRun)
                return;

            if (!isRunning) {
                task.cancel();
                return;
            }

            // if the addition of the lines is null then we stop the task
            if (lines == null) {
                task.cancel();
                return;
            }

            Iterator<FastBoard> iterator = this.boards.values().iterator();
            while (iterator.hasNext()) {
                try {
                    FastBoard b = iterator.next();
                    if (b.isDeleted() || !b.getPlayer().isOnline()) {
                        this.boards.remove(b.getPlayer());
                    }
                } catch (Exception ignored) {
                }
            }

            this.update();

        });
    }

    public void update() {
        this.boards.forEach(this::updateLines);
    }

    private void updateLines(Player player, FastBoard board) {

        if (this.lines == null) return;

        this.display(player, () -> board.updateLines(this.lines.accept(player)));
    }

    /**
     * Runs a display action for one player. The capture timer goes through here every second: a
     * scoreboard that fails must stop neither the capture nor the scoreboards of the other players.
     */
    private void display(Player player, Runnable action) {
        try {
            action.run();
        } catch (RuntimeException | LinkageError exception) {
            // LinkageError: FastBoard on a server version it does not support.
            // Once per player until the koth ends: the same failure comes back every second.
            if (this.failures.add(player.getUniqueId())) {
                this.plugin.getLogger().log(Level.SEVERE, "Unable to display the koth scoreboard of " + player.getName(), exception);
            }
        }
    }

    public void createBoard(Player player, String title) {

        if (this.hasBoard(player)) return;

        this.display(player, () -> {
            FastBoard board = new FastBoard(player);
            this.boards.put(player, board);
            board.updateTitle(title);
            this.updateLines(player, board);
            // The hook may answer later, outside this call: its own failure is caught too.
            this.scoreboard.hide(player, p -> this.display(player, () -> create(board, player, title).accept(p)));
        });
    }

    private Consumer<Player> create(FastBoard current, Player player, String title) {
        return p -> {

            if (current != null) {
                if (!current.isDeleted()) {
                    current.delete();
                }
            }

            this.boards.remove(player);

            FastBoard board = new FastBoard(player);
            board.updateTitle(papi(title, player));
            this.updateLines(player, board);

            this.boards.put(player, board);
        };
    }

    public boolean delete(Player player) {

        if (!this.hasBoard(player)) {
            return false;
        }

        FastBoard board = getBoard(player);
        if (!board.isDeleted()) {
            this.display(player, board::delete);
        }

        Bukkit.getScheduler().runTaskLater(this.plugin, () -> this.scoreboard.toggle(player, p -> {
        }), 10);
        return true;
    }

    /**
     * Update board title
     *
     * @param player
     * @param title
     * @return
     */
    public boolean updateTitle(Player player, String title) {
        if (!this.hasBoard(player)) {
            return false;
        }
        FastBoard board = getBoard(player);
        this.display(player, () -> board.updateTitle(title));
        return true;
    }

    public void clearBoard() {
        this.isRunning = false;
        this.boards.keySet().forEach(this::delete);
        this.boards.clear();
        this.failures.clear();
    }

    public boolean updateLine(Player player, int line, String string) {
        if (!this.hasBoard(player)) {
            return false;
        }
        FastBoard board = getBoard(player);
        board.updateLine(line, string);
        return true;
    }

    /**
     * @return {@link Boolean}
     */
    public boolean hasBoard(Player player) {
        return this.boards.containsKey(player);
    }

    /**
     * @return {@link FastBoard}
     */
    public FastBoard getBoard(Player player) {
        return this.boards.getOrDefault(player, null);
    }

    /**
     * @return the boards
     */
    public Map<Player, FastBoard> getBoards() {
        return this.boards;
    }

    /**
     * @return the isRunning
     */
    public boolean isRunning() {
        return this.isRunning;
    }

    /**
     * @param isRunning the isRunning to set
     */
    public void setRunning(boolean isRunning) {
        this.isRunning = isRunning;
    }

    /**
     * @return the lines
     */
    public CollectionConsumer<Player> getLines() {
        return this.lines;
    }

    /**
     * @param lines the lines to set
     */
    public void setLines(CollectionConsumer<Player> lines) {
        this.lines = lines;
    }

    /**
     * @param lines the lines to set
     */
    public void setLinesAndSchedule(CollectionConsumer<Player> lines) {
        this.lines = lines;
        this.schedule();
    }

    public KothScoreboard getScoreboard() {
        return scoreboard;
    }

    public void setScoreboard(KothScoreboard scoreboard) {
        this.scoreboard = scoreboard;
    }

}
