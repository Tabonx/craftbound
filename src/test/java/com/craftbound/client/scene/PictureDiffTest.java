package com.craftbound.client.scene;

import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.awt.image.BufferedImage;
import java.io.ByteArrayOutputStream;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;

import javax.imageio.ImageIO;

import org.junit.jupiter.api.Test;
import org.junit.jupiter.api.io.TempDir;

class PictureDiffTest
{
    private static final int SIDE = 64;

    @TempDir
    Path folder;

    @Test
    void theSamePictureHasNotChanged()
    {
        assertTrue(PictureDiff.changedCells(picture(0, 0), picture(0, 0)).isEmpty());
    }

    @Test
    void aSparkOrABlinkingCursorIsNoChange()
    {
        assertTrue(PictureDiff.changedCells(picture(0, 0), picture(18, 3)).isEmpty());
    }

    @Test
    void aSmallIconIsAChange()
    {
        assertFalse(PictureDiff.changedCells(picture(0, 0), picture(9, 9)).isEmpty());
    }

    @Test
    void aPictureOfAnotherSizeHasChanged()
    {
        var wider = new BufferedImage(SIDE + 16, SIDE, BufferedImage.TYPE_INT_RGB);
        fill(wider, SIDE, 0, 16, 16);

        assertFalse(PictureDiff.changedCells(picture(0, 0), wider).isEmpty());
    }

    @Test
    void tellsChangedNewAndGonePicturesOfPlayedScenes() throws IOException
    {
        save("before/scene/same.png", 0);
        save("before/scene/other.png", 0);
        save("before/scene/gone.png", 0);
        save("before/not-played/any.png", 0);
        save("after/scene/same.png", 0);
        save("after/scene/other.png", 20);
        save("after/scene/fresh.png", 0);
        save("after/scene/overview.png", 20);
        var said = new ByteArrayOutputStream();

        PictureDiff.compare(folder.resolve("before"), folder.resolve("after"), folder.resolve("pairs"),
                new PrintStream(said));

        assertEquals("""
                changed  %s
                new      %s
                gone     scene/gone.png
                1 of 3 pictures changed, each is before | after
                """.formatted(folder.resolve("pairs/scene/other.png"), folder.resolve("after/scene/fresh.png")),
                said.toString().replace(System.lineSeparator(), "\n"));
        assertTrue(Files.exists(folder.resolve("pairs/scene/other.png")));
    }

    private void save(String name, int side) throws IOException
    {
        Path file = folder.resolve(name);
        Files.createDirectories(file.getParent());
        ImageIO.write(picture(side, side), "png", file.toFile());
    }

    private static BufferedImage picture(int width, int height)
    {
        var picture = new BufferedImage(SIDE, SIDE, BufferedImage.TYPE_INT_RGB);
        fill(picture, 20, 20, width, height);
        return picture;
    }

    private static void fill(BufferedImage picture, int left, int top, int width, int height)
    {
        for (int y = top; y < top + height; y++)
            for (int x = left; x < left + width; x++)
                picture.setRGB(x, y, 0xFFFFFF);
    }
}
