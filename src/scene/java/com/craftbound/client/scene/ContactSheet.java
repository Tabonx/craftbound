package com.craftbound.client.scene;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;

import javax.imageio.ImageIO;

import com.craftbound.client.book.Rect;

// Pictures side by side at half their size, so many states can be looked at in one go.
final class ContactSheet
{
    private static final int SHRINK = 2;
    private static final int GAP = 4;

    private final int columns;
    private final List<BufferedImage> pictures = new ArrayList<>();

    ContactSheet(int columns)
    {
        this.columns = columns;
    }

    void add(Path picture) throws IOException
    {
        pictures.add(shrink(ImageIO.read(picture.toFile())));
    }

    void add(Path picture, Rect part) throws IOException
    {
        BufferedImage whole = ImageIO.read(picture.toFile());
        pictures.add(shrink(whole.getSubimage(part.x(), part.y(), part.width(), part.height())));
    }

    void write(Path file) throws IOException
    {
        int width = pictures.stream().mapToInt(BufferedImage::getWidth).max().orElseThrow() + GAP;
        int height = pictures.stream().mapToInt(BufferedImage::getHeight).max().orElseThrow() + GAP;
        int rows = (pictures.size() + columns - 1) / columns;
        var sheet = new BufferedImage(columns * width - GAP, rows * height - GAP, BufferedImage.TYPE_INT_RGB);
        for (int i = 0; i < pictures.size(); i++)
            copy(pictures.get(i), sheet, i % columns * width, i / columns * height);
        ImageIO.write(sheet, "png", file.toFile());
    }

    private static void copy(BufferedImage picture, BufferedImage sheet, int x, int y)
    {
        int width = picture.getWidth();
        int[] pixels = picture.getRGB(0, 0, width, picture.getHeight(), null, 0, width);
        sheet.setRGB(x, y, width, picture.getHeight(), pixels, 0, width);
    }

    // Each pixel is the average of the square it stands for.
    private static BufferedImage shrink(BufferedImage picture)
    {
        var small = new BufferedImage(picture.getWidth() / SHRINK, picture.getHeight() / SHRINK,
                BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < small.getHeight(); y++)
            for (int x = 0; x < small.getWidth(); x++)
                small.setRGB(x, y, average(picture, x * SHRINK, y * SHRINK));
        return small;
    }

    private static int average(BufferedImage picture, int left, int top)
    {
        int mixed = 0;
        for (int shift = 0; shift <= 16; shift += 8)
        {
            int sum = 0;
            for (int y = top; y < top + SHRINK; y++)
                for (int x = left; x < left + SHRINK; x++)
                    sum += picture.getRGB(x, y) >> shift & 0xFF;
            mixed |= sum / (SHRINK * SHRINK) << shift;
        }
        return mixed;
    }
}
