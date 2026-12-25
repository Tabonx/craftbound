package com.craftbound.client.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertThrows;

import java.io.IOException;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.List;

import org.junit.jupiter.api.BeforeEach;
import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class SceneFilesTest
{
    @TempDir
    private Path folder;
    private SceneFiles files;

    @BeforeEach
    void write() throws IOException
    {
        Files.createDirectory(folder.resolve("stages"));
        Files.writeString(folder.resolve("recipe.scene"), "stage anvil\nclick toggle");
        Files.writeString(folder.resolve("stages/anvil.stage"), "# an anvil\nrequires create\nuse 0 -60 2");
        files = new SceneFiles(folder);
    }

    @Test
    void everyStageIsAlsoATour() throws IOException
    {
        assertEquals(List.of("recipe", "tour/anvil"), files.all());
        assertEquals(List.of("requires create", "use 0 -60 2", "tour"), steps("tour/anvil"));
    }

    @Test
    void aStageStandsForItsSteps() throws IOException
    {
        assertEquals(List.of("requires create", "use 0 -60 2", "click toggle"), steps("recipe"));
    }

    @Test
    void aMissingFileIsNamed()
    {
        assertThrows(SceneFailure.class, () -> files.read("nothing"));
        assertThrows(SceneFailure.class, () -> files.parse("stage nothing"));
    }

    private List<String> steps(String scene) throws IOException
    {
        return files.read(scene).stream().map(SceneStep::source).toList();
    }
}
