package com.craftbound.platform;

//? if >=1.21.8 {
/*import static org.junit.jupiter.api.Assertions.assertDoesNotThrow;
import static org.junit.jupiter.api.Assertions.assertEquals;
import static org.junit.jupiter.api.Assertions.assertFalse;
import static org.junit.jupiter.api.Assertions.assertTrue;

import java.util.Set;
import java.util.stream.Stream;

import org.junit.jupiter.api.Test;

import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.ByteTag;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.StringTag;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.util.ProblemReporter;
import net.minecraft.world.level.storage.TagValueInput;
import net.minecraft.world.level.storage.ValueInput;
import net.neoforged.neoforge.attachment.AttachmentHolder;

class LegacyPlayerDataTest
{
    private static final ResourceLocation STICK = ResourceLocation.parse("minecraft:stick");
    private static final ResourceLocation COGWHEEL = ResourceLocation.parse("create:cogwheel");

    // Loads attachments the way an entity does.
    private static final class Player extends AttachmentHolder
    {
        private Player(CompoundTag saved)
        {
            ValueInput input = TagValueInput.create(ProblemReporter.DISCARDING, HolderLookup.Provider.create(Stream.empty()), saved);
            input.child(ATTACHMENTS_NBT_KEY).ifPresent(this::deserializeAttachments);
            LegacyPlayerData.restore(this, input);
        }

        private Set<ResourceLocation> obtained()
        {
            return getData(CraftboundAttachments.OBTAINED_ITEMS);
        }

        private boolean upgraded()
        {
            return getData(CraftboundAttachments.BOOK_UPGRADED);
        }
    }

    private static Player load(Tag obtained, Tag upgraded)
    {
        CompoundTag attachments = new CompoundTag();
        attachments.put("craftbound:obtained_items", obtained);
        attachments.put("craftbound:book_upgraded", upgraded);
        CompoundTag saved = new CompoundTag();
        saved.put(AttachmentHolder.ATTACHMENTS_NBT_KEY, attachments);
        return new Player(saved);
    }

    private static ListTag items(String... ids)
    {
        ListTag list = new ListTag();
        for (String id : ids)
            list.add(StringTag.valueOf(id));
        return list;
    }

    private static CompoundTag compound(String field, Tag value)
    {
        CompoundTag compound = new CompoundTag();
        compound.put(field, value);
        return compound;
    }

    @Test
    void progressFromAnOlderVersionIsKeptAndCanGrow()
    {
        Player player = load(items("minecraft:stick", "create:cogwheel"), ByteTag.valueOf(true));

        assertEquals(Set.of(STICK, COGWHEEL), player.obtained());
        assertTrue(player.upgraded());
        assertDoesNotThrow(() -> player.obtained().add(ResourceLocation.parse("minecraft:dirt")));
    }

    @Test
    void progressInTheCurrentShapeIsLeftAlone()
    {
        Player player = load(compound("items", items("minecraft:stick")), compound("upgraded", ByteTag.valueOf(true)));

        assertEquals(Set.of(STICK), player.obtained());
        assertTrue(player.upgraded());
    }

    @Test
    void aDamagedItemDoesNotTakeTheOthersWithIt()
    {
        Player player = load(items("minecraft:stick", "Not an id", "create:cogwheel"), ByteTag.valueOf(true));

        assertEquals(Set.of(STICK, COGWHEEL), player.obtained());
        assertTrue(player.upgraded());
    }

    @Test
    void unreadableProgressDoesNotTakeTheRestWithIt()
    {
        Player withoutItems = load(StringTag.valueOf("damaged"), ByteTag.valueOf(true));
        assertEquals(Set.of(), withoutItems.obtained());
        assertTrue(withoutItems.upgraded());

        Player withoutLens = load(items("minecraft:stick"), StringTag.valueOf("damaged"));
        assertEquals(Set.of(STICK), withoutLens.obtained());
        assertFalse(withoutLens.upgraded());
    }

    @Test
    void aPlayerWithNothingSavedStartsEmpty()
    {
        Player player = new Player(new CompoundTag());

        assertEquals(Set.of(), player.obtained());
        assertFalse(player.upgraded());
    }
}
*///?}
