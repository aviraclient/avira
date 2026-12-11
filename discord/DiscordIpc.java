package avira.discord;

import java.io.IOException;
import java.io.RandomAccessFile;
import java.lang.management.ManagementFactory;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.charset.StandardCharsets;
import java.util.UUID;

import com.google.gson.JsonNull;
import com.google.gson.JsonObject;

public final class DiscordIpc {

    private static final int HANDSHAKE = 0;
    private static final int FRAME = 1;

    private final String applicationId;
    private RandomAccessFile pipe;

    public DiscordIpc(String applicationId) {
        this.applicationId = applicationId;
    }

    public boolean connected() {
        return pipe != null;
    }

    public boolean connect() {
        for (int i = 0; i < 10; i++) {
            try {
                pipe = new RandomAccessFile("\\\\.\\pipe\\discord-ipc-" + i, "rw");
                JsonObject hello = new JsonObject();
                hello.addProperty("v", 1);
                hello.addProperty("client_id", applicationId);
                send(HANDSHAKE, hello);
                read();
                return true;
            } catch (IOException e) {
                close();
            }
        }
        return false;
    }

    public void setActivity(JsonObject activity) throws IOException {
        JsonObject args = new JsonObject();
        args.addProperty("pid", pid());
        args.add("activity", activity == null ? JsonNull.INSTANCE : activity);
        JsonObject command = new JsonObject();
        command.addProperty("cmd", "SET_ACTIVITY");
        command.add("args", args);
        command.addProperty("nonce", UUID.randomUUID().toString());
        send(FRAME, command);
        read();
    }

    private void send(int opcode, JsonObject payload) throws IOException {
        byte[] body = payload.toString().getBytes(StandardCharsets.UTF_8);
        ByteBuffer frame = ByteBuffer.allocate(8 + body.length).order(ByteOrder.LITTLE_ENDIAN);
        frame.putInt(opcode).putInt(body.length).put(body);
        pipe.write(frame.array());
    }

    private void read() throws IOException {
        byte[] header = new byte[8];
        pipe.readFully(header);
        int length = ByteBuffer.wrap(header).order(ByteOrder.LITTLE_ENDIAN).getInt(4);
        if (length < 0 || length > 1 << 20) {
            throw new IOException("bad frame from Discord");
        }
        pipe.readFully(new byte[length]);
    }

    public void close() {
        if (pipe != null) {
            try {
                pipe.close();
            } catch (IOException ignored) {
            }
            pipe = null;
        }
    }

    private static int pid() {
        try {
            return Integer.parseInt(ManagementFactory.getRuntimeMXBean().getName().split("@")[0]);
        } catch (RuntimeException e) {
            return 0;
        }
    }
}
