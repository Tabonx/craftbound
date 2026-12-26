package com.craftbound.client.scene;

import java.util.ArrayList;
import java.util.List;
import java.util.regex.Matcher;
import java.util.regex.Pattern;

// One line of a scene: a verb and its arguments, or a server command when it starts with a slash.
record SceneStep(int line, String source, String verb, List<String> arguments)
{
    static final String COMMAND = "/";
    private static final Pattern WORD = Pattern.compile("\"([^\"]*)\"|([^\\s\"]+)");

    static List<SceneStep> parse(String script)
    {
        List<SceneStep> steps = new ArrayList<>();
        List<String> lines = script.lines().toList();
        for (int i = 0; i < lines.size(); i++)
        {
            String text = lines.get(i).strip();
            if (!text.isEmpty() && !text.startsWith("#"))
                steps.add(of(i + 1, text));
        }
        return steps;
    }

    private static SceneStep of(int line, String text)
    {
        if (text.startsWith(COMMAND))
            return new SceneStep(line, text, COMMAND, List.of(text.substring(COMMAND.length())));
        List<String> words = words(line, text);
        return new SceneStep(line, text, words.get(0), List.copyOf(words.subList(1, words.size())));
    }

    private static List<String> words(int line, String text)
    {
        List<String> words = new ArrayList<>();
        Matcher word = WORD.matcher(text);
        int end = 0;
        while (word.find())
        {
            if (!text.substring(end, word.start()).isBlank())
                throw new SceneFailure("line " + line + ": unclosed quote in: " + text);
            words.add(word.group(1) != null ? word.group(1) : word.group(2));
            end = word.end();
        }
        if (words.isEmpty() || !text.substring(end).isBlank())
            throw new SceneFailure("line " + line + ": unclosed quote in: " + text);
        return words;
    }

    // What brings the open screen back: the last step that opened one, and the buttons that led on from it.
    static List<SceneStep> opening(List<SceneStep> played)
    {
        List<SceneStep> opening = new ArrayList<>();
        for (SceneStep step : played)
        {
            if (step.opens())
                opening.clear();
            if (step.opens() || step.verb().equals("click") && step.argument(0).startsWith("button:"))
                opening.add(step);
        }
        return opening;
    }

    private boolean opens()
    {
        return verb.equals("use") || verb.equals("open");
    }

    String argument(int index)
    {
        if (index >= arguments.size())
            throw new SceneFailure("'" + verb + "' needs " + (index + 1) + " argument(s)");
        return arguments.get(index);
    }

    int number(int index)
    {
        try
        {
            return Integer.parseInt(argument(index));
        }
        catch (NumberFormatException e)
        {
            throw new SceneFailure("'" + argument(index) + "' is not a whole number");
        }
    }

    double decimal(int index)
    {
        try
        {
            return Double.parseDouble(argument(index));
        }
        catch (NumberFormatException e)
        {
            throw new SceneFailure("'" + argument(index) + "' is not a number");
        }
    }

    boolean has(String word)
    {
        return arguments.contains(word);
    }
}
