/*
 * MC Skin Creator - Minecraft mod
 * Copyright (c) 2026 clixmods. All rights reserved.
 *
 * Proprietary, source-available. See the LICENSE file at the root of this
 * repository.
 */
package fr.clixmods.mcsc.mod.sharing;

import java.nio.charset.StandardCharsets;

import fr.clixmods.mcsc.mod.MCSkinCreator;
import io.netty.buffer.ByteBuf;
import io.netty.buffer.Unpooled;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.Identifier;
import net.minecraft.server.level.ServerPlayer;

/**
 * The server's end of the wire, and the one place that names each loader's way of carrying a
 * mod's messages. The client's end is {@link ClientSharingNetwork}.
 *
 * <p>Two channels of bare bytes, one each way: {@link #WEAR} to the server, {@link #LOOK} from
 * it. Every loader carries them the same way on the wire, so the players of one server need
 * not run the same loader, nor the server theirs. Both are optional everywhere: a player or a
 * server without the mod is let in, and is sent nothing it has not asked for.
 *
 * <p>Quilt has no API for this, QSL being gone, and the mod does not ask its players for the
 * Fabric API. There the mixins of {@code mcskincreator.quilt.mixins.json} do the receiving and
 * the ticking, nobody can tell beforehand who has the mod, and everybody is greeted: a game
 * without the mod drops a message it does not know.
 */
public final class SharingNetwork {
    public static final Identifier WEAR = MCSkinCreator.id("wear");
    public static final Identifier LOOK = MCSkinCreator.id("look");

    //? if forge && >=1.20.2 {
    /*static net.minecraftforge.network.EventNetworkChannel wear;
    static net.minecraftforge.network.EventNetworkChannel look;
    *///?} elif forge {
    /*static net.minecraftforge.network.event.EventNetworkChannel wear;
    static net.minecraftforge.network.event.EventNetworkChannel look;
    *///?}

    private SharingNetwork() {
    }

    //? if fabric && >=26.1 {
    /*public static void register() {
        net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.serverboundPlay()
                .register(SharingPayload.WEAR, SharingPayload.codec(SharingPayload.WEAR));
        net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.clientboundPlay()
                .register(SharingPayload.LOOK, SharingPayload.codec(SharingPayload.LOOK));
        listen();
    }
    *///?} elif fabric && >=1.20.5 {
    public static void register() {
        net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.playC2S()
                .register(SharingPayload.WEAR, SharingPayload.codec(SharingPayload.WEAR));
        net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry.playS2C()
                .register(SharingPayload.LOOK, SharingPayload.codec(SharingPayload.LOOK));
        listen();
    }
    //?} elif fabric {
    /*public static void register() {
        net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.registerGlobalReceiver(WEAR,
                (server, player, handler, buffer, sender) -> ServerSharing.receive(player, copy(buffer)));
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(ServerSharing::tick);
    }
    *///?} elif quilt {
    /*public static void register() {
        // Nothing to register: the mixins call ServerSharing themselves.
    }
    *///?} elif neoforge {
    /*public static void register(net.neoforged.bus.api.IEventBus bus) {
        bus.addListener((net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent event) ->
                // Never to be changed: NeoForge turns away a player whose number is another,
                // optional or not. The protocol has its own, in the messages.
                event.registrar("1").optional()
                        .playToServer(SharingPayload.WEAR, SharingPayload.codec(SharingPayload.WEAR),
                                (payload, context) -> ServerSharing.receive((ServerPlayer) context.player(), payload.data()))
                        .playToClient(SharingPayload.LOOK, SharingPayload.codec(SharingPayload.LOOK),
                                (payload, context) -> ClientSharing.receive(payload.data())));
        net.neoforged.neoforge.common.NeoForge.EVENT_BUS.addListener(
                (net.neoforged.neoforge.event.tick.ServerTickEvent.Post event) -> ServerSharing.tick(event.getServer()));
    }
    *///?} elif >=1.20.2 {
    /*public static void register() {
        wear = channel(WEAR);
        look = channel(LOOK);
        wear.addListener((net.minecraftforge.event.network.CustomPayloadEvent event) -> {
            ServerPlayer player = event.getSource().getSender();
            if (player != null && event.getPayload() != null) {
                ServerSharing.receive(player, copy(event.getPayload()));
            }
            event.getSource().setPacketHandled(true);
        });
        if (net.minecraftforge.fml.loading.FMLEnvironment.dist == net.minecraftforge.api.distmarker.Dist.CLIENT) {
            look.addListener((net.minecraftforge.event.network.CustomPayloadEvent event) -> {
                if (event.getSource().isClientSide() && event.getPayload() != null) {
                    ClientSharing.receive(copy(event.getPayload()));
                }
                event.getSource().setPacketHandled(true);
            });
        }
        listen();
    }

    private static net.minecraftforge.network.EventNetworkChannel channel(Identifier id) {
        // The number is the channel's and stays: the protocol has its own, in the messages.
        return net.minecraftforge.network.ChannelBuilder.named(id).networkProtocolVersion(1)
                .acceptedVersions((status, version) -> true).eventNetworkChannel();
    }
    *///?} else {
    /*public static void register() {
        wear = channel(WEAR);
        look = channel(LOOK);
        wear.addListener((net.minecraftforge.network.NetworkEvent event) -> {
            net.minecraftforge.network.NetworkEvent.Context context = event.getSource().get();
            if (context.getSender() != null && event.getPayload() != null) {
                ServerSharing.receive(context.getSender(), copy(event.getPayload()));
            }
            context.setPacketHandled(true);
        });
        if (net.minecraftforge.fml.loading.FMLEnvironment.dist == net.minecraftforge.api.distmarker.Dist.CLIENT) {
            look.addListener((net.minecraftforge.network.NetworkEvent event) -> {
                net.minecraftforge.network.NetworkEvent.Context context = event.getSource().get();
                if (context.getDirection() == net.minecraftforge.network.NetworkDirection.PLAY_TO_CLIENT
                        && event.getPayload() != null) {
                    ClientSharing.receive(copy(event.getPayload()));
                }
                context.setPacketHandled(true);
            });
        }
        listen();
    }

    private static net.minecraftforge.network.event.EventNetworkChannel channel(Identifier id) {
        // Any version, and none at all: the protocol has its own number, in the messages.
        return net.minecraftforge.network.NetworkRegistry.newEventChannel(id, () -> "1",
                version -> true, version -> true);
    }
    *///?}

    //? if fabric && >=1.20.5 {
    private static void listen() {
        net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.registerGlobalReceiver(SharingPayload.WEAR,
                (payload, context) -> ServerSharing.receive(context.player(), payload.data()));
        net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents.END_SERVER_TICK.register(ServerSharing::tick);
    }
    //?} elif forge && >=1.21.9 {
    /*private static void listen() {
        net.minecraftforge.event.TickEvent.ServerTickEvent.Post.BUS.addListener(event -> {
            ServerSharing.tick(event.server());
        });
    }
    *///?} elif forge && >=1.21.6 {
    /*private static void listen() {
        net.minecraftforge.event.TickEvent.ServerTickEvent.Post.BUS.addListener(event -> {
            ServerSharing.tick(event.getServer());
        });
    }
    *///?} elif forge {
    /*private static void listen() {
        net.minecraftforge.common.MinecraftForge.EVENT_BUS.addListener(
                (net.minecraftforge.event.TickEvent.ServerTickEvent event) -> {
                    if (event.phase == net.minecraftforge.event.TickEvent.Phase.END) {
                        ServerSharing.tick(event.getServer());
                    }
                });
    }
    *///?}

    /** Whether the player's game said it knows the channel, where a loader can tell. */
    static boolean reaches(ServerPlayer player) {
        //? if fabric {
        return net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.canSend(player, LOOK);
        //?} elif quilt {
        /*return true;
        *///?} elif neoforge {
        /*return net.neoforged.neoforge.network.registration.NetworkRegistry.hasChannel(player.connection, LOOK);
        *///?} elif >=1.20.2 {
        /*return look.isRemotePresent(player.connection.getConnection());
        *///?} else {
        /*return look.isRemotePresent(player.connection.connection);
        *///?}
    }

    /** The first message of all. On Quilt it follows the announcement the other loaders make. */
    static void greet(ServerPlayer player, byte[] message) {
        //? if quilt && >=1.20.2 {
        /*player.connection.send(new net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket(
                SharingPayload.register(channels(WEAR))));
        *///?} elif quilt {
        /*player.connection.send(new net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket(
                new Identifier("register"), buffer(channels(WEAR))));
        *///?}
        send(player, message);
    }

    static void send(ServerPlayer player, byte[] message) {
        //? if fabric && <1.20.5 {
        /*net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking.send(player, LOOK, buffer(message));
        *///?} elif forge && >=1.20.5 {
        /*// Not the channel's own send: what it builds has no bytes to read on a connection
        // inside one game, the host of a world opened to the LAN.
        player.connection.send(new net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket(
                net.minecraftforge.network.ForgePayload.create(LOOK, buffer(message))));
        *///?} elif forge && >=1.20.2 {
        /*look.send(buffer(message), player.connection.getConnection());
        *///?} elif neoforge {
        /*// A player can leave between the greeting and now, and NeoForge throws at what it cannot send.
        if (reaches(player)) {
            player.connection.send(new net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket(
                    SharingPayload.look(message)));
        }
        *///?} elif >=1.20.2 {
        player.connection.send(new net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket(
                SharingPayload.look(message)));
        //?} else {
        /*player.connection.send(new net.minecraft.network.protocol.game.ClientboundCustomPayloadPacket(
                LOOK, buffer(message)));
        *///?}
    }

    /** What {@code minecraft:register} carries: the names of the channels one listens to. */
    static byte[] channels(Identifier listened) {
        return listened.toString().getBytes(StandardCharsets.US_ASCII);
    }

    static FriendlyByteBuf buffer(byte[] data) {
        return new FriendlyByteBuf(Unpooled.wrappedBuffer(data));
    }

    /** The whole of a message, left unread for whoever comes next. Nothing when it is too long. */
    public static byte[] copy(ByteBuf buffer) {
        int length = buffer.readableBytes();
        byte[] data = new byte[length > SharingMessages.MAX_BYTES_FROM_SERVER ? 0 : length];
        buffer.getBytes(buffer.readerIndex(), data);
        return data;
    }

    /** The same, read: the game refuses a packet with something left in it. */
    static byte[] take(ByteBuf buffer) {
        byte[] data = copy(buffer);
        buffer.skipBytes(buffer.readableBytes());
        return data;
    }
}
