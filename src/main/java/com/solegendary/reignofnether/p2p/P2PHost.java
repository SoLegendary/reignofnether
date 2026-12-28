package com.solegendary.reignofnether.p2p;

import com.google.gson.JsonElement;
import com.mojang.authlib.GameProfile;
import com.google.gson.JsonObject;
import com.google.gson.JsonParser;
import com.solegendary.reignofnether.ReignOfNether;
import com.solegendary.reignofnether.util.WorldState;
import net.minecraft.client.Minecraft;
import net.minecraft.client.server.IntegratedServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.util.HttpUtil;
import net.minecraftforge.client.event.ClientPlayerNetworkEvent;
import net.minecraftforge.event.server.ServerStoppingEvent;
import net.minecraftforge.eventbus.api.SubscribeEvent;

import javax.annotation.Nullable;
import java.net.DatagramSocket;
import java.net.InetAddress;
import java.net.Socket;
import java.util.HexFormat;
import java.util.List;
import java.util.Set;
import java.util.concurrent.ConcurrentHashMap;
import java.util.concurrent.CopyOnWriteArrayList;

/**
 * Hosting the open singleplayer world for players elsewhere. Opens it to LAN, then:
 * - the website code: the website introduces each joiner, we punch a UDP path to them and tunnel it to our port;
 * - the direct code: our public address (UPnP-forwarded port, or IPv6) and a secret, for when the website is down.
 * Nothing goes through a relay.
 * An instance is one hosting session and owns its router ports, website listing and links, so a session that was
 * stopped while still starting cleans up after itself and never touches a newer one.
 */
public final class P2PHost {

    public enum State { OFF, STARTING, HOSTING }

    public static volatile State state = State.OFF;
    @Nullable public static volatile String websiteCode, directCode;
    /** Why the website code is missing: the website's error code, or null. */
    @Nullable public static volatile String websiteError;
    public static volatile boolean isPublic;

    /** The session being hosted, or null. Changed together with the fields above, under this class's lock. */
    @Nullable private static volatile P2PHost current;
    private static final Object ROUTER = new Object(); // sessions of one world share its TCP port
    private static final long RENEW_MS = 30 * 60_000; // well within Upnp's 2 h lease

    private final IntegratedServer server;
    private final int port;
    private final byte[] secret = P2PApi.randomBytes(JoinCode.SECRET_BYTES);
    @Nullable private volatile String token, code; // our website listing
    @Nullable private volatile Upnp upnp;
    @Nullable private volatile InetAddress upnpIp;
    private final Set<String> handled = ConcurrentHashMap.newKeySet();
    private final List<Rudp> links = new CopyOnWriteArrayList<>();
    private final List<Integer> udpMapped = new CopyOnWriteArrayList<>();
    private volatile boolean tcpMapped;
    private static boolean hookAdded;
    @Nullable private static volatile GameProfile oppedHost; // deopped when the world closes, so ops.json doesn't keep it

    static {
        WorldState.onServerReset(() -> HandshakeSecret.required = null);
    }

    private P2PHost(IntegratedServer server) {
        this.server = server;
        this.port = server.getPort();
    }

    /** On the client thread, while in our own singleplayer world. */
    public static void start(boolean listPublicly) {
        IntegratedServer s = Minecraft.getInstance().getSingleplayerServer();
        if (state != State.OFF || s == null)
            return;
        if (!s.isPublished() && !s.publishServer(s.getDefaultGameType(), false, HttpUtil.getAvailablePort()))
            return;
        s.setUsesAuthentication(true); // Mojang-checked accounts, encrypted connection
        // the host runs the match: OP even in a world without cheats
        GameProfile host = Minecraft.getInstance().player != null ? Minecraft.getInstance().player.getGameProfile() : null;
        s.execute(() -> {
            // a world opened to LAN with cheats makes everyone who joins an operator: never online
            s.getPlayerList().setAllowCheatsForAllPlayers(false);
            if (host != null && !s.getPlayerList().isOp(host)) {
                s.getPlayerList().op(host);
                oppedHost = host;
            }
            for (ServerPlayer p : s.getPlayerList().getPlayers())
                s.getPlayerList().sendPlayerPermissionLevel(p);
        });
        P2PHost session = new P2PHost(s);
        synchronized (P2PHost.class) {
            current = session;
            HandshakeSecret.required = session.secret;
            isPublic = listPublicly;
            websiteCode = directCode = websiteError = null;
            state = State.STARTING;
        }
        if (!hookAdded) {
            hookAdded = true;
            Runtime.getRuntime().addShutdownHook(new Thread(P2PHost::stop)); // don't leave router ports open
        }
        Thread t = new Thread(session::run, "RoN P2P host");
        t.setDaemon(true);
        t.start();
    }

    /** Runs `r` unless this session was stopped meanwhile; then returns false. */
    private boolean ifCurrent(Runnable r) {
        synchronized (P2PHost.class) {
            if (current != this)
                return false;
            r.run();
            return true;
        }
    }

    private void run() {
        Upnp u = Upnp.discover();
        long mappedAt = System.currentTimeMillis();
        if (u != null) {
            upnp = u;
            mapTcp(u);
            if (current == this)
                upnpIp = u.externalIp();
        }
        InetAddress direct = tcpMapped && upnpIp != null && !HandshakeSecret.isLocal(upnpIp) ? upnpIp : P2PApi.globalIpv6();
        if (direct != null) {
            String encoded = new JoinCode(direct, port, secret, JoinCode.versionHash(ReignOfNether.VERSION_STRING)).encode();
            ifCurrent(() -> directCode = encoded);
        }
        register();
        ifCurrent(() -> state = State.HOSTING);
        while (current == this && server.isRunning()) {
            if (tcpMapped && System.currentTimeMillis() - mappedAt > RENEW_MS) {
                mappedAt = System.currentTimeMillis();
                mapTcp(u);
            }
            if (token != null)
                heartbeat();
            else if (websiteError != null && !"auth_failed".equals(websiteError))
                register(); // the website was down: keep trying, the direct code works meanwhile
            sleep(token != null ? 1000 : 15000);
        }
    }

    /** Opens our TCP port on the router, or renews its lease. */
    private void mapTcp(Upnp u) {
        synchronized (ROUTER) { // so close() either sees the mapping or prevents it
            if (current == this && u.map(port, "TCP"))
                tcpMapped = true;
        }
    }

    private void register() {
        if (current != this)
            return;
        try {
            JsonObject body = P2PApi.proof();
            body.addProperty("public", isPublic);
            body.add("meta", P2PApi.meta());
            JsonObject r = P2PApi.call("POST", "/host", body, null);
            token = r.get("token").getAsString();
            code = r.get("code").getAsString();
            if (!ifCurrent(() -> {
                websiteCode = code;
                websiteError = null;
            }))
                unlist(); // stopped while we were asking
        } catch (P2PApi.ApiException e) {
            ifCurrent(() -> websiteError = e.code);
            ReignOfNether.LOGGER.warn("P2P: no website code ({}: {})", e.code, e.getMessage());
        }
    }

    private void heartbeat() {
        String websiteCode = code; // ours, not a newer session's
        JsonObject body = new JsonObject();
        body.addProperty("players", Math.max(0, server.getPlayerCount() - 1));
        try {
            JsonObject r = P2PApi.call("POST", "/" + websiteCode + "/heartbeat", body, token);
            for (JsonElement e : r.getAsJsonArray("joins")) {
                JsonObject join = e.getAsJsonObject();
                String id = join.get("id").getAsString();
                if (handled.add(id)) {
                    Thread t = new Thread(() -> answer(id, join.get("offer").getAsString()), "RoN P2P answer");
                    t.setDaemon(true);
                    t.start();
                }
            }
        } catch (P2PApi.ApiException e) {
            if ("not_found".equals(e.code)) { // we went quiet too long and the code expired: get a new one
                token = code = null;
                register();
            }
        } catch (Exception ignored) {
        }
    }

    /** One joiner: tell the website where they can reach us, punch towards them, then tunnel to our LAN port. */
    private void answer(String id, String offerJson) {
        Rudp link = null;
        int udp = 0;
        try {
            JsonObject offer = JsonParser.parseString(offerJson).getAsJsonObject();
            byte[] key = HexFormat.of().parseHex(offer.get("k").getAsString());
            if (key.length != 8)
                return;
            DatagramSocket socket = new DatagramSocket();
            udp = socket.getLocalPort();
            link = new Rudp(socket, key);
            links.add(link); // close() closes it from here on
            if (current != this)
                return;
            var stun = Stun.publicAddress(socket);
            Upnp u = upnp;
            boolean mapped = u != null && current == this && u.map(udp, "UDP");
            if (mapped)
                udpMapped.add(udp);
            JsonObject body = new JsonObject();
            body.addProperty("answer", P2PApi.candidatesJson(null, P2PApi.candidates(udp, stun, mapped ? upnpIp : null)));
            P2PApi.call("POST", "/join/" + id + "/answer", body, token);

            if (current == this && link.punch(P2PApi.parseCandidates(offer), 12_000) && current == this) {
                link.bridge(new Socket(InetAddress.getLoopbackAddress(), port));
                while (!link.isClosed())
                    sleep(1000);
            }
        } catch (Exception e) {
            ReignOfNether.LOGGER.warn("P2P: a join failed: {}", e.toString());
        } finally {
            if (link != null) {
                link.close();
                links.remove(link);
            }
            unmapUdp(udp);
        }
    }

    private void unmapUdp(int udp) {
        Upnp u = upnp;
        if (udpMapped.remove((Integer) udp) && u != null)
            u.unmap(udp, "UDP");
    }

    public static void stop() {
        P2PHost session;
        synchronized (P2PHost.class) {
            session = current;
            if (session == null)
                return;
            current = null;
            state = State.OFF;
            websiteCode = directCode = websiteError = null;
            // the world stays open to LAN, maybe with its port still forwarded: keep internet players out,
            // old codes included, until the server itself stops
            if (session.server.isRunning())
                HandshakeSecret.required = P2PApi.randomBytes(JoinCode.SECRET_BYTES);
        }
        session.close();
    }

    /** Takes our game off the website, once. */
    private synchronized void unlist() {
        if (code == null)
            return;
        String t = token;
        token = null;
        if (t != null)
            try {
                P2PApi.call("DELETE", "/" + code, null, t);
            } catch (Exception ignored) {
            }
    }

    /** Gives back everything this session took. Network calls: not on the client thread. */
    private void close() {
        unlist();
        links.forEach(Rudp::close);
        udpMapped.forEach(this::unmapUdp);
        synchronized (ROUTER) {
            P2PHost now = current;
            if (tcpMapped && (now == null || now.port != port)) // the same world hosted again needs it
                upnp.unmap(port, "TCP");
        }
    }

    @SubscribeEvent
    public static void onServerStopping(ServerStoppingEvent evt) {
        GameProfile host = oppedHost;
        oppedHost = null;
        if (host != null)
            evt.getServer().getPlayerList().deop(host);
    }

    @SubscribeEvent
    public static void onLogout(ClientPlayerNetworkEvent.LoggingOut evt) {
        if (state != State.OFF) {
            Thread t = new Thread(P2PHost::stop, "RoN P2P stop"); // network calls, off the client thread
            t.setDaemon(true);
            t.start();
        }
    }

    private static void sleep(long ms) {
        try {
            Thread.sleep(ms);
        } catch (InterruptedException ignored) {
        }
    }
}
