package ru.phonechat;

import java.time.LocalTime;
import java.time.format.DateTimeFormatter;
import java.util.ArrayList;
import java.util.List;

/** История сообщений и очередь уведомлений. */
final class ChatStore {
	enum Kind { OWN, PLAYER, SYSTEM, JOIN, LEAVE }

	record Message(String sender, String text, Kind kind, String time, long createdAt) {
	}

	private static final int MAX_HISTORY = 200;
	private static final long TOAST_MILLIS = 5000;
	private static final DateTimeFormatter TIME = DateTimeFormatter.ofPattern("HH:mm");

	static final List<Message> HISTORY = new ArrayList<>();
	static final List<Message> TOASTS = new ArrayList<>();

	static void add(String sender, String text, Kind kind) {
		Message message = new Message(sender, text, kind, LocalTime.now().format(TIME), System.currentTimeMillis());
		HISTORY.add(message);
		if (HISTORY.size() > MAX_HISTORY) HISTORY.removeFirst();

		// Свои сообщения и открытый телефон уведомлений не требуют
		if (kind != Kind.OWN && !PhoneChatScreen.isOpen()) {
			TOASTS.add(message);
			if (TOASTS.size() > 3) TOASTS.removeFirst();
		}
	}

	static void expireToasts() {
		long now = System.currentTimeMillis();
		TOASTS.removeIf(m -> now - m.createdAt() > TOAST_MILLIS);
	}

	static void clear() {
		HISTORY.clear();
		TOASTS.clear();
	}
}
