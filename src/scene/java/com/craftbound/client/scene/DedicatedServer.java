package com.craftbound.client.scene;

import java.io.DataInputStream;
import java.io.IOException;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.StringUtils;

// A server in a process of its own with a fresh flat world. It takes commands over RCON, which needs
// nothing of ours on it and answers once a command has run.
final class DedicatedServer
{
    private static final Path FOLDER = Path.of(System.getProperty("craftbound.scenes.server"));
    private static final String HOST = "127.0.0.1";
    // Below what systems hand out as free ports, and different in every game running at the time.
    private static final int PORT = 10_000 + (int) (ProcessHandle.current().pid() % 10_000) * 2;
    private static final int RCON_PORT = PORT + 1;
    private static final int LOGIN = 3;
    private static final int COMMAND = 2;
    private static final int ENVELOPE = 10;
    private static final String SUCCEEDED = "storage craftbound:scene succeeded";
    private static final Pattern OUR_ERROR =
            Pattern.compile("/(WARN|ERROR|FATAL)].*craftbound\\.|^\\s+at .*craftbound\\.");
    // The game holds the other end of this script's input, which closes however the game ends.
    private static final String UNTIL_INPUT_ENDS = """
            set -m
            sh "$0" </dev/null & server=$!
            (cat; kill -KILL -- -$server) & watcher=$!
            wait $server
            kill -KILL -- -$watcher
            """;

    private final Process process;
    private final Path log;
    private final Socket rcon;

    // The kinds are the runs in build.gradle.
    static DedicatedServer start(String kind, Path log)
    {
        Path script = FOLDER.resolveSibling("moddev").resolve("runSceneServer" + StringUtils.capitalize(kind) + ".sh");
        if (!Files.exists(script))
            throw new SceneFailure("there is no server '" + kind + "', only craftbound and bare");
        try
        {
            return new DedicatedServer(script, log);
        }
        catch (IOException e)
        {
            throw new SceneFailure("the server did not start: " + e, e);
        }
    }

    private DedicatedServer(Path script, Path log) throws IOException
    {
        this.log = log;
        String password = UUID.randomUUID().toString();
        FileUtils.deleteDirectory(FOLDER.toFile());
        Files.createDirectories(FOLDER.resolve("config"));
        Files.writeString(FOLDER.resolve("config/neoforge-server.toml"), "advertiseDedicatedServerToLan = false");
        Files.writeString(FOLDER.resolve("eula.txt"), "eula=true");
        Files.write(FOLDER.resolve("server.properties"), List.of(
                "server-ip=" + HOST, "server-port=" + PORT, "online-mode=false",
                "level-type=minecraft\\:flat", "generate-structures=false", "view-distance=2", "simulation-distance=5",
                "enable-rcon=true", "rcon.port=" + RCON_PORT, "rcon.password=" + password));
        process = new ProcessBuilder("bash", "-c", UNTIL_INPUT_ENDS, script.toString())
                .redirectErrorStream(true).redirectOutput(log.toFile()).start();
        rcon = connect();
        send(LOGIN, password);
    }

    // RCON is the last thing a server starts, so by then it takes players too.
    private Socket connect()
    {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(GameThread.LOADING_SECONDS);
        while (process.isAlive() && System.nanoTime() < deadline)
        {
            try
            {
                Socket socket = new Socket(HOST, RCON_PORT);
                socket.setSoTimeout((int) TimeUnit.SECONDS.toMillis(GameThread.STEP_SECONDS));
                return socket;
            }
            catch (IOException e)
            {
                GameThread.pause(50);
            }
        }
        close();
        throw new SceneFailure("the server did not start, see " + log);
    }

    static String address()
    {
        return HOST + ":" + PORT;
    }

    // RCON answers with text alone, so whether the command succeeded is stored and asked for.
    void command(String command)
    {
        send(COMMAND, "data modify " + SUCCEEDED + " set value 0b");
        String said = send(COMMAND, "execute store success " + SUCCEEDED + " byte 1 run execute as @p at @s run " + command);
        if (!send(COMMAND, "data get " + SUCCEEDED).endsWith("1b"))
            throw new SceneFailure("command failed: " + (said.isEmpty() ? "it did nothing" : said));
    }

    int ticks()
    {
        return Integer.parseInt(send(COMMAND, "time query gametime").replaceAll("\\D", ""));
    }

    private String send(int type, String text)
    {
        byte[] body = text.getBytes(StandardCharsets.UTF_8);
        try
        {
            rcon.getOutputStream().write(ByteBuffer.allocate(Integer.BYTES + ENVELOPE + body.length)
                    .order(ByteOrder.LITTLE_ENDIAN).putInt(ENVELOPE + body.length).putInt(0).putInt(type).put(body).array());
            var in = new DataInputStream(rcon.getInputStream());
            byte[] answer = in.readNBytes(Integer.reverseBytes(in.readInt()));
            return new String(answer, 8, answer.length - ENVELOPE, StandardCharsets.UTF_8).strip();
        }
        catch (IOException e)
        {
            throw new SceneFailure("the server does not answer, see " + log, e);
        }
    }

    // The game's own log does not have what went wrong here.
    List<String> errors()
    {
        try
        {
            return Files.readAllLines(log).stream().filter(OUR_ERROR.asPredicate()).toList();
        }
        catch (IOException e)
        {
            throw new SceneFailure("no log at " + log, e);
        }
    }

    void close()
    {
        try
        {
            process.getOutputStream().close();
            process.waitFor();
        }
        catch (IOException | InterruptedException e)
        {
            throw new SceneFailure("the server did not stop", e);
        }
    }
}
