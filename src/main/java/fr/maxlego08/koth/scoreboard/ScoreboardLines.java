package fr.maxlego08.koth.scoreboard;

import fr.maxlego08.koth.api.utils.interfaces.CollectionConsumer;
import fr.maxlego08.koth.zcore.utils.ZUtils;
import org.bukkit.entity.Player;

import java.util.ArrayList;
import java.util.Collection;
import java.util.List;
import java.util.function.Supplier;

/**
 * The scoreboard lines of one update, shared by every player.
 * <p>
 * The koth placeholders do not depend on the player: they are replaced once, at the first player.
 * Only a line that still holds a {@code %} afterwards, which may be a placeholder of another plugin,
 * is completed for each player.
 */
public class ScoreboardLines extends ZUtils implements CollectionConsumer<Player> {

    private final Supplier<List<String>> source;
    // Final text of a line, or the text to complete for each player when it still holds a %.
    private List<String> lines;
    private boolean samePerPlayer;

    /**
     * @param source the lines with the koth placeholders replaced, read once
     */
    public ScoreboardLines(Supplier<List<String>> source) {
        this.source = source;
    }

    @Override
    public Collection<String> accept(Player player) {

        if (this.lines == null) {
            List<String> lines = new ArrayList<>();
            boolean samePerPlayer = true;
            for (String line : this.source.get()) {
                if (isPerPlayer(line)) {
                    samePerPlayer = false;
                    lines.add(line);
                } else {
                    lines.add(color(line));
                }
            }
            this.samePerPlayer = samePerPlayer;
            this.lines = lines;
        }

        if (this.samePerPlayer) return this.lines;

        List<String> playerLines = new ArrayList<>(this.lines.size());
        for (String line : this.lines) {
            playerLines.add(isPerPlayer(line) ? color(papi(line, player)) : line);
        }
        return playerLines;
    }

    // A colored line never holds a %: colors only add § codes.
    private boolean isPerPlayer(String line) {
        return line != null && line.indexOf('%') != -1;
    }
}
