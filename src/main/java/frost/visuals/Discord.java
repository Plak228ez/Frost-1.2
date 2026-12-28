package frost.visuals;

import com.google.gson.JsonObject;
import java.io.RandomAccessFile;
import java.net.StandardProtocolFamily;
import java.net.UnixDomainSocketAddress;
import java.nio.ByteBuffer;
import java.nio.ByteOrder;
import java.nio.channels.ByteChannel;
import java.nio.channels.SocketChannel;
import java.nio.charset.StandardCharsets;
import java.nio.file.Files;
import java.nio.file.Path;

/** Минимальный клиент Discord IPC, без сторонних библиотек. */
public class Discord implements Runnable {
	private final long start = System.currentTimeMillis() / 1000;

	static void start() {
		Thread t = new Thread(new Discord(), "frost-discord");
		t.setDaemon(true);
		t.start();
	}

	@Override
	public void run() {
		while (true) {
			String id = FrostVisuals.config.appId.trim();
			if (Module.DISCORD.on() && id.matches("\\d{15,22}")) {
				try (ByteChannel ch = open()) {
					JsonObject hello = new JsonObject();
					hello.addProperty("v", 1);
					hello.addProperty("client_id", id);
					send(ch, 0, hello);
					while (Module.DISCORD.on() && id.equals(FrostVisuals.config.appId.trim())) {
						send(ch, 1, activity());
						Thread.sleep(15000);
					}
				} catch (Exception e) {
					// Discord закрыт или ID неверный: повторим позже
				}
			}
			try {
				Thread.sleep(5000);
			} catch (InterruptedException e) {
				return;
			}
		}
	}

	private JsonObject activity() {
		JsonObject time = new JsonObject();
		time.addProperty("start", start);
		JsonObject assets = new JsonObject();
		assets.addProperty("large_image", "logo");
		JsonObject a = new JsonObject();
		a.addProperty("details", "Играет в Frost Visuals v" + FrostVisuals.version());
		a.addProperty("state", "Minecraft 1.21.11");
		a.add("timestamps", time);
		a.add("assets", assets);
		JsonObject args = new JsonObject();
		args.addProperty("pid", ProcessHandle.current().pid());
		args.add("activity", a);
		JsonObject root = new JsonObject();
		root.addProperty("cmd", "SET_ACTIVITY");
		root.add("args", args);
		root.addProperty("nonce", String.valueOf(System.nanoTime()));
		return root;
	}

	private static ByteChannel open() throws Exception {
		boolean windows = System.getProperty("os.name").toLowerCase().startsWith("windows");
		String dir = System.getenv("XDG_RUNTIME_DIR");
		if (dir == null) dir = System.getenv("TMPDIR");
		if (dir == null) dir = "/tmp";
		for (int i = 0; i < 10; i++) {
			try {
				if (windows) return new RandomAccessFile("\\\\.\\pipe\\discord-ipc-" + i, "rw").getChannel();
				Path path = Path.of(dir, "discord-ipc-" + i);
				if (!Files.exists(path)) continue;
				SocketChannel s = SocketChannel.open(StandardProtocolFamily.UNIX);
				s.connect(UnixDomainSocketAddress.of(path));
				return s;
			} catch (java.io.IOException e) {
				// пробуем следующий канал
			}
		}
		throw new java.io.IOException("Discord not found");
	}

	private static void send(ByteChannel ch, int op, JsonObject json) throws Exception {
		byte[] data = json.toString().getBytes(StandardCharsets.UTF_8);
		ByteBuffer out = ByteBuffer.allocate(8 + data.length).order(ByteOrder.LITTLE_ENDIAN);
		out.putInt(op).putInt(data.length).put(data).flip();
		while (out.hasRemaining()) ch.write(out);
		ByteBuffer head = read(ch, 8);
		int code = head.getInt();
		read(ch, head.getInt());
		if (code == 2) throw new java.io.IOException("Discord closed");
	}

	private static ByteBuffer read(ByteChannel ch, int n) throws Exception {
		ByteBuffer b = ByteBuffer.allocate(n).order(ByteOrder.LITTLE_ENDIAN);
		while (b.hasRemaining()) {
			if (ch.read(b) < 0) throw new java.io.IOException("closed");
		}
		return b.flip();
	}
}
