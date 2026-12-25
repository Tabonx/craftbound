package com.craftbound.client.scene;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;

// Finds scenes by name. Every *.scene is one. Every stages/*.stage, which only opens a screen, makes
// another by itself: a tour of the states the book has on that screen.
record SceneFiles(Path folder)
{
    private static final String TOUR = "tour/";
    private static final String SCENE_FILE = ".scene";
    private static final String STAGE_FILE = ".stage";

    List<String> all() throws IOException
    {
        return Stream.concat(names(folder, SCENE_FILE), names(stages(), STAGE_FILE).map(TOUR::concat)).toList();
    }

    List<SceneStep> read(String scene) throws IOException
    {
        if (scene.startsWith(TOUR))
            return parse("stage " + scene.substring(TOUR.length()) + "\ntour");
        return parse(text(folder.resolve(scene + SCENE_FILE)));
    }

    // A `stage` step stands for the steps in its file.
    List<SceneStep> parse(String script) throws IOException
    {
        List<SceneStep> steps = new ArrayList<>();
        for (SceneStep step : SceneStep.parse(script))
        {
            if (step.verb().equals("stage"))
                steps.addAll(parse(text(stages().resolve(step.argument(0) + STAGE_FILE))));
            else
                steps.add(step);
        }
        return steps;
    }

    private Path stages()
    {
        return folder.resolve("stages");
    }

    private static String text(Path file) throws IOException
    {
        if (!Files.exists(file))
            throw new SceneFailure("there is no " + file);
        return Files.readString(file);
    }

    private static Stream<String> names(Path folder, String extension) throws IOException
    {
        try (Stream<Path> files = Files.list(folder))
        {
            return files.map(file -> file.getFileName().toString()).filter(name -> name.endsWith(extension))
                    .map(name -> name.substring(0, name.length() - extension.length())).sorted().toList().stream();
        }
    }
}
