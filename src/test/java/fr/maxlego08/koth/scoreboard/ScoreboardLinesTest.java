package fr.maxlego08.koth.scoreboard;

import fr.maxlego08.koth.placeholder.Placeholder;
import org.bukkit.Bukkit;
import org.bukkit.Server;
import org.bukkit.entity.Player;
import org.junit.jupiter.api.BeforeAll;
import org.junit.jupiter.api.Test;

import java.lang.reflect.Field;
import java.lang.reflect.InvocationHandler;
import java.lang.reflect.Proxy;
import java.util.Arrays;
import java.util.List;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.stream.Collectors;

import static org.junit.jupiter.api.Assertions.assertEquals;

class ScoreboardLinesTest {

    private final Player alice = player("Alice");
    private final Player bob = player("Bob");

    @BeforeAll
    static void startServer() throws ReflectiveOperationException {
        // The color codes depend on the server version. Bukkit.setServer needs the build information of a real server.
        Field server = Bukkit.class.getDeclaredField("server");
        server.setAccessible(true);
        server.set(null, proxy(Server.class, (proxy, method, args) -> method.getName().equals("getBukkitVersion") ? "26.2-R0.1-SNAPSHOT" : null));
        // Stands for a placeholder of another plugin, which depends on the player.
        Placeholder.LP.placeholder = new Placeholder() {
            @Override
            public String setPlaceholders(Player player, String string) {
                return string.replace("%viewer_name%", player.getName());
            }

            @Override
            public List<String> setPlaceholders(Player player, List<String> list) {
                return list.stream().map(line -> setPlaceholders(player, line)).collect(Collectors.toList());
            }
        };
    }

    @Test
    void linesWithoutPlaceholderAreBuiltOnceForEveryPlayer() {
        AtomicInteger reads = new AtomicInteger();
        ScoreboardLines lines = new ScoreboardLines(() -> {
            reads.incrementAndGet();
            return Arrays.asList("&r", "<gray>Zone", " &7x: &f10", "#ff0000Capture");
        });

        List<String> expected = Arrays.asList("§r", "§7Zone", " §7x: §f10", "§x§f§f§0§0§0§0Capture");
        assertEquals(expected, lines.accept(this.alice));
        assertEquals(expected, lines.accept(this.bob));
        assertEquals(1, reads.get());
    }

    @Test
    void lineWithPlaceholderIsCompletedForEachPlayer() {
        AtomicInteger reads = new AtomicInteger();
        ScoreboardLines lines = new ScoreboardLines(() -> {
            reads.incrementAndGet();
            return Arrays.asList("<gray>Zone", "&7You: &f%viewer_name%", " &7x: &f10");
        });

        assertEquals(Arrays.asList("§7Zone", "§7You: §fAlice", " §7x: §f10"), lines.accept(this.alice));
        assertEquals(Arrays.asList("§7Zone", "§7You: §fBob", " §7x: §f10"), lines.accept(this.bob));
        assertEquals(1, reads.get());
    }

    private static Player player(String name) {
        return proxy(Player.class, (proxy, method, args) -> method.getName().equals("getName") ? name : null);
    }

    @SuppressWarnings("unchecked")
    private static <T> T proxy(Class<T> type, InvocationHandler handler) {
        return (T) Proxy.newProxyInstance(type.getClassLoader(), new Class<?>[]{type}, handler);
    }
}
