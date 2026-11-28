package network.wilburn.hoaviolation.net;

import java.util.function.Consumer;

import io.netty.buffer.ByteBuf;

import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.neoforge.network.PacketDistributor;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

import network.wilburn.hoaviolation.HoaViolation;

/** The two messages the server sends: "here is how your lot is doing" and "read this notice". */
public final class HoaNetwork {
    private HoaNetwork() {}

    /** What the mailbox screen shows. */
    public record MailboxStatus(String owner, int tackiness, int limit, int overgrownPercent, int overgrownLimit, int radius)
            implements CustomPacketPayload {
        public static final Type<MailboxStatus> TYPE = new Type<>(HoaViolation.id("mailbox_status"));
        public static final StreamCodec<ByteBuf, MailboxStatus> CODEC = StreamCodec.composite(
                ByteBufCodecs.STRING_UTF8, MailboxStatus::owner,
                ByteBufCodecs.VAR_INT, MailboxStatus::tackiness,
                ByteBufCodecs.VAR_INT, MailboxStatus::limit,
                ByteBufCodecs.VAR_INT, MailboxStatus::overgrownPercent,
                ByteBufCodecs.VAR_INT, MailboxStatus::overgrownLimit,
                ByteBufCodecs.VAR_INT, MailboxStatus::radius,
                MailboxStatus::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Opens the notice screen with what the notice says. */
    public record ShowNotice(CompoundTag data) implements CustomPacketPayload {
        public static final Type<ShowNotice> TYPE = new Type<>(HoaViolation.id("show_notice"));
        public static final StreamCodec<ByteBuf, ShowNotice> CODEC = ByteBufCodecs.COMPOUND_TAG.map(ShowNotice::new, ShowNotice::data);

        @Override
        public Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Set by the client half of the mod; the server never opens screens. */
    public static Consumer<MailboxStatus> onMailboxStatus = status -> {};
    public static Consumer<CompoundTag> onShowNotice = data -> {};

    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");
        registrar.playToClient(MailboxStatus.TYPE, MailboxStatus.CODEC, (status, context) -> onMailboxStatus.accept(status));
        registrar.playToClient(ShowNotice.TYPE, ShowNotice.CODEC, (notice, context) -> onShowNotice.accept(notice.data()));
    }

    /** Sends if the player's client can take it. Returns false otherwise (for example a game-test player). */
    public static boolean send(ServerPlayer player, CustomPacketPayload payload) {
        if (player.connection == null || !player.connection.hasChannel(payload.type())) {
            return false;
        }
        PacketDistributor.sendToPlayer(player, payload);
        return true;
    }
}
