package com.craftbound.client.scene;

import java.io.IOException;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;

import com.craftbound.client.book.BookProbe;
import com.craftbound.client.book.Rect;
import com.craftbound.client.jei.JeiProbe;
import com.craftbound.progression.UnlockKey;

// One recipe of every category there is, whichever mod it comes from, as the book draws it.
final class Gallery
{
    private static final int COLUMNS = 4;
    private static final int PER_SHEET = 16;

    private final SceneActions actions;

    Gallery(SceneActions actions)
    {
        this.actions = actions;
    }

    void play() throws IOException
    {
        if (!actions.look().shows(List.of("book open")))
            actions.click("toggle");
        List<String> failed = new ArrayList<>();
        List<String> shown = new ArrayList<>();
        ContactSheet sheet = new ContactSheet(COLUMNS);
        for (Map.Entry<String, UnlockKey> product : GameThread.ask(JeiProbe::productOfEachCategory).entrySet())
        {
            String category = product.getKey();
            if (!GameThread.ask(() -> BookProbe.show(ScreenProbe.book(), product.getValue(), category)))
            {
                failed.add(category);
                continue;
            }
            GameThread.waitFrames();
            actions.check();
            Path picture = actions.capture(Element.slug(category));
            sheet.add(picture, GameThread.ask(Gallery::bookOnPicture));
            shown.add(category);
            if (shown.size() % PER_SHEET == 0)
            {
                write(sheet, shown);
                sheet = new ContactSheet(COLUMNS);
            }
        }
        if (shown.size() % PER_SHEET != 0)
            write(sheet, shown);
        if (!failed.isEmpty())
            throw new SceneFailure("the book does not show " + String.join(", ", failed));
    }

    private void write(ContactSheet sheet, List<String> shown) throws IOException
    {
        int number = (shown.size() + PER_SHEET - 1) / PER_SHEET;
        Path file = actions.folder().resolve("overview-" + number + ".png");
        sheet.write(file);
        actions.out().println("          " + file + "  "
                + String.join(", ", shown.subList((number - 1) * PER_SHEET, shown.size())));
    }

    private static Rect bookOnPicture()
    {
        int left = Integer.MAX_VALUE;
        ScreenProbe probe = ScreenProbe.read();
        for (Element element : probe.elements())
            if (element.owner() == Element.Owner.BOOK)
                left = Math.min(left, element.area().x());
        Rect page = probe.find("book").area();
        int scale = Stage.scale();
        return new Rect(left * scale, page.y() * scale, (page.right() - left) * scale, page.height() * scale);
    }
}
