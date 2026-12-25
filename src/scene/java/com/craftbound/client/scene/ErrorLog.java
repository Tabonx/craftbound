package com.craftbound.client.scene;

import java.util.ArrayList;
import java.util.LinkedHashSet;
import java.util.List;
import java.util.Queue;
import java.util.Set;
import java.util.concurrent.ConcurrentLinkedQueue;

import org.apache.logging.log4j.Level;
import org.apache.logging.log4j.LogManager;
import org.apache.logging.log4j.core.LogEvent;
import org.apache.logging.log4j.core.LoggerContext;
import org.apache.logging.log4j.core.appender.AbstractAppender;
import org.apache.logging.log4j.core.config.Property;

// Craftbound catches what goes wrong in another mod and plays on without it. That leaves
// a line in the log, which fails the scene. So does what JEI says of a recipe it was asked to place.
final class ErrorLog extends AbstractAppender
{
    private static final String OURS = "craftbound";
    private static final String PLACING = "mezz.jei.library.transfer.";
    // JEI before 1.21.11 says so of its own handler, on every tick a filled smithing table is open.
    private static final String KNOWN = "net.minecraft.world.inventory.SmithingMenu. The Player is not able to move";
    private static final String KIT = ErrorLog.class.getPackageName();

    private final Queue<String> errors = new ConcurrentLinkedQueue<>();

    private ErrorLog()
    {
        super("CraftboundErrors", null, null, true, Property.EMPTY_ARRAY);
    }

    static ErrorLog listen()
    {
        ErrorLog log = new ErrorLog();
        log.start();
        LoggerContext context = (LoggerContext) LogManager.getContext(false);
        context.getConfiguration().getLoggers().values().forEach(logger -> logger.addAppender(log, Level.WARN, null));
        context.updateLoggers();
        return log;
    }

    @Override
    public void append(LogEvent event)
    {
        String message = event.getMessage().getFormattedMessage();
        if (event.getLoggerName().startsWith(KIT) || !concernsUs(event, message))
            return;
        errors.add(message + (event.getThrown() == null ? "" : ": " + event.getThrown()));
    }

    private static boolean concernsUs(LogEvent event, String message)
    {
        if (event.getLoggerName().contains(OURS) || message.contains(OURS + "."))
            return true;
        if (event.getLoggerName().startsWith(PLACING))
            return !message.contains(KNOWN);
        for (Throwable thrown = event.getThrown(); thrown != null; thrown = thrown.getCause())
            for (StackTraceElement frame : thrown.getStackTrace())
                if (frame.getClassName().contains(OURS) && !frame.getClassName().startsWith(KIT))
                    return true;
        return false;
    }

    List<String> take()
    {
        Set<String> taken = new LinkedHashSet<>();
        for (String error = errors.poll(); error != null; error = errors.poll())
            taken.add(error);
        return new ArrayList<>(taken);
    }
}
