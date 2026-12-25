package com.craftbound.client.scene;

import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.PrintStream;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.TreeSet;
import java.util.stream.Stream;

import javax.imageio.ImageIO;

import com.craftbound.client.book.Rect;

// Finds what looks different in two folders of screenshots and puts both looks side by side.
public final class PictureDiff
{
    // Something changed where a good part of a square did. Less is an arm that swayed or a
    // blinking cursor, which no two games share.
    static final int CELL = 16;
    static final int CHANGED_PIXELS = 64;
    private static final int COLOR_TOLERANCE = 24;
    private static final int MARGIN = 48;
    private static final int GAP = 8;
    private static final String PICTURE = ".png";

    // before, after, and where the pairs go.
    public static void main(String[] folders) throws IOException
    {
        compare(Path.of(folders[0]), Path.of(folders[1]), Path.of(folders[2]), System.out);
    }

    static void compare(Path before, Path after, Path pairs, PrintStream out) throws IOException
    {
        Set<String> old = pictures(before);
        Set<String> now = pictures(after);
        record Change(String name, Path pair, int cells)
        {
        }
        List<Change> changes = new ArrayList<>();
        for (String name : now)
        {
            if (!old.contains(name))
                continue;
            BufferedImage one = ImageIO.read(before.resolve(name).toFile());
            BufferedImage other = ImageIO.read(after.resolve(name).toFile());
            List<Rect> cells = changedCells(one, other);
            if (cells.isEmpty())
                continue;
            Path pair = pairs.resolve(name);
            Files.createDirectories(pair.getParent());
            ImageIO.write(sideBySide(one, other, around(cells, one, other)), "png", pair.toFile());
            changes.add(new Change(name, pair, cells.size()));
        }

        changes.sort(Comparator.comparingInt(Change::cells).reversed().thenComparing(Change::name));
        changes.forEach(change -> out.println("changed  " + change.pair()));
        now.stream().filter(name -> !old.contains(name)).forEach(name -> out.println("new      " + after.resolve(name)));
        // A scene nobody played this time took nothing away.
        old.stream().filter(name -> !now.contains(name) && Files.exists(after.resolve(name).getParent()))
                .forEach(name -> out.println("gone     " + name));
        out.println(changes.size() + " of " + now.size() + " pictures changed, each is before | after");
    }

    // An overview only repeats the pictures it is made of.
    private static Set<String> pictures(Path folder) throws IOException
    {
        try (Stream<Path> files = Files.walk(folder))
        {
            return new TreeSet<>(files.map(file -> folder.relativize(file).toString())
                    .filter(name -> name.endsWith(PICTURE) && !Path.of(name).getFileName().toString().startsWith("overview"))
                    .toList());
        }
    }

    static List<Rect> changedCells(BufferedImage one, BufferedImage other)
    {
        int width = Math.max(one.getWidth(), other.getWidth());
        int height = Math.max(one.getHeight(), other.getHeight());
        // Half a cell apart, so a change on the edge between two counts whole in one of them.
        Set<Rect> cells = new HashSet<>();
        for (int y = 0; y < height; y += CELL / 2)
            for (int x = 0; x < width; x += CELL / 2)
            {
                Rect cell = new Rect(x, y, Math.min(CELL, width - x), Math.min(CELL, height - y));
                if (changedPixels(one, other, cell) >= CHANGED_PIXELS)
                    cells.add(cell);
            }
        return List.copyOf(cells);
    }

    private static int changedPixels(BufferedImage one, BufferedImage other, Rect cell)
    {
        int changed = 0;
        for (int y = cell.y(); y < cell.bottom(); y++)
            for (int x = cell.x(); x < cell.right(); x++)
                if (differ(pixel(one, x, y), pixel(other, x, y)))
                    changed++;
        return changed;
    }

    private static int pixel(BufferedImage picture, int x, int y)
    {
        return x < picture.getWidth() && y < picture.getHeight() ? picture.getRGB(x, y) : 0;
    }

    private static boolean differ(int one, int other)
    {
        for (int shift = 0; shift <= 16; shift += 8)
            if (Math.abs((one >> shift & 0xFF) - (other >> shift & 0xFF)) > COLOR_TOLERANCE)
                return true;
        return false;
    }

    private static Rect around(List<Rect> cells, BufferedImage one, BufferedImage other)
    {
        int left = Math.max(0, cells.stream().mapToInt(Rect::x).min().orElseThrow() - MARGIN);
        int top = Math.max(0, cells.stream().mapToInt(Rect::y).min().orElseThrow() - MARGIN);
        int right = Math.min(Math.max(one.getWidth(), other.getWidth()),
                cells.stream().mapToInt(Rect::right).max().orElseThrow() + MARGIN);
        int bottom = Math.min(Math.max(one.getHeight(), other.getHeight()),
                cells.stream().mapToInt(Rect::bottom).max().orElseThrow() + MARGIN);
        return new Rect(left, top, right - left, bottom - top);
    }

    private static BufferedImage sideBySide(BufferedImage one, BufferedImage other, Rect part)
    {
        var pair = new BufferedImage(2 * part.width() + GAP, part.height(), BufferedImage.TYPE_INT_RGB);
        for (int y = 0; y < part.height(); y++)
            for (int x = 0; x < part.width(); x++)
            {
                pair.setRGB(x, y, pixel(one, part.x() + x, part.y() + y));
                pair.setRGB(part.width() + GAP + x, y, pixel(other, part.x() + x, part.y() + y));
            }
        return pair;
    }

    private PictureDiff() {}
}
