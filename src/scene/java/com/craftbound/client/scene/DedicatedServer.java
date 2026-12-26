package com.craftbound.client.scene;

import java.io.ByteArrayOutputStream;
import java.io.DataInputStream;
import java.io.IOException;
import java.net.InetAddress;
import java.net.ServerSocket;
import java.net.Socket;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.Arrays;
import java.util.List;
import java.util.UUID;
import java.util.concurrent.TimeUnit;
import java.util.regex.Pattern;

import org.apache.commons.io.FileUtils;
import org.apache.commons.lang3.StringUtils;

// A server in a process of its own with a flat world, a fresh one or the one the last server left. It
// takes commands over RCON, which needs nothing of ours on it and answers once a command has run.
final class DedicatedServer
{
    private static final Path FOLDER = Path.of(System.getProperty("craftbound.scenes.server"));
    private static final String HOST = "127.0.0.1";
    // Below what systems hand out as free ports, and different in every game running at the time.
    private static final int PORT = 10_000 + (int) (ProcessHandle.current().pid() % 10_000) * 2;
    private static final int RCON_PORT = PORT + 1;
    private static final int LOGIN = 3;
    private static final int COMMAND = 2;
    private static final int UNKNOWN = 0;
    private static final String TO_UNKNOWN = "Unknown request 0";
    private static final int ENVELOPE = 10;
    private static final int LONGEST_PART = 4096;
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
    private int errorsTaken = 0;

    // The kinds are the runs in build.gradle.
    static DedicatedServer start(String kind, Path log, boolean keepWorld)
    {
        Path script = FOLDER.resolveSibling("moddev").resolve("runSceneServer" + StringUtils.capitalize(kind) + ".sh");
        if (!Files.exists(script))
            throw new SceneFailure("there is no server '" + kind + "', only craftbound, bare and withoutJei");
        try
        {
            return new DedicatedServer(script, log, keepWorld);
        }
        catch (IOException e)
        {
            throw new SceneFailure("the server did not start: " + e, e);
        }
    }

    private DedicatedServer(Path script, Path log, boolean keepWorld) throws IOException
    {
        this.log = log;
        awaitFree(PORT);
        awaitFree(RCON_PORT);
        String password = UUID.randomUUID().toString();
        if (!keepWorld)
            FileUtils.deleteDirectory(FOLDER.toFile());
        Files.createDirectories(FOLDER.resolve("config"));
        Files.writeString(FOLDER.resolve("config/neoforge-server.toml"), "advertiseDedicatedServerToLan = false");
        Files.writeString(FOLDER.resolve("eula.txt"), "eula=true");
        Files.write(FOLDER.resolve("server.properties"), List.of(
                "server-ip=" + HOST, "server-port=" + PORT, "online-mode=false",
                "level-type=minecraft\\:flat", "generate-structures=false", "difficulty=peaceful",
                "view-distance=2", "simulation-distance=5",
                "enable-rcon=true", "rcon.port=" + RCON_PORT, "rcon.password=" + password));
        process = new ProcessBuilder("bash", "-c", UNTIL_INPUT_ENDS, script.toString())
                .redirectErrorStream(true).redirectOutput(log.toFile()).start();
        try
        {
            rcon = connect();
            send(LOGIN, password);
        }
        catch (SceneFailure e)
        {
            close();
            throw e;
        }
    }

    // The server before this one holds its ports for a moment after it was killed.
    private static void awaitFree(int port)
    {
        long deadline = System.nanoTime() + TimeUnit.SECONDS.toNanos(GameThread.STEP_SECONDS);
        while (!isFree(port))
        {
            if (System.nanoTime() > deadline)
                throw new SceneFailure("something else listens on port " + port);
            GameThread.pause(50);
        }
    }

    private static boolean isFree(int port)
    {
        try (var probe = new ServerSocket(port, 1, InetAddress.getByName(HOST)))
        {
            return true;
        }
        catch (IOException e)
        {
            return false;
        }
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

    // A long answer comes in parts and none says it is the last, so the answer to a second request ends it.
    private String send(int type, String text)
    {
        try
        {
            write(type, text);
            var in = new DataInputStream(rcon.getInputStream());
            byte[] part = read(in);
            var answer = new ByteArrayOutputStream();
            answer.write(part);
            if (part.length >= LONGEST_PART)
            {
                write(UNKNOWN, "");
                for (part = read(in); !asText(part).equals(TO_UNKNOWN); part = read(in))
                    answer.write(part);
            }
            return asText(answer.toByteArray()).strip();
        }
        catch (IOException e)
        {
            throw new SceneFailure("the server does not answer, see " + log, e);
        }
    }

    private void write(int type, String text) throws IOException
    {
        byte[] body = text.getBytes(StandardCharsets.UTF_8);
        rcon.getOutputStream().write(ByteBuffer.allocate(Integer.BYTES + ENVELOPE + body.length)
                .order(ByteOrder.LITTLE_ENDIAN).putInt(ENVELOPE + body.length).putInt(0).putInt(type).put(body).array());
    }

    private static byte[] read(DataInputStream in) throws IOException
    {
        byte[] packet = in.readNBytes(Integer.reverseBytes(in.readInt()));
        return Arrays.copyOfRange(packet, 8, packet.length - 2);
    }

    private static String asText(byte[] bytes)
    {
        return new String(bytes, StandardCharsets.UTF_8);
    }

    // The game's own log does not have what went wrong here.
    List<String> takeErrors()
    {
        try
        {
            List<String> errors = Files.readAllLines(log).stream().filter(OUR_ERROR.asPredicate()).toList();
            List<String> taken = errors.subList(errorsTaken, errors.size());
            errorsTaken = errors.size();
            return taken;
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
