package fr.geoventure.geocore.mixin;

//? if neoforge && >=26.3 {
import net.neoforged.neoforge.attachment.AttachmentHolder;
import net.neoforged.neoforge.attachment.AttachmentType;
import org.jspecify.annotations.Nullable;
import org.spongepowered.asm.mixin.Mixin;
import org.spongepowered.asm.mixin.gen.Accessor;

import java.util.Map;

/** Youer only: lets {@link fr.geoventure.geocore.compat.YouerRespawns} hand a player's attachments over whole. */
@Mixin(value = AttachmentHolder.class, remap = false)
public interface MixinYouerAttachments {

    @Accessor("attachments")
    @Nullable Map<AttachmentType<?>, Object> geocore$attachments();

    @Accessor("attachments")
    void geocore$attachments(@Nullable Map<AttachmentType<?>, Object> attachments);
}
//?}
